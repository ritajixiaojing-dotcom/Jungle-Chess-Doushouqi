package com.ritastudio.junglechess.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.engine.JungleLevelSystem
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.PlayerColor

@Composable
fun JungleTacticalBanner(
    engine: JungleGameEngine,
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    modifier: Modifier = Modifier
) {
    val selected = engine.selectedPos
    val piece = if (selected != null) engine.board[selected] else null
    val advice = if (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) engine.optimalAdvice else null
    val isRiverBlue = true

    // 取自首页河流的色号蓝渐变 (0xFF00695C -> 0xFF00838F -> 0xFF00ACC1)
    val riverBlueBrush = Brush.horizontalGradient(
        listOf(
            Color(0xFF00695C),
            Color(0xFF00838F),
            Color(0xFF00ACC1),
            Color(0xFF00838F)
        )
    )
    val cardBorderColor = when {
        isRiverBlue && engine.battleHintBlockedNotice -> Color(0xFFFFCA28)
        isRiverBlue -> Color(0xFF4DD0E1).copy(alpha = 0.72f)
        advice?.isEmergency == true -> Color(0xFFE53935).copy(alpha = 0.65f)
        advice?.isTrade == true -> Color(0xFF9C27B0).copy(alpha = 0.55f)
        else -> Color(0xFF2E7D32).copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, cardBorderColor),
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isRiverBlue) {
                        Modifier.background(riverBlueBrush)
                    } else {
                        Modifier.background(
                            when {
                                advice?.isEmergency == true -> Color(0xFFFFEBEE)
                                advice?.isTrade == true -> Color(0xFFF3E5F5)
                                else -> Color.White
                            }
                        )
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (piece != null) {
                    // 1. 选中棋子模式：专属吃子规则与说明
                    val ownerColor = if (piece.owner == PlayerColor.BLUE) {
                        if (isRiverBlue) Color(0xFF81D4FA) else BluePlayerColor
                    } else {
                        if (isRiverBlue) Color(0xFFFF8A80) else RedPlayerColor
                    }
                    val ownerBadgeBg = if (piece.owner == PlayerColor.BLUE) BluePlayerColor else RedPlayerColor
                    val ownerLabel = if (piece.owner == PlayerColor.BLUE) lang.playerName(PlayerColor.BLUE) else lang.playerName(PlayerColor.RED)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = piece.type.emoji, fontSize = 15.sp)
                            Text(
                                text = lang.formatAnimalTitle(piece.type, isFull = true),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isRiverBlue) Color.White else ownerColor,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ownerBadgeBg)
                                .padding(horizontal = 7.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = ownerLabel,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.animalEatRule(piece.type),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRiverBlue) Color(0xFFE0F7FA) else Color(0xFF333333),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isRiverBlue) Color(0x5500363F) else Color(0xFFF1F8E9))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = lang.selectedPieceInstruction,
                            fontSize = 9.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isRiverBlue) Color.White else Color(0xFF1B5E20),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (advice != null) {
                    // 2. 战术指引模式：3步推演与走法建议
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val badgeBg = when {
                                advice.isWin -> Color(0xFF4CAF50)
                                advice.isEmergency -> Color(0xFFE53935)
                                advice.isTrade -> Color(0xFF9C27B0)
                                else -> if (isRiverBlue) Color(0xFF004D40) else Color(0xFF2E7D32)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
                            ) {
                                Text(
                                    text = advice.badgeText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Text(
                                text = advice.headline,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRiverBlue) Color.White else Color(0xFF212121),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val controlsLocked = engine.isThinking || engine.winner != null || engine.isDraw || (engine.isVsAI && engine.currentTurn != PlayerColor.BLUE)
                        Button(
                            onClick = { engine.executeBestAdvice() },
                            enabled = !controlsLocked && (!engine.isBattleMode || engine.battleHintUnlockedThisTurn),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRiverBlue) Color(0xFFFFCA28) else Color(0xFF2E7D32),
                                disabledContainerColor = Color(0xFFE0E0E0)
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Text(
                                text = if (engine.isBattleMode) lang.battleHintActiveBtn else lang.moveForMeBtn.replace("\n", " "),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRiverBlue) Color(0xFF261802) else Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = advice.detailReason,
                            fontSize = 10.5.sp,
                            color = if (isRiverBlue) Color(0xFFE0F7FA) else Color(0xFF444444),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isRiverBlue) Color(0x5500363F) else Color(0xFFF1F8E9))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (advice.forecast3Steps.isNotEmpty()) "${lang.depth3DeductionTitle} ${advice.forecast3Steps}" else "${lang.depth3DeductionTitle} ${lang.depth3DefaultMotto}",
                            fontSize = 10.sp,
                            lineHeight = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isRiverBlue) Color.White else Color(0xFF1B5E20),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (engine.isBattleMode) {
                    // 3. 对战模式默认态：首页河流蓝卡片 + 对手战力与分差显示
                    val levelCfg = JungleLevelSystem.configFor(engine.currentBattleLevel)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (engine.isThinking) {
                                "🤖 ${lang.aiThinkingText}"
                            } else if (engine.battleHintUnlockedThisTurn) {
                                "💡 ${lang.deducingBestMove}"
                            } else {
                                lang.battleModeTitle
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (engine.isThinking) Color(0xFFFFE082) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (engine.freeHintBulbsRemaining > 0) Color(0xFF004D40).copy(alpha = 0.85f)
                                    else Color.Black.copy(alpha = 0.35f)
                                )
                                .padding(horizontal = 7.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = lang.freeHintBulbsBanner(engine.freeHintBulbsRemaining),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (engine.freeHintBulbsRemaining > 0) Color(0xFFFFD54F) else Color(0xFFB0BEC5)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (engine.isVsAI) lang.battleAiLabel(engine.currentBattleLevel) else lang.battlePvpLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE0F7FA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (engine.isVsAI) {
                            val gap = levelCfg.scoreGap
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            gap < 0 -> Color(0xAA1B5E20)
                                            gap <= 600 -> Color(0xAAE65100)
                                            else -> Color(0xAAB71C1C)
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = lang.battlePowerDeltaBadge(levelCfg.aiRating, gap),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (engine.battleHintBlockedNotice) Color(0xAA4E342E) else Color(0x5500363F))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (engine.battleHintBlockedNotice) lang.noHintBulbsRemainingMsg else lang.battleIndependentPrompt,
                            fontSize = 9.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (engine.battleHintBlockedNotice) Color(0xFFFFE082) else Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    // 4. 学习模式AI思考/等待中状态：同样采用首页河流色号蓝与高对比文字
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (engine.isThinking) "🤖 ${lang.aiThinkingText}" else "💡 ${lang.deducingBestMove}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (engine.isThinking) Color(0xFFFFE082) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xAA004D40))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = lang.aiRealtimeBadge,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA5D6A7)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.waitingMoveHint,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE0F7FA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x5500363F))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = lang.tacticalDeepSearchHint,
                            fontSize = 9.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JungleRuleCheatBar(
    engine: JungleGameEngine,
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    modifier: Modifier = Modifier
) {
    val piece = engine.inspectPiece

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 10.dp, vertical = 1.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            if (piece != null) {
                val ownerColor = if (piece.owner == PlayerColor.BLUE) BluePlayerColor else RedPlayerColor
                Text(
                    text = "${piece.type.emoji}${lang.formatAnimalTitle(piece.type)}:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = ownerColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = lang.animalEatRule(piece.type),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray,
                    maxLines = 2,
                    lineHeight = 13.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "💡 ${lang.rulePromptHint}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
