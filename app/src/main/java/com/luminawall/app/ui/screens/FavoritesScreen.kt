package com.luminawall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminawall.app.model.WallpaperHistoryEntry
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.ui.components.WallpaperMasonryCard
import com.luminawall.app.ui.theme.LuminaColors

private enum class VaultTab(val label: String) {
    SAVED("Saved"),
    HISTORY("History")
}

@Composable
fun FavoritesScreen(
    favorites: List<WallpaperItem>,
    history: List<WallpaperHistoryEntry>,
    onOpenPreview: (WallpaperItem, List<WallpaperItem>) -> Unit,
    onToggleFavorite: (WallpaperItem) -> Unit,
    onClearFavorites: () -> Unit,
    onClearHistory: () -> Unit
) {
    var activeTab by remember { mutableStateOf(VaultTab.SAVED) }
    val favIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val historyItems = remember(history) { history.map { it.item } }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(LuminaColors.VoidBlack),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 114.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalItemSpacing = 11.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "vault_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Vault",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "${favorites.size} saved · ${history.size} applied & exported",
                            color = LuminaColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    val canClear = if (activeTab == VaultTab.SAVED) favorites.isNotEmpty() else history.isNotEmpty()
                    if (canClear) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = LuminaColors.SurfaceElevated,
                            border = BorderStroke(1.dp, LuminaColors.CardBorder),
                            modifier = Modifier.clickable {
                                if (activeTab == VaultTab.SAVED) onClearFavorites() else onClearHistory()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear",
                                    tint = LuminaColors.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Clear",
                                    color = LuminaColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Segmented tab pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LuminaColors.SurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VaultTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val count = if (tab == VaultTab.SAVED) favorites.size else history.size
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) LuminaColors.AuroraViolet.copy(alpha = 0.30f) else Color.Transparent
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tab.label} ($count)",
                                color = if (selected) Color.White else LuminaColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (activeTab == VaultTab.SAVED) {
            if (favorites.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine, key = "empty_saved") {
                    VaultEmptyState(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = "Your Saved Vault Is Empty",
                        subtitle = "Tap the heart on any 4K or 8K wallpaper to build your personal collection."
                    )
                }
            } else {
                staggeredItems(items = favorites, key = { "fav_${it.id}" }) { item ->
                    WallpaperMasonryCard(
                        wallpaper = item,
                        isFavorite = true,
                        onClick = { onOpenPreview(item, favorites) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }
        } else {
            if (history.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine, key = "empty_history") {
                    VaultEmptyState(
                        icon = Icons.Rounded.History,
                        title = "No Recent Activity Yet",
                        subtitle = "Every wallpaper you apply, auto-rotate, or download will appear here so you never lose a favorite."
                    )
                }
            } else {
                staggeredItems(
                    items = history,
                    key = { "hist_${it.item.id}_${it.timestamp}" }
                ) { entry ->
                    WallpaperMasonryCard(
                        wallpaper = entry.item,
                        isFavorite = favIds.contains(entry.item.id),
                        badgeLabelOverride = entry.action,
                        onClick = { onOpenPreview(entry.item, historyItems) },
                        onToggleFavorite = { onToggleFavorite(entry.item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(LuminaColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = LuminaColors.AuroraViolet, modifier = Modifier.size(32.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = LuminaColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}
