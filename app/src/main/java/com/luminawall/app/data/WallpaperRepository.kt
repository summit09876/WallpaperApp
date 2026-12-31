package com.luminawall.app.data

import android.content.Context
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.AutoWallpaperConfig
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.FeedQuery
import com.luminawall.app.model.FeedResult
import com.luminawall.app.model.OrientationFilter
import com.luminawall.app.model.SortOrder
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperHistoryEntry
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

class WallpaperRepository(context: Context) {

    private val prefs = context.getSharedPreferences("luminawall_prefs_v3", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    // In-memory Reddit pagination cursors per category/sort key
    private val redditCursors = ConcurrentHashMap<String, String>()

    fun generateSeed(salt: Int = 0): String {
        val dayKey = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE).toLong()
        val combined = dayKey * 31L + salt * 7919L + (if (salt > 0) System.nanoTime() and 0xFFFF else 0L)
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val rng = Random(combined)
        return (1..6).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }

    /**
     * Fetches genuinely matching wallpapers from all active sources, applies strict
     * deduplication + seen-history de-prioritization, and reports accurate source stats.
     */
    suspend fun fetchFeed(
        query: FeedQuery,
        device: DeviceDisplayInfo,
        prioritizeUnseen: Boolean = true
    ): FeedResult = withContext(Dispatchers.IO) {
        val settings = getSourceSettings()
        val isSearching = query.isSearching
        val seed = query.seed.ifBlank { generateSeed(query.page) }

        val targets: List<WallpaperSource> = if (query.sourceFilter != null) {
            listOf(query.sourceFilter)
        } else {
            WallpaperSource.entries.filter { src ->
                if (!settings.isEffectivelyEnabled(src)) return@filter false
                // Never pollute keyword search or non-editorial categories with generic daily feeds
                if (src == WallpaperSource.BING_UHD || src == WallpaperSource.SPOTLIGHT) {
                    if (isSearching || query.colorFilter != null || !query.category.includeEditorialFeeds) {
                        return@filter false
                    }
                }
                true
            }
        }

        val errors = ConcurrentHashMap<WallpaperSource, String>()

        val perSourceResults: List<Pair<WallpaperSource, List<WallpaperItem>>> = coroutineScope {
            targets.map { src ->
                async {
                    try {
                        val list = when (src) {
                            WallpaperSource.WALLHAVEN -> fetchFromWallhaven(query, device, seed, settings.wallhavenApiKey)
                            WallpaperSource.REDDIT_HD -> fetchFromReddit(query, device, seed)
                            WallpaperSource.BING_UHD -> fetchFromBingUhd(query, seed)
                            WallpaperSource.SPOTLIGHT -> fetchFromSpotlight(query, seed)
                            WallpaperSource.UNSPLASH -> fetchFromUnsplash(query, device, settings.unsplashAccessKey)
                            WallpaperSource.PIXABAY -> fetchFromPixabay(query, device, settings.pixabayApiKey)
                        }
                        src to list
                    } catch (e: Exception) {
                        errors[src] = e.localizedMessage ?: "Network error"
                        src to emptyList()
                    }
                }
            }.awaitAll()
        }

        val stats = perSourceResults.associate { it.first to it.second.size }
        val nonEmpty = perSourceResults.map { it.second }.filter { it.isNotEmpty() }
        val blended = interleaveAndDeduplicate(nonEmpty)

        val ordered = if (prioritizeUnseen && blended.size > 4) {
            val seen = getSeenIds()
            val unseen = blended.filterNot { seen.contains(it.id) }
            val alreadySeen = blended.filter { seen.contains(it.id) }
            // Keep unseen first so shuffles & reloads always surface fresh wallpapers
            val rng = if (query.sortOrder == SortOrder.RANDOM) Random(seed.hashCode()) else null
            val freshPart = if (rng != null) unseen.shuffled(rng) else unseen
            val stalePart = if (rng != null) alreadySeen.shuffled(rng) else alreadySeen
            freshPart + stalePart
        } else {
            blended
        }

        // Persist newly returned top batch IDs into rolling seen history on page 1 shuffles
        if (query.page == 1 && ordered.isNotEmpty()) {
            markSeen(ordered.take(12).map { it.id })
        }

        val hasMore = (stats[WallpaperSource.WALLHAVEN] ?: 0) >= 12 ||
            (stats[WallpaperSource.REDDIT_HD] ?: 0) >= 10 ||
            (stats[WallpaperSource.UNSPLASH] ?: 0) >= 12 ||
            (stats[WallpaperSource.PIXABAY] ?: 0) >= 12

        val errorSummary = if (ordered.isEmpty()) {
            if (errors.isNotEmpty()) {
                "Could not reach wallpaper sources (${errors.keys.joinToString { it.badge }}). Check your internet connection and tap Retry."
            } else if (isSearching || query.colorFilter != null) {
                "No wallpapers matched that exact filter. Try a broader term, clear the color filter, or switch Orientation to All Ratios."
            } else {
                "No wallpapers returned for ${query.category.title} right now. Tap Retry or enable more sources."
            }
        } else null

        FeedResult(
            items = ordered,
            hasMore = hasMore,
            errorSummary = errorSummary,
            sourceStats = stats
        )
    }

