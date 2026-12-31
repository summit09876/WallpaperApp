package com.luminawall.app.util

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.DeviceDownloadPreset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object DeviceDisplayInspector {

    fun inspect(context: Context): DeviceDisplayInfo {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val res = context.resources
        val config = res.configuration

        val (widthPx, heightPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }

        val densityDpi = res.displayMetrics.densityDpi
        val smallestWidthDp = config.smallestScreenWidthDp
        val ratioFloat = max(widthPx, heightPx).toFloat() / max(1, min(widthPx, heightPx)).toFloat()

        val formFactor = when {
            smallestWidthDp >= 600 && ratioFloat < 1.35f -> "Foldable / Square Tablet"
            smallestWidthDp >= 600 -> "Tablet"
            else -> "Smartphone"
        }

        val aspectLabel = simplifyAspectRatio(widthPx, heightPx)
        val isPortrait = heightPx >= widthPx
        val suggestedRatio = when {
            abs(ratioFloat - 1f) < 0.25f -> "1x1,4x3,portrait"
            isPortrait -> "portrait"
            else -> "landscape"
        }

        val minW = if (isPortrait) min(widthPx, 1440).coerceAtLeast(1080) else max(widthPx, 1920)
        val minH = if (isPortrait) min(heightPx, 2560).coerceAtLeast(1920) else min(heightPx, 1080)

        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val cleanName = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model"
        }

        val isWideGamut = config.isScreenWideColorGamut
        val isHdr = config.isScreenHdr

        val suggestedResLabel = buildString {
            append("${widthPx} × ${heightPx} px")
            append(" ($aspectLabel")
            if (isHdr) append(" • HDR")
            else if (isWideGamut) append(" • P3")
            append(")")
        }

        return DeviceDisplayInfo(
            deviceName = cleanName,
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = densityDpi,
            aspectRatioLabel = aspectLabel,
            deviceFormFactor = formFactor,
            isWideColorGamut = isWideGamut,
            isHdrCapable = isHdr,
            suggestedResolutionLabel = suggestedResLabel,
            suggestedWallhavenRatio = suggestedRatio,
            suggestedMinResolution = "${minW}x${minH}"
        )
    }

    fun buildDownloadPresets(device: DeviceDisplayInfo): List<DeviceDownloadPreset> {
        return listOf(
            DeviceDownloadPreset(
                id = "current_device",
                label = "${device.deviceName} (Exact Fit)",
                subtitle = "${device.widthPx} × ${device.heightPx} • Suggested for this screen",
                width = device.widthPx,
                height = device.heightPx,
                isRecommendedForCurrentDevice = true
            ),
            DeviceDownloadPreset(
                id = "original_master",
                label = "Original Master File",
                subtitle = "Uncompressed full native resolution",
                width = 0,
                height = 0,
                isOriginal = true
            ),
            DeviceDownloadPreset(
                id = "phone_qhd",
                label = "Flagship Phone (QHD+)",
                subtitle = "1440 × 3200 • 20:9 Tall OLED",
                width = 1440,
                height = 3200
            ),
            DeviceDownloadPreset(
                id = "foldable",
                label = "Foldable Unfolded",
                subtitle = "2208 × 1840 • Inner Display",
                width = 2208,
                height = 1840
            ),
            DeviceDownloadPreset(
                id = "tablet",
                label = "Tablet / iPad Pro",
                subtitle = "2732 × 2048 • 4:3 High-DPI",
                width = 2732,
                height = 2048
            ),
            DeviceDownloadPreset(
                id = "desktop_4k",
                label = "Desktop 4K UHD",
                subtitle = "3840 × 2160 • 16:9 Widescreen",
                width = 3840,
                height = 2160
            ),
            DeviceDownloadPreset(
                id = "desktop_5k",
                label = "Studio Display 5K",
                subtitle = "5120 × 2880 • 16:9 Retina",
                width = 5120,
                height = 2880
            ),
            DeviceDownloadPreset(
                id = "ultrawide",
                label = "Ultrawide Monitor",
                subtitle = "3440 × 1440 • 21:9 Cinema",
                width = 3440,
                height = 1440
            ),
            DeviceDownloadPreset(
                id = "smartwatch",
                label = "Smartwatch Face",
                subtitle = "480 × 480 • 1:1 Round/Square",
                width = 480,
                height = 480
            )
        )
    }

    fun evaluateFitMessage(wallpaperW: Int, wallpaperH: Int, device: DeviceDisplayInfo): String {
        val meetsRes = max(wallpaperW, wallpaperH) >= max(device.widthPx, device.heightPx)
        val sameOrientation = (wallpaperH >= wallpaperW) == (device.heightPx >= device.widthPx)
        return when {
            meetsRes && sameOrientation -> "Perfect Fit for ${device.deviceName}"
            meetsRes -> "4K Ultra-Sharp • Custom Resize Ready"
            else -> "Rich HD • Optimized for ${device.widthPx}×${device.heightPx}"
        }
    }

    private fun simplifyAspectRatio(w: Int, h: Int): String {
        val longSide = max(w, h).toFloat()
        val shortSide = max(1, min(w, h)).toFloat()
        val ratio = longSide / shortSide
        return when {
            abs(ratio - (21f / 9f)) < 0.08f -> "21:9"
            abs(ratio - (20f / 9f)) < 0.08f -> "20:9"
            abs(ratio - (19.5f / 9f)) < 0.08f -> "19.5:9"
            abs(ratio - (19f / 9f)) < 0.08f -> "19:9"
            abs(ratio - (18f / 9f)) < 0.08f -> "18:9"
            abs(ratio - (16f / 9f)) < 0.08f -> "16:9"
            abs(ratio - (16f / 10f)) < 0.08f -> "16:10"
            abs(ratio - (4f / 3f)) < 0.08f -> "4:3"
            abs(ratio - 1f) < 0.10f -> "1:1"
            else -> String.format("%.1f:9", ratio * 9f)
        }
    }
}
