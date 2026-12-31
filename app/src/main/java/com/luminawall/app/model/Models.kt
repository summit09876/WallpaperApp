package com.luminawall.app.model

import androidx.compose.ui.graphics.Color

enum class WallpaperSource(
    val id: String,
    val displayName: String,
    val badge: String,
    val requiresKey: Boolean,
    val description: String
) {
    WALLHAVEN(
        id = "wallhaven",
        displayName = "Wallhaven",
        badge = "Wallhaven",
        requiresKey = false,
        description = "4K/5K/8K desktop & mobile wallpaper hub"
    ),
    REDDIT_HD(
        id = "reddit",
        displayName = "Reddit HD",
        badge = "Reddit HD",
        requiresKey = false,
        description = "r/Amoledbackgrounds, r/EarthPorn, r/wallpapers & more"
    ),
    BING_UHD(
        id = "bing",
        displayName = "Bing 4K UHD",
        badge = "Bing UHD",
        requiresKey = false,
        description = "Daily Microsoft Bing global UHD photography"
    ),
    SPOTLIGHT(
        id = "spotlight",
        displayName = "Windows Spotlight",
        badge = "Spotlight",
        requiresKey = false,
        description = "Curated Windows Lock Screen editorial shots"
    ),
    UNSPLASH(
        id = "unsplash",
        displayName = "Unsplash",
        badge = "Unsplash",
        requiresKey = true,
        description = "9M+ pro photos (add free Unsplash Access Key)"
    ),
    PIXABAY(
        id = "pixabay",
        displayName = "Pixabay",
        badge = "Pixabay",
        requiresKey = true,
        description = "Free high-res artwork & photos (add free Pixabay Key)"
    );

    companion object {
        val defaultEnabled: Set<WallpaperSource> = setOf(
            WALLHAVEN, REDDIT_HD, BING_UHD, SPOTLIGHT
        )

        fun fromId(id: String): WallpaperSource? = entries.firstOrNull { it.id == id }
    }
}

data class SourceSettings(
    val enabledSources: Set<WallpaperSource> = WallpaperSource.defaultEnabled,
    val unsplashAccessKey: String = "",
    val pixabayApiKey: String = ""
) {
    fun isEffectivelyEnabled(source: WallpaperSource): Boolean {
        if (!enabledSources.contains(source)) return false
        return when (source) {
            WallpaperSource.UNSPLASH -> unsplashAccessKey.isNotBlank()
            WallpaperSource.PIXABAY -> pixabayApiKey.isNotBlank()
            else -> true
        }
    }
}

data class WallpaperItem(
    val id: String,
    val fullUrl: String,
    val thumbUrl: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val fileType: String,
    val categoryName: String,
    val colors: List<String>,
    val favoritesCount: Int,
    val source: WallpaperSource = WallpaperSource.WALLHAVEN,
    val title: String = "",
    val author: String = ""
) {
    val resolutionText: String
        get() = "${width} × ${height}"

    val qualityBadge: String
        get() = when {
            maxOf(width, height) >= 7680 -> "8K UHD"
            maxOf(width, height) >= 5120 -> "5K+"
            maxOf(width, height) >= 3840 -> "4K UHD"
            maxOf(width, height) >= 2560 -> "QHD+"
            else -> "FHD+"
        }

    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height.toFloat() else 0.75f

    val formattedSize: String
        get() {
            if (fileSizeBytes <= 0) return qualityBadge
            val mb = fileSizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format("%.1f MB", mb) else "${fileSizeBytes / 1024} KB"
        }
}

data class WallpaperCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val subreddits: String,
    val wallhavenCategories: String = "100", // 100=general, 010=anime, 110=general+anime
    val includeEditorialFeeds: Boolean = false,
    val accentStart: Color,
    val accentEnd: Color,
    val emoji: String
)

