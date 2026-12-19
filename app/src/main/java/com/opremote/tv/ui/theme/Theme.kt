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
    var IsGlass by mutableStateOf(true)
    var IsPitchBlack by mutableStateOf(false)
    var SkyTop by mutableStateOf(Color(0xFFEDF2FA))
    var SkyMid by mutableStateOf(Color(0xFFF4F6FC))
    var ScreenBottom by mutableStateOf(Color(0xFFF2EDF7))
    var CardWhite by mutableStateOf(Color(0xCCFFFFFF))
    var InnerSurface by mutableStateOf(Color(0xA6F3F6FB))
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

    fun applyTheme(dark: Boolean, glass: Boolean = true, pitchBlack: Boolean = false) {
        IsDark = dark
        IsGlass = glass
        IsPitchBlack = pitchBlack
        if (dark) {
            if (pitchBlack) {
                SkyTop = Color(0xFF000000)
                SkyMid = Color(0xFF000000)
                ScreenBottom = Color(0xFF000000)
                CardWhite = if (glass) Color(0x990D0D0D) else Color(0xFF0A0A0A)
                InnerSurface = if (glass) Color(0x80181818) else Color(0xFF141414)
                SoftBorder = if (glass) Color(0x2EFFFFFF) else Color(0xFF242424)
            } else {
                SkyTop = Color(0xFF0D131D)
                SkyMid = Color(0xFF131B28)
                ScreenBottom = if (glass) Color(0xFF1B1422) else Color(0xFF0B0E15)
                CardWhite = if (glass) Color(0x99192231) else Color(0xFF1B2333)
                InnerSurface = if (glass) Color(0x80232E40) else Color(0xFF242E42)
                SoftBorder = if (glass) Color(0x33FFFFFF) else Color(0xFF2F3B52)
            }
            DeepInk = Color(0xFFF1F5F9)
            MutedSlate = Color(0xFF94A3B8)
        } else {
            SkyTop = if (glass) Color(0xFFEDF2FA) else Color(0xFFE8EFF8)
            SkyMid = if (glass) Color(0xFFF4F6FC) else Color(0xFFF3F6FC)
            ScreenBottom = if (glass) Color(0xFFF2EDF7) else Color(0xFFFFFFFF)
            CardWhite = if (glass) Color(0xCCFFFFFF) else Color(0xFFFFFFFF)
            InnerSurface = if (glass) Color(0xA6F3F6FB) else Color(0xFFF3F6FB)
            DeepInk = Color(0xFF1A202C)
            MutedSlate = Color(0xFF6E7B91)
            SoftBorder = if (glass) Color(0x99D8E2F0) else Color(0xFFE9EEF6)
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = OpColors.CrimsonAccent,
    secondary = OpColors.BrightGreen,
    tertiary = OpColors.WarmAmber,
    background = Color(0xFFEDF2FA),
    surface = Color(0xCCFFFFFF),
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
    surface = Color(0x99192231),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
)

@Composable
fun OPRemoteTheme(
    darkTheme: Boolean = false,
    useGlass: Boolean = true,
    pitchBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    OpColors.applyTheme(darkTheme, useGlass, pitchBlack)
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
