package com.ritastudio.junglechess

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ritastudio.junglechess.engine.JungleGameEngine
import com.ritastudio.junglechess.engine.JungleLevelSystem
import com.ritastudio.junglechess.localization.JungleLanguage
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.*
import com.ritastudio.junglechess.sound.JungleSoundManager
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JunglePhone100xTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun test20x_OnDevice_Engine_Preferences_And_MultiTurn_Stress() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val inst = InstrumentationRegistry.getInstrumentation()

        JungleSoundManager.init(context)
        JungleLanguageManager.shared.init(context)
        JungleLanguageManager.shared.setLanguage(JungleLanguage.ZH_HANS)

        var engine: JungleGameEngine? = null
        inst.runOnMainSync {
            val e = JungleGameEngine()
            e.attachContext(context)
            e.resetBattleProgressForTesting()
            engine = e
        }
        val active = engine!!

        try {
            var completedCycles = 0
            // Complete 20+ deep device passes spanning all 38 levels + 29 languages + real async AI + SharedPreferences
            assertEquals(29, JungleLanguage.entries.size)
            assertFalse(JungleLanguage.entries.any { it.code.equals("zh-Hant", ignoreCase = true) })
            for (iter in 1..40) {
                val level = ((iter - 1) % JungleLevelSystem.MAX_LEVEL) + 1
                val selectedLang = JungleLanguage.entries[(iter - 1) % JungleLanguage.entries.size]

                inst.runOnMainSync {
                    JungleLanguageManager.shared.setLanguage(selectedLang)
                    val currentClose = JungleLanguageManager.shared.closeBtn
                    if (selectedLang == JungleLanguage.ZH_HANS) {
                        assertEquals("我知道了，回到首页", currentClose)
                    } else {
                        assertTrue("closeBtn must not be blank for $selectedLang", currentClose.isNotBlank())
                    }
                    assertFalse("Must never contain old '我知道了，开始对弈'", currentClose.contains("开始对弈"))
                    active.resetBattleProgressForTesting()

                    // Advance unlocked progression cleanly up to target level so every Lv.1..38 is runnable
                    for (unlockStep in 1 until level) {
                        active.enterBattleMode(level = unlockStep, vsAI = true)
                        active.board = mapOf(
                            Position(1, 3) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
                            Position(2, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
                        )
                        active.currentTurn = PlayerColor.BLUE
                        active.makeMove(Position(1, 3), Position(0, 3))
                        assertEquals("Step $unlockStep should unlock ${unlockStep + 1}", unlockStep + 1, active.maxUnlockedLevel)
                    }

                    active.enterBattleMode(level = level, vsAI = true)
                    assertEquals(GameScreen.BATTLE, active.activeScreen)
                    assertTrue(active.isBattleMode)
                    assertEquals(level, active.currentBattleLevel)
                    assertNull("Battle Mode must never auto-compute optimalAdvice", active.optimalAdvice)
                    assertTrue("Battle Mode must suppress threatenedPieces", active.threatenedPieces.isEmpty())

                    active.handleTileTap(Position(6, 0))
                    assertTrue(active.validMoves.isNotEmpty())
                    assertTrue(active.dangerousMoves.isEmpty())
                    assertNull(active.getActionBadge(active.validMoves.first(), Position(6, 0)))

                    // Switch to manual move, verify Battle Undo strictly blocked
                    active.isVsAI = false
                    active.makeMove(Position(6, 0), Position(5, 0))
                    assertEquals(1, active.history.size)
                    active.undo()
                    assertEquals("Undo must be blocked in Battle Mode iter=$iter", 1, active.history.size)

                    // Every 4th iteration exhaust all 8 bulbs & verify SharedPreferences persistence + 0/8 selectedPos clear
                    if (iter % 4 == 0) {
                        var expectedBulbs = 8
                        active.enterBattleMode(level = level, vsAI = false)
                        for (b in 1..8) {
                            assertEquals(expectedBulbs, active.freeHintBulbsRemaining)
                            active.useBattleHintBulb(synchronous = true)
                            expectedBulbs--
                            assertEquals(expectedBulbs, active.freeHintBulbsRemaining)
                            assertTrue(active.battleHintUnlockedThisTurn)
                            active.useBattleHintBulb(synchronous = true)
                            assertEquals(expectedBulbs, active.freeHintBulbsRemaining)
                            assertNotNull(active.optimalAdvice)
                            active.executeBestAdvice()
                            assertFalse(active.battleHintUnlockedThisTurn)
                            assertNull(active.optimalAdvice)
                        }
                        assertEquals(0, active.freeHintBulbsRemaining)
                        active.handleTileTap(Position(6, 0))
                        active.useBattleHintBulb()
                        assertNull(active.selectedPos)
                        assertTrue(active.battleHintBlockedNotice)

                        val reloaded = JungleGameEngine().apply { attachContext(context) }
                        assertEquals(0, reloaded.freeHintBulbsRemaining)
                    } else {
                        active.enterBattleMode(level = level, vsAI = true)
                        active.makeMove(Position(6, 0), Position(5, 0))
                    }
                }

                if (iter % 4 != 0) {
                    val deadline = System.currentTimeMillis() + 6000L
                    while (System.currentTimeMillis() < deadline) {
                        var done = false
                        inst.runOnMainSync {
                            done = !active.isThinking && active.currentTurn == PlayerColor.BLUE
                        }
                        if (done) break
                        Thread.sleep(25)
                    }
                    inst.runOnMainSync {
                        assertFalse("AI thinking must finish within budget on Lv.$level", active.isThinking)
                        assertEquals(PlayerColor.BLUE, active.currentTurn)
                        assertTrue(active.history.size >= 2)
                        val countBefore = active.history.size
                        active.undo()
                        assertEquals(countBefore, active.history.size)
                    }
                }

                inst.runOnMainSync {
                    active.enterLearningMode()
                    assertEquals(GameScreen.LEARNING, active.activeScreen)
                    assertFalse(active.isBattleMode)
                    active.isVsAI = false
                    active.activateFrenzySkill(PlayerColor.BLUE)
                    active.makeMove(Position(6, 6), Position(5, 6))
                    assertEquals(2, active.history.size)
                    active.undo()
                    assertEquals(1, active.history.size)
                    active.undo()
                    assertEquals(0, active.history.size)
                    active.returnToPlayHub()
                    assertEquals(GameScreen.PLAY_HUB, active.activeScreen)
                    assertFalse(active.isThinking)
                }

                completedCycles++
            }
            assertEquals(40, completedCycles)
        } finally {
            inst.runOnMainSync {
                active.resetBattleProgressForTesting()
                JungleSoundManager.getOrNull()?.setMuted(false)
                JungleLanguageManager.shared.setLanguage(JungleLanguage.ZH_HANS)
            }
        }
    }

    @Test
    fun test20x_ComposeUI_LionTap_NoNoUndoBadge_LearningOnly_And_BackHomeText_OnPhone() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val lang = JungleLanguageManager.shared
        lang.init(context)
        lang.setLanguage(JungleLanguage.ZH_HANS)
        context.getSharedPreferences("jungle_chess_battle_progress", Context.MODE_PRIVATE).edit().clear().commit()

        var scenario: ActivityScenario<MainActivity>? = ActivityScenario.launch(MainActivity::class.java)

        try {
            composeRule.waitUntil(timeoutMillis = 5000) {
                composeRule.onAllNodesWithText(lang.learningModeTitle).fetchSemanticsNodes().isNotEmpty()
            }

            // 1. Verify Play Hub layout matches exact design:
            //    - Top-Left Rank stays & opens 38-level map
            //    - Bottom dock does NOT show Battle Mode button or "全部 38 个段位关卡" button
            //    - Bottom Learning Mode button IS shown
            //    - Popup close button reads "我知道了，回到首页"
            composeRule.onNodeWithText("Lv.1 / 38", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText(lang.learningModeTitle).assertIsDisplayed()
            composeRule.onAllNodesWithText(lang.battleModeTitle).assertCountEquals(0)
            composeRule.onAllNodesWithText(lang.levelSelectTitle).assertCountEquals(0)

            // Open 38-level grid by clicking Top-Left Rank Badge -> verify Lv.1 & Lv.38 power/gap + "我知道了，回到首页"
            composeRule.onNodeWithContentDescription(lang.levelSelectTitle).performClick()
            composeRule.waitUntil(3000) {
                composeRule.onAllNodesWithText("Lv.1").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("战力500 (-700)").assertIsDisplayed()
            composeRule.onAllNodes(hasScrollAction()).onLast().performScrollToIndex(37)
            composeRule.waitUntil(3000) {
                composeRule.onAllNodesWithText("Lv.38").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("战力3600 (+2400)").assertIsDisplayed()
            composeRule.onNodeWithText("我知道了，回到首页").assertIsDisplayed().performClick()

            // 2. Verify Traditional Chinese is absent in Language Dropdown & all 7 languages switch cleanly on live Play Hub UI
            composeRule.onNodeWithContentDescription("Language").performClick()
            composeRule.waitUntil(3000) {
                composeRule.onAllNodesWithText("🇨🇳 简体中文").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("🇨🇳 简体中文").assertIsDisplayed()
            composeRule.onAllNodesWithText("🇭🇰 繁體中文").assertCountEquals(0)
            composeRule.onNodeWithText("🇨🇳 简体中文").performClick()
            for (item in JungleLanguage.entries) {
                composeRule.runOnUiThread { lang.setLanguage(item) }
                composeRule.waitUntil(3000) {
                    composeRule.onAllNodesWithText(lang.learningModeTitle).fetchSemanticsNodes().isNotEmpty()
                }
            }
            composeRule.runOnUiThread { lang.setLanguage(JungleLanguage.ZH_HANS) }

            // 3. Execute 20 full autonomous Compose UI test cycles + verify Battle power gap + 10 Learning interactive smart AI rounds:
            for (cycle in 1..20) {
                // Tap Center Lion 🦁 -> enters Battle vs AI
                composeRule.onNodeWithContentDescription(lang.battleModeTitle).performClick()
                composeRule.waitUntil(3000) {
                    composeRule.onAllNodesWithText(lang.battleHintBulbBtn(8)).fetchSemanticsNodes().isNotEmpty()
                }
                // Verify Battle Power Gap badge & NO Undo / NO "🚫 无悔棋" badge!
                composeRule.onNodeWithText("对手战力 500 · 分差 -700").assertIsDisplayed()
                composeRule.onAllNodesWithText(lang.undoBtn).assertCountEquals(0)
                composeRule.onAllNodesWithText(lang.battleNoUndoBadge).assertCountEquals(0)
                if (cycle == 1) {
                    // Tap top-left Lv badge in Play mode -> 38 levels modal with "我知道了，回到游戏"
                    composeRule.onNodeWithContentDescription(lang.levelSelectTitle).performClick()
                    composeRule.waitUntil(3000) {
                        composeRule.onAllNodesWithText("Lv.1").fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText("我知道了，回到游戏").assertIsDisplayed().performClick()
                    composeRule.waitUntil(3000) {
                        composeRule.onAllNodesWithText("我知道了，回到游戏").fetchSemanticsNodes().isEmpty()
                    }
                }

                // Back Home
                composeRule.onNodeWithContentDescription(lang.backToPlayHubLabel).performClick()
                composeRule.waitUntil(3000) {
                    composeRule.onAllNodesWithText(lang.learningModeTitle).fetchSemanticsNodes().isNotEmpty()
                }

                // Enter Learning Mode from bottom dark-emerald button
                composeRule.onNodeWithText(lang.learningModeTitle).performClick()
                composeRule.waitUntil(3000) {
                    composeRule.onAllNodesWithText(lang.restartBtn).fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText(lang.difficultyName(AIDifficulty.EASY)).assertIsSelected()
                // Verify NO Undo button in Learning Mode either!
                composeRule.onAllNodesWithText(lang.undoBtn).assertCountEquals(0)

                // On first 10 rounds, let Learning Mode compute real optimal move -> click "帮我走" -> wait for real Red AI reply -> Restart
                if (cycle <= 10) {
                    val learnMoveText = lang.moveForMeBtn.replace("\n", " ")
                    composeRule.waitUntil(5000) {
                        composeRule.onAllNodesWithText(learnMoveText).fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText(learnMoveText).performClick()
                    composeRule.waitUntil(6000) {
                        composeRule.onAllNodesWithText("第2步", substring = true).fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText(lang.restartBtn).performClick()
                    composeRule.waitUntil(3000) {
                        composeRule.onAllNodesWithText("第0步", substring = true).fetchSemanticsNodes().isNotEmpty()
                    }
                }

                // Back Home
                composeRule.onNodeWithContentDescription(lang.backToPlayHubLabel).performClick()
                composeRule.waitUntil(3000) {
                    composeRule.onAllNodesWithText(lang.learningModeTitle).fetchSemanticsNodes().isNotEmpty()
                }
            }

            // 4. Tap Lion -> spend 1 Hint Bulb via real UI (8 -> 7) + persist across Activity relaunch!
            composeRule.onNodeWithContentDescription(lang.battleModeTitle).performClick()
            composeRule.waitUntil(3000) {
                composeRule.onAllNodesWithText(lang.battleHintBulbBtn(8)).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(lang.battleHintBulbBtn(8)).performClick()
            composeRule.waitUntil(6000) {
                composeRule.onAllNodesWithText(lang.battleHintActiveBtn).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(lang.battleHintActiveBtn).performClick()
            composeRule.waitUntil(6000) {
                composeRule.onAllNodesWithText("💡 7/8").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription(lang.backToPlayHubLabel).performClick()

            scenario?.close()
            scenario = ActivityScenario.launch(MainActivity::class.java)
            composeRule.waitUntil(timeoutMillis = 5000) {
                composeRule.onAllNodesWithText("💡 7/8").fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            scenario?.close()
            context.getSharedPreferences("jungle_chess_battle_progress", Context.MODE_PRIVATE).edit().clear().commit()
            lang.setLanguage(JungleLanguage.ZH_HANS)
        }
    }
}
