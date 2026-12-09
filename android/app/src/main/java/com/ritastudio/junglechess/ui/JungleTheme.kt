package com.ritastudio.junglechess.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ritastudio.junglechess.model.JungleBoardTheme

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

data class JungleBoardPalette(
    val boardBg: Color,
    val landTop: Color,
    val landBottom: Color,
    val borderColor: Color,
    val landStroke: Color,
    val grassPrimary: Color,
    val grassSecondary: Color,
    val pondColors: List<Color>
) {
    companion object {
        fun forTheme(theme: JungleBoardTheme): JungleBoardPalette = when (theme) {
            JungleBoardTheme.MOONLIGHT_GROVE -> JungleBoardPalette(
                boardBg = Color(0xFF0B132B),
                landTop = Color(0xFF1F325C),
                landBottom = Color(0xFF162447),
                borderColor = Color(0x997986CB),
                landStroke = Color(0x3880CBC4),
                grassPrimary = Color(0x7380CBC4),
                grassSecondary = Color(0x599FA8DA),
                pondColors = listOf(
                    Color(0xFF0F1B3D),
                    Color(0xFF1B3B6F),
                    Color(0xFF274C77),
                    Color(0xFF142850)
                )
            )
            JungleBoardTheme.GOLDEN_TEMPLE -> JungleBoardPalette(
                boardBg = Color(0xFF201B0E),
                landTop = Color(0xFF42381A),
                landBottom = Color(0xFF332B14),
                borderColor = Color(0xA6FFD54F),
                landStroke = Color(0x3CE6C75A),
                grassPrimary = Color(0x6BC5E1A5),
                grassSecondary = Color(0x52FFE082),
                pondColors = listOf(
                    Color(0xFF004D40),
                    Color(0xFF00796B),
                    Color(0xFF26A69A),
                    Color(0xFF005B4F)
                )
            )
            JungleBoardTheme.AUTUMN_MAPLE -> JungleBoardPalette(
                boardBg = Color(0xFF26110D),
                landTop = Color(0xFF4B251C),
                landBottom = Color(0xFF3B1D16),
                borderColor = Color(0x99FF8A65),
                landStroke = Color(0x38FFB74D),
                grassPrimary = Color(0x73FFB74D),
                grassSecondary = Color(0x59FF8A65),
                pondColors = listOf(
                    Color(0xFF0A2F4A),
                    Color(0xFF125478),
                    Color(0xFF1D6E8C),
                    Color(0xFF0C3A52)
                )
            )
            JungleBoardTheme.EMERALD_FOREST -> JungleBoardPalette(
                boardBg = BoardWoodBackground,
                landTop = LandSheenColor,
                landBottom = LandColor,
                borderColor = Color(0x734CAF50),
                landStroke = Color(0x3081C784),
                grassPrimary = Color(0x704CAF50),
                grassSecondary = Color(0x5781C784),
                pondColors = listOf(
                    Color(0xFF004D47),
                    Color(0xFF006D75),
                    Color(0xFF008891),
                    Color(0xFF005B5C)
                )
            )
        }
    }
}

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
