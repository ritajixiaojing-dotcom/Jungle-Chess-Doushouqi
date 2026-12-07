package com.ritastudio.junglechess.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BoardWoodBackground = Color(0xFF0A261C)
val BoardBorderColor = Color(0xFF2E7D32)
val RiverColor = Color(0xFF00695C)
val RiverDeepColor = Color(0xFF00838F)
val LandColor = Color(0xFF113B2C)
val LandSheenColor = Color(0xFF154735)
val TrapColorRed = Color(0xFF331C24)
val TrapColorBlue = Color(0xFF132E40)
val DenColorRed = Color(0xFF4A1922)
val DenColorBlue = Color(0xFF133554)

val BluePlayerColor = Color(0xFF42A5F5)
val RedPlayerColor = Color(0xFFFF5252)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2E7D32),
    secondary = Color(0xFF1565C0),
    background = Color(0xFF0B271D),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F)
)

@Composable
fun JungleChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
