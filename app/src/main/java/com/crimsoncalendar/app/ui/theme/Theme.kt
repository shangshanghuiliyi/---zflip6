package com.crimsoncalendar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val CrimsonDarkColorScheme = darkColorScheme(
    primary = CrimsonPalette.CrimsonPrimary,
    onPrimary = CrimsonPalette.IvoryText,
    primaryContainer = ColorContainerCrimson,
    onPrimaryContainer = CrimsonPalette.IvoryText,
    secondary = CrimsonPalette.ChampagneGold,
    onSecondary = CrimsonPalette.VelvetDeep,
    secondaryContainer = CrimsonPalette.FrostedSurfaceChip,
    onSecondaryContainer = CrimsonPalette.ChampagneGold,
    tertiary = CrimsonPalette.AntiqueGold,
    onTertiary = CrimsonPalette.VelvetDeep,
    background = CrimsonPalette.VelvetDeep,
    onBackground = CrimsonPalette.IvoryText,
    surface = CrimsonPalette.VelvetWine,
    onSurface = CrimsonPalette.IvoryText,
    surfaceVariant = CrimsonPalette.FrostedCardBg,
    onSurfaceVariant = CrimsonPalette.LunarMutedText,
    outline = CrimsonPalette.AntiqueGold,
    outlineVariant = CrimsonPalette.DeepBronzeGold,
    error = CrimsonPalette.HealthError,
    onError = CrimsonPalette.IvoryText
)

private val ColorContainerCrimson = androidx.compose.ui.graphics.Color(0xFF471217)

private val CrimsonTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        color = CrimsonPalette.IvoryText
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = CrimsonPalette.IvoryText
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = CrimsonPalette.IvoryText
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = CrimsonPalette.IvoryText
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = CrimsonPalette.IvoryText
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = CrimsonPalette.IvoryText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = CrimsonPalette.LunarMutedText
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = CrimsonPalette.ChampagneGold
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        color = CrimsonPalette.LunarMutedText
    )
)

@Composable
fun CrimsonGildedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrimsonDarkColorScheme,
        typography = CrimsonTypography,
        content = content
    )
}
