package com.opremote.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OpColors {
    val SkyTop = Color(0xFFE8EFF8)
    val SkyMid = Color(0xFFF3F6FC)
    val CardWhite = Color(0xFFFFFFFF)
    val InnerSurface = Color(0xFFF3F6FB)
    val DeepInk = Color(0xFF1E2432)
    val MutedSlate = Color(0xFF8E99AD)
    val VibrantPurple = Color(0xFF7B1FFE)
    val VibrantPurpleSoft = Color(0xFF9B51E0)
    val BrightGreen = Color(0xFF22D866)
    val WarmAmber = Color(0xFFF5A623)
    val WarmOrange = Color(0xFFFF7A2F)
    val CoralRed = Color(0xFFFF5A5F)
    val SoftBorder = Color(0xFFE9EEF6)
}

private val LightColorScheme = lightColorScheme(
    primary = OpColors.VibrantPurple,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = OpColors.SkyTop,
    surface = OpColors.CardWhite,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = OpColors.DeepInk,
    onSurface = OpColors.DeepInk
)

@Composable
fun OPRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
