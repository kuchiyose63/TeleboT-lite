package com.mastiwul.telebot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TgBg = Color(0xFF0E1621)
val TgSurface = Color(0xFF17212B)
val TgSurfaceAlt = Color(0xFF1E2C3A)
val TgBorder = Color(0xFF243447)
val TgAccent = Color(0xFF2AABEE)
val TgAccentSoft = Color(0xFF1C3A52)
val TgGreen = Color(0xFF4ADE80)
val TgYellow = Color(0xFFFACC15)
val TgRed = Color(0xFFF87171)
val TgText = Color(0xFFF2F5F8)
val TgSub = Color(0xFF7F91A4)

private val TeleBotDarkColors = darkColorScheme(
    primary = TgAccent,
    onPrimary = Color.White,
    primaryContainer = TgAccentSoft,
    onPrimaryContainer = TgText,
    secondary = TgAccent,
    onSecondary = Color.White,
    secondaryContainer = TgAccentSoft,
    onSecondaryContainer = TgAccent,
    background = TgBg,
    onBackground = TgText,
    surface = TgSurface,
    onSurface = TgText,
    surfaceVariant = TgSurfaceAlt,
    onSurfaceVariant = TgSub,
    surfaceContainerLowest = Color(0xFF0A1018),
    surfaceContainerLow = TgBg,
    surfaceContainer = TgSurface,
    surfaceContainerHigh = TgSurfaceAlt,
    surfaceContainerHighest = Color(0xFF243447),
    outline = TgBorder,
    outlineVariant = Color(0xFF1D2B3A),
    error = TgRed,
    onError = Color.Black
)

@Composable
fun TeleBotTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TeleBotDarkColors,
        content = content
    )
}
