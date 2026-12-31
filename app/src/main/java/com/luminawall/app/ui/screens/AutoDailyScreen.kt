package com.luminawall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.ui.LuminaUiState
import com.luminawall.app.ui.components.categoryIcon
import com.luminawall.app.ui.theme.LuminaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoDailyScreen(
    state: LuminaUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTarget: (WallpaperTarget) -> Unit,
    onSelectInterval: (AutoInterval) -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleChargingOnly: (Boolean) -> Unit,
    onToggleMatchOrientation: (Boolean) -> Unit,
    onApplyRandomNow: () -> Unit,
    onOpenSourcesManager: () -> Unit,
    onClearSeenMemory: () -> Unit,
    onOpenHistoryPreview: (WallpaperItem, List<WallpaperItem>) -> Unit
) {
    val cfg = state.autoConfig
    val device = state.deviceInfo
    val activeSources = remember(state.sourceSettings) {
        WallpaperSource.entries.filter { state.sourceSettings.isEffectivelyEnabled(it) }
    }
    val historyItems = remember(state.history) { state.history.map { it.item } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LuminaColors.VoidBlack),
        contentPadding = PaddingValues(start = 15.dp, end = 15.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp, bottom = 2.dp)
            ) {
                Text(
                    text = "Auto Studio",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "Hands-free rotation with anti-repeat memory",
                    color = LuminaColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Master Enable Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.dp,
                    if (cfg.enabled) LuminaColors.AuroraViolet.copy(alpha = 0.85f) else LuminaColors.CardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (cfg.enabled) {
                                Brush.linearGradient(
                                    listOf(Color(0xFF1D1542), Color(0xFF0A1D2C))
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(LuminaColors.SurfaceElevated, LuminaColors.SurfaceCard)
                                )
                            }
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (cfg.enabled) LuminaColors.EmeraldGlow else LuminaColors.TextTertiary)
                                )
                                Text(
                                    text = if (cfg.enabled) "Auto Rotation Active" else "Auto Rotation Paused",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = if (cfg.enabled) {
                                    "Refreshing every ${cfg.interval.label} · ${cfg.target.label}"
                                } else {
                                    "Automatically sets fresh unseen 4K wallpapers"
                                },
                                color = if (cfg.enabled) LuminaColors.AuroraCyan else LuminaColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = cfg.enabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = LuminaColors.AuroraViolet
                            )
                        )
                    }
                }
            }
        }

        // Instant Fresh Apply Button
        item {
            Button(
                onClick = onApplyRandomNow,
                enabled = !state.isApplying,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminaColors.AuroraViolet,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (state.isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Fetching Fresh 4K Wallpaper…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch to Fresh Wallpaper Now", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (cfg.lastAppliedTimestamp > 0L) {
            item {
                val formatted = SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())
                    .format(Date(cfg.lastAppliedTimestamp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LuminaColors.EmeraldGlow.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, LuminaColors.EmeraldGlow.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LuminaColors.EmeraldGlow, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Last Applied · $formatted", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(cfg.lastAppliedTitle, color = LuminaColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Recently Applied History Strip
        if (state.history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Recently Applied & Saved",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(state.history.take(12), key = { "${it.item.id}_${it.timestamp}" }) { entry ->
                            Box(
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, LuminaColors.CardBorderStrong, RoundedCornerShape(16.dp))
                                    .clickable { onOpenHistoryPreview(entry.item, historyItems) }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(entry.item.thumbUrl)
                                        .crossfade(250)
                                        .build(),
                                    contentDescription = entry.item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.55f to Color.Transparent,
                                                1.0f to Color.Black.copy(alpha = 0.84f)
                                            )
                                        )
                                )
                                Text(
                                    text = entry.item.qualityBadge,
                                    color = LuminaColors.AuroraCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Target Screen Selector
        item {
            SectionCard(title = "Apply Target") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTarget.entries.forEach { target ->
                        val selected = cfg.target == target
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) LuminaColors.AuroraViolet.copy(alpha = 0.30f) else LuminaColors.SurfaceGlassLight,
                            border = BorderStroke(1.dp, if (selected) LuminaColors.AuroraViolet else LuminaColors.CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTarget(target) }
                        ) {
                            Text(
                                text = when (target) {
                                    WallpaperTarget.HOME -> "Home"
                                    WallpaperTarget.LOCK -> "Lock"
                                    WallpaperTarget.BOTH -> "Both"
                                },
                                color = Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Refresh Frequency Selector
        item {
            SectionCard(title = "Rotation Schedule") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoInterval.entries.forEach { interval ->
                        val selected = cfg.interval == interval
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) LuminaColors.AuroraCyan.copy(alpha = 0.20f) else LuminaColors.SurfaceGlassLight,
                            border = BorderStroke(1.dp, if (selected) LuminaColors.AuroraCyan else LuminaColors.CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectInterval(interval) }
                        ) {
                            Text(
                                text = interval.label,
                                color = if (selected) LuminaColors.AuroraCyan else Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Rotation Categories
        item {
            SectionCard(title = "Rotation Pool (${cfg.selectedCategoryIds.size} selected)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FamousCategories.all.forEach { cat ->
                        val selected = cfg.selectedCategoryIds.contains(cat.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) cat.accentStart.copy(alpha = 0.45f) else LuminaColors.SurfaceGlassLight,
                            border = BorderStroke(1.dp, if (selected) cat.accentEnd else LuminaColors.CardBorder),
                            modifier = Modifier.clickable { onToggleCategory(cat.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(cat.id),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else LuminaColors.TextSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = cat.title,
                                    color = if (selected) Color.White else LuminaColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Rules
        item {
            SectionCard(title = "Smart Rules") {
                ToggleRuleRow(
                    icon = Icons.Rounded.Wifi,
                    iconTint = LuminaColors.AuroraCyan,
                    title = "Wi-Fi Only",
                    subtitle = "Save mobile data on 4K/8K downloads",
                    checked = cfg.wifiOnly,
                    onCheckedChange = onToggleWifiOnly
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRuleRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    iconTint = LuminaColors.AmberGlow,
                    title = "Only While Charging",
                    subtitle = "Zero background battery impact",
                    checked = cfg.chargingOnly,
                    onCheckedChange = onToggleChargingOnly
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRuleRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    iconTint = LuminaColors.EmeraldGlow,
                    title = "Match Screen Orientation",
                    subtitle = "Prefer ${device.suggestedWallhavenRatio} high-res shots",
                    checked = cfg.matchDeviceOrientation,
                    onCheckedChange = onToggleMatchOrientation
                )
            }
        }

        // Sources Link + Reset Anti-Repeat Memory
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LuminaColors.SurfaceElevated,
                border = BorderStroke(1.dp, LuminaColors.CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSourcesManager)
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = LuminaColors.AuroraCyan, modifier = Modifier.size(21.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Connected Sites (${activeSources.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(activeSources.joinToString(" · ") { it.badge }, color = LuminaColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = LuminaColors.TextSecondary)
                }
            }
        }

        // Display Profile & Seen Memory Reset
        item {
            SectionCard(title = "Display Profile") {
                SpecRow("Device", device.deviceName)
                SpecRow("Form Factor", device.deviceFormFactor)
                SpecRow("Native Resolution", "${device.widthPx} × ${device.heightPx} px")
                SpecRow("Aspect & Density", "${device.aspectRatioLabel} · ${device.densityDpi} dpi")
                SpecRow(
                    "Color Gamut",
                    when {
                        device.isHdrCapable -> "HDR + Wide Color P3"
                        device.isWideColorGamut -> "Wide Color Display P3"
                        else -> "Standard sRGB"
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearSeenMemory,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, LuminaColors.CardBorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = LuminaColors.AuroraCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Anti-Repeat Seen Memory", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ToggleRuleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(subtitle, color = LuminaColors.TextSecondary, fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = LuminaColors.AuroraViolet
            )
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuminaColors.SurfaceElevated,
        border = BorderStroke(1.dp, LuminaColors.CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 11.dp)
            )
            content()
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = LuminaColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}
