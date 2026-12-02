package com.ritastudio.junglechess.engine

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
    var aiDifficulty by mutableStateOf(AIDifficulty.HARD)
    var isThinking by mutableStateOf(false)
    var isSoundMuted by mutableStateOf(JungleSoundManager.getOrNull()?.isMuted ?: false)
    val history = mutableStateListOf<MoveRecord>()
    var lastOpponentMove by mutableStateOf<MoveRecord?>(null)
    private var gameEpoch = 0
    private var aiJob: Job? = null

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
        gameEpoch++
        aiJob?.cancel()
        isThinking = false
        val newBoard = mutableMapOf<Position, Piece>()
        history.clear()
        lastOpponentMove = null
        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        winner = null
        currentTurn = PlayerColor.BLUE

        blueShieldSkillCount = 1
        redShieldSkillCount = 1
        blueFrenzySkillCount = 1
        redFrenzySkillCount = 1
        blueFreezeSkillCount = 1
        redFreezeSkillCount = 1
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
            bannerText = skillBannerText
        )
    }

    fun activateFrenzySkill(player: PlayerColor = activeControlPlayer) {
        if (winner != null || isThinking) return
        if (currentTurn != player) return

        val lang = JungleLanguageManager.shared
        if (player == PlayerColor.BLUE) {
            if (blueFrenzySkillCount <= 0) return
            blueFrenzySkillCount -= 1
            blueFrenzyRemainingTurns = 2
            skillBannerText = if (isVsAI) lang.frenzyBannerText else lang.pvpFrenzyBannerText(lang.playerName(PlayerColor.BLUE))
        } else {
            if (redFrenzySkillCount <= 0) return
            redFrenzySkillCount -= 1
            redFrenzyRemainingTurns = 2
            skillBannerText = if (isVsAI) lang.aiFrenzyBannerText else lang.pvpFrenzyBannerText(lang.playerName(PlayerColor.RED))
        }
        JungleSoundManager.getOrNull()?.playJump()
        updateRoundEvaluation()
    }

    fun activateShieldRecallSkill(player: PlayerColor = activeControlPlayer) {
        if (winner != null || isThinking) return
        if (currentTurn != player) return

        val hasCharge = if (player == PlayerColor.BLUE) blueShieldSkillCount > 0 else redShieldSkillCount > 0
        if (!hasCharge) return

        val targetGate = if (player == PlayerColor.BLUE) Position(7, 3) else Position(1, 3)
        var bestPiecePos: Position? = null
        var bestPiece: Piece? = null

        for ((pos, p) in board) {
            if (p.owner == player && pos != targetGate) {
                if (bestPiece == null || p.type.rank > bestPiece.type.rank) {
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
        if (player == PlayerColor.BLUE) blueShieldSkillCount -= 1 else redShieldSkillCount -= 1

        val newBoard = board.toMutableMap()
        if (existing != null && existing.owner == player) {
            newBoard[bestPiecePos] = existing
            newBoard[targetGate] = bestPiece
            if (bestPiecePos == frozenPiecePos) frozenPiecePos = targetGate
            else if (targetGate == frozenPiecePos) frozenPiecePos = bestPiecePos
        } else {
            newBoard.remove(bestPiecePos)
            newBoard[targetGate] = bestPiece
            if (bestPiecePos == frozenPiecePos) frozenPiecePos = targetGate
            board = newBoard
            if (existing != null && checkWin(afterMoveTo = targetGate, by = player)) {
                winner = player
                JungleSoundManager.getOrNull()?.playWin()
                return
            }
        }
        board = newBoard

        if (selectedPos == bestPiecePos || selectedPos == targetGate) {
            selectedPos = null
            validMoves = emptyList()
            dangerousMoves = emptySet()
        }

        val lang = JungleLanguageManager.shared
        val name = lang.animalName(bestPiece.type)
        skillBannerText = if (player == PlayerColor.BLUE) {
            if (isVsAI) lang.shieldBannerText(pieceName = name) else lang.pvpShieldBannerText(lang.playerName(PlayerColor.BLUE), name)
        } else {
            if (isVsAI) lang.aiShieldBannerText(pieceName = name) else lang.pvpShieldBannerText(lang.playerName(PlayerColor.RED), name)
        }
        JungleSoundManager.getOrNull()?.playWin()
        updateRoundEvaluation()
    }

    fun activateFreezeSkill(player: PlayerColor = activeControlPlayer) {
        if (winner != null || isThinking) return
        if (currentTurn != player) return

        val hasCharge = if (player == PlayerColor.BLUE) blueFreezeSkillCount > 0 else redFreezeSkillCount > 0
        if (!hasCharge) return

        val opponent = player.opponent
        val defendedDen = if (player == PlayerColor.BLUE) Position(8, 3) else Position(0, 3)
        var targetPos: Position? = null
        var highestScore = -99999

        for ((pos, p) in board) {
            if (p.owner == opponent && pos != frozenPiecePos) {
                val distToDen = abs(pos.row - defendedDen.row) + abs(pos.col - defendedDen.col)
                val movableBonus = if (calculateValidMoves(pos).isEmpty()) 0 else 500
                val score = p.type.pieceValue - (distToDen * 150) + movableBonus
                if (score > highestScore) {
                    highestScore = score
                    targetPos = pos
                }
            }
        }

        val freezeTarget = targetPos ?: return
        val targetPiece = board[freezeTarget] ?: return
        val lang = JungleLanguageManager.shared
        val name = lang.animalName(targetPiece.type)
        if (player == PlayerColor.BLUE) {
            blueFreezeSkillCount -= 1
            skillBannerText = if (isVsAI) lang.freezeBannerText(pieceName = name) else lang.pvpFreezeBannerText(lang.playerName(PlayerColor.BLUE), name)
        } else {
            redFreezeSkillCount -= 1
            skillBannerText = if (isVsAI) lang.aiFreezeBannerText(pieceName = name) else lang.pvpFreezeBannerText(lang.playerName(PlayerColor.RED), name)
        }
        frozenPiecePos = freezeTarget
        frozenTurns = 1
        JungleSoundManager.getOrNull()?.playWin()
        updateRoundEvaluation()
    }

    fun handleTileTap(pos: Position) {
        if (winner != null || isThinking) return
        if (isVsAI && currentTurn == PlayerColor.RED) return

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
            selectedPos = pos
            inspectPiece = clickedPiece
            validMoves = calculateValidMoves(pos)
            dangerousMoves = calculateDangerousMoves(pos, validMoves)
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

    fun makeMove(from: Position, to: Position) {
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
            bannerText = skillBannerText
        )
        history.add(record)
        if (movingPiece.owner == PlayerColor.RED || !isVsAI) {
            lastOpponentMove = record
        } else {
            lastOpponentMove = null
        }

        val newBoard = board.toMutableMap()
        newBoard.remove(from)
        newBoard[to] = movingPiece
        board = newBoard

        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        optimalAdvice = null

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

        if (blueFrenzyRemainingTurns == 0 && redFrenzyRemainingTurns == 0 && frozenPiecePos == null) {
            skillBannerText = null
        }

        if (checkWin(afterMoveTo = to, by = movingPiece.owner)) {
            winner = movingPiece.owner
            JungleSoundManager.getOrNull()?.playWin()
            return
        }

        currentTurn = currentTurn.opponent
        if (!hasLegalMoves(currentTurn)) {
            if (frozenPiecePos != null && hasLegalMoves(currentTurn, ignoreFreeze = true)) {
                val skippedName = JungleLanguageManager.shared.playerName(currentTurn)
                frozenPiecePos = null
                frozenTurns = 0
                skillBannerText = JungleLanguageManager.shared.freezeThawedSkipBanner(skippedName)
                currentTurn = currentTurn.opponent
            } else {
                winner = currentTurn.opponent
                JungleSoundManager.getOrNull()?.playWin()
                return
            }
        }
        updateRoundEvaluation()

        if (isVsAI && currentTurn == PlayerColor.RED) {
            scheduleAIMove()
        }
    }

    private fun scheduleAIMove() {
        isThinking = true
        val epoch = gameEpoch
        aiJob?.cancel()
        try {
            aiJob = scope.launch {
                delay(350)
                if (gameEpoch != epoch || !isVsAI || currentTurn != PlayerColor.RED || winner != null || !isThinking) {
                    return@launch
                }
                evaluateAndTriggerAISkills()
                if (winner != null || currentTurn != PlayerColor.RED) {
                    isThinking = false
                    return@launch
                }

                val boardSnap = board.toMap()
                val stateSnap = currentSimState
                val historySnap = history.toList()
                val doctrineSnap = currentDoctrine
                val diffSnap = aiDifficulty

                val rawCandidates = withContext(Dispatchers.Default) {
                    searchRawCandidates(
                        boardState = boardSnap,
                        playerSide = PlayerColor.RED,
                        state = stateSnap,
                        history = historySnap,
                        doctrine = doctrineSnap,
                        difficulty = diffSnap
                    )
                }

                if (gameEpoch == epoch && isVsAI && currentTurn == PlayerColor.RED && winner == null && isThinking) {
                    isThinking = false
                    commitAIChoice(rawCandidates)
                }
            }
        } catch (_: IllegalStateException) {
            // Plain JVM unit tests do not install Dispatchers.Main; keep state safe without crashing.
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
        if (history.isEmpty() || winner != null) return
        gameEpoch++
        aiJob?.cancel()
        isThinking = false
        JungleSoundManager.getOrNull()?.playUndo()

        val newBoard = board.toMutableMap()
        var undoneOnce = false
        while (history.isNotEmpty()) {
            val last = history.removeAt(history.size - 1)
            newBoard[last.from] = last.movedPiece
            if (last.capturedPiece != null) {
                newBoard[last.to] = last.capturedPiece
            } else {
                newBoard.remove(last.to)
            }
            currentTurn = last.movedPiece.owner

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

        selectedPos = null
        validMoves = emptyList()
        dangerousMoves = emptySet()
        threatenedPieces = emptySet()
        lastOpponentMove = history.lastOrNull { !it.isSkillAction && it.movedPiece.owner != currentTurn }
        updateRoundEvaluation()
    }

    fun executeBestAdvice() {
        if (winner != null || isThinking) return
        if (currentTurn != PlayerColor.BLUE && isVsAI) return
        val advice = optimalAdvice
        if (advice != null) {
            makeMove(from = advice.from, to = advice.to)
        } else {
            computePlayerOptimalMove()
            val newAdv = optimalAdvice
            if (newAdv != null) {
                makeMove(from = newAdv.from, to = newAdv.to)
            }
        }
    }

    fun autoSelectRecommendedPiece() {
        if (winner != null || isThinking) return
        if (currentTurn != PlayerColor.BLUE && isVsAI) return
        val advice = optimalAdvice
        if (advice != null) {
            selectedPos = advice.from
            inspectPiece = advice.piece
            validMoves = calculateValidMoves(advice.from)
            dangerousMoves = calculateDangerousMoves(advice.from, validMoves)
        }
    }

    fun updateRoundEvaluation() {
        if (winner != null) return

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
        val boardScore = evaluateBoardScore(board, PlayerColor.BLUE, currentSimState, currentDoctrine, moveCount)
        var percent = (100.0 / (1.0 + exp(-boardScore.toDouble() / 4800.0))).roundToInt()
        if (blueDistToDen <= 3) percent = max(percent, 85)
        if (blueDistToDen <= 1) percent = 98
        if (redDistToDen <= 2) percent = min(percent, 25)
        if (redDistToDen <= 1) percent = min(percent, 10)
        winAdvantagePercent = max(5, min(99, percent))

        computePlayerOptimalMove()

        val adv = optimalAdvice
        if (adv != null) {
            inspectPiece = adv.piece
        }
    }

    private fun scanThreatenedPieces(player: PlayerColor) {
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
            difficulty = aiDifficulty
        )
        return raws.map { CandidateMove(it.from, it.to, it.piece, it.score, buildAdvice(it, playerSide)) }
    }

    fun computePlayerOptimalMove() {
        val playerSide = if (isVsAI) PlayerColor.BLUE else currentTurn
        val raws = searchRawCandidates(
            boardState = board,
            playerSide = playerSide,
            state = currentSimState,
            history = history.toList(),
            doctrine = currentDoctrine,
            difficulty = aiDifficulty
        )
        val best = raws.firstOrNull()
        this.optimalAdvice = best?.let { buildAdvice(it, playerSide) }
    }

    fun evaluateAndTriggerAISkills() {
        if (!isVsAI || currentTurn != PlayerColor.RED || winner != null) return
        val blueDen = Position(8, 3)

        // 1. 🛡️ 守家绝技：仅当蓝方逼近 (dist <= 2) 且门前需要增援，且不拉回已兵临蓝穴的功城猛将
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
                activateShieldRecallSkill(PlayerColor.RED)
                return
            }
        }

        // 2. ❄️ 控场冰封
        if (redFreezeSkillCount > 0 && frozenPiecePos == null) {
            val playerNearRedDen = board.entries.firstOrNull { (pos, piece) ->
                piece.owner == PlayerColor.BLUE && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            if (playerNearRedDen != null || blueFrenzyRemainingTurns > 0) {
                activateFreezeSkill(PlayerColor.RED)
                return
            }
        }

        // 3. ✨ 逆袭越级：仅针对未被冰封且同媒介(水/陆)相邻的敌方强子
        if (redFrenzySkillCount > 0 && redFrenzyRemainingTurns == 0) {
            for ((redPos, redPiece) in board) {
                if (redPiece.owner == PlayerColor.RED && redPiece.type.rank <= 4 && redPos != frozenPiecePos) {
                    val redInRiver = getTileTypeAt(redPos) is TileType.River
                    val neighbors = listOf(
                        Position(redPos.row - 1, redPos.col),
                        Position(redPos.row + 1, redPos.col),
                        Position(redPos.row, redPos.col - 1),
                        Position(redPos.row, redPos.col + 1)
                    )
                    for (nPos in neighbors) {
                        if (nPos.row !in 0..8 || nPos.col !in 0..6) continue
                        val sameMedium = ((getTileTypeAt(nPos) is TileType.River) == redInRiver)
                        val bluePiece = board[nPos]
                        if (sameMedium && bluePiece != null && bluePiece.owner == PlayerColor.BLUE && bluePiece.type.rank >= 6) {
                            activateFrenzySkill(PlayerColor.RED)
                            return
                        }
                    }
                }
            }
        }
    }

    private fun commitAIChoice(rawCandidates: List<RawMoveCandidate>) {
        val first = rawCandidates.firstOrNull()
        if (first == null) {
            this.winner = PlayerColor.BLUE
            JungleSoundManager.getOrNull()?.playWin()
            return
        }

        val chosen = when (aiDifficulty) {
            AIDifficulty.HARD -> first
            AIDifficulty.MEDIUM -> {
                val topGroup = rawCandidates.filter { it.score >= first.score - 300 }
                topGroup.randomOrNull() ?: first
            }
            AIDifficulty.EASY -> {
                val topGroup = rawCandidates.filter { it.score >= first.score - 750 }
                topGroup.randomOrNull() ?: first
            }
        }

        this.makeMove(chosen.from, chosen.to)
    }

    fun triggerAIMove() {
        if (winner != null || currentTurn != PlayerColor.RED) return
        evaluateAndTriggerAISkills()
        val rawCandidates = searchRawCandidates(
            boardState = board,
            playerSide = PlayerColor.RED,
            state = currentSimState,
            history = history.toList(),
            doctrine = currentDoctrine,
            difficulty = aiDifficulty
        )
        this.isThinking = false
        commitAIChoice(rawCandidates)
    }

    fun getActionBadge(pos: Position, from: Position): String? {
        val movingPiece = board[from] ?: return null
        if (movingPiece.owner != PlayerColor.BLUE && isVsAI) return null
        if (!validMoves.contains(pos)) return null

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

            if (attacker.owner == PlayerColor.BLUE && state.blueFrenzyTurns > 0) return true
            if (attacker.owner == PlayerColor.RED && state.redFrenzyTurns > 0) return true

            if (toTile is TileType.Trap && toTile.owner == attacker.owner) return true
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
            val blueDen = Position(8, 3)
            val redDen = Position(0, 3)

            if (customBoard[redDen]?.owner == PlayerColor.BLUE) {
                return if (forPlayer == PlayerColor.BLUE) 1_000_000 else -1_000_000
            }
            if (customBoard[blueDen]?.owner == PlayerColor.RED) {
                return if (forPlayer == PlayerColor.RED) 1_000_000 else -1_000_000
            }

            val myDen = if (forPlayer == PlayerColor.RED) redDen else blueDen
            val enemyDen = if (forPlayer == PlayerColor.RED) blueDen else redDen
            val myTraps = if (forPlayer == PlayerColor.RED)
                setOf(Position(0, 2), Position(0, 4), Position(1, 3))
            else
                setOf(Position(8, 2), Position(8, 4), Position(7, 3))
            val enemyTraps = if (forPlayer == PlayerColor.RED)
                setOf(Position(8, 2), Position(8, 4), Position(7, 3))
            else
                setOf(Position(0, 2), Position(0, 4), Position(1, 3))

            fun pieceBaseValue(type: AnimalType): Int = when (type) {
                AnimalType.RAT -> 3800
                AnimalType.CAT -> 2000
                AnimalType.DOG -> 3000
                AnimalType.WOLF -> 4200
                AnimalType.LEOPARD -> 5800
                AnimalType.TIGER -> 8800
                AnimalType.LION -> 10000
                AnimalType.ELEPHANT -> 9200
            }

            var score = 0
            var myElephantPos: Position? = null
            var oppRatPos: Position? = null
            var oppElephantPos: Position? = null
            var myRatPos: Position? = null
            val isOpening = moveCount < 10

            for ((pos, piece) in customBoard) {
                if (piece.owner == forPlayer) {
                    if (piece.type == AnimalType.ELEPHANT) myElephantPos = pos
                    if (piece.type == AnimalType.RAT) myRatPos = pos
                } else {
                    if (piece.type == AnimalType.ELEPHANT) oppElephantPos = pos
                    if (piece.type == AnimalType.RAT) oppRatPos = pos
                }

                val isMine = (piece.owner == forPlayer)
                val baseVal = pieceBaseValue(piece.type)
                var posBonus = 0

                val targetDen = if (isMine) enemyDen else myDen
                val distToTarget = abs(pos.row - targetDen.row) + abs(pos.col - targetDen.col)

                posBonus += (12 - distToTarget) * 50

                if (distToTarget == 1) {
                    posBonus += 4000
                } else if (distToTarget == 2) {
                    posBonus += 1800
                } else if (distToTarget <= 3) {
                    posBonus += 700
                }

                if (piece.type == AnimalType.LION || piece.type == AnimalType.TIGER) {
                    if (pos.row == 2 || pos.row == 6) {
                        posBonus += 600
                        if (pos.col in listOf(1, 2, 4, 5)) posBonus += 700
                    }
                }

                if (piece.type == AnimalType.RAT && getTileTypeAt(pos) is TileType.River) {
                    posBonus += 750
                }

                if (isOpening) {
                    when (doctrine) {
                        StrategicDoctrine.LION_BLITZ -> if (piece.type == AnimalType.LION) posBonus += 80
                        StrategicDoctrine.TIGER_LEAP -> if (piece.type == AnimalType.TIGER) posBonus += 80
                        StrategicDoctrine.RAT_SUBMERGE -> if (piece.type == AnimalType.RAT) posBonus += 80
                        StrategicDoctrine.ELEPHANT_PUSH -> if (piece.type == AnimalType.ELEPHANT || piece.type == AnimalType.DOG) posBonus += 70
                        StrategicDoctrine.PACK_HUNT -> if (piece.type == AnimalType.WOLF || piece.type == AnimalType.LEOPARD) posBonus += 70
                    }
                }

                if (state.frozenPos == pos && state.frozenTurns > 0) {
                    posBonus -= 450
                }

                if (isMine) {
                    if (enemyTraps.contains(pos)) posBonus -= 3500
                    if (myTraps.contains(pos)) posBonus += 400
                    score += (baseVal + posBonus)
                } else {
                    if (myTraps.contains(pos)) posBonus -= 3500
                    if (enemyTraps.contains(pos)) posBonus += 400
                    score -= (baseVal + posBonus)
                }
            }

            if (myElephantPos != null && oppRatPos != null) {
                val dist = abs(myElephantPos.row - oppRatPos.row) + abs(myElephantPos.col - oppRatPos.col)
                if (getTileTypeAt(oppRatPos) !is TileType.River) {
                    if (dist == 1) score -= 5000
                    else if (dist == 2) score -= 2200
                }
            }
            if (myRatPos != null && oppElephantPos != null) {
                val dist = abs(myRatPos.row - oppElephantPos.row) + abs(myRatPos.col - oppElephantPos.col)
                if (getTileTypeAt(myRatPos) !is TileType.River) {
                    if (dist == 1) score += 5000
                    else if (dist == 2) score += 2200
                }
            }

            val myFrenzy = if (forPlayer == PlayerColor.BLUE) state.blueFrenzyTurns else state.redFrenzyTurns
            val oppFrenzy = if (forPlayer == PlayerColor.BLUE) state.redFrenzyTurns else state.blueFrenzyTurns
            if (myFrenzy > 0) score += 900
            if (oppFrenzy > 0) score -= 900

            return score
        }

        private fun getAllSimMovesForPlayer(boardState: Map<Position, Piece>, player: PlayerColor, state: SimState): List<SimMove> {
            val moves = mutableListOf<SimMove>()
            for ((pos, piece) in boardState) {
                if (piece.owner == player) {
                    val dests = calculateValidMovesOnBoard(boardState, pos, state)
                    for (dest in dests) {
                        val cap = boardState[dest]
                        val destTile = getTileTypeAt(dest)
                        val isWin = destTile is TileType.Den && destTile.owner != player
                        moves.add(SimMove(from = pos, to = dest, piece = piece, captured = cap, isWin = isWin))
                    }
                }
            }
            return moves
        }

        private fun orderSimMoves(moves: List<SimMove>, player: PlayerColor): List<SimMove> {
            val enemyDen = if (player == PlayerColor.BLUE) Position(0, 3) else Position(8, 3)
            return moves.sortedByDescending { m ->
                var s = 0
                if (m.isWin) s += 1_000_000
                if (m.captured != null) {
                    s += m.captured.type.rank * 1000 - m.piece.type.rank * 50
                }
                if ((m.piece.type == AnimalType.LION || m.piece.type == AnimalType.TIGER) &&
                    (abs(m.from.row - m.to.row) > 1 || abs(m.from.col - m.to.col) > 1)
                ) {
                    s += 3000
                }
                val distProgress = (abs(m.from.row - enemyDen.row) + abs(m.from.col - enemyDen.col)) -
                        (abs(m.to.row - enemyDen.row) + abs(m.to.col - enemyDen.col))
                s += distProgress * 30
                s
            }
        }

        private fun quiescenceSearch(
            boardState: Map<Position, Piece>,
            state: SimState,
            alpha: Int,
            beta: Int,
            player: PlayerColor,
            maxQDepth: Int,
            doctrine: StrategicDoctrine,
            moveCount: Int
        ): Int {
            var currentAlpha = alpha
            val standPat = evaluateBoardScore(boardState, player, state, doctrine, moveCount)
            if (standPat >= beta) return beta
            if (standPat > currentAlpha) currentAlpha = standPat
            if (maxQDepth <= 0) return standPat

            val allMoves = getAllSimMovesForPlayer(boardState, player, state)
            val tacticalMoves = allMoves.filter { it.captured != null || it.isWin }
            if (tacticalMoves.isEmpty()) return standPat

            val ordered = orderSimMoves(tacticalMoves, player)
            for (m in ordered) {
                if (m.isWin) return 900_000
                val nextBoard = boardState.toMutableMap()
                nextBoard.remove(m.from)
                nextBoard[m.to] = m.piece
                val nextState = advanceSimState(state, m.from, m.to, player, nextBoard)

                val score = -quiescenceSearch(
                    nextBoard, nextState, -beta, -currentAlpha,
                    player.opponent, maxQDepth - 1, doctrine, moveCount + 1
                )
                if (score >= beta) return beta
                if (score > currentAlpha) currentAlpha = score
            }
            return currentAlpha
        }

        private fun alphaBetaSearch(
            boardState: Map<Position, Piece>,
            state: SimState,
            depth: Int,
            alpha: Int,
            beta: Int,
            player: PlayerColor,
            doctrine: StrategicDoctrine,
            moveCount: Int,
            tt: MutableMap<Long, TTEntry>
        ): Int {
            if (depth <= 0) {
                return quiescenceSearch(boardState, state, alpha, beta, player, maxQDepth = 2, doctrine = doctrine, moveCount = moveCount)
            }

            val originalAlpha = alpha
            var currentAlpha = alpha
            var currentBeta = beta
            val key = JungleZobrist.computeHash(boardState, player, state)

            val cached = tt[key]
            if (cached != null && cached.depth >= depth) {
                when (cached.flag) {
                    TT_EXACT -> return cached.score
                    TT_LOWER -> currentAlpha = max(currentAlpha, cached.score)
                    TT_UPPER -> currentBeta = min(currentBeta, cached.score)
                }
                if (currentAlpha >= currentBeta) return cached.score
            }

            val allMoves = getAllSimMovesForPlayer(boardState, player, state)
            if (allMoves.isEmpty()) return -900_000

            val ordered = orderSimMoves(allMoves, player)
            var bestScore = -99_999_999
            for (m in ordered) {
                if (m.isWin) return 900_000 + depth
                val nextBoard = boardState.toMutableMap()
                nextBoard.remove(m.from)
                nextBoard[m.to] = m.piece
                val nextState = advanceSimState(state, m.from, m.to, player, nextBoard)

                val score = -alphaBetaSearch(
                    nextBoard, nextState, depth - 1,
                    -currentBeta, -currentAlpha, player.opponent,
                    doctrine, moveCount + 1, tt
                )
                if (score > bestScore) bestScore = score
                if (bestScore > currentAlpha) currentAlpha = bestScore
                if (currentAlpha >= currentBeta) break
            }

            if (abs(bestScore) < 800_000 && tt.size < 24_000) {
                val flag = when {
                    bestScore <= originalAlpha -> TT_UPPER
                    bestScore >= beta -> TT_LOWER
                    else -> TT_EXACT
                }
                tt[key] = TTEntry(depth, flag, bestScore)
            }
            return bestScore
        }

        private fun searchRawCandidates(
            boardState: Map<Position, Piece>,
            playerSide: PlayerColor,
            state: SimState,
            history: List<MoveRecord>,
            doctrine: StrategicDoctrine,
            difficulty: AIDifficulty
        ): List<RawMoveCandidate> {
            val enemyDen = if (playerSide == PlayerColor.BLUE) Position(0, 3) else Position(8, 3)
            val myDen = if (playerSide == PlayerColor.BLUE) Position(8, 3) else Position(0, 3)
            val myChokePoints: Set<Position> = if (playerSide == PlayerColor.BLUE) {
                setOf(Position(8, 2), Position(8, 4), Position(7, 3), Position(7, 2), Position(7, 4))
            } else {
                setOf(Position(0, 2), Position(0, 4), Position(1, 3), Position(1, 2), Position(1, 4))
            }
            val moveCount = history.count { !it.isSkillAction }
            val searchDepth = if (difficulty == AIDifficulty.HARD && boardState.size <= 12) 3 else 2
            val tt = HashMap<Long, TTEntry>(4096)

            data class Invader(val pos: Position, val piece: Piece, val dist: Int)
            val urgentHomeInvaders = mutableListOf<Invader>()
            for ((rPos, rPiece) in boardState) {
                if (rPiece.owner != playerSide) {
                    val dist = abs(rPos.row - myDen.row) + abs(rPos.col - myDen.col)
                    if (dist <= 2) {
                        urgentHomeInvaders.add(Invader(rPos, rPiece, dist))
                    }
                }
            }
            val isHomeUnderSiege = urgentHomeInvaders.isNotEmpty()
            val closestInvader = urgentHomeInvaders.minByOrNull { it.dist }

            var myElephantPos: Position? = null
            var oppRatPos: Position? = null
            for ((pos, piece) in boardState) {
                if (piece.owner == playerSide && piece.type == AnimalType.ELEPHANT) myElephantPos = pos
                if (piece.owner != playerSide && piece.type == AnimalType.RAT) oppRatPos = pos
            }
            val ratDistToMyElephant = if (myElephantPos != null && oppRatPos != null) {
                abs(myElephantPos.row - oppRatPos.row) + abs(myElephantPos.col - oppRatPos.col)
            } else 99
            val isOppRatInRiver = if (oppRatPos != null) getTileTypeAt(oppRatPos) is TileType.River else false

            val evaluatedMoves = mutableListOf<RawMoveCandidate>()

            for ((from, piece) in boardState) {
                if (piece.owner != playerSide) continue
                val moves = calculateValidMovesOnBoard(boardState, from, state)
                val isCurrentPieceUnderThreat = isPositionThreatened(from, piece, boardState, state)
                val dangerousSet = calculateDangerousMoves(boardState, from, moves, state)

                for (to in moves) {
                    if (to == enemyDen) {
                        return listOf(
                            RawMoveCandidate(
                                from = from, to = to, piece = piece, score = 10_000_000,
                                kind = AdviceKind.WIN, isWin = true
                            )
                        )
                    }

                    val simBoard1 = boardState.toMutableMap()
                    val captured1 = simBoard1[to]
                    simBoard1.remove(from)
                    simBoard1[to] = piece
                    val nextState1 = advanceSimState(state, from, to, playerSide, simBoard1)

                    val minimaxScore = -alphaBetaSearch(
                        simBoard1, nextState1, depth = searchDepth,
                        alpha = -9_999_999, beta = 9_999_999, player = playerSide.opponent,
                        doctrine = doctrine, moveCount = moveCount + 1, tt = tt
                    )

                    val oppMoves = getAllSimMovesForPlayer(simBoard1, playerSide.opponent, nextState1)
                    val bestOppMove = orderSimMoves(oppMoves, playerSide.opponent).firstOrNull()

                    val isDangerousDest = dangerousSet.contains(to)
                    val toTile = getTileTypeAt(to)
                    val curDist = abs(from.row - enemyDen.row) + abs(from.col - enemyDen.col)
                    val newDist = abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col)

                    var totalScore = minimaxScore
                    var kind = AdviceKind.RECOMMENDED
                    var paramType: AnimalType? = null
                    var isJumpRiver = false
                    var isEm = false
                    var isTr = false

                    if (isHomeUnderSiege && closestInvader != null) {
                        val inv = closestInvader
                        val curDistToDen = abs(from.row - myDen.row) + abs(from.col - myDen.col)
                        val newDistToDen = abs(to.row - myDen.row) + abs(to.col - myDen.col)
                        val curDistToInv = abs(from.row - inv.pos.row) + abs(from.col - inv.pos.col)
                        val newDistToInv = abs(to.row - inv.pos.row) + abs(to.col - inv.pos.col)

                        if (to == inv.pos) {
                            totalScore += if (isDangerousDest) 12000 else 25000
                            kind = AdviceKind.COUNTER_KILL
                            paramType = inv.piece.type
                            isEm = true
                        } else if ((to == myDen || myChokePoints.contains(to)) && (!isDangerousDest || inv.dist == 1)) {
                            totalScore += if (isDangerousDest) 7000 else 15000
                            kind = AdviceKind.BLOCK_GATE
                            paramType = inv.piece.type
                            isEm = true
                        } else if ((newDistToDen < curDistToDen || newDistToInv < curDistToInv) && !isDangerousDest) {
                            totalScore += 4500
                            kind = AdviceKind.FALL_BACK
                            paramType = inv.piece.type
                            isEm = true
                        }
                    } else if (isCurrentPieceUnderThreat && !isDangerousDest) {
                        totalScore += 5500 + piece.type.pieceValue / 2
                        isEm = true
                        kind = when {
                            toTile is TileType.River && piece.type == AnimalType.RAT -> AdviceKind.RAT_SWIM_EVADE
                            piece.type == AnimalType.RAT -> AdviceKind.RAT_FLEE
                            else -> AdviceKind.PIECE_RETREAT
                        }
                    } else if (isOppRatInRiver && oppRatPos != null && piece.type == AnimalType.RAT) {
                        val rPos = oppRatPos
                        if (to == rPos) {
                            totalScore += 14000
                            kind = AdviceKind.HUNT_RIVER_RAT
                        } else {
                            val curD = abs(from.row - rPos.row) + abs(from.col - rPos.col)
                            val newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                            if (newD < curD && !isDangerousDest) {
                                totalScore += 3200
                                kind = AdviceKind.UNDERWATER_PURSUIT
                            }
                        }
                    } else if (ratDistToMyElephant <= 2 && oppRatPos != null) {
                        val rPos = oppRatPos
                        if (piece.type != AnimalType.ELEPHANT && to == rPos) {
                            totalScore += 18000
                            kind = AdviceKind.PROTECT_ELEPHANT
                        } else if (ratDistToMyElephant == 1 && piece.type == AnimalType.ELEPHANT) {
                            val newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                            if (newD > 1 && !isDangerousDest) {
                                totalScore += 15000
                                kind = AdviceKind.ELEPHANT_ESCAPE
                            }
                        } else if (ratDistToMyElephant == 2 && piece.type != AnimalType.ELEPHANT) {
                            val curD = abs(from.row - rPos.row) + abs(from.col - rPos.col)
                            val newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                            if (newD < curD && !isDangerousDest) {
                                totalScore += 3500
                                kind = AdviceKind.FLANK_RAT
                            }
                        }
                    } else if (captured1 != null) {
                        paramType = captured1.type
                        val netProfit = captured1.type.pieceValue - piece.type.pieceValue
                        if (isDangerousDest) {
                            if (netProfit > 0) {
                                kind = AdviceKind.PROFITABLE_TRADE
                                isTr = true
                            } else {
                                totalScore -= 6000
                                kind = AdviceKind.BAD_TRADE
                            }
                        } else {
                            isJumpRiver = (piece.type == AnimalType.LION || piece.type == AnimalType.TIGER) &&
                                    (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)
                            kind = AdviceKind.FREE_CAPTURE
                        }
                    } else if (newDist < curDist && !isDangerousDest) {
                        kind = if (newDist <= 2) AdviceKind.ASSAULT_DEN else AdviceKind.APPROACH_DEN
                    }

                    val repPenalty = calculateRepetitionPenalty(
                        history = history,
                        from = from,
                        to = to,
                        piece = piece,
                        isUnderThreat = isCurrentPieceUnderThreat,
                        isCapture = captured1 != null
                    )
                    totalScore -= repPenalty

                    evaluatedMoves.add(
                        RawMoveCandidate(
                            from = from, to = to, piece = piece, score = totalScore,
                            kind = kind, paramType = paramType, bestOppType = bestOppMove?.piece?.type,
                            isJumpRiver = isJumpRiver, isEmergency = isEm, isWin = false, isTrade = isTr
                        )
                    )
                }
            }

            return evaluatedMoves.sortedByDescending { it.score }
        }
    }
}
