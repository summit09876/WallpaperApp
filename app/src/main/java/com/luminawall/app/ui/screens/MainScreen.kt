package com.luminawall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luminawall.app.ui.WallpaperViewModel
import com.luminawall.app.ui.components.FilterBottomSheet
import com.luminawall.app.ui.components.SourcesManagerSheet
import com.luminawall.app.ui.components.WallpaperDetailOverlay
import com.luminawall.app.ui.theme.LuminaColors

private enum class MainTab(val label: String, val icon: ImageVector) {
    DISCOVER("Discover", Icons.Rounded.Explore),
    COLLECTIONS("Collections", Icons.Rounded.Collections),
    AUTO("Auto", Icons.Rounded.AutoAwesome),
    VAULT("Vault", Icons.Rounded.Favorite)
}

@Composable
fun MainScreen(vm: WallpaperViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(MainTab.DISCOVER) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = LuminaColors.VoidBlack,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (activeTab) {
                MainTab.DISCOVER -> DiscoverScreen(
                    state = state,
                    onSelectCategory = vm::selectCategory,
                    onSelectSourceFilter = vm::selectSourceFilter,
                    onOpenSourcesManager = vm::openSourcesManager,
                    onOpenFilters = vm::openFilterSheet,
                    onResetFilters = vm::resetAllFilters,
                    onToggleSearch = vm::toggleSearchBar,
                    onSearchInput = vm::updateSearchInput,
                    onSubmitSearch = vm::submitSearch,
                    onRefresh = vm::refreshFreshWallpapers,
                    onSurprise = vm::surpriseShuffle,
                    onRetry = { vm.fetchFirstPage(resetHero = false) },
                    onLoadMore = vm::loadNextPage,
                    onOpenPreview = vm::openPreview,
                    onToggleFavorite = vm::toggleFavorite
                )

                MainTab.COLLECTIONS -> CategoriesScreen(
                    covers = state.categoryCovers,
                    onOpenCategory = { cat ->
                        vm.selectCategory(cat)
                        activeTab = MainTab.DISCOVER
                    },
                    onOpenColorMood = { color ->
                        vm.selectColorFilter(color)
                        activeTab = MainTab.DISCOVER
                    }
                )

                MainTab.AUTO -> AutoDailyScreen(
                    state = state,
                    onToggleEnabled = vm::updateAutoEnabled,
                    onSelectTarget = vm::updateAutoTarget,
                    onSelectInterval = vm::updateAutoInterval,
                    onToggleCategory = vm::toggleAutoCategory,
                    onToggleWifiOnly = vm::updateAutoWifiOnly,
                    onToggleChargingOnly = vm::updateAutoChargingOnly,
                    onToggleMatchOrientation = vm::updateAutoMatchOrientation,
                    onApplyRandomNow = vm::applyRandomDailyNow,
                    onOpenSourcesManager = vm::openSourcesManager,
                    onClearSeenMemory = vm::clearSeenHistory,
                    onOpenHistoryPreview = vm::openPreview
                )

                MainTab.VAULT -> FavoritesScreen(
                    favorites = state.favorites,
                    history = state.history,
                    onOpenPreview = vm::openPreview,
                    onToggleFavorite = vm::toggleFavorite,
                    onClearFavorites = vm::clearFavorites,
                    onClearHistory = vm::clearHistory
                )
            }

            FloatingGlassNavBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    if (state.isPreviewOpen) {
        WallpaperDetailOverlay(
            feed = state.previewFeed,
            startIndex = state.previewStartIndex,
            deviceInfo = state.deviceInfo,
            presets = state.downloadPresets,
            favorites = state.favorites,
            isApplying = state.isApplying,
            downloadProgress = state.downloadProgress,
            onDismiss = vm::closePreview,
            onToggleFavorite = vm::toggleFavorite,
            onApply = vm::applyWallpaper,
            onDownloadPresets = vm::downloadForMultipleDevices,
            onMessage = vm::showMessage,
            onFilterByColor = { hexColor ->
                vm.closePreview()
                vm.showMessage("Copied palette color $hexColor")
            }
        )
    }

    if (state.showFilterSheet) {
        FilterBottomSheet(
            currentSort = state.sortOrder,
            currentOrientation = state.orientationFilter,
            currentColor = state.colorFilter,
            currentSource = state.selectedSourceFilter,
            sourceSettings = state.sourceSettings,
            onDismiss = vm::closeFilterSheet,
            onApply = vm::applyFilters,
            onReset = vm::resetAllFilters
        )
    }

    if (state.showSourcesManager) {
        SourcesManagerSheet(
            currentSettings = state.sourceSettings,
            onDismiss = vm::closeSourcesManager,
            onSave = vm::saveSourceSettings
        )
    }
}

@Composable
private fun FloatingGlassNavBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xEC0C0F19),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f)),
        shadowElevation = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (selected) LuminaColors.AuroraViolet.copy(alpha = 0.24f) else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        color = if (selected) Color.White else LuminaColors.TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
