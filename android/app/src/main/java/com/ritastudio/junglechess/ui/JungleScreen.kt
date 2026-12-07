package com.ritastudio.junglechess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.GameScreen

@Composable
fun JungleScreen(
    engine: JungleGameEngine = run {
        val ctx = LocalContext.current.applicationContext
        remember(ctx) { JungleGameEngine().apply { attachContext(ctx) } }
    },
    lang: JungleLanguageManager = JungleLanguageManager.shared
) {
    var showRules by remember { mutableStateOf(false) }

    BackHandler(enabled = engine.activeScreen != GameScreen.PLAY_HUB) {
        engine.returnToPlayHub()
    }

    DisposableEffect(engine) {
        onDispose { engine.cancelBackgroundWork() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (engine.activeScreen == GameScreen.PLAY_HUB) {
            JunglePlayHubScreen(
                engine = engine,
                onShowRules = { showRules = true },
                lang = lang,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val screenW = maxWidth
                val screenH = maxHeight

                // Strictly compute board size once from device screen bounds, maximizing width and height to fill screen
                val maxBoardW = (screenW - 12.dp)
                val maxBoardH = (screenH - 290.dp).coerceAtLeast(300.dp)
                val cellSize = minOf(maxBoardW / 7f, maxBoardH / 9.2f)
                val boardW = cellSize * 7f
                val boardH = cellSize * 9.2f

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header: Back to Hub, Title, Language, Advantage, Difficulty / Battle Stage (fixed rows)
                    JungleHeaderBar(engine = engine, lang = lang)

                    // Tactical Advice (Learning) OR Focused Arena / Unlocked Hint (Battle) - Fixed 90dp
                    JungleTacticalBanner(
                        engine = engine,
                        lang = lang,
                        modifier = Modifier.height(90.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    // Board (9x7 Grid) - Constant immutable size
                    Box(
                        modifier = Modifier.size(width = boardW, height = boardH),
                        contentAlignment = Alignment.Center
                    ) {
                        JungleBoardView(engine = engine, lang = lang)
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    // Bottom Controls & Superpower Abilities (Undo in Learning / Hint Bulb in Battle)
                    JungleSuperpowerBar(
                        engine = engine,
                        onShowRules = { showRules = true },
                        lang = lang
                    )
                }
            }
        }

        // Rule Guide Modal Dialog
        if (showRules) {
            JungleRuleGuideDialog(
                onDismiss = { showRules = false },
                lang = lang
            )
        }

        // Victory / Defeat / Draw Dialog (with Next Level & Return to Play Hub in Battle Mode)
        val winner = engine.winner
        if ((winner != null || engine.isDraw) && engine.activeScreen != GameScreen.PLAY_HUB) {
            JungleVictoryDialog(
                winner = winner,
                isDraw = engine.isDraw,
                winReason = engine.winReason,
                isVsAI = engine.isVsAI,
                isBattleMode = engine.isBattleMode,
                battleLevel = engine.currentBattleLevel,
                levelUpMessage = engine.battleLevelUpMessage,
                onNextLevel = { engine.startNextBattleLevel() },
                onReturnHub = { engine.returnToPlayHub() },
                onPlayAgain = { engine.resetGame() },
                lang = lang
            )
        }
    }
}
