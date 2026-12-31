package com.luminawall.app.util

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.luminawall.app.model.CropMode
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.DeviceDownloadPreset
import com.luminawall.app.model.ExportFormat
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

object ImageProcessor {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun downloadBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 16; LuminaWall/2.0)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code})")
            }
            response.body?.bytes() ?: throw IllegalStateException("Empty image stream")
        }
    }

    suspend fun applyWallpaper(
        context: Context,
        wallpaper: WallpaperItem,
        target: WallpaperTarget,
        device: DeviceDisplayInfo
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = downloadBytes(wallpaper.fullUrl)
            val decoded = decodeSafeBitmap(bytes, maxDim = max(device.widthPx, device.heightPx) * 2)
                ?: throw IllegalStateException("Unable to decode image")

            val fitted = renderToResolution(decoded, device.widthPx, device.heightPx, CropMode.CENTER_CROP)
            if (fitted !== decoded) decoded.recycle()

            val wm = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(fitted, null, true, flags)
            fitted.recycle()
        }
    }

    suspend fun downloadMultiDevice(
        context: Context,
        wallpaper: WallpaperItem,
        presets: List<DeviceDownloadPreset>,
        format: ExportFormat = ExportFormat.JPEG_HQ,
        cropMode: CropMode = CropMode.CENTER_CROP,
        onProgress: (completed: Int, total: Int, currentLabel: String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = downloadBytes(wallpaper.fullUrl)
            var savedCount = 0
            val total = presets.size

            val needsResize = presets.any { !it.isOriginal }
            val maxTargetDim = presets.maxOfOrNull { max(it.width, it.height) } ?: 4096
            val decodeCap = max(4096, min(maxTargetDim, 6144))

            val masterBitmap = if (needsResize) {
                decodeSafeBitmap(rawBytes, maxDim = decodeCap)
                    ?: throw IllegalStateException("Unable to decode master wallpaper")
            } else null

            try {
                val safeId = wallpaper.id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24)
                presets.forEachIndexed { index, preset ->
                    onProgress(index, total, preset.label)
                    val safePresetId = preset.id.replace(Regex("[^a-zA-Z0-9_-]"), "")
                    val baseName = "LuminaWall_${safeId}_${safePresetId}"
                    if (preset.isOriginal) {
                        val isPng = wallpaper.fileType.contains("png", ignoreCase = true) ||
                            wallpaper.fullUrl.endsWith(".png", ignoreCase = true)
                        val ext = if (isPng) "png" else "jpg"
                        val mime = if (isPng) "image/png" else "image/jpeg"
                        saveBytesToGallery(context, rawBytes, "$baseName.$ext", mime)
                    } else if (masterBitmap != null) {
                        val targetW = preset.width.coerceIn(200, 8192)
                        val targetH = preset.height.coerceIn(200, 8192)
                        val rendered = renderToResolution(masterBitmap, targetW, targetH, cropMode)
                        try {
                            saveBitmapToGallery(
                                context = context,
                                bitmap = rendered,
                                fileName = "${baseName}_${targetW}x${targetH}.${format.extension}",
                                format = format
                            )
                        } finally {
                            if (rendered !== masterBitmap) rendered.recycle()
                        }
                    }
                    savedCount++
                    onProgress(savedCount, total, preset.label)
                }
            } finally {
                masterBitmap?.recycle()
            }
            savedCount
        }
    }

    private fun decodeSafeBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    fun renderToResolution(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        cropMode: CropMode
    ): Bitmap {
        if (targetWidth <= 0 || targetHeight <= 0) return source
        if (source.width == targetWidth && source.height == targetHeight) return source

        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (cropMode == CropMode.FIT_CONTAIN) {
            canvas.drawColor(Color.BLACK)
        }

        val scale = when (cropMode) {
            CropMode.CENTER_CROP -> max(
                targetWidth.toFloat() / source.width.toFloat(),
                targetHeight.toFloat() / source.height.toFloat()
            )
            CropMode.FIT_CONTAIN -> min(
                targetWidth.toFloat() / source.width.toFloat(),
                targetHeight.toFloat() / source.height.toFloat()
            )
        }

        val dx = (targetWidth - source.width * scale) * 0.5f
        val dy = (targetHeight - source.height * scale) * 0.5f

        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return output
    }

    private fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: ExportFormat
    ) {
        val compressFormat = when (format) {
            ExportFormat.JPEG_HQ -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG_LOSSLESS -> Bitmap.CompressFormat.PNG
        }
        val quality = if (format == ExportFormat.PNG_LOSSLESS) 100 else 96

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LuminaWall")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(compressFormat, quality, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "LuminaWall"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(compressFormat, quality, out)
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf(format.mimeType),
                null
            )
        }
    }

    private fun saveBytesToGallery(context: Context, bytes: ByteArray, fileName: String, mimeType: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LuminaWall")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "LuminaWall"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { it.write(bytes) }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(mimeType), null)
        }
    }
}
