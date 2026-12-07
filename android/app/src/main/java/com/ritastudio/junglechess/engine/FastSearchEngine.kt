package com.ritastudio.junglechess.engine

import com.ritastudio.junglechess.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private object FastSearchTables {
    // 0 = land, 1 = river, 2 = blueTrap, 3 = redTrap, 4 = blueDen, 5 = redDen
    val tiles: IntArray = IntArray(63).also { t ->
        for (r in 3..5) {
            for (c in intArrayOf(1, 2, 4, 5)) {
                t[r * 7 + c] = 1
            }
        }
        for (sq in intArrayOf(8 * 7 + 2, 8 * 7 + 4, 7 * 7 + 3)) t[sq] = 2
        for (sq in intArrayOf(0 * 7 + 2, 0 * 7 + 4, 1 * 7 + 3)) t[sq] = 3
        t[8 * 7 + 3] = 4
        t[0 * 7 + 3] = 5
    }

    // 统一子力分值表 (与 AnimalType.pieceValue * 10 完全对称)
    val rankValues = intArrayOf(0, 3800, 2100, 3100, 4300, 5800, 8500, 10000, 9200)

    const val BLUE_DEN_SQ = 8 * 7 + 3 // 59
    const val RED_DEN_SQ = 0 * 7 + 3  // 3
    const val BLUE_CHOKE_SQ = 7 * 7 + 3 // 52
    const val RED_CHOKE_SQ = 1 * 7 + 3  // 10

    val dist: IntArray = IntArray(63 * 63).also { d ->
        for (a in 0 until 63) {
            val ar = a / 7
            val ac = a % 7
            for (b in 0 until 63) {
                val br = b / 7
                val bc = b % 7
                d[a * 63 + b] = abs(ar - br) + abs(ac - bc)
            }
        }
    }

    val adj: IntArray = IntArray(63 * 4) { -1 }.also { a ->
        val dr = intArrayOf(-1, 1, 0, 0)
        val dc = intArrayOf(0, 0, -1, 1)
        for (sq in 0 until 63) {
            val r = sq / 7
            val c = sq % 7
            for (d in 0 until 4) {
                val nr = r + dr[d]
                val nc = c + dc[d]
                if (nr in 0..8 && nc in 0..6) {
                    a[sq * 4 + d] = nr * 7 + nc
                }
            }
        }
    }

    val dirStep = intArrayOf(-7, 7, -1, 1)

    val zobristPieces: LongArray = LongArray(63 * 16).also { arr ->
        var seed = 0x5A17F00DBADC0FFEL
        for (i in arr.indices) {
            seed += -0x61c8864680b583ebL
            var z = seed
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            arr[i] = z xor (z ushr 31)
        }
    }

    const val ZOBRIST_TURN = -0x2e4ab5cd2e6d12fdL
    val zobristFrozen: LongArray = LongArray(64).also { arr ->
        var s = 0x369DEA0F31A53F85L
        for (i in arr.indices) {
            s += -0x61c8864680b583ebL
            var z = s
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            arr[i] = z xor (z ushr 31)
        }
    }
    val zobristFrenzy = longArrayOf(
        0x1111222233334444L,
        0x5555666677778888L,
        -0x6666555544443334L,
        -0x222211110000FFFFL,
        0x2468ACE013579BDFL,
        -0x0123456789ABCDEFL
    )
}

internal data class FastRootResult(
    val fromSq: Int,
    val toSq: Int,
    val score: Int,
    val pv1From: Int,
    val pv1To: Int,
    val pv2From: Int,
    val pv2To: Int
)

