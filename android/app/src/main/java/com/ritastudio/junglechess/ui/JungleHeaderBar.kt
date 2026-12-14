package com.ritastudio.junglechess.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.localization.JungleLanguage
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.AIDifficulty
import com.ritastudio.junglechess.model.PlayerColor

@Composable
fun JungleHeaderBar(
    engine: JungleGameEngine,
    lang: JungleLanguageManager = JungleLanguageManager.shared,
    onShowLevelSelect: () -> Unit = {},
    onShowCoinsInfo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showLanguageMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Top Row: Back to Hub, Title, Mute, Language, Mode
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    onClick = { engine.returnToPlayHub() },
                    shape = RoundedCornerShape(15.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = lang.backToPlayHubLabel,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (engine.isBattleMode) {
                    Surface(
                        onClick = onShowLevelSelect,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0A261C),
                        border = BorderStroke(1.dp, Color(0xAAFFD54F)),
                        modifier = Modifier.semantics { contentDescription = lang.levelSelectTitle }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = "👑", fontSize = 11.sp)
                            Text(
                                text = if (engine.isVsAI) "Lv.${engine.currentBattleLevel} ${lang.levelTitle(engine.currentBattleLevel)}" else "Lv.${engine.currentBattleLevel} ${lang.battlePvpLabel}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFE082),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = lang.appTitle,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFE8F5E9),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mute Toggle Button
                Surface(
                    onClick = { engine.toggleSoundMute() },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (engine.isSoundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = lang.soundToggleAccessibility,
                            tint = if (engine.isSoundMuted) Color.Gray else Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Language Dropdown
                Box {
                    Button(
                        onClick = { showLanguageMenu = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(text = lang.currentLanguage.flag, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Language",
                            tint = Color.DarkGray,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                        modifier = Modifier
                            .widthIn(min = 190.dp, max = 230.dp)
                            .heightIn(max = 360.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(lang.systemDefaultText, fontSize = 13.5.sp)
                                    if (lang.isFollowingSystem) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            onClick = {
                                lang.setFollowSystem()
                                if (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) {
                                    engine.computePlayerOptimalMove()
                                }
                                showLanguageMenu = false
                            }
                        )
                        HorizontalDivider()
                        JungleLanguage.entries.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(item.displayName, fontSize = 13.5.sp)
                                        if (!lang.isFollowingSystem && lang.currentLanguage == item) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                onClick = {
                                    lang.setLanguage(item)
                                    if (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) {
                                        engine.computePlayerOptimalMove()
                                    }
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }

                // VS AI Mode Button
                Button(
                    onClick = {
                        engine.isVsAI = !engine.isVsAI
                        engine.resetGame()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = if (engine.isVsAI) Icons.Default.Person else Icons.Default.People,
                        contentDescription = "Mode",
                        tint = Color.DarkGray,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lang.modeName(engine.isVsAI),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray
                    )
                }
            }
        }

        // Sub-row: Advantage & Move Counter & AI Skills (Fixed height 20dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bluePct = engine.winAdvantagePercent
            val redPct = 100 - bluePct
            val statusSummary = if (engine.isVsAI) {
                "🔵 ${lang.playerName(PlayerColor.BLUE)}: $bluePct% · ${lang.moveCountLabel(engine.moveCount)}"
            } else {
                val activeDot = if (engine.currentTurn == PlayerColor.BLUE) "🔵" else "🔴"
                "$activeDot ${lang.playerName(engine.currentTurn)} · 🔵$bluePct% / 🔴$redPct% · ${lang.moveCountLabel(engine.moveCount)}"
            }
            val statusColor = if (engine.isVsAI || engine.currentTurn == PlayerColor.BLUE) Color(0xFF64B5F6) else Color(0xFFFF7979)

            Text(
                text = statusSummary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (engine.isThinking) {
                Text(
                    text = "🤖 ${lang.deducingBestMove}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF7979),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (engine.isVsAI) {
                Text(
                    text = "🔴 ${lang.aiSkillsTitle}: 🛡️${engine.redShieldSkillCount} ✨${engine.redFrenzySkillCount} ❄️${engine.redFreezeSkillCount}",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF7979),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val passivePlayer = engine.currentTurn.opponent
                val passiveDot = if (passivePlayer == PlayerColor.RED) "🔴" else "🔵"
                val pShield = if (passivePlayer == PlayerColor.RED) engine.redShieldSkillCount else engine.blueShieldSkillCount
                val pFrenzy = if (passivePlayer == PlayerColor.RED) engine.redFrenzySkillCount else engine.blueFrenzySkillCount
                val pFreeze = if (passivePlayer == PlayerColor.RED) engine.redFreezeSkillCount else engine.blueFreezeSkillCount
                Text(
                    text = "$passiveDot ${lang.playerName(passivePlayer)}: 🛡️$pShield ✨$pFrenzy ❄️$pFreeze",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (passivePlayer == PlayerColor.RED) Color(0xFFFF7979) else Color(0xFF64B5F6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Difficulty Selector Bar (Learning Mode) OR Ranked Battle Status Bar (Battle Mode) - Fixed height 30dp
        if (engine.isBattleMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onShowCoinsInfo,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF174523),
                    border = BorderStroke(1.dp, Color(0x99FFD54F)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { contentDescription = lang.coinsDialogTitle }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        JungleGoldCoinIcon(size = 15.dp)
                        Text(
                            text = lang.battleCoinsBarText(engine.totalCoins, engine.battleRoundCoins, engine.battleWinStreak),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (engine.freeHintBulbsRemaining > 0) Color(0xFFFFF8E1) else Color(0xFFEEEEEE))
                        .clickable { onShowCoinsInfo() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "💡 ${lang.hintBulbFraction(engine.freeHintBulbsRemaining)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (engine.freeHintBulbsRemaining > 0) Color(0xFFE65100) else Color.Gray,
                        maxLines = 1
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AIDifficulty.entries.forEach { diff ->
                    val isSelected = engine.aiDifficulty == diff
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) Color(0xFF2E7D32) else Color.White)
                            .semantics { selected = isSelected }
                            .clickable {
                                engine.aiDifficulty = diff
                                engine.resetGame()
                            }
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.difficultyName(diff),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else Color.DarkGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
