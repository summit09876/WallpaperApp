package com.luminawall.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.luminawall.app.model.CropMode
import com.luminawall.app.model.DeviceDisplayInfo
import com.luminawall.app.model.DeviceDownloadPreset
import com.luminawall.app.model.ExportFormat
import com.luminawall.app.model.WallpaperAdjustments
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.ui.DownloadProgressState
import com.luminawall.app.ui.theme.LuminaColors
import com.luminawall.app.util.DeviceDisplayInspector
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class PreviewMode(val label: String) {
    CLEAN("Clean"),
    LOCK("Lock"),
    HOME("Home")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperDetailOverlay(
    feed: List<WallpaperItem>,
    startIndex: Int,
    deviceInfo: DeviceDisplayInfo,
    presets: List<DeviceDownloadPreset>,
    favorites: List<WallpaperItem>,
    isApplying: Boolean,
    downloadProgress: DownloadProgressState,
    onDismiss: () -> Unit,
    onToggleFavorite: (WallpaperItem) -> Unit,
    onApply: (WallpaperItem, WallpaperTarget, WallpaperAdjustments) -> Unit,
    onDownloadPresets: (WallpaperItem, List<DeviceDownloadPreset>, ExportFormat, CropMode, WallpaperAdjustments) -> Unit,
    onMessage: (String) -> Unit,
    onFilterByColor: (String) -> Unit
) {
    val context = LocalContext.current
    val safeStart = startIndex.coerceIn(0, (feed.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { feed.size })

    var chromeVisible by remember { mutableStateOf(true) }
    var previewMode by remember { mutableStateOf(PreviewMode.CLEAN) }
    var showAdjustments by remember { mutableStateOf(false) }
    var showApplySheet by remember { mutableStateOf(false) }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }

    var adjustments by remember { mutableStateOf(WallpaperAdjustments()) }
    var currentPageZoomed by remember { mutableStateOf(false) }

    val currentWallpaper = feed.getOrNull(pagerState.currentPage) ?: return
    val isFavorite = favorites.any { it.id == currentWallpaper.id }

    LaunchedEffect(pagerState.currentPage) {
        currentPageZoomed = false
    }

    val colorMatrixFilter = remember(adjustments.saturation) {
        if (adjustments.saturation == 1f) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(adjustments.saturation) })
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LuminaColors.VoidBlack)
        ) {
            // Swipeable Fullscreen Wallpaper Pager with Progressive Loading & Pinch-Zoom
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !currentPageZoomed,
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val item = feed[pageIdx]
                ZoomableProgressiveImage(
                    wallpaper = item,
                    adjustments = adjustments,
                    colorFilter = colorMatrixFilter,
                    onTap = {
                        if (showAdjustments) showAdjustments = false
                        else chromeVisible = !chromeVisible
                    },
                    onZoomChanged = { zoomed ->
                        if (pageIdx == pagerState.currentPage) currentPageZoomed = zoomed
                    }
                )
            }

            // OLED Dim / Brightness Overlay matching exact bitmap bake
            if (adjustments.dimLevel < -0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (-adjustments.dimLevel).coerceIn(0f, 0.75f)))
                )
            } else if (adjustments.dimLevel > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = adjustments.dimLevel.coerceIn(0f, 0.35f)))
                )
            }

            // Subtle protective edge scrims only when chrome is visible
            if (chromeVisible && previewMode == PreviewMode.CLEAN) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.50f),
                                0.16f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.78f)
                            )
                        )
                )
            }

            // Interactive Lock Screen Overlay
            AnimatedVisibility(
                visible = previewMode == PreviewMode.LOCK,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                LockScreenMockupOverlay()
            }

            // Interactive Home Screen Overlay
            AnimatedVisibility(
                visible = previewMode == PreviewMode.HOME,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                HomeScreenMockupOverlay()
            }

            // Top Glass Action Bar
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    // 3-Mode Preview Switcher Pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xB8090C16),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            PreviewMode.entries.forEach { mode ->
                                val active = previewMode == mode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (active) LuminaColors.AuroraViolet.copy(alpha = 0.85f) else Color.Transparent
                                        )
                                        .clickable { previewMode = mode }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) Color.White else Color.White.copy(alpha = 0.7f),
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    GlassCircleButton(onClick = { onToggleFavorite(currentWallpaper) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Save to Vault",
                            tint = if (isFavorite) LuminaColors.AuroraPink else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom Compact Studio Dock + Expandable Adjust Drawer
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Export progress bar
                    if (downloadProgress.active) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xDD0B0E18),
                            border = BorderStroke(1.dp, LuminaColors.AuroraCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Saving ${downloadProgress.currentLabel} (${downloadProgress.completed}/${downloadProgress.total})…",
                                    color = LuminaColors.AuroraCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        if (downloadProgress.total > 0) {
                                            downloadProgress.completed.toFloat() / downloadProgress.total.toFloat()
                                        } else 0f
                                    },
                                    color = LuminaColors.AuroraCyan,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }

                    // Expandable Studio Adjustments Drawer (Dim / Blur / Saturation)
                    AnimatedVisibility(
                        visible = showAdjustments,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xEB0B0E18),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Studio Adjustments",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Reset",
                                        color = LuminaColors.AuroraCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable { adjustments = WallpaperAdjustments() }
                                    )
                                }

                                AdjustSliderRow(
                                    icon = Icons.Rounded.Brightness6,
                                    label = "OLED Dim",
                                    valueText = "${(adjustments.dimLevel * 100).roundToInt()}%",
                                    value = adjustments.dimLevel,
                                    range = -0.60f..0.25f,
                                    onValueChange = { adjustments = adjustments.copy(dimLevel = it) }
                                )
                                AdjustSliderRow(
                                    icon = Icons.Rounded.BlurOn,
                                    label = "Blur",
                                    valueText = "${(adjustments.blurAmount * 100).roundToInt()}%",
                                    value = adjustments.blurAmount,
                                    range = 0f..1f,
                                    onValueChange = { adjustments = adjustments.copy(blurAmount = it) }
                                )
                                AdjustSliderRow(
                                    icon = Icons.Rounded.Contrast,
                                    label = "Saturation",
                                    valueText = "${(adjustments.saturation * 100).roundToInt()}%",
                                    value = adjustments.saturation,
                                    range = 0f..1.5f,
                                    onValueChange = { adjustments = adjustments.copy(saturation = it) }
                                )
                            }
                        }
                    }

                    // Slim Editorial Metadata Line
                    if (previewMode == PreviewMode.CLEAN && !showAdjustments) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentWallpaper.title.ifBlank { currentWallpaper.categoryName },
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentWallpaper.source.badge} · ${currentWallpaper.resolutionText} · ${currentWallpaper.qualityBadge} · ${pagerState.currentPage + 1}/${feed.size}",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Sleek Frosted Glass Bottom Dock
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xDC0B0E18),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockIconAction(
                                icon = Icons.Rounded.Tune,
                                label = "Adjust",
                                highlighted = showAdjustments || !adjustments.isDefault,
                                onClick = { showAdjustments = !showAdjustments }
                            )
                            DockIconAction(
                                icon = Icons.Rounded.Info,
                                label = "Info",
                                highlighted = false,
                                onClick = { showInfoSheet = true }
                            )
                            DockIconAction(
                                icon = Icons.Rounded.Download,
                                label = "Save",
                                highlighted = false,
                                onClick = { showDownloadSheet = true }
                            )
                            DockIconAction(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                highlighted = false,
                                onClick = { shareWallpaper(context, currentWallpaper) }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = { showApplySheet = true },
                                enabled = !isApplying && !downloadProgress.active,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminaColors.AuroraViolet,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(17.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Metadata & Color Palette Sheet
    if (showInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuminaColors.SurfaceElevated,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = currentWallpaper.title.ifBlank { currentWallpaper.categoryName },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                if (currentWallpaper.author.isNotBlank()) {
                    Text(
                        text = currentWallpaper.author,
                        color = LuminaColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LuminaColors.SurfaceGlassLight,
                    border = BorderStroke(1.dp, LuminaColors.CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetaRow("Quality", "${currentWallpaper.qualityBadge} (${currentWallpaper.resolutionText})")
                        MetaRow("Format & Size", "${currentWallpaper.fileType.uppercase()} · ${currentWallpaper.formattedSize}")
                        MetaRow("Source", currentWallpaper.source.displayName)
                        MetaRow("Fit Check", DeviceDisplayInspector.evaluateFitMessage(currentWallpaper.width, currentWallpaper.height, deviceInfo))
                    }
                }

                if (currentWallpaper.colors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Color Palette (tap to copy hex)",
                            color = LuminaColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            currentWallpaper.colors.take(5).forEach { hex ->
                                val cleanHex = if (hex.startsWith("#")) hex else "#$hex"
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Color", cleanHex))
                                        showInfoSheet = false
                                        onFilterByColor(cleanHex)
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(parseHexOrDefault(cleanHex, LuminaColors.AuroraViolet))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(cleanHex.uppercase(), color = LuminaColors.TextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }

                if (currentWallpaper.sourcePageUrl.isNotBlank()) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentWallpaper.sourcePageUrl)))
                            }.onFailure { onMessage("Unable to open source link") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LuminaColors.SurfaceGlassLight,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Original Source", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Apply Target Sheet
    if (showApplySheet) {
        ModalBottomSheet(
            onDismissRequest = { showApplySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuminaColors.SurfaceElevated,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Set Wallpaper", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    text = buildString {
                        append("Fitted to ${deviceInfo.deviceName} (${deviceInfo.widthPx}×${deviceInfo.heightPx})")
                        if (!adjustments.isDefault) append(" · With live adjustments")
                    },
                    color = LuminaColors.TextSecondary,
                    fontSize = 12.sp
                )
                ApplyOptionRow(Icons.Rounded.Home, "Home Screen", "Clean framing behind app icons") {
                    showApplySheet = false
                    onApply(currentWallpaper, WallpaperTarget.HOME, adjustments)
                }
                ApplyOptionRow(Icons.Rounded.Lock, "Lock Screen", "Balanced backdrop for lock clock") {
                    showApplySheet = false
                    onApply(currentWallpaper, WallpaperTarget.LOCK, adjustments)
                }
                ApplyOptionRow(Icons.Rounded.Layers, "Home & Lock Screen", "Unified look everywhere") {
                    showApplySheet = false
                    onApply(currentWallpaper, WallpaperTarget.BOTH, adjustments)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Multi-Device + Any Custom Resolution Export Sheet
    if (showDownloadSheet) {
        ExportResolutionSheet(
            wallpaper = currentWallpaper,
            deviceInfo = deviceInfo,
            presets = presets,
            hasAdjustments = !adjustments.isDefault,
            onDismiss = { showDownloadSheet = false },
            onExport = { chosen, fmt, crop ->
                showDownloadSheet = false
                onDownloadPresets(currentWallpaper, chosen, fmt, crop, adjustments)
            }
        )
    }
}

@Composable
private fun ZoomableProgressiveImage(
    wallpaper: WallpaperItem,
    adjustments: WallpaperAdjustments,
    colorFilter: ColorFilter?,
    onTap: () -> Unit,
    onZoomChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var scale by remember(wallpaper.id) { mutableFloatStateOf(1f) }
    var offsetX by remember(wallpaper.id) { mutableFloatStateOf(0f) }
    var offsetY by remember(wallpaper.id) { mutableFloatStateOf(0f) }
    var fullLoaded by remember(wallpaper.id) { mutableStateOf(false) }
    var fullFailed by remember(wallpaper.id) { mutableStateOf(false) }
    var retryToken by remember(wallpaper.id) { mutableIntStateOf(0) }

    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (adjustments.blurAmount * 22f).dp
    } else 0.dp

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(wallpaper.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            scale = 2.4f
                        }
                    }
                )
            }
            .pointerInput(wallpaper.id, scale > 1.05f) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = nextScale
                    if (nextScale > 1.05f) {
                        val maxX = (nextScale - 1f) * 520f
                        val maxY = (nextScale - 1f) * 900f
                        offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                        offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
                translationY = offsetY
            }
            .let { if (blurDp > 0.dp) it.blur(blurDp) else it }

        // Step 1: Instant cached thumbnail layer so screen is NEVER blank
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(wallpaper.thumbUrl)
                .crossfade(180)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = imageModifier
        )

        // Step 2: Crisp full-resolution master layer overlaid once ready
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data("${wallpaper.fullUrl}${if (retryToken > 0) (if (wallpaper.fullUrl.contains("?")) "&r=$retryToken" else "?r=$retryToken") else ""}")
                .crossfade(320)
                .build(),
            contentDescription = wallpaper.title.ifBlank { wallpaper.categoryName },
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            onLoading = {
                fullLoaded = false
                fullFailed = false
            },
            onSuccess = {
                fullLoaded = true
                fullFailed = false
            },
            onError = {
                fullLoaded = false
                fullFailed = true
            },
            modifier = imageModifier
        )

        // Compact floating loading/retry chip
        if (!fullLoaded && !fullFailed) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xBB090C16),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = LuminaColors.AuroraCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Loading ${wallpaper.qualityBadge} master…",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (fullFailed) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xCC1A1014),
                border = BorderStroke(0.75.dp, LuminaColors.DangerRed.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable { retryToken++ }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Tap to retry full-res load", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LockScreenMockupOverlay() {
    val now = remember { LocalDateTime.now() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 86.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = now.format(DateTimeFormatter.ofPattern("HH:mm")),
                color = Color.White,
                fontSize = 86.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-3).sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x66000000),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Mail, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("2 notifications", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Fingerprint sensor ring + bottom lock shortcuts
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    .background(Color(0x44000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeScreenMockupOverlay() {
    val mockApps = remember {
        listOf(
            Triple("Camera", Icons.Rounded.CameraAlt, Color(0xFF334155)),
            Triple("Gallery", Icons.Rounded.PhotoLibrary, Color(0xFF7C3AED)),
            Triple("Music", Icons.Rounded.MusicNote, Color(0xFFEC4899)),
            Triple("Settings", Icons.Rounded.Settings, Color(0xFF475569)),
            Triple("Mail", Icons.Rounded.Mail, Color(0xFF2563EB)),
            Triple("Search", Icons.Rounded.Search, Color(0xFF0891B2)),
            Triple("Vault", Icons.Rounded.Favorite, Color(0xFFE11D48)),
            Triple("Auto", Icons.Rounded.Wallpaper, Color(0xFF059669))
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 92.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Fake translucent search pill
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0x550A0D16),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                Text("Search apps & web", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
            }
        }

        // Mock icon rows to test wallpaper legibility behind icons
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            mockApps.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    row.forEach { (label, icon, bg) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg.copy(alpha = 0.88f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(44.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportResolutionSheet(
    wallpaper: WallpaperItem,
    deviceInfo: DeviceDisplayInfo,
    presets: List<DeviceDownloadPreset>,
    hasAdjustments: Boolean,
    onDismiss: () -> Unit,
    onExport: (List<DeviceDownloadPreset>, ExportFormat, CropMode) -> Unit
) {
    val customPresets = remember { mutableStateListOf<DeviceDownloadPreset>() }
    val selectedIds = remember { mutableStateListOf("current_device") }
    var customWidthText by remember { mutableStateOf(deviceInfo.widthPx.toString()) }
    var customHeightText by remember { mutableStateOf(deviceInfo.heightPx.toString()) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPEG_HQ) }
    var selectedCropMode by remember { mutableStateOf(CropMode.CENTER_CROP) }
    var customError by remember { mutableStateOf<String?>(null) }

    val quickResolutions = remember {
        listOf(
            "8K" to (7680 to 4320),
            "5K" to (5120 to 2880),
            "4K" to (3840 to 2160),
            "QHD" to (2560 to 1440),
            "FHD+" to (1080 to 2400),
            "Square" to (2048 to 2048)
        )
    }

    val allPresets = customPresets + presets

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
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Text("Save in Any Resolution", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
                text = if (hasAdjustments) "Custom sizes & live studio adjustments will be baked in" else "Enter exact pixels (200–8192) or batch-export presets",
                color = LuminaColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "custom_builder") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LuminaColors.AuroraViolet.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LuminaColors.AuroraViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = LuminaColors.AuroraCyan, modifier = Modifier.size(17.dp))
                                Text("Exact Custom Size", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customWidthText,
                                    onValueChange = { v ->
                                        customWidthText = v.filter { it.isDigit() }.take(4)
                                        customError = null
                                    },
                                    singleLine = true,
                                    label = { Text("Width", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = LuminaColors.AuroraCyan,
                                        unfocusedBorderColor = LuminaColors.CardBorderStrong,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val tmp = customWidthText
                                        customWidthText = customHeightText
                                        customHeightText = tmp
                                    }
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap", tint = LuminaColors.AuroraCyan)
                                }
                                OutlinedTextField(
                                    value = customHeightText,
                                    onValueChange = { v ->
                                        customHeightText = v.filter { it.isDigit() }.take(4)
                                        customError = null
                                    },
                                    singleLine = true,
                                    label = { Text("Height", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = LuminaColors.AuroraCyan,
                                        unfocusedBorderColor = LuminaColors.CardBorderStrong,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(quickResolutions) { (label, dims) ->
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = LuminaColors.SurfaceGlassLight,
                                        border = BorderStroke(0.75.dp, LuminaColors.CardBorder),
                                        modifier = Modifier.clickable {
                                            customWidthText = dims.first.toString()
                                            customHeightText = dims.second.toString()
                                            customError = null
                                        }
                                    ) {
                                        Text(
                                            text = "$label ${dims.first}×${dims.second}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            if (customError != null) {
                                Text(customError!!, color = LuminaColors.DangerRed, fontSize = 11.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val w = customWidthText.toIntOrNull()
                                        val h = customHeightText.toIntOrNull()
                                        if (w == null || h == null || w !in 200..8192 || h !in 200..8192) {
                                            customError = "Use dimensions between 200 and 8192 px"
                                        } else {
                                            val id = "custom_${w}x${h}"
                                            if (customPresets.none { it.id == id }) {
                                                customPresets.add(
                                                    0,
                                                    DeviceDownloadPreset(id, "Custom $w × $h", selectedCropMode.label, w, h, isCustom = true)
                                                )
                                            }
                                            if (!selectedIds.contains(id)) selectedIds.add(id)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LuminaColors.SurfaceGlassLight, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Size", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val w = customWidthText.toIntOrNull()
                                        val h = customHeightText.toIntOrNull()
                                        if (w == null || h == null || w !in 200..8192 || h !in 200..8192) {
                                            customError = "Use dimensions between 200 and 8192 px"
                                        } else {
                                            onExport(
                                                listOf(DeviceDownloadPreset("custom_${w}x${h}", "Custom $w × $h", "Exact size", w, h, isCustom = true)),
                                                selectedFormat,
                                                selectedCropMode
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LuminaColors.AuroraCyan, contentColor = Color(0xFF04131C)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Now", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                item(key = "format_row") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            val active = selectedFormat == fmt
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (active) LuminaColors.AuroraCyan.copy(alpha = 0.2f) else LuminaColors.SurfaceGlassLight,
                                border = BorderStroke(1.dp, if (active) LuminaColors.AuroraCyan else LuminaColors.CardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedFormat = fmt }
                            ) {
                                Text(
                                    text = fmt.label,
                                    color = if (active) LuminaColors.AuroraCyan else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                        CropMode.entries.forEach { mode ->
                            val active = selectedCropMode == mode
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (active) LuminaColors.AuroraViolet.copy(alpha = 0.28f) else LuminaColors.SurfaceGlassLight,
                                border = BorderStroke(1.dp, if (active) LuminaColors.AuroraViolet else LuminaColors.CardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCropMode = mode }
                            ) {
                                Text(
                                    text = mode.label,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                items(allPresets, key = { it.id }) { preset ->
                    val checked = selectedIds.contains(preset.id)
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = if (checked) LuminaColors.AuroraViolet.copy(alpha = 0.16f) else LuminaColors.SurfaceGlassLight,
                        border = BorderStroke(1.dp, if (checked) LuminaColors.AuroraViolet else LuminaColors.CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedIds.remove(preset.id) else selectedIds.add(preset.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = presetIcon(preset),
                                contentDescription = null,
                                tint = when {
                                    preset.isCustom -> LuminaColors.AuroraPink
                                    preset.isRecommendedForCurrentDevice -> LuminaColors.AuroraCyan
                                    else -> Color.White
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    preset.subtitle,
                                    color = if (preset.isRecommendedForCurrentDevice) LuminaColors.EmeraldGlow else LuminaColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selectedIds.contains(preset.id)) selectedIds.add(preset.id)
                                    } else selectedIds.remove(preset.id)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = LuminaColors.AuroraViolet,
                                    uncheckedColor = LuminaColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onExport(allPresets.filter { selectedIds.contains(it.id) }, selectedFormat, selectedCropMode) },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LuminaColors.AuroraViolet, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download Pack (${selectedIds.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AdjustSliderRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = LuminaColors.AuroraCyan, modifier = Modifier.size(16.dp))
                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(valueText, color = LuminaColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = LuminaColors.AuroraCyan,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun DockIconAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) LuminaColors.AuroraCyan.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) LuminaColors.AuroraCyan else Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = if (highlighted) LuminaColors.AuroraCyan else Color.White.copy(alpha = 0.72f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ApplyOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LuminaColors.SurfaceGlassLight,
        border = BorderStroke(1.dp, LuminaColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LuminaColors.AuroraViolet.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = LuminaColors.AuroraCyan, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = LuminaColors.TextSecondary, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.Check, contentDescription = null, tint = LuminaColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GlassCircleButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color(0xB8090C16),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
        modifier = Modifier.size(42.dp)
    ) {
        IconButton(onClick = onClick) { content() }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = LuminaColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun presetIcon(preset: DeviceDownloadPreset): ImageVector = when {
    preset.isCustom -> Icons.Rounded.AspectRatio
    preset.id == "current_device" || preset.id == "phone_qhd" -> Icons.Rounded.PhoneAndroid
    preset.id == "foldable" || preset.id == "tablet" -> Icons.Rounded.TabletAndroid
    preset.id == "desktop_4k" || preset.id == "desktop_5k" || preset.id == "ultrawide" -> Icons.Rounded.DesktopWindows
    preset.id == "smartwatch" -> Icons.Rounded.Watch
    else -> Icons.Rounded.Download
}

private fun shareWallpaper(context: Context, wallpaper: WallpaperItem) {
    val shareUrl = wallpaper.sourcePageUrl.ifBlank { wallpaper.fullUrl }
    val text = "${wallpaper.title.ifBlank { wallpaper.categoryName }} (${wallpaper.qualityBadge}) — $shareUrl"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share Wallpaper"))
    }
}
