package com.luminawall.app.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.luminawall.app.model.WallpaperItem
import com.luminawall.app.model.WallpaperTarget
import com.luminawall.app.ui.DownloadProgressState
import com.luminawall.app.ui.theme.LuminaColors
import com.luminawall.app.util.DeviceDisplayInspector
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperDetailOverlay(
    wallpaper: WallpaperItem,
    deviceInfo: DeviceDisplayInfo,
    presets: List<DeviceDownloadPreset>,
    isFavorite: Boolean,
    isApplying: Boolean,
    downloadProgress: DownloadProgressState,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onApply: (WallpaperTarget) -> Unit,
    onDownloadPresets: (List<DeviceDownloadPreset>, ExportFormat, CropMode) -> Unit
) {
    var previewLockScreen by remember { mutableStateOf(false) }
    var showApplySheet by remember { mutableStateOf(false) }
    var showMultiDeviceSheet by remember { mutableStateOf(false) }

    val dominantColor = remember(wallpaper.colors) {
        parseHexOrDefault(wallpaper.colors.firstOrNull(), LuminaColors.AuroraViolet)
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
                .background(LuminaColors.Obsidian)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(wallpaper.fullUrl)
                    .crossfade(350)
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
                            0.0f to Color.Black.copy(alpha = 0.55f),
                            0.25f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.9f)
                        )
                    )
            )

            // Interactive Lock Screen Clock Preview Overlay
            AnimatedVisibility(
                visible = previewLockScreen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp)
            ) {
                val now = remember { LocalDateTime.now() }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = now.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = now.format(DateTimeFormatter.ofPattern("HH:mm")),
                        color = Color.White,
                        fontSize = 78.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-2).sp
                    )
                }
            }

            // Top Glass Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }

                // Source Chip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x990C0F1A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = wallpaper.source.badge,
                        color = LuminaColors.AuroraCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCircleButton(onClick = { previewLockScreen = !previewLockScreen }) {
                        Icon(
                            imageVector = if (previewLockScreen) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Lock Screen Preview",
                            tint = if (previewLockScreen) LuminaColors.AuroraCyan else Color.White
                        )
                    }
                    GlassCircleButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFF4D8D) else Color.White
                        )
                    }
                }
            }

            // Bottom Glass Studio Panel
            AnimatedVisibility(
                visible = !previewLockScreen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xD90E111C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (wallpaper.title.isNotBlank() || wallpaper.author.isNotBlank()) {
                            Column {
                                if (wallpaper.title.isNotBlank()) {
                                    Text(
                                        text = wallpaper.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (wallpaper.author.isNotBlank()) {
                                    Text(
                                        text = wallpaper.author,
                                        color = LuminaColors.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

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
                                    Surface(
                                        color = dominantColor.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, dominantColor.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = wallpaper.qualityBadge,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${wallpaper.resolutionText} • ${wallpaper.formattedSize}",
                                        color = LuminaColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = DeviceDisplayInspector.evaluateFitMessage(
                                        wallpaper.width,
                                        wallpaper.height,
                                        deviceInfo
                                    ),
                                    color = LuminaColors.EmeraldGlow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                wallpaper.colors.take(4).forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(parseHexOrDefault(hex, LuminaColors.AuroraViolet))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    )
                                }
                            }
                        }

                        if (downloadProgress.active) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Exporting ${downloadProgress.currentLabel} (${downloadProgress.completed}/${downloadProgress.total})...",
                                    color = LuminaColors.AuroraCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        if (downloadProgress.total > 0) {
                                            downloadProgress.completed.toFloat() / downloadProgress.total.toFloat()
                                        } else 0f
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = LuminaColors.AuroraCyan,
                                    trackColor = Color.White.copy(alpha = 0.12f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { showMultiDeviceSheet = true },
                                enabled = !downloadProgress.active && !isApplying,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(54.dp)
                            ) {
                                Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Any Size", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { showApplySheet = true },
                                enabled = !isApplying && !downloadProgress.active,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminaColors.AuroraViolet,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(54.dp)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(19.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Apply HD", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Apply Target Sheet
    if (showApplySheet) {
        ModalBottomSheet(
            onDismissRequest = { showApplySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuminaColors.SurfaceDark,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Set Wallpaper",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Smart-fitted to your ${deviceInfo.deviceName} (${deviceInfo.widthPx} × ${deviceInfo.heightPx})",
                    color = LuminaColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                ApplyOptionRow(Icons.Rounded.Home, "Home Screen", "Crisp fit behind your icons") {
                    showApplySheet = false
                    onApply(WallpaperTarget.HOME)
                }
                ApplyOptionRow(Icons.Rounded.Lock, "Lock Screen", "Clean frame for your lock clock") {
                    showApplySheet = false
                    onApply(WallpaperTarget.LOCK)
                }
                ApplyOptionRow(Icons.Rounded.Layers, "Home & Lock Screen", "Unified seamless experience") {
                    showApplySheet = false
                    onApply(WallpaperTarget.BOTH)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Multi-Device + Custom ANY Resolution Download Sheet
    if (showMultiDeviceSheet) {
        val customPresets = remember { mutableStateListOf<DeviceDownloadPreset>() }
        val selectedIds = remember { mutableStateListOf("current_device") }
        var customWidthText by remember { mutableStateOf(deviceInfo.widthPx.toString()) }
        var customHeightText by remember { mutableStateOf(deviceInfo.heightPx.toString()) }
        var selectedFormat by remember { mutableStateOf(ExportFormat.JPEG_HQ) }
        var selectedCropMode by remember { mutableStateOf(CropMode.CENTER_CROP) }
        var customError by remember { mutableStateOf<String?>(null) }

        val quickResolutions = remember {
            listOf(
                "8K UHD" to (7680 to 4320),
                "5K" to (5120 to 2880),
                "4K" to (3840 to 2160),
                "2K QHD" to (2560 to 1440),
                "FHD+" to (1080 to 2400),
                "iPhone Pro" to (1320 to 2868),
                "Square" to (2048 to 2048)
            )
        }

        val allPresets = customPresets + presets

        ModalBottomSheet(
            onDismissRequest = { showMultiDeviceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LuminaColors.SurfaceDark,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Download in Any Resolution",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Enter any exact pixel size (200–8192 px) or pick multi-device presets below",
                    color = LuminaColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Custom Resolution Builder Card
                    item(key = "custom_builder") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = LuminaColors.AuroraViolet.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LuminaColors.AuroraViolet.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AspectRatio,
                                        contentDescription = null,
                                        tint = LuminaColors.AuroraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Custom Exact Resolution",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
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
                                        label = { Text("Width (px)", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LuminaColors.AuroraCyan,
                                            unfocusedBorderColor = LuminaColors.CardBorder,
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
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "Swap Width and Height",
                                            tint = LuminaColors.AuroraCyan
                                        )
                                    }

                                    OutlinedTextField(
                                        value = customHeightText,
                                        onValueChange = { v ->
                                            customHeightText = v.filter { it.isDigit() }.take(4)
                                            customError = null
                                        },
                                        singleLine = true,
                                        label = { Text("Height (px)", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LuminaColors.AuroraCyan,
                                            unfocusedBorderColor = LuminaColors.CardBorder,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Quick Tap Resolution Chips
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    items(quickResolutions) { (label, dims) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, LuminaColors.CardBorder),
                                            modifier = Modifier.clickable {
                                                customWidthText = dims.first.toString()
                                                customHeightText = dims.second.toString()
                                                customError = null
                                            }
                                        ) {
                                            Text(
                                                text = "$label (${dims.first}×${dims.second})",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                if (customError != null) {
                                    Text(
                                        text = customError!!,
                                        color = Color(0xFFFF6B6B),
                                        fontSize = 11.sp
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val w = customWidthText.toIntOrNull()
                                            val h = customHeightText.toIntOrNull()
                                            if (w == null || h == null || w !in 200..8192 || h !in 200..8192) {
                                                customError = "Enter width & height between 200 and 8192 px"
                                            } else {
                                                val id = "custom_${w}x${h}"
                                                if (customPresets.none { it.id == id }) {
                                                    customPresets.add(
                                                        0,
                                                        DeviceDownloadPreset(
                                                            id = id,
                                                            label = "Custom ${w} × ${h}",
                                                            subtitle = "Exact custom resolution • ${selectedCropMode.label}",
                                                            width = w,
                                                            height = h,
                                                            isCustom = true
                                                        )
                                                    )
                                                }
                                                if (!selectedIds.contains(id)) selectedIds.add(id)
                                                customError = null
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White.copy(alpha = 0.14f),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add to Pack", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            val w = customWidthText.toIntOrNull()
                                            val h = customHeightText.toIntOrNull()
                                            if (w == null || h == null || w !in 200..8192 || h !in 200..8192) {
                                                customError = "Enter width & height between 200 and 8192 px"
                                            } else {
                                                val exactPreset = DeviceDownloadPreset(
                                                    id = "custom_${w}x${h}",
                                                    label = "Custom ${w} × ${h}",
                                                    subtitle = "Exact custom resolution",
                                                    width = w,
                                                    height = h,
                                                    isCustom = true
                                                )
                                                showMultiDeviceSheet = false
                                                onDownloadPresets(listOf(exactPreset), selectedFormat, selectedCropMode)
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LuminaColors.AuroraCyan,
                                            contentColor = Color(0xFF04131C)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save Exact Size", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }

                    // Format & Scaling Mode Row
                    item(key = "export_options") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                val active = selectedFormat == fmt
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) LuminaColors.AuroraCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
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
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                            CropMode.entries.forEach { mode ->
                                val active = selectedCropMode == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) LuminaColors.AuroraViolet.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(1.dp, if (active) LuminaColors.AuroraViolet else LuminaColors.CardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedCropMode = mode }
                                ) {
                                    Text(
                                        text = if (mode == CropMode.CENTER_CROP) "Fill Crop" else "Fit Full",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Multi-Device Preset Checklist
                    items(allPresets, key = { it.id }) { preset ->
                        val checked = selectedIds.contains(preset.id)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (checked) LuminaColors.AuroraViolet.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(
                                1.dp,
                                if (checked) LuminaColors.AuroraViolet else LuminaColors.CardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(preset.id) else selectedIds.add(preset.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        color = if (preset.isRecommendedForCurrentDevice) LuminaColors.EmeraldGlow else LuminaColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedIds.contains(preset.id)) selectedIds.add(preset.id)
                                        } else {
                                            selectedIds.remove(preset.id)
                                        }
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
                    onClick = {
                        val chosen = allPresets.filter { selectedIds.contains(it.id) }
                        showMultiDeviceSheet = false
                        onDownloadPresets(chosen, selectedFormat, selectedCropMode)
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuminaColors.AuroraViolet,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Download Selected Pack (${selectedIds.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ApplyOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, LuminaColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LuminaColors.AuroraViolet.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = LuminaColors.AuroraCyan)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = LuminaColors.TextSecondary, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.Check, contentDescription = null, tint = LuminaColors.TextSecondary)
        }
    }
}

@Composable
private fun GlassCircleButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color(0x990C0F1A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = Modifier.size(46.dp)
    ) {
        IconButton(onClick = onClick) {
            content()
        }
    }
}

private fun presetIcon(preset: DeviceDownloadPreset) = when {
    preset.isCustom -> Icons.Rounded.AspectRatio
    preset.id == "current_device" || preset.id == "phone_qhd" -> Icons.Rounded.PhoneAndroid
    preset.id == "foldable" || preset.id == "tablet" -> Icons.Rounded.TabletAndroid
    preset.id == "desktop_4k" || preset.id == "desktop_5k" || preset.id == "ultrawide" -> Icons.Rounded.DesktopWindows
    preset.id == "smartwatch" -> Icons.Rounded.Watch
    else -> Icons.Rounded.Download
}

fun parseHexOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}