object FamousCategories {
    val all: List<WallpaperCategory> = listOf(
        WallpaperCategory(
            id = "daily_drop",
            title = "Daily Drop",
            subtitle = "Multi-source curated 4K random selection",
            query = "landscape OR abstract OR minimal OR neon",
            subreddits = "wallpapers+MobileWallpaper+Verticalwallpapers",
            wallhavenCategories = "110",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF7C5CFF),
            accentEnd = Color(0xFF22D3EE),
            emoji = "✨"
        ),
        WallpaperCategory(
            id = "amoled",
            title = "AMOLED Dark",
            subtitle = "True obsidian blacks & vibrant neon",
            query = "amoled dark black neon minimal",
            subreddits = "Amoledbackgrounds",
            accentStart = Color(0xFF1E1B4B),
            accentEnd = Color(0xFFEC4899),
            emoji = "🖤"
        ),
        WallpaperCategory(
            id = "nature",
            title = "Nature & Earth",
            subtitle = "Mountains, oceans, mist & golden hour",
            query = "nature landscape mountains forest ocean",
            subreddits = "EarthPorn+NaturePorn",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF059669),
            accentEnd = Color(0xFF34D399),
            emoji = "🏔️"
        ),
        WallpaperCategory(
            id = "cyberpunk",
            title = "Cyberpunk",
            subtitle = "Neon rain, sci-fi metropolises & synth",
            query = "cyberpunk futuristic neon city sci-fi",
            subreddits = "Cyberpunk+outrun+ImaginaryCityscapes",
            accentStart = Color(0xFFD946EF),
            accentEnd = Color(0xFF06B6D4),
            emoji = "🌆"
        ),
        WallpaperCategory(
            id = "abstract",
            title = "Abstract 3D",
            subtitle = "Fluid glass, chromatic waves & sculptures",
            query = "abstract 3d render minimal fluid art",
            subreddits = "AbstractWallpaper+wallpaper",
            accentStart = Color(0xFFF97316),
            accentEnd = Color(0xFFE11D48),
            emoji = "🎨"
        ),
        WallpaperCategory(
            id = "space",
            title = "Space & Cosmos",
            subtitle = "Deep nebulae, planets & starfields",
            query = "space galaxy nebula stars planet cosmos",
            subreddits = "spaceporn+astrophotography",
            accentStart = Color(0xFF312E81),
            accentEnd = Color(0xFF38BDF8),
            emoji = "🚀"
        ),
        WallpaperCategory(
            id = "architecture",
            title = "Architecture",
            subtitle = "Brutalist geometry & sleek interiors",
            query = "architecture modern building minimal geometry",
            subreddits = "ArchitecturePorn",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF475569),
            accentEnd = Color(0xFFF59E0B),
            emoji = "🏛️"
        ),
        WallpaperCategory(
            id = "cars",
            title = "Supercars",
            subtitle = "Hypercars, track icons & studio lighting",
            query = "supercar sports car automotive dark",
            subreddits = "carporn",
            accentStart = Color(0xFFDC2626),
            accentEnd = Color(0xFFF97316),
            emoji = "🏎️"
        ),
        WallpaperCategory(
            id = "anime",
            title = "Anime Art",
            subtitle = "Cinematic skies & detailed illustrations",
            query = "scenery aesthetic sky sunset",
            subreddits = "Moescape+Animewallpaper",
            wallhavenCategories = "010",
            accentStart = Color(0xFF6366F1),
            accentEnd = Color(0xFFF472B6),
            emoji = "🎌"
        ),
        WallpaperCategory(
            id = "minimal",
            title = "Minimalist",
            subtitle = "Clean serene compositions & soft tones",
            query = "minimalist simple clean pastel aesthetic",
            subreddits = "MinimalWallpaper",
            accentStart = Color(0xFF0EA5E9),
            accentEnd = Color(0xFFA78BFA),
            emoji = "⚪"
        ),
        WallpaperCategory(
            id = "wildlife",
            title = "Wildlife",
            subtitle = "Sharp telephoto portraits of nature",
            query = "wildlife animal photography predator bird",
            subreddits = "wildlifephotography+AnimalPorn",
            includeEditorialFeeds = true,
            accentStart = Color(0xFFB45309),
            accentEnd = Color(0xFF10B981),
            emoji = "🦁"
        ),
        WallpaperCategory(
            id = "cityscape",
            title = "Cityscapes",
            subtitle = "Aerial night skylines & urban glow",
            query = "cityscape night skyline aerial urban lights",
            subreddits = "CityPorn",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF1D4ED8),
            accentEnd = Color(0xFF2DD4BF),
            emoji = "🌃"
        )
    )

    fun byId(id: String): WallpaperCategory = all.firstOrNull { it.id == id } ?: all.first()
}

data class DeviceDisplayInfo(
    val deviceName: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val aspectRatioLabel: String,
    val deviceFormFactor: String,
    val isWideColorGamut: Boolean,
    val isHdrCapable: Boolean,
    val suggestedResolutionLabel: String,
    val suggestedWallhavenRatio: String,
    val suggestedMinResolution: String
)

data class DeviceDownloadPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val isOriginal: Boolean = false,
    val isRecommendedForCurrentDevice: Boolean = false,
    val isCustom: Boolean = false
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG_HQ("JPG 96%", "jpg", "image/jpeg"),
    PNG_LOSSLESS("Lossless PNG", "png", "image/png")
}

enum class CropMode(val label: String) {
    CENTER_CROP("Fill (Center Crop)"),
    FIT_CONTAIN("Fit (Full Image)")
}

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock Screen")
}

enum class AutoInterval(val label: String, val hours: Long) {
    EVERY_6_HOURS("Every 6 Hours", 6L),
    EVERY_12_HOURS("Every 12 Hours", 12L),
    DAILY("Daily (24 Hours)", 24L),
    WEEKLY("Weekly", 168L)
}

data class AutoWallpaperConfig(
    val enabled: Boolean = false,
    val target: WallpaperTarget = WallpaperTarget.BOTH,
    val interval: AutoInterval = AutoInterval.DAILY,
    val selectedCategoryIds: Set<String> = setOf("daily_drop", "amoled", "nature", "space"),
    val wifiOnly: Boolean = true,
    val matchDeviceOrientation: Boolean = true,
    val lastAppliedTimestamp: Long = 0L,
    val lastAppliedTitle: String = ""
)
