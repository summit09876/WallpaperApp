package com.luminawall.app.util

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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
import com.luminawall.app.model.WallpaperAdjustments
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
import kotlin.math.roundToInt

object ImageProcessor {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun downloadBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 16; LuminaWall/3.0)")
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
        device: DeviceDisplayInfo,
        adjustments: WallpaperAdjustments = WallpaperAdjustments(),
        targetWidthOverride: Int = 0,
        targetHeightOverride: Int = 0
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val outW = if (targetWidthOverride > 0) targetWidthOverride else device.widthPx
            val outH = if (targetHeightOverride > 0) targetHeightOverride else device.heightPx
            val bytes = downloadBytes(wallpaper.fullUrl)
            val decoded = decodeSafeBitmap(bytes, maxDim = max(outW, outH) * 2)
                ?: throw IllegalStateException("Unable to decode image")

            var working = renderToResolution(decoded, outW, outH, CropMode.CENTER_CROP)
            if (working !== decoded) decoded.recycle()

            if (!adjustments.isDefault) {
                val adjusted = applyAdjustments(working, adjustments)
                if (adjusted !== working) working.recycle()
                working = adjusted
            }

            val wm = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(working, null, true, flags)
            working.recycle()
        }
    }

    suspend fun downloadMultiDevice(
        context: Context,
        wallpaper: WallpaperItem,
        presets: List<DeviceDownloadPreset>,
        format: ExportFormat = ExportFormat.JPEG_HQ,
        cropMode: CropMode = CropMode.CENTER_CROP,
        adjustments: WallpaperAdjustments = WallpaperAdjustments(),
        onProgress: (completed: Int, total: Int, currentLabel: String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = downloadBytes(wallpaper.fullUrl)
            var savedCount = 0
            val total = presets.size

            val needsBitmap = presets.any { !it.isOriginal } || !adjustments.isDefault
            val maxTargetDim = presets.maxOfOrNull { max(it.width, it.height) } ?: 4096
            val decodeCap = max(4096, min(maxTargetDim, 6144))

            val masterBitmap = if (needsBitmap) {
                decodeSafeBitmap(rawBytes, maxDim = decodeCap)
                    ?: throw IllegalStateException("Unable to decode master wallpaper")
            } else null

            try {
                val safeId = wallpaper.id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24)
                presets.forEachIndexed { index, preset ->
                    onProgress(index, total, preset.label)
                    val safePresetId = preset.id.replace(Regex("[^a-zA-Z0-9_-]"), "")
                    val baseName = "LuminaWall_${safeId}_${safePresetId}"
                    if (preset.isOriginal && adjustments.isDefault) {
                        val isPng = wallpaper.fileType.contains("png", ignoreCase = true) ||
                            wallpaper.fullUrl.endsWith(".png", ignoreCase = true)
                        val ext = if (isPng) "png" else "jpg"
                        val mime = if (isPng) "image/png" else "image/jpeg"
                        saveBytesToGallery(context, rawBytes, "$baseName.$ext", mime)
                    } else if (masterBitmap != null) {
                        val targetW = if (preset.isOriginal) masterBitmap.width else preset.width.coerceIn(200, 8192)
                        val targetH = if (preset.isOriginal) masterBitmap.height else preset.height.coerceIn(200, 8192)
                        var rendered = renderToResolution(masterBitmap, targetW, targetH, cropMode)
                        try {
                            if (!adjustments.isDefault) {
                                val adj = applyAdjustments(rendered, adjustments)
                                if (adj !== rendered && rendered !== masterBitmap) rendered.recycle()
                                rendered = adj
                            }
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

    /**
     * Bakes non-destructive studio adjustments (saturation, OLED dim/brightness, frosted blur)
     * directly into the final bitmap so Home/Lock screen matches the live preview exactly.
     */
    private fun applyAdjustments(source: Bitmap, adj: WallpaperAdjustments): Bitmap {
        var current = source
        if (adj.blurAmount > 0.02f) {
            current = fastBlurScaled(current, adj.blurAmount)
        }

        val output = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (adj.saturation != 1f) {
            val cm = ColorMatrix().apply { setSaturation(adj.saturation.coerceIn(0f, 1.6f)) }
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.drawBitmap(current, 0f, 0f, paint)

        if (adj.dimLevel < -0.01f) {
            val alpha = ((-adj.dimLevel).coerceIn(0f, 0.75f) * 255f).roundToInt()
            canvas.drawColor(Color.argb(alpha, 0, 0, 0))
        } else if (adj.dimLevel > 0.01f) {
            val alpha = (adj.dimLevel.coerceIn(0f, 0.35f) * 255f).roundToInt()
            canvas.drawColor(Color.argb(alpha, 255, 255, 255))
        }

        if (current !== source) current.recycle()
        return output
    }

    /** Fast downscale + multi-pass box blur + upscale — smooth frosted glass look with low RAM. */
    private fun fastBlurScaled(source: Bitmap, amount: Float): Bitmap {
        val factor = (1f + amount.coerceIn(0f, 1f) * 14f).coerceIn(2f, 16f)
        val smallW = (source.width / factor).roundToInt().coerceAtLeast(32)
        val smallH = (source.height / factor).roundToInt().coerceAtLeast(32)
        val down = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val radius = (2 + (amount * 6).roundToInt()).coerceIn(2, 8)
        val blurredSmall = boxBlur(down, radius)
        if (blurredSmall !== down) down.recycle()
        val up = Bitmap.createScaledBitmap(blurredSmall, source.width, source.height, true)
        blurredSmall.recycle()
        return up
    }

    private fun boxBlur(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val div = radius * 2 + 1

        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var rSum = 0; var gSum = 0; var bSum = 0
            for (k in -radius..radius) {
                val c = pix[row + k.coerceIn(0, w - 1)]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (x in 0 until w) {
                tmp[row + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val outC = pix[row + (x - radius).coerceIn(0, w - 1)]
                val inC = pix[row + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0; var gSum = 0; var bSum = 0
            for (k in -radius..radius) {
                val c = tmp[k.coerceIn(0, h - 1) * w + x]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (y in 0 until h) {
                pix[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val outC = tmp[(y - radius).coerceIn(0, h - 1) * w + x]
                val inC = tmp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, w, 0, 0, w, h)
        return out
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
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(compressFormat, quality, out)) {
                        throw IllegalStateException("Compression failed")
                    }
                } ?: throw IllegalStateException("Could not open gallery stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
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
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: throw IllegalStateException("Could not open gallery stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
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
