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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.WallpaperCategory
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.ui.LuminaUiState
import com.luminawall.app.ui.components.parseHexOrDefault
import com.luminawall.app.ui.theme.LuminaColors

@Composable
fun DiscoverScreen(
    state: LuminaUiState,
    onSelectCategory: (WallpaperCategory) -> Unit,
    onSelectSourceFilter: (WallpaperSource?) -> Unit,
    onOpenSourcesManager: () -> Unit,
    onShuffle: () -> Unit,
    onToggleDeviceMatch: () -> Unit,
    onOpenWallpaper: (WallpaperItem) -> Unit,
    onToggleFavorite: (WallpaperItem) -> Unit
) {
    val favoriteIds = state.favorites.map { it.id }.toSet()
    val activeSourceCount = WallpaperSource.entries.count { state.sourceSettings.isEffectivelyEnabled(it) }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(LuminaColors.Obsidian),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 0.dp,
            bottom = 112.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp
    ) {
        // Header + Sources & Shuffle Pills
        item(span = StaggeredGridItemSpan.FullLine) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LuminaWall",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = "$activeSourceCount High-End 4K Sources Active",
                        color = LuminaColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = LuminaColors.SurfaceDark,
                        border = BorderStroke(1.dp, LuminaColors.CardBorder),
                        modifier = Modifier.clickable(onClick = onOpenSourcesManager)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = "Manage Sources",
                                tint = LuminaColors.AuroraCyan,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Sites",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = LuminaColors.AuroraViolet.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, LuminaColors.AuroraViolet.copy(alpha = 0.6f)),
                        modifier = Modifier.clickable(onClick = onShuffle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Generate New Random Pack",
                                tint = LuminaColors.AuroraCyan,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Shuffle",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Smart Device Detection & Suggested Resolution Banner
        item(span = StaggeredGridItemSpan.FullLine) {
            DeviceSuggestionCard(
                device = state.deviceInfo,
                matchActive = state.matchDeviceScreen,
                onToggleMatch = onToggleDeviceMatch
            )
        }

        // Editorial Daily Drop Hero Card
        state.dailyHero?.let { hero ->
            item(span = StaggeredGridItemSpan.FullLine) {
                DailyHeroCard(
                    wallpaper = hero,
                    onClick = { onOpenWallpaper(hero) }
                )
            }
        }

        // Multi-Site Source Filter Rail
        item(span = StaggeredGridItemSpan.FullLine) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "all_sources") {
                    val selected = state.selectedSourceFilter == null
                    SourceFilterChip(
                        label = "All Sites",
                        selected = selected,
                        locked = false,
                        onClick = { onSelectSourceFilter(null) }
                    )
                }
                items(WallpaperSource.entries, key = { it.id }) { src ->
                    val selected = state.selectedSourceFilter == src
                    val locked = src.requiresKey && !state.sourceSettings.isEffectivelyEnabled(src)
                    SourceFilterChip(
                        label = src.badge,
                        selected = selected,
                        locked = locked,
                        onClick = { onSelectSourceFilter(src) }
                    )
                }
            }
        }

        // Famous Categories Horizontal Rail
        item(span = StaggeredGridItemSpan.FullLine) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(FamousCategories.all, key = { it.id }) { cat ->
                    val selected = cat.id == state.selectedCategory.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) cat.accentStart else LuminaColors.SurfaceDark,
                        border = BorderStroke(
                            1.dp,
                            if (selected) cat.accentEnd else LuminaColors.CardBorder
                        ),
                        modifier = Modifier.clickable { onSelectCategory(cat) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(cat.emoji, fontSize = 14.sp)
                            Text(
                                text = cat.title,
                                color = Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LuminaColors.AuroraCyan)
                }
            }
        } else {
            itemsIndexed(state.wallpapers, key = { _, item -> item.id }) { index, item ->
                val cardRatio = when (index % 4) {
                    0 -> 0.62f
                    1 -> 0.78f
                    2 -> 0.72f
                    else -> 0.60f
                }
                WallpaperMasonryCard(
                    wallpaper = item,
                    aspectRatio = cardRatio,
                    isFavorite = favoriteIds.contains(item.id),
                    onClick = { onOpenWallpaper(item) },
                    onToggleFavorite = { onToggleFavorite(item) }
                )
            }
        }
    }
}

@Composable
private fun SourceFilterChip(
    label: String,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LuminaColors.AuroraCyan.copy(alpha = 0.22f) else LuminaColors.SurfaceDark,
        border = BorderStroke(
            1.dp,
            if (selected) LuminaColors.AuroraCyan else LuminaColors.CardBorder
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = if (locked) "$label (+Key)" else label,
            color = when {
                selected -> LuminaColors.AuroraCyan
                locked -> LuminaColors.TextSecondary
                else -> Color.White
            },
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DeviceSuggestionCard(
    device: DeviceDisplayInfo,
    matchActive: Boolean,
    onToggleMatch: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = LuminaColors.SurfaceDark,
        border = BorderStroke(
            1.dp,
            if (matchActive) LuminaColors.AuroraCyan.copy(alpha = 0.45f) else LuminaColors.CardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleMatch)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(LuminaColors.AuroraViolet, LuminaColors.AuroraCyan)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Detected: ${device.deviceName}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Suggested: ${device.suggestedResolutionLabel}",
                    color = LuminaColors.EmeraldGlow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (matchActive) LuminaColors.AuroraCyan.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (matchActive) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (matchActive) "Auto-Fit" else "All Sizes",
                        color = if (matchActive) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyHeroCard(
    wallpaper: WallpaperItem,
    onClick: () -> Unit
) {
    val glow = parseHexOrDefault(wallpaper.colors.firstOrNull(), LuminaColors.AuroraViolet)
    Surface(
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.2.dp, glow.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(235.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(wallpaper.thumbUrl)
                    .crossfade(350)
                    .build(),
                contentDescription = "Today's Masterpiece",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.15f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.85f)
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xAA0A0D18),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = LuminaColors.AuroraCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "TODAY'S MASTERPIECE • ${wallpaper.source.badge.uppercase()}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wallpaper.title.ifBlank { wallpaper.categoryName },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${wallpaper.qualityBadge} • ${wallpaper.resolutionText}",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LuminaColors.AuroraViolet
                ) {
                    Text(
                        text = "Preview",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WallpaperMasonryCard(
    wallpaper: WallpaperItem,
    aspectRatio: Float,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuminaColors.SurfaceDark,
        border = BorderStroke(1.dp, LuminaColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(wallpaper.thumbUrl)
                    .crossfade(250)
                    .build(),
                contentDescription = wallpaper.title.ifBlank { wallpaper.categoryName },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.58f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.82f)
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0x99080A12),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = wallpaper.qualityBadge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0x88080A12))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFF4D8D) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = wallpaper.source.badge,
                    color = LuminaColors.AuroraCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = wallpaper.resolutionText,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
