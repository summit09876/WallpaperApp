package com.luminawall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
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
import com.luminawall.app.ui.components.SourcesManagerSheet
import com.luminawall.app.ui.components.WallpaperDetailOverlay
import com.luminawall.app.ui.theme.LuminaColors

private enum class MainTab(val label: String, val icon: ImageVector) {
    DISCOVER("Discover", Icons.Rounded.Explore),
    CATEGORIES("Explore", Icons.Rounded.GridView),
    AUTO_DAILY("Auto Daily", Icons.Rounded.AutoAwesome),
    FAVORITES("Vault", Icons.Rounded.Favorite)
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
        containerColor = LuminaColors.Obsidian,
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
                    onShuffle = vm::shuffleDailyFeed,
                    onToggleDeviceMatch = vm::toggleMatchDeviceScreen,
                    onOpenWallpaper = vm::openWallpaper,
                    onToggleFavorite = vm::toggleFavorite
                )

                MainTab.CATEGORIES -> CategoriesScreen(
                    onOpenCategory = { cat ->
                        vm.selectCategory(cat)
                        activeTab = MainTab.DISCOVER
                    }
                )

                MainTab.AUTO_DAILY -> AutoDailyScreen(
                    state = state,
                    onToggleEnabled = vm::updateAutoEnabled,
                    onSelectTarget = vm::updateAutoTarget,
                    onSelectInterval = vm::updateAutoInterval,
                    onToggleCategory = vm::toggleAutoCategory,
                    onToggleWifiOnly = vm::updateAutoWifiOnly,
                    onToggleMatchOrientation = vm::updateAutoMatchOrientation,
                    onApplyRandomNow = vm::applyRandomDailyNow,
                    onOpenSourcesManager = vm::openSourcesManager
                )

                MainTab.FAVORITES -> FavoritesScreen(
                    favorites = state.favorites,
                    onOpenWallpaper = vm::openWallpaper,
                    onToggleFavorite = vm::toggleFavorite
                )
            }

            FloatingGlassNavBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            )
        }
    }

    state.selectedWallpaper?.let { selected ->
        WallpaperDetailOverlay(
            wallpaper = selected,
            deviceInfo = state.deviceInfo,
            presets = state.downloadPresets,
            isFavorite = state.favorites.any { it.id == selected.id },
            isApplying = state.isApplying,
            downloadProgress = state.downloadProgress,
            onDismiss = vm::closeWallpaper,
            onToggleFavorite = { vm.toggleFavorite(selected) },
            onApply = { target -> vm.applyWallpaper(selected, target) },
            onDownloadPresets = { chosen, format, cropMode ->
                vm.downloadForMultipleDevices(selected, chosen, format, cropMode)
            }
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
        shape = RoundedCornerShape(30.dp),
        color = Color(0xEB101422),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 18.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) LuminaColors.AuroraViolet.copy(alpha = 0.28f) else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
