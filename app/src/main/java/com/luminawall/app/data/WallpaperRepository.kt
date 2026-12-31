package com.luminawall.app.data

import android.content.Context
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.AutoWallpaperConfig
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.model.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class WallpaperRepository(context: Context) {

    private val prefs = context.getSharedPreferences("luminawall_prefs", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(14, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun getDailySeed(offset: Int = 0): String {
        val dayKey = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE).toLong() + offset * 7919L
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val rng = Random(dayKey)
        return (1..6).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }

    /**
     * Fetches wallpapers concurrently from all active high-end sources,
     * interleaves them smoothly, and falls back gracefully if offline.
     */
    suspend fun fetchWallpapers(
        category: WallpaperCategory,
        device: DeviceDisplayInfo,
        matchDeviceOrientation: Boolean,
        seed: String,
        sourceFilter: WallpaperSource? = null,
        page: Int = 1
    ): List<WallpaperItem> = withContext(Dispatchers.IO) {
        val settings = getSourceSettings()
        val targets: List<WallpaperSource> = if (sourceFilter != null) {
            listOf(sourceFilter)
        } else {
            WallpaperSource.entries.filter { src ->
                if (!settings.isEffectivelyEnabled(src)) return@filter false
                // Editorial global feeds (Bing UHD & Spotlight) shine best on scenic/daily categories
                if ((src == WallpaperSource.BING_UHD || src == WallpaperSource.SPOTLIGHT) &&
                    !category.includeEditorialFeeds
                ) {
                    return@filter false
                }
                true
            }
        }

        val perSourceResults: List<List<WallpaperItem>> = coroutineScope {
            targets.map { src ->
                async {
                    runCatching {
                        when (src) {
                            WallpaperSource.WALLHAVEN -> fetchFromWallhaven(
                                category, device, matchDeviceOrientation, seed, page
                            )
                            WallpaperSource.REDDIT_HD -> fetchFromReddit(
                                category, device, matchDeviceOrientation, seed
                            )
                            WallpaperSource.BING_UHD -> fetchFromBingUhd(category, seed)
                            WallpaperSource.SPOTLIGHT -> fetchFromSpotlight(category, seed)
                            WallpaperSource.UNSPLASH -> fetchFromUnsplash(
                                category, device, matchDeviceOrientation, seed, settings.unsplashAccessKey
                            )
                            WallpaperSource.PIXABAY -> fetchFromPixabay(
                                category, device, matchDeviceOrientation, seed, settings.pixabayApiKey
                            )
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }

        val blended = interleaveAndDeduplicate(perSourceResults, seed)
        if (blended.isEmpty()) curatedFallback(category, seed) else blended
    }

    private fun interleaveAndDeduplicate(
        lists: List<List<WallpaperItem>>,
        seed: String
    ): List<WallpaperItem> {
        val nonEmpty = lists.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return emptyList()
        val result = mutableListOf<WallpaperItem>()
        val seenUrls = hashSetOf<String>()
        val maxLen = nonEmpty.maxOf { it.size }
        for (i in 0 until maxLen) {
            for (list in nonEmpty) {
                if (i < list.size) {
                    val item = list[i]
                    if (seenUrls.add(item.fullUrl)) {
                        result.add(item)
                    }
                }
            }
        }
        // Light deterministic daily shuffle on the blended result after index 0
        if (result.size > 4) {
            val hero = result.first()
            val rest = result.drop(1).shuffled(Random(seed.hashCode()))
            return listOf(hero) + rest
        }
        return result
    }

    // 1. WALLHAVEN (Free, keyless 4K/5K/8K hub)
    private fun fetchFromWallhaven(
        category: WallpaperCategory,
        device: DeviceDisplayInfo,
        matchDeviceOrientation: Boolean,
        seed: String,
        page: Int
    ): List<WallpaperItem> {
        val urlBuilder = "https://wallhaven.cc/api/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("purity", "100")
            .addQueryParameter("categories", category.wallhavenCategories)
            .addQueryParameter("sorting", "random")
            .addQueryParameter("seed", seed)
            .addQueryParameter("atleast", if (matchDeviceOrientation) "1080x1920" else "1920x1080")
            .addQueryParameter("page", page.toString())

        if (category.id != "daily_drop") {
            urlBuilder.addQueryParameter("q", category.query)
        }
        if (matchDeviceOrientation) {
            urlBuilder.addQueryParameter("ratios", device.suggestedWallhavenRatio)
        }

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "LuminaWall-Android/2.0")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val root = JSONObject(response.body?.string().orEmpty())
            val data = root.optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<WallpaperItem>()
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val path = obj.optString("path")
                val thumbs = obj.optJSONObject("thumbs")
                val thumb = thumbs?.optString("large").takeUnless { it.isNullOrBlank() }
                    ?: thumbs?.optString("original").orEmpty()
                if (id.isBlank() || path.isBlank()) continue

                val colorsArr = obj.optJSONArray("colors")
                val colors = mutableListOf<String>()
                if (colorsArr != null) {
                    for (c in 0 until colorsArr.length()) colors.add(colorsArr.optString(c))
                }

                list.add(
                    WallpaperItem(
                        id = "wh_$id",
                        fullUrl = path,
                        thumbUrl = thumb.ifBlank { path },
                        width = obj.optInt("dimension_x", 2160),
                        height = obj.optInt("dimension_y", 3840),
                        fileSizeBytes = obj.optLong("file_size", 2_400_000L),
                        fileType = obj.optString("file_type", "image/jpeg"),
                        categoryName = category.title,
                        colors = colors.ifEmpty { listOf("#7C5CFF", "#22D3EE", "#0B0E18") },
                        favoritesCount = obj.optInt("favorites", 120),
                        source = WallpaperSource.WALLHAVEN,
                        title = "${category.title} #$id"
                    )
                )
            }
            return list
        }
    }

    // 2. REDDIT HD COMMUNITIES (Free, keyless r/Amoledbackgrounds, r/EarthPorn, r/wallpapers, etc.)
    private fun fetchFromReddit(
        category: WallpaperCategory,
        device: DeviceDisplayInfo,
        matchDeviceOrientation: Boolean,
        seed: String
    ): List<WallpaperItem> {
        val timeframe = when (kotlin.math.abs(seed.hashCode()) % 3) {
            0 -> "week"
            1 -> "month"
            else -> "year"
        }
        val url = "https://www.reddit.com/r/${category.subreddits}/top.json?t=$timeframe&limit=35&raw_json=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "android:com.luminawall.app:v2.0.0 (by /u/luminawall_client)")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val root = JSONObject(response.body?.string().orEmpty())
            val children = root.optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
            val wantPortrait = device.heightPx >= device.widthPx
            val items = mutableListOf<WallpaperItem>()

            for (i in 0 until children.length()) {
                val post = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                if (post.optBoolean("over_18", false)) continue
                if (post.optBoolean("is_gallery", false)) continue

                val rawUrl = post.optString("url_overridden_by_dest").ifBlank { post.optString("url") }
                val isDirectImage = rawUrl.endsWith(".jpg", true) ||
                    rawUrl.endsWith(".jpeg", true) ||
                    rawUrl.endsWith(".png", true) ||
                    post.optString("post_hint") == "image"
                if (!isDirectImage || !rawUrl.startsWith("https://")) continue

                val previewImages = post.optJSONObject("preview")?.optJSONArray("images")
                val firstPreview = previewImages?.optJSONObject(0)
                val sourceObj = firstPreview?.optJSONObject("source")
                val width = sourceObj?.optInt("width", 0) ?: 0
                val height = sourceObj?.optInt("height", 0) ?: 0
                if (maxOf(width, height) < 1080) continue

                if (matchDeviceOrientation && category.id != "daily_drop") {
                    val isImgPortrait = height >= width
                    if (wantPortrait && !isImgPortrait && category.id == "amoled") continue
                }

                // Pick crisp medium preview thumbnail (~640px wide) for smooth grid scrolling
                var thumbUrl = rawUrl
                val resolutions = firstPreview?.optJSONArray("resolutions")
                if (resolutions != null && resolutions.length() > 0) {
                    val midIdx = (resolutions.length() - 1).coerceAtMost(3)
                    val candidate = resolutions.optJSONObject(midIdx)?.optString("url").orEmpty()
                    if (candidate.startsWith("https://")) thumbUrl = candidate
                }

                val sub = post.optString("subreddit", "wallpapers")
                val author = post.optString("author", "")
                val title = post.optString("title", category.title).take(60)
                val extMime = if (rawUrl.endsWith(".png", true)) "image/png" else "image/jpeg"

                items.add(
                    WallpaperItem(
                        id = "rd_${post.optString("id")}",
                        fullUrl = rawUrl,
                        thumbUrl = thumbUrl,
                        width = width,
                        height = height,
                        fileSizeBytes = 0L,
                        fileType = extMime,
                        categoryName = category.title,
                        colors = listOf("#FF5722", "#7C5CFF", "#0B0E18"),
                        favoritesCount = post.optInt("ups", 250),
                        source = WallpaperSource.REDDIT_HD,
                        title = title,
                        author = if (author.isNotBlank()) "u/$author • r/$sub" else "r/$sub"
                    )
                )
            }
            return items.shuffled(Random(seed.hashCode())).take(14)
        }
    }

    // 3. BING 4K UHD PHOTO OF THE DAY (Free, keyless Microsoft UHD feed)
    private fun fetchFromBingUhd(category: WallpaperCategory, seed: String): List<WallpaperItem> {
        val markets = listOf("en-US", "en-IN", "ja-JP")
        val seen = hashSetOf<String>()
        val items = mutableListOf<WallpaperItem>()

        for (mkt in markets) {
            val url = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=$mkt&uhd=1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android 16; LuminaWall/2.0)")
                .build()

            runCatching {
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val root = JSONObject(response.body?.string().orEmpty())
                    val images = root.optJSONArray("images") ?: return@use
                    for (i in 0 until images.length()) {
                        val img = images.optJSONObject(i) ?: continue
                        val urlBase = img.optString("urlbase")
                        if (urlBase.isBlank() || !seen.add(urlBase)) continue

                        val fullUhd = "https://www.bing.com${urlBase}_UHD.jpg"
                        val thumb = "https://www.bing.com${urlBase}_800x480.jpg"
                        val title = img.optString("title", "Bing UHD Photo")
                        val copyright = img.optString("copyright", "Microsoft Bing")

                        items.add(
                            WallpaperItem(
                                id = "bing_${img.optString("hsh").ifBlank { urlBase.hashCode().toString() }}",
                                fullUrl = fullUhd,
                                thumbUrl = thumb,
                                width = 3840,
                                height = 2160,
                                fileSizeBytes = 0L,
                                fileType = "image/jpeg",
                                categoryName = category.title,
                                colors = listOf("#00A4EF", "#22D3EE", "#0F172A"),
                                favoritesCount = 500 + i * 25,
                                source = WallpaperSource.BING_UHD,
                                title = title,
                                author = copyright.substringBefore("(").trim()
                            )
                        )
                    }
                }
            }
        }
        return items.shuffled(Random(seed.hashCode())).take(12)
    }

    // 4. WINDOWS SPOTLIGHT EDITORIAL WALLPAPERS (Free, keyless via Peapix Spotlight feed)
    private fun fetchFromSpotlight(category: WallpaperCategory, seed: String): List<WallpaperItem> {
        val req = Request.Builder()
            .url("https://peapix.com/spotlight/feed?n=10")
            .header("User-Agent", "LuminaWall-Android/2.0")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val arr = JSONArray(response.body?.string().orEmpty())
            val items = mutableListOf<WallpaperItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val full = obj.optString("fullUrl").ifBlank { obj.optString("imageUrl") }
                val thumb = obj.optString("thumbUrl").ifBlank { full }
                if (full.isBlank()) continue

                items.add(
                    WallpaperItem(
                        id = "spot_${full.hashCode()}",
                        fullUrl = full,
                        thumbUrl = thumb,
                        width = 3840,
                        height = 2160,
                        fileSizeBytes = 0L,
                        fileType = "image/jpeg",
                        categoryName = category.title,
                        colors = listOf("#38BDF8", "#818CF8", "#0F172A"),
                        favoritesCount = 420 + i * 19,
                        source = WallpaperSource.SPOTLIGHT,
                        title = obj.optString("title", "Windows Spotlight"),
                        author = obj.optString("copyright", "Windows Spotlight")
                    )
                )
            }
            return items.shuffled(Random(seed.hashCode()))
        }
    }

    // 5. UNSPLASH (Optional Free Developer Access Key -> 9.2M+ pro photos)
    private fun fetchFromUnsplash(
        category: WallpaperCategory,
        device: DeviceDisplayInfo,
        matchDeviceOrientation: Boolean,
        seed: String,
        accessKey: String
    ): List<WallpaperItem> {
        if (accessKey.isBlank()) return emptyList()
        val page = (kotlin.math.abs(seed.hashCode()) % 5) + 1
        val orientation = if (device.heightPx >= device.widthPx) "portrait" else "landscape"
        val urlBuilder = "https://api.unsplash.com/search/photos".toHttpUrl().newBuilder()
            .addQueryParameter("query", if (category.id == "daily_drop") "wallpaper 4k aesthetic" else category.query)
            .addQueryParameter("per_page", "20")
            .addQueryParameter("page", page.toString())
        if (matchDeviceOrientation) {
            urlBuilder.addQueryParameter("orientation", orientation)
        }

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("Authorization", "Client-ID ${accessKey.trim()}")
            .header("Accept-Version", "v1")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val root = JSONObject(response.body?.string().orEmpty())
            val results = root.optJSONArray("results") ?: return emptyList()
            val items = mutableListOf<WallpaperItem>()
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val urls = obj.optJSONObject("urls") ?: continue
                val full = urls.optString("full").ifBlank { urls.optString("raw") }
                val thumb = urls.optString("regular").ifBlank { full }
                if (full.isBlank()) continue

                val color = obj.optString("color", "#7C5CFF")
                val user = obj.optJSONObject("user")?.optString("name", "Unsplash") ?: "Unsplash"
                val desc = obj.optString("alt_description").ifBlank { category.title }

                items.add(
                    WallpaperItem(
                        id = "un_${obj.optString("id")}",
                        fullUrl = full,
                        thumbUrl = thumb,
                        width = obj.optInt("width", 3000),
                        height = obj.optInt("height", 4000),
                        fileSizeBytes = 0L,
                        fileType = "image/jpeg",
                        categoryName = category.title,
                        colors = listOf(color, "#22D3EE", "#0B0E18"),
                        favoritesCount = obj.optInt("likes", 300),
                        source = WallpaperSource.UNSPLASH,
                        title = desc.replaceFirstChar { it.uppercase() }.take(60),
                        author = "Photo by $user on Unsplash"
                    )
                )
            }
            return items
        }
    }

    // 6. PIXABAY (Optional Free API Key -> Millions of free high-res artwork & photography)
    private fun fetchFromPixabay(
        category: WallpaperCategory,
        device: DeviceDisplayInfo,
        matchDeviceOrientation: Boolean,
        seed: String,
        apiKey: String
    ): List<WallpaperItem> {
        if (apiKey.isBlank()) return emptyList()
        val page = (kotlin.math.abs(seed.hashCode()) % 4) + 1
        val orientation = if (device.heightPx >= device.widthPx) "vertical" else "horizontal"
        val cleanQuery = if (category.id == "daily_drop") "wallpaper landscape" else {
            category.query.split(" ").take(3).joinToString("+")
        }
        val urlBuilder = "https://pixabay.com/api/".toHttpUrl().newBuilder()
            .addQueryParameter("key", apiKey.trim())
            .addQueryParameter("q", cleanQuery)
            .addQueryParameter("image_type", "photo")
            .addQueryParameter("safesearch", "true")
            .addQueryParameter("min_width", "1920")
            .addQueryParameter("per_page", "20")
            .addQueryParameter("page", page.toString())
        if (matchDeviceOrientation) {
            urlBuilder.addQueryParameter("orientation", orientation)
        }

        val req = Request.Builder().url(urlBuilder.build()).build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val root = JSONObject(response.body?.string().orEmpty())
            val hits = root.optJSONArray("hits") ?: return emptyList()
            val items = mutableListOf<WallpaperItem>()
            for (i in 0 until hits.length()) {
                val obj = hits.optJSONObject(i) ?: continue
                val full = obj.optString("largeImageURL")
                val thumb = obj.optString("webformatURL").ifBlank { full }
                if (full.isBlank()) continue

                items.add(
                    WallpaperItem(
                        id = "px_${obj.optLong("id")}",
                        fullUrl = full,
                        thumbUrl = thumb,
                        width = obj.optInt("imageWidth", 2560),
                        height = obj.optInt("imageHeight", 1440),
                        fileSizeBytes = obj.optLong("imageSize", 0L),
                        fileType = "image/jpeg",
                        categoryName = category.title,
                        colors = listOf("#10B981", "#7C5CFF", "#0B0E18"),
                        favoritesCount = obj.optInt("likes", 150),
                        source = WallpaperSource.PIXABAY,
                        title = obj.optString("tags", category.title).take(55),
                        author = "By ${obj.optString("user", "Pixabay")} on Pixabay"
                    )
                )
            }
            return items
        }
    }

    private fun curatedFallback(category: WallpaperCategory, seed: String): List<WallpaperItem> {
        val baseIds = listOf(
            10, 11, 14, 15, 16, 17, 28, 29, 37, 42, 48, 54,
            57, 65, 76, 84, 96, 103, 110, 119, 128, 134, 142, 164
        )
        val rng = Random(seed.hashCode() + category.id.hashCode())
        return baseIds.shuffled(rng).take(12).mapIndexed { idx, picId ->
            WallpaperItem(
                id = "curated_${category.id}_${picId}_$idx",
                fullUrl = "https://picsum.photos/id/$picId/2160/3840",
                thumbUrl = "https://picsum.photos/id/$picId/720/1280",
                width = 2160,
                height = 3840,
                fileSizeBytes = 3_100_000L,
                fileType = "image/jpeg",
                categoryName = category.title,
                colors = listOf("#7C5CFF", "#22D3EE", "#0F172A"),
                favoritesCount = 240 + (picId * 7),
                source = WallpaperSource.WALLHAVEN,
                title = "${category.title} Curated #$picId"
            )
        }
    }

    // --- Source Settings Persistence ---

    fun getSourceSettings(): SourceSettings {
        val savedIds = prefs.getStringSet("enabled_sources", null)
        val enabled = if (savedIds.isNullOrEmpty()) {
            WallpaperSource.defaultEnabled
        } else {
            savedIds.mapNotNull { WallpaperSource.fromId(it) }.toSet()
                .ifEmpty { WallpaperSource.defaultEnabled }
        }
        return SourceSettings(
            enabledSources = enabled,
            unsplashAccessKey = prefs.getString("unsplash_access_key", "") ?: "",
            pixabayApiKey = prefs.getString("pixabay_api_key", "") ?: ""
        )
    }

    fun saveSourceSettings(settings: SourceSettings) {
        prefs.edit()
            .putStringSet("enabled_sources", settings.enabledSources.map { it.id }.toSet())
            .putString("unsplash_access_key", settings.unsplashAccessKey.trim())
            .putString("pixabay_api_key", settings.pixabayApiKey.trim())
            .apply()
    }

    // --- Favorites Persistence ---

    fun getFavorites(): List<WallpaperItem> {
        val raw = prefs.getString("favorites_json", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val result = mutableListOf<WallpaperItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val cols = mutableListOf<String>()
            val cArr = o.optJSONArray("colors")
            if (cArr != null) {
                for (j in 0 until cArr.length()) cols.add(cArr.optString(j))
            }
            val src = WallpaperSource.fromId(o.optString("source", "wallhaven")) ?: WallpaperSource.WALLHAVEN
            result.add(
                WallpaperItem(
                    id = o.optString("id"),
                    fullUrl = o.optString("fullUrl"),
                    thumbUrl = o.optString("thumbUrl"),
                    width = o.optInt("width", 2160),
                    height = o.optInt("height", 3840),
                    fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                    fileType = o.optString("fileType", "image/jpeg"),
                    categoryName = o.optString("categoryName", "Curated"),
                    colors = cols.ifEmpty { listOf("#7C5CFF", "#22D3EE") },
                    favoritesCount = o.optInt("favoritesCount", 0),
                    source = src,
                    title = o.optString("title", ""),
                    author = o.optString("author", "")
                )
            )
        }
        return result
    }

    fun toggleFavorite(item: WallpaperItem): List<WallpaperItem> {
        val current = getFavorites().toMutableList()
        val existing = current.indexOfFirst { it.id == item.id }
        if (existing >= 0) {
            current.removeAt(existing)
        } else {
            current.add(0, item)
        }
        val arr = JSONArray()
        current.forEach { w ->
            val obj = JSONObject().apply {
                put("id", w.id)
                put("fullUrl", w.fullUrl)
                put("thumbUrl", w.thumbUrl)
                put("width", w.width)
                put("height", w.height)
                put("fileSizeBytes", w.fileSizeBytes)
                put("fileType", w.fileType)
                put("categoryName", w.categoryName)
                put("favoritesCount", w.favoritesCount)
                put("colors", JSONArray(w.colors))
                put("source", w.source.id)
                put("title", w.title)
                put("author", w.author)
            }
            arr.put(obj)
        }
        prefs.edit().putString("favorites_json", arr.toString()).apply()
        return current
    }

    // --- Auto Daily Wallpaper Settings ---

    fun getAutoConfig(): AutoWallpaperConfig {
        val cats = prefs.getStringSet("auto_categories", null)
            ?.takeIf { it.isNotEmpty() }
            ?: setOf("daily_drop", "amoled", "nature", "space")

        val targetName = prefs.getString("auto_target", WallpaperTarget.BOTH.name)
        val intervalName = prefs.getString("auto_interval", AutoInterval.DAILY.name)

        return AutoWallpaperConfig(
            enabled = prefs.getBoolean("auto_enabled", false),
            target = runCatching { WallpaperTarget.valueOf(targetName!!) }.getOrDefault(WallpaperTarget.BOTH),
            interval = runCatching { AutoInterval.valueOf(intervalName!!) }.getOrDefault(AutoInterval.DAILY),
            selectedCategoryIds = cats,
            wifiOnly = prefs.getBoolean("auto_wifi_only", true),
            matchDeviceOrientation = prefs.getBoolean("auto_match_orientation", true),
            lastAppliedTimestamp = prefs.getLong("auto_last_applied_ts", 0L),
            lastAppliedTitle = prefs.getString("auto_last_applied_title", "") ?: ""
        )
    }

    fun saveAutoConfig(config: AutoWallpaperConfig) {
        prefs.edit()
            .putBoolean("auto_enabled", config.enabled)
            .putString("auto_target", config.target.name)
            .putString("auto_interval", config.interval.name)
            .putStringSet("auto_categories", config.selectedCategoryIds)
            .putBoolean("auto_wifi_only", config.wifiOnly)
            .putBoolean("auto_match_orientation", config.matchDeviceOrientation)
            .putLong("auto_last_applied_ts", config.lastAppliedTimestamp)
            .putString("auto_last_applied_title", config.lastAppliedTitle)
            .apply()
    }

    fun pickRandomCategoryForAuto(config: AutoWallpaperConfig): WallpaperCategory {
        val pool = config.selectedCategoryIds.ifEmpty { setOf("daily_drop") }.toList()
        val chosenId = pool[Random.nextInt(pool.size)]
        return FamousCategories.byId(chosenId)
    }
}
