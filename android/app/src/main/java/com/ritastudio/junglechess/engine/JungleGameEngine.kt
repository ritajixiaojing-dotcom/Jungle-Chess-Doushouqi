package com.ritastudio.junglechess.engine

import android.content.Context
import androidx.compose.runtime.*
import com.ritastudio.junglechess.localization.JungleLanguageManager
import com.ritastudio.junglechess.model.*
import com.ritastudio.junglechess.sound.JungleSoundManager
import kotlinx.coroutines.*
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private object JungleZobrist {
    private val table = LongArray(1152).also { arr ->
        var seed = 0x5EEDCAFEBABE1337L
        for (i in arr.indices) {
            seed += -0x61c8864680b583ebL // 0x9E3779B97F4A7C15L
            var z = seed
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EBL
            arr[i] = z xor (z ushr 31)
        }
    }

    fun computeHash(board: Map<Position, Piece>, player: PlayerColor, state: SimState): Long {
        var h = 0L
        for ((pos, piece) in board) {
            val sq = pos.row * 7 + pos.col
            val ownerIdx = if (piece.owner == PlayerColor.BLUE) 0 else 1
            val typeIdx = piece.type.rank - 1
            val idx = (sq * 16) + (ownerIdx * 8) + typeIdx
            h = h xor table[idx]
        }
        if (player == PlayerColor.RED) h = h xor table[1008]
        val f = state.frozenPos
        if (f != null) {
            h = h xor table[1009 + (f.row * 7 + f.col)]
        }
        h = h xor table[1072 + state.blueFrenzyTurns.coerceIn(0, 2)]
        h = h xor table[1076 + state.redFrenzyTurns.coerceIn(0, 2)]
        h = h xor table[1080 + state.frozenTurns.coerceIn(0, 2)]
        return h
    }
}

