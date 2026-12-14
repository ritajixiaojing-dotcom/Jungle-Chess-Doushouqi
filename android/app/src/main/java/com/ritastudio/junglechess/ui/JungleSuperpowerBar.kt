package com.ritastudio.junglechess.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.engine.JungleLevelSystem
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.PlayerColor

@Composable
fun JungleSuperpowerBar(
    engine: JungleGameEngine,
    onShowRules: () -> Unit,
    onOpenCoinsShop: () -> Unit = {},
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Active Skill Banner (Fixed Height 20dp to prevent layout shift)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val bannerText = engine.skillBannerText
            if (bannerText != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFF3E0))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bannerText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 1: The Three Superpowers (Supports active player in PvP as well as Blue in VsAI)
        val activePlayer = engine.activeControlPlayer
        val activeShieldCount = if (activePlayer == PlayerColor.BLUE) engine.blueShieldSkillCount else engine.redShieldSkillCount
        val activeFrenzyCount = if (activePlayer == PlayerColor.BLUE) engine.blueFrenzySkillCount else engine.redFrenzySkillCount
        val activeFreezeCount = if (activePlayer == PlayerColor.BLUE) engine.blueFreezeSkillCount else engine.redFreezeSkillCount
        val controlsLocked = engine.isThinking || engine.winner != null || engine.isDraw || engine.currentTurn != activePlayer
        val skillCost = JungleLevelSystem.SINGLE_SKILL_REDEEM_COST
        val shieldNeedsPurchase = engine.isBattleMode && activeShieldCount == 0
        val frenzyNeedsPurchase = engine.isBattleMode && activeFrenzyCount == 0
        val freezeNeedsPurchase = engine.isBattleMode && activeFreezeCount == 0

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Shield Skill
            Button(
                onClick = {
                    if (shieldNeedsPurchase) onOpenCoinsShop() else engine.activateShieldRecallSkill(activePlayer)
                },
                enabled = !controlsLocked && (activeShieldCount > 0 || engine.isBattleMode),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeShieldCount > 0) Color(0xFF1565C0) else Color(0xFF28243E),
                    disabledContainerColor = Color(0xFFE0E0E0)
                ),
                border = if (shieldNeedsPurchase && !controlsLocked) BorderStroke(1.dp, Color(0xFFFFC740)) else null,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (shieldNeedsPurchase) lang.shieldSkillCoinText(skillCost) else lang.shieldSkillText(activeShieldCount),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        controlsLocked -> Color.Gray
                        activeShieldCount > 0 -> Color.White
                        shieldNeedsPurchase -> Color(0xFFFFE08C)
                        else -> Color.Gray
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Frenzy Skill
            Button(
                onClick = {
                    if (frenzyNeedsPurchase) onOpenCoinsShop() else engine.activateFrenzySkill(activePlayer)
                },
                enabled = !controlsLocked && (activeFrenzyCount > 0 || engine.isBattleMode),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeFrenzyCount > 0) Color(0xFFE65100) else Color(0xFF38223C),
                    disabledContainerColor = Color(0xFFE0E0E0)
                ),
                border = if (frenzyNeedsPurchase && !controlsLocked) BorderStroke(1.dp, Color(0xFFFFC740)) else null,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (frenzyNeedsPurchase) lang.frenzySkillCoinText(skillCost) else lang.frenzySkillText(activeFrenzyCount),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        controlsLocked -> Color.Gray
                        activeFrenzyCount > 0 -> Color.White
                        frenzyNeedsPurchase -> Color(0xFFFFE08C)
                        else -> Color.Gray
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Freeze Skill
            Button(
                onClick = {
                    if (freezeNeedsPurchase) onOpenCoinsShop() else engine.activateFreezeSkill(activePlayer)
                },
                enabled = !controlsLocked && (activeFreezeCount > 0 || engine.isBattleMode),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeFreezeCount > 0) Color(0xFF00838F) else Color(0xFF1B2E3C),
                    disabledContainerColor = Color(0xFFE0E0E0)
                ),
                border = if (freezeNeedsPurchase && !controlsLocked) BorderStroke(1.dp, Color(0xFFFFC740)) else null,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (freezeNeedsPurchase) lang.freezeSkillCoinText(skillCost) else lang.freezeSkillText(activeFreezeCount),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        controlsLocked -> Color.Gray
                        activeFreezeCount > 0 -> Color.White
                        freezeNeedsPurchase -> Color(0xFFFFE08C)
                        else -> Color.Gray
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Row 2: Battle Mode -> 💡 Hint Bulb (8 Free) + Restart + Rules (NO Undo)
        //        Learning Mode -> Restart + Rules (NO Undo button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (engine.isBattleMode) {
                val hintUnlockedReady = engine.battleHintUnlockedThisTurn && engine.optimalAdvice != null
                val hintComputing = engine.battleHintUnlockedThisTurn && engine.optimalAdvice == null
                Button(
                    onClick = {
                        if (hintUnlockedReady) {
                            engine.executeBestAdvice()
                        } else if (!hintComputing) {
                            if (engine.freeHintBulbsRemaining > 0) {
                                engine.useBattleHintBulb()
                            } else {
                                onOpenCoinsShop()
                            }
                        }
                    },
                    enabled = !controlsLocked && !hintComputing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            hintUnlockedReady -> Color(0xFF2E7D32)
                            hintComputing -> Color(0xFFFB8C00)
                            engine.freeHintBulbsRemaining > 0 -> Color(0xFFF57C00)
                            else -> Color(0xFFBDBDBD)
                        },
                        disabledContainerColor = Color(0xFFE0E0E0)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when {
                            hintUnlockedReady -> lang.battleHintActiveBtn
                            hintComputing -> "⏳ ${lang.deducingBestMove}"
                            else -> lang.battleHintBulbBtn(engine.freeHintBulbsRemaining)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!controlsLocked && !hintComputing) Color.White else Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Restart
            OutlinedButton(
                onClick = { engine.resetGame() },
                modifier = Modifier
                    .weight(if (engine.isBattleMode) 0.9f else 1f)
                    .height(34.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.94f),
                    contentColor = Color(0xFFD32F2F)
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(2.dp)
            ) {
                Text(lang.restartBtn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // Rules
            Button(
                onClick = onShowRules,
                modifier = Modifier.height(34.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Rules", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