internal class FastSearchEngine private constructor(
    boardMap: Map<Position, Piece>,
    state: SimState,
    repHashes: List<Long> = emptyList(),
    private val shouldCancel: (() -> Boolean)? = null
) {
    companion object {
        const val INF = 2_000_000
        const val WIN_SCORE = 900_000
        const val MATE_THRESHOLD = 850_000
        const val MAX_PLY = 32
        const val TT_SIZE = 1 shl 16
        const val TT_MASK = TT_SIZE - 1

        fun evaluateStaticBoard(
            customBoard: Map<Position, Piece>,
            forPlayer: PlayerColor,
            state: SimState
        ): Int {
            val engine = FastSearchEngine(customBoard, state)
            return engine.evaluate(if (forPlayer == PlayerColor.BLUE) 0 else 1)
        }

        fun searchRoot(
            boardMap: Map<Position, Piece>,
            playerSide: PlayerColor,
            state: SimState,
            difficulty: AIDifficulty,
            repetitionHashes: List<Long>,
            isPlayerHint: Boolean,
            shouldCancel: (() -> Boolean)? = null,
            levelConfig: LevelSearchConfig? = null
        ): List<FastRootResult> {
            val s = FastSearchEngine(boardMap, state, repetitionHashes, shouldCancel)
            val side = if (playerSide == PlayerColor.BLUE) 0 else 1
            s.rootSide = side
            s.contempt = when {
                isPlayerHint -> 240
                levelConfig != null -> levelConfig.contempt
                difficulty == AIDifficulty.HARD -> 320
                else -> 120
            }
            val rootHash = s.fullNodeHash(side)
            s.pathHashes[0] = rootHash

            val rootCount = s.genMoves(ply = 0, side = side, capturesOnly = false, qDepth = 0)
            if (rootCount == 0) return emptyList()

            val totalPieces = boardMap.size
            val targetMaxDepth: Int
            val minDepth: Int
            val budgetMs: Long
            if (isPlayerHint) {
                targetMaxDepth = if (totalPieces <= 10) 9 else if (totalPieces <= 13) 8 else 7
                minDepth = 4
                budgetMs = 680L
                s.maxQDepth = 5
            } else if (levelConfig != null) {
                targetMaxDepth = when {
                    levelConfig.level >= 35 && totalPieces <= 10 -> 9
                    levelConfig.level >= 32 && totalPieces <= 13 -> max(levelConfig.maxDepth, 8)
                    else -> levelConfig.maxDepth
                }
                minDepth = levelConfig.minDepth
                budgetMs = levelConfig.budgetMs
                s.maxQDepth = levelConfig.qDepth
            } else {
                when (difficulty) {
                    AIDifficulty.EASY -> {
                        targetMaxDepth = if (totalPieces <= 10) 4 else 3
                        minDepth = 3
                        budgetMs = 300L
                        s.maxQDepth = 3
                    }
                    AIDifficulty.MEDIUM -> {
                        targetMaxDepth = if (totalPieces <= 10) 6 else 5
                        minDepth = 4
                        budgetMs = 600L
                        s.maxQDepth = 4
                    }
                    AIDifficulty.HARD -> {
                        targetMaxDepth = if (totalPieces <= 10) 9 else if (totalPieces <= 14) 8 else 7
                        minDepth = 4
                        budgetMs = 1250L
                        s.maxQDepth = 5
                    }
                }
            }
            s.minCompletedDepth = minDepth
            s.deadlineNs = System.nanoTime() + budgetMs * 1_000_000L

            var rootMoves = IntArray(rootCount)
            s.scoreAndOrderMoves(ply = 0, count = rootCount, side = side, ttMove = 0)
            for (i in 0 until rootCount) {
                rootMoves[i] = s.pickBestMove(ply = 0, startIdx = i, count = rootCount)
            }

            val enemyDen = if (side == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ
            var prevBestScore = 0
            var lastCompletedOrder = rootMoves.copyOf()
            var lastCompletedScores = IntArray(rootCount)
            var lastCompletedPV1 = IntArray(rootCount)
            var lastCompletedPV2 = IntArray(rootCount)

            for (depth in 1..targetMaxDepth) {
                if (shouldCancel?.invoke() == true) break
                s.currentRootDepth = depth
                s.aborted = false

                val curScores = IntArray(rootCount) { -INF }
                val curPV1 = IntArray(rootCount)
                val curPV2 = IntArray(rootCount)

                val fullSearchStrength = if (isPlayerHint) true else (levelConfig?.let { it.maxDepth >= 5 } ?: (difficulty != AIDifficulty.EASY))
                val useAspiration = fullSearchStrength && depth >= 4
                var aspDelta = 450
                var alpha = if (useAspiration) prevBestScore - aspDelta else -INF
                var beta = if (useAspiration) prevBestScore + aspDelta else INF

                var completedIteration = false
                while (true) {
                    var iterAlpha = alpha
                    var failHigh = false
                    var bestRootScore = -INF
                    var stepOk = true

                    for (i in 0 until rootCount) {
                        val m = rootMoves[i]
                        val toSq = (m ushr 6) and 0x3F
                        if (toSq == enemyDen) {
                            curScores[i] = WIN_SCORE - 1
                            curPV1[i] = 0
                            curPV2[i] = 0
                            if (curScores[i] > bestRootScore) bestRootScore = curScores[i]
                            if (curScores[i] > iterAlpha) iterAlpha = curScores[i]
                            continue
                        }

                        val fromSq = m and 0x3F
                        val savedHash = s.boardHash
                        val savedFrozenSq = s.frozenSq
                        val savedFrozenTurns = s.frozenTurns
                        val savedBlueFrenzy = s.blueFrenzy
                        val savedRedFrenzy = s.redFrenzy
                        val captured = s.board[toSq]

                        s.applySearchMove(fromSq, toSq, side)
                        val childRepCount = s.gameHashCounts[s.fullNodeHash(1 - side)] ?: 0
                        s.pvLen[1] = 0
                        val usePvs = if (isPlayerHint) true else (levelConfig?.let { it.maxDepth >= 4 } ?: (difficulty != AIDifficulty.EASY))
                        val rawSc: Int = if (!usePvs || i == 0) {
                            -s.negaMax(1, depth - 1, -beta, -iterAlpha, 1 - side, allowNull = true)
                        } else {
                            var z = -s.negaMax(1, depth - 1, -iterAlpha - 1, -iterAlpha, 1 - side, allowNull = true)
                            if (!s.aborted && z > iterAlpha && z < beta) {
                                z = -s.negaMax(1, depth - 1, -beta, -iterAlpha, 1 - side, allowNull = true)
                            }
                            z
                        }
                        s.revertSearchMove(fromSq, toSq, captured, savedFrozenSq, savedFrozenTurns, savedBlueFrenzy, savedRedFrenzy, savedHash)

                        if (s.aborted) {
                            stepOk = false
                            break
                        }
                        val sc = if (childRepCount >= 1 && rawSc > -500 && rawSc < MATE_THRESHOLD) rawSc - 240 else rawSc
                        curScores[i] = sc
                        curPV1[i] = if (s.pvLen[1] >= 1) s.pvTable[MAX_PLY] else 0
                        curPV2[i] = if (s.pvLen[1] >= 2) s.pvTable[MAX_PLY + 1] else 0
                        if (sc > bestRootScore) bestRootScore = sc
                        if (sc > iterAlpha) iterAlpha = sc
                        if (useAspiration && iterAlpha >= beta) {
                            failHigh = true
                            break
                        }
                    }

                    if (!stepOk) break

                    if (useAspiration && (bestRootScore <= alpha || failHigh)) {
                        if (aspDelta >= 3000) {
                            alpha = -INF
                            beta = INF
                        } else {
                            aspDelta *= 3
                            if (bestRootScore <= alpha) alpha = max(-INF, bestRootScore - aspDelta)
                            if (failHigh) beta = min(INF, bestRootScore + aspDelta)
                        }
                        continue
                    }

                    completedIteration = true
                    prevBestScore = bestRootScore
                    break
                }

                if (!completedIteration) break

                val orderIndices = (0 until rootCount).sortedByDescending { curScores[it] }
                lastCompletedOrder = IntArray(rootCount) { rootMoves[orderIndices[it]] }
                lastCompletedScores = IntArray(rootCount) { curScores[orderIndices[it]] }
                lastCompletedPV1 = IntArray(rootCount) { curPV1[orderIndices[it]] }
                lastCompletedPV2 = IntArray(rootCount) { curPV2[orderIndices[it]] }
                rootMoves = lastCompletedOrder.copyOf()

                if (abs(prevBestScore) >= MATE_THRESHOLD) break
                if (System.nanoTime() >= s.deadlineNs && depth >= minDepth) break
            }

            return (0 until rootCount).map { idx ->
                val m = lastCompletedOrder[idx]
                val pv1 = lastCompletedPV1[idx]
                val pv2 = lastCompletedPV2[idx]
                FastRootResult(
                    fromSq = m and 0x3F,
                    toSq = (m ushr 6) and 0x3F,
                    score = lastCompletedScores[idx],
                    pv1From = pv1 and 0x3F,
                    pv1To = (pv1 ushr 6) and 0x3F,
                    pv2From = pv2 and 0x3F,
                    pv2To = (pv2 ushr 6) and 0x3F
                )
            }
        }
    }

    private val board = IntArray(63)
    private var boardHash = 0L
    private var frozenSq = -1
    private var frozenTurns = 0
    private var blueFrenzy = 0
    private var redFrenzy = 0

    // 无装箱原始数组置换表
    private val ttHash = LongArray(TT_SIZE)
    private val ttDepth = IntArray(TT_SIZE) { -1 }
    private val ttScore = IntArray(TT_SIZE)
    private val ttFlag = ByteArray(TT_SIZE)
    private val ttBestMove = IntArray(TT_SIZE)

    private val killers = IntArray(MAX_PLY * 2)
    private val history = IntArray(2 * 63 * 63)
    private val moveBuf = IntArray((MAX_PLY + 4) * 128)
    private val scoreBuf = IntArray((MAX_PLY + 4) * 128)
    private val pvTable = IntArray(MAX_PLY * MAX_PLY)
    private val pvLen = IntArray(MAX_PLY)

    private val pathHashes = LongArray(MAX_PLY + 4)
    private val gameHashCounts = HashMap<Long, Int>(repHashes.size + 4)

    private var nodes = 0
    private var rootSide = 0
    private var contempt = 0
    private var maxQDepth = 5
    private var deadlineNs = 0L
    private var minCompletedDepth = 4
    private var currentRootDepth = 1
    private var aborted = false

    init {
        for ((pos, piece) in boardMap) {
            val sq = pos.row * 7 + pos.col
            val value = (if (piece.owner == PlayerColor.BLUE) 1 else -1) * piece.type.rank
            board[sq] = value
            boardHash = boardHash xor pieceZKey(sq, value)
        }
        val f = state.frozenPos
        if (f != null && state.frozenTurns > 0) {
            val sq = f.row * 7 + f.col
            if (board[sq] != 0) {
                frozenSq = sq
                frozenTurns = state.frozenTurns
            }
        }
        blueFrenzy = state.blueFrenzyTurns.coerceIn(0, 2)
        redFrenzy = state.redFrenzyTurns.coerceIn(0, 2)
        for (h in repHashes) {
            gameHashCounts[h] = (gameHashCounts[h] ?: 0) + 1
        }
    }

    private fun pieceZKey(sq: Int, piece: Int): Long {
        val pIdx = if (piece > 0) (piece - 1) else (8 + (-piece - 1))
        return FastSearchTables.zobristPieces[sq * 16 + pIdx]
    }

    private fun fullNodeHash(side: Int): Long {
        var h = boardHash
        if (side == 1) h = h xor FastSearchTables.ZOBRIST_TURN
        if (frozenTurns > 0 && frozenSq >= 0) h = h xor FastSearchTables.zobristFrozen[frozenSq]
        if (blueFrenzy > 0) h = h xor FastSearchTables.zobristFrenzy[blueFrenzy]
        if (redFrenzy > 0) h = h xor FastSearchTables.zobristFrenzy[3 + redFrenzy]
        return h
    }

    private fun canCapturePiece(attPiece: Int, fromSq: Int, toSq: Int, targetPiece: Int): Boolean {
        if (targetPiece == 0) return true
        val attSide = if (attPiece > 0) 0 else 1
        val defSide = if (targetPiece > 0) 0 else 1
        if (attSide == defSide) return false

        val fromTile = FastSearchTables.tiles[fromSq]
        val toTile = FastSearchTables.tiles[toSq]
        if ((fromTile == 1) != (toTile == 1)) return false

        val myTrapType = if (attSide == 0) 2 else 3
        if (toTile == myTrapType) return true

        val frenzy = if (attSide == 0) blueFrenzy > 0 else redFrenzy > 0
        val enemyTrapType = if (attSide == 0) 3 else 2
        if (fromTile == enemyTrapType) return frenzy

        if (frenzy) return true

        val attRank = abs(attPiece)
        val defRank = abs(targetPiece)
        if (attRank == 1 && defRank == 8) return true
        if (attRank == 8 && defRank == 1) return false
        return attRank >= defRank
    }

    // 返回打包结果：(bestVal shl 8) or ((bestPiece + 16) and 0xFF)
    private fun minAttackerPacked(sq: Int, assumedTargetPiece: Int, attackerSide: Int, ignoreSq: Int): Long {
        var bestVal = Int.MAX_VALUE
        var bestPiece = 0
        val sqIsRiver = (FastSearchTables.tiles[sq] == 1)
        val attackerSign = if (attackerSide == 0) 1 else -1

        for (d in 0 until 4) {
            val adj = FastSearchTables.adj[sq * 4 + d]
            if (adj < 0) continue
            if (FastSearchTables.tiles[adj] == 1) {
                if (adj != ignoreSq) {
                    val p = board[adj]
                    if (p != 0 && (if (p > 0) 0 else 1) == attackerSide && !(frozenTurns > 0 && frozenSq == adj)) {
                        if (sqIsRiver && canCapturePiece(p, adj, sq, assumedTargetPiece)) {
                            val v = FastSearchTables.rankValues[abs(p)]
                            if (v < bestVal) { bestVal = v; bestPiece = p }
                        }
                    }
                }
                if (!sqIsRiver) {
                    val step = FastSearchTables.dirStep[d]
                    var cur = adj
                    var blocked = false
                    while (cur in 0..62 && FastSearchTables.tiles[cur] == 1) {
                        if (cur != ignoreSq && board[cur] != 0) {
                            blocked = true
                            break
                        }
                        cur += step
                    }
                    if (!blocked && cur in 0..62 && cur != ignoreSq) {
                        val jumper = board[cur]
                        if (jumper * attackerSign > 0 && !(frozenTurns > 0 && frozenSq == cur)) {
                            val r = abs(jumper)
                            if ((r == 6 || r == 7) && canCapturePiece(jumper, cur, sq, assumedTargetPiece)) {
                                val v = FastSearchTables.rankValues[r]
                                if (v < bestVal) { bestVal = v; bestPiece = jumper }
                            }
                        }
                    }
                }
            } else if (adj != ignoreSq) {
                val p = board[adj]
                if (p * attackerSign > 0 && !(frozenTurns > 0 && frozenSq == adj)) {
                    if (canCapturePiece(p, adj, sq, assumedTargetPiece)) {
                        val v = FastSearchTables.rankValues[abs(p)]
                        if (v < bestVal) { bestVal = v; bestPiece = p }
                    }
                }
            }
        }
        return (bestVal.toLong() shl 8) or ((bestPiece + 16).toLong() and 0xFFL)
    }

    private fun minAttackerVal(sq: Int, assumedTargetPiece: Int, attackerSide: Int, ignoreSq: Int): Int {
        return (minAttackerPacked(sq, assumedTargetPiece, attackerSide, ignoreSq) shr 8).toInt()
    }

    private fun genMoves(ply: Int, side: Int, capturesOnly: Boolean, qDepth: Int): Int {
        val base = ply * 128
        var count = 0
        val sideSign = if (side == 0) 1 else -1
        val ownDen = if (side == 0) FastSearchTables.BLUE_DEN_SQ else FastSearchTables.RED_DEN_SQ
        val enemyDen = if (side == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ
        val enemyTrapType = if (side == 0) 3 else 2

        for (sq in 0 until 63) {
            val p = board[sq]
            if (p * sideSign <= 0) continue
            if (frozenTurns > 0 && frozenSq == sq) continue
            val rank = abs(p)

            for (d in 0 until 4) {
                val adj = FastSearchTables.adj[sq * 4 + d]
                if (adj < 0) continue
                var dest = adj
                if (FastSearchTables.tiles[adj] == 1) {
                    if (rank == 1) {
                        dest = adj
                    } else if (rank == 6 || rank == 7) {
                        val step = FastSearchTables.dirStep[d]
                        var cur = adj
                        var blocked = false
                        while (cur in 0..62 && FastSearchTables.tiles[cur] == 1) {
                            if (board[cur] != 0) {
                                blocked = true
                                break
                            }
                            cur += step
                        }
                        if (blocked || cur !in 0..62) continue
                        dest = cur
                    } else {
                        continue
                    }
                }

                if (dest == ownDen) continue
                val target = board[dest]
                if (target != 0) {
                    if (!canCapturePiece(p, sq, dest, target)) continue
                } else if (capturesOnly) {
                    val isWin = (dest == enemyDen)
                    val isSafeTrapCheck = (qDepth < 2 && FastSearchTables.tiles[dest] == enemyTrapType &&
                        minAttackerVal(dest, p, 1 - side, sq) == Int.MAX_VALUE)
                    if (!isWin && !isSafeTrapCheck) continue
                }

                moveBuf[base + count] = sq or (dest shl 6)
                count++
            }
        }
        return count
    }

    private fun scoreAndOrderMoves(ply: Int, count: Int, side: Int, ttMove: Int) {
        val base = ply * 128
        val enemyDen = if (side == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ
        val myDen = if (side == 0) FastSearchTables.BLUE_DEN_SQ else FastSearchTables.RED_DEN_SQ
        val k1 = killers[ply * 2]
        val k2 = killers[ply * 2 + 1]

        for (i in 0 until count) {
            val m = moveBuf[base + i]
            if (m == ttMove) {
                scoreBuf[base + i] = 3_000_000
                continue
            }
            val fromSq = m and 0x3F
            val toSq = (m ushr 6) and 0x3F
            if (toSq == enemyDen) {
                scoreBuf[base + i] = 2_500_000
                continue
            }
            val cap = board[toSq]
            val att = board[fromSq]
            var s: Int
            if (cap != 0) {
                val vicVal = FastSearchTables.rankValues[abs(cap)]
                val attVal = FastSearchTables.rankValues[abs(att)]
                val oppRecap = minAttackerVal(toSq, att, 1 - side, fromSq)
                s = if (oppRecap == Int.MAX_VALUE || vicVal >= attVal) {
                    1_200_000 + vicVal * 10 - attVal / 10
                } else {
                    -200_000 + (vicVal - attVal)
                }
                if (FastSearchTables.dist[toSq * 63 + myDen] <= 2) s += 250_000
            } else {
                s = when (m) {
                    k1 -> 600_000
                    k2 -> 550_000
                    else -> {
                        var h = min(400_000, history[(side * 63 + fromSq) * 63 + toSq])
                        if (FastSearchTables.tiles[toSq] == (if (side == 0) 3 else 2)) h += 80_000
                        val jumpDist = FastSearchTables.dist[fromSq * 63 + toSq]
                        if (jumpDist > 1) h += 30_000
                        h + (FastSearchTables.dist[fromSq * 63 + enemyDen] - FastSearchTables.dist[toSq * 63 + enemyDen]) * 400
                    }
                }
            }
            scoreBuf[base + i] = s
        }
    }

    private fun pickBestMove(ply: Int, startIdx: Int, count: Int): Int {
        val base = ply * 128
        var bestIdx = startIdx
        var bestScore = scoreBuf[base + startIdx]
        var j = startIdx + 1
        while (j < count) {
            if (scoreBuf[base + j] > bestScore) {
                bestScore = scoreBuf[base + j]
                bestIdx = j
            }
            j++
        }
        if (bestIdx != startIdx) {
            val tm = moveBuf[base + startIdx]
            moveBuf[base + startIdx] = moveBuf[base + bestIdx]
            moveBuf[base + bestIdx] = tm
            val ts = scoreBuf[base + startIdx]
            scoreBuf[base + startIdx] = scoreBuf[base + bestIdx]
            scoreBuf[base + bestIdx] = ts
        }
        return moveBuf[base + startIdx]
    }

    private fun applySearchMove(fromSq: Int, toSq: Int, side: Int) {
        val moving = board[fromSq]
        val captured = board[toSq]
        boardHash = boardHash xor pieceZKey(fromSq, moving)
        if (captured != 0) boardHash = boardHash xor pieceZKey(toSq, captured)
        boardHash = boardHash xor pieceZKey(toSq, moving)
        board[fromSq] = 0
        board[toSq] = moving

        if (side == 0 && blueFrenzy > 0) blueFrenzy--
        if (side == 1 && redFrenzy > 0) redFrenzy--

        if (frozenTurns > 0 && frozenSq >= 0) {
            if (board[frozenSq] == 0 || toSq == frozenSq) {
                frozenSq = -1
                frozenTurns = 0
            } else if ((if (board[frozenSq] > 0) 0 else 1) == side) {
                frozenTurns--
                if (frozenTurns <= 0) frozenSq = -1
            }
        }
    }

    private fun revertSearchMove(
        fromSq: Int, toSq: Int, captured: Int,
        savedFrozenSq: Int, savedFrozenTurns: Int,
        savedBlueFrenzy: Int, savedRedFrenzy: Int, savedHash: Long
    ) {
        val moving = board[toSq]
        board[fromSq] = moving
        board[toSq] = captured
        frozenSq = savedFrozenSq
        frozenTurns = savedFrozenTurns
        blueFrenzy = savedBlueFrenzy
        redFrenzy = savedRedFrenzy
        boardHash = savedHash
    }

    private fun evaluate(sideToMove: Int): Int {
        if (board[FastSearchTables.RED_DEN_SQ] > 0) return if (sideToMove == 0) WIN_SCORE else -WIN_SCORE
        if (board[FastSearchTables.BLUE_DEN_SQ] < 0) return if (sideToMove == 1) WIN_SCORE else -WIN_SCORE

        var blueCount = 0
        var redCount = 0
        var blueEleSq = -1
        var redEleSq = -1
        var blueRatSq = -1
        var redRatSq = -1
        var blueDistMin = 99
        var redDistMin = 99

        for (sq in 0 until 63) {
            val p = board[sq]
            if (p == 0) continue
            val r = abs(p)
            if (p > 0) {
                blueCount++
                if (r == 8) blueEleSq = sq else if (r == 1) blueRatSq = sq
                val d = FastSearchTables.dist[sq * 63 + FastSearchTables.RED_DEN_SQ]
                if (d < blueDistMin) blueDistMin = d
            } else {
                redCount++
                if (r == 8) redEleSq = sq else if (r == 1) redRatSq = sq
                val d = FastSearchTables.dist[sq * 63 + FastSearchTables.BLUE_DEN_SQ]
                if (d < redDistMin) redDistMin = d
            }
        }

        if (blueCount == 0) return if (sideToMove == 1) WIN_SCORE else -WIN_SCORE
        if (redCount == 0) return if (sideToMove == 0) WIN_SCORE else -WIN_SCORE

        val totalPieces = blueCount + redCount
        val endgameBoost = max(0, 16 - totalPieces)
        val progressWeight = 135 + endgameBoost * 18

        var blueScore = 0
        var redScore = 0
        var blueNearMyDenCount = 0
        var redNearMyDenCount = 0
        var blueMobility = 0
        var redMobility = 0

        for (sq in 0 until 63) {
            val p = board[sq]
            if (p == 0) continue
            val owner = if (p > 0) 0 else 1
            val opp = 1 - owner
            val r = abs(p)
            val isFrozenHere = (frozenTurns > 0 && frozenSq == sq)
            val value = FastSearchTables.rankValues[r]
            var ps = value

            if (r == 1) {
                val oppHasEle = if (owner == 0) redEleSq >= 0 else blueEleSq >= 0
                if (oppHasEle) ps += 550
            }

            val enemyDen = if (owner == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ
            val myDen = if (owner == 0) FastSearchTables.BLUE_DEN_SQ else FastSearchTables.RED_DEN_SQ
            val enemyTrapType = if (owner == 0) 3 else 2
            val distToEnemyDen = FastSearchTables.dist[sq * 63 + enemyDen]
            val distToMyDen = FastSearchTables.dist[sq * 63 + myDen]

            if (distToMyDen <= 3) {
                if (owner == 0) blueNearMyDenCount++ else redNearMyDenCount++
            }

            if (r >= 5 || totalPieces <= 8) {
                ps += max(0, 12 - distToEnemyDen) * progressWeight
            } else {
                ps += max(0, 11 - distToEnemyDen) * 55
            }

            val attPacked = minAttackerPacked(sq, p, opp, -1)
            val attMin = (attPacked shr 8).toInt()
            val attPiece = ((attPacked and 0xFFL).toInt()) - 16
            val defended = (attPiece != 0) && (minAttackerVal(sq, attPiece, owner, -1) < Int.MAX_VALUE)

            if (FastSearchTables.tiles[sq] == enemyTrapType) {
                ps += if (attMin == Int.MAX_VALUE) 4600 else -(value * 70 / 100)
            } else {
                if (distToEnemyDen == 2) ps += 850
                if (attMin < Int.MAX_VALUE) {
                    val risk = when {
                        !defended -> value
                        attMin < value -> value - attMin
                        else -> 75
                    }
                    val penaltyPct = if (sideToMove == opp) 62 else 20
                    ps -= risk * penaltyPct / 100
                }
            }

            if (r == 6 || r == 7) {
                for (d in 0 until 4) {
                    val adj = FastSearchTables.adj[sq * 4 + d]
                    if (adj >= 0 && FastSearchTables.tiles[adj] == 1) {
                        val step = FastSearchTables.dirStep[d]
                        var cur = adj
                        var blocked = false
                        while (cur in 0..62 && FastSearchTables.tiles[cur] == 1) {
                            if (board[cur] != 0) { blocked = true; break }
                            cur += step
                        }
                        if (!blocked && cur in 0..62) {
                            val forwardDelta = FastSearchTables.dist[sq * 63 + enemyDen] - FastSearchTables.dist[cur * 63 + enemyDen]
                            if (forwardDelta > 0) ps += 95
                        }
                    }
                }
            }

            if (r == 1 && FastSearchTables.tiles[sq] == 1) {
                ps += 220
            }

            if (!isFrozenHere) {
                var mCount = 0
                for (d in 0 until 4) {
                    val adj = FastSearchTables.adj[sq * 4 + d]
                    if (adj < 0) continue
                    val tile = FastSearchTables.tiles[adj]
                    if (tile == 1) {
                        if (r == 1 || r == 6 || r == 7) mCount++
                    } else if (adj != myDen) {
                        val t = board[adj]
                        if (t == 0 || (if (t > 0) 0 else 1) != owner) mCount++
                    }
                }
                if (owner == 0) blueMobility += mCount else redMobility += mCount
            }

            if (owner == 0) blueScore += ps else redScore += ps
        }

        if (blueEleSq >= 0 && redRatSq >= 0 && !(frozenTurns > 0 && frozenSq == redRatSq) && FastSearchTables.tiles[redRatSq] != 1) {
            if (FastSearchTables.dist[blueEleSq * 63 + redRatSq] == 2) blueScore -= 260
        }
        if (redEleSq >= 0 && blueRatSq >= 0 && !(frozenTurns > 0 && frozenSq == blueRatSq) && FastSearchTables.tiles[blueRatSq] != 1) {
            if (FastSearchTables.dist[redEleSq * 63 + blueRatSq] == 2) redScore -= 260
        }

        if (redDistMin <= 4) {
            blueScore += blueNearMyDenCount * 280
            if (board[FastSearchTables.BLUE_CHOKE_SQ] > 0) blueScore += 420
        }
        if (blueDistMin <= 4) {
            redScore += redNearMyDenCount * 280
            if (board[FastSearchTables.RED_CHOKE_SQ] < 0) redScore += 420
        }

        blueScore += blueMobility * 18
        redScore += redMobility * 18
        if (redMobility <= 2) blueScore += (3 - redMobility) * 280
        if (blueMobility <= 2) redScore += (3 - blueMobility) * 280

        if (blueFrenzy > 0) blueScore += 280
        if (redFrenzy > 0) redScore += 280

        val netBlue = blueScore - redScore
        return if (sideToMove == 0) netBlue else -netBlue
    }

    private fun qSearch(ply: Int, qDepth: Int, alpha: Int, beta: Int, side: Int): Int {
        nodes++
        if ((nodes and 2047) == 0 && (shouldCancel?.invoke() == true || (currentRootDepth > minCompletedDepth && System.nanoTime() >= deadlineNs))) {
            aborted = true
            return 0
        }
        if (board[FastSearchTables.RED_DEN_SQ] > 0) return if (side == 0) WIN_SCORE - ply else -WIN_SCORE + ply
        if (board[FastSearchTables.BLUE_DEN_SQ] < 0) return if (side == 1) WIN_SCORE - ply else -WIN_SCORE + ply

        val standPat = evaluate(side)
        if (qDepth >= maxQDepth || ply >= MAX_PLY - 1) return standPat
        var a = alpha
        if (standPat >= beta) return standPat
        if (standPat > a) a = standPat

        val bufPly = ply + 1
        val count = genMoves(bufPly, side, capturesOnly = true, qDepth = qDepth)
        if (count == 0) return a
        scoreAndOrderMoves(bufPly, count, side, ttMove = 0)

        val enemyDen = if (side == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ
        val myDen = if (side == 0) FastSearchTables.BLUE_DEN_SQ else FastSearchTables.RED_DEN_SQ

        for (i in 0 until count) {
            val m = pickBestMove(bufPly, i, count)
            val fromSq = m and 0x3F
            val toSq = (m ushr 6) and 0x3F
            val moving = board[fromSq]
            val captured = board[toSq]

            if (toSq == enemyDen) return WIN_SCORE - (ply + 1)

            if (captured != 0) {
                val vicVal = FastSearchTables.rankValues[abs(captured)]
                val attVal = FastSearchTables.rankValues[abs(moving)]
                if (standPat + vicVal + 650 < a && FastSearchTables.dist[toSq * 63 + enemyDen] > 2) continue
                if (qDepth >= 2 && vicVal + 200 < attVal && FastSearchTables.dist[toSq * 63 + myDen] > 2) {
                    if (minAttackerVal(toSq, moving, 1 - side, fromSq) < Int.MAX_VALUE) continue
                }
            }

            val savedHash = boardHash
            val savedFrozenSq = frozenSq
            val savedFrozenTurns = frozenTurns
            val savedBlueFrenzy = blueFrenzy
            val savedRedFrenzy = redFrenzy
            applySearchMove(fromSq, toSq, side)
            val score = -qSearch(ply + 1, qDepth + 1, -beta, -a, 1 - side)
            revertSearchMove(fromSq, toSq, captured, savedFrozenSq, savedFrozenTurns, savedBlueFrenzy, savedRedFrenzy, savedHash)
            if (aborted) return 0

            if (score >= beta) return score
            if (score > a) a = score
        }
        return a
    }

    private fun negaMax(ply: Int, depth: Int, alpha: Int, beta: Int, side: Int, allowNull: Boolean): Int {
        nodes++
        pvLen[ply] = 0
        if ((nodes and 2047) == 0 && (shouldCancel?.invoke() == true || (currentRootDepth > minCompletedDepth && System.nanoTime() >= deadlineNs))) {
            aborted = true
            return 0
        }

        if (board[FastSearchTables.RED_DEN_SQ] > 0) return if (side == 0) WIN_SCORE - ply else -WIN_SCORE + ply
        if (board[FastSearchTables.BLUE_DEN_SQ] < 0) return if (side == 1) WIN_SCORE - ply else -WIN_SCORE + ply

        val nodeHash = fullNodeHash(side)
        if (ply > 0) {
            var repOnPath = false
            for (k in 0 until ply) {
                if (pathHashes[k] == nodeHash) { repOnPath = true; break }
            }
            if (repOnPath || (gameHashCounts[nodeHash] ?: 0) >= 2) {
                return if (side == rootSide) -contempt else contempt
            }
        }
        pathHashes[ply] = nodeHash

        val ttIdx = nodeHash.toInt() and TT_MASK
        var ttMove = 0
        var a = alpha
        var b = beta
        val origAlpha = alpha

        if (ttHash[ttIdx] == nodeHash && ttDepth[ttIdx] >= 0) {
            ttMove = ttBestMove[ttIdx]
            if (ttDepth[ttIdx] >= depth && ply > 0) {
                var ttVal = ttScore[ttIdx]
                if (ttVal >= MATE_THRESHOLD) ttVal -= ply
                else if (ttVal <= -MATE_THRESHOLD) ttVal += ply

                when (ttFlag[ttIdx].toInt()) {
                    0 -> return ttVal
                    1 -> if (ttVal > a) a = ttVal
                    2 -> if (ttVal < b) b = ttVal
                }
                if (a >= b) return ttVal
            }
        }

        if (depth <= 0 || ply >= MAX_PLY - 2) {
            return qSearch(ply, 0, a, b, side)
        }

        val myFrenzy = if (side == 0) blueFrenzy else redFrenzy
        val myDen = if (side == 0) FastSearchTables.BLUE_DEN_SQ else FastSearchTables.RED_DEN_SQ
        var myPieceCount = 0
        var enemyNearDen = false
        for (sq in 0 until 63) {
            val p = board[sq]
            if (p == 0) continue
            if ((if (p > 0) 0 else 1) == side) {
                myPieceCount++
            } else if (FastSearchTables.dist[sq * 63 + myDen] <= 2) {
                enemyNearDen = true
            }
        }
        if (allowNull && ply > 0 && depth >= 3 && !enemyNearDen && myPieceCount >= 4 && myFrenzy == 0 && frozenTurns <= 0) {
            val reduction = if (depth >= 6) 3 else 2
            val nullScore = -negaMax(ply + 1, depth - 1 - reduction, -b, -b + 1, 1 - side, allowNull = false)
            if (aborted) return 0
            if (nullScore >= b && abs(nullScore) < MATE_THRESHOLD) return nullScore
        }

        val count = genMoves(ply, side, capturesOnly = false, qDepth = 0)
        if (count == 0) {
            if (frozenTurns > 0 && frozenSq >= 0 && (if (board[frozenSq] > 0) 0 else 1) == side) {
                val sFSq = frozenSq; val sFT = frozenTurns; val sBF = blueFrenzy; val sRF = redFrenzy
                frozenSq = -1; frozenTurns = 0
                if (side == 0 && blueFrenzy > 0) blueFrenzy-- else if (side == 1 && redFrenzy > 0) redFrenzy--
                val skipScore = -negaMax(ply + 1, depth - 1, -b, -a, 1 - side, allowNull = false)
                frozenSq = sFSq; frozenTurns = sFT; blueFrenzy = sBF; redFrenzy = sRF
                return skipScore
            }
            return -WIN_SCORE + ply
        }

        scoreAndOrderMoves(ply, count, side, ttMove)

        var bestScore = -INF
        var bestMove = moveBuf[ply * 128]
        val enemyDen = if (side == 0) FastSearchTables.RED_DEN_SQ else FastSearchTables.BLUE_DEN_SQ

        for (i in 0 until count) {
            val m = pickBestMove(ply, i, count)
            val fromSq = m and 0x3F
            val toSq = (m ushr 6) and 0x3F
            val isCapture = (board[toSq] != 0)
            val isDenThreat = (FastSearchTables.dist[toSq * 63 + enemyDen] <= 1)

            if (toSq == enemyDen) {
                val winNow = WIN_SCORE - (ply + 1)
                pvLen[ply] = 1
                pvTable[ply * MAX_PLY] = m
                if (ply > 0) {
                    ttHash[ttIdx] = nodeHash
                    ttDepth[ttIdx] = depth
                    ttScore[ttIdx] = winNow + ply
                    ttFlag[ttIdx] = 0
                    ttBestMove[ttIdx] = m
                }
                return winNow
            }

            val savedHash = boardHash
            val savedFrozenSq = frozenSq
            val savedFrozenTurns = frozenTurns
            val savedBlueFrenzy = blueFrenzy
            val savedRedFrenzy = redFrenzy
            val captured = board[toSq]
            applySearchMove(fromSq, toSq, side)

            var score: Int
            if (i == 0) {
                score = -negaMax(ply + 1, depth - 1, -b, -a, 1 - side, allowNull = true)
            } else {
                var reduce = 0
                if (depth >= 3 && i >= 4 && !isCapture && !isDenThreat && FastSearchTables.dist[fromSq * 63 + toSq] == 1) {
                    reduce = if (depth >= 6 && i >= 9) 2 else 1
                }
                score = -negaMax(ply + 1, depth - 1 - reduce, -a - 1, -a, 1 - side, allowNull = true)
                if (!aborted && reduce > 0 && score > a) {
                    score = -negaMax(ply + 1, depth - 1, -a - 1, -a, 1 - side, allowNull = true)
                }
                if (!aborted && score > a && score < b) {
                    score = -negaMax(ply + 1, depth - 1, -b, -a, 1 - side, allowNull = true)
                }
            }

            revertSearchMove(fromSq, toSq, captured, savedFrozenSq, savedFrozenTurns, savedBlueFrenzy, savedRedFrenzy, savedHash)
            if (aborted) return 0

            if (score > bestScore) {
                bestScore = score
                bestMove = m
                val childLen = pvLen[ply + 1]
                val rowOff = ply * MAX_PLY
                val childOff = (ply + 1) * MAX_PLY
                pvTable[rowOff] = m
                var cIdx = 0
                while (cIdx < childLen && cIdx + 1 < MAX_PLY) {
                    pvTable[rowOff + 1 + cIdx] = pvTable[childOff + cIdx]
                    cIdx++
                }
                pvLen[ply] = cIdx + 1

                if (score > a) {
                    a = score
                    if (a >= b) {
                        if (!isCapture) {
                            if (killers[ply * 2] != m) {
                                killers[ply * 2 + 1] = killers[ply * 2]
                                killers[ply * 2] = m
                            }
                            val hIdx = (side * 63 + fromSq) * 63 + toSq
                            history[hIdx] = min(350_000, history[hIdx] + depth * depth * 12)
                        }
                        break
                    }
                }
            }
        }

        val flag: Byte = when {
            bestScore <= origAlpha -> 2
            bestScore >= b -> 1
            else -> 0
        }
        var storeScore = bestScore
        if (storeScore >= MATE_THRESHOLD) storeScore += ply
        else if (storeScore <= -MATE_THRESHOLD) storeScore -= ply

        ttHash[ttIdx] = nodeHash
        ttDepth[ttIdx] = depth
        ttScore[ttIdx] = storeScore
        ttFlag[ttIdx] = flag
        ttBestMove[ttIdx] = bestMove

        return bestScore
    }
}