class JungleGameEngine(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {
    var board by mutableStateOf<Map<Position, Piece>>(emptyMap())
    var currentTurn by mutableStateOf(PlayerColor.BLUE)
    var selectedPos by mutableStateOf<Position?>(null)
    var validMoves by mutableStateOf<List<Position>>(emptyList())
    var dangerousMoves by mutableStateOf<Set<Position>>(emptySet())
    var threatenedPieces by mutableStateOf<Set<Position>>(emptySet())
    var winner by mutableStateOf<PlayerColor?>(null)
    var isDraw by mutableStateOf(false)
    var winReason by mutableStateOf<WinReason?>(null)
    var lastMoveFrom by mutableStateOf<Position?>(null)
    var lastMoveTo by mutableStateOf<Position?>(null)

    var optimalAdvice by mutableStateOf<OptimalMoveAdvice?>(null)
    var winAdvantagePercent by mutableStateOf(50)
    var currentDoctrine by mutableStateOf(StrategicDoctrine.LION_BLITZ)

    var blueShieldSkillCount by mutableStateOf(1)
    var redShieldSkillCount by mutableStateOf(1)
    var blueFrenzySkillCount by mutableStateOf(1)
    var redFrenzySkillCount by mutableStateOf(1)
    var blueFreezeSkillCount by mutableStateOf(1)
    var redFreezeSkillCount by mutableStateOf(1)
    var blueFrenzyRemainingTurns by mutableStateOf(0)
    var redFrenzyRemainingTurns by mutableStateOf(0)
    var frozenPiecePos by mutableStateOf<Position?>(null)
    var frozenTurns by mutableStateOf(0)
    var skillBannerText by mutableStateOf<String?>(null)

    var inspectPiece by mutableStateOf<Piece?>(null)
    var isVsAI by mutableStateOf(true)
    var aiDifficulty by mutableStateOf(AIDifficulty.EASY)
    var isThinking by mutableStateOf(false)
    var isSoundMuted by mutableStateOf(JungleSoundManager.getOrNull()?.isMuted ?: false)
    val history = mutableStateListOf<MoveRecord>()
    var lastOpponentMove by mutableStateOf<MoveRecord?>(null)
    private var gameEpoch = 0
    private var aiJob: Job? = null
    private var adviceJob: Job? = null
    private val positionHashHistory = mutableListOf<Long>()
    private var nonProgressPlies = 0

    // ── v2.0 Play Hub · 38 关 · 对战模式 / 学习模式分流状态 ─────────────────
    private var progressStore = JungleProgressStore(context = null)
    private var contextAttached = false

    var activeScreen by mutableStateOf(GameScreen.PLAY_HUB)
    var playMode by mutableStateOf(GamePlayMode.LEARNING)
    var currentBattleLevel by mutableStateOf(progressStore.selectedLevel)
    var maxUnlockedLevel by mutableStateOf(progressStore.maxUnlockedLevel)
    var clearedLevelCount by mutableStateOf(progressStore.clearedLevelCount)
    var freeHintBulbsRemaining by mutableStateOf(progressStore.freeHintBulbs)
    var battleWins by mutableStateOf(progressStore.battleWins)
    var totalCoins by mutableStateOf(progressStore.totalCoins)
    var lifetimeCoins by mutableStateOf(progressStore.lifetimeCoins)
    var battleRoundCoins by mutableStateOf(0)
    var battleWinStreak by mutableStateOf(progressStore.battleWinStreak)
    var lastVictoryChestBonus by mutableStateOf(0)
    var lastCoinPopup by mutableStateOf<CoinPopupEvent?>(null)
    var activeBoardTheme by mutableStateOf(progressStore.activeBoardTheme)
    var unlockedBoardThemes by mutableStateOf(progressStore.unlockedBoardThemes)
    var battleShieldSkillStock by mutableStateOf(progressStore.battleShieldSkills)
    var battleFrenzySkillStock by mutableStateOf(progressStore.battleFrenzySkills)
    var battleFreezeSkillStock by mutableStateOf(progressStore.battleFreezeSkills)
    var battleHintUnlockedThisTurn by mutableStateOf(false)
    var battleHintBlockedNotice by mutableStateOf(false)
    var battleLevelUpMessage by mutableStateOf<String?>(null)

    val isBattleMode: Boolean
        get() = playMode == GamePlayMode.BATTLE

    val currentLevelConfig: LevelSearchConfig?
        get() = if (isBattleMode && isVsAI) JungleLevelSystem.configFor(currentBattleLevel) else null

    fun attachContext(context: Context) {
        if (contextAttached) return
        contextAttached = true
        progressStore = JungleProgressStore(context)
        maxUnlockedLevel = progressStore.maxUnlockedLevel
        currentBattleLevel = progressStore.selectedLevel
        clearedLevelCount = progressStore.clearedLevelCount
        freeHintBulbsRemaining = progressStore.freeHintBulbs
        battleWins = progressStore.battleWins
        totalCoins = progressStore.totalCoins
        lifetimeCoins = progressStore.lifetimeCoins
        battleWinStreak = progressStore.battleWinStreak
        activeBoardTheme = progressStore.activeBoardTheme
        unlockedBoardThemes = progressStore.unlockedBoardThemes
        battleShieldSkillStock = progressStore.battleShieldSkills
        battleFrenzySkillStock = progressStore.battleFrenzySkills
        battleFreezeSkillStock = progressStore.battleFreezeSkills
    }

    fun selectBattleLevel(level: Int) {
        val allowed = level.coerceIn(JungleLevelSystem.MIN_LEVEL, maxUnlockedLevel)
        currentBattleLevel = allowed
        progressStore.selectedLevel = allowed
    }

    fun enterBattleMode(level: Int = currentBattleLevel, vsAI: Boolean = true) {
        val allowed = level.coerceIn(JungleLevelSystem.MIN_LEVEL, maxUnlockedLevel)
        currentBattleLevel = allowed
        progressStore.selectedLevel = allowed
        playMode = GamePlayMode.BATTLE
        isVsAI = vsAI
        aiDifficulty = AIDifficulty.HARD
        activeScreen = GameScreen.BATTLE
        resetGame()
    }

    fun enterLearningMode() {
        playMode = GamePlayMode.LEARNING
        isVsAI = true
        aiDifficulty = AIDifficulty.EASY
        activeScreen = GameScreen.LEARNING
        resetGame()
    }

    fun returnToPlayHub() {
        cancelBackgroundWork()
        isThinking = false
        currentBattleLevel = progressStore.selectedLevel
        battleRoundCoins = 0
        lastVictoryChestBonus = 0
        lastCoinPopup = null
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        optimalAdvice = null
        activeScreen = GameScreen.PLAY_HUB
    }

    fun startNextBattleLevel() {
        if (currentBattleLevel < JungleLevelSystem.MAX_LEVEL) {
            val next = (currentBattleLevel + 1).coerceAtMost(maxUnlockedLevel)
            enterBattleMode(level = next, vsAI = true)
        } else {
            resetGame()
        }
    }

    fun resetBattleProgressForTesting() {
        progressStore.resetAllForTesting()
        maxUnlockedLevel = progressStore.maxUnlockedLevel
        currentBattleLevel = progressStore.selectedLevel
        clearedLevelCount = progressStore.clearedLevelCount
        freeHintBulbsRemaining = progressStore.freeHintBulbs
        battleWins = progressStore.battleWins
        totalCoins = progressStore.totalCoins
        lifetimeCoins = progressStore.lifetimeCoins
        battleWinStreak = progressStore.battleWinStreak
        activeBoardTheme = progressStore.activeBoardTheme
        unlockedBoardThemes = progressStore.unlockedBoardThemes
        battleShieldSkillStock = progressStore.battleShieldSkills
        battleFrenzySkillStock = progressStore.battleFrenzySkills
        battleFreezeSkillStock = progressStore.battleFreezeSkills
        battleRoundCoins = 0
        lastVictoryChestBonus = 0
        lastCoinPopup = null
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        battleLevelUpMessage = null
    }

    fun useBattleHintBulb(synchronous: Boolean = false) {
        if (!isBattleMode || winner != null || isDraw || isThinking) return
        if (isVsAI && currentTurn != PlayerColor.BLUE) return

        // 本回合已解锁过灯泡提示时，不再重复扣费
        if (battleHintUnlockedThisTurn) {
            if (optimalAdvice == null) {
                computePlayerOptimalMove()
            }
            autoSelectRecommendedPiece()
            return
        }

        if (freeHintBulbsRemaining <= 0) {
            selectedPos = null
            validMoves = emptyList()
            dangerousMoves = emptySet()
            battleHintBlockedNotice = true
            return
        }

        val nextBulbs = freeHintBulbsRemaining - 1
        freeHintBulbsRemaining = nextBulbs
        progressStore.freeHintBulbs = nextBulbs
        battleHintUnlockedThisTurn = true
        battleHintBlockedNotice = false
        JungleSoundManager.getOrNull()?.playSelect()

        if (!synchronous && hasAndroidMainLooper()) {
            computePlayerOptimalMoveAsync()
        } else {
            computePlayerOptimalMove()
            autoSelectRecommendedPiece()
        }
    }

    private fun handleWinDetected(victor: PlayerColor, reason: WinReason) {
        winner = victor
        winReason = reason
        winAdvantagePercent = if (victor == PlayerColor.BLUE) 100 else 0
        isThinking = false
        battleHintUnlockedThisTurn = false
        optimalAdvice = null
        JungleSoundManager.getOrNull()?.playWin()

        if (isBattleMode && isVsAI && victor == PlayerColor.BLUE) {
            recordBattleVictory()
        } else if (isBattleMode && isVsAI && victor == PlayerColor.RED) {
            // 败局只归零连胜倍率，绝不倒扣已有金币
            battleWinStreak = 0
            progressStore.battleWinStreak = 0
            lastVictoryChestBonus = 0
        }
    }

    private fun grantEarnedCoins(earned: Int) {
        if (earned <= 0) return
        battleRoundCoins += earned
        val nextTotal = (totalCoins + earned).coerceAtLeast(0)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        val nextLifetime = (lifetimeCoins + earned).coerceAtLeast(nextTotal)
        lifetimeCoins = nextLifetime
        progressStore.lifetimeCoins = nextLifetime
    }

    /** 阶梯赏金 + 鼠吃象暴击 + 连胜倍率 + 棋盘飘字事件（仅对战模式玩家吃子增加，永不为负） */
    private var coinPopupCounter = 0L

    private fun awardCaptureCoinIfEligible(
        capturedPiece: Piece?,
        attacker: AnimalType,
        mover: PlayerColor,
        at: Position
    ) {
        if (!isBattleMode || capturedPiece == null || capturedPiece.owner == mover) return
        if (isVsAI && mover != PlayerColor.BLUE) return
        val (baseCoins, isCrit) = JungleLevelSystem.baseCaptureReward(attacker.rank, capturedPiece.type.rank)
        val earned = JungleLevelSystem.applyStreakMultiplier(baseCoins, battleWinStreak)
        grantEarnedCoins(earned)
        coinPopupCounter++
        lastCoinPopup = CoinPopupEvent(
            id = coinPopupCounter,
            position = at,
            amount = earned,
            isCrit = isCrit
        )
    }

    /** 金币兑换 +1 提示灯泡 */
    fun redeemHintBulbWithCoins(): Boolean {
        val cost = JungleLevelSystem.BULB_REDEEM_COST
        if (totalCoins < cost || freeHintBulbsRemaining >= JungleLevelSystem.MAX_HINT_BULBS_CAP) return false
        val nextTotal = (totalCoins - cost).coerceAtLeast(0)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        val nextBulbs = (freeHintBulbsRemaining + 1).coerceAtMost(JungleLevelSystem.MAX_HINT_BULBS_CAP)
        freeHintBulbsRemaining = nextBulbs
        progressStore.freeHintBulbs = nextBulbs
        battleHintBlockedNotice = false
        JungleSoundManager.getOrNull()?.playSelect()
        return true
    }

    private fun redeemSingleBattleSkill(currentStock: Int, updateStock: (Int) -> Unit): Boolean {
        val cost = JungleLevelSystem.SINGLE_SKILL_REDEEM_COST
        if (totalCoins < cost || currentStock >= JungleLevelSystem.MAX_SKILL_STOCK_CAP) return false
        val nextTotal = (totalCoins - cost).coerceAtLeast(0)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        updateStock(currentStock + 1)
        JungleSoundManager.getOrNull()?.playWin()
        return true
    }

    /** 金币兑换 1 次「神兽天降守穴」（15 金币） */
    fun redeemShieldSkillWithCoins(): Boolean =
        redeemSingleBattleSkill(battleShieldSkillStock) { nextCount ->
            battleShieldSkillStock = nextCount
            progressStore.battleShieldSkills = nextCount
            if (isBattleMode) {
                blueShieldSkillCount = nextCount
            }
        }

    /** 金币兑换 1 次「妙手越级」（15 金币） */
    fun redeemFrenzySkillWithCoins(): Boolean =
        redeemSingleBattleSkill(battleFrenzySkillStock) { nextCount ->
            battleFrenzySkillStock = nextCount
            progressStore.battleFrenzySkills = nextCount
            if (isBattleMode) {
                blueFrenzySkillCount = nextCount
            }
        }

    /** 金币兑换 1 次「寒冰禁锢」（15 金币） */
    fun redeemFreezeSkillWithCoins(): Boolean =
        redeemSingleBattleSkill(battleFreezeSkillStock) { nextCount ->
            battleFreezeSkillStock = nextCount
            progressStore.battleFreezeSkills = nextCount
            if (isBattleMode) {
                blueFreezeSkillCount = nextCount
            }
        }

    /** 切换已解锁棋盘皮肤或花费金币永久解锁新皮肤 */
    fun selectOrUnlockBoardTheme(theme: JungleBoardTheme): Boolean {
        if (unlockedBoardThemes.contains(theme)) {
            activeBoardTheme = theme
            progressStore.activeBoardTheme = theme
            JungleSoundManager.getOrNull()?.playSelect()
            return true
        }
        val cost = theme.unlockCost
        if (totalCoins < cost) return false
        val nextTotal = (totalCoins - cost).coerceAtLeast(0)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        val nextUnlocked = unlockedBoardThemes + theme
        unlockedBoardThemes = nextUnlocked
        progressStore.unlockedBoardThemes = nextUnlocked
        activeBoardTheme = theme
        progressStore.activeBoardTheme = theme
        JungleSoundManager.getOrNull()?.playWin()
        return true
    }

    private fun recordBattleVictory() {
        battleWins += 1
        progressStore.battleWins = battleWins
        val nextStreak = battleWinStreak + 1
        battleWinStreak = nextStreak
        progressStore.battleWinStreak = nextStreak
        val chestBonus = JungleLevelSystem.victoryChestReward(currentBattleLevel, nextStreak)
        lastVictoryChestBonus = chestBonus
        grantEarnedCoins(chestBonus)

        if (currentBattleLevel > clearedLevelCount) {
            clearedLevelCount = currentBattleLevel
            progressStore.clearedLevelCount = clearedLevelCount
        }
        if (currentBattleLevel >= maxUnlockedLevel && maxUnlockedLevel < JungleLevelSystem.MAX_LEVEL) {
            val unlocked = maxUnlockedLevel + 1
            maxUnlockedLevel = unlocked
            progressStore.maxUnlockedLevel = unlocked
            progressStore.selectedLevel = unlocked
            battleLevelUpMessage = JungleLanguageManager.shared.levelUnlockedToast(unlocked)
        } else if (currentBattleLevel == JungleLevelSystem.MAX_LEVEL) {
            battleLevelUpMessage = JungleLanguageManager.shared.all38ClearedToast
        }
    }

    fun cancelBackgroundWork() {
        gameEpoch++
        aiJob?.cancel()
        aiJob = null
        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
    }

    private fun hasAndroidMainLooper(): Boolean {
        return try {
            android.os.Looper.getMainLooper() != null
        } catch (_: Throwable) {
            false
        }
    }

    val activeControlPlayer: PlayerColor
        get() = if (isVsAI) PlayerColor.BLUE else currentTurn

    val moveCount: Int
        get() = history.count { !it.isSkillAction }

    private val currentSimState: SimState
        get() = SimState(
            frozenPos = frozenPiecePos,
            frozenTurns = frozenTurns,
            blueFrenzyTurns = blueFrenzyRemainingTurns,
            redFrenzyTurns = redFrenzyRemainingTurns
        )

    init {
        resetGame()
    }

    fun toggleSoundMute() {
        val next = !isSoundMuted
        isSoundMuted = next
        JungleSoundManager.getOrNull()?.setMuted(next)
        if (!next) {
            JungleSoundManager.getOrNull()?.playSelect()
        }
    }

    fun getTileType(pos: Position): TileType = getTileTypeAt(pos)

    fun resetGame() {
        cancelBackgroundWork()
        isThinking = false
        val newBoard = mutableMapOf<Position, Piece>()
        history.clear()
        positionHashHistory.clear()
        nonProgressPlies = 0
        lastMoveFrom = null
        lastMoveTo = null
        lastOpponentMove = null
        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        winner = null
        isDraw = false
        winReason = null
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        battleLevelUpMessage = null
        battleRoundCoins = 0
        lastVictoryChestBonus = 0
        lastCoinPopup = null
        currentTurn = PlayerColor.BLUE

        if (isBattleMode) {
            blueShieldSkillCount = battleShieldSkillStock
            blueFrenzySkillCount = battleFrenzySkillStock
            blueFreezeSkillCount = battleFreezeSkillStock
            redShieldSkillCount = if (isVsAI) 1 else 0
            redFrenzySkillCount = if (isVsAI) 1 else 0
            redFreezeSkillCount = if (isVsAI) 1 else 0
        } else {
            blueShieldSkillCount = 1
            redShieldSkillCount = 1
            blueFrenzySkillCount = 1
            redFrenzySkillCount = 1
            blueFreezeSkillCount = 1
            redFreezeSkillCount = 1
        }
        blueFrenzyRemainingTurns = 0
        redFrenzyRemainingTurns = 0
        frozenPiecePos = null
        frozenTurns = 0
        skillBannerText = null

        currentDoctrine = StrategicDoctrine.entries.random()

        // 红方初始 (Red)
        newBoard[Position(0, 0)] = Piece(type = AnimalType.LION, owner = PlayerColor.RED)
        newBoard[Position(0, 6)] = Piece(type = AnimalType.TIGER, owner = PlayerColor.RED)
        newBoard[Position(1, 1)] = Piece(type = AnimalType.DOG, owner = PlayerColor.RED)
        newBoard[Position(1, 5)] = Piece(type = AnimalType.CAT, owner = PlayerColor.RED)
        newBoard[Position(2, 0)] = Piece(type = AnimalType.RAT, owner = PlayerColor.RED)
        newBoard[Position(2, 2)] = Piece(type = AnimalType.LEOPARD, owner = PlayerColor.RED)
        newBoard[Position(2, 4)] = Piece(type = AnimalType.WOLF, owner = PlayerColor.RED)
        newBoard[Position(2, 6)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.RED)

        // 蓝方初始 (Blue)
        newBoard[Position(8, 6)] = Piece(type = AnimalType.LION, owner = PlayerColor.BLUE)
        newBoard[Position(8, 0)] = Piece(type = AnimalType.TIGER, owner = PlayerColor.BLUE)
        newBoard[Position(7, 5)] = Piece(type = AnimalType.DOG, owner = PlayerColor.BLUE)
        newBoard[Position(7, 1)] = Piece(type = AnimalType.CAT, owner = PlayerColor.BLUE)
        newBoard[Position(6, 6)] = Piece(type = AnimalType.RAT, owner = PlayerColor.BLUE)
        newBoard[Position(6, 4)] = Piece(type = AnimalType.LEOPARD, owner = PlayerColor.BLUE)
        newBoard[Position(6, 2)] = Piece(type = AnimalType.WOLF, owner = PlayerColor.BLUE)
        newBoard[Position(6, 0)] = Piece(type = AnimalType.ELEPHANT, owner = PlayerColor.BLUE)

        board = newBoard
        positionHashHistory.add(JungleZobrist.computeHash(newBoard, currentTurn, currentSimState))
        updateRoundEvaluation()
    }

    private fun makeSkillSnapshotRecord(from: Position, to: Position, piece: Piece, existing: Piece?): MoveRecord {
        return MoveRecord(
            from = from, to = to, movedPiece = piece,
            capturedPiece = existing,
            isSkillAction = true,
            blueShieldCount = blueShieldSkillCount,
            redShieldCount = redShieldSkillCount,
            blueFrenzyCount = blueFrenzySkillCount,
            redFrenzyCount = redFrenzySkillCount,
            blueFreezeCount = blueFreezeSkillCount,
            redFreezeCount = redFreezeSkillCount,
            blueFrenzyTurns = blueFrenzyRemainingTurns,
            redFrenzyTurns = redFrenzyRemainingTurns,
            frozenPos = frozenPiecePos,
            frozenTurnsCount = frozenTurns,
            bannerText = skillBannerText,
            previousTurn = currentTurn,
            previousLastMoveFrom = lastMoveFrom,
            previousLastMoveTo = lastMoveTo,
            previousMoveCount = history.size,
            previousNonProgressPlies = nonProgressPlies
        )
    }

    fun activateFrenzySkill(player: PlayerColor = activeControlPlayer) {
        if (winner != null || isDraw || isThinking) return
        if (currentTurn != player) return

        val lang = JungleLanguageManager.shared
        if (player == PlayerColor.BLUE) {
            if (blueFrenzySkillCount <= 0) return
            val anchor = board.entries.firstOrNull { it.value.owner == PlayerColor.BLUE }
            if (anchor != null) {
                history.add(makeSkillSnapshotRecord(anchor.key, anchor.key, anchor.value, null))
            }
            blueFrenzySkillCount -= 1
            if (isBattleMode) {
                battleFrenzySkillStock = blueFrenzySkillCount.coerceAtLeast(0)
                progressStore.battleFrenzySkills = battleFrenzySkillStock
            }
            blueFrenzyRemainingTurns = 2
            skillBannerText = if (isVsAI) lang.frenzyBannerText else lang.pvpFrenzyBannerText(lang.playerName(PlayerColor.BLUE))
        } else {
            if (redFrenzySkillCount <= 0) return
            val anchor = board.entries.firstOrNull { it.value.owner == PlayerColor.RED }
            if (anchor != null) {
                history.add(makeSkillSnapshotRecord(anchor.key, anchor.key, anchor.value, null))
            }
            redFrenzySkillCount -= 1
            redFrenzyRemainingTurns = 2
            skillBannerText = if (isVsAI) lang.aiFrenzyBannerText else lang.pvpFrenzyBannerText(lang.playerName(PlayerColor.RED))
        }
        selectedPos?.let { sel ->
            validMoves = calculateValidMoves(sel)
            dangerousMoves = if (!isBattleMode) calculateDangerousMoves(sel, validMoves) else emptySet()
        }
        JungleSoundManager.getOrNull()?.playJump()
        updateRoundEvaluation()
    }

    fun activateShieldRecallSkill(player: PlayerColor = activeControlPlayer, preferredDefender: Position? = null) {
        if (winner != null || isDraw || isThinking) return
        if (currentTurn != player) return

        val hasCharge = if (player == PlayerColor.BLUE) blueShieldSkillCount > 0 else redShieldSkillCount > 0
        if (!hasCharge) return

        val targetGate = if (player == PlayerColor.BLUE) Position(7, 3) else Position(1, 3)
        val enemyDen = if (player == PlayerColor.BLUE) Position(0, 3) else Position(8, 3)
        var bestPiecePos: Position? = null
        var bestPiece: Piece? = null

        val prefPiece = if (preferredDefender != null) board[preferredDefender] else null
        if (preferredDefender != null && prefPiece != null && prefPiece.owner == player && preferredDefender != targetGate) {
            bestPiecePos = preferredDefender
            bestPiece = prefPiece
        } else {
            var bestScore = Int.MIN_VALUE
            for ((pos, p) in board) {
                if (p.owner != player || pos == targetGate) continue
                val distToEnemyDen = abs(pos.row - enemyDen.row) + abs(pos.col - enemyDen.col)
                var score = p.type.pieceValue * 10
                if (distToEnemyDen <= 2) score -= 25000
                val distToGate = abs(pos.row - targetGate.row) + abs(pos.col - targetGate.col)
                if (distToGate <= 1) score -= 2500
                if (score > bestScore) {
                    bestScore = score
                    bestPiecePos = pos
                    bestPiece = p
                }
            }
        }

        if (bestPiecePos == null || bestPiece == null) return

        val existing = board[targetGate]
        // Save existing even on friendly swap so undo restores both pieces without data loss.
        val record = makeSkillSnapshotRecord(from = bestPiecePos, to = targetGate, piece = bestPiece, existing = existing)
        history.add(record)
        if (player == PlayerColor.BLUE) {
            blueShieldSkillCount -= 1
            if (isBattleMode) {
                battleShieldSkillStock = blueShieldSkillCount.coerceAtLeast(0)
                progressStore.battleShieldSkills = battleShieldSkillStock
            }
        } else {
            redShieldSkillCount -= 1
        }

        val newBoard = board.toMutableMap()
        if (existing != null && existing.owner == player) {
            newBoard[bestPiecePos] = existing
            newBoard[targetGate] = bestPiece
            if (bestPiecePos == frozenPiecePos) frozenPiecePos = targetGate
            else if (targetGate == frozenPiecePos) frozenPiecePos = bestPiecePos
        } else {
            newBoard.remove(bestPiecePos)
            newBoard[targetGate] = bestPiece
            if (bestPiecePos == frozenPiecePos) {
                frozenPiecePos = targetGate
            } else if (targetGate == frozenPiecePos) {
                frozenPiecePos = null
                frozenTurns = 0
            }
            board = newBoard
            awardCaptureCoinIfEligible(existing, bestPiece.type, player, targetGate)
            if (existing != null && checkWin(afterMoveTo = targetGate, by = player)) {
                gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        selectedPos = null
                validMoves = emptyList()
                dangerousMoves = emptySet()
                handleWinDetected(player, WinReason.ALL_CAPTURED)
                return
            }
        }
        board = newBoard

        if (selectedPos == bestPiecePos || selectedPos == targetGate) {
            selectedPos = null
            validMoves = emptyList()
            dangerousMoves = emptySet()
        } else {
            selectedPos?.let { sel ->
                validMoves = calculateValidMoves(sel)
                dangerousMoves = calculateDangerousMoves(sel, validMoves)
            }
        }

        val lang = JungleLanguageManager.shared
        val name = lang.animalName(bestPiece.type)
        skillBannerText = if (player == PlayerColor.BLUE) {
            if (isVsAI) lang.shieldBannerText(pieceName = name) else lang.pvpShieldBannerText(lang.playerName(PlayerColor.BLUE), name)
        } else {
            if (isVsAI) lang.aiShieldBannerText(pieceName = name) else lang.pvpShieldBannerText(lang.playerName(PlayerColor.RED), name)
        }
        JungleSoundManager.getOrNull()?.playJump()
        updateRoundEvaluation()
    }

    fun activateFreezeSkill(player: PlayerColor = activeControlPlayer) {
        if (winner != null || isDraw || isThinking) return
        if (currentTurn != player) return

        val hasCharge = if (player == PlayerColor.BLUE) blueFreezeSkillCount > 0 else redFreezeSkillCount > 0
        if (!hasCharge) return

        val opponent = player.opponent
        val defendedDen = if (player == PlayerColor.BLUE) Position(8, 3) else Position(0, 3)
        val oppFrenzy = if (opponent == PlayerColor.BLUE) blueFrenzyRemainingTurns else redFrenzyRemainingTurns
        val simState = currentSimState
        var targetPos: Position? = null
        var highestScore = Int.MIN_VALUE

        for ((pos, p) in board) {
            if (p.owner == opponent && pos != frozenPiecePos) {
                val moves = calculateValidMovesOnBoard(board, pos, simState)
                val movableBonus = if (moves.isEmpty()) 0 else 500
                val distToDen = abs(pos.row - defendedDen.row) + abs(pos.col - defendedDen.col)
                var score = p.type.pieceValue - (distToDen * 150) + movableBonus
                if (moves.contains(defendedDen)) score += 6000
                else if (distToDen <= 2) score += 1800
                if (oppFrenzy > 0 && moves.isNotEmpty()) score += 900
                if (score > highestScore) {
                    highestScore = score
                    targetPos = pos
                }
            }
        }

        val freezeTarget = targetPos ?: return
        val targetPiece = board[freezeTarget] ?: return
        history.add(makeSkillSnapshotRecord(freezeTarget, freezeTarget, targetPiece, null))
        val lang = JungleLanguageManager.shared
        val name = lang.animalName(targetPiece.type)
        if (player == PlayerColor.BLUE) {
            blueFreezeSkillCount -= 1
            if (isBattleMode) {
                battleFreezeSkillStock = blueFreezeSkillCount.coerceAtLeast(0)
                progressStore.battleFreezeSkills = battleFreezeSkillStock
            }
            skillBannerText = if (isVsAI) lang.freezeBannerText(pieceName = name) else lang.pvpFreezeBannerText(lang.playerName(PlayerColor.BLUE), name)
        } else {
            redFreezeSkillCount -= 1
            skillBannerText = if (isVsAI) lang.aiFreezeBannerText(pieceName = name) else lang.pvpFreezeBannerText(lang.playerName(PlayerColor.RED), name)
        }
        frozenPiecePos = freezeTarget
        frozenTurns = 1
        selectedPos?.let { sel ->
            validMoves = calculateValidMoves(sel)
            dangerousMoves = if (!isBattleMode) calculateDangerousMoves(sel, validMoves) else emptySet()
        }
        JungleSoundManager.getOrNull()?.playWin()
        updateRoundEvaluation()
    }

    fun handleTileTap(pos: Position) {
        if (winner != null || isDraw || isThinking) return
        if (isVsAI && currentTurn != PlayerColor.BLUE) return

        val clickedPiece = board[pos]

        val selected = selectedPos
        if (selected != null && validMoves.contains(pos)) {
            makeMove(from = selected, to = pos)
            return
        }

        if (clickedPiece != null && clickedPiece.owner == currentTurn) {
            if (pos == frozenPiecePos) {
                JungleSoundManager.getOrNull()?.playSelect()
                return
            }
            battleHintBlockedNotice = false
            selectedPos = pos
            inspectPiece = clickedPiece
            validMoves = calculateValidMoves(pos)
            dangerousMoves = if (!isBattleMode) calculateDangerousMoves(pos, validMoves) else emptySet()
            JungleSoundManager.getOrNull()?.playSelect()
            return
        }

        if (clickedPiece != null) {
            inspectPiece = clickedPiece
            selectedPos = null
            validMoves = emptyList()
            dangerousMoves = emptySet()
            return
        }

        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
    }

    fun makeMove(from: Position, to: Position, preserveSkillBanner: Boolean = false) {
        if (winner != null || isDraw) return
        val movingPiece = board[from] ?: return
        val capturedPiece = board[to]

        val record = MoveRecord(
            from = from, to = to, movedPiece = movingPiece, capturedPiece = capturedPiece,
            isSkillAction = false,
            blueShieldCount = blueShieldSkillCount,
            redShieldCount = redShieldSkillCount,
            blueFrenzyCount = blueFrenzySkillCount,
            redFrenzyCount = redFrenzySkillCount,
            blueFreezeCount = blueFreezeSkillCount,
            redFreezeCount = redFreezeSkillCount,
            blueFrenzyTurns = blueFrenzyRemainingTurns,
            redFrenzyTurns = redFrenzyRemainingTurns,
            frozenPos = frozenPiecePos,
            frozenTurnsCount = frozenTurns,
            bannerText = skillBannerText,
            previousTurn = currentTurn,
            previousLastMoveFrom = lastMoveFrom,
            previousLastMoveTo = lastMoveTo,
            previousMoveCount = history.size,
            previousNonProgressPlies = nonProgressPlies
        )
        history.add(record)
        lastMoveFrom = from
        lastMoveTo = to
        if (movingPiece.owner == PlayerColor.RED || !isVsAI) {
            lastOpponentMove = record
        } else {
            lastOpponentMove = null
        }

        val newBoard = board.toMutableMap()
        newBoard.remove(from)
        newBoard[to] = movingPiece
        board = newBoard
        nonProgressPlies = if (capturedPiece != null) 0 else nonProgressPlies + 1
        awardCaptureCoinIfEligible(capturedPiece, movingPiece.type, movingPiece.owner, to)

        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        optimalAdvice = null
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false

        val isJump = (movingPiece.type == AnimalType.LION || movingPiece.type == AnimalType.TIGER) &&
                (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)

        if (isJump) {
            JungleSoundManager.getOrNull()?.playJump()
        } else if (capturedPiece != null) {
            JungleSoundManager.getOrNull()?.playCapture()
        } else {
            JungleSoundManager.getOrNull()?.playMove()
        }

        val nextState = advanceSimState(
            state = currentSimState,
            afterMoveFrom = from,
            to = to,
            mover = movingPiece.owner,
            boardAfterMove = board
        )
        blueFrenzyRemainingTurns = nextState.blueFrenzyTurns
        redFrenzyRemainingTurns = nextState.redFrenzyTurns
        frozenPiecePos = nextState.frozenPos
        frozenTurns = nextState.frozenTurns

        if (!preserveSkillBanner && blueFrenzyRemainingTurns == 0 && redFrenzyRemainingTurns == 0 && frozenPiecePos == null) {
            skillBannerText = null
        }

        if (checkWin(afterMoveTo = to, by = movingPiece.owner)) {
            val destTile = getTileTypeAt(to)
            val reason = if (destTile is TileType.Den && destTile.owner != movingPiece.owner) {
                WinReason.DEN_ENTRY
            } else {
                WinReason.ALL_CAPTURED
            }
            handleWinDetected(movingPiece.owner, reason)
            return
        }

        currentTurn = currentTurn.opponent
        if (!hasLegalMoves(currentTurn)) {
            if (frozenPiecePos != null && hasLegalMoves(currentTurn, ignoreFreeze = true)) {
                val skippedPlayer = currentTurn
                val skippedName = JungleLanguageManager.shared.playerName(skippedPlayer)
                frozenPiecePos = null
                frozenTurns = 0
                if (skippedPlayer == PlayerColor.BLUE && blueFrenzyRemainingTurns > 0) blueFrenzyRemainingTurns--
                else if (skippedPlayer == PlayerColor.RED && redFrenzyRemainingTurns > 0) redFrenzyRemainingTurns--
                skillBannerText = JungleLanguageManager.shared.freezeThawedSkipBanner(skippedName)
                currentTurn = skippedPlayer.opponent
            } else {
                handleWinDetected(currentTurn.opponent, WinReason.STALEMATE)
                return
            }
        }

        val stateHash = JungleZobrist.computeHash(newBoard, currentTurn, currentSimState)
        positionHashHistory.add(stateHash)
        val repCount = positionHashHistory.count { it == stateHash }
        if (repCount >= 3 || nonProgressPlies >= 120) {
            isDraw = true
            winReason = null
            winAdvantagePercent = 50
            optimalAdvice = null
            isThinking = false
            return
        }

        updateRoundEvaluation()

        if (isVsAI && currentTurn == PlayerColor.RED) {
            scheduleAIMove()
        }
    }

    private fun scheduleAIMove() {
        aiJob?.cancel()
        isThinking = true
        optimalAdvice = null
        gameEpoch++
        val epoch = gameEpoch
        try {
            aiJob = scope.launch {
                try {
                    delay(180)
                    if (gameEpoch != epoch || !isVsAI || currentTurn != PlayerColor.RED || winner != null || isDraw || !isThinking) {
                        return@launch
                    }
                    val bannerBefore = skillBannerText
                    evaluateAndTriggerAISkills()
                    val usedSkillBanner = (skillBannerText != null && skillBannerText != bannerBefore)
                    if (winner != null || isDraw || currentTurn != PlayerColor.RED) {
                        isThinking = false
                        return@launch
                    }

                    val boardSnap = board.toMap()
                    val stateSnap = currentSimState
                    val historySnap = history.toList()
                    val doctrineSnap = currentDoctrine
                    val diffSnap = aiDifficulty
                    val levelCfgSnap = currentLevelConfig
                    val repSnap = positionHashHistory.toList()

                    val rawCandidates = withContext(Dispatchers.Default) {
                        searchRawCandidates(
                            boardState = boardSnap,
                            playerSide = PlayerColor.RED,
                            state = stateSnap,
                            history = historySnap,
                            doctrine = doctrineSnap,
                            difficulty = diffSnap,
                            repetitionHashes = repSnap,
                            isPlayerHint = false,
                            shouldCancel = { !coroutineContext.isActive || gameEpoch != epoch },
                            levelConfig = levelCfgSnap
                        )
                    }

                    if (gameEpoch == epoch && isVsAI && currentTurn == PlayerColor.RED && winner == null && !isDraw && isThinking) {
                        isThinking = false
                        commitAIChoice(rawCandidates, preserveSkillBanner = usedSkillBanner)
                    }
                } finally {
                    if (gameEpoch == epoch) {
                        isThinking = false
                    }
                }
            }
        } catch (_: IllegalStateException) {
            isThinking = false
        }
    }

    fun hasLegalMoves(player: PlayerColor, ignoreFreeze: Boolean = false): Boolean {
        val state = if (ignoreFreeze) currentSimState.copy(frozenPos = null, frozenTurns = 0) else currentSimState
        for ((pos, piece) in board) {
            if (piece.owner == player) {
                if (calculateValidMovesOnBoard(board, pos, state).isNotEmpty()) return true
            }
        }
        return false
    }

    fun undo() {
        // 对战模式彻底禁用悔棋
        if (isBattleMode) return
        if (history.isEmpty() || winner != null || isDraw) return
        cancelBackgroundWork()
        isThinking = false
        JungleSoundManager.getOrNull()?.playUndo()

        val newBoard = board.toMutableMap()
        var undoneOnce = false
        while (history.isNotEmpty()) {
            val last = history.removeAt(history.size - 1)
            if (last.from != last.to) {
                newBoard[last.from] = last.movedPiece
                if (last.capturedPiece != null) {
                    newBoard[last.to] = last.capturedPiece
                } else {
                    newBoard.remove(last.to)
                }
            } else {
                newBoard[last.from] = last.movedPiece
            }
            if (!last.isSkillAction && positionHashHistory.size > 1) {
                positionHashHistory.removeAt(positionHashHistory.size - 1)
            }
            nonProgressPlies = last.previousNonProgressPlies
            lastMoveFrom = last.previousLastMoveFrom
            lastMoveTo = last.previousLastMoveTo
            currentTurn = last.previousTurn

            blueShieldSkillCount = last.blueShieldCount
            redShieldSkillCount = last.redShieldCount
            blueFrenzySkillCount = last.blueFrenzyCount
            redFrenzySkillCount = last.redFrenzyCount
            blueFreezeSkillCount = last.blueFreezeCount
            redFreezeSkillCount = last.redFreezeCount
            blueFrenzyRemainingTurns = last.blueFrenzyTurns
            redFrenzyRemainingTurns = last.redFrenzyTurns
            frozenPiecePos = last.frozenPos
            frozenTurns = last.frozenTurnsCount
            skillBannerText = last.bannerText
            undoneOnce = true

            // In vsAI mode, keep popping until Blue's turn is cleanly restored (prevents Red-turn deadlock after skills).
            if (!isVsAI || currentTurn == PlayerColor.BLUE) {
                break
            }
        }
        if (isVsAI && currentTurn != PlayerColor.BLUE && undoneOnce) {
            currentTurn = PlayerColor.BLUE
        }
        board = newBoard

        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        lastOpponentMove = history.lastOrNull { !it.isSkillAction && it.movedPiece.owner != currentTurn }
        updateRoundEvaluation()
    }

    fun executeBestAdvice() {
        if (winner != null || isDraw || isThinking) return
        if (currentTurn != PlayerColor.BLUE && isVsAI) return
        if (isBattleMode && !battleHintUnlockedThisTurn) return
        val advice = optimalAdvice
        if (advice != null) {
            makeMove(from = advice.from, to = advice.to)
        } else if (!isBattleMode) {
            computePlayerOptimalMove()
            val newAdv = optimalAdvice
            if (newAdv != null) {
                makeMove(from = newAdv.from, to = newAdv.to)
            }
        }
    }

    fun autoSelectRecommendedPiece() {
        if (winner != null || isDraw || isThinking) return
        if (currentTurn != PlayerColor.BLUE && isVsAI) return
        val advice = optimalAdvice
        if (advice != null) {
            selectedPos = advice.from
            inspectPiece = advice.piece
            validMoves = calculateValidMoves(advice.from)
            dangerousMoves = if (!isBattleMode) calculateDangerousMoves(advice.from, validMoves) else emptySet()
        }
    }

    fun updateRoundEvaluation() {
        if (winner == PlayerColor.BLUE) {
            winAdvantagePercent = 100
            optimalAdvice = null
            threatenedPieces = emptySet()
            return
        }
        if (winner == PlayerColor.RED) {
            winAdvantagePercent = 0
            optimalAdvice = null
            threatenedPieces = emptySet()
            return
        }
        if (isDraw) {
            winAdvantagePercent = 50
            optimalAdvice = null
            threatenedPieces = emptySet()
            return
        }

        val playerTarget = if (isVsAI) PlayerColor.BLUE else currentTurn
        scanThreatenedPieces(playerTarget)

        var blueDistToDen = 99
        var redDistToDen = 99
        for ((pos, piece) in board) {
            if (piece.owner == PlayerColor.BLUE) {
                val dist = abs(pos.row - 0) + abs(pos.col - 3)
                blueDistToDen = min(blueDistToDen, dist)
            } else {
                val dist = abs(pos.row - 8) + abs(pos.col - 3)
                redDistToDen = min(redDistToDen, dist)
            }
        }
        if (currentTurn == PlayerColor.BLUE && blueDistToDen <= 1) {
            winAdvantagePercent = 99
        } else if (currentTurn == PlayerColor.RED && redDistToDen <= 1) {
            winAdvantagePercent = 1
        } else {
            val boardScore = evaluateBoardScore(board, PlayerColor.BLUE, currentSimState, currentDoctrine, moveCount)
            var percent = (100.0 / (1.0 + exp(-boardScore.toDouble() / 4800.0))).roundToInt()
            if (blueDistToDen <= 3) percent = max(percent, 85)
            if (blueDistToDen <= 1) percent = max(percent, 96)
            if (redDistToDen <= 2) percent = min(percent, 25)
            if (redDistToDen <= 1 && !(currentTurn == PlayerColor.BLUE && blueDistToDen <= 1)) {
                percent = min(percent, 10)
            }
            winAdvantagePercent = max(5, min(99, percent))
        }

        if (isBattleMode) {
            if (!battleHintUnlockedThisTurn) {
                adviceJob?.cancel()
                adviceJob = null
                optimalAdvice = null
            }
            threatenedPieces = emptySet()
            return
        }

        if (isVsAI && currentTurn == PlayerColor.RED) {
            adviceJob?.cancel()
            adviceJob = null
            optimalAdvice = null
            return
        }
        if (hasAndroidMainLooper()) {
            computePlayerOptimalMoveAsync()
        } else {
            optimalAdvice = null
        }
    }

    private fun scanThreatenedPieces(player: PlayerColor) {
        if (isBattleMode) {
            threatenedPieces = emptySet()
            return
        }
        val threatened = mutableSetOf<Position>()
        val opponent = player.opponent
        val state = currentSimState
        for ((oppPos, oppPiece) in board) {
            if (oppPiece.owner == opponent) {
                val oppMoves = calculateValidMovesOnBoard(board, oppPos, state)
                for (targetPos in oppMoves) {
                    val targetPiece = board[targetPos]
                    if (targetPiece != null && targetPiece.owner == player) {
                        threatened.add(targetPos)
                    }
                }
            }
        }
        threatenedPieces = threatened
    }

    fun evaluateBoardScore(customBoard: Map<Position, Piece>, forPlayer: PlayerColor): Int {
        return evaluateBoardScore(customBoard, forPlayer, currentSimState, currentDoctrine, moveCount)
    }

    data class SimMove(
        val from: Position,
        val to: Position,
        val piece: Piece,
        val captured: Piece?,
        val isWin: Boolean = false
    )

    private enum class AdviceKind {
        WIN, COUNTER_KILL, BLOCK_GATE, FALL_BACK,
        RAT_SWIM_EVADE, RAT_FLEE, PIECE_RETREAT,
        HUNT_RIVER_RAT, UNDERWATER_PURSUIT,
        PROTECT_ELEPHANT, ELEPHANT_ESCAPE, FLANK_RAT,
        PROFITABLE_TRADE, BAD_TRADE, FREE_CAPTURE,
        ASSAULT_DEN, APPROACH_DEN, RECOMMENDED
    }

    private data class RawMoveCandidate(
        val from: Position,
        val to: Position,
        val piece: Piece,
        val score: Int,
        val kind: AdviceKind,
        val paramType: AnimalType? = null,
        val bestOppType: AnimalType? = null,
        val isJumpRiver: Boolean = false,
        val isEmergency: Boolean = false,
        val isWin: Boolean = false,
        val isTrade: Boolean = false
    )

    data class CandidateMove(
        val from: Position,
        val to: Position,
        val piece: Piece,
        val score: Int,
        val advice: OptimalMoveAdvice
    )

    private fun buildAdvice(raw: RawMoveCandidate, playerSide: PlayerColor): OptimalMoveAdvice {
        val lang = JungleLanguageManager.shared
        val pieceName = lang.animalName(raw.piece.type)
        var headline = lang.recommendedMoveHeadline(raw.piece.type)
        var detail = lang.recommendedMoveDetail
        var badge = lang.recommendedMoveBadge
        var forecastText = ""

        when (raw.kind) {
            AdviceKind.WIN -> {
                headline = lang.adviceWinHeadline
                detail = lang.adviceWinDetail
                forecastText = lang.adviceWinForecast(piece = pieceName, winner = lang.playerName(playerSide))
                badge = lang.adviceWinBadge
            }
            AdviceKind.COUNTER_KILL -> {
                val invName = raw.paramType?.let { lang.animalName(it) } ?: lang.enemyStrongPiece
                headline = lang.adviceCounterKillHeadline
                detail = lang.adviceCounterKillDetail(piece = pieceName, inv = invName)
                badge = lang.adviceCounterKillBadge
                forecastText = lang.adviceHomeDefenseForecast(piece = pieceName)
            }
            AdviceKind.BLOCK_GATE -> {
                val invName = raw.paramType?.let { lang.animalName(it) } ?: lang.enemyStrongPiece
                headline = lang.adviceBlockGateHeadline
                detail = lang.adviceBlockGateDetail(piece = pieceName, inv = invName)
                badge = lang.adviceBlockGateBadge
                forecastText = lang.adviceHomeDefenseForecast(piece = pieceName)
            }
            AdviceKind.FALL_BACK -> {
                val invName = raw.paramType?.let { lang.animalName(it) } ?: lang.enemyStrongPiece
                headline = lang.adviceFallBackHeadline
                detail = lang.adviceFallBackDetail(piece = pieceName, inv = invName)
                badge = lang.adviceFallBackBadge
                forecastText = lang.adviceHomeDefenseForecast(piece = pieceName)
            }
            AdviceKind.RAT_SWIM_EVADE -> {
                headline = lang.adviceRatSwimEvadeHeadline
                detail = lang.adviceRatSwimEvadeDetail
                badge = lang.adviceRatSwimEvadeBadge
                forecastText = lang.adviceRatSwimEvadeForecast
            }
            AdviceKind.RAT_FLEE -> {
                headline = lang.adviceRatFleeHeadline
                detail = lang.adviceRatFleeDetail
                badge = lang.adviceRatFleeBadge
                forecastText = lang.adviceRatFleeForecast
            }
            AdviceKind.PIECE_RETREAT -> {
                headline = lang.advicePieceRetreatHeadline(piece = pieceName)
                detail = lang.advicePieceRetreatDetail(piece = pieceName)
                badge = lang.advicePieceRetreatBadge
                forecastText = lang.advicePieceRetreatForecast(piece = pieceName)
            }
            AdviceKind.HUNT_RIVER_RAT -> {
                headline = lang.adviceHuntRiverRatHeadline
                detail = lang.adviceHuntRiverRatDetail
                badge = lang.adviceHuntRiverRatBadge
                forecastText = lang.adviceHuntRiverRatForecast
            }
            AdviceKind.UNDERWATER_PURSUIT -> {
                headline = lang.adviceUnderwaterPursuitHeadline
                detail = lang.adviceUnderwaterPursuitDetail
                badge = lang.adviceUnderwaterPursuitBadge
                forecastText = lang.adviceUnderwaterPursuitForecast
            }
            AdviceKind.PROTECT_ELEPHANT -> {
                headline = lang.adviceProtectElephantHeadline
                detail = lang.adviceProtectElephantDetail(piece = pieceName)
                badge = lang.adviceProtectElephantBadge
                forecastText = lang.adviceProtectElephantForecast(piece = pieceName)
            }
            AdviceKind.ELEPHANT_ESCAPE -> {
                headline = lang.adviceElephantEscapeHeadline
                detail = lang.adviceElephantEscapeDetail
                badge = lang.adviceElephantEscapeBadge
                forecastText = lang.adviceElephantEscapeForecast
            }
            AdviceKind.FLANK_RAT -> {
                headline = lang.adviceFlankRatHeadline
                detail = lang.adviceFlankRatDetail(piece = pieceName)
                badge = lang.adviceFlankRatBadge
                forecastText = lang.adviceFlankRatForecast(piece = pieceName)
            }
            AdviceKind.PROFITABLE_TRADE -> {
                val capType = raw.paramType ?: AnimalType.RAT
                val capName = lang.animalName(capType)
                val netProfit = capType.pieceValue - raw.piece.type.pieceValue
                val isRatElephant = (raw.piece.type == AnimalType.RAT && capType == AnimalType.ELEPHANT)
                headline = lang.adviceProfitableTradeHeadline(piece = pieceName, cap = capName, isRatElephant = isRatElephant)
                detail = lang.adviceProfitableTradeDetail(cap = capName, netProfit = netProfit)
                badge = lang.adviceProfitableTradeBadge(netProfit = netProfit)
                val oppKillerName = raw.bestOppType?.let { lang.animalName(it) } ?: lang.enemyStrongPiece
                forecastText = lang.adviceProfitableTradeForecast(
                    piece = pieceName,
                    cap = capName,
                    capVal = capType.pieceValue,
                    oppKiller = oppKillerName,
                    pieceVal = raw.piece.type.pieceValue,
                    netProfit = netProfit
                )
            }
            AdviceKind.BAD_TRADE -> {
                val capType = raw.paramType ?: AnimalType.RAT
                val capName = lang.animalName(capType)
                val netProfit = capType.pieceValue - raw.piece.type.pieceValue
                headline = lang.adviceBadTradeHeadline
                detail = lang.adviceBadTradeDetail(cap = capName, loss = abs(netProfit))
                badge = lang.adviceBadTradeBadge
                forecastText = lang.adviceBadTradeForecast(cap = capName)
            }
            AdviceKind.FREE_CAPTURE -> {
                val capType = raw.paramType ?: AnimalType.RAT
                val capName = lang.animalName(capType)
                headline = lang.adviceFreeCaptureHeadline(cap = capName, isJumpRiver = raw.isJumpRiver)
                detail = lang.adviceFreeCaptureDetail(piece = pieceName, cap = capName, value = capType.pieceValue)
                badge = lang.adviceFreeCaptureBadge(cap = capName)
                forecastText = lang.adviceFreeCaptureForecast(piece = pieceName, cap = capName)
            }
            AdviceKind.ASSAULT_DEN -> {
                headline = lang.adviceAssaultDenHeadline
                detail = lang.adviceAssaultDenDetail
                badge = lang.adviceAssaultDenBadge
            }
            AdviceKind.APPROACH_DEN -> {
                headline = lang.adviceApproachDenHeadline
                detail = lang.adviceApproachDenDetail(piece = pieceName)
                badge = lang.adviceApproachDenBadge
            }
            AdviceKind.RECOMMENDED -> {}
        }

        if (forecastText.isEmpty()) {
            val step1Desc = lang.forecastStep1(raw.piece.type)
            val step2Desc = lang.forecastStep2(raw.bestOppType)
            val step3Desc = lang.forecastStep3
            forecastText = "$step1Desc ➔ $step2Desc ➔ $step3Desc"
        }

        return OptimalMoveAdvice(
            from = raw.from, to = raw.to, piece = raw.piece,
            headline = headline, detailReason = detail,
            forecast3Steps = forecastText, badgeText = badge,
            isEmergency = raw.isEmergency, isWin = raw.isWin, isTrade = raw.isTrade
        )
    }

    fun searchOptimalMoveCandidates(playerSide: PlayerColor): List<CandidateMove> {
        val raws = searchRawCandidates(
            boardState = board,
            playerSide = playerSide,
            state = currentSimState,
            history = history.toList(),
            doctrine = currentDoctrine,
            difficulty = aiDifficulty,
            repetitionHashes = positionHashHistory.toList(),
            isPlayerHint = false
        )
        return raws.map { CandidateMove(it.from, it.to, it.piece, it.score, buildAdvice(it, playerSide)) }
    }

    fun computePlayerOptimalMove() {
        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        if (winner != null || isDraw || (isVsAI && currentTurn == PlayerColor.RED)) {
            optimalAdvice = null
            return
        }
        val playerSide = if (isVsAI) PlayerColor.BLUE else currentTurn
        val raws = searchRawCandidates(
            boardState = board,
            playerSide = playerSide,
            state = currentSimState,
            history = history.toList(),
            doctrine = currentDoctrine,
            difficulty = AIDifficulty.HARD,
            repetitionHashes = positionHashHistory.toList(),
            isPlayerHint = true
        )
        val best = raws.firstOrNull()
        this.optimalAdvice = best?.let { buildAdvice(it, playerSide) }
    }

    fun computePlayerOptimalMoveAsync() {
        gameEpoch++
        adviceJob?.cancel()
        adviceJob = null
        if (winner != null || isDraw || (isVsAI && currentTurn == PlayerColor.RED)) {
            optimalAdvice = null
            return
        }
        val epoch = gameEpoch
        val playerSide = if (isVsAI) PlayerColor.BLUE else currentTurn
        val boardSnap = board.toMap()
        val stateSnap = currentSimState
        val historySnap = history.toList()
        val doctrineSnap = currentDoctrine
        val repSnap = positionHashHistory.toList()

        try {
            adviceJob = scope.launch {
                val raws = withContext(Dispatchers.Default) {
                    searchRawCandidates(
                        boardState = boardSnap,
                        playerSide = playerSide,
                        state = stateSnap,
                        history = historySnap,
                        doctrine = doctrineSnap,
                        difficulty = AIDifficulty.HARD,
                        repetitionHashes = repSnap,
                        isPlayerHint = true,
                        shouldCancel = { !coroutineContext.isActive || gameEpoch != epoch }
                    )
                }
                if (gameEpoch == epoch && winner == null && !isDraw && currentTurn == playerSide) {
                    if (isBattleMode && !battleHintUnlockedThisTurn) return@launch
                    val best = raws.firstOrNull()
                    optimalAdvice = best?.let { buildAdvice(it, playerSide) }
                    if (isBattleMode && battleHintUnlockedThisTurn) {
                        if (optimalAdvice != null) {
                            autoSelectRecommendedPiece()
                        } else {
                            battleHintUnlockedThisTurn = false
                        }
                    } else {
                        best?.let { if (selectedPos == null) inspectPiece = it.piece }
                    }
                }
            }
        } catch (_: IllegalStateException) {
            optimalAdvice = null
        }
    }

    fun evaluateAndTriggerAISkills() {
        if (currentTurn != PlayerColor.RED || winner != null || isDraw) return
        val lvlCfg = currentLevelConfig
        if (lvlCfg != null) {
            if (!lvlCfg.allowSkillUsage) return
            if (lvlCfg.aiSkillChance < 100 && (0..99).random() >= lvlCfg.aiSkillChance) return
        }
        val blueDen = Position(8, 3)
        val redDen = Position(0, 3)
        val simState = currentSimState

        for ((pos, piece) in board) {
            if (piece.owner == PlayerColor.RED && calculateValidMovesOnBoard(board, pos, simState).contains(blueDen)) {
                return
            }
        }

        if (redFreezeSkillCount > 0 && frozenPiecePos == null) {
            val directDenMate = board.entries.firstOrNull { (pos, piece) ->
                piece.owner == PlayerColor.BLUE && calculateValidMovesOnBoard(board, pos, simState).contains(redDen)
            }
            if (directDenMate != null) {
                activateFreezeSkill(PlayerColor.RED)
                return
            }
        }

        if (redShieldSkillCount > 0) {
            val blueThreatsNearDen = board.filter { (pos, piece) ->
                piece.owner == PlayerColor.BLUE && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            val gate = Position(1, 3)
            val gateDefender = board[gate]
            val gateRank = if (gateDefender?.owner == PlayerColor.RED) gateDefender.type.rank else 0
            val bestNonFinishing = board.entries
                .filter { (pos, piece) ->
                    piece.owner == PlayerColor.RED && pos != gate && (abs(pos.row - blueDen.row) + abs(pos.col - blueDen.col) > 2)
                }
                .maxByOrNull { it.value.type.rank }
            if (blueThreatsNearDen.isNotEmpty() && bestNonFinishing != null && bestNonFinishing.value.type.rank > gateRank && gateRank < 6) {
                activateShieldRecallSkill(PlayerColor.RED, preferredDefender = bestNonFinishing.key)
                return
            }
        }

        if (redFreezeSkillCount > 0 && frozenPiecePos == null) {
            val playerNearRedDen = board.entries.firstOrNull { (pos, piece) ->
                piece.owner == PlayerColor.BLUE && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            val urgentFrenzyThreat = blueFrenzyRemainingTurns > 0 && board.entries.any { (pos, piece) ->
                if (piece.owner != PlayerColor.BLUE || pos == frozenPiecePos) false
                else calculateValidMovesOnBoard(board, pos, simState).any { target ->
                    val victim = board[target]
                    target == redDen || (victim != null && victim.owner == PlayerColor.RED && victim.type.rank >= 5)
                }
            }
            if (playerNearRedDen != null || urgentFrenzyThreat) {
                activateFreezeSkill(PlayerColor.RED)
                return
            }
        }

        if (redFrenzySkillCount > 0 && redFrenzyRemainingTurns == 0) {
            val frenzyState = simState.copy(redFrenzyTurns = 2)
            for ((redPos, redPiece) in board) {
                if (redPiece.owner == PlayerColor.RED && redPiece.type.rank in 2..7 && redPos != frozenPiecePos) {
                    val legalTargets = calculateValidMovesOnBoard(board, redPos, frenzyState)
                    for (nPos in legalTargets) {
                        val bluePiece = board[nPos] ?: continue
                        if (bluePiece.owner != PlayerColor.BLUE) continue
                        val destTile = getTileTypeAt(nPos)
                        if (destTile is TileType.Trap && destTile.owner == PlayerColor.RED) continue
                        if (redPiece.type.rank >= bluePiece.type.rank) continue
                        if (bluePiece.type.pieceValue >= 580 || (abs(nPos.row - redDen.row) + abs(nPos.col - redDen.col) <= 3)) {
                            val afterBoard = board.toMutableMap().apply { remove(redPos); put(nPos, redPiece) }
                            val danger = calculateDangerousMoves(afterBoard, nPos, listOf(nPos), simState).contains(nPos)
                            val netGain = bluePiece.type.pieceValue - if (danger) redPiece.type.pieceValue else 0
                            if (netGain >= 150 || (abs(nPos.row - redDen.row) + abs(nPos.col - redDen.col) <= 2)) {
                                activateFrenzySkill(PlayerColor.RED)
                                return
                            }
                        }
                    }
                }
            }
        }
    }

    private fun commitAIChoice(rawCandidates: List<RawMoveCandidate>, preserveSkillBanner: Boolean = false) {
        val first = rawCandidates.firstOrNull()
        if (first == null) {
            handleWinDetected(PlayerColor.BLUE, WinReason.STALEMATE)
            return
        }

        val lvlCfg = currentLevelConfig
        val chosen = if (lvlCfg != null) {
            when {
                first.score >= 850_000 -> first
                lvlCfg.blunderPercent > 0 && rawCandidates.size > 1 && (0..99).random() < lvlCfg.blunderPercent -> {
                    val band = rawCandidates.filter { it.score >= first.score - lvlCfg.scoreWindow }
                    val softer = if (lvlCfg.level <= 5 && band.size > 1) band.drop(1) else band
                    if (softer.isNotEmpty()) softer.random() else first
                }
                lvlCfg.scoreWindow > 0 -> {
                    val tightWindow = (lvlCfg.scoreWindow / 2).coerceAtMost(700)
                    val band = rawCandidates.filter { it.score >= first.score - tightWindow }
                    if (band.isNotEmpty()) band.random() else first
                }
                lvlCfg.level >= 35 && moveCount < 6 && board.size >= 14 && abs(first.score) < 5000 -> {
                    val topTie = rawCandidates.take(2).filter { it.score >= first.score - 8 }
                    if (topTie.isNotEmpty()) topTie.random() else first
                }
                else -> first
            }
        } else {
            // 学习模式：严禁“变笨乱走”，即使入门/进阶也保持严谨战术水准
            when (aiDifficulty) {
                AIDifficulty.HARD -> {
                    if (moveCount < 4 && board.size >= 14 && abs(first.score) < 5000) {
                        val topTie = rawCandidates.take(2).filter { it.score >= first.score - 6 }
                        if (topTie.isNotEmpty()) topTie.random() else first
                    } else {
                        first
                    }
                }
                AIDifficulty.MEDIUM -> {
                    if (moveCount < 8 && abs(first.score) < 5000) {
                        val topGroup = rawCandidates.take(2).filter { it.score >= first.score - 12 }
                        if (topGroup.isNotEmpty()) topGroup.random() else first
                    } else {
                        first
                    }
                }
                AIDifficulty.EASY -> {
                    val topGroup = rawCandidates.take(2).filter { it.score >= first.score - 35 }
                    if (topGroup.isNotEmpty()) topGroup.random() else first
                }
            }
        }

        this.makeMove(chosen.from, chosen.to, preserveSkillBanner = preserveSkillBanner)
    }

    fun triggerAIMove() {
        if (winner != null || isDraw || currentTurn != PlayerColor.RED) return
        val bannerBefore = skillBannerText
        evaluateAndTriggerAISkills()
        val skillUsed = (skillBannerText != null && skillBannerText != bannerBefore)
        if (winner != null || isDraw || currentTurn != PlayerColor.RED) return

        val rawCandidates = searchRawCandidates(
            boardState = board,
            playerSide = PlayerColor.RED,
            state = currentSimState,
            history = history.toList(),
            doctrine = currentDoctrine,
            difficulty = aiDifficulty,
            repetitionHashes = positionHashHistory.toList(),
            isPlayerHint = false,
            levelConfig = currentLevelConfig
        )
        this.isThinking = false
        commitAIChoice(rawCandidates, preserveSkillBanner = skillUsed)
    }

    fun getActionBadge(pos: Position, from: Position): String? {
        val movingPiece = board[from] ?: return null
        if (movingPiece.owner != PlayerColor.BLUE && isVsAI) return null
        if (!validMoves.contains(pos)) return null

        if (isBattleMode && !battleHintUnlockedThisTurn) {
            return null
        }

        if (optimalAdvice?.from == from && optimalAdvice?.to == pos) {
            return optimalAdvice?.badgeText
        }

        val target = board[pos]
        if (target != null && target.owner != movingPiece.owner) {
            if (movingPiece.type == AnimalType.RAT && target.type == AnimalType.ELEPHANT) {
                return "⚡️ ${JungleLanguageManager.shared.eatElephantBadge}"
            }
            if (target.type == AnimalType.RAT) {
                return "🛡️ ${JungleLanguageManager.shared.protectElephantBadge}"
            }
            return "🎯 ${JungleLanguageManager.shared.captureTargetBadge(target.type)}"
        }

        if ((movingPiece.type == AnimalType.LION || movingPiece.type == AnimalType.TIGER) && (abs(from.row - pos.row) > 1 || abs(from.col - pos.col) > 1)) {
            return "🌊 ${JungleLanguageManager.shared.jumpRiverBadge}"
        }

        val tile = getTileType(pos)
        if (tile is TileType.Den && tile.owner != movingPiece.owner) {
            return "🏆 ${JungleLanguageManager.shared.winGameBadge}"
        }

        return null
    }

    fun calculateDangerousMoves(from: Position, moves: List<Position>): Set<Position> {
        return calculateDangerousMoves(board, from, moves, currentSimState)
    }

    fun calculateValidMoves(from: Position): List<Position> {
        return calculateValidMovesOnBoard(board, from, currentSimState)
    }

    private fun checkWin(afterMoveTo: Position, by: PlayerColor): Boolean {
        val tile = getTileType(afterMoveTo)
        if (tile is TileType.Den && tile.owner != by) {
            return true
        }
        val opponentHasPieces = board.values.any { it.owner == by.opponent }
        return !opponentHasPieces
    }

    companion object {
        private const val TT_EXACT = 0
        private const val TT_LOWER = 1
        private const val TT_UPPER = 2

        private data class TTEntry(val depth: Int, val flag: Int, val score: Int)

        fun getTileTypeAt(pos: Position): TileType {
            val r = pos.row
            val c = pos.col
            if (r == 0 && c == 3) return TileType.Den(PlayerColor.RED)
            if (r == 8 && c == 3) return TileType.Den(PlayerColor.BLUE)
            if ((r == 0 && (c == 2 || c == 4)) || (r == 1 && c == 3)) return TileType.Trap(PlayerColor.RED)
            if ((r == 8 && (c == 2 || c == 4)) || (r == 7 && c == 3)) return TileType.Trap(PlayerColor.BLUE)
            if (r in 3..5 && (c == 1 || c == 2 || c == 4 || c == 5)) return TileType.River
            return TileType.Land
        }

        fun advanceSimState(
            state: SimState,
            afterMoveFrom: Position,
            to: Position,
            mover: PlayerColor,
            boardAfterMove: Map<Position, Piece>
        ): SimState {
            var nextBlueFrenzy = state.blueFrenzyTurns
            var nextRedFrenzy = state.redFrenzyTurns
            var nextFrozenPos = state.frozenPos
            var nextFrozenTurns = state.frozenTurns

            if (mover == PlayerColor.BLUE && nextBlueFrenzy > 0) nextBlueFrenzy -= 1
            if (mover == PlayerColor.RED && nextRedFrenzy > 0) nextRedFrenzy -= 1

            if (nextFrozenPos != null) {
                if (boardAfterMove[nextFrozenPos] == null || to == nextFrozenPos) {
                    nextFrozenPos = null
                    nextFrozenTurns = 0
                } else {
                    val fPiece = boardAfterMove[nextFrozenPos]
                    if (fPiece != null && fPiece.owner == mover) {
                        nextFrozenTurns -= 1
                        if (nextFrozenTurns <= 0) {
                            nextFrozenPos = null
                        }
                    }
                }
            }
            return SimState(nextFrozenPos, nextFrozenTurns, nextBlueFrenzy, nextRedFrenzy)
        }

        fun calculateValidMovesOnBoard(
            boardState: Map<Position, Piece>,
            from: Position,
            state: SimState = SimState()
        ): List<Position> {
            if (from == state.frozenPos) return emptyList()
            val piece = boardState[from] ?: return emptyList()
            val result = mutableListOf<Position>()
            val directions = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)

            for ((dr, dc) in directions) {
                val nr = from.row + dr
                val nc = from.col + dc
                val targetPos = Position(nr, nc)
                if (nr !in 0..8 || nc !in 0..6) continue

                val targetTile = getTileTypeAt(targetPos)
                if (targetTile is TileType.Den && targetTile.owner == piece.owner) continue

                if (targetTile is TileType.River) {
                    if (piece.type == AnimalType.RAT) {
                        if (canOccupyOrCaptureOnBoard(boardState, piece, from, targetPos, state)) {
                            result.add(targetPos)
                        }
                    } else if (piece.type == AnimalType.LION || piece.type == AnimalType.TIGER) {
                        val landing = getRiverJumpLandingOnBoard(boardState, from, dr, dc)
                        if (landing != null && canOccupyOrCaptureOnBoard(boardState, piece, from, landing, state)) {
                            result.add(landing)
                        }
                    }
                } else {
                    if (canOccupyOrCaptureOnBoard(boardState, piece, from, targetPos, state)) {
                        result.add(targetPos)
                    }
                }
            }
            return result
        }

        private fun getRiverJumpLandingOnBoard(boardState: Map<Position, Piece>, from: Position, dr: Int, dc: Int): Position? {
            var currR = from.row + dr
            var currC = from.col + dc
            while (currR in 0..8 && currC in 0..6) {
                val pos = Position(currR, currC)
                if (getTileTypeAt(pos) is TileType.River) {
                    if (boardState[pos] != null) return null
                    currR += dr
                    currC += dc
                } else {
                    return pos
                }
            }
            return null
        }

        private fun canOccupyOrCaptureOnBoard(
            boardState: Map<Position, Piece>,
            attacker: Piece,
            from: Position,
            to: Position,
            state: SimState
        ): Boolean {
            val defender = boardState[to] ?: return true
            if (defender.owner == attacker.owner) return false

            val fromTile = getTileTypeAt(from)
            val toTile = getTileTypeAt(to)

            if (fromTile is TileType.River && toTile !is TileType.River) return false
            if (fromTile !is TileType.River && toTile is TileType.River) return false

            if (toTile is TileType.Trap && toTile.owner == attacker.owner) return true

            val attackerHasFrenzy = (attacker.owner == PlayerColor.BLUE && state.blueFrenzyTurns > 0) ||
                (attacker.owner == PlayerColor.RED && state.redFrenzyTurns > 0)

            if (fromTile is TileType.Trap && fromTile.owner == defender.owner) {
                return attackerHasFrenzy
            }

            if (attackerHasFrenzy) return true
            if (attacker.type == AnimalType.RAT && defender.type == AnimalType.ELEPHANT) return true
            if (attacker.type == AnimalType.ELEPHANT && defender.type == AnimalType.RAT) return false

            return attacker.type.rank >= defender.type.rank
        }

        private fun isPositionThreatened(
            pos: Position,
            piece: Piece,
            boardState: Map<Position, Piece>,
            state: SimState
        ): Boolean {
            val opponent = piece.owner.opponent
            for ((oppPos, oppPiece) in boardState) {
                if (oppPiece.owner == opponent) {
                    val oppMoves = calculateValidMovesOnBoard(boardState, oppPos, state)
                    if (oppMoves.contains(pos)) return true
                }
            }
            return false
        }

        fun calculateDangerousMoves(
            boardState: Map<Position, Piece>,
            from: Position,
            moves: List<Position>,
            state: SimState
        ): Set<Position> {
            val movingPiece = boardState[from] ?: return emptySet()
            val dangerous = mutableSetOf<Position>()
            val opponent = movingPiece.owner.opponent

            for (dest in moves) {
                val simBoard = boardState.toMutableMap()
                simBoard.remove(from)
                simBoard[dest] = movingPiece
                val nextState = advanceSimState(state, from, dest, movingPiece.owner, simBoard)

                for ((oppPos, oppPiece) in simBoard) {
                    if (oppPiece.owner == opponent) {
                        val oppMoves = calculateValidMovesOnBoard(simBoard, oppPos, nextState)
                        if (oppMoves.contains(dest)) {
                            dangerous.add(dest)
                            break
                        }
                    }
                }
            }
            return dangerous
        }

        private fun calculateRepetitionPenalty(
            history: List<MoveRecord>,
            from: Position,
            to: Position,
            piece: Piece,
            isUnderThreat: Boolean,
            isCapture: Boolean
        ): Int {
            if (isUnderThreat || isCapture) return 0

            var penalty = 0
            val recentMoves = history.asSequence()
                .filter { !it.isSkillAction }
                .toList()
                .takeLast(16)
                .filter { it.movedPiece.owner == piece.owner }

            var backAndForthCount = 0
            var visitedCount = 0

            for (past in recentMoves) {
                if (past.from == to && past.to == from && past.movedPiece.type == piece.type) {
                    backAndForthCount += 1
                }
                if (past.to == to && past.movedPiece.type == piece.type) {
                    visitedCount += 1
                }
            }

            if (backAndForthCount >= 1) penalty += 2500 * backAndForthCount
            if (visitedCount >= 2) penalty += 1200 * (visitedCount - 1)
            return penalty
        }

        fun evaluateBoardScore(
            customBoard: Map<Position, Piece>,
            forPlayer: PlayerColor,
            state: SimState = SimState(),
            doctrine: StrategicDoctrine = StrategicDoctrine.LION_BLITZ,
            moveCount: Int = 20
        ): Int {
            return FastSearchEngine.evaluateStaticBoard(customBoard, forPlayer, state)
        }

        private fun searchRawCandidates(
            boardState: Map<Position, Piece>,
            playerSide: PlayerColor,
            state: SimState = SimState(),
            history: List<MoveRecord> = emptyList(),
            doctrine: StrategicDoctrine = StrategicDoctrine.LION_BLITZ,
            difficulty: AIDifficulty = AIDifficulty.HARD,
            repetitionHashes: List<Long> = emptyList(),
            isPlayerHint: Boolean = false,
            shouldCancel: (() -> Boolean)? = null,
            levelConfig: LevelSearchConfig? = null
        ): List<RawMoveCandidate> {
            val rawResults = FastSearchEngine.searchRoot(
                boardMap = boardState,
                playerSide = playerSide,
                state = state,
                difficulty = difficulty,
                repetitionHashes = repetitionHashes,
                isPlayerHint = isPlayerHint,
                shouldCancel = shouldCancel,
                levelConfig = levelConfig
            )
            val myDen = if (playerSide == PlayerColor.BLUE) Position(8, 3) else Position(0, 3)
            val enemyDen = if (playerSide == PlayerColor.BLUE) Position(0, 3) else Position(8, 3)
            val myChokes: Set<Position> = if (playerSide == PlayerColor.BLUE) {
                setOf(Position(7, 3), Position(8, 2), Position(8, 4))
            } else {
                setOf(Position(1, 3), Position(0, 2), Position(0, 4))
            }

            data class Invader(val pos: Position, val piece: Piece, val dist: Int)
            val closestInvader = boardState.entries
                .filter { it.value.owner != playerSide }
                .map { Invader(it.key, it.value, abs(it.key.row - myDen.row) + abs(it.key.col - myDen.col)) }
                .filter { it.dist <= 2 }
                .minByOrNull { it.dist }

            var oppRatPos: Position? = null
            var myElePos: Position? = null
            var oppElePos: Position? = null
            for ((pPos, pPiece) in boardState) {
                if (pPiece.owner != playerSide && pPiece.type == AnimalType.RAT) oppRatPos = pPos
                if (pPiece.owner == playerSide && pPiece.type == AnimalType.ELEPHANT) myElePos = pPos
                if (pPiece.owner != playerSide && pPiece.type == AnimalType.ELEPHANT) oppElePos = pPos
            }

            val evaluatedMoves = ArrayList<RawMoveCandidate>(rawResults.size)
            for (res in rawResults) {
                val from = Position(res.fromSq / 7, res.fromSq % 7)
                val to = Position(res.toSq / 7, res.toSq % 7)
                val piece = boardState[from] ?: continue
                val cap = boardState[to]
                val nextBoard = boardState.toMutableMap().apply { remove(from); put(to, piece) }
                val dangerousDest = calculateDangerousMoves(boardState, from, listOf(to), state).contains(to)
                val isJumpRiver = (piece.type == AnimalType.LION || piece.type == AnimalType.TIGER) &&
                    (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)
                val pvOppType = if (res.pv1From != res.pv1To) {
                    nextBoard[Position(res.pv1From / 7, res.pv1From % 7)]?.type
                } else null

                if (to == enemyDen || res.score >= 850_000) {
                    evaluatedMoves.add(
                        RawMoveCandidate(
                            from = from, to = to, piece = piece, score = res.score,
                            kind = AdviceKind.WIN, isWin = true
                        )
                    )
                    continue
                }

                var kind = AdviceKind.RECOMMENDED
                var paramType: AnimalType? = null
                var isEm = false
                var isTr = false

                if (closestInvader != null) {
                    val curDistDen = abs(from.row - myDen.row) + abs(from.col - myDen.col)
                    val newDistDen = abs(to.row - myDen.row) + abs(to.col - myDen.col)
                    if (to == closestInvader.pos) {
                        kind = AdviceKind.COUNTER_KILL; paramType = closestInvader.piece.type; isEm = true
                    } else if (myChokes.contains(to)) {
                        kind = AdviceKind.BLOCK_GATE; paramType = closestInvader.piece.type; isEm = true
                    } else if (newDistDen < curDistDen) {
                        kind = AdviceKind.FALL_BACK; paramType = closestInvader.piece.type; isEm = true
                    }
                }
                if (kind == AdviceKind.RECOMMENDED) {
                    if (cap != null) {
                        paramType = cap.type
                        val net = cap.type.pieceValue - piece.type.pieceValue
                        if (dangerousDest) {
                            if (net >= 0) {
                                kind = AdviceKind.PROFITABLE_TRADE; isTr = true
                            } else {
                                kind = AdviceKind.BAD_TRADE
                            }
                        } else {
                            kind = AdviceKind.FREE_CAPTURE
                        }
                    } else if (isPositionThreatened(from, piece, boardState, state) && !dangerousDest) {
                        isEm = true
                        kind = when {
                            getTileTypeAt(to) is TileType.River && piece.type == AnimalType.RAT -> AdviceKind.RAT_SWIM_EVADE
                            piece.type == AnimalType.RAT -> AdviceKind.RAT_FLEE
                            else -> AdviceKind.PIECE_RETREAT
                        }
                    } else if (oppRatPos != null && myElePos != null && oppRatPos != state.frozenPos &&
                        getTileTypeAt(oppRatPos) !is TileType.River &&
                        abs(oppRatPos.row - myElePos.row) + abs(oppRatPos.col - myElePos.col) == 1
                    ) {
                        if (piece.type == AnimalType.ELEPHANT) {
                            kind = AdviceKind.ELEPHANT_ESCAPE; isEm = true
                        } else if (abs(to.row - oppRatPos.row) + abs(to.col - oppRatPos.col) <
                            abs(from.row - oppRatPos.row) + abs(from.col - oppRatPos.col)
                        ) {
                            kind = AdviceKind.FLANK_RAT; isEm = true
                        }
                    } else if (abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col) <
                        abs(from.row - enemyDen.row) + abs(from.col - enemyDen.col)
                    ) {
                        val newDist = abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col)
                        kind = if (newDist <= 2) AdviceKind.ASSAULT_DEN else AdviceKind.APPROACH_DEN
                    } else if (oppElePos != null && piece.type == AnimalType.RAT && getTileTypeAt(to) is TileType.River) {
                        kind = AdviceKind.UNDERWATER_PURSUIT
                    }
                }

                evaluatedMoves.add(
                    RawMoveCandidate(
                        from = from, to = to, piece = piece, score = res.score,
                        kind = kind, paramType = paramType, bestOppType = pvOppType,
                        isJumpRiver = isJumpRiver && kind == AdviceKind.FREE_CAPTURE,
                        isEmergency = isEm, isWin = false, isTrade = isTr
                    )
                )
            }
            return evaluatedMoves.sortedByDescending { it.score }
        }
    }
}
