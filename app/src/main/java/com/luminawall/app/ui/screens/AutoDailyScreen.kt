package com.luminawall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminawall.app.model.AutoInterval
import com.luminawall.app.model.FamousCategories
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.ui.LuminaUiState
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
    onToggleMatchOrientation: (Boolean) -> Unit,
    onApplyRandomNow: () -> Unit,
    onOpenSourcesManager: () -> Unit
) {
    val cfg = state.autoConfig
    val device = state.deviceInfo
    val activeSources = WallpaperSource.entries.filter { state.sourceSettings.isEffectivelyEnabled(it) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LuminaColors.Obsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp)
            ) {
                Text(
                    text = "Auto Daily",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "Wake up to a fresh 4K masterpiece automatically",
                    color = LuminaColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Master Enable Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.dp,
                    if (cfg.enabled) LuminaColors.AuroraViolet else LuminaColors.CardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (cfg.enabled) {
                                Brush.linearGradient(
                                    listOf(Color(0xFF1F1646), Color(0xFF0E1B2E))
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(LuminaColors.SurfaceDark, LuminaColors.SurfaceDark)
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
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = LuminaColors.AuroraCyan
                                )
                                Text(
                                    text = "Auto-Apply Daily Wallpaper",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (cfg.enabled) {
                                    "Active • ${cfg.interval.label} • ${cfg.target.label}"
                                } else {
                                    "Turn on to refresh automatically in background"
                                },
                                color = if (cfg.enabled) LuminaColors.EmeraldGlow else LuminaColors.TextSecondary,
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

        // Instant Trigger Button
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
                    .height(54.dp)
            ) {
                if (state.isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Fetching & Cropping 4K Wallpaper...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate & Apply Random Wallpaper Now", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (cfg.lastAppliedTimestamp > 0L) {
            item {
                val formatted = SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())
                    .format(Date(cfg.lastAppliedTimestamp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LuminaColors.EmeraldGlow.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, LuminaColors.EmeraldGlow.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LuminaColors.EmeraldGlow)
                        Column {
                            Text("Last Auto-Applied • $formatted", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(cfg.lastAppliedTitle, color = LuminaColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Active Sources Quick Link Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = LuminaColors.SurfaceDark,
                border = BorderStroke(1.dp, LuminaColors.AuroraCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSourcesManager)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = LuminaColors.AuroraCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Connected Wallpaper Sites (${activeSources.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = activeSources.joinToString(" • ") { it.badge },
                            color = LuminaColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text("Manage", color = LuminaColors.AuroraCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Target Screen Selector
        item {
            SectionCard(title = "Apply To") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTarget.entries.forEach { target ->
                        val selected = cfg.target == target
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) LuminaColors.AuroraViolet else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (selected) LuminaColors.AuroraCyan else LuminaColors.CardBorder),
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
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Frequency Selector
        item {
            SectionCard(title = "Refresh Frequency") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoInterval.entries.forEach { interval ->
                        val selected = cfg.interval == interval
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) LuminaColors.AuroraCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (selected) LuminaColors.AuroraCyan else LuminaColors.CardBorder),
                            modifier = Modifier.clickable { onSelectInterval(interval) }
                        ) {
                            Text(
                                text = interval.label,
                                color = if (selected) LuminaColors.AuroraCyan else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Categories to Rotate
        item {
            SectionCard(title = "Categories in Daily Rotation (${cfg.selectedCategoryIds.size})") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FamousCategories.all.forEach { cat ->
                        val selected = cfg.selectedCategoryIds.contains(cat.id)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cat.accentStart.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, if (selected) cat.accentEnd else LuminaColors.CardBorder),
                            modifier = Modifier.clickable { onToggleCategory(cat.id) }
                        ) {
                            Text(
                                text = "${cat.emoji} ${cat.title}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Smart Constraints
        item {
            SectionCard(title = "Smart Optimization") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = LuminaColors.AuroraCyan)
                        Column {
                            Text("Wi-Fi Only Downloads", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Avoid using mobile data for 4K images", color = LuminaColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Switch(checked = cfg.wifiOnly, onCheckedChange = onToggleWifiOnly)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = LuminaColors.EmeraldGlow)
                        Column {
                            Text("Match Device Orientation", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Prefer ${device.suggestedWallhavenRatio} high-res images", color = LuminaColors.TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Switch(checked = cfg.matchDeviceOrientation, onCheckedChange = onToggleMatchOrientation)
                }
            }
        }

        // Detected Hardware Specs Card
        item {
            SectionCard(title = "Detected Display Profile") {
                SpecRow("Device", device.deviceName)
                SpecRow("Form Factor", device.deviceFormFactor)
                SpecRow("Native Resolution", "${device.widthPx} × ${device.heightPx} px")
                SpecRow("Aspect Ratio & DPI", "${device.aspectRatioLabel} • ${device.densityDpi} dpi")
                SpecRow(
                    "Color Gamut",
                    when {
                        device.isHdrCapable -> "HDR + Wide Color P3"
                        device.isWideColorGamut -> "Wide Color Display P3"
                        else -> "Standard sRGB"
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuminaColors.SurfaceDark,
        border = BorderStroke(1.dp, LuminaColors.CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 12.dp)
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
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = LuminaColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
