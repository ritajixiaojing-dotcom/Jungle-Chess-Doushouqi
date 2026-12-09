package com.ritastudio.junglechess.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.PlayerColor
import com.ritastudio.junglechess.model.WinReason

@Composable
fun JungleVictoryDialog(
    winner: PlayerColor?,
    isDraw: Boolean = false,
    winReason: WinReason? = null,
    isVsAI: Boolean,
    isBattleMode: Boolean = false,
    battleLevel: Int = 1,
    roundCoins: Int = 0,
    totalCoins: Int = 0,
    chestBonus: Int = 0,
    winStreak: Int = 0,
    levelUpMessage: String? = null,
    onNextLevel: (() -> Unit)? = null,
    onReturnHub: (() -> Unit)? = null,
    onPlayAgain: () -> Unit,
    lang: JungleLanguageManager = JungleLanguageManager.shared
) {
    Dialog(onDismissRequest = {}) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isPositiveVictory = !isDraw && winner != null && (!isVsAI || winner == PlayerColor.BLUE)
                val title = when {
                    isDraw || winner == null -> lang.drawTitle
                    isVsAI -> if (winner == PlayerColor.BLUE) lang.victoryTitle else lang.defeatTitle
                    else -> "${lang.playerName(winner)} ${lang.victoryTitle}"
                }
                val accentColor = when {
                    isDraw || winner == null -> Color(0xFF1565C0)
                    isPositiveVictory -> Color(0xFF2E7D32)
                    else -> Color(0xFFD32F2F)
                }
                val subtitle = when {
                    isDraw || winner == null -> lang.drawReasonRepetition
                    winReason == WinReason.ALL_CAPTURED -> "🐾 ${lang.winByCaptureDesc}"
                    winReason == WinReason.STALEMATE -> "🚧 ${lang.winByStalemateDesc}"
                    else -> "🏰 ${lang.playerName(winner)} ${lang.adviceWinBadge}"
                }

                Text(
                    text = if (isDraw || winner == null) "🤝" else if (isPositiveVictory) "🏆" else "💔",
                    fontSize = 48.sp
                )

                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )

                if (isBattleMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF8E1),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            JungleGoldCoinIcon(size = 14.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = lang.victoryCoinsSummary(roundCoins, totalCoins, chestBonus, winStreak),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFB76E00),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (levelUpMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF8E1),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = levelUpMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                if (isBattleMode && isPositiveVictory && isVsAI && battleLevel < 38 && onNextLevel != null) {
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text(
                            text = lang.nextLevelBtn(battleLevel + 1),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(
                        text = lang.playAgainBtn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (onReturnHub != null) {
                    TextButton(onClick = onReturnHub) {
                        Text(
                            text = lang.backToPlayHubLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF607D8B)
                        )
                    }
                }
            }
        }
    }
}
