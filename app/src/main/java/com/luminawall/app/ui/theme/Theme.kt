package com.luminawall.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LuminaColors {
    val Obsidian = Color(0xFF07080D)
    val SurfaceDark = Color(0xFF10131F)
    val SurfaceGlass = Color(0xCC151929)
    val CardBorder = Color(0x1FFFFFFF)
    val AuroraViolet = Color(0xFF7C5CFF)
    val AuroraCyan = Color(0xFF22D3EE)
    val AuroraPink = Color(0xFFF472B6)
    val EmeraldGlow = Color(0xFF34D399)
    val AmberGlow = Color(0xFFFBBF24)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val LuminaDarkScheme = darkColorScheme(
    primary = LuminaColors.AuroraViolet,
    onPrimary = Color.White,
    secondary = LuminaColors.AuroraCyan,
    onSecondary = Color(0xFF04131C),
    tertiary = LuminaColors.AuroraPink,
    background = LuminaColors.Obsidian,
    onBackground = LuminaColors.TextPrimary,
    surface = LuminaColors.SurfaceDark,
    onSurface = LuminaColors.TextPrimary,
    surfaceVariant = Color(0xFF1A1F33),
    onSurfaceVariant = LuminaColors.TextSecondary,
    outline = Color(0xFF2A324B)
)

private val LuminaTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun LuminaWallTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LuminaDarkScheme,
        typography = LuminaTypography,
        content = content
    )
}
