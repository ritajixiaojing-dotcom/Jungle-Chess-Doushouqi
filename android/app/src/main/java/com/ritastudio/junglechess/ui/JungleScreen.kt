package com.ritastudio.junglechess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ritastudio.junglechess.R
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.GameScreen
import com.ritastudio.junglechess.model.JungleBoardTheme

@Composable
fun JungleScreen(
    engine: JungleGameEngine = run {
        val ctx = LocalContext.current.applicationContext
        remember(ctx) { JungleGameEngine().apply { attachContext(ctx) } }
    },
    lang: JungleLanguageManager = JungleLanguageManager.shared
) {
    var showRules by remember { mutableStateOf(false) }
    var showBattleLevelGrid by remember { mutableStateOf(false) }
    var showCoinsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(engine.activeScreen) {
        if (engine.activeScreen == GameScreen.PLAY_HUB) {
            showBattleLevelGrid = false
            showCoinsDialog = false
        }
    }

    BackHandler(enabled = engine.activeScreen != GameScreen.PLAY_HUB) {
        engine.returnToPlayHub()
    }

    DisposableEffect(engine) {
        onDispose { engine.cancelBackgroundWork() }
    }

    val themeBgRes = when (engine.activeBoardTheme) {
        JungleBoardTheme.MOONLIGHT_GROVE -> R.drawable.bg_theme_moonlight
        JungleBoardTheme.GOLDEN_TEMPLE -> R.drawable.bg_theme_golden
        JungleBoardTheme.AUTUMN_MAPLE -> R.drawable.bg_theme_autumn
        JungleBoardTheme.EMERALD_FOREST -> null
    }
    val showScenicBackdrop = engine.activeScreen != GameScreen.PLAY_HUB && themeBgRes != null
    val layoutDirection = if (lang.currentLanguage.isRTL) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (themeBgRes != null && engine.activeScreen != GameScreen.PLAY_HUB) {
            Image(
                painter = painterResource(id = themeBgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.24f),
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.26f)
                            )
                        )
                    )
            )
        }

    Scaffold(
        containerColor = if (showScenicBackdrop) Color.Transparent else MaterialTheme.colorScheme.background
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

                // Strictly compute board size once from device screen bounds, leaving room for header + tactical banner + 2-row superpower dock
                val maxBoardW = (screenW - 12.dp)
                val maxBoardH = (screenH - 320.dp).coerceAtLeast(280.dp)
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
                    JungleHeaderBar(
                        engine = engine,
                        lang = lang,
                        onShowLevelSelect = { showBattleLevelGrid = true },
                        onShowCoinsInfo = { showCoinsDialog = true }
                    )

                    // Tactical Advice (Learning) OR Focused Arena / Unlocked Hint (Battle) - Fixed 90dp
                    JungleTacticalBanner(
                        engine = engine,
                        lang = lang,
                        modifier = Modifier.height(90.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    // Board (9x7 Grid) - Constant immutable size (always LTR even in RTL locales)
                    Box(
                        modifier = Modifier.size(width = boardW, height = boardH),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            JungleBoardView(engine = engine, lang = lang)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    // Bottom Controls & Superpower Abilities (Undo in Learning / Hint Bulb in Battle)
                    JungleSuperpowerBar(
                        engine = engine,
                        onShowRules = { showRules = true },
                        onOpenCoinsShop = { showCoinsDialog = true },
                        lang = lang
                    )
                }

                if (showScenicBackdrop) {
                    AmbientThemeParticlesOverlay(
                        theme = engine.activeBoardTheme,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // In-Game 38-Level Rank Selector Modal (Play/Battle mode -> top-left Lv badge)
        if (showBattleLevelGrid && engine.activeScreen == GameScreen.BATTLE) {
            JungleLevelSelectDialog(
                engine = engine,
                lang = lang,
                dismissButtonText = lang.backToGameCloseBtn,
                onSelectAndPlay = { lv ->
                    showBattleLevelGrid = false
                    if (lv != engine.currentBattleLevel || engine.winner != null || engine.isDraw) {
                        engine.enterBattleMode(level = lv, vsAI = engine.isVsAI)
                    }
                },
                onDismiss = { showBattleLevelGrid = false }
            )
        }

        if (showCoinsDialog && engine.activeScreen == GameScreen.BATTLE) {
            JungleCoinsDialog(
                engine = engine,
                lang = lang,
                onDismiss = { showCoinsDialog = false }
            )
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
                roundCoins = engine.battleRoundCoins,
                totalCoins = engine.totalCoins,
                chestBonus = engine.lastVictoryChestBonus,
                winStreak = engine.battleWinStreak,
                levelUpMessage = engine.battleLevelUpMessage,
                onNextLevel = { engine.startNextBattleLevel() },
                onReturnHub = { engine.returnToPlayHub() },
                onPlayAgain = { engine.resetGame() },
                lang = lang
            )
        }
    }
    }
    }
}
