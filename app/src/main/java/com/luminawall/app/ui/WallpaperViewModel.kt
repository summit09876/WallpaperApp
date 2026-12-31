package com.luminawall.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luminawall.app.data.WallpaperRepository
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.AutoWallpaperConfig
import com.luminawall.app.model.CropMode
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.DeviceDownloadPreset
import com.luminawall.app.model.ExportFormat
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.util.DeviceDisplayInspector
import com.luminawall.app.util.ImageProcessor
import com.luminawall.app.worker.DailyWallpaperWorker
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
    val selectedSourceFilter: WallpaperSource? = null, // null = All active sources
    val sourceSettings: SourceSettings = SourceSettings(),
    val showSourcesManager: Boolean = false,
    val matchDeviceScreen: Boolean = true,
    val shuffleOffset: Int = 0,
    val dailyHero: WallpaperItem? = null,
    val wallpapers: List<WallpaperItem> = emptyList(),
    val favorites: List<WallpaperItem> = emptyList(),
    val isLoading: Boolean = true,
    val isApplying: Boolean = false,
    val downloadProgress: DownloadProgressState = DownloadProgressState(),
    val autoConfig: AutoWallpaperConfig = AutoWallpaperConfig(),
    val selectedWallpaper: WallpaperItem? = null,
    val snackbarMessage: String? = null
)

class WallpaperViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = WallpaperRepository(application)
    private val deviceInfo = DeviceDisplayInspector.inspect(application)

    private val _uiState = MutableStateFlow(
        LuminaUiState(
            deviceInfo = deviceInfo,
            downloadPresets = DeviceDisplayInspector.buildDownloadPresets(deviceInfo),
            sourceSettings = repo.getSourceSettings(),
            favorites = repo.getFavorites(),
            autoConfig = repo.getAutoConfig()
        )
    )
    val uiState: StateFlow<LuminaUiState> = _uiState.asStateFlow()

    init {
        loadWallpapers()
    }

    fun loadWallpapers(resetHero: Boolean = false) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val seed = repo.getDailySeed(state.shuffleOffset)
            val items = repo.fetchWallpapers(
                category = state.selectedCategory,
                device = state.deviceInfo,
                matchDeviceOrientation = state.matchDeviceScreen,
                seed = seed,
                sourceFilter = state.selectedSourceFilter
            )
            _uiState.update { current ->
                val hero = if (resetHero || current.dailyHero == null) items.firstOrNull() else current.dailyHero
                current.copy(
                    wallpapers = items,
                    dailyHero = hero,
                    isLoading = false
                )
            }
        }
    }

    fun selectCategory(category: WallpaperCategory) {
        if (_uiState.value.selectedCategory.id == category.id) return
        _uiState.update { it.copy(selectedCategory = category) }
        loadWallpapers(resetHero = false)
    }

    fun selectSourceFilter(source: WallpaperSource?) {
        val settings = _uiState.value.sourceSettings
        if (source != null && source.requiresKey && !settings.isEffectivelyEnabled(source)) {
            _uiState.update {
                it.copy(
                    showSourcesManager = true,
                    snackbarMessage = "Add your free ${source.displayName} API key in Sources to unlock it"
                )
            }
            return
        }
        if (_uiState.value.selectedSourceFilter == source) return
        _uiState.update { it.copy(selectedSourceFilter = source) }
        loadWallpapers(resetHero = false)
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
                snackbarMessage = "Wallpaper sources updated (${safeEnabled.size} active)"
            )
        }
        loadWallpapers(resetHero = true)
    }

    fun shuffleDailyFeed() {
        _uiState.update { it.copy(shuffleOffset = it.shuffleOffset + 1) }
        loadWallpapers(resetHero = true)
    }

    fun toggleMatchDeviceScreen() {
        _uiState.update { it.copy(matchDeviceScreen = !it.matchDeviceScreen) }
        loadWallpapers(resetHero = false)
    }

    fun openWallpaper(item: WallpaperItem) {
        _uiState.update { it.copy(selectedWallpaper = item) }
    }

    fun closeWallpaper() {
        _uiState.update { it.copy(selectedWallpaper = null) }
    }

    fun toggleFavorite(item: WallpaperItem) {
        val updated = repo.toggleFavorite(item)
        val isFav = updated.any { it.id == item.id }
        _uiState.update {
            it.copy(
                favorites = updated,
                snackbarMessage = if (isFav) "Saved to Favorites" else "Removed from Favorites"
            )
        }
    }

    fun applyWallpaper(item: WallpaperItem, target: WallpaperTarget) {
        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            val result = ImageProcessor.applyWallpaper(
                context = getApplication(),
                wallpaper = item,
                target = target,
                device = _uiState.value.deviceInfo
            )
            _uiState.update {
                it.copy(
                    isApplying = false,
                    snackbarMessage = if (result.isSuccess) {
                        "Applied ${item.qualityBadge} (${item.source.badge}) to ${target.label}"
                    } else {
                        "Could not apply wallpaper: ${result.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    }
                )
            }
        }
    }

    fun downloadForMultipleDevices(
        item: WallpaperItem,
        presets: List<DeviceDownloadPreset>,
        format: ExportFormat,
        cropMode: CropMode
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
                cropMode = cropMode
            ) { completed, total, label ->
                _uiState.update {
                    it.copy(downloadProgress = DownloadProgressState(true, completed, total, label))
                }
            }
            _uiState.update {
                it.copy(
                    downloadProgress = DownloadProgressState(false),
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
        updateAutoConfig { it.copy(enabled = enabled) }
        _uiState.update {
            it.copy(
                snackbarMessage = if (enabled) {
                    "Auto Daily Wallpaper activated (${it.autoConfig.interval.label})"
                } else {
                    "Auto Daily Wallpaper paused"
                }
            )
        }
    }

    fun updateAutoTarget(target: WallpaperTarget) = updateAutoConfig { it.copy(target = target) }

    fun updateAutoInterval(interval: AutoInterval) = updateAutoConfig { it.copy(interval = interval) }

    fun updateAutoWifiOnly(wifiOnly: Boolean) = updateAutoConfig { it.copy(wifiOnly = wifiOnly) }

    fun updateAutoMatchOrientation(match: Boolean) = updateAutoConfig { it.copy(matchDeviceOrientation = match) }

    fun toggleAutoCategory(categoryId: String) {
        updateAutoConfig { cfg ->
            val next = cfg.selectedCategoryIds.toMutableSet()
            if (next.contains(categoryId) && next.size > 1) {
                next.remove(categoryId)
            } else {
                next.add(categoryId)
            }
            cfg.copy(selectedCategoryIds = next)
        }
    }

    fun applyRandomDailyNow() {
        val cfg = _uiState.value.autoConfig
        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            val cat = repo.pickRandomCategoryForAuto(cfg)
            val seed = repo.getDailySeed((System.currentTimeMillis() % 997).toInt())
            val candidates = repo.fetchWallpapers(
                category = cat,
                device = _uiState.value.deviceInfo,
                matchDeviceOrientation = cfg.matchDeviceOrientation,
                seed = seed
            )
            val chosen = candidates.randomOrNull()
            if (chosen == null) {
                _uiState.update { it.copy(isApplying = false, snackbarMessage = "Could not fetch daily wallpaper") }
                return@launch
            }
            val result = ImageProcessor.applyWallpaper(
                context = getApplication(),
                wallpaper = chosen,
                target = cfg.target,
                device = _uiState.value.deviceInfo
            )
            if (result.isSuccess) {
                val updatedCfg = cfg.copy(
                    lastAppliedTimestamp = System.currentTimeMillis(),
                    lastAppliedTitle = "${cat.title} • ${chosen.source.badge} • ${chosen.qualityBadge}"
                )
                repo.saveAutoConfig(updatedCfg)
                _uiState.update {
                    it.copy(
                        isApplying = false,
                        autoConfig = updatedCfg,
                        snackbarMessage = "Fresh ${cat.title} (${chosen.source.badge}) applied!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(isApplying = false, snackbarMessage = "Failed to apply daily wallpaper")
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

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
