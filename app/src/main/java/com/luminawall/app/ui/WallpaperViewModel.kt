package com.luminawall.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luminawall.app.data.WallpaperRepository
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.AutoWallpaperConfig
import com.luminawall.app.model.ColorFilterOption
import com.luminawall.app.model.CropMode
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.DeviceDownloadPreset
import com.luminawall.app.model.ExportFormat
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.FeedQuery
import com.luminawall.app.model.OrientationFilter
import com.luminawall.app.model.SortOrder
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperAdjustments
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperHistoryEntry
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.util.DeviceDisplayInspector
import com.luminawall.app.util.ImageProcessor
import com.luminawall.app.worker.DailyWallpaperWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DownloadProgressState(
    val active: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val currentLabel: String = ""
)

data class LuminaUiState(
    val deviceInfo: DeviceDisplayInfo,
    val downloadPresets: List<DeviceDownloadPreset>,
    val selectedCategory: WallpaperCategory = FamousCategories.all.first(),
    val searchQuery: String = "",
    val activeSearchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedSourceFilter: WallpaperSource? = null,
    val sortOrder: SortOrder = SortOrder.TRENDING,
    val orientationFilter: OrientationFilter = OrientationFilter.AUTO,
    val colorFilter: ColorFilterOption? = null,
    val sourceSettings: SourceSettings = SourceSettings(),
    val showSourcesManager: Boolean = false,
    val showFilterSheet: Boolean = false,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val shuffleCounter: Int = 0,
    val heroItems: List<WallpaperItem> = emptyList(),
    val wallpapers: List<WallpaperItem> = emptyList(),
    val categoryCovers: Map<String, String> = emptyMap(),
    val favorites: List<WallpaperItem> = emptyList(),
    val history: List<WallpaperHistoryEntry> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val isApplying: Boolean = false,
    val downloadProgress: DownloadProgressState = DownloadProgressState(),
    val autoConfig: AutoWallpaperConfig = AutoWallpaperConfig(),
    val previewFeed: List<WallpaperItem> = emptyList(),
    val previewStartIndex: Int = -1,
    val snackbarMessage: String? = null
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (sortOrder != SortOrder.TRENDING) count++
            if (orientationFilter != OrientationFilter.AUTO) count++
            if (colorFilter != null) count++
            if (selectedSourceFilter != null) count++
            return count
        }

    val isPreviewOpen: Boolean
        get() = previewStartIndex >= 0 && previewFeed.isNotEmpty()
}

class WallpaperViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = WallpaperRepository(application)
    private val deviceInfo = DeviceDisplayInspector.inspect(application)

    private var activeFetchJob: Job? = null
    private var loadMoreJob: Job? = null

    private val _uiState = MutableStateFlow(
        LuminaUiState(
            deviceInfo = deviceInfo,
            downloadPresets = DeviceDisplayInspector.buildDownloadPresets(deviceInfo),
            sourceSettings = repo.getSourceSettings(),
            favorites = repo.getFavorites(),
            history = repo.getHistory(),
            autoConfig = repo.getAutoConfig().let {
                if (it.savedDeviceWidth == 0 || it.savedDeviceHeight == 0) {
                    it.copy(savedDeviceWidth = deviceInfo.widthPx, savedDeviceHeight = deviceInfo.heightPx)
                } else it
            }
        )
    )
    val uiState: StateFlow<LuminaUiState> = _uiState.asStateFlow()

    init {
        fetchFirstPage(resetHero = true)
        loadCollectionCovers()
    }

    private fun loadCollectionCovers() {
        viewModelScope.launch {
            val covers = repo.fetchCategoryCovers()
            if (covers.isNotEmpty()) {
                _uiState.update { it.copy(categoryCovers = covers) }
            }
        }
    }

    private fun buildCurrentQuery(page: Int, seedSalt: Int = 0): FeedQuery {
        val s = _uiState.value
        val effectiveSalt = s.shuffleCounter + seedSalt + (page - 1) * 13
        return FeedQuery(
            category = s.selectedCategory,
            searchQuery = s.activeSearchQuery,
            sourceFilter = s.selectedSourceFilter,
            sortOrder = s.sortOrder,
            orientationFilter = s.orientationFilter,
            colorFilter = s.colorFilter,
            page = page,
            seed = repo.generateSeed(effectiveSalt)
        )
    }

    fun fetchFirstPage(
        resetHero: Boolean = false,
        asRefresh: Boolean = false
    ) {
        activeFetchJob?.cancel()
        loadMoreJob?.cancel()
        val query = buildCurrentQuery(page = 1)
        activeFetchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !asRefresh,
                    isRefreshing = asRefresh,
                    isLoadingMore = false,
                    errorMessage = null,
                    currentPage = 1
                )
            }
            val result = repo.fetchFeed(query = query, device = deviceInfo, prioritizeUnseen = true)
            _uiState.update { current ->
                val items = result.items
                val nextHero = when {
                    resetHero || current.heroItems.isEmpty() -> {
                        if (query.isSearching || query.colorFilter != null) current.heroItems
                        else items.take(5)
                    }
                    else -> current.heroItems
                }
                current.copy(
                    wallpapers = items,
                    heroItems = if (resetHero && !query.isSearching && query.colorFilter == null) {
                        items.take(5)
                    } else nextHero,
                    hasMore = result.hasMore,
                    currentPage = 1,
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = result.errorSummary
                )
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return
        val nextPage = state.currentPage + 1
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val query = buildCurrentQuery(page = nextPage)
            val result = repo.fetchFeed(query = query, device = deviceInfo, prioritizeUnseen = true)
            _uiState.update { current ->
                val existingIds = current.wallpapers.map { it.id }.toHashSet()
                val freshAdditions = result.items.filter { existingIds.add(it.id) }
                current.copy(
                    wallpapers = current.wallpapers + freshAdditions,
                    currentPage = nextPage,
                    hasMore = result.hasMore && freshAdditions.isNotEmpty(),
                    isLoadingMore = false
                )
            }
        }
    }

    fun refreshFreshWallpapers() {
        _uiState.update {
            it.copy(
                shuffleCounter = it.shuffleCounter + 1,
                sortOrder = if (it.sortOrder == SortOrder.TRENDING) SortOrder.RANDOM else it.sortOrder
            )
        }
        fetchFirstPage(resetHero = true, asRefresh = true)
    }

    fun surpriseShuffle() {
        _uiState.update {
            it.copy(
                shuffleCounter = it.shuffleCounter + 1,
                sortOrder = SortOrder.RANDOM
            )
        }
        fetchFirstPage(resetHero = true, asRefresh = false)
    }

    fun selectCategory(category: WallpaperCategory) {
        val state = _uiState.value
        if (state.selectedCategory.id == category.id && state.activeSearchQuery.isBlank() && state.wallpapers.isNotEmpty()) {
            return
        }
        _uiState.update {
            it.copy(
                selectedCategory = category,
                searchQuery = "",
                activeSearchQuery = "",
                isSearchActive = false,
                shuffleCounter = it.shuffleCounter + 1
            )
        }
        fetchFirstPage(resetHero = category.id == "for_you")
    }

    // --- Search ---
    fun toggleSearchBar(active: Boolean) {
        _uiState.update { it.copy(isSearchActive = active) }
        if (!active && _uiState.value.activeSearchQuery.isNotBlank()) {
            clearSearch()
        }
    }

    fun updateSearchInput(text: String) {
        _uiState.update { it.copy(searchQuery = text) }
    }

    fun submitSearch(rawQuery: String = _uiState.value.searchQuery) {
        val clean = rawQuery.trim()
        if (clean.isBlank()) {
            clearSearch()
            return
        }
        _uiState.update {
            it.copy(
                searchQuery = clean,
                activeSearchQuery = clean,
                isSearchActive = true,
                selectedSourceFilter = null
            )
        }
        fetchFirstPage(resetHero = false)
    }

    fun clearSearch() {
        val hadSearch = _uiState.value.activeSearchQuery.isNotBlank()
        _uiState.update {
            it.copy(
                searchQuery = "",
                activeSearchQuery = "",
                isSearchActive = false
            )
        }
        if (hadSearch) fetchFirstPage(resetHero = false)
    }

    // --- Filters ---
    fun openFilterSheet() = _uiState.update { it.copy(showFilterSheet = true) }
    fun closeFilterSheet() = _uiState.update { it.copy(showFilterSheet = false) }

    fun applyFilters(
        sortOrder: SortOrder,
        orientation: OrientationFilter,
        colorFilter: ColorFilterOption?,
        sourceFilter: WallpaperSource?
    ) {
        val settings = _uiState.value.sourceSettings
        if (sourceFilter != null && sourceFilter.requiresKey && !settings.isEffectivelyEnabled(sourceFilter)) {
            _uiState.update {
                it.copy(
                    showFilterSheet = false,
                    showSourcesManager = true,
                    snackbarMessage = "Add your free ${sourceFilter.displayName} key to enable it"
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                sortOrder = sortOrder,
                orientationFilter = orientation,
                colorFilter = colorFilter,
                selectedSourceFilter = sourceFilter,
                showFilterSheet = false,
                shuffleCounter = if (sortOrder == SortOrder.RANDOM) it.shuffleCounter + 1 else it.shuffleCounter
            )
        }
        fetchFirstPage(resetHero = false)
    }

    fun selectSourceFilter(source: WallpaperSource?) {
        val settings = _uiState.value.sourceSettings
        if (source != null && source.requiresKey && !settings.isEffectivelyEnabled(source)) {
            _uiState.update {
                it.copy(
                    showSourcesManager = true,
                    snackbarMessage = "Add your free ${source.displayName} API key in Sites"
                )
            }
            return
        }
        if (_uiState.value.selectedSourceFilter == source) return
        _uiState.update { it.copy(selectedSourceFilter = source) }
        fetchFirstPage(resetHero = false)
    }

    fun selectColorFilter(color: ColorFilterOption?) {
        val next = if (_uiState.value.colorFilter?.id == color?.id) null else color
        _uiState.update { it.copy(colorFilter = next) }
        fetchFirstPage(resetHero = false)
    }

    fun resetAllFilters() {
        _uiState.update {
            it.copy(
                sortOrder = SortOrder.TRENDING,
                orientationFilter = OrientationFilter.AUTO,
                colorFilter = null,
                selectedSourceFilter = null,
                searchQuery = "",
                activeSearchQuery = "",
                isSearchActive = false,
                showFilterSheet = false
            )
        }
        fetchFirstPage(resetHero = true)
    }

    fun openSourcesManager() = _uiState.update { it.copy(showSourcesManager = true) }
    fun closeSourcesManager() = _uiState.update { it.copy(showSourcesManager = false) }

    fun saveSourceSettings(updated: SourceSettings) {
        val safeEnabled = updated.enabledSources.ifEmpty { setOf(WallpaperSource.WALLHAVEN) }
        val finalSettings = updated.copy(enabledSources = safeEnabled)
        repo.saveSourceSettings(finalSettings)
        _uiState.update {
            it.copy(
                sourceSettings = finalSettings,
                showSourcesManager = false,
                selectedSourceFilter = null,
                snackbarMessage = "Sources updated (${safeEnabled.size} enabled)"
            )
        }
        fetchFirstPage(resetHero = true)
    }

    fun clearSeenHistory() {
        repo.clearSeenHistory()
        _uiState.update { it.copy(snackbarMessage = "Refresh memory cleared — all wallpapers unlocked") }
    }

    // --- Immersive Swipe Preview ---
    fun openPreview(item: WallpaperItem, feedList: List<WallpaperItem>) {
        val safeList = feedList.ifEmpty { listOf(item) }
        val idx = safeList.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                previewFeed = safeList,
                previewStartIndex = idx
            )
        }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewStartIndex = -1, previewFeed = emptyList()) }
    }

    // --- Favorites & History ---
    fun toggleFavorite(item: WallpaperItem) {
        val updated = repo.toggleFavorite(item)
        val isFav = updated.any { it.id == item.id }
        _uiState.update {
            it.copy(
                favorites = updated,
                snackbarMessage = if (isFav) "Saved to Vault" else "Removed from Vault"
            )
        }
    }

    fun clearFavorites() {
        repo.clearFavorites()
        _uiState.update { it.copy(favorites = emptyList(), snackbarMessage = "Vault cleared") }
    }

    fun clearHistory() {
        repo.clearHistory()
        _uiState.update { it.copy(history = emptyList(), snackbarMessage = "History cleared") }
    }

    // --- Apply & Multi-Resolution Download ---
    fun applyWallpaper(
        item: WallpaperItem,
        target: WallpaperTarget,
        adjustments: WallpaperAdjustments = WallpaperAdjustments()
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            val result = ImageProcessor.applyWallpaper(
                context = getApplication(),
                wallpaper = item,
                target = target,
                device = _uiState.value.deviceInfo,
                adjustments = adjustments
            )
            val newHistory = if (result.isSuccess) {
                repo.markSeen(listOf(item.id))
                repo.recordHistory(item, "Applied ${target.label}")
            } else _uiState.value.history

            _uiState.update {
                it.copy(
                    isApplying = false,
                    history = newHistory,
                    snackbarMessage = if (result.isSuccess) {
                        "Applied ${item.qualityBadge} wallpaper to ${target.label}"
                    } else {
                        "Could not apply: ${result.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    }
                )
            }
        }
    }

    fun downloadForMultipleDevices(
        item: WallpaperItem,
        presets: List<DeviceDownloadPreset>,
        format: ExportFormat,
        cropMode: CropMode,
        adjustments: WallpaperAdjustments = WallpaperAdjustments()
    ) {
        if (presets.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(downloadProgress = DownloadProgressState(true, 0, presets.size, presets.first().label))
            }
            val result = ImageProcessor.downloadMultiDevice(
                context = getApplication(),
                wallpaper = item,
                presets = presets,
                format = format,
                cropMode = cropMode,
                adjustments = adjustments
            ) { completed, total, label ->
                _uiState.update {
                    it.copy(downloadProgress = DownloadProgressState(true, completed, total, label))
                }
            }
            val newHistory = if (result.isSuccess) {
                repo.recordHistory(item, "Saved (${presets.size} size${if (presets.size > 1) "s" else ""})")
            } else _uiState.value.history

            _uiState.update {
                it.copy(
                    downloadProgress = DownloadProgressState(false),
                    history = newHistory,
                    snackbarMessage = if (result.isSuccess) {
                        val count = result.getOrDefault(presets.size)
                        "Saved $count ${format.label} file${if (count > 1) "s" else ""} to Pictures/LuminaWall"
                    } else {
                        "Download failed: ${result.exceptionOrNull()?.localizedMessage ?: "Network error"}"
                    }
                )
            }
        }
    }

    // --- Auto Daily Wallpaper Controls ---
    fun updateAutoEnabled(enabled: Boolean) {
        updateAutoConfig {
            it.copy(
                enabled = enabled,
                savedDeviceWidth = deviceInfo.widthPx,
                savedDeviceHeight = deviceInfo.heightPx
            )
        }
        _uiState.update {
            it.copy(
                snackbarMessage = if (enabled) {
                    "Auto refresh enabled (${it.autoConfig.interval.label})"
                } else {
                    "Auto refresh paused"
                }
            )
        }
    }

    fun updateAutoTarget(target: WallpaperTarget) = updateAutoConfig { it.copy(target = target) }
    fun updateAutoInterval(interval: AutoInterval) = updateAutoConfig { it.copy(interval = interval) }
    fun updateAutoWifiOnly(wifiOnly: Boolean) = updateAutoConfig { it.copy(wifiOnly = wifiOnly) }
    fun updateAutoChargingOnly(chargingOnly: Boolean) = updateAutoConfig { it.copy(chargingOnly = chargingOnly) }
    fun updateAutoMatchOrientation(match: Boolean) = updateAutoConfig { it.copy(matchDeviceOrientation = match) }

    fun toggleAutoCategory(categoryId: String) {
        updateAutoConfig { cfg ->
            val next = cfg.selectedCategoryIds.toMutableSet()
            if (next.contains(categoryId) && next.size > 1) next.remove(categoryId) else next.add(categoryId)
            cfg.copy(selectedCategoryIds = next)
        }
    }

    fun applyRandomDailyNow() {
        val cfg = _uiState.value.autoConfig
        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            val cat = repo.pickRandomCategoryForAuto(cfg)
            val feed = repo.fetchFeed(
                query = FeedQuery(
                    category = cat,
                    sortOrder = SortOrder.RANDOM,
                    orientationFilter = if (cfg.matchDeviceOrientation) OrientationFilter.AUTO else OrientationFilter.ANY,
                    page = (1..4).random(),
                    seed = repo.generateSeed((System.currentTimeMillis() and 0xFFFF).toInt())
                ),
                device = deviceInfo,
                prioritizeUnseen = true
            )
            val chosen = feed.items.firstOrNull()
            if (chosen == null) {
                _uiState.update {
                    it.copy(isApplying = false, snackbarMessage = "Could not fetch a fresh wallpaper right now")
                }
                return@launch
            }
            val result = ImageProcessor.applyWallpaper(
                context = getApplication(),
                wallpaper = chosen,
                target = cfg.target,
                device = deviceInfo
            )
            if (result.isSuccess) {
                repo.markSeen(listOf(chosen.id))
                val updatedHistory = repo.recordHistory(chosen, "Auto-Applied (${cat.title})")
                val updatedCfg = cfg.copy(
                    lastAppliedTimestamp = System.currentTimeMillis(),
                    lastAppliedTitle = "${cat.title} • ${chosen.source.badge} • ${chosen.qualityBadge}",
                    savedDeviceWidth = deviceInfo.widthPx,
                    savedDeviceHeight = deviceInfo.heightPx
                )
                repo.saveAutoConfig(updatedCfg)
                _uiState.update {
                    it.copy(
                        isApplying = false,
                        autoConfig = updatedCfg,
                        history = updatedHistory,
                        snackbarMessage = "Fresh ${cat.title} (${chosen.source.badge}) applied!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isApplying = false,
                        snackbarMessage = "Failed to apply: ${result.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    )
                }
            }
        }
    }

    private fun updateAutoConfig(transform: (AutoWallpaperConfig) -> AutoWallpaperConfig) {
        val updated = transform(_uiState.value.autoConfig)
        repo.saveAutoConfig(updated)
        DailyWallpaperWorker.syncSchedule(getApplication(), updated)
        _uiState.update { it.copy(autoConfig = updated) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
