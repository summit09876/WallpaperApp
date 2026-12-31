package com.luminawall.app.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.luminawall.app.model.ColorFilterOption
import com.luminawall.app.model.ColorFilters
import com.luminawall.app.model.OrientationFilter
import com.luminawall.app.model.SortOrder
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.ui.theme.LuminaColors

fun parseHexOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = if (hex.startsWith("#")) hex else "#$hex"
        Color(AndroidColor.parseColor(cleaned))
    } catch (_: Exception) {
        fallback
    }
}

fun categoryIcon(categoryId: String): ImageVector = when (categoryId) {
    "for_you" -> Icons.Rounded.AutoAwesome
    "amoled" -> Icons.Rounded.DarkMode
    "nature" -> Icons.Rounded.Landscape
    "cyberpunk" -> Icons.Rounded.ElectricBolt
    "abstract" -> Icons.Rounded.Waves
    "space" -> Icons.Rounded.RocketLaunch
    "architecture" -> Icons.Rounded.Apartment
    "cars" -> Icons.Rounded.DirectionsCar
    "anime" -> Icons.Rounded.Brush
    "minimal" -> Icons.Rounded.Spa
    "art" -> Icons.Rounded.Palette
    "cityscape" -> Icons.Rounded.LocationCity
    else -> Icons.Rounded.AutoAwesome
}

@Composable
fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFF10131E),
            Color(0xFF1D2336),
            Color(0xFF10131E)
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 320f)
    )
}

@Composable
fun ShimmerWallpaperCard(aspectRatio: Float) {
    val brush = shimmerBrush()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(22.dp))
            .background(brush)
            .border(1.dp, LuminaColors.CardBorder, RoundedCornerShape(22.dp))
    )
}

@Composable
fun WallpaperMasonryCard(
    wallpaper: WallpaperItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    aspectRatioOverride: Float? = null,
    badgeLabelOverride: String? = null
) {
    val ratio = aspectRatioOverride ?: wallpaper.masonryAspectRatio
    val accent = remember(wallpaper.colors) {
        parseHexOrDefault(wallpaper.colors.firstOrNull(), LuminaColors.SurfaceCard)
    }
    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "heartScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.25f), LuminaColors.SurfaceCard)
                )
            )
            .border(1.dp, LuminaColors.CardBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(wallpaper.thumbUrl)
                .crossfade(280)
                .build(),
            contentDescription = wallpaper.title.ifBlank { wallpaper.categoryName },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle editorial bottom scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.22f),
                        0.28f to Color.Transparent,
                        0.60f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.82f)
                    )
                )
        )

        // Minimal quality pill (top-left)
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (wallpaper.isUltraHd) {
                Color(0xBB090D16)
            } else {
                Color(0x88090D16)
            },
            border = BorderStroke(
                0.75.dp,
                if (wallpaper.isUltraHd) LuminaColors.AuroraCyan.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(9.dp)
        ) {
            Text(
                text = badgeLabelOverride ?: wallpaper.qualityBadge,
                color = if (wallpaper.isUltraHd) LuminaColors.AuroraCyan else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Tactile favorite button (top-right)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0x8A080B14))
                .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(onClick = onToggleFavorite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Save to Vault",
                tint = if (isFavorite) LuminaColors.AuroraPink else Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(16.dp)
                    .scale(heartScale)
            )
        }

        // Clean bottom info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            if (wallpaper.title.isNotBlank() && !wallpaper.title.contains("#")) {
                Text(
                    text = wallpaper.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(LuminaColors.AuroraCyan)
                )
                Text(
                    text = "${wallpaper.source.badge} · ${wallpaper.resolutionText}",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyFeedState(
    message: String,
    onRetry: () -> Unit,
    onResetFilters: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(LuminaColors.SurfaceCard)
                .border(1.dp, LuminaColors.CardBorderStrong, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = LuminaColors.AuroraCyan,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Nothing Found Here Yet",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            color = LuminaColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminaColors.AuroraViolet,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry", fontWeight = FontWeight.Bold)
            }
            if (onResetFilters != null) {
                OutlinedButton(
                    onClick = onResetFilters,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LuminaColors.CardBorderStrong)
                ) {
                    Text("Reset Filters", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    currentSort: SortOrder,
    currentOrientation: OrientationFilter,
    currentColor: ColorFilterOption?,
    currentSource: WallpaperSource?,
    sourceSettings: SourceSettings,
    onDismiss: () -> Unit,
    onApply: (SortOrder, OrientationFilter, ColorFilterOption?, WallpaperSource?) -> Unit,
    onReset: () -> Unit
) {
    var sort by remember { mutableStateOf(currentSort) }
    var orientation by remember { mutableStateOf(currentOrientation) }
    var color by remember { mutableStateOf(currentColor) }
    var source by remember { mutableStateOf(currentSource) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LuminaColors.SurfaceElevated,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tune Your Feed",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Reset",
                    color = LuminaColors.AuroraCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Sort order
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sort By", color = LuminaColors.TextSecondary, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortOrder.entries.forEach { option ->
                        val active = sort == option
                        SelectablePill(
                            label = option.label,
                            active = active,
                            accent = LuminaColors.AuroraViolet,
                            onClick = { sort = option }
                        )
                    }
                }
            }

            // Orientation / Aspect
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Screen Ratio", color = LuminaColors.TextSecondary, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrientationFilter.entries.forEach { option ->
                        SelectablePill(
                            label = option.label,
                            active = orientation == option,
                            accent = LuminaColors.AuroraCyan,
                            onClick = { orientation = option }
                        )
                    }
                }
            }

            // Color mood filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dominant Color", color = LuminaColors.TextSecondary, style = MaterialTheme.typography.labelLarge)
                    if (color != null) {
                        Text(
                            text = "${color!!.label} · Clear",
                            color = LuminaColors.AuroraCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { color = null }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ColorFilters.all.forEach { c ->
                        val selected = color?.id == c.id
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape
                                )
                                .clickable { color = if (selected) null else c },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = c.label,
                                    tint = if (c.id == "amber" || c.id == "silver") Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Source filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Source", color = LuminaColors.TextSecondary, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectablePill(
                        label = "All Active",
                        active = source == null,
                        accent = LuminaColors.EmeraldGlow,
                        onClick = { source = null }
                    )
                    WallpaperSource.entries.forEach { src ->
                        val locked = src.requiresKey && !sourceSettings.isEffectivelyEnabled(src)
                        SelectablePill(
                            label = if (locked) "${src.badge} (+Key)" else src.badge,
                            active = source == src,
                            accent = LuminaColors.AuroraCyan,
                            onClick = { source = src }
                        )
                    }
                }
            }

            Button(
                onClick = { onApply(sort, orientation, color, source) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminaColors.AuroraViolet,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Apply Filters", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) accent.copy(alpha = 0.22f) else LuminaColors.SurfaceGlassLight,
        border = BorderStroke(
            1.dp,
            if (active) accent.copy(alpha = 0.85f) else LuminaColors.CardBorder
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (active) Color.White else LuminaColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}
