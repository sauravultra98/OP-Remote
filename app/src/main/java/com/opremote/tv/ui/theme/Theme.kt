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
    var SkyTop by mutableStateOf(Color(0xFFEDF2FA))
    var SkyMid by mutableStateOf(Color(0xFFF4F6FC))
    var ScreenBottom by mutableStateOf(Color(0xFFF2EDF7))
    var CardWhite by mutableStateOf(Color(0xD9FFFFFF))
    var InnerSurface by mutableStateOf(Color(0xB8F3F6FB))
    var DeepInk by mutableStateOf(Color(0xFF1A202C))
    var MutedSlate by mutableStateOf(Color(0xFF6E7B91))
    var SoftBorder by mutableStateOf(Color(0x99D8E2F0))

    val VibrantPurple = Color(0xFF7B1FFE)
    val VibrantPurpleSoft = Color(0xFF9B51E0)
    val CrimsonAccent = Color(0xFFE82A53)
    val BrightGreen = Color(0xFF22C55E)
    val WarmAmber = Color(0xFFF59E0B)
    val WarmOrange = Color(0xFFFF7A2F)
    val CoralRed = Color(0xFFEF4444)

    fun applyTheme(dark: Boolean) {
        IsDark = dark
        if (dark) {
            SkyTop = Color(0xFF0D131D)
            SkyMid = Color(0xFF131B28)
            ScreenBottom = Color(0xFF1B1422)
            CardWhite = Color(0xB3192231)
            InnerSurface = Color(0x99232E40)
            DeepInk = Color(0xFFF1F5F9)
            MutedSlate = Color(0xFF94A3B8)
            SoftBorder = Color(0x2EFFFFFF)
        } else {
            SkyTop = Color(0xFFEDF2FA)
            SkyMid = Color(0xFFF4F6FC)
            ScreenBottom = Color(0xFFF2EDF7)
            CardWhite = Color(0xD9FFFFFF)
            InnerSurface = Color(0xB8F3F6FB)
            DeepInk = Color(0xFF1A202C)
            MutedSlate = Color(0xFF6E7B91)
            SoftBorder = Color(0x99D8E2F0)
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = OpColors.CrimsonAccent,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = Color(0xFFEDF2FA),
    surface = Color(0xD9FFFFFF),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1A202C),
    onSurface = Color(0xFF1A202C)
)

private val DarkColorScheme = darkColorScheme(
    primary = OpColors.CrimsonAccent,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = Color(0xFF0D131D),
    surface = Color(0xB3192231),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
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
