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
    // True OLED layered depth hierarchy
    val VoidBlack = Color(0xFF040508)
    val Obsidian = Color(0xFF07080D)
    val SurfaceElevated = Color(0xFF10131C)
    val SurfaceCard = Color(0xFF141824)
    val SurfaceGlass = Color(0xD60F121D)
    val SurfaceGlassLight = Color(0x14FFFFFF)
    val CardBorder = Color(0x14FFFFFF)
    val CardBorderStrong = Color(0x28FFFFFF)

    // Refined electric accent pair
    val AuroraViolet = Color(0xFF8B6BFF)
    val AuroraVioletDeep = Color(0xFF5B3CE6)
    val AuroraCyan = Color(0xFF2CE0F5)
    val AuroraPink = Color(0xFFFF5C97)
    val EmeraldGlow = Color(0xFF34D399)
    val AmberGlow = Color(0xFFFBBF24)
    val DangerRed = Color(0xFFFF5F6D)

    // High-contrast readable text tokens
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextTertiary = Color(0xFF64748B)
}

private val LuminaDarkScheme = darkColorScheme(
    primary = LuminaColors.AuroraViolet,
    onPrimary = Color.White,
    secondary = LuminaColors.AuroraCyan,
    onSecondary = Color(0xFF03151B),
    tertiary = LuminaColors.AuroraPink,
    background = LuminaColors.VoidBlack,
    onBackground = LuminaColors.TextPrimary,
    surface = LuminaColors.SurfaceElevated,
    onSurface = LuminaColors.TextPrimary,
    surfaceVariant = LuminaColors.SurfaceCard,
    onSurfaceVariant = LuminaColors.TextSecondary,
    outline = Color(0xFF252B3E),
    outlineVariant = LuminaColors.CardBorder
)

private val LuminaTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.5.sp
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
