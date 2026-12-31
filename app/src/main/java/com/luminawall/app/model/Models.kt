package com.luminawall.app.model

import androidx.compose.ui.graphics.Color

enum class WallpaperSource(
    val id: String,
    val displayName: String,
    val badge: String,
    val requiresKey: Boolean,
    val keyUrlHint: String = "",
    val description: String
) {
    WALLHAVEN(
        id = "wallhaven",
        displayName = "Wallhaven",
        badge = "Wallhaven",
        requiresKey = false,
        description = "Huge curated 4K / 5K / 8K desktop & mobile archive"
    ),
    REDDIT_HD(
        id = "reddit",
        displayName = "Reddit HD",
        badge = "Reddit HD",
        requiresKey = false,
        description = "r/Amoledbackgrounds, r/EarthPorn, r/Cyberpunk & more"
    ),
    BING_UHD(
        id = "bing",
        displayName = "Bing 4K UHD",
        badge = "Bing UHD",
        requiresKey = false,
        description = "Global Microsoft Bing editorial UHD photography (8 regions)"
    ),
    SPOTLIGHT(
        id = "spotlight",
        displayName = "Windows Spotlight",
        badge = "Spotlight",
        requiresKey = false,
        description = "Curated Windows Lock Screen editorial photography"
    ),
    UNSPLASH(
        id = "unsplash",
        displayName = "Unsplash",
        badge = "Unsplash",
        requiresKey = true,
        keyUrlHint = "unsplash.com/developers",
        description = "Millions of pro photos (add free Unsplash Access Key)"
    ),
    PIXABAY(
        id = "pixabay",
        displayName = "Pixabay",
        badge = "Pixabay",
        requiresKey = true,
        keyUrlHint = "pixabay.com/api/docs",
        description = "High-res art & photography (add free Pixabay API Key)"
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
    val pixabayApiKey: String = "",
    val wallhavenApiKey: String = ""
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

enum class SortOrder(
    val label: String,
    val wallhavenSort: String,
    val wallhavenTopRange: String?,
    val redditSort: String,
    val redditTime: String,
    val unsplashOrder: String
) {
    TRENDING("Trending", "toplist", "1M", "hot", "month", "relevant"),
    TOP_ALL("Top Rated", "favorites", null, "top", "year", "relevant"),
    LATEST("Latest", "date_added", null, "new", "week", "latest"),
    RANDOM("Surprise", "random", null, "top", "all", "relevant")
}

enum class OrientationFilter(val label: String) {
    AUTO("Match Screen"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    ANY("All Ratios")
}

data class ColorFilterOption(
    val id: String,
    val label: String,
    val hex: String, // Without '#' for Wallhaven API
    val color: Color
)

object ColorFilters {
    val all: List<ColorFilterOption> = listOf(
        ColorFilterOption("black", "Obsidian", "000000", Color(0xFF0A0A0E)),
        ColorFilterOption("violet", "Violet", "663399", Color(0xFF7C3AED)),
        ColorFilterOption("blue", "Ocean", "0066cc", Color(0xFF2563EB)),
        ColorFilterOption("cyan", "Cyan", "0099cc", Color(0xFF06B6D4)),
        ColorFilterOption("emerald", "Emerald", "009900", Color(0xFF10B981)),
        ColorFilterOption("amber", "Gold", "ffcc33", Color(0xFFF59E0B)),
        ColorFilterOption("orange", "Sunset", "ff6600", Color(0xFFF97316)),
        ColorFilterOption("crimson", "Crimson", "cc3333", Color(0xFFEF4444)),
        ColorFilterOption("pink", "Rose", "ea4c88", Color(0xFFEC4899)),
        ColorFilterOption("silver", "Monochrome", "999999", Color(0xFF94A3B8))
    )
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
    val author: String = "",
    val sourcePageUrl: String = ""
) {
    val resolutionText: String
        get() = if (width > 0 && height > 0) "$width × $height" else "HD"

    val qualityBadge: String
        get() = when {
            maxOf(width, height) >= 7680 -> "8K"
            maxOf(width, height) >= 5120 -> "5K"
            maxOf(width, height) >= 3840 -> "4K"
            maxOf(width, height) >= 2560 -> "QHD"
            maxOf(width, height) >= 1920 -> "FHD"
            else -> "HD"
        }

    val isUltraHd: Boolean
        get() = maxOf(width, height) >= 3840

    val aspectRatio: Float
        get() = if (width > 0 && height > 0) width.toFloat() / height.toFloat() else 0.65f

    /** Clamped ratio ideal for balanced masonry cards while respecting real portrait/landscape shape. */
    val masonryAspectRatio: Float
        get() = aspectRatio.coerceIn(0.56f, 1.25f)

    val formattedSize: String
        get() {
            if (fileSizeBytes <= 0) return qualityBadge
            val mb = fileSizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format("%.1f MB", mb) else "${fileSizeBytes / 1024} KB"
        }
}

data class WallpaperHistoryEntry(
    val item: WallpaperItem,
    val action: String, // "Applied Home", "Applied Lock", "Applied Both", "Downloaded", "Auto-Applied"
    val timestamp: Long
)

data class WallpaperAdjustments(
    /** -0.6f (much darker for OLED) to +0.25f (brighter). */
    val dimLevel: Float = 0f,
    /** 0f (sharp) to 1f (heavy frosted blur). */
    val blurAmount: Float = 0f,
    /** 0f (monochrome) to 1.5f (vivid), 1f is natural. */
    val saturation: Float = 1f
) {
    val isDefault: Boolean
        get() = dimLevel == 0f && blurAmount == 0f && saturation == 1f
}

data class WallpaperCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Short OR-based query optimized for Wallhaven's strict search parser. */
    val wallhavenQuery: String,
    /** Fallback single keyword if OR query returns too few hits. */
    val wallhavenFallbackQuery: String,
    /** Clean concise query for Unsplash & Pixabay. */
    val generalQuery: String,
    val subreddits: String,
    /** 3-digit bitmask: general / anime / people (purity stays 100 = SFW). */
    val wallhavenCategories: String = "100",
    /** Only allow Bing UHD / Spotlight on editorial scenic categories so niche feeds stay pure. */
    val includeEditorialFeeds: Boolean = false,
    val accentStart: Color,
    val accentEnd: Color,
    /** Curated preview image query / label shown on Collections cards. */
    val tagLine: String
)

object FamousCategories {
    val all: List<WallpaperCategory> = listOf(
        WallpaperCategory(
            id = "for_you",
            title = "For You",
            subtitle = "Top trending 4K & 8K picks across every source",
            wallhavenQuery = "",
            wallhavenFallbackQuery = "",
            generalQuery = "4k wallpaper aesthetic",
            subreddits = "wallpapers+MobileWallpaper+Verticalwallpapers",
            wallhavenCategories = "110",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF7C5CFF),
            accentEnd = Color(0xFF22D3EE),
            tagLine = "Curated daily mix"
        ),
        WallpaperCategory(
            id = "amoled",
            title = "AMOLED",
            subtitle = "Pure obsidian blacks built to save OLED battery",
            wallhavenQuery = "amoled|oled",
            wallhavenFallbackQuery = "black",
            generalQuery = "black dark neon minimal",
            subreddits = "Amoledbackgrounds",
            wallhavenCategories = "110",
            includeEditorialFeeds = false,
            accentStart = Color(0xFF0F172A),
            accentEnd = Color(0xFFEC4899),
            tagLine = "True black contrast"
        ),
        WallpaperCategory(
            id = "nature",
            title = "Nature",
            subtitle = "Alps, forests, glacial lakes & golden hour vistas",
            wallhavenQuery = "nature|landscape|mountain",
            wallhavenFallbackQuery = "landscape",
            generalQuery = "mountain landscape nature",
            subreddits = "EarthPorn+NaturePorn",
            wallhavenCategories = "100",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF047857),
            accentEnd = Color(0xFF34D399),
            tagLine = "Earth in 4K UHD"
        ),
        WallpaperCategory(
            id = "cyberpunk",
            title = "Cyberpunk",
            subtitle = "Neon rain, sci-fi skylines & synthwave glow",
            wallhavenQuery = "cyberpunk|synthwave|neon",
            wallhavenFallbackQuery = "cyberpunk",
            generalQuery = "cyberpunk neon night city",
            subreddits = "Cyberpunk+outrun+ImaginaryCityscapes",
            wallhavenCategories = "110",
            includeEditorialFeeds = false,
            accentStart = Color(0xFFC026D3),
            accentEnd = Color(0xFF06B6D4),
            tagLine = "Electric future"
        ),
        WallpaperCategory(
            id = "abstract",
            title = "Abstract",
            subtitle = "Fluid 3D glass, chromatic waves & sculptural light",
            wallhavenQuery = "abstract|3d",
            wallhavenFallbackQuery = "abstract",
            generalQuery = "abstract 3d render",
            subreddits = "AbstractWallpaper",
            wallhavenCategories = "100",
            includeEditorialFeeds = false,
            accentStart = Color(0xFFEA580C),
            accentEnd = Color(0xFFE11D48),
            tagLine = "Sculpted color & form"
        ),
        WallpaperCategory(
            id = "space",
            title = "Space",
            subtitle = "Nebulae, deep cosmos, eclipses & distant worlds",
            wallhavenQuery = "space|nebula|galaxy",
            wallhavenFallbackQuery = "space",
            generalQuery = "galaxy nebula space",
            subreddits = "spaceporn+astrophotography",
            wallhavenCategories = "100",
            includeEditorialFeeds = false,
            accentStart = Color(0xFF1E1B4B),
            accentEnd = Color(0xFF38BDF8),
            tagLine = "Beyond the atmosphere"
        ),
        WallpaperCategory(
            id = "architecture",
            title = "Architecture",
            subtitle = "Minimal facades, symmetry & atmospheric interiors",
            wallhavenQuery = "architecture|building",
            wallhavenFallbackQuery = "architecture",
            generalQuery = "modern architecture minimal",
            subreddits = "ArchitecturePorn+evilbuildings",
            wallhavenCategories = "100",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF334155),
            accentEnd = Color(0xFFF59E0B),
            tagLine = "Geometry & light"
        ),
        WallpaperCategory(
            id = "cars",
            title = "Cars",
            subtitle = "Hypercars, JDM icons, night rollers & studio shots",
            wallhavenQuery = "supercar|car|jdm",
            wallhavenFallbackQuery = "car",
            generalQuery = "sports car night",
            subreddits = "carporn+Autos",
            wallhavenCategories = "100",
            includeEditorialFeeds = false,
            accentStart = Color(0xFFB91C1C),
            accentEnd = Color(0xFFF97316),
            tagLine = "Velocity in focus"
        ),
        WallpaperCategory(
            id = "anime",
            title = "Anime",
            subtitle = "Cinematic skies, cozy nights & studio illustrations",
            wallhavenQuery = "",
            wallhavenFallbackQuery = "",
            generalQuery = "japanese sky sunset aesthetic",
            subreddits = "Moescape+Animewallpaper",
            wallhavenCategories = "010",
            includeEditorialFeeds = false,
            accentStart = Color(0xFF4F46E5),
            accentEnd = Color(0xFFF472B6),
            tagLine = "Illustrated worlds"
        ),
        WallpaperCategory(
            id = "minimal",
            title = "Minimal",
            subtitle = "Calm negative space, soft gradients & clean lines",
            wallhavenQuery = "minimalism|minimal",
            wallhavenFallbackQuery = "minimalism",
            generalQuery = "minimalist pastel clean",
            subreddits = "MinimalWallpaper",
            wallhavenCategories = "100",
            includeEditorialFeeds = false,
            accentStart = Color(0xFF0284C7),
            accentEnd = Color(0xFFA78BFA),
            tagLine = "Less, perfected"
        ),
        WallpaperCategory(
            id = "art",
            title = "Digital Art",
            subtitle = "Fantasy realms, concept painting & surreal worlds",
            wallhavenQuery = "digital art|fantasy|illustration",
            wallhavenFallbackQuery = "fantasy",
            generalQuery = "digital art illustration surreal",
            subreddits = "ImaginaryLandscapes+ImaginaryMindscapes",
            wallhavenCategories = "110",
            includeEditorialFeeds = false,
            accentStart = Color(0xFF7E22CE),
            accentEnd = Color(0xFF10B981),
            tagLine = "Concept masterpieces"
        ),
        WallpaperCategory(
            id = "cityscape",
            title = "Cityscapes",
            subtitle = "Aerial skylines, Tokyo alleys & moody rain reflections",
            wallhavenQuery = "city|cityscape|skyline",
            wallhavenFallbackQuery = "city",
            generalQuery = "city skyline night",
            subreddits = "CityPorn",
            wallhavenCategories = "100",
            includeEditorialFeeds = true,
            accentStart = Color(0xFF1D4ED8),
            accentEnd = Color(0xFF2DD4BF),
            tagLine = "Urban horizons"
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
    PNG_LOSSLESS("PNG", "png", "image/png")
}

enum class CropMode(val label: String) {
    CENTER_CROP("Fill Crop"),
    FIT_CONTAIN("Fit Full")
}

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock")
}

