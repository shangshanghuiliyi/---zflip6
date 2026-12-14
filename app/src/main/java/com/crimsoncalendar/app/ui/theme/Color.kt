package com.crimsoncalendar.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object CrimsonPalette {
    // Deep velvet crimson-black gradient backdrop
    val VelvetDeep = Color(0xFF120608)
    val VelvetWine = Color(0xFF1F0A0F)
    val VelvetMid = Color(0xFF17070B)

    // Primary Cinnabar / Crimson
    val CrimsonPrimary = Color(0xFFC4252C)
    val CrimsonBright = Color(0xFFD9363E)
    val CrimsonGlow = Color(0x66C4252C)

    // Gilded Gold accents
    val ChampagneGold = Color(0xFFE6C27A)
    val AntiqueGold = Color(0xFFB88A44)
    val DeepBronzeGold = Color(0xFF6B4B1E)
    val WarmAmberGlow = Color(0xFFE39D49)

    // Frosted card surface (#BF1A090D)
    val FrostedCardBg = Color(0xBF1A090D)
    val FrostedCardStrong = Color(0xDB1C0A0F)
    val FrostedSurfaceChip = Color(0xCC280E15)
    val DialogSurface = Color(0xF51D0A0F)

    // Text hierarchy
    val IvoryText = Color(0xFFFAF3E8)
    val LunarMutedText = Color(0xFFB89E96)
    val SubtleHintText = Color(0xFF8C716B)

    // Holiday badges: Rest (休) & Makeup Workday (班)
    val BadgeRestBg = Color(0x382E9E6E)
    val BadgeRestBorder = Color(0x8848C78E)
    val BadgeRestText = Color(0xFF9AF0C9)

    val BadgeWorkBg = Color(0x42D94848)
    val BadgeWorkBorder = Color(0x99E86666)
    val BadgeWorkText = Color(0xFFFFB5B5)

    // Status indicators
    val HealthOk = Color(0xFF52C98A)
    val HealthWarn = Color(0xFFE6A74A)
    val HealthError = Color(0xFFE05252)

    // Easter egg duck warm yellow
    val DuckYellow = Color(0xFFF4C95D)
    val DuckBeak = Color(0xFFE08A3C)

    val GildedBorderBrush = Brush.linearGradient(
        colors = listOf(
            ChampagneGold.copy(alpha = 0.85f),
            AntiqueGold.copy(alpha = 0.50f),
            DeepBronzeGold.copy(alpha = 0.35f),
            ChampagneGold.copy(alpha = 0.70f)
        )
    )

    val CrimsonPrimaryBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFD42C34),
            Color(0xFFA81D24)
        )
    )

    val GildedDividerBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            AntiqueGold.copy(alpha = 0.55f),
            ChampagneGold.copy(alpha = 0.85f),
            AntiqueGold.copy(alpha = 0.55f),
            Color.Transparent
        )
    )
}
