package com.luminawall.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminawall.app.model.SourceSettings
import com.luminawall.app.model.WallpaperSource
import com.luminawall.app.ui.theme.LuminaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesManagerSheet(
    currentSettings: SourceSettings,
    onDismiss: () -> Unit,
    onSave: (SourceSettings) -> Unit
) {
    var enabledSet by remember(currentSettings) { mutableStateOf(currentSettings.enabledSources) }
    var unsplashKey by remember(currentSettings) { mutableStateOf(currentSettings.unsplashAccessKey) }
    var pixabayKey by remember(currentSettings) { mutableStateOf(currentSettings.pixabayApiKey) }
    var wallhavenKey by remember(currentSettings) { mutableStateOf(currentSettings.wallhavenApiKey) }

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
            Text(
                text = "Wallpaper Sources",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = "4 sources work free instantly. Optional keys boost rate limits or unlock Unsplash & Pixabay.",
                color = LuminaColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(WallpaperSource.entries, key = { it.id }) { source ->
                    val isEnabled = enabledSet.contains(source)
                    val hasKey = when (source) {
                        WallpaperSource.UNSPLASH -> unsplashKey.isNotBlank()
                        WallpaperSource.PIXABAY -> pixabayKey.isNotBlank()
                        else -> true
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LuminaColors.SurfaceGlassLight,
                        border = BorderStroke(
                            1.dp,
                            if (isEnabled && hasKey) LuminaColors.AuroraViolet.copy(alpha = 0.65f) else LuminaColors.CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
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
                                        Text(
                                            text = source.displayName,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when {
                                                !source.requiresKey -> LuminaColors.EmeraldGlow.copy(alpha = 0.16f)
                                                hasKey -> LuminaColors.AuroraCyan.copy(alpha = 0.18f)
                                                else -> LuminaColors.AmberGlow.copy(alpha = 0.18f)
                                            }
                                        ) {
                                            Text(
                                                text = when {
                                                    !source.requiresKey -> "Free"
                                                    hasKey -> "Active"
                                                    else -> "Key Optional"
                                                },
                                                color = when {
                                                    !source.requiresKey -> LuminaColors.EmeraldGlow
                                                    hasKey -> LuminaColors.AuroraCyan
                                                    else -> LuminaColors.AmberGlow
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = source.description,
                                        color = LuminaColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        val next = enabledSet.toMutableSet()
                                        if (checked) next.add(source) else if (next.size > 1) next.remove(source)
                                        enabledSet = next
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = LuminaColors.AuroraViolet
                                    )
                                )
                            }

                            if (source == WallpaperSource.WALLHAVEN && isEnabled) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = wallhavenKey,
                                    onValueChange = { wallhavenKey = it },
                                    singleLine = true,
                                    label = { Text("Optional Wallhaven Key (higher limits)", fontSize = 11.sp) },
                                    colors = keyFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (source == WallpaperSource.UNSPLASH && isEnabled) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = unsplashKey,
                                    onValueChange = { unsplashKey = it },
                                    singleLine = true,
                                    label = { Text("Unsplash Access Key (${source.keyUrlHint})", fontSize = 11.sp) },
                                    colors = keyFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (source == WallpaperSource.PIXABAY && isEnabled) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = pixabayKey,
                                    onValueChange = { pixabayKey = it },
                                    singleLine = true,
                                    label = { Text("Pixabay API Key (${source.keyUrlHint})", fontSize = 11.sp) },
                                    colors = keyFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        SourceSettings(
                            enabledSources = enabledSet,
                            unsplashAccessKey = unsplashKey.trim(),
                            pixabayApiKey = pixabayKey.trim(),
                            wallhavenApiKey = wallhavenKey.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LuminaColors.AuroraViolet,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save & Refresh Feed", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun keyFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LuminaColors.AuroraCyan,
    unfocusedBorderColor = LuminaColors.CardBorderStrong,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White
)
