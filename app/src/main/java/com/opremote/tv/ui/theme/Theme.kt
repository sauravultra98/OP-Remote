package com.opremote.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object OpColors {
    var IsDark by mutableStateOf(false)
    var SkyTop by mutableStateOf(Color(0xFFE8EFF8))
    var SkyMid by mutableStateOf(Color(0xFFF3F6FC))
    var ScreenBottom by mutableStateOf(Color(0xFFFFFFFF))
    var CardWhite by mutableStateOf(Color(0xFFFFFFFF))
    var InnerSurface by mutableStateOf(Color(0xFFF3F6FB))
    var DeepInk by mutableStateOf(Color(0xFF1E2432))
    var MutedSlate by mutableStateOf(Color(0xFF8E99AD))
    var SoftBorder by mutableStateOf(Color(0xFFE9EEF6))

    val VibrantPurple = Color(0xFF7B1FFE)
    val VibrantPurpleSoft = Color(0xFF9B51E0)
    val BrightGreen = Color(0xFF22D866)
    val WarmAmber = Color(0xFFF5A623)
    val WarmOrange = Color(0xFFFF7A2F)
    val CoralRed = Color(0xFFFF5A5F)

    fun applyTheme(dark: Boolean) {
        IsDark = dark
        if (dark) {
            SkyTop = Color(0xFF0E131D)
            SkyMid = Color(0xFF141B29)
            ScreenBottom = Color(0xFF0B0E15)
            CardWhite = Color(0xFF1B2333)
            InnerSurface = Color(0xFF242E42)
            DeepInk = Color(0xFFF1F4FA)
            MutedSlate = Color(0xFF9AA7BD)
            SoftBorder = Color(0xFF2F3B52)
        } else {
            SkyTop = Color(0xFFE8EFF8)
            SkyMid = Color(0xFFF3F6FC)
            ScreenBottom = Color(0xFFFFFFFF)
            CardWhite = Color(0xFFFFFFFF)
            InnerSurface = Color(0xFFF3F6FB)
            DeepInk = Color(0xFF1E2432)
            MutedSlate = Color(0xFF8E99AD)
            SoftBorder = Color(0xFFE9EEF6)
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = OpColors.VibrantPurple,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = Color(0xFFE8EFF8),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1E2432),
    onSurface = Color(0xFF1E2432)
)

private val DarkColorScheme = darkColorScheme(
    primary = OpColors.VibrantPurple,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = Color(0xFF0E131D),
    surface = Color(0xFF1B2333),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF1F4FA),
    onSurface = Color(0xFFF1F4FA)
)

@Composable
fun OPRemoteTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    OpColors.applyTheme(darkTheme)
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