enum class AutoInterval(val label: String, val hours: Long) {
    EVERY_6_HOURS("6 Hours", 6L),
    EVERY_12_HOURS("12 Hours", 12L),
    DAILY("Daily", 24L),
    WEEKLY("Weekly", 168L)
}

data class AutoWallpaperConfig(
    val enabled: Boolean = false,
    val target: WallpaperTarget = WallpaperTarget.BOTH,
    val interval: AutoInterval = AutoInterval.DAILY,
    val selectedCategoryIds: Set<String> = setOf("for_you", "amoled", "nature", "space"),
    val wifiOnly: Boolean = true,
    val chargingOnly: Boolean = false,
    val matchDeviceOrientation: Boolean = true,
    val lastAppliedTimestamp: Long = 0L,
    val lastAppliedTitle: String = "",
    val savedDeviceWidth: Int = 0,
    val savedDeviceHeight: Int = 0
)

data class FeedQuery(
    val category: WallpaperCategory = FamousCategories.all.first(),
    val searchQuery: String = "",
    val sourceFilter: WallpaperSource? = null,
    val sortOrder: SortOrder = SortOrder.TRENDING,
    val orientationFilter: OrientationFilter = OrientationFilter.AUTO,
    val colorFilter: ColorFilterOption? = null,
    val page: Int = 1,
    val seed: String = ""
) {
    val isSearching: Boolean
        get() = searchQuery.isNotBlank()
}

data class FeedResult(
    val items: List<WallpaperItem>,
    val hasMore: Boolean,
    val errorSummary: String? = null,
    val sourceStats: Map<WallpaperSource, Int> = emptyMap()
)