    /**
     * Fetches lightweight real photography thumbnails for Collections screen cards.
     */
    suspend fun fetchCategoryCovers(): Map<String, String> = withContext(Dispatchers.IO) {
        val cached = loadCachedCovers()
        if (cached.size >= FamousCategories.all.size) return@withContext cached

        val settings = getSourceSettings()
        val fetched = ConcurrentHashMap<String, String>(cached)

        coroutineScope {
            FamousCategories.all.filterNot { fetched.containsKey(it.id) }.map { cat ->
                async {
                    runCatching {
                        val urlBuilder = "https://wallhaven.cc/api/v1/search".toHttpUrl().newBuilder()
                            .addQueryParameter("purity", "100")
                            .addQueryParameter("categories", cat.wallhavenCategories)
                            .addQueryParameter("sorting", "toplist")
                            .addQueryParameter("topRange", "1M")
                            .addQueryParameter("ratios", "portrait")
                            .addQueryParameter("page", "1")
                        if (cat.wallhavenQuery.isNotBlank()) {
                            urlBuilder.addQueryParameter("q", cat.wallhavenQuery)
                        }
                        if (settings.wallhavenApiKey.isNotBlank()) {
                            urlBuilder.addQueryParameter("apikey", settings.wallhavenApiKey.trim())
                        }
                        val req = Request.Builder()
                            .url(urlBuilder.build())
                            .header("User-Agent", "LuminaWall-Android/3.0")
                            .build()
                        client.newCall(req).execute().use { res ->
                            if (!res.isSuccessful) return@use
                            val data = JSONObject(res.body?.string().orEmpty()).optJSONArray("data") ?: return@use
                            if (data.length() > 0) {
                                val first = data.optJSONObject(0)
                                val thumbs = first?.optJSONObject("thumbs")
                                val cover = thumbs?.optString("large").takeUnless { it.isNullOrBlank() }
                                    ?: thumbs?.optString("original").orEmpty()
                                if (cover.isNotBlank()) fetched[cat.id] = cover
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        saveCachedCovers(fetched)
        fetched.toMap()
    }

    private fun interleaveAndDeduplicate(lists: List<List<WallpaperItem>>): List<WallpaperItem> {
        if (lists.isEmpty()) return emptyList()
        val result = mutableListOf<WallpaperItem>()
        val seenKeys = hashSetOf<String>()
        val maxLen = lists.maxOf { it.size }
        for (i in 0 until maxLen) {
            for (list in lists) {
                if (i < list.size) {
                    val item = list[i]
                    val normalizedUrl = item.fullUrl.substringBefore("?").lowercase()
                    if (seenKeys.add(item.id) && seenKeys.add(normalizedUrl)) {
                        result.add(item)
                    }
                }
            }
        }
        return result
    }

    // -------------------------------------------------------------------------
    // 1. WALLHAVEN (Primary 4K/5K/8K engine with strict-to-relaxed retry)
    // -------------------------------------------------------------------------
    private fun fetchFromWallhaven(
        query: FeedQuery,
        device: DeviceDisplayInfo,
        seed: String,
        apiKey: String
    ): List<WallpaperItem> {
        val ratioParam = resolveWallhavenRatio(query.orientationFilter, device)
        val minRes = resolveWallhavenMinRes(query.orientationFilter, device)

        val primaryQuery = if (query.isSearching) {
            query.searchQuery.trim()
        } else {
            query.category.wallhavenQuery
        }

        // First attempt: strict match (exact ratio + min resolution + category/search query)
        var results = executeWallhavenCall(
            q = primaryQuery,
            categories = if (query.isSearching) "110" else query.category.wallhavenCategories,
            sortOrder = query.sortOrder,
            ratio = ratioParam,
            minRes = minRes,
            colorHex = query.colorFilter?.hex,
            page = query.page,
            seed = seed,
            apiKey = apiKey,
            fallbackTitle = if (query.isSearching) query.searchQuery else query.category.title
        )

        // Second attempt: relax ratio filter if strict screen match returned too few
        if (results.size < 6 && ratioParam != null) {
            val relaxed = executeWallhavenCall(
                q = primaryQuery,
                categories = if (query.isSearching) "110" else query.category.wallhavenCategories,
                sortOrder = query.sortOrder,
                ratio = null,
                minRes = null,
                colorHex = query.colorFilter?.hex,
                page = query.page,
                seed = seed,
                apiKey = apiKey,
                fallbackTitle = if (query.isSearching) query.searchQuery else query.category.title
            )
            results = interleaveAndDeduplicate(listOf(results, relaxed))
        }

        // Third attempt: use single fallback keyword if category OR query was still too narrow
        if (results.size < 4 && !query.isSearching && query.category.wallhavenFallbackQuery.isNotBlank()
            && query.category.wallhavenFallbackQuery != primaryQuery
        ) {
            val broader = executeWallhavenCall(
                q = query.category.wallhavenFallbackQuery,
                categories = query.category.wallhavenCategories,
                sortOrder = query.sortOrder,
                ratio = null,
                minRes = null,
                colorHex = query.colorFilter?.hex,
                page = query.page,
                seed = seed,
                apiKey = apiKey,
                fallbackTitle = query.category.title
            )
            results = interleaveAndDeduplicate(listOf(results, broader))
        }

        return results
    }

    private fun executeWallhavenCall(
        q: String,
        categories: String,
        sortOrder: SortOrder,
        ratio: String?,
        minRes: String?,
        colorHex: String?,
        page: Int,
        seed: String,
        apiKey: String,
        fallbackTitle: String
    ): List<WallpaperItem> {
        val urlBuilder = "https://wallhaven.cc/api/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("purity", "100")
            .addQueryParameter("categories", categories)
            .addQueryParameter("sorting", sortOrder.wallhavenSort)
            .addQueryParameter("page", page.toString())

        if (sortOrder.wallhavenSort == "random") {
            urlBuilder.addQueryParameter("seed", seed)
        }
        if (sortOrder.wallhavenTopRange != null) {
            urlBuilder.addQueryParameter("topRange", sortOrder.wallhavenTopRange)
        }
        if (q.isNotBlank()) {
            urlBuilder.addQueryParameter("q", q)
        }
        if (ratio != null) {
            urlBuilder.addQueryParameter("ratios", ratio)
        }
        if (minRes != null) {
            urlBuilder.addQueryParameter("atleast", minRes)
        }
        if (!colorHex.isNullOrBlank()) {
            urlBuilder.addQueryParameter("colors", colorHex)
        }
        if (apiKey.isNotBlank()) {
            urlBuilder.addQueryParameter("apikey", apiKey.trim())
        }

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "LuminaWall-Android/3.0")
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
                    for (c in 0 until colorsArr.length()) {
                        val hex = colorsArr.optString(c)
                        if (hex.isNotBlank()) colors.add(hex)
                    }
                }

                list.add(
                    WallpaperItem(
                        id = "wh_$id",
                        fullUrl = path,
                        thumbUrl = thumb.ifBlank { path },
                        width = obj.optInt("dimension_x", 0),
                        height = obj.optInt("dimension_y", 0),
                        fileSizeBytes = obj.optLong("file_size", 0L),
                        fileType = obj.optString("file_type", "image/jpeg"),
                        categoryName = fallbackTitle,
                        colors = colors.ifEmpty { listOf("#7C5CFF", "#22D3EE", "#0B0E18") },
                        favoritesCount = obj.optInt("favorites", 0),
                        source = WallpaperSource.WALLHAVEN,
                        title = "${fallbackTitle.replaceFirstChar { it.uppercase() }} #$id",
                        author = "Wallhaven • ${obj.optString("category", "General").replaceFirstChar { it.uppercase() }}",
                        sourcePageUrl = obj.optString("url", "https://wallhaven.cc/w/$id")
                    )
                )
            }
            return list
        }
    }

    private fun resolveWallhavenRatio(orientation: OrientationFilter, device: DeviceDisplayInfo): String? {
        return when (orientation) {
            OrientationFilter.AUTO -> device.suggestedWallhavenRatio
            OrientationFilter.PORTRAIT -> "portrait"
            OrientationFilter.LANDSCAPE -> "landscape"
            OrientationFilter.ANY -> null
        }
    }

    private fun resolveWallhavenMinRes(orientation: OrientationFilter, device: DeviceDisplayInfo): String? {
        return when (orientation) {
            OrientationFilter.AUTO -> if (device.heightPx >= device.widthPx) "1080x1920" else "1920x1080"
            OrientationFilter.PORTRAIT -> "1080x1920"
            OrientationFilter.LANDSCAPE -> "1920x1080"
            OrientationFilter.ANY -> null
        }
    }

    // -------------------------------------------------------------------------
    // 2. REDDIT HD COMMUNITIES (Pagination cursor + HTML entity decode)
    // -------------------------------------------------------------------------
    private fun fetchFromReddit(
        query: FeedQuery,
        device: DeviceDisplayInfo,
        seed: String
    ): List<WallpaperItem> {
        val cursorKey = "${query.category.id}_${query.sortOrder.name}_${query.searchQuery}"
        if (query.page == 1) {
            redditCursors.remove(cursorKey)
        }
        val afterToken = if (query.page > 1) redditCursors[cursorKey] else null

        val urlBuilder = if (query.isSearching) {
            "https://www.reddit.com/r/wallpapers+MobileWallpaper+Amoledbackgrounds+EarthPorn/search.json"
                .toHttpUrl().newBuilder()
                .addQueryParameter("q", query.searchQuery.trim())
                .addQueryParameter("restrict_sr", "1")
                .addQueryParameter("sort", if (query.sortOrder == SortOrder.LATEST) "new" else "top")
                .addQueryParameter("t", "year")
                .addQueryParameter("limit", "40")
                .addQueryParameter("raw_json", "1")
        } else {
            val sortSegment = query.sortOrder.redditSort
            "https://www.reddit.com/r/${query.category.subreddits}/$sortSegment.json"
                .toHttpUrl().newBuilder()
                .addQueryParameter("limit", "40")
                .addQueryParameter("raw_json", "1")
                .apply {
                    if (sortSegment == "top") {
                        val cycleTimes = listOf("month", "year", "week", "all")
                        val tVal = if (query.sortOrder == SortOrder.RANDOM) {
                            cycleTimes[abs(seed.hashCode()) % cycleTimes.size]
                        } else {
                            query.sortOrder.redditTime
                        }
                        addQueryParameter("t", tVal)
                    }
                }
        }

        if (!afterToken.isNullOrBlank()) {
            urlBuilder.addQueryParameter("after", afterToken)
        }

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "android:com.luminawall.app:v3.0.0 (by /u/luminawall_studio)")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val dataObj = JSONObject(response.body?.string().orEmpty()).optJSONObject("data") ?: return emptyList()
            val nextAfter = dataObj.optString("after", "")
            if (nextAfter.isNotBlank() && nextAfter != "null") {
                redditCursors[cursorKey] = nextAfter
            }

            val children = dataObj.optJSONArray("children") ?: return emptyList()
            val wantPortrait = when (query.orientationFilter) {
                OrientationFilter.AUTO -> device.heightPx >= device.widthPx
                OrientationFilter.PORTRAIT -> true
                OrientationFilter.LANDSCAPE -> false
                OrientationFilter.ANY -> null
            }
            val items = mutableListOf<WallpaperItem>()

            for (i in 0 until children.length()) {
                val post = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                if (post.optBoolean("over_18", false)) continue
                if (post.optBoolean("is_gallery", false)) continue
                if (post.optBoolean("is_video", false)) continue

                val rawUrl = decodeHtmlEntities(
                    post.optString("url_overridden_by_dest").ifBlank { post.optString("url") }
                )
                val isDirectImage = rawUrl.endsWith(".jpg", true) ||
                    rawUrl.endsWith(".jpeg", true) ||
                    rawUrl.endsWith(".png", true) ||
                    rawUrl.endsWith(".webp", true) ||
                    post.optString("post_hint") == "image"
                if (!isDirectImage || !rawUrl.startsWith("https://")) continue

                val previewImages = post.optJSONObject("preview")?.optJSONArray("images")
                val firstPreview = previewImages?.optJSONObject(0)
                val sourceObj = firstPreview?.optJSONObject("source")
                val width = sourceObj?.optInt("width", 0) ?: 0
                val height = sourceObj?.optInt("height", 0) ?: 0
                if (maxOf(width, height) < 1000) continue

                if (wantPortrait != null) {
                    val imgIsPortrait = height >= width
                    // Strict match for Portrait/AMOLED, gentle skip for landscape-only mismatches
                    if (wantPortrait && !imgIsPortrait && query.orientationFilter == OrientationFilter.PORTRAIT) continue
                    if (!wantPortrait && imgIsPortrait && query.orientationFilter == OrientationFilter.LANDSCAPE) continue
                }

                var thumbUrl = rawUrl
                val resolutions = firstPreview?.optJSONArray("resolutions")
                if (resolutions != null && resolutions.length() > 0) {
                    val idx = (resolutions.length() - 1).coerceAtMost(3)
                    val cand = decodeHtmlEntities(resolutions.optJSONObject(idx)?.optString("url").orEmpty())
                    if (cand.startsWith("https://")) thumbUrl = cand
                }

                val sub = post.optString("subreddit", "wallpapers")
                val author = post.optString("author", "")
                val title = decodeHtmlEntities(post.optString("title", query.category.title)).take(68)
                val permalink = post.optString("permalink", "")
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
                        categoryName = if (query.isSearching) query.searchQuery else query.category.title,
                        colors = listOf("#FF5722", "#7C5CFF", "#0B0E18"),
                        favoritesCount = post.optInt("ups", 0),
                        source = WallpaperSource.REDDIT_HD,
                        title = title,
                        author = if (author.isNotBlank()) "u/$author • r/$sub" else "r/$sub",
                        sourcePageUrl = if (permalink.isNotBlank()) "https://www.reddit.com$permalink" else rawUrl
                    )
                )
            }
            return if (query.sortOrder == SortOrder.RANDOM) {
                items.shuffled(Random(seed.hashCode()))
            } else {
                items
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. BING 4K UHD (8 regions x 2 offsets -> 40+ unique global UHD shots)
    // -------------------------------------------------------------------------
    private fun fetchFromBingUhd(query: FeedQuery, seed: String): List<WallpaperItem> {
        val allMarkets = listOf("en-US", "en-IN", "en-GB", "ja-JP", "de-DE", "fr-FR", "en-CA", "en-AU")
        val selectedMarkets = if (query.page == 1) {
            allMarkets.shuffled(Random(seed.hashCode())).take(4)
        } else {
            allMarkets.drop(4)
        }
        val idxOffset = ((query.page - 1) * 7).coerceAtMost(7)
        val seen = hashSetOf<String>()
        val items = mutableListOf<WallpaperItem>()

        for (mkt in selectedMarkets) {
            val url = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=$idxOffset&n=8&mkt=$mkt&uhd=1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android 16; LuminaWall/3.0)")
                .build()

            runCatching {
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val images = JSONObject(response.body?.string().orEmpty()).optJSONArray("images") ?: return@use
                    for (i in 0 until images.length()) {
                        val img = images.optJSONObject(i) ?: continue
                        val urlBase = img.optString("urlbase")
                        if (urlBase.isBlank() || !seen.add(urlBase)) continue

                        val fullUhd = "https://www.bing.com${urlBase}_UHD.jpg"
                        val thumb = "https://www.bing.com${urlBase}_1080x1920.jpg"
                        val fallbackThumb = "https://www.bing.com${urlBase}_800x480.jpg"
                        val title = img.optString("title", "Bing UHD Photo")
                        val copyright = img.optString("copyright", "Microsoft Bing")
                        val infoLink = img.optString("copyrightlink", "https://www.bing.com")

                        items.add(
                            WallpaperItem(
                                id = "bing_${img.optString("hsh").ifBlank { urlBase.hashCode().toString() }}",
                                fullUrl = fullUhd,
                                thumbUrl = if (query.orientationFilter == OrientationFilter.PORTRAIT) thumb else fallbackThumb,
                                width = 3840,
                                height = 2160,
                                fileSizeBytes = 0L,
                                fileType = "image/jpeg",
                                categoryName = query.category.title,
                                colors = listOf("#00A4EF", "#22D3EE", "#0F172A"),
                                favoritesCount = 500 + i * 25,
                                source = WallpaperSource.BING_UHD,
                                title = title,
                                author = copyright.substringBefore("(").trim(),
                                sourcePageUrl = infoLink
                            )
                        )
                    }
                }
            }
        }
        return items.shuffled(Random(seed.hashCode()))
    }

    // -------------------------------------------------------------------------
    // 4. WINDOWS SPOTLIGHT (Expanded n=30 editorial feed)
    // -------------------------------------------------------------------------
    private fun fetchFromSpotlight(query: FeedQuery, seed: String): List<WallpaperItem> {
        if (query.page > 2) return emptyList()
        val req = Request.Builder()
            .url("https://peapix.com/spotlight/feed?n=30")
            .header("User-Agent", "LuminaWall-Android/3.0")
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
                        categoryName = query.category.title,
                        colors = listOf("#38BDF8", "#818CF8", "#0F172A"),
                        favoritesCount = 420 + i * 19,
                        source = WallpaperSource.SPOTLIGHT,
                        title = obj.optString("title", "Windows Spotlight"),
                        author = obj.optString("copyright", "Windows Spotlight"),
                        sourcePageUrl = obj.optString("pageUrl", "https://peapix.com/spotlight")
                    )
                )
            }
            val start = (query.page - 1) * 15
            return items.shuffled(Random(seed.hashCode())).drop(start).take(15)
        }
    }

    // -------------------------------------------------------------------------
    // 5. UNSPLASH (Optional Free Developer Access Key)
    // -------------------------------------------------------------------------
    private fun fetchFromUnsplash(
        query: FeedQuery,
        device: DeviceDisplayInfo,
        accessKey: String
    ): List<WallpaperItem> {
        if (accessKey.isBlank()) return emptyList()
        val searchTerm = if (query.isSearching) query.searchQuery.trim() else query.category.generalQuery
        val orientation = when (query.orientationFilter) {
            OrientationFilter.AUTO -> if (device.heightPx >= device.widthPx) "portrait" else "landscape"
            OrientationFilter.PORTRAIT -> "portrait"
            OrientationFilter.LANDSCAPE -> "landscape"
            OrientationFilter.ANY -> null
        }

        val urlBuilder = "https://api.unsplash.com/search/photos".toHttpUrl().newBuilder()
            .addQueryParameter("query", searchTerm)
            .addQueryParameter("per_page", "24")
            .addQueryParameter("order_by", query.sortOrder.unsplashOrder)
            .addQueryParameter("page", query.page.toString())
        if (orientation != null) {
            urlBuilder.addQueryParameter("orientation", orientation)
        }
        val unsplashColor = mapColorForUnsplash(query.colorFilter?.id)
        if (unsplashColor != null) {
            urlBuilder.addQueryParameter("color", unsplashColor)
        }

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("Authorization", "Client-ID ${accessKey.trim()}")
            .header("Accept-Version", "v1")
            .build()

        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val results = JSONObject(response.body?.string().orEmpty()).optJSONArray("results") ?: return emptyList()
            val items = mutableListOf<WallpaperItem>()
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val urls = obj.optJSONObject("urls") ?: continue
                val full = urls.optString("raw").ifBlank { urls.optString("full") }
                val thumb = urls.optString("regular").ifBlank { full }
                if (full.isBlank()) continue

                val color = obj.optString("color", "#7C5CFF")
                val user = obj.optJSONObject("user")?.optString("name", "Unsplash") ?: "Unsplash"
                val desc = obj.optString("alt_description").ifBlank { obj.optString("description") }
                    .ifBlank { query.category.title }
                val htmlLink = obj.optJSONObject("links")?.optString("html", "") ?: ""

                items.add(
                    WallpaperItem(
                        id = "un_${obj.optString("id")}",
                        fullUrl = if (full.contains("?")) "$full&q=95&fm=jpg" else "$full?q=95&fm=jpg",
                        thumbUrl = thumb,
                        width = obj.optInt("width", 0),
                        height = obj.optInt("height", 0),
                        fileSizeBytes = 0L,
                        fileType = "image/jpeg",
                        categoryName = if (query.isSearching) query.searchQuery else query.category.title,
                        colors = listOf(color, "#22D3EE", "#0B0E18"),
                        favoritesCount = obj.optInt("likes", 0),
                        source = WallpaperSource.UNSPLASH,
                        title = desc.replaceFirstChar { it.uppercase() }.take(64),
                        author = "Photo by $user on Unsplash",
                        sourcePageUrl = htmlLink
                    )
                )
            }
            return items
        }
    }

    // -------------------------------------------------------------------------
    // 6. PIXABAY (Optional Free API Key)
    // -------------------------------------------------------------------------
    private fun fetchFromPixabay(
        query: FeedQuery,
        device: DeviceDisplayInfo,
        apiKey: String
    ): List<WallpaperItem> {
        if (apiKey.isBlank()) return emptyList()
        val searchTerm = if (query.isSearching) query.searchQuery.trim() else query.category.generalQuery
        val orientation = when (query.orientationFilter) {
            OrientationFilter.AUTO -> if (device.heightPx >= device.widthPx) "vertical" else "horizontal"
            OrientationFilter.PORTRAIT -> "vertical"
            OrientationFilter.LANDSCAPE -> "horizontal"
            OrientationFilter.ANY -> "all"
        }

        val urlBuilder = "https://pixabay.com/api/".toHttpUrl().newBuilder()
            .addQueryParameter("key", apiKey.trim())
            .addQueryParameter("q", searchTerm)
            .addQueryParameter("image_type", "photo")
            .addQueryParameter("safesearch", "true")
            .addQueryParameter("order", if (query.sortOrder == SortOrder.LATEST) "latest" else "popular")
            .addQueryParameter("orientation", orientation)
            .addQueryParameter("min_width", "1600")
            .addQueryParameter("per_page", "24")
            .addQueryParameter("page", query.page.toString())

        val req = Request.Builder().url(urlBuilder.build()).build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val hits = JSONObject(response.body?.string().orEmpty()).optJSONArray("hits") ?: return emptyList()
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
                        width = obj.optInt("imageWidth", 0),
                        height = obj.optInt("imageHeight", 0),
                        fileSizeBytes = obj.optLong("imageSize", 0L),
                        fileType = "image/jpeg",
                        categoryName = if (query.isSearching) query.searchQuery else query.category.title,
                        colors = listOf("#10B981", "#7C5CFF", "#0B0E18"),
                        favoritesCount = obj.optInt("likes", 0),
                        source = WallpaperSource.PIXABAY,
                        title = obj.optString("tags", query.category.title).take(58),
                        author = "By ${obj.optString("user", "Pixabay")} on Pixabay",
                        sourcePageUrl = obj.optString("pageURL", "")
                    )
                )
            }
            return items
        }
    }

    private fun mapColorForUnsplash(id: String?): String? = when (id) {
        "black" -> "black"
        "violet" -> "purple"
        "blue", "cyan" -> "blue"
        "emerald" -> "green"
        "amber" -> "yellow"
        "orange" -> "orange"
        "crimson" -> "red"
        "pink" -> "magenta"
        "silver" -> "black_and_white"
        else -> null
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
    }

    // -------------------------------------------------------------------------
    // Rolling Seen-ID Memory (prevents repeating the same wallpapers)
    // -------------------------------------------------------------------------
    private fun getSeenIds(): Set<String> {
        val raw = prefs.getString("seen_ids_csv", "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun markSeen(ids: List<String>) {
        if (ids.isEmpty()) return
        val current = prefs.getString("seen_ids_csv", "").orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableList()
        ids.forEach { id ->
            current.remove(id)
            current.add(0, id)
        }
        val trimmed = current.take(350)
        prefs.edit().putString("seen_ids_csv", trimmed.joinToString(",")).apply()
    }

    fun clearSeenHistory() {
        prefs.edit().remove("seen_ids_csv").apply()
    }

    // -------------------------------------------------------------------------
    // Cached Collection Cover Thumbnails
    // -------------------------------------------------------------------------
    private fun loadCachedCovers(): Map<String, String> {
        val savedAt = prefs.getLong("covers_ts", 0L)
        // Refresh covers daily so Collections always feels alive
        if (System.currentTimeMillis() - savedAt > 24 * 60 * 60 * 1000L) return emptyMap()
        val raw = prefs.getString("covers_json", "{}").orEmpty()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        obj.keys().forEach { k ->
            val v = obj.optString(k)
            if (v.isNotBlank()) map[k] = v
        }
        return map
    }

    private fun saveCachedCovers(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit()
            .putString("covers_json", obj.toString())
            .putLong("covers_ts", System.currentTimeMillis())
            .apply()
    }

    // -------------------------------------------------------------------------
    // Source Settings Persistence
    // -------------------------------------------------------------------------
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
            pixabayApiKey = prefs.getString("pixabay_api_key", "") ?: "",
            wallhavenApiKey = prefs.getString("wallhaven_api_key", "") ?: ""
        )
    }

    fun saveSourceSettings(settings: SourceSettings) {
        prefs.edit()
            .putStringSet("enabled_sources", settings.enabledSources.map { it.id }.toSet())
            .putString("unsplash_access_key", settings.unsplashAccessKey.trim())
            .putString("pixabay_api_key", settings.pixabayApiKey.trim())
            .putString("wallhaven_api_key", settings.wallhavenApiKey.trim())
            .apply()
    }

    // -------------------------------------------------------------------------
    // Favorites Persistence
    // -------------------------------------------------------------------------
    fun getFavorites(): List<WallpaperItem> {
        val raw = prefs.getString("favorites_json", "[]") ?: "[]"
        return parseWallpaperListJson(raw)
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
        current.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("favorites_json", arr.toString()).apply()
        return current
    }

    fun clearFavorites() {
        prefs.edit().putString("favorites_json", "[]").apply()
    }

    // -------------------------------------------------------------------------
    // Applied / Downloaded History Persistence
    // -------------------------------------------------------------------------
    fun getHistory(): List<WallpaperHistoryEntry> {
        val raw = prefs.getString("history_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val list = mutableListOf<WallpaperHistoryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val itemObj = o.optJSONObject("item") ?: continue
            list.add(
                WallpaperHistoryEntry(
                    item = parseWallpaperObject(itemObj),
                    action = o.optString("action", "Applied"),
                    timestamp = o.optLong("timestamp", 0L)
                )
            )
        }
        return list
    }

    fun recordHistory(item: WallpaperItem, action: String): List<WallpaperHistoryEntry> {
        val current = getHistory().toMutableList()
        current.removeAll { it.item.id == item.id && it.action == action }
        current.add(0, WallpaperHistoryEntry(item, action, System.currentTimeMillis()))
        val trimmed = current.take(60)
        val arr = JSONArray()
        trimmed.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("item", entry.item.toJson())
                    put("action", entry.action)
                    put("timestamp", entry.timestamp)
                }
            )
        }
        prefs.edit().putString("history_json", arr.toString()).apply()
        return trimmed
    }

    fun clearHistory() {
        prefs.edit().putString("history_json", "[]").apply()
    }

    // -------------------------------------------------------------------------
    // Auto Daily Wallpaper Settings
    // -------------------------------------------------------------------------
    fun getAutoConfig(): AutoWallpaperConfig {
        val cats = prefs.getStringSet("auto_categories", null)
            ?.takeIf { it.isNotEmpty() }
            ?: setOf("for_you", "amoled", "nature", "space")

        val targetName = prefs.getString("auto_target", WallpaperTarget.BOTH.name)
        val intervalName = prefs.getString("auto_interval", AutoInterval.DAILY.name)

        return AutoWallpaperConfig(
            enabled = prefs.getBoolean("auto_enabled", false),
            target = runCatching { WallpaperTarget.valueOf(targetName!!) }.getOrDefault(WallpaperTarget.BOTH),
            interval = runCatching { AutoInterval.valueOf(intervalName!!) }.getOrDefault(AutoInterval.DAILY),
            selectedCategoryIds = cats,
            wifiOnly = prefs.getBoolean("auto_wifi_only", true),
            chargingOnly = prefs.getBoolean("auto_charging_only", false),
            matchDeviceOrientation = prefs.getBoolean("auto_match_orientation", true),
            lastAppliedTimestamp = prefs.getLong("auto_last_applied_ts", 0L),
            lastAppliedTitle = prefs.getString("auto_last_applied_title", "") ?: "",
            savedDeviceWidth = prefs.getInt("auto_device_w", 0),
            savedDeviceHeight = prefs.getInt("auto_device_h", 0)
        )
    }

    fun saveAutoConfig(config: AutoWallpaperConfig) {
        prefs.edit()
            .putBoolean("auto_enabled", config.enabled)
            .putString("auto_target", config.target.name)
            .putString("auto_interval", config.interval.name)
            .putStringSet("auto_categories", config.selectedCategoryIds)
            .putBoolean("auto_wifi_only", config.wifiOnly)
            .putBoolean("auto_charging_only", config.chargingOnly)
            .putBoolean("auto_match_orientation", config.matchDeviceOrientation)
            .putLong("auto_last_applied_ts", config.lastAppliedTimestamp)
            .putString("auto_last_applied_title", config.lastAppliedTitle)
            .putInt("auto_device_w", config.savedDeviceWidth)
            .putInt("auto_device_h", config.savedDeviceHeight)
            .apply()
    }

    fun pickRandomCategoryForAuto(config: AutoWallpaperConfig): WallpaperCategory {
        val pool = config.selectedCategoryIds.ifEmpty { setOf("for_you") }.toList()
        val chosenId = pool[Random.nextInt(pool.size)]
        return FamousCategories.byId(chosenId)
    }

    private fun parseWallpaperListJson(raw: String): List<WallpaperItem> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<WallpaperItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            result.add(parseWallpaperObject(o))
        }
        return result
    }

    private fun parseWallpaperObject(o: JSONObject): WallpaperItem {
        val cols = mutableListOf<String>()
        val cArr = o.optJSONArray("colors")
        if (cArr != null) {
            for (j in 0 until cArr.length()) cols.add(cArr.optString(j))
        }
        val src = WallpaperSource.fromId(o.optString("source", "wallhaven")) ?: WallpaperSource.WALLHAVEN
        return WallpaperItem(
            id = o.optString("id"),
            fullUrl = o.optString("fullUrl"),
            thumbUrl = o.optString("thumbUrl"),
            width = o.optInt("width", 0),
            height = o.optInt("height", 0),
            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
            fileType = o.optString("fileType", "image/jpeg"),
            categoryName = o.optString("categoryName", "Curated"),
            colors = cols.ifEmpty { listOf("#7C5CFF", "#22D3EE") },
            favoritesCount = o.optInt("favoritesCount", 0),
            source = src,
            title = o.optString("title", ""),
            author = o.optString("author", ""),
            sourcePageUrl = o.optString("sourcePageUrl", "")
        )
    }

    private fun WallpaperItem.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("fullUrl", fullUrl)
        put("thumbUrl", thumbUrl)
        put("width", width)
        put("height", height)
        put("fileSizeBytes", fileSizeBytes)
        put("fileType", fileType)
        put("categoryName", categoryName)
        put("favoritesCount", favoritesCount)
        put("colors", JSONArray(colors))
        put("source", source.id)
        put("title", title)
        put("author", author)
        put("sourcePageUrl", sourcePageUrl)
    }
}
