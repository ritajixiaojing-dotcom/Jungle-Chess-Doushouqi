package com.ritastudio.junglechess

import com.ritastudio.junglechess.engine.*
import com.ritastudio.junglechess.localization.JungleLanguage
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.localization.JungleLanguageRegion
import com.ritastudio.junglechess.model.*
import com.ritastudio.junglechess.ui.computePlayHubVerticalLayout
import org.junit.Assert.*
import org.junit.Test

class JungleChessTest {

    @Test
    fun testInitialBoardSetup() {
        val engine = JungleGameEngine()
        assertEquals(16, engine.board.size)
        assertEquals(PlayerColor.BLUE, engine.currentTurn)
        assertNull(engine.winner)

        // Check key piece positions
        assertEquals(AnimalType.LION, engine.board[Position(0, 0)]?.type)
        assertEquals(PlayerColor.RED, engine.board[Position(0, 0)]?.owner)

        assertEquals(AnimalType.LION, engine.board[Position(8, 6)]?.type)
        assertEquals(PlayerColor.BLUE, engine.board[Position(8, 6)]?.owner)

        assertEquals(AnimalType.ELEPHANT, engine.board[Position(2, 6)]?.type)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(6, 0)]?.type)
    }

    @Test
    fun testRule1_RatCanEnterRiver_OthersCannot() {
        val engine = JungleGameEngine()
        val riverPos = Position(3, 1)
        assertTrue(engine.getTileType(riverPos) is TileType.River)

        // Clear board and place Rat near river
        val customBoard = mutableMapOf<Position, Piece>()
        val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        val elephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        val tiger = Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE)

        customBoard[Position(2, 1)] = rat
        engine.board = customBoard
        val ratMoves = engine.calculateValidMoves(Position(2, 1))
        assertTrue("Rat should be able to enter river at (3, 1)", ratMoves.contains(Position(3, 1)))

        customBoard.clear()
        customBoard[Position(2, 1)] = elephant
        engine.board = customBoard
        val elephantMoves = engine.calculateValidMoves(Position(2, 1))
        assertFalse("Elephant cannot step into river at (3, 1)", elephantMoves.contains(Position(3, 1)))

        customBoard.clear()
        customBoard[Position(2, 1)] = tiger
        engine.board = customBoard
        val tigerMoves = engine.calculateValidMoves(Position(2, 1))
        assertFalse("Tiger cannot step directly into river cell at (3, 1)", tigerMoves.contains(Position(3, 1)))
    }

    @Test
    fun testRule2_RiverJumpingAndRatBlock() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        val lion = Piece(type = AnimalType.LION, owner = PlayerColor.BLUE)

        // Vertical jump from (6, 1) across river (rows 5, 4, 3) to (2, 1)
        customBoard[Position(6, 1)] = lion
        engine.board = customBoard
        val lionMoves = engine.calculateValidMoves(Position(6, 1))
        assertTrue("Lion should jump across river to (2, 1)", lionMoves.contains(Position(2, 1)))

        // Block with a Rat in the river at (4, 1)
        val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        customBoard[Position(4, 1)] = rat
        engine.board = customBoard
        val blockedLionMoves = engine.calculateValidMoves(Position(6, 1))
        assertFalse("Lion jump should be blocked by Rat in river", blockedLionMoves.contains(Position(2, 1)))
    }

    @Test
    fun testRule3_RatCanEatElephantOnLand_ElephantCannotEatRat() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        val elephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)

        customBoard[Position(6, 1)] = rat
        customBoard[Position(6, 2)] = elephant
        engine.board = customBoard

        val ratMoves = engine.calculateValidMoves(Position(6, 1))
        assertTrue("Rat on land should be able to eat adjacent Elephant on land", ratMoves.contains(Position(6, 2)))

        // Now test Elephant cannot eat Rat
        engine.currentTurn = PlayerColor.RED
        val elephantMoves = engine.calculateValidMoves(Position(6, 2))
        assertFalse("Elephant on land cannot eat Rat", elephantMoves.contains(Position(6, 1)))
    }

    @Test
    fun testRule4_RatInWaterCannotEatElephantOnLand() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        val elephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)

        // Rat in water at (3, 1), Elephant on land at (2, 1)
        customBoard[Position(3, 1)] = rat
        customBoard[Position(2, 1)] = elephant
        engine.board = customBoard

        val ratMoves = engine.calculateValidMoves(Position(3, 1))
        assertFalse("Rat in river cannot eat Elephant on land", ratMoves.contains(Position(2, 1)))
    }

    @Test
    fun testRule5_SameRankCaptures() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        val wolf1 = Piece(type = AnimalType.WOLF, owner = PlayerColor.BLUE)
        val wolf2 = Piece(type = AnimalType.WOLF, owner = PlayerColor.RED)

        customBoard[Position(6, 2)] = wolf1
        customBoard[Position(6, 3)] = wolf2
        engine.board = customBoard

        val moves = engine.calculateValidMoves(Position(6, 2))
        assertTrue("Wolf should be able to capture opposing Wolf", moves.contains(Position(6, 3)))
    }

    @Test
    fun testRule6_TrapWeakensPiece() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Blue trap is at (7, 3)
        // If a Red Lion falls into Blue trap at (7, 3), Blue Cat at (7, 2) can eat it!
        val redLion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        val blueCat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)

        customBoard[Position(7, 3)] = redLion
        customBoard[Position(7, 2)] = blueCat
        engine.board = customBoard

        val catMoves = engine.calculateValidMoves(Position(7, 2))
        assertTrue("Cat should be able to capture trapped Lion", catMoves.contains(Position(7, 3)))
    }

    @Test
    fun testRule7_DenWinCondition() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Red den is at (0, 3)
        val blueCat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        customBoard[Position(1, 3)] = blueCat
        engine.board = customBoard

        engine.makeMove(from = Position(1, 3), to = Position(0, 3))
        assertEquals("Entering red den should immediately crown Blue as winner", PlayerColor.BLUE, engine.winner)
    }

    @Test
    fun testAll29LanguagesLocalization() {
        assertEquals("Exactly 29 languages across 5 regions", 29, JungleLanguage.entries.size)
        assertEquals(5, JungleLanguageRegion.entries.size)
        assertEquals(29, JungleLanguageRegion.entries.sumOf { it.languages.size })
        assertFalse(JungleLanguage.entries.any { it.code.equals("zh-Hant", ignoreCase = true) })
        assertEquals(setOf("ur", "ar", "fa"), JungleLanguage.entries.filter { it.isRTL }.map { it.code }.toSet())
        assertEquals(JungleLanguage.ZH_HANS, JungleLanguage.fromCode("zh-Hant"))
        assertEquals(JungleLanguage.ZH_HANS, JungleLanguage.fromCode("zh-TW"))
        assertEquals(JungleLanguage.ZH_HANS, JungleLanguage.fromCode("zh-HK"))
        assertEquals(JungleLanguage.FIL, JungleLanguage.fromCode("tl-PH"))
        assertEquals(JungleLanguage.ID, JungleLanguage.fromCode("in-ID"))
        assertEquals(JungleLanguage.AR, JungleLanguage.fromCode("arz-EG"))
        assertEquals(JungleLanguage.FA, JungleLanguage.fromCode("prs-AF"))
        assertEquals(JungleLanguage.PT, JungleLanguage.fromCode("pt-BR"))
        assertEquals(JungleLanguage.PT, JungleLanguage.fromCode("pt-PT"))
        assertEquals(JungleLanguage.PCM, JungleLanguage.fromCode("pcm-NG"))
        assertEquals(JungleLanguage.HA, JungleLanguage.fromCode("ha-NG"))

        val lang = JungleLanguageManager.shared

        for (l in JungleLanguage.entries) {
            lang.currentLanguage = l

            assertFalse("App title empty for $l", lang.appTitle.isBlank())
            assertFalse("Rule title empty for $l", lang.ruleSheetTitle.isBlank())
            assertFalse("Win condition empty for $l", lang.ruleWinConditionDesc.isBlank())
            assertFalse("Frenzy banner empty for $l", lang.frenzyBannerText.isBlank())
            assertFalse("Shield coin text empty for $l", lang.shieldSkillCoinText(15).isBlank())
            assertFalse("Frenzy coin text empty for $l", lang.frenzySkillCoinText(15).isBlank())
            assertFalse("Freeze coin text empty for $l", lang.freezeSkillCoinText(15).isBlank())

            for (region in JungleLanguageRegion.entries) {
                assertFalse("Region title empty for $region in $l", lang.regionTitle(region).isBlank())
            }

            for (animal in AnimalType.entries) {
                assertFalse("Animal name empty for $animal in $l", lang.animalName(animal).isBlank())
                assertFalse("Animal eat rule empty for $animal in $l", lang.animalEatRule(animal).isBlank())
            }

            for (diff in AIDifficulty.entries) {
                assertFalse("Difficulty name empty for $diff in $l", lang.difficultyName(diff).isBlank())
            }

            for (player in PlayerColor.entries) {
                assertFalse("Player name empty for $player in $l", lang.playerName(player).isBlank())
            }
        }
        lang.setLanguage(JungleLanguage.ZH_HANS)
    }

    @Test
    fun testAIFreeCaptureHighPriority() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Red Lion at (2, 2) [land], Blue Wolf at (2, 3) [land] (free capture), no threats
        customBoard[Position(2, 2)] = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        customBoard[Position(2, 3)] = Piece(type = AnimalType.WOLF, owner = PlayerColor.BLUE)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED
        engine.aiDifficulty = AIDifficulty.HARD
        engine.isVsAI = false

        engine.triggerAIMove()

        // Red Lion should have captured Blue Wolf at (2, 3)
        val pieceAt23 = engine.board[Position(2, 3)]
        assertNotNull("Piece at (2, 3) should exist", pieceAt23)
        assertEquals(AnimalType.LION, pieceAt23?.type)
        assertEquals(PlayerColor.RED, pieceAt23?.owner)
        assertNull("Red Lion should have moved from (2, 2)", engine.board[Position(2, 2)])
    }

    @Test
    fun testAIDenDefenseEmergency() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Red Den is at (0, 3).
        // Blue Tiger is at (1, 3), dist = 1 to Red Den!
        // Red Elephant is at (1, 2).
        customBoard[Position(1, 3)] = Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE)
        customBoard[Position(1, 2)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED
        engine.aiDifficulty = AIDifficulty.HARD
        engine.isVsAI = false

        engine.triggerAIMove()

        // Red Elephant must eliminate the Blue Tiger at (1, 3) to defend the den!
        val pieceAt13 = engine.board[Position(1, 3)]
        assertNotNull("Piece at (1, 3) must exist", pieceAt13)
        assertEquals(AnimalType.ELEPHANT, pieceAt13?.type)
        assertEquals(PlayerColor.RED, pieceAt13?.owner)
    }

    @Test
    fun testAIRatCapturesElephant() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Red Rat at (6, 1), Blue Elephant at (6, 2)
        customBoard[Position(6, 1)] = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        customBoard[Position(6, 2)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED
        engine.aiDifficulty = AIDifficulty.HARD
        engine.isVsAI = false

        engine.triggerAIMove()

        // Red Rat should capture Blue Elephant at (6, 2)
        val pieceAt62 = engine.board[Position(6, 2)]
        assertNotNull(pieceAt62)
        assertEquals(AnimalType.RAT, pieceAt62?.type)
        assertEquals(PlayerColor.RED, pieceAt62?.owner)
    }

    @Test
    fun test10RoundsAISimulation() {
        // Run 10 full rounds of AI-driven games
        for (round in 1..10) {
            val engine = JungleGameEngine()
            engine.isVsAI = false
            engine.aiDifficulty = AIDifficulty.HARD

            var moveCount = 0
            val maxMoves = 60
            while (engine.winner == null && moveCount < maxMoves) {
                if (engine.currentTurn == PlayerColor.RED) {
                    val redCountBefore = engine.board.values.count { it.owner == PlayerColor.RED }
                    if (redCountBefore == 0) break
                    engine.triggerAIMove()
                    moveCount++
                } else {
                    // Blue moves tactical or random valid move
                    val bluePieces = engine.board.filter { it.value.owner == PlayerColor.BLUE }
                    if (bluePieces.isEmpty()) break
                    var blueMoved = false
                    for ((from, piece) in bluePieces.entries.shuffled()) {
                        val valids = engine.calculateValidMoves(from)
                        if (valids.isNotEmpty()) {
                            val to = valids.random()
                            engine.makeMove(from, to)
                            blueMoved = true
                            moveCount++
                            break
                        }
                    }
                    if (!blueMoved) break
                }
            }
            assertTrue("Round $round completed successfully with $moveCount moves (winner: ${engine.winner})", moveCount > 0)
        }
    }

    @Test
    fun testSuperpowersFrenzyAndFreeze() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        val blueCat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        val redElephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)
        customBoard[Position(6, 1)] = blueCat
        customBoard[Position(6, 2)] = redElephant
        engine.board = customBoard
        engine.currentTurn = PlayerColor.BLUE

        // Cat normally cannot capture Elephant
        val normalMoves = engine.calculateValidMoves(Position(6, 1))
        assertFalse("Cat cannot capture Elephant normally", normalMoves.contains(Position(6, 2)))

        // Activate Frenzy
        engine.activateFrenzySkill(PlayerColor.BLUE)
        assertEquals(2, engine.blueFrenzyRemainingTurns)
        assertEquals(0, engine.blueFrenzySkillCount)
        val frenzyMoves = engine.calculateValidMoves(Position(6, 1))
        assertTrue("Cat with Master Leap can leapfrog capture Elephant", frenzyMoves.contains(Position(6, 2)))

        // Test Freeze
        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(0, engine.blueFreezeSkillCount)
        assertEquals(Position(6, 2), engine.frozenPiecePos)
        engine.currentTurn = PlayerColor.RED
        val frozenMoves = engine.calculateValidMoves(Position(6, 2))
        assertTrue("Frozen piece should have 0 valid moves", frozenMoves.isEmpty())
    }

    @Test
    fun testAISkillTriggerDecisions() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Blue threatens Red den at (0, 3): Blue Tiger at (1, 2) (dist = 2)
        // Red Lion is far away at (4, 4)
        customBoard[Position(1, 2)] = Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE)
        customBoard[Position(4, 4)] = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED
        engine.isVsAI = true

        engine.evaluateAndTriggerAISkills()

        // Red AI should trigger shield recall or freeze
        val shieldUsed = (engine.redShieldSkillCount == 0)
        val freezeUsed = (engine.redFreezeSkillCount == 0)
        assertTrue("AI should proactively trigger defensive superpower", shieldUsed || freezeUsed)
    }

    @Test
    fun testStalemateDetection_NoLegalMoves() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Blue Rat is in corner (8, 0).
        // Surrounded by Red Lion (8, 1) and Red Elephant (7, 0).
        // Blue Rat cannot capture either (Elephant cannot be captured if Rat has no moves, but Rat CAN capture Elephant; wait, let's surround Blue Cat with higher rank pieces!)
        // Blue Cat is at (8, 0). (8, 1) has Red Tiger, (7, 0) has Red Lion.
        // Neither can be captured by Cat.
        // When Red moves a piece to complete the blockade or Blue has turn with 0 legal moves:
        customBoard[Position(8, 0)] = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        customBoard[Position(8, 2)] = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
        customBoard[Position(7, 0)] = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED
        engine.isVsAI = false

        // Red moves Tiger from (8, 2) to (8, 1), trapping Blue Cat at (8, 0) completely!
        engine.makeMove(Position(8, 2), Position(8, 1))

        // Blue has turn now, but Cat at (8, 0) has 0 valid moves (cannot capture Lion or Tiger, out of bounds elsewhere)
        // Engine must detect stalemate and award victory to RED immediately!
        assertEquals("Red should win by stalemating Blue with no legal moves", PlayerColor.RED, engine.winner)
    }

    @Test
    fun testShieldRecall_SwapsFriendlyPieceAtGate() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Blue den is at (8, 3), defense gate is at (7, 3)
        // Blue Rat is currently guarding the gate at (7, 3)
        // Blue Elephant is at (5, 0)
        customBoard[Position(7, 3)] = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        customBoard[Position(5, 0)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.BLUE

        // Trigger Shield Recall
        engine.activateShieldRecallSkill(PlayerColor.BLUE)

        // Elephant (strongest) should now be at the gate (7, 3)
        val gatePiece = engine.board[Position(7, 3)]
        assertNotNull("Gate must be occupied", gatePiece)
        assertEquals(AnimalType.ELEPHANT, gatePiece?.type)
        assertEquals(PlayerColor.BLUE, gatePiece?.owner)

        // Rat should have been swapped to (5, 0) rather than destroyed!
        val swappedPiece = engine.board[Position(5, 0)]
        assertNotNull("Friendly piece at gate must be preserved and swapped", swappedPiece)
        assertEquals(AnimalType.RAT, swappedPiece?.type)
        assertEquals(PlayerColor.BLUE, swappedPiece?.owner)
        assertEquals("Both friendly pieces must remain on board", 2, engine.board.size)
    }

    @Test
    fun testStateGuards_NoActionWhenGameOverOrThinking() {
        val engine = JungleGameEngine()
        engine.winner = PlayerColor.BLUE
        val initialBoardSize = engine.board.size

        // Any skill or move attempts while game is won should be ignored
        engine.activateFrenzySkill(PlayerColor.BLUE)
        assertEquals(1, engine.blueFrenzySkillCount)

        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(1, engine.blueFreezeSkillCount)

        engine.activateShieldRecallSkill(PlayerColor.BLUE)
        assertEquals(1, engine.blueShieldSkillCount)

        engine.executeBestAdvice()
        assertEquals(initialBoardSize, engine.board.size)

        // Test thinking guard
        engine.winner = null
        engine.isThinking = true

        engine.activateFrenzySkill(PlayerColor.BLUE)
        assertEquals(1, engine.blueFrenzySkillCount)

        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(1, engine.blueFreezeSkillCount)

        engine.executeBestAdvice()
        assertEquals(initialBoardSize, engine.board.size)
    }

    @Test
    fun test10RoundsSelfPlayFullAudit() {
        // Run 10 full rounds across all 3 AI difficulties
        val difficulties = listOf(
            AIDifficulty.EASY, AIDifficulty.EASY, AIDifficulty.EASY,
            AIDifficulty.MEDIUM, AIDifficulty.MEDIUM, AIDifficulty.MEDIUM,
            AIDifficulty.HARD, AIDifficulty.HARD, AIDifficulty.HARD, AIDifficulty.HARD
        )

        for ((idx, diff) in difficulties.withIndex()) {
            val round = idx + 1
            val engine = JungleGameEngine()
            engine.isVsAI = false
            engine.aiDifficulty = diff

            var movesPlayed = 0
            val maxMoves = 80

            while (engine.winner == null && movesPlayed < maxMoves) {
                val turn = engine.currentTurn
                val candidates = engine.searchOptimalMoveCandidates(turn)
                if (candidates.isEmpty()) {
                    // Turn player has no moves -> opponent wins
                    break
                }

                val move = when (diff) {
                    AIDifficulty.HARD -> candidates.first()
                    AIDifficulty.MEDIUM -> candidates.take(3).random()
                    AIDifficulty.EASY -> candidates.take(6).random()
                }

                engine.makeMove(move.from, move.to)
                movesPlayed++
            }

            assertTrue("Round $round ($diff) completed with $movesPlayed moves (winner=${engine.winner})", movesPlayed > 0)
        }
    }

    @Test
    fun testFrenzyRespectsRiverBoundary() {
        val engine = JungleGameEngine()
        val customBoard = mutableMapOf<Position, Piece>()
        // Blue Cat is at land (2, 1), Red Rat is in river (3, 1)
        val cat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        customBoard[Position(2, 1)] = cat
        customBoard[Position(3, 1)] = rat
        engine.board = customBoard
        engine.currentTurn = PlayerColor.BLUE

        // Under normal rules, Cat cannot enter river / attack rat in river
        assertFalse(engine.calculateValidMoves(Position(2, 1)).contains(Position(3, 1)))

        // Activate Frenzy (Master Leap) for Blue
        engine.activateFrenzySkill(PlayerColor.BLUE)
        assertEquals(2, engine.blueFrenzyRemainingTurns)

        // Cat under Frenzy CAN leapfrog higher ranks on land, but CANNOT cross river boundary to capture Rat in river
        val frenzyMoves = engine.calculateValidMoves(Position(2, 1))
        assertFalse("Land piece under Frenzy cannot capture into river", frenzyMoves.contains(Position(3, 1)))

        // Reverse: Red Rat in river at (3, 1), Blue Elephant on land at (2, 1)
        customBoard.clear()
        customBoard[Position(3, 1)] = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        customBoard[Position(2, 1)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        engine.board = customBoard
        engine.currentTurn = PlayerColor.RED

        // Activate Frenzy for Red
        engine.activateFrenzySkill(PlayerColor.RED)
        val redRatMoves = engine.calculateValidMoves(Position(3, 1))
        assertFalse("Rat in river under Frenzy cannot capture piece on land", redRatMoves.contains(Position(2, 1)))
    }

    @Test
    fun testLosslessUndoRestoresSkillsAndFreeze() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        val customBoard = mutableMapOf<Position, Piece>()
        val blueWolf = Piece(type = AnimalType.WOLF, owner = PlayerColor.BLUE)
        val redCat = Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
        val redLion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        customBoard[Position(6, 0)] = blueWolf
        customBoard[Position(5, 1)] = redCat
        customBoard[Position(0, 0)] = redLion
        engine.board = customBoard
        engine.currentTurn = PlayerColor.BLUE

        // Initial skill state
        assertEquals(1, engine.blueFrenzySkillCount)
        assertEquals(1, engine.blueFreezeSkillCount)
        assertEquals(0, engine.blueFrenzyRemainingTurns)
        assertNull(engine.frozenPiecePos)

        // Blue activates Frenzy and Freeze
        engine.activateFrenzySkill(PlayerColor.BLUE)
        engine.activateFreezeSkill(PlayerColor.BLUE)

        assertEquals(0, engine.blueFrenzySkillCount)
        assertEquals(2, engine.blueFrenzyRemainingTurns)
        assertEquals(0, engine.blueFreezeSkillCount)
        assertEquals(Position(5, 1), engine.frozenPiecePos)
        assertEquals(1, engine.frozenTurns)

        // Blue moves Wolf (consuming 1 turn of Frenzy)
        engine.makeMove(Position(6, 0), Position(6, 1))
        assertEquals(PlayerColor.RED, engine.currentTurn)
        assertEquals(1, engine.blueFrenzyRemainingTurns)

        // Undo move
        engine.undo()

        // Verify full restoration of turn, positions, skills, and freeze state
        assertEquals(PlayerColor.BLUE, engine.currentTurn)
        assertNotNull(engine.board[Position(6, 0)])
        assertNull(engine.board[Position(6, 1)])
        assertEquals("Frenzy turns must be restored", 2, engine.blueFrenzyRemainingTurns)
        assertEquals(Position(5, 1), engine.frozenPiecePos)
        assertEquals(1, engine.frozenTurns)
    }

    @Test
    fun testTenRoundsComprehensiveEngineVerification() {
        // Explicit 10-round verification testing the 10 vital rules and edge cases
        for (round in 1..10) {
            val engine = JungleGameEngine()
            engine.isVsAI = false

            when (round) {
                1 -> {
                    // Round 1: Initial Setup
                    assertEquals(16, engine.board.size)
                    assertEquals(PlayerColor.BLUE, engine.currentTurn)
                    assertNull(engine.winner)
                }
                2 -> {
                    // Round 2: River Swimming Restrictions
                    val riverPos = Position(3, 1)
                    val dog = Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
                    val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
                    engine.board = mapOf(Position(2, 1) to dog)
                    assertFalse(engine.calculateValidMoves(Position(2, 1)).contains(riverPos))
                    engine.board = mapOf(Position(2, 1) to rat)
                    assertTrue(engine.calculateValidMoves(Position(2, 1)).contains(riverPos))
                }
                3 -> {
                    // Round 3: Lion River Jump & Obstruction
                    val lion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
                    engine.board = mapOf(Position(2, 1) to lion)
                    assertTrue(engine.calculateValidMoves(Position(2, 1)).contains(Position(6, 1)))
                    // Rat blocks river at (4, 1)
                    engine.board = engine.board + (Position(4, 1) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE))
                    assertFalse(engine.calculateValidMoves(Position(2, 1)).contains(Position(6, 1)))
                }
                4 -> {
                    // Round 4: Rat Captures Elephant on Land
                    val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
                    val elephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)
                    engine.board = mapOf(Position(6, 0) to rat, Position(6, 1) to elephant)
                    assertTrue(engine.calculateValidMoves(Position(6, 0)).contains(Position(6, 1)))
                    engine.currentTurn = PlayerColor.RED
                    assertFalse(engine.calculateValidMoves(Position(6, 1)).contains(Position(6, 0)))
                }
                5 -> {
                    // Round 5: Frenzy Respects River
                    val cat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
                    val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
                    engine.board = mapOf(Position(2, 1) to cat, Position(3, 1) to rat)
                    engine.activateFrenzySkill(PlayerColor.BLUE)
                    assertFalse(engine.calculateValidMoves(Position(2, 1)).contains(Position(3, 1)))
                }
                6 -> {
                    // Round 6: Trap Weakness
                    val lion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
                    val cat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
                    // (7, 3) is Blue trap
                    engine.board = mapOf(Position(7, 3) to lion, Position(7, 2) to cat)
                    assertTrue(engine.calculateValidMoves(Position(7, 2)).contains(Position(7, 3)))
                }
                7 -> {
                    // Round 7: Freeze Skill
                    val redTiger = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
                    engine.board = mapOf(Position(5, 5) to redTiger)
                    engine.activateFreezeSkill(PlayerColor.BLUE)
                    assertEquals(Position(5, 5), engine.frozenPiecePos)
                    engine.currentTurn = PlayerColor.RED
                    assertTrue(engine.calculateValidMoves(Position(5, 5)).isEmpty())
                }
                8 -> {
                    // Round 8: Guardian Teleport Friendly Swap
                    val rat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
                    val elephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
                    engine.board = mapOf(Position(7, 3) to rat, Position(5, 0) to elephant)
                    engine.activateShieldRecallSkill(PlayerColor.BLUE)
                    assertEquals(AnimalType.ELEPHANT, engine.board[Position(7, 3)]?.type)
                    assertEquals(AnimalType.RAT, engine.board[Position(5, 0)]?.type)
                    assertEquals(2, engine.board.size)
                }
                9 -> {
                    // Round 9: Lossless Undo
                    val dog = Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
                    val redLion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
                    engine.board = mapOf(Position(7, 0) to dog, Position(0, 0) to redLion)
                    engine.activateFrenzySkill(PlayerColor.BLUE)
                    assertEquals(2, engine.blueFrenzyRemainingTurns)
                    engine.makeMove(Position(7, 0), Position(6, 0))
                    assertEquals(1, engine.blueFrenzyRemainingTurns)
                    engine.undo()
                    assertEquals(2, engine.blueFrenzyRemainingTurns)
                    assertNotNull(engine.board[Position(7, 0)])
                }
                10 -> {
                    // Round 10: Stalemate Win Condition
                    val cat = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
                    val lion = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
                    val tiger = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
                    engine.board = mapOf(
                        Position(8, 0) to cat,
                        Position(7, 0) to lion,
                        Position(8, 2) to tiger
                    )
                    engine.currentTurn = PlayerColor.RED
                    engine.makeMove(Position(8, 2), Position(8, 1))
                    assertEquals("Red should win by stalemating Blue", PlayerColor.RED, engine.winner)
                }
            }
        }
    }

    @Test
    fun testUndoAfterShieldRecallSwap_PreservesBothPiecesAndNoDeadlock() {
        val engine = JungleGameEngine()
        engine.isVsAI = true
        val customBoard = mutableMapOf<Position, Piece>()
        val blueRat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        val blueElephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        val blueDog = Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
        val redTiger = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
        customBoard[Position(7, 3)] = blueRat
        customBoard[Position(6, 0)] = blueElephant
        customBoard[Position(7, 5)] = blueDog
        customBoard[Position(0, 0)] = redTiger
        engine.board = customBoard
        engine.currentTurn = PlayerColor.BLUE

        // Blue moves Dog, Red moves Tiger manually (bypassing UI delay)
        engine.isVsAI = false
        engine.makeMove(Position(7, 5), Position(7, 4))
        engine.makeMove(Position(0, 0), Position(1, 0))
        engine.isVsAI = true
        assertEquals(PlayerColor.BLUE, engine.currentTurn)

        // Blue triggers Shield Recall swapping Rat at (7,3) and Elephant at (6,0)
        engine.activateShieldRecallSkill(PlayerColor.BLUE)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(7, 3)]?.type)
        assertEquals(AnimalType.RAT, engine.board[Position(6, 0)]?.type)
        assertEquals(0, engine.blueShieldSkillCount)

        // Undo immediately after Shield Recall must restore swap losslessly AND keep Blue turn (no Red deadlock!)
        engine.undo()
        assertEquals("Turn must stay BLUE after undoing skill in vsAI", PlayerColor.BLUE, engine.currentTurn)
        assertEquals(1, engine.blueShieldSkillCount)
        assertEquals(AnimalType.RAT, engine.board[Position(7, 3)]?.type)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(6, 0)]?.type)
    }

    @Test
    fun testFreezeSoleRemainingPiece_SkipsTurnAndThawsInsteadOfInstantWin() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        val blueRat = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        val redTiger = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
        engine.board = mapOf(
            Position(6, 6) to blueRat,
            Position(2, 2) to redTiger
        )
        engine.currentTurn = PlayerColor.BLUE

        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(Position(2, 2), engine.frozenPiecePos)

        engine.makeMove(Position(6, 6), Position(5, 6))
        assertNull("Freezing sole remaining piece should skip turn & thaw instead of instant stalemate win", engine.winner)
        assertNull("Ice should thaw after frozen turn skip", engine.frozenPiecePos)
        assertEquals("Turn should advance cleanly back to BLUE", PlayerColor.BLUE, engine.currentTurn)
    }

    @Test
    fun testDangerousMovesRespectsFrenzyAndFreeze() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        val blueElephant = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)
        val redCat = Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
        // Central land bridge: (6,3) -> (5,3) adjacent to Red Cat on land at (4,3)
        engine.board = mapOf(
            Position(6, 3) to blueElephant,
            Position(4, 3) to redCat
        )
        engine.currentTurn = PlayerColor.BLUE
        // Normally Cat cannot capture Elephant on land at (5,3) -> not dangerous
        val normalDanger = engine.calculateDangerousMoves(Position(6, 3), listOf(Position(5, 3)))
        assertFalse(normalDanger.contains(Position(5, 3)))

        // With Red Frenzy active, Red Cat CAN capture Blue Elephant on land at (5,3)
        engine.redFrenzyRemainingTurns = 1
        val frenzyDanger = engine.calculateDangerousMoves(Position(6, 3), listOf(Position(5, 3)))
        assertTrue("Dangerous moves must detect enemy Frenzy threat on land", frenzyDanger.contains(Position(5, 3)))

        // If Red Cat is frozen, it cannot capture on its next turn
        engine.frozenPiecePos = Position(4, 3)
        engine.frozenTurns = 1
        val frozenDanger = engine.calculateDangerousMoves(Position(6, 3), listOf(Position(5, 3)))
        assertFalse("Frozen enemy piece should not mark destination as dangerous next turn", frozenDanger.contains(Position(5, 3)))
    }

    @Test
    fun testPvPSuperpowersAndSoundMuteToggle() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        assertEquals(PlayerColor.BLUE, engine.activeControlPlayer)

        // Move Blue piece to pass turn to Red
        engine.makeMove(Position(6, 6), Position(5, 6))
        assertEquals(PlayerColor.RED, engine.currentTurn)
        assertEquals(PlayerColor.RED, engine.activeControlPlayer)

        // Red can trigger activeControlPlayer skills in PvP
        engine.activateFrenzySkill()
        assertEquals(0, engine.redFrenzySkillCount)
        assertEquals(2, engine.redFrenzyRemainingTurns)
        assertNotNull(engine.skillBannerText)
        assertFalse("PvP skill banner should not say AI", engine.skillBannerText!!.contains("AI"))

        assertFalse(engine.isSoundMuted)
        engine.toggleSoundMute()
        assertTrue(engine.isSoundMuted)
        engine.toggleSoundMute()
        assertFalse(engine.isSoundMuted)
    }

    @Test
    fun testSearchPreservesSimStateAndRunsEndgameDepth3() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        engine.aiDifficulty = AIDifficulty.HARD
        // Endgame board <= 12 pieces triggers depth-3 search (6-ply tactical horizon)
        engine.board = mapOf(
            Position(0, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.RED),
            Position(1, 3) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(3, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
            Position(6, 3) to Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE),
            Position(7, 3) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
            Position(5, 1) to Piece(type = AnimalType.LEOPARD, owner = PlayerColor.BLUE)
        )
        engine.frozenPiecePos = Position(3, 3)
        engine.frozenTurns = 1
        engine.blueFrenzyRemainingTurns = 2

        val candidates = engine.searchOptimalMoveCandidates(PlayerColor.BLUE)
        assertTrue("Endgame depth-3 search must produce valid candidates", candidates.isNotEmpty())
        assertEquals("Search must not mutate engine frozenPiecePos", Position(3, 3), engine.frozenPiecePos)
        assertEquals("Search must not mutate engine frozenTurns", 1, engine.frozenTurns)
        assertEquals("Search must not mutate engine blueFrenzyRemainingTurns", 2, engine.blueFrenzyRemainingTurns)
    }

    @Test
    fun testV19_TrapExitWeakeningAndFrenzyOverride() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        // Blue Leopard stands inside Red Trap (1,3); Red Cat is next to it at (1,2)
        engine.board = mapOf(
            Position(1, 3) to Piece(type = AnimalType.LEOPARD, owner = PlayerColor.BLUE),
            Position(1, 2) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
            Position(8, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
            Position(0, 0) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE
        val trappedMoves = engine.calculateValidMoves(Position(1, 3))
        assertFalse("Animal inside opponent trap must not capture normal piece outward", trappedMoves.contains(Position(1, 2)))
        assertTrue("Trapped piece can still step to open Red Den (0,3)", trappedMoves.contains(Position(0, 3)))

        // With Frenzy active, trapped piece CAN capture outward
        engine.activateFrenzySkill(PlayerColor.BLUE)
        val frenzyTrappedMoves = engine.calculateValidMoves(Position(1, 3))
        assertTrue("Frenzy should override outward trap weakening", frenzyTrappedMoves.contains(Position(1, 2)))
    }

    @Test
    fun testV19_UndoRestoresAll3SkillsAndFrozenGateCapture() {
        val engine = JungleGameEngine()
        engine.isVsAI = true
        // Custom board with Blue Elephant at (8,0), frozen Red Cat sitting on Blue gate (7,3), Red Lion at (0,0)
        engine.board = mapOf(
            Position(8, 0) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE),
            Position(7, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
            Position(0, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.activateFrenzySkill(PlayerColor.BLUE)
        assertEquals(0, engine.blueFrenzySkillCount)
        assertEquals(2, engine.blueFrenzyRemainingTurns)

        // Undo Frenzy immediately on turn 1
        engine.undo()
        assertEquals("Undo must restore Frenzy charge", 1, engine.blueFrenzySkillCount)
        assertEquals("Undo must restore Frenzy turns", 0, engine.blueFrenzyRemainingTurns)

        // Freeze Red Cat on gate (7,3) -> undo Freeze
        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(Position(7, 3), engine.frozenPiecePos)
        engine.undo()
        assertNull("Undo must clear Freeze target", engine.frozenPiecePos)
        assertEquals("Undo must restore Freeze charge", 1, engine.blueFreezeSkillCount)

        // Re-freeze Red Cat on (7,3), then use Shield Recall to stomp gate (7,3) capturing frozen enemy
        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(Position(7, 3), engine.frozenPiecePos)
        engine.activateShieldRecallSkill(PlayerColor.BLUE)
        assertNull("Capturing frozen enemy on gate must clear frozenPiecePos", engine.frozenPiecePos)
        assertEquals(0, engine.frozenTurns)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(7, 3)]?.type)

        // Undo Shield Recall restores captured frozen enemy and frozen state
        engine.undo()
        assertEquals(1, engine.blueShieldSkillCount)
        assertEquals(Position(7, 3), engine.frozenPiecePos)
        assertEquals(AnimalType.CAT, engine.board[Position(7, 3)]?.type)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(8, 0)]?.type)
    }

    @Test
    fun testV19_ThreefoldRepetitionAndAdvantagePercentFix() {
        val engine = JungleGameEngine()
        engine.isVsAI = false
        engine.board = mapOf(
            Position(7, 0) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE),
            Position(1, 6) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE

        // Repeat same cycle 3 full loops so initial 2-piece position reaches 3 occurrences
        repeat(3) {
            engine.makeMove(Position(7, 0), Position(6, 0))
            engine.makeMove(Position(1, 6), Position(2, 6))
            engine.makeMove(Position(6, 0), Position(7, 0))
            engine.makeMove(Position(2, 6), Position(1, 6))
        }
        assertTrue("Repeating exact state 3 times must trigger draw", engine.isDraw)
        assertNull("Draw game must not set winner", engine.winner)
        assertEquals("Draw winAdvantagePercent must be 50", 50, engine.winAdvantagePercent)

        // Advantage fix: when BOTH sides are 1 step from enemy Den, turn-to-move gets priority
        val advEngine = JungleGameEngine()
        advEngine.isVsAI = false
        advEngine.board = mapOf(
            Position(1, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE),
            Position(7, 3) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        )
        advEngine.currentTurn = PlayerColor.BLUE
        advEngine.updateRoundEvaluation()
        assertEquals("Blue to move with mate-in-1 must show 99%", 99, advEngine.winAdvantagePercent)
    }

    @Test
    fun testV19_AITactics_OpenTrapEntry_NoCamping_WaterRatNonPanic() {
        // 1. Open Trap Entry: Hard AI must step into open enemy Trap (7,3) or (8,2) rather than retreating
        val trapEngine = JungleGameEngine()
        trapEngine.isVsAI = false
        trapEngine.aiDifficulty = AIDifficulty.HARD
        trapEngine.board = mapOf(
            Position(7, 2) to Piece(type = AnimalType.LION, owner = PlayerColor.RED),
            Position(0, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(6, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        )
        trapEngine.currentTurn = PlayerColor.RED
        trapEngine.triggerAIMove()
        assertTrue(
            "AI Lion must enter winning trap square (7,3) or (8,2) instead of avoiding trap",
            trapEngine.board[Position(7, 3)]?.owner == PlayerColor.RED ||
                trapEngine.board[Position(8, 2)]?.owner == PlayerColor.RED
        )

        // 2. Water Rat Non-Panic + Free Capture: Red Elephant at (3,0) next to Blue Rat IN RIVER (3,1)
        // takes free Blue Wolf at (2,0) instead of fleeing water Rat (Red Dog at (1,4) guards den lane against race).
        val waterEngine = JungleGameEngine()
        waterEngine.isVsAI = false
        waterEngine.aiDifficulty = AIDifficulty.HARD
        waterEngine.board = mapOf(
            Position(3, 0) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED),
            Position(2, 0) to Piece(type = AnimalType.WOLF, owner = PlayerColor.BLUE),
            Position(3, 1) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
            Position(1, 3) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(8, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        )
        waterEngine.currentTurn = PlayerColor.RED
        waterEngine.triggerAIMove()
        assertEquals(
            "Elephant must capture Wolf at (2,0) instead of panic-fleeing harmless river Rat",
            AnimalType.ELEPHANT,
            waterEngine.board[Position(2, 0)]?.type
        )

        // 3. Skill AI discipline: Do NOT burn Shield/Freeze when 1-move Den win exists, do NOT burn Frenzy for Rat-vs-Elephant
        val skillEngine = JungleGameEngine()
        skillEngine.isVsAI = false
        skillEngine.aiDifficulty = AIDifficulty.HARD
        skillEngine.board = mapOf(
            Position(6, 1) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED),
            Position(6, 2) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE),
            Position(0, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(8, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        )
        skillEngine.currentTurn = PlayerColor.RED
        skillEngine.triggerAIMove()
        assertEquals("AI must NOT waste Frenzy when Rat already eats Elephant naturally", 1, skillEngine.redFrenzySkillCount)
    }

    @Test
    fun testV19_10RoundsHardVsEasyAndHardSelfPlay() {
        var hardWinsVsEasy = 0
        var finishedGames = 0
        var totalRedMoves = 0
        var totalRedTimeNs = 0L

        // Rounds 1..6: Red HARD vs Blue EASY; Rounds 7..10: Red HARD vs Blue MEDIUM/HARD
        for (round in 1..10) {
            val engine = JungleGameEngine()
            engine.isVsAI = false
            val blueDiff = when {
                round <= 6 -> AIDifficulty.EASY
                round <= 8 -> AIDifficulty.MEDIUM
                else -> AIDifficulty.HARD
            }

            var plies = 0
            val maxPlies = 180
            while (engine.winner == null && !engine.isDraw && plies < maxPlies) {
                if (engine.currentTurn == PlayerColor.RED) {
                    engine.aiDifficulty = AIDifficulty.HARD
                    val t0 = System.nanoTime()
                    engine.triggerAIMove()
                    totalRedTimeNs += (System.nanoTime() - t0)
                    totalRedMoves++
                } else {
                    engine.aiDifficulty = blueDiff
                    val cands = engine.searchOptimalMoveCandidates(PlayerColor.BLUE)
                    if (cands.isEmpty()) break
                    val first = cands.first()
                    val pick = when (blueDiff) {
                        AIDifficulty.EASY -> cands.filter { it.score >= first.score - 180 }.random()
                        AIDifficulty.MEDIUM -> cands.take(2).filter { it.score >= first.score - 35 }.randomOrNull() ?: first
                        AIDifficulty.HARD -> if (engine.moveCount < 6) {
                            cands.take(2).filter { it.score >= first.score - 12 }.randomOrNull() ?: first
                        } else first
                    }
                    engine.makeMove(pick.from, pick.to)
                }
                plies++
            }
            if (round <= 6 && engine.winner == PlayerColor.RED) {
                hardWinsVsEasy++
            }
            if (engine.winner != null || engine.isDraw || plies >= maxPlies) {
                finishedGames++
            }
            assertTrue("Round $round progressed smoothly ($plies plies, winner=${engine.winner}, draw=${engine.isDraw})", plies >= 4)
        }

        val avgMs = (totalRedTimeNs / 1_000_000.0) / maxOf(1, totalRedMoves)
        println("Android v1.9.0 10-Round Self-Play: Hard vs Easy = $hardWinsVsEasy/6 wins, Finished = $finishedGames/10, Avg Red move = ${"%.1f".format(avgMs)} ms ($totalRedMoves moves)")
        assertEquals("All 10 self-play rounds must complete cleanly", 10, finishedGames)
        assertTrue("Hard AI must dominate Easy AI (got $hardWinsVsEasy/6 wins)", hardWinsVsEasy >= 5)
        assertTrue("Localization draw/skill strings populated", JungleLanguage.entries.all {
            JungleLanguageManager.shared.setLanguage(it)
            JungleLanguageManager.shared.drawTitle.isNotBlank() &&
                JungleLanguageManager.shared.ruleTrapDesc.isNotBlank() &&
                JungleLanguageManager.shared.ruleDrawDesc.isNotBlank() &&
                JungleLanguageManager.shared.ruleSkillShieldDesc.isNotBlank()
        })
        JungleLanguageManager.shared.setLanguage(JungleLanguage.ZH_HANS)
    }

    // =========================================================================
    // v2.0.0 Play Hub · 38 Levels · Battle Mode (No Undo, 8 Free Bulbs) · Learning
    // =========================================================================

    @Test
    fun testV20_38LevelsConfigAnd8LanguageTitles() {
        val configs = JungleLevelSystem.allConfigs
        assertEquals("Must have exactly 38 levels", 38, configs.size)
        assertEquals(1, configs.first().level)
        assertEquals(38, configs.last().level)
        assertEquals(8, JungleLevelSystem.INITIAL_FREE_HINT_BULBS)

        // Monotonic progression checks (弱 → 强，含对方战力分差)
        val lv1 = JungleLevelSystem.configFor(1)
        val lv10 = JungleLevelSystem.configFor(10)
        val lv25 = JungleLevelSystem.configFor(25)
        val lv38 = JungleLevelSystem.configFor(38)
        assertTrue(lv38.maxDepth > lv25.maxDepth)
        assertTrue(lv25.maxDepth > lv10.maxDepth)
        assertTrue(lv10.maxDepth > lv1.maxDepth)
        assertTrue("Lv.1 must be strictly weaker than player base so beginners can advance", lv1.scoreGap < 0)
        assertTrue("Lv.38 must be strongest", lv38.scoreGap > 0)
        for (i in 0 until configs.size - 1) {
            assertTrue("aiRating must strictly increase from Lv.${configs[i].level} to Lv.${configs[i + 1].level}",
                configs[i].aiRating < configs[i + 1].aiRating)
            assertTrue("scoreGap must strictly increase from Lv.${configs[i].level} to Lv.${configs[i + 1].level}",
                configs[i].scoreGap < configs[i + 1].scoreGap)
        }
        assertFalse("Lv.1 beginner should not use skills", lv1.allowSkillUsage)
        assertTrue("Lv.38 boss uses full skills with 0 noise", lv38.allowSkillUsage && lv38.scoreWindow == 0 && lv38.qDepth == 5)

        // Every level 1..38 has distinct localized titles across all 29 languages
        assertEquals(29, JungleLanguage.entries.size)
        for (lang in JungleLanguage.entries) {
            JungleLanguageManager.shared.setLanguage(lang)
            val titles = (1..38).map { JungleLanguageManager.shared.levelTitle(it) }
            assertTrue("Language $lang must have non-blank level titles", titles.all { it.isNotBlank() })
            assertEquals("Language $lang must have 38 unique rank names", 38, titles.toSet().size)
            assertTrue(JungleLanguageManager.shared.battleModeTitle.isNotBlank())
            assertTrue(JungleLanguageManager.shared.learningModeTitle.isNotBlank())
            assertTrue(JungleLanguageManager.shared.ruleBattleModeDesc.isNotBlank())
            assertTrue(JungleLanguageManager.shared.levelOrderSubtitle(JungleLevelSystem.PLAYER_BASE_RATING).isNotBlank())
            assertTrue(JungleLanguageManager.shared.levelPowerShortBadge(lv1.aiRating, lv1.scoreGap).isNotBlank())
            assertTrue(JungleLanguageManager.shared.battlePowerDeltaBadge(lv38.aiRating, lv38.scoreGap).isNotBlank())
            assertTrue(JungleLanguageManager.shared.closeBtn.isNotBlank())
            assertTrue(JungleLanguageManager.shared.backToGameCloseBtn.isNotBlank())
            if (lang == JungleLanguage.ZH_HANS) {
                assertEquals("我知道了，回到首页", JungleLanguageManager.shared.closeBtn)
                assertEquals("我知道了，回到游戏", JungleLanguageManager.shared.backToGameCloseBtn)
            }
        }
        JungleLanguageManager.shared.setLanguage(JungleLanguage.ZH_HANS)
    }

    @Test
    fun testV20_PlayHubBattleNoUndoAnd8FreeHintBulbs() {
        val engine = JungleGameEngine()
        engine.resetBattleProgressForTesting()

        assertEquals(GameScreen.PLAY_HUB, engine.activeScreen)
        assertEquals(1, engine.maxUnlockedLevel)
        assertEquals(8, engine.freeHintBulbsRemaining)

        // Enter Battle Mode Lv.1
        engine.enterBattleMode(level = 1, vsAI = true)
        assertEquals(GameScreen.BATTLE, engine.activeScreen)
        assertTrue(engine.isBattleMode)
        assertEquals(1, engine.currentBattleLevel)
        assertNull("Battle Mode must start with no auto optimalAdvice", engine.optimalAdvice)
        assertTrue("Battle Mode must hide threatenedPieces spoilers", engine.threatenedPieces.isEmpty())

        // Selecting a piece must not show dangerousMoves spoiler in Battle Mode
        engine.handleTileTap(Position(6, 0)) // Blue Elephant
        assertTrue(engine.validMoves.isNotEmpty())
        assertTrue("Battle Mode must not spoil dangerousMoves", engine.dangerousMoves.isEmpty())

        // Execute manual move on Blue's side (switch to 2P Battle or advance Blue move cleanly)
        engine.isVsAI = false
        val eleFrom = Position(6, 0)
        val eleTo = Position(5, 0)
        engine.makeMove(eleFrom, eleTo)
        assertEquals(1, engine.history.size)
        assertNull(engine.board[eleFrom])
        assertEquals(AnimalType.ELEPHANT, engine.board[eleTo]?.type)

        // Try Undo in Battle Mode -> MUST BE COMPLETELY BLOCKED!
        engine.undo()
        assertEquals("Undo MUST do nothing in Battle Mode", 1, engine.history.size)
        assertEquals("Piece must remain moved after blocked Undo", AnimalType.ELEPHANT, engine.board[eleTo]?.type)

        // Spend 1 free hint bulb on Red's turn
        val beforeBulbs = engine.freeHintBulbsRemaining
        assertEquals(8, beforeBulbs)
        engine.useBattleHintBulb()
        assertEquals("Using bulb must decrement 8 -> 7", 7, engine.freeHintBulbsRemaining)
        assertTrue(engine.battleHintUnlockedThisTurn)
        assertNotNull("Bulb unlock must reveal optimalAdvice for this turn", engine.optimalAdvice)

        // Tapping bulb again on SAME turn must NOT consume a second bulb
        engine.useBattleHintBulb()
        assertEquals("Re-tapping bulb on same turn must not double charge", 7, engine.freeHintBulbsRemaining)

        // Execute the unlocked hinted move -> hint clears afterwards
        engine.executeBestAdvice()
        assertFalse(engine.battleHintUnlockedThisTurn)
        assertNull("Hint must clear after move", engine.optimalAdvice)
        assertEquals(7, engine.freeHintBulbsRemaining)

        // Without bulb, executeBestAdvice must do nothing in Battle Mode
        val movesBeforeBlockedExec = engine.history.size
        engine.executeBestAdvice()
        assertEquals(movesBeforeBlockedExec, engine.history.size)

        // Consume remaining 7 bulbs across alternating moves down to 0
        repeat(7) {
            engine.useBattleHintBulb()
            assertTrue(engine.battleHintUnlockedThisTurn)
            engine.executeBestAdvice()
        }
        assertEquals("All 8 free hint bulbs should now be exhausted", 0, engine.freeHintBulbsRemaining)

        // Attempt 9th hint -> blocked!
        engine.useBattleHintBulb()
        assertEquals(0, engine.freeHintBulbsRemaining)
        assertFalse(engine.battleHintUnlockedThisTurn)
        assertTrue(engine.battleHintBlockedNotice)
        assertNull(engine.optimalAdvice)
    }

    @Test
    fun testV20_BattleLevelUnlockAndLearningModePreserved() {
        val engine = JungleGameEngine()
        engine.resetBattleProgressForTesting()
        engine.enterBattleMode(level = 1, vsAI = true)
        engine.isVsAI = true

        // Place Blue Rat adjacent to Red Den (0,3) -> win Lv.1 cleanly
        engine.board = mapOf(
            Position(1, 3) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
            Position(2, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(1, 3), Position(0, 3))

        assertEquals(PlayerColor.BLUE, engine.winner)
        assertEquals("Winning Lv.1 must unlock Lv.2", 2, engine.maxUnlockedLevel)
        assertEquals(1, engine.clearedLevelCount)
        assertNotNull(engine.battleLevelUpMessage)

        // Test Learning Mode keeps classic features intact and defaults to EASY
        engine.enterLearningMode()
        assertEquals(GameScreen.LEARNING, engine.activeScreen)
        assertFalse(engine.isBattleMode)
        assertEquals("Entering Learning Mode must default to EASY (轻松入门)", AIDifficulty.EASY, engine.aiDifficulty)
        engine.isVsAI = false
        engine.makeMove(Position(6, 0), Position(5, 0))
        assertEquals(1, engine.history.size)
        engine.computePlayerOptimalMove()
        assertNotNull("Learning Mode must compute optimalAdvice freely", engine.optimalAdvice)
        engine.undo()
        assertEquals("Learning Mode MUST keep Undo working!", 0, engine.history.size)
        assertEquals(AnimalType.ELEPHANT, engine.board[Position(6, 0)]?.type)

        // Verify Lv.1 vs Lv.38 Battle AI plays 10 full rounds cleanly (Lv.38 beats Lv.1 decisively)
        var bossWins = 0
        var battleGamesCompleted = 0
        for (round in 1..10) {
            val g = JungleGameEngine()
            g.enterLearningMode() // configure dual-AI sim loop using real LevelSearchConfig levels
            g.isVsAI = false
            var plies = 0
            while (g.winner == null && !g.isDraw && plies < 140) {
                val isRed = g.currentTurn == PlayerColor.RED
                val cfg = JungleLevelSystem.configFor(if (isRed) 38 else 1)
                val cands = FastSearchEngine.searchRoot(
                    boardMap = g.board,
                    playerSide = g.currentTurn,
                    state = SimState(g.frozenPiecePos, g.frozenTurns, g.blueFrenzyRemainingTurns, g.redFrenzyRemainingTurns),
                    difficulty = AIDifficulty.HARD,
                    repetitionHashes = emptyList(),
                    isPlayerHint = false,
                    levelConfig = cfg
                )
                if (cands.isEmpty()) break
                val first = cands.first()
                val chosen = if (cfg.scoreWindow > 0 && first.score < 850_000) {
                    val band = cands.filter { it.score >= first.score - cfg.scoreWindow }
                    band.randomOrNull() ?: first
                } else first
                g.makeMove(Position(chosen.fromSq / 7, chosen.fromSq % 7), Position(chosen.toSq / 7, chosen.toSq % 7))
                plies++
            }
            if (g.winner == PlayerColor.RED) bossWins++
            if (g.winner != null || g.isDraw || plies >= 140) battleGamesCompleted++
        }
        println("Android v2.0.0 10-Round Battle Level Gaunlet (Lv.38 vs Lv.1): Boss Wins = $bossWins/10, Completed = $battleGamesCompleted/10")
        assertEquals(10, battleGamesCompleted)
        assertTrue("Lv.38 Final Boss must crush Lv.1 Novice ($bossWins/10)", bossWins >= 8)
    }

    @Test
    fun test10x_BattleWeakToStrong_And_SmartLearningMode() {
        // 1) 10局真实对抗：学习模式入门(EASY) 对阵 对战模式第1关(Lv.1 战力500/分差-700)
        // 验证：第1关确实足够友好易上手，且学习模式即使是入门难度也不会乱送子太傻
        var learningEasyWinsVsLv1 = 0
        var finished = 0
        val lv1Cfg = JungleLevelSystem.configFor(1)
        for (round in 1..10) {
            val g = JungleGameEngine()
            g.enterLearningMode()
            g.isVsAI = false
            var plies = 0
            while (g.winner == null && !g.isDraw && plies < 140) {
                if (g.currentTurn == PlayerColor.BLUE) {
                    val cands = FastSearchEngine.searchRoot(
                        boardMap = g.board,
                        playerSide = PlayerColor.BLUE,
                        state = SimState(g.frozenPiecePos, g.frozenTurns, g.blueFrenzyRemainingTurns, g.redFrenzyRemainingTurns),
                        difficulty = AIDifficulty.EASY,
                        repetitionHashes = emptyList(),
                        isPlayerHint = false,
                        levelConfig = null
                    )
                    if (cands.isEmpty()) break
                    val best = cands.first()
                    g.makeMove(Position(best.fromSq / 7, best.fromSq % 7), Position(best.toSq / 7, best.toSq % 7))
                } else {
                    val cands = FastSearchEngine.searchRoot(
                        boardMap = g.board,
                        playerSide = PlayerColor.RED,
                        state = SimState(g.frozenPiecePos, g.frozenTurns, g.blueFrenzyRemainingTurns, g.redFrenzyRemainingTurns),
                        difficulty = AIDifficulty.HARD,
                        repetitionHashes = emptyList(),
                        isPlayerHint = false,
                        levelConfig = lv1Cfg
                    )
                    if (cands.isEmpty()) break
                    val first = cands.first()
                    val chosen = if (first.score < 850_000 && cands.size > 1 && (0..99).random() < lv1Cfg.blunderPercent) {
                        val band = cands.filter { it.score >= first.score - lv1Cfg.scoreWindow }
                        val softer = if (band.size > 1) band.drop(1) else band
                        softer.randomOrNull() ?: first
                    } else first
                    g.makeMove(Position(chosen.fromSq / 7, chosen.fromSq % 7), Position(chosen.toSq / 7, chosen.toSq % 7))
                }
                plies++
            }
            if (g.winner == PlayerColor.BLUE) learningEasyWinsVsLv1++
            if (g.winner != null || g.isDraw || plies >= 140) finished++
        }
        println("Android 10-Round Learning(EASY) vs Battle(Lv.1): Blue Wins = $learningEasyWinsVsLv1/10, Finished = $finished/10")
        assertEquals(10, finished)
        assertTrue("Lv.1 must be genuinely beatable (Learning EASY won $learningEasyWinsVsLv1/10)", learningEasyWinsVsLv1 >= 7)

        // 2) 学习模式 10 组战术智商校验（绝不犯傻 + 不乱交冰冻 + 各难度与军师提示精准）
        for (trial in 1..10) {
            val g = JungleGameEngine()
            g.enterLearningMode()
            g.isVsAI = false
            g.aiDifficulty = when (trial % 3) {
                0 -> AIDifficulty.HARD
                1 -> AIDifficulty.MEDIUM
                else -> AIDifficulty.EASY
            }
            when (trial % 5) {
                1 -> {
                    // 必胜一步入红穴
                    g.board = mapOf(
                        Position(1, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE),
                        Position(3, 6) to Piece(type = AnimalType.LION, owner = PlayerColor.RED),
                        Position(8, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
                    )
                    g.currentTurn = PlayerColor.BLUE
                    g.computePlayerOptimalMove()
                    assertEquals("Trial $trial advisor must find Den win", Position(0, 3), g.optimalAdvice?.to)
                }
                2 -> {
                    // 鼠捉象机会（陆地）
                    g.board = mapOf(
                        Position(5, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
                        Position(4, 0) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED),
                        Position(0, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
                        Position(8, 6) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE)
                    )
                    g.currentTurn = PlayerColor.BLUE
                    g.computePlayerOptimalMove()
                    assertEquals("Trial $trial advisor must eat Elephant with Rat", Position(4, 0), g.optimalAdvice?.to)
                }
                3 -> {
                    // 敌兽临门，学习模式AI绝不放着不救
                    g.board = mapOf(
                        Position(7, 3) to Piece(type = AnimalType.TIGER, owner = PlayerColor.RED),
                        Position(7, 2) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
                        Position(1, 0) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
                    )
                    g.currentTurn = PlayerColor.BLUE
                    g.computePlayerOptimalMove()
                    assertEquals("Trial $trial must eliminate Den invader immediately", Position(7, 3), g.optimalAdvice?.to)
                }
                4 -> {
                    // 远端毫无威胁时蓝方开越级，红方学习AI不应白白交掉唯一冰冻
                    g.activateFrenzySkill(PlayerColor.BLUE)
                    g.currentTurn = PlayerColor.RED
                    g.evaluateAndTriggerAISkills()
                    assertEquals("Trial $trial AI must save Freeze when Frenzy poses no immediate threat", 1, g.redFreezeSkillCount)
                }
                else -> {
                    // 跳河奇袭捉敌狗
                    g.board = mapOf(
                        Position(6, 1) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
                        Position(2, 1) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
                        Position(0, 6) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
                    )
                    g.currentTurn = PlayerColor.BLUE
                    g.computePlayerOptimalMove()
                    assertEquals("Trial $trial Lion must leap across empty river to capture Dog", Position(2, 1), g.optimalAdvice?.to)
                }
            }
        }
    }

    @Test
    fun testBattleCaptureCoins_PerCaptureAndAccumulatedAcrossRounds() {
        val engine = JungleGameEngine()
        engine.resetBattleProgressForTesting()
        assertEquals(0, engine.totalCoins)
        assertEquals(0, engine.battleRoundCoins)

        // Round 1: Battle vs AI -> non-capture adds 0, Blue capture adds +1 each, Red capture adds 0
        engine.enterBattleMode(level = 1, vsAI = true)
        engine.board = mapOf(
            Position(5, 0) to Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE),
            Position(4, 0) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
            Position(3, 2) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED),
            Position(4, 2) to Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE),
            Position(7, 3) to Piece(type = AnimalType.WOLF, owner = PlayerColor.RED),
            Position(8, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE)
        )
        engine.currentTurn = PlayerColor.BLUE

        // Blue non-capture move -> 0 coins
        engine.makeMove(Position(8, 0), Position(7, 0))
        assertEquals(0, engine.battleRoundCoins)
        assertEquals(0, engine.totalCoins)

        // Red AI captures Blue Dog -> player gets 0 coins
        engine.currentTurn = PlayerColor.RED
        engine.makeMove(Position(3, 2), Position(4, 2))
        assertEquals(0, engine.battleRoundCoins)
        assertEquals(0, engine.totalCoins)

        // Blue captures Red Cat -> +1 coin
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(5, 0), Position(4, 0))
        assertEquals(1, engine.battleRoundCoins)
        assertEquals(1, engine.totalCoins)

        // Blue activates Shield Teleport capturing Red Wolf on Blue Den gate (7,3) -> +1 coin
        engine.currentTurn = PlayerColor.BLUE
        engine.isThinking = false
        engine.blueShieldSkillCount = 1
        engine.activateShieldRecallSkill(PlayerColor.BLUE, preferredDefender = Position(7, 0))
        assertEquals(2, engine.battleRoundCoins)
        assertEquals(2, engine.totalCoins)

        // Round 2: Restart / Next round resets battleRoundCoins to 0 while totalCoins keeps accumulating
        engine.resetGame()
        assertEquals(0, engine.battleRoundCoins)
        assertEquals(2, engine.totalCoins)

        engine.board = mapOf(
            Position(5, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
            Position(4, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(0, 6) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(5, 0), Position(4, 0))
        assertEquals(1, engine.battleRoundCoins)
        assertEquals(3, engine.totalCoins)

        // Learning mode captures must NOT alter Battle coins
        engine.enterLearningMode()
        engine.board = mapOf(
            Position(5, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
            Position(4, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.RED),
            Position(0, 6) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(5, 0), Position(4, 0))
        assertEquals(3, engine.totalCoins)

        // All 7 languages provide localized coin UI strings
        for (lang in JungleLanguage.entries) {
            JungleLanguageManager.shared.setLanguage(lang)
            assertTrue(JungleLanguageManager.shared.battleCoinsBarText(3, 1, 2).contains("3"))
            assertTrue(JungleLanguageManager.shared.victoryCoinsSummary(1, 3, 5, 2).contains("5"))
            assertTrue(JungleLanguageManager.shared.coinsDialogTitle.isNotBlank())
            assertTrue(JungleLanguageManager.shared.boardThemeName("moonlightGrove").isNotBlank())
        }
        JungleLanguageManager.shared.setLanguage(JungleLanguage.ZH_HANS)
    }

    @Test
    fun testCoinsEngagementSystem_BountiesStreaksVictoryChestAndWorkshop() {
        val engine = JungleGameEngine()
        engine.resetBattleProgressForTesting()
        engine.enterBattleMode(level = 1, vsAI = true)

        // 1. Tiered Bounties + Rat-eats-Elephant Crit (+5) + Capture Popup Event
        engine.board = mapOf(
            Position(5, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE),
            Position(4, 0) to Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED),
            Position(5, 3) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
            Position(4, 3) to Piece(type = AnimalType.TIGER, owner = PlayerColor.RED),
            Position(1, 3) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
            Position(0, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED),
            Position(8, 0) to Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(5, 0), Position(4, 0)) // Rat eats Elephant -> +5 Crit!
        assertEquals(5, engine.battleRoundCoins)
        assertEquals(5, engine.totalCoins)
        assertTrue(engine.lastCoinPopup?.isCrit == true)
        assertEquals(5, engine.lastCoinPopup?.amount)
        assertEquals(Position(4, 0), engine.lastCoinPopup?.position)

        // Lion eats Tiger -> +2
        engine.currentTurn = PlayerColor.BLUE
        engine.isThinking = false
        engine.makeMove(Position(5, 3), Position(4, 3))
        assertEquals(7, engine.battleRoundCoins)
        assertEquals(7, engine.totalCoins)
        assertFalse(engine.lastCoinPopup?.isCrit == true)

        // 2. Victory Chest + Win Streak Progression (win 1: x1 +5 chest; win 2: x1.5 +8 chest -> 2x capture)
        engine.currentTurn = PlayerColor.BLUE
        engine.isThinking = false
        engine.makeMove(Position(1, 3), Position(0, 3)) // Blue enters Red Den -> Victory!
        assertEquals(1, engine.battleWinStreak)
        assertEquals(5, engine.lastVictoryChestBonus)
        assertEquals(12, engine.totalCoins)
        assertEquals(12, engine.lifetimeCoins)

        // Win 2 (Lv.2): streak becomes 2 -> x1.5 chest (+8)
        engine.enterBattleMode(level = 2, vsAI = true)
        engine.board = mapOf(
            Position(1, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE),
            Position(0, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED),
            Position(8, 6) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(1, 3), Position(0, 3))
        assertEquals(2, engine.battleWinStreak)
        assertEquals(8, engine.lastVictoryChestBonus)
        assertEquals(20, engine.totalCoins)

        // Streak x1.5 capture multiplier active at start of next match
        engine.enterBattleMode(level = 3, vsAI = true)
        engine.board = mapOf(
            Position(5, 0) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
            Position(4, 0) to Piece(type = AnimalType.TIGER, owner = PlayerColor.RED),
            Position(7, 3) to Piece(type = AnimalType.CAT, owner = PlayerColor.RED),
            Position(8, 6) to Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
        )
        engine.currentTurn = PlayerColor.BLUE
        engine.makeMove(Position(5, 0), Position(4, 0)) // base 2 * 1.5 = +3
        assertEquals(23, engine.totalCoins)

        // 3. Defeat resets winStreak to 0, NEVER deducts any coins & never goes negative!
        engine.currentTurn = PlayerColor.RED
        engine.isThinking = false
        engine.makeMove(Position(7, 3), Position(8, 3)) // Red enters Blue Den -> Blue loses
        assertEquals(0, engine.battleWinStreak)
        assertEquals(23, engine.totalCoins)

        // 4. Workshop Redemption: Buy Bulb (6c), Buy Skill Pack (15c -> refused if insufficient/full, accepted if eligible), Buy Board Theme (30c)
        engine.enterBattleMode(level = 1, vsAI = true)
        assertTrue(engine.redeemHintBulbWithCoins()) // 23 - 6 = 17, bulbs 8 -> 9
        assertEquals(17, engine.totalCoins)
        assertEquals(23, engine.lifetimeCoins) // lifetimeCoins preserved!
        assertEquals(9, engine.freeHintBulbsRemaining)
        assertTrue(engine.redeemHintBulbWithCoins()) // 17 - 6 = 11, bulbs 9 -> 10
        assertEquals(11, engine.totalCoins)
        assertEquals(10, engine.freeHintBulbsRemaining)

        // Battle mode starts with 0 free skill charges
        assertEquals(0, engine.blueShieldSkillCount)
        assertEquals(0, engine.blueFrenzySkillCount)
        assertEquals(0, engine.blueFreezeSkillCount)
        assertFalse(engine.redeemShieldSkillWithCoins()) // Only 11 < 15 -> blocked cleanly without negative balance!
        assertFalse(engine.redeemFrenzySkillWithCoins())
        assertFalse(engine.redeemFreezeSkillWithCoins())
        assertEquals(11, engine.totalCoins)

        // Earn coins -> redeem Shield (15c), Frenzy (15c), and Freeze (15c) individually
        repeat(7) {
            engine.enterBattleMode(level = 1, vsAI = true)
            engine.board = mapOf(
                Position(1, 3) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
                Position(0, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
            )
            engine.currentTurn = PlayerColor.BLUE
            engine.makeMove(Position(1, 3), Position(0, 3))
        }
        assertTrue(engine.totalCoins >= 46)

        engine.enterBattleMode(level = 1, vsAI = true)
        val beforeShieldCoins = engine.totalCoins
        assertTrue(engine.redeemShieldSkillWithCoins())
        assertEquals(beforeShieldCoins - 15, engine.totalCoins)
        assertEquals(1, engine.battleShieldSkillStock)
        assertEquals(1, engine.blueShieldSkillCount)
        assertEquals(0, engine.battleFrenzySkillStock)
        assertEquals(0, engine.battleFreezeSkillStock)

        val beforeFrenzyCoins = engine.totalCoins
        assertTrue(engine.redeemFrenzySkillWithCoins())
        assertEquals(beforeFrenzyCoins - 15, engine.totalCoins)
        assertEquals(1, engine.battleFrenzySkillStock)
        assertEquals(1, engine.blueFrenzySkillCount)

        val beforeFreezeCoins = engine.totalCoins
        assertTrue(engine.redeemFreezeSkillWithCoins())
        assertEquals(beforeFreezeCoins - 15, engine.totalCoins)
        assertEquals(1, engine.battleFreezeSkillStock)
        assertEquals(1, engine.blueFreezeSkillCount)
        assertTrue("Total coins must never go negative", engine.totalCoins >= 0)

        // Using a skill in Battle mode consumes 1 stock; Learning mode keeps 1 free skill each
        engine.resetGame()
        assertEquals(1, engine.blueFreezeSkillCount)
        engine.activateFreezeSkill(PlayerColor.BLUE)
        assertEquals(0, engine.blueFreezeSkillCount)
        assertEquals(0, engine.battleFreezeSkillStock)

        engine.enterLearningMode()
        assertEquals(1, engine.blueShieldSkillCount)
        assertEquals(1, engine.blueFrenzySkillCount)
        assertEquals(1, engine.blueFreezeSkillCount)

        engine.enterBattleMode(level = 1, vsAI = true)
        assertEquals(0, engine.blueFreezeSkillCount)
        assertFalse(engine.selectOrUnlockBoardTheme(JungleBoardTheme.MOONLIGHT_GROVE))
        assertEquals(JungleBoardTheme.EMERALD_FOREST, engine.activeBoardTheme)

        // Win enough chests to unlock Moonlight Grove (30c) and verify free equip toggle back & forth
        repeat(6) {
            engine.enterBattleMode(level = 1, vsAI = true)
            engine.board = mapOf(
                Position(1, 3) to Piece(type = AnimalType.LION, owner = PlayerColor.BLUE),
                Position(0, 0) to Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
            )
            engine.currentTurn = PlayerColor.BLUE
            engine.makeMove(Position(1, 3), Position(0, 3))
        }
        assertTrue(engine.totalCoins >= 30)
        val coinsBeforeUnlock = engine.totalCoins
        assertTrue(engine.selectOrUnlockBoardTheme(JungleBoardTheme.MOONLIGHT_GROVE))
        assertEquals(coinsBeforeUnlock - 30, engine.totalCoins)
        assertEquals(JungleBoardTheme.MOONLIGHT_GROVE, engine.activeBoardTheme)
        assertTrue(engine.unlockedBoardThemes.contains(JungleBoardTheme.MOONLIGHT_GROVE))
        // Switching themes costs 0 once unlocked
        assertTrue(engine.selectOrUnlockBoardTheme(JungleBoardTheme.EMERALD_FOREST))
        assertEquals(coinsBeforeUnlock - 30, engine.totalCoins)
        assertEquals(JungleBoardTheme.EMERALD_FOREST, engine.activeBoardTheme)
    }

    @Test
    fun testPlayHubVerticalLayout_NoCoerceInCrashOnCompactScreens() {
        // Normal phone screen keeps 2/5 stage and 4/5 dock positioning unchanged
        val normal = computePlayHubVerticalLayout(totalH = 2400, topBarH = 140, stageH = 800, dockH = 200)
        assertEquals(560, normal.stageY)
        assertEquals(1820, normal.dockY)

        // Extreme compact, split-screen, large-font, and zero-height cases must never throw IllegalArgumentException
        val cases = listOf(
            listOf(0, 0, 0, 0),
            listOf(0, 200, 500, 180),
            listOf(100, 180, 400, 160),
            listOf(300, 200, 500, 180),
            listOf(320, 160, 240, 160),
            listOf(400, 250, 300, 200),
            listOf(-10, -5, 100, 100)
        )
        for ((totalH, topBarH, stageH, dockH) in cases) {
            val result = computePlayHubVerticalLayout(totalH, topBarH, stageH, dockH)
            assertTrue("dockY must be >= 0 for $totalH/$topBarH/$stageH/$dockH", result.dockY >= 0)
            assertTrue("stageY must be >= 0 for $totalH/$topBarH/$stageH/$dockH", result.stageY >= 0)
        }
    }
}
