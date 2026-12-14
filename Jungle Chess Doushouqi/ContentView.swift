import SwiftUI
import Combine
import AudioToolbox

// MARK: - 1. 基础数据模型

nonisolated enum Player: String, Codable, Sendable {
    case red = "red"
    case blue = "blue"
    
    var color: Color {
        self == .red ? Color(red: 0.92, green: 0.25, blue: 0.2) : Color(red: 0.18, green: 0.52, blue: 0.95)
    }
    
    var opponent: Player {
        self == .red ? .blue : .red
    }
}

nonisolated enum AIDifficulty: String, CaseIterable, Identifiable, Sendable {
    case easy = "easy"
    case normal = "normal"
    case hard = "hard"
    
    var id: String { rawValue }
    
    @MainActor var shortName: String {
        return JungleLanguageManager.shared.difficultyName(self)
    }
}

nonisolated enum StrategicDoctrine: String, CaseIterable, Sendable {
    case lionBlitz = "lionBlitz"
    case elephantTank = "elephantTank"
    case ratStealth = "ratStealth"
    case packHunt = "packHunt"
}

nonisolated enum AnimalType: Int, CaseIterable, Identifiable, Sendable {
    case rat = 1      // 鼠
    case cat = 2      // 猫
    case dog = 3      // 狗
    case wolf = 4     // 狼
    case leopard = 5  // 豹
    case tiger = 6    // 虎
    case lion = 7     // 狮
    case elephant = 8 // 象
    
    var id: Int { rawValue }
    
    @MainActor var name: String {
        return JungleLanguageManager.shared.animalName(self)
    }
    
    var emoji: String {
        switch self {
        case .rat: return "🐭"
        case .cat: return "🐱"
        case .dog: return "🐶"
        case .wolf: return "🐺"
        case .leopard: return "🐆"
        case .tiger: return "🐯"
        case .lion: return "🦁"
        case .elephant: return "🐘"
        }
    }
    
    var pieceValue: Int {
        switch self {
        case .rat: return 380
        case .cat: return 210
        case .dog: return 310
        case .wolf: return 430
        case .leopard: return 580
        case .tiger: return 850
        case .lion: return 1000
        case .elephant: return 920
        }
    }
    
    @MainActor var ruleCanEatDescription: String {
        return JungleLanguageManager.shared.animalEatRule(self)
    }
}

nonisolated struct Piece: Identifiable, Equatable, Sendable {
    let id = UUID()
    let type: AnimalType
    let owner: Player
}

nonisolated struct Position: Hashable, Equatable, Sendable {
    let row: Int
    let col: Int
}

nonisolated enum TileType: Equatable, Sendable {
    case land
    case river
    case trap(owner: Player)
    case den(owner: Player)
}

nonisolated enum WinReason: Equatable, Sendable {
    case denEntry
    case allCaptured
    case stalemate
}

nonisolated struct MoveRecord: Equatable, Sendable {
    let from: Position
    let to: Position
    let movedPiece: Piece
    let capturedPiece: Piece?
    var isSkillAction: Bool = false
    var blueShieldCount: Int = 1
    var redShieldCount: Int = 1
    var blueFrenzyCount: Int = 1
    var redFrenzyCount: Int = 1
    var blueFreezeCount: Int = 1
    var redFreezeCount: Int = 1
    var blueFrenzyTurns: Int = 0
    var redFrenzyTurns: Int = 0
    var frozenPos: Position? = nil
    var frozenTurnsCount: Int = 0
    var bannerText: String? = nil
    var previousTurn: Player = .blue
    var previousLastMoveFrom: Position? = nil
    var previousLastMoveTo: Position? = nil
    var previousMoveCount: Int = 0
    var previousNonProgressPlies: Int = 0
}

nonisolated struct SimState: Hashable, Sendable {
    var frozenPos: Position? = nil
    var frozenTurns: Int = 0
    var blueFrenzyTurns: Int = 0
    var redFrenzyTurns: Int = 0

    init(
        frozenPos: Position? = nil,
        frozenTurns: Int = 0,
        blueFrenzyTurns: Int = 0,
        redFrenzyTurns: Int = 0
    ) {
        self.frozenPos = frozenPos
        self.frozenTurns = frozenTurns
        self.blueFrenzyTurns = blueFrenzyTurns
        self.redFrenzyTurns = redFrenzyTurns
    }
}

nonisolated private enum JungleZobrist {
    private static let table: [UInt64] = {
        var seed: UInt64 = 0x5EED_CAFE_BABE_1337
        func nextRand() -> UInt64 {
            seed &+= 0x9E37_79B9_7F4A_7C15
            var z = seed
            z = (z ^ (z >> 30)) &* 0xBF58_476D_1CE4_E5B9
            z = (z ^ (z >> 27)) &* 0x94D0_49BB_1331_11EB
            return z ^ (z >> 31)
        }
        // 63 squares * 2 owners * 8 animal types = 1008 keys, plus extras
        return (0..<1152).map { _ in nextRand() }
    }()

    static func computeHash(board: [Position: Piece], player: Player, state: SimState) -> UInt64 {
        var h: UInt64 = 0
        for (pos, piece) in board {
            let sq = pos.row * 7 + pos.col
            let ownerIdx = (piece.owner == .blue) ? 0 : 1
            let typeIdx = piece.type.rawValue - 1
            let idx = (sq * 16) + (ownerIdx * 8) + typeIdx
            h ^= table[idx]
        }
        if player == .red { h ^= table[1008] }
        if let f = state.frozenPos {
            h ^= table[1009 + (f.row * 7 + f.col)]
        }
        h ^= table[1072 + min(2, max(0, state.blueFrenzyTurns))]
        h ^= table[1076 + min(2, max(0, state.redFrenzyTurns))]
        h ^= table[1080 + min(2, max(0, state.frozenTurns))]
        return h
    }
}

// 战术最优解模型
struct OptimalMoveAdvice: Equatable {
    let from: Position
    let to: Position
    let piece: Piece
    let headline: String
    let detailReason: String
    let forecast3Steps: String
    let badgeText: String
    let isEmergency: Bool
    let isWin: Bool
    let isTrade: Bool
}

// MARK: - 🚀 高速扁平数组 Iterative-Deepening + PVS 搜索引擎 (v1.9.0)

nonisolated private enum FastSearchTables {
    // 0 = land, 1 = river, 2 = blueTrap, 3 = redTrap, 4 = blueDen, 5 = redDen
    static let tiles: [Int] = {
        var t = [Int](repeating: 0, count: 63)
        for r in 3...5 {
            for c in [1, 2, 4, 5] {
                t[r * 7 + c] = 1
            }
        }
        for sq in [8 * 7 + 2, 8 * 7 + 4, 7 * 7 + 3] { t[sq] = 2 }
        for sq in [0 * 7 + 2, 0 * 7 + 4, 1 * 7 + 3] { t[sq] = 3 }
        t[8 * 7 + 3] = 4
        t[0 * 7 + 3] = 5
        return t
    }()

    // 统一子力分值表 (与 AnimalType.pieceValue * 10 完全对称)
    static let rankValues: [Int] = [0, 3800, 2100, 3100, 4300, 5800, 8500, 10000, 9200]

    static let blueDenSq = 8 * 7 + 3 // 59
    static let redDenSq = 0 * 7 + 3  // 3
    static let blueChokeSq = 7 * 7 + 3 // 52
    static let redChokeSq = 1 * 7 + 3  // 10

    static let dist: [Int] = {
        var d = [Int](repeating: 0, count: 63 * 63)
        for a in 0..<63 {
            let ar = a / 7, ac = a % 7
            for b in 0..<63 {
                let br = b / 7, bc = b % 7
                d[a * 63 + b] = abs(ar - br) + abs(ac - bc)
            }
        }
        return d
    }()

    // 每个格子 4 个方向相邻格 (-1 表示越界)
    static let adj: [Int] = {
        var a = [Int](repeating: -1, count: 63 * 4)
        let dirs = [(-1, 0), (1, 0), (0, -1), (0, 1)]
        for sq in 0..<63 {
            let r = sq / 7, c = sq % 7
            for (d, (dr, dc)) in dirs.enumerated() {
                let nr = r + dr, nc = c + dc
                if nr >= 0 && nr < 9 && nc >= 0 && nc < 7 {
                    a[sq * 4 + d] = nr * 7 + nc
                }
            }
        }
        return a
    }()

    static let dirStep: [Int] = [-7, 7, -1, 1]

    static let zobristPieces: [UInt64] = {
        var seed: UInt64 = 0x5A17_F00D_BADC_0FFE
        func next() -> UInt64 {
            seed &+= 0x9E37_79B9_7F4A_7C15
            var z = seed
            z = (z ^ (z >> 30)) &* 0xBF58_476D_1CE4_E5B9
            z = (z ^ (z >> 27)) &* 0x94D0_49BB_1331_11EB
            return z ^ (z >> 31)
        }
        var arr = [UInt64](repeating: 0, count: 63 * 16)
        for i in 0..<arr.count { arr[i] = next() }
        return arr
    }()

    static let zobristTurn: UInt64 = 0xD1B5_4A32_D192_ED03
    static let zobristFrozen: [UInt64] = {
        var arr = [UInt64](repeating: 0, count: 64)
        var s: UInt64 = 0x369D_EA0F_31A5_3F85
        for i in 0..<64 {
            s &+= 0x9E37_79B9_7F4A_7C15
            var z = s
            z = (z ^ (z >> 30)) &* 0xBF58_476D_1CE4_E5B9
            arr[i] = z ^ (z >> 31)
        }
        return arr
    }()
    static let zobristFrenzy: [UInt64] = [
        0x1111_2222_3333_4444, 0x5555_6666_7777_8888, 0x9999_AAAA_BBBB_CCCC,
        0xDDDD_EEEE_FFFF_0001, 0x2468_ACE0_1357_9BDF, 0xFEDC_BA98_7654_3210
    ]
}

nonisolated private struct FastTTEntry: Sendable {
    var hash: UInt64 = 0
    var depth: Int32 = -1
    var score: Int32 = 0
    var flag: UInt8 = 0 // 0=exact, 1=lower, 2=upper
    var bestMove: Int32 = 0
}

nonisolated private struct FastRootResult: Sendable {
    let fromSq: Int
    let toSq: Int
    let score: Int
    let pv1From: Int
    let pv1To: Int
    let pv2From: Int
    let pv2To: Int
}

nonisolated private final class FastSearchEngine {
    static let inf = 2_000_000
    static let winScore = 900_000
    static let mateThreshold = 850_000
    static let maxPly = 32
    static let ttSize = 1 << 16
    static let ttMask = ttSize - 1

    private var board = [Int](repeating: 0, count: 63) // +1..+8 Blue, -1..-8 Red
    private var boardHash: UInt64 = 0
    private var frozenSq: Int = -1
    private var frozenTurns: Int = 0
    private var blueFrenzy: Int = 0
    private var redFrenzy: Int = 0

    private var tt = [FastTTEntry](repeating: FastTTEntry(), count: ttSize)
    private var killers = [Int32](repeating: 0, count: maxPly * 2)
    private var history = [Int](repeating: 0, count: 2 * 63 * 63)
    private var moveBuf = [Int32](repeating: 0, count: (maxPly + 4) * 128)
    private var scoreBuf = [Int](repeating: 0, count: (maxPly + 4) * 128)
    private var pvTable = [Int32](repeating: 0, count: maxPly * maxPly)
    private var pvLen = [Int](repeating: 0, count: maxPly)

    private var pathHashes = [UInt64](repeating: 0, count: maxPly + 4)
    private var gameHashCounts: [UInt64: Int] = [:]

    private var nodes: Int = 0
    private var rootSide: Int = 0
    private var contempt: Int = 0
    private var maxQDepth: Int = 5
    private var deadline: Double = 0
    private var minCompletedDepth: Int = 4
    private var currentRootDepth: Int = 1
    private var aborted: Bool = false

    private init(boardDict: [Position: Piece], state: SimState, repHashes: [UInt64] = []) {
        for (pos, piece) in boardDict {
            let sq = pos.row * 7 + pos.col
            let val = (piece.owner == .blue ? 1 : -1) * piece.type.rawValue
            board[sq] = val
            boardHash ^= pieceZKey(sq: sq, piece: val)
        }
        if let f = state.frozenPos, state.frozenTurns > 0 {
            let sq = f.row * 7 + f.col
            if board[sq] != 0 {
                frozenSq = sq
                frozenTurns = state.frozenTurns
            }
        }
        blueFrenzy = max(0, min(2, state.blueFrenzyTurns))
        redFrenzy = max(0, min(2, state.redFrenzyTurns))
        for h in repHashes {
            gameHashCounts[h, default: 0] += 1
        }
    }

    private func pieceZKey(sq: Int, piece: Int) -> UInt64 {
        let pIdx = piece > 0 ? (piece - 1) : (8 + (-piece - 1)) // 0..15
        return FastSearchTables.zobristPieces[sq * 16 + pIdx]
    }

    private func fullNodeHash(side: Int) -> UInt64 {
        var h = boardHash
        if side == 1 { h ^= FastSearchTables.zobristTurn }
        if frozenTurns > 0 && frozenSq >= 0 { h ^= FastSearchTables.zobristFrozen[frozenSq] }
        if blueFrenzy > 0 { h ^= FastSearchTables.zobristFrenzy[blueFrenzy] }
        if redFrenzy > 0 { h ^= FastSearchTables.zobristFrenzy[3 + redFrenzy] }
        return h
    }

    private func canCapturePiece(_ attPiece: Int, fromSq: Int, toSq: Int, targetPiece: Int) -> Bool {
        if targetPiece == 0 { return true }
        let attSide = attPiece > 0 ? 0 : 1
        let defSide = targetPiece > 0 ? 0 : 1
        if attSide == defSide { return false }

        let fromTile = FastSearchTables.tiles[fromSq]
        let toTile = FastSearchTables.tiles[toSq]
        if (fromTile == 1) != (toTile == 1) { return false }

        // 敌方踏入我方陷阱：兽力归零
        let myTrapType = (attSide == 0 ? 2 : 3)
        if toTile == myTrapType { return true }

        let frenzy = (attSide == 0 ? blueFrenzy > 0 : redFrenzy > 0)
        // 我方深陷敌方陷阱：无法普通向外吃子
        let enemyTrapType = (attSide == 0 ? 3 : 2)
        if fromTile == enemyTrapType { return frenzy }

        if frenzy { return true }

        let attRank = abs(attPiece)
        let defRank = abs(targetPiece)
        if attRank == 1 && defRank == 8 { return true }
        if attRank == 8 && defRank == 1 { return false }
        return attRank >= defRank
    }

    // 4-方向逆向扫描判断某格 sq 能否被 attackerSide 合法攻击或反吃，并返回最便宜攻击子力与棋子编码
    private func minAttackerInfo(at sq: Int, assumedTargetPiece: Int, attackerSide: Int, ignoreSq: Int) -> (val: Int, piece: Int) {
        var bestVal = Int.max
        var bestPiece = 0
        let sqTile = FastSearchTables.tiles[sq]
        let sqIsRiver = (sqTile == 1)
        let attackerSign = (attackerSide == 0 ? 1 : -1)

        for d in 0..<4 {
            let adj = FastSearchTables.adj[sq * 4 + d]
            if adj < 0 { continue }
            let adjTile = FastSearchTables.tiles[adj]
            if adjTile == 1 {
                if adj != ignoreSq {
                    let p = board[adj]
                    if p != 0 && (p > 0 ? 0 : 1) == attackerSide && !(frozenTurns > 0 && frozenSq == adj) {
                        if sqIsRiver && canCapturePiece(p, fromSq: adj, toSq: sq, targetPiece: assumedTargetPiece) {
                            let v = FastSearchTables.rankValues[abs(p)]
                            if v < bestVal { bestVal = v; bestPiece = p }
                        }
                    }
                }
                if !sqIsRiver {
                    let step = FastSearchTables.dirStep[d]
                    var cur = adj
                    var blocked = false
                    while cur >= 0 && cur < 63 && FastSearchTables.tiles[cur] == 1 {
                        if cur != ignoreSq && board[cur] != 0 {
                            blocked = true
                            break
                        }
                        cur += step
                    }
                    if !blocked && cur >= 0 && cur < 63 && cur != ignoreSq {
                        let jumper = board[cur]
                        if jumper * attackerSign > 0 && !(frozenTurns > 0 && frozenSq == cur) {
                            let r = abs(jumper)
                            if (r == 6 || r == 7) && canCapturePiece(jumper, fromSq: cur, toSq: sq, targetPiece: assumedTargetPiece) {
                                let v = FastSearchTables.rankValues[r]
                                if v < bestVal { bestVal = v; bestPiece = jumper }
                            }
                        }
                    }
                }
            } else if adj != ignoreSq {
                let p = board[adj]
                if p * attackerSign > 0 && !(frozenTurns > 0 && frozenSq == adj) {
                    if canCapturePiece(p, fromSq: adj, toSq: sq, targetPiece: assumedTargetPiece) {
                        let v = FastSearchTables.rankValues[abs(p)]
                        if v < bestVal { bestVal = v; bestPiece = p }
                    }
                }
            }
        }
        return (bestVal, bestPiece)
    }

    private func minAttackerVal(at sq: Int, assumedTargetPiece: Int, attackerSide: Int, ignoreSq: Int) -> Int {
        return minAttackerInfo(at: sq, assumedTargetPiece: assumedTargetPiece, attackerSide: attackerSide, ignoreSq: ignoreSq).val
    }

    private func genMoves(ply: Int, side: Int, capturesOnly: Bool, qDepth: Int) -> Int {
        let base = ply * 128
        var count = 0
        let sideSign = (side == 0 ? 1 : -1)
        let ownDen = (side == 0 ? FastSearchTables.blueDenSq : FastSearchTables.redDenSq)
        let enemyDen = (side == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)
        let enemyTrapType = (side == 0 ? 3 : 2)

        for sq in 0..<63 {
            let p = board[sq]
            if p * sideSign <= 0 { continue }
            if frozenTurns > 0 && frozenSq == sq { continue }
            let rank = abs(p)

            for d in 0..<4 {
                let adj = FastSearchTables.adj[sq * 4 + d]
                if adj < 0 { continue }
                var dest = adj
                if FastSearchTables.tiles[adj] == 1 {
                    if rank == 1 {
                        dest = adj
                    } else if rank == 6 || rank == 7 {
                        let step = FastSearchTables.dirStep[d]
                        var cur = adj
                        var blocked = false
                        while cur >= 0 && cur < 63 && FastSearchTables.tiles[cur] == 1 {
                            if board[cur] != 0 {
                                blocked = true
                                break
                            }
                            cur += step
                        }
                        if blocked || cur < 0 || cur >= 63 { continue }
                        dest = cur
                    } else {
                        continue
                    }
                }

                if dest == ownDen { continue }
                let target = board[dest]
                if target != 0 {
                    if !canCapturePiece(p, fromSq: sq, toSq: dest, targetPiece: target) { continue }
                } else if capturesOnly {
                    let isWin = (dest == enemyDen)
                    let isSafeTrapCheck = (qDepth < 2 && FastSearchTables.tiles[dest] == enemyTrapType &&
                        minAttackerVal(at: dest, assumedTargetPiece: p, attackerSide: 1 - side, ignoreSq: sq) == Int.max)
                    if !isWin && !isSafeTrapCheck { continue }
                }

                moveBuf[base + count] = Int32(sq | (dest << 6))
                count += 1
            }
        }
        return count
    }

    private func scoreAndOrderMoves(ply: Int, count: Int, side: Int, ttMove: Int32) {
        let base = ply * 128
        let enemyDen = (side == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)
        let myDen = (side == 0 ? FastSearchTables.blueDenSq : FastSearchTables.redDenSq)
        let k1 = killers[ply * 2]
        let k2 = killers[ply * 2 + 1]

        for i in 0..<count {
            let m = moveBuf[base + i]
            if m == ttMove {
                scoreBuf[base + i] = 3_000_000
                continue
            }
            let fromSq = Int(m & 0x3F)
            let toSq = Int((m >> 6) & 0x3F)
            if toSq == enemyDen {
                scoreBuf[base + i] = 2_500_000
                continue
            }
            let cap = board[toSq]
            let att = board[fromSq]
            var s = 0
            if cap != 0 {
                let vicVal = FastSearchTables.rankValues[abs(cap)]
                let attVal = FastSearchTables.rankValues[abs(att)]
                let oppRecap = minAttackerVal(at: toSq, assumedTargetPiece: att, attackerSide: 1 - side, ignoreSq: fromSq)
                if oppRecap == Int.max || vicVal >= attVal {
                    s = 1_200_000 + vicVal * 10 - attVal / 10
                } else {
                    s = -200_000 + (vicVal - attVal)
                }
                if FastSearchTables.dist[toSq * 63 + myDen] <= 2 { s += 250_000 }
            } else {
                if m == k1 { s = 600_000 }
                else if m == k2 { s = 550_000 }
                else {
                    s = min(400_000, history[(side * 63 + fromSq) * 63 + toSq])
                    if FastSearchTables.tiles[toSq] == (side == 0 ? 3 : 2) { s += 80_000 } // 踏入敌方陷阱威胁绝杀
                    let jumpDist = FastSearchTables.dist[fromSq * 63 + toSq]
                    if jumpDist > 1 { s += 30_000 }
                    s += (FastSearchTables.dist[fromSq * 63 + enemyDen] - FastSearchTables.dist[toSq * 63 + enemyDen]) * 400
                }
            }
            scoreBuf[base + i] = s
        }
    }

    private func pickBestMove(ply: Int, startIdx: Int, count: Int) -> Int32 {
        let base = ply * 128
        var bestIdx = startIdx
        var bestScore = scoreBuf[base + startIdx]
        var j = startIdx + 1
        while j < count {
            if scoreBuf[base + j] > bestScore {
                bestScore = scoreBuf[base + j]
                bestIdx = j
            }
            j += 1
        }
        if bestIdx != startIdx {
            moveBuf.swapAt(base + startIdx, base + bestIdx)
            scoreBuf.swapAt(base + startIdx, base + bestIdx)
        }
        return moveBuf[base + startIdx]
    }

    // 执行一步着法并更新全局状态，同时保存全部撤销数据于调用栈局部变量中
    private func makeSearchMove(m: Int32, side: Int) -> (Int, Int, Int, Int, Int, UInt64) {
        let fromSq = Int(m & 0x3F)
        let toSq = Int((m >> 6) & 0x3F)
        let moving = board[fromSq]
        let captured = board[toSq]

        let savedHash = boardHash
        let savedFrozenSq = frozenSq
        let savedFrozenTurns = frozenTurns
        let savedBlueFrenzy = blueFrenzy
        let savedRedFrenzy = redFrenzy

        boardHash ^= pieceZKey(sq: fromSq, piece: moving)
        if captured != 0 {
            boardHash ^= pieceZKey(sq: toSq, piece: captured)
        }
        boardHash ^= pieceZKey(sq: toSq, piece: moving)
        board[fromSq] = 0
        board[toSq] = moving

        if side == 0 && blueFrenzy > 0 { blueFrenzy -= 1 }
        if side == 1 && redFrenzy > 0 { redFrenzy -= 1 }

        if frozenTurns > 0 && frozenSq >= 0 {
            if board[frozenSq] == 0 || toSq == frozenSq {
                frozenSq = -1
                frozenTurns = 0
            } else if (board[frozenSq] > 0 ? 0 : 1) == side {
                frozenTurns -= 1
                if frozenTurns <= 0 { frozenSq = -1 }
            }
        }
        return (captured, savedFrozenSq, savedFrozenTurns, savedBlueFrenzy, savedRedFrenzy, savedHash)
    }

    private func unmakeSearchMove(m: Int32, captured: Int, savedFrozenSq: Int, savedFrozenTurns: Int, savedBlueFrenzy: Int, savedRedFrenzy: Int, savedHash: UInt64) {
        let fromSq = Int(m & 0x3F)
        let toSq = Int((m >> 6) & 0x3F)
        let moving = board[toSq]
        board[fromSq] = moving
        board[toSq] = captured
        frozenSq = savedFrozenSq
        frozenTurns = savedFrozenTurns
        blueFrenzy = savedBlueFrenzy
        redFrenzy = savedRedFrenzy
        boardHash = savedHash
    }

    private func evaluate(sideToMove: Int) -> Int {
        if board[FastSearchTables.redDenSq] > 0 { return sideToMove == 0 ? Self.winScore : -Self.winScore }
        if board[FastSearchTables.blueDenSq] < 0 { return sideToMove == 1 ? Self.winScore : -Self.winScore }

        var blueCount = 0
        var redCount = 0
        var blueEleSq = -1, redEleSq = -1
        var blueRatSq = -1, redRatSq = -1
        var blueDistMin = 99, redDistMin = 99

        var blueScore = 0
        var redScore = 0

        // 第 1 遍：收集基本统计与子力统计（无分配）
        for sq in 0..<63 {
            let p = board[sq]
            if p == 0 { continue }
            let r = abs(p)
            if p > 0 {
                blueCount += 1
                if r == 8 { blueEleSq = sq }
                else if r == 1 { blueRatSq = sq }
                let d = FastSearchTables.dist[sq * 63 + FastSearchTables.redDenSq]
                if d < blueDistMin { blueDistMin = d }
            } else {
                redCount += 1
                if r == 8 { redEleSq = sq }
                else if r == 1 { redRatSq = sq }
                let d = FastSearchTables.dist[sq * 63 + FastSearchTables.blueDenSq]
                if d < redDistMin { redDistMin = d }
            }
        }

        if blueCount == 0 { return sideToMove == 1 ? Self.winScore : -Self.winScore }
        if redCount == 0 { return sideToMove == 0 ? Self.winScore : -Self.winScore }

        let totalPieces = blueCount + redCount
        let endgameBoost = max(0, 16 - totalPieces) // 0..14
        let progressWeight = 135 + endgameBoost * 18

        // 第 2 遍：位置、安全、进攻威胁、兽穴防卫及河道机动力评估
        var blueNearMyDenCount = 0
        var redNearMyDenCount = 0
        var blueMobility = 0
        var redMobility = 0

        for sq in 0..<63 {
            let p = board[sq]
            if p == 0 { continue }
            let owner = (p > 0 ? 0 : 1)
            let opp = 1 - owner
            let r = abs(p)
            let isFrozenHere = (frozenTurns > 0 && frozenSq == sq)
            let val = FastSearchTables.rankValues[r]
            var ps = val

            if r == 1 {
                let oppHasEle = (owner == 0 ? redEleSq >= 0 : blueEleSq >= 0)
                if oppHasEle { ps += 550 }
            }

            let enemyDen = (owner == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)
            let myDen = (owner == 0 ? FastSearchTables.blueDenSq : FastSearchTables.redDenSq)
            let enemyTrapType = (owner == 0 ? 3 : 2)
            let distToEnemyDen = FastSearchTables.dist[sq * 63 + enemyDen]
            let distToMyDen = FastSearchTables.dist[sq * 63 + myDen]

            if distToMyDen <= 3 {
                if owner == 0 { blueNearMyDenCount += 1 } else { redNearMyDenCount += 1 }
            }

            // 平滑推进梯度（重点强化象狮虎豹进攻力，残局倍增，绝无 dist=2 -> dist=1 悬崖倒挂）
            if r >= 5 || totalPieces <= 8 {
                ps += max(0, 12 - distToEnemyDen) * progressWeight
            } else {
                ps += max(0, 11 - distToEnemyDen) * 55
            }

            // 攻击与受攻击态势检测（SEE 简化）
            let attInfo = minAttackerInfo(at: sq, assumedTargetPiece: p, attackerSide: opp, ignoreSq: -1)
            let attMin = attInfo.val
            let defended = (attInfo.piece != 0) && (minAttackerInfo(at: sq, assumedTargetPiece: attInfo.piece, attackerSide: owner, ignoreSq: -1).val < Int.max)

            // 陷阱与门前绝杀点处理
            if FastSearchTables.tiles[sq] == enemyTrapType {
                if attMin == Int.max {
                    // 踏入敌方无人防守的陷阱 -> 极强必杀威胁
                    ps += 4600
                } else {
                    // 被敌子看守的陷阱（兽力归零）
                    ps -= val * 70 / 100
                }
            } else {
                if distToEnemyDen == 2 { ps += 850 }
                if attMin < Int.max {
                    let risk: Int
                    if !defended {
                        risk = val
                    } else if attMin < val {
                        risk = val - attMin
                    } else {
                        risk = 75
                    }
                    let penaltyPct = (sideToMove == opp) ? 62 : 20
                    ps -= risk * penaltyPct / 100
                }
            }

            // 狮虎控制开放跨河通道奖励（温和值，避免死守 row 2/6 岸边不进军）
            if r == 6 || r == 7 {
                for d in 0..<4 {
                    let adj = FastSearchTables.adj[sq * 4 + d]
                    if adj >= 0 && FastSearchTables.tiles[adj] == 1 {
                        let step = FastSearchTables.dirStep[d]
                        var cur = adj
                        var blocked = false
                        while cur >= 0 && cur < 63 && FastSearchTables.tiles[cur] == 1 {
                            if board[cur] != 0 { blocked = true; break }
                            cur += step
                        }
                        if !blocked && cur >= 0 && cur < 63 {
                            let forwardDelta = FastSearchTables.dist[sq * 63 + enemyDen] - FastSearchTables.dist[cur * 63 + enemyDen]
                            if forwardDelta > 0 { ps += 95 }
                        }
                    }
                }
            }

            // 鼠入河道战略：仅在封锁敌狮/虎跳河航道或配合攻击敌象时高加分
            if r == 1 && FastSearchTables.tiles[sq] == 1 {
                ps += 220
            }

            // 机动性统计（不计入受冰封）
            if !isFrozenHere {
                var mCount = 0
                for d in 0..<4 {
                    let adj = FastSearchTables.adj[sq * 4 + d]
                    if adj < 0 { continue }
                    let tile = FastSearchTables.tiles[adj]
                    if tile == 1 {
                        if r == 1 { mCount += 1 }
                        else if r == 6 || r == 7 { mCount += 1 }
                    } else if adj != myDen {
                        let t = board[adj]
                        if t == 0 || (t > 0 ? 0 : 1) != owner { mCount += 1 }
                    }
                }
                if owner == 0 { blueMobility += mCount } else { redMobility += mCount }
            }

            if owner == 0 { blueScore += ps } else { redScore += ps }
        }

        // 鼠防象：仅针对未冰封且已在陆地的敌方老鼠
        if blueEleSq >= 0 && redRatSq >= 0 && !(frozenTurns > 0 && frozenSq == redRatSq) && FastSearchTables.tiles[redRatSq] != 1 {
            let d = FastSearchTables.dist[blueEleSq * 63 + redRatSq]
            if d == 2 { blueScore -= 260 }
        }
        if redEleSq >= 0 && blueRatSq >= 0 && !(frozenTurns > 0 && frozenSq == blueRatSq) && FastSearchTables.tiles[blueRatSq] != 1 {
            let d = FastSearchTables.dist[redEleSq * 63 + blueRatSq]
            if d == 2 { redScore -= 260 }
        }

        // 守门阵地防卫奖励（敌逼近时咽喉点守卫加成）
        if redDistMin <= 4 {
            blueScore += blueNearMyDenCount * 280
            let gateP = board[FastSearchTables.blueChokeSq]
            if gateP > 0 { blueScore += 420 }
        }
        if blueDistMin <= 4 {
            redScore += redNearMyDenCount * 280
            let gateP = board[FastSearchTables.redChokeSq]
            if gateP < 0 { redScore += 420 }
        }

        // 机动性与困毙压缩
        blueScore += blueMobility * 18
        redScore += redMobility * 18
        if redMobility <= 2 { blueScore += (3 - redMobility) * 280 }
        if blueMobility <= 2 { redScore += (3 - blueMobility) * 280 }

        if blueFrenzy > 0 { blueScore += 280 }
        if redFrenzy > 0 { redScore += 280 }

        let netBlue = blueScore - redScore
        return sideToMove == 0 ? netBlue : -netBlue
    }

    private func qSearch(ply: Int, qDepth: Int, alpha: Int, beta: Int, side: Int) -> Int {
        nodes += 1
        if (nodes & 2047) == 0 && currentRootDepth > minCompletedDepth && CFAbsoluteTimeGetCurrent() >= deadline {
            aborted = true
            return 0
        }
        if board[FastSearchTables.redDenSq] > 0 { return (side == 0 ? Self.winScore - ply : -Self.winScore + ply) }
        if board[FastSearchTables.blueDenSq] < 0 { return (side == 1 ? Self.winScore - ply : -Self.winScore + ply) }

        let standPat = evaluate(sideToMove: side)
        if qDepth >= maxQDepth || ply >= Self.maxPly - 1 { return standPat }
        var a = alpha
        if standPat >= beta { return standPat }
        if standPat > a { a = standPat }

        let bufPly = ply + 1
        let count = genMoves(ply: bufPly, side: side, capturesOnly: true, qDepth: qDepth)
        if count == 0 { return a }
        scoreAndOrderMoves(ply: bufPly, count: count, side: side, ttMove: 0)

        let enemyDen = (side == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)
        let myDen = (side == 0 ? FastSearchTables.blueDenSq : FastSearchTables.redDenSq)

        for i in 0..<count {
            let m = pickBestMove(ply: bufPly, startIdx: i, count: count)
            let fromSq = Int(m & 0x3F)
            let toSq = Int((m >> 6) & 0x3F)
            let moving = board[fromSq]
            let captured = board[toSq]

            if toSq == enemyDen { return Self.winScore - (ply + 1) }

            // Delta pruning & losing capture filter (keep defense captures near home Den)
            if captured != 0 {
                let vicVal = FastSearchTables.rankValues[abs(captured)]
                let attVal = FastSearchTables.rankValues[abs(moving)]
                if standPat + vicVal + 650 < a && FastSearchTables.dist[toSq * 63 + enemyDen] > 2 { continue }
                if qDepth >= 2 && vicVal + 200 < attVal && FastSearchTables.dist[toSq * 63 + myDen] > 2 {
                    let oppRecap = minAttackerVal(at: toSq, assumedTargetPiece: moving, attackerSide: 1 - side, ignoreSq: fromSq)
                    if oppRecap < Int.max { continue }
                }
            }

            let saved = makeSearchMove(m: m, side: side)
            let score = -qSearch(ply: ply + 1, qDepth: qDepth + 1, alpha: -beta, beta: -a, side: 1 - side)
            unmakeSearchMove(m: m, captured: saved.0, savedFrozenSq: saved.1, savedFrozenTurns: saved.2, savedBlueFrenzy: saved.3, savedRedFrenzy: saved.4, savedHash: saved.5)
            if aborted { return 0 }

            if score >= beta { return score }
            if score > a { a = score }
        }
        return a
    }

    private func negaMax(ply: Int, depth: Int, alpha: Int, beta: Int, side: Int, allowNull: Bool) -> Int {
        nodes += 1
        pvLen[ply] = 0
        if (nodes & 2047) == 0 && currentRootDepth > minCompletedDepth && CFAbsoluteTimeGetCurrent() >= deadline {
            aborted = true
            return 0
        }

        if board[FastSearchTables.redDenSq] > 0 { return (side == 0 ? Self.winScore - ply : -Self.winScore + ply) }
        if board[FastSearchTables.blueDenSq] < 0 { return (side == 1 ? Self.winScore - ply : -Self.winScore + ply) }

        let nodeHash = fullNodeHash(side: side)

        // 重复局面探测：高于 root 时检查历史与路径，赢方规避死循环、劣势方争和棋
        if ply > 0 {
            var repOnPath = false
            for k in 0..<ply {
                if pathHashes[k] == nodeHash { repOnPath = true; break }
            }
            if repOnPath || (gameHashCounts[nodeHash] ?? 0) >= 2 {
                return (side == rootSide) ? -contempt : contempt
            }
        }
        pathHashes[ply] = nodeHash

        let ttIdx = Int(truncatingIfNeeded: nodeHash) & Self.ttMask
        let ttEntry = tt[ttIdx]
        var ttMove: Int32 = 0
        var a = alpha
        var b = beta
        let origAlpha = alpha

        if ttEntry.hash == nodeHash && ttEntry.depth >= 0 {
            ttMove = ttEntry.bestMove
            if Int(ttEntry.depth) >= depth && ply > 0 {
                var ttVal = Int(ttEntry.score)
                if ttVal >= Self.mateThreshold { ttVal -= ply }
                else if ttVal <= -Self.mateThreshold { ttVal += ply }

                if ttEntry.flag == 0 { return ttVal }
                if ttEntry.flag == 1 && ttVal > a { a = ttVal }
                else if ttEntry.flag == 2 && ttVal < b { b = ttVal }
                if a >= b { return ttVal }
            }
        }

        if depth <= 0 || ply >= Self.maxPly - 2 {
            return qSearch(ply: ply, qDepth: 0, alpha: a, beta: b, side: side)
        }

        // Null-Move Pruning (仅当没有紧急威胁、未开启狂暴、非残局及非冻结时)
        let myFrenzy = (side == 0 ? blueFrenzy : redFrenzy)
        let myDen = (side == 0 ? FastSearchTables.blueDenSq : FastSearchTables.redDenSq)
        var myPieceCount = 0
        var enemyNearDen = false
        for sq in 0..<63 {
            let p = board[sq]
            if p == 0 { continue }
            if (p > 0 ? 0 : 1) == side {
                myPieceCount += 1
            } else if FastSearchTables.dist[sq * 63 + myDen] <= 2 {
                enemyNearDen = true
            }
        }
        if allowNull && ply > 0 && depth >= 3 && !enemyNearDen && myPieceCount >= 4 && myFrenzy == 0 && !(frozenTurns > 0) {
            let R = depth >= 6 ? 3 : 2
            let nullScore = -negaMax(ply: ply + 1, depth: depth - 1 - R, alpha: -b, beta: -b + 1, side: 1 - side, allowNull: false)
            if aborted { return 0 }
            if nullScore >= b && abs(nullScore) < Self.mateThreshold { return nullScore }
        }

        let count = genMoves(ply: ply, side: side, capturesOnly: false, qDepth: 0)
        if count == 0 {
            // 规则对齐：唯一合法走步被冰封导致无法动弹时，解除冰封并跳过本回合（扣减本方剩余越级）
            if frozenTurns > 0 && frozenSq >= 0 && (board[frozenSq] > 0 ? 0 : 1) == side {
                let sFSq = frozenSq, sFT = frozenTurns, sBF = blueFrenzy, sRF = redFrenzy
                frozenSq = -1; frozenTurns = 0
                if side == 0 && blueFrenzy > 0 { blueFrenzy -= 1 }
                else if side == 1 && redFrenzy > 0 { redFrenzy -= 1 }
                let skipScore = -negaMax(ply: ply + 1, depth: depth - 1, alpha: -b, beta: -a, side: 1 - side, allowNull: false)
                frozenSq = sFSq; frozenTurns = sFT; blueFrenzy = sBF; redFrenzy = sRF
                return skipScore
            }
            return -Self.winScore + ply
        }

        scoreAndOrderMoves(ply: ply, count: count, side: side, ttMove: ttMove)

        var bestScore = -Self.inf
        var bestMove: Int32 = moveBuf[ply * 128]
        let enemyDen = (side == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)

        for i in 0..<count {
            let m = pickBestMove(ply: ply, startIdx: i, count: count)
            let fromSq = Int(m & 0x3F)
            let toSq = Int((m >> 6) & 0x3F)
            let isCapture = (board[toSq] != 0)
            let isDenThreat = (FastSearchTables.dist[toSq * 63 + enemyDen] <= 1)

            if toSq == enemyDen {
                let winNow = Self.winScore - (ply + 1)
                pvLen[ply] = 1
                pvTable[ply * Self.maxPly] = m
                if ply > 0 {
                    tt[ttIdx] = FastTTEntry(hash: nodeHash, depth: Int32(depth), score: Int32(winNow + ply), flag: 0, bestMove: m)
                }
                return winNow
            }

            let saved = makeSearchMove(m: m, side: side)
            var score: Int

            if i == 0 {
                score = -negaMax(ply: ply + 1, depth: depth - 1, alpha: -b, beta: -a, side: 1 - side, allowNull: true)
            } else {
                // Late Move Reductions (仅对后期安静低优先着法进行降深)
                var reduce = 0
                if depth >= 3 && i >= 4 && !isCapture && !isDenThreat && FastSearchTables.dist[fromSq * 63 + toSq] == 1 {
                    reduce = (depth >= 6 && i >= 9) ? 2 : 1
                }
                score = -negaMax(ply: ply + 1, depth: depth - 1 - reduce, alpha: -a - 1, beta: -a, side: 1 - side, allowNull: true)
                if !aborted && reduce > 0 && score > a {
                    score = -negaMax(ply: ply + 1, depth: depth - 1, alpha: -a - 1, beta: -a, side: 1 - side, allowNull: true)
                }
                if !aborted && score > a && score < b {
                    score = -negaMax(ply: ply + 1, depth: depth - 1, alpha: -b, beta: -a, side: 1 - side, allowNull: true)
                }
            }

            unmakeSearchMove(m: m, captured: saved.0, savedFrozenSq: saved.1, savedFrozenTurns: saved.2, savedBlueFrenzy: saved.3, savedRedFrenzy: saved.4, savedHash: saved.5)
            if aborted { return 0 }

            if score > bestScore {
                bestScore = score
                bestMove = m
                // 更新三角 PV 表
                let childLen = pvLen[ply + 1]
                let rowOff = ply * Self.maxPly
                let childOff = (ply + 1) * Self.maxPly
                pvTable[rowOff] = m
                var cIdx = 0
                while cIdx < childLen && cIdx + 1 < Self.maxPly {
                    pvTable[rowOff + 1 + cIdx] = pvTable[childOff + cIdx]
                    cIdx += 1
                }
                pvLen[ply] = cIdx + 1

                if score > a {
                    a = score
                    if a >= b {
                        if !isCapture {
                            if killers[ply * 2] != m {
                                killers[ply * 2 + 1] = killers[ply * 2]
                                killers[ply * 2] = m
                            }
                            let hIdx = (side * 63 + fromSq) * 63 + toSq
                            history[hIdx] = min(350_000, history[hIdx] + depth * depth * 12)
                        }
                        break
                    }
                }
            }
        }

        // 修复版 TT bound 写入（严格相对于本节点搜索窗口 origAlpha / b）
        let flag: UInt8 = (bestScore <= origAlpha) ? 2 : ((bestScore >= b) ? 1 : 0)
        var storeScore = bestScore
        if storeScore >= Self.mateThreshold { storeScore += ply }
        else if storeScore <= -Self.mateThreshold { storeScore -= ply }
        tt[ttIdx] = FastTTEntry(hash: nodeHash, depth: Int32(depth), score: Int32(storeScore), flag: flag, bestMove: bestMove)

        return bestScore
    }

    static func evaluateStaticBoard(customBoard: [Position: Piece], for player: Player, state: SimState) -> Int {
        let engine = FastSearchEngine(boardDict: customBoard, state: state)
        return engine.evaluate(sideToMove: player == .blue ? 0 : 1)
    }

    static func searchRoot(
        boardDict: [Position: Piece],
        playerSide: Player,
        state: SimState,
        difficulty: AIDifficulty,
        repetitionHashes: [UInt64],
        isPlayerHint: Bool,
        levelConfig: LevelSearchConfig? = nil
    ) -> [FastRootResult] {
        let s = FastSearchEngine(boardDict: boardDict, state: state, repHashes: repetitionHashes)
        let side = (playerSide == .blue ? 0 : 1)
        s.rootSide = side
        if isPlayerHint {
            s.contempt = 240
        } else if let cfg = levelConfig {
            s.contempt = cfg.contempt
        } else {
            s.contempt = (difficulty == .hard) ? 320 : 120
        }
        let rootHash = s.fullNodeHash(side: side)
        s.pathHashes[0] = rootHash

        let rootCount = s.genMoves(ply: 0, side: side, capturesOnly: false, qDepth: 0)
        if rootCount == 0 { return [] }

        let totalPieces = boardDict.count
        let targetMaxDepth: Int
        let minDepth: Int
        let budgetSec: Double
        if isPlayerHint {
            targetMaxDepth = totalPieces <= 10 ? 9 : (totalPieces <= 13 ? 8 : 7)
            minDepth = 4
            budgetSec = 0.68
            s.maxQDepth = 5
        } else if let cfg = levelConfig {
            if cfg.level >= 35 && totalPieces <= 10 {
                targetMaxDepth = 9
            } else if cfg.level >= 32 && totalPieces <= 13 {
                targetMaxDepth = max(cfg.maxDepth, 8)
            } else {
                targetMaxDepth = cfg.maxDepth
            }
            minDepth = cfg.minDepth
            budgetSec = Double(cfg.budgetMs) / 1000.0
            s.maxQDepth = cfg.qDepth
        } else {
            switch difficulty {
            case .easy:
                targetMaxDepth = totalPieces <= 10 ? 4 : 3
                minDepth = 3
                budgetSec = 0.30
                s.maxQDepth = 3
            case .normal:
                targetMaxDepth = totalPieces <= 10 ? 6 : 5
                minDepth = 4
                budgetSec = 0.60
                s.maxQDepth = 4
            case .hard:
                targetMaxDepth = (totalPieces <= 10 ? 9 : (totalPieces <= 14 ? 8 : 7))
                minDepth = 4
                budgetSec = 1.25
                s.maxQDepth = 5
            }
        }
        s.minCompletedDepth = minDepth
        s.deadline = CFAbsoluteTimeGetCurrent() + budgetSec

        // 预先将全部根节点着法拷入本地数组，方便多轮加深重排序
        var rootMoves = [Int32]()

        s.scoreAndOrderMoves(ply: 0, count: rootCount, side: side, ttMove: 0)
        for i in 0..<rootCount {
            let m = s.pickBestMove(ply: 0, startIdx: i, count: rootCount)
            rootMoves.append(m)
        }

        let enemyDen = (side == 0 ? FastSearchTables.redDenSq : FastSearchTables.blueDenSq)
        var prevBestScore = 0
        var lastCompletedOrder = rootMoves
        var lastCompletedScores = [Int](repeating: 0, count: rootCount)
        var lastCompletedPV1 = [Int32](repeating: 0, count: rootCount)
        var lastCompletedPV2 = [Int32](repeating: 0, count: rootCount)

        for depth in 1...targetMaxDepth {
            s.currentRootDepth = depth
            s.aborted = false

            var curScores = [Int](repeating: -Self.inf, count: rootCount)
            var curPV1 = [Int32](repeating: 0, count: rootCount)
            var curPV2 = [Int32](repeating: 0, count: rootCount)

            // 对高阶搜索与提示使用 Aspiration Window，其余使用全窗搜索
            let fullStrength = isPlayerHint || ((levelConfig?.maxDepth ?? (difficulty != .easy ? 7 : 0)) >= 5)
            let useAspiration = fullStrength && depth >= 4
            var aspDelta = 450
            var alpha = useAspiration ? (prevBestScore - aspDelta) : -Self.inf
            var beta = useAspiration ? (prevBestScore + aspDelta) : Self.inf

            var completedIteration = false
            while true {
                var iterAlpha = alpha
                var failHigh = false
                var bestRootScore = -Self.inf
                var stepOk = true

                for i in 0..<rootCount {
                    let m = rootMoves[i]
                    let toSq = Int((m >> 6) & 0x3F)
                    if toSq == enemyDen {
                        curScores[i] = Self.winScore - 1
                        curPV1[i] = 0
                        curPV2[i] = 0
                        if curScores[i] > bestRootScore { bestRootScore = curScores[i] }
                        if curScores[i] > iterAlpha { iterAlpha = curScores[i] }
                        continue
                    }

                    let saved = s.makeSearchMove(m: m, side: side)
                    let childRepCount = s.gameHashCounts[s.fullNodeHash(side: 1 - side)] ?? 0
                    s.pvLen[1] = 0
                    let usePvs = isPlayerHint || ((levelConfig?.maxDepth ?? (difficulty != .easy ? 7 : 0)) >= 4)
                    let rawSc: Int
                    if !usePvs || i == 0 {
                        // 低等级全宽展开以便准确定价；高等级首步全窗 PVS
                        rawSc = -s.negaMax(ply: 1, depth: depth - 1, alpha: -beta, beta: -iterAlpha, side: 1 - side, allowNull: true)
                    } else {
                        // 后续着法采用零窗 PVS
                        var z = -s.negaMax(ply: 1, depth: depth - 1, alpha: -iterAlpha - 1, beta: -iterAlpha, side: 1 - side, allowNull: true)
                        if !s.aborted && z > iterAlpha && z < beta {
                            z = -s.negaMax(ply: 1, depth: depth - 1, alpha: -beta, beta: -iterAlpha, side: 1 - side, allowNull: true)
                        }
                        rawSc = z
                    }
                    s.unmakeSearchMove(m: m, captured: saved.0, savedFrozenSq: saved.1, savedFrozenTurns: saved.2, savedBlueFrenzy: saved.3, savedRedFrenzy: saved.4, savedHash: saved.5)

                    if s.aborted {
                        stepOk = false
                        break
                    }
                    let sc = (childRepCount >= 1 && rawSc > -500 && rawSc < Self.mateThreshold) ? (rawSc - 240) : rawSc
                    curScores[i] = sc
                    curPV1[i] = (s.pvLen[1] >= 1) ? s.pvTable[Self.maxPly] : 0
                    curPV2[i] = (s.pvLen[1] >= 2) ? s.pvTable[Self.maxPly + 1] : 0
                    if sc > bestRootScore { bestRootScore = sc }
                    if sc > iterAlpha { iterAlpha = sc }
                    if useAspiration && iterAlpha >= beta {
                        failHigh = true
                        break
                    }
                }

                if !stepOk { break }

                if useAspiration && (bestRootScore <= alpha || failHigh) {
                    if aspDelta >= 3000 {
                        alpha = -Self.inf
                        beta = Self.inf
                    } else {
                        aspDelta *= 3
                        if bestRootScore <= alpha { alpha = max(-Self.inf, bestRootScore - aspDelta) }
                        if failHigh { beta = min(Self.inf, bestRootScore + aspDelta) }
                    }
                    continue
                }

                completedIteration = true
                prevBestScore = bestRootScore
                break
            }

            if !completedIteration { break }

            // 按该深度最终得分重排根节点走步顺序供下一深度 PVS 使用
            var orderIndices = Array(0..<rootCount)
            orderIndices.sort { curScores[$0] > curScores[$1] }
            lastCompletedOrder = orderIndices.map { rootMoves[$0] }
            lastCompletedScores = orderIndices.map { curScores[$0] }
            lastCompletedPV1 = orderIndices.map { curPV1[$0] }
            lastCompletedPV2 = orderIndices.map { curPV2[$0] }
            rootMoves = lastCompletedOrder

            if abs(prevBestScore) >= Self.mateThreshold { break }
            if CFAbsoluteTimeGetCurrent() >= s.deadline && depth >= minDepth { break }
        }

        return (0..<rootCount).map { idx in
            let m = lastCompletedOrder[idx]
            let pv1 = lastCompletedPV1[idx]
            let pv2 = lastCompletedPV2[idx]
            return FastRootResult(
                fromSq: Int(m & 0x3F),
                toSq: Int((m >> 6) & 0x3F),
                score: lastCompletedScores[idx],
                pv1From: Int(pv1 & 0x3F),
                pv1To: Int((pv1 >> 6) & 0x3F),
                pv2From: Int(pv2 & 0x3F),
                pv2To: Int((pv2 >> 6) & 0x3F)
            )
        }
    }
}

// MARK: - 2. 核心智能游戏引擎 (全员受威胁紧急逃生/入河避险优先体系)

@MainActor
class JungleGameEngine: ObservableObject {
    @Published var board: [Position: Piece] = [:]
    @Published var currentTurn: Player = .blue
    @Published var selectedPos: Position? = nil
    @Published var validMoves: [Position] = []
    @Published var dangerousMoves: Set<Position> = []
    @Published var threatenedPieces: Set<Position> = []
    @Published var winner: Player? = nil
    @Published var isDraw: Bool = false
    @Published var winReason: WinReason? = nil
    
    @Published var optimalAdvice: OptimalMoveAdvice? = nil
    @Published var winAdvantagePercent: Int = 50
    @Published var currentDoctrine: StrategicDoctrine = .lionBlitz
    
    @Published var blueShieldSkillCount: Int = 1
    @Published var redShieldSkillCount: Int = 1
    @Published var blueFrenzySkillCount: Int = 1
    @Published var redFrenzySkillCount: Int = 1
    @Published var blueFreezeSkillCount: Int = 1
    @Published var redFreezeSkillCount: Int = 1
    
    @Published var blueFrenzyRemainingTurns: Int = 0
    @Published var redFrenzyRemainingTurns: Int = 0
    
    @Published var frozenPiecePos: Position? = nil
    @Published var frozenTurns: Int = 0
    @Published var skillBannerText: String? = nil
    
    var shieldSkillCount: Int { skillOwnerCount(\.blueShieldSkillCount, \.redShieldSkillCount) }
    var frenzySkillCount: Int { skillOwnerCount(\.blueFrenzySkillCount, \.redFrenzySkillCount) }
    var freezeSkillCount: Int { skillOwnerCount(\.blueFreezeSkillCount, \.redFreezeSkillCount) }
    var frenzyRemainingTurns: Int {
        activeControlPlayer == .blue ? blueFrenzyRemainingTurns : redFrenzyRemainingTurns
    }
    var activeControlPlayer: Player { isVsAI ? .blue : currentTurn }
    var moveCount: Int { history.filter { !$0.isSkillAction }.count }

    private func skillOwnerCount(_ blueKP: KeyPath<JungleGameEngine, Int>, _ redKP: KeyPath<JungleGameEngine, Int>) -> Int {
        activeControlPlayer == .blue ? self[keyPath: blueKP] : self[keyPath: redKP]
    }
    
    @Published var inspectPiece: Piece? = nil
    @Published var isVsAI: Bool = true
    @Published var aiDifficulty: AIDifficulty = .easy
    @Published var isThinking: Bool = false
    @Published var isSoundMuted: Bool = UserDefaults.standard.bool(forKey: "jungle_chess_sound_muted_v1") {
        didSet {
            UserDefaults.standard.set(isSoundMuted, forKey: "jungle_chess_sound_muted_v1")
        }
    }
    @Published var history: [MoveRecord] = []
    @Published var lastOpponentMove: MoveRecord? = nil
    private var gameEpoch: Int = 0
    private var positionHashHistory: [UInt64] = []
    private var nonProgressPlies: Int = 0
    private var adviceTask: Task<Void, Never>? = nil
    private var aiTask: Task<Void, Never>? = nil

    // MARK: - v2.0 Play Hub · 38 关 · 对战/学习双模式状态
    private let progressStore: JungleProgressStore

    @Published var activeScreen: GameScreen = .playHub
    @Published var playMode: GamePlayMode = .learning
    @Published var currentBattleLevel: Int = 1
    @Published var maxUnlockedLevel: Int = 1
    @Published var clearedLevelCount: Int = 0
    @Published var freeHintBulbsRemaining: Int = JungleLevelSystem.initialFreeHintBulbs
    @Published var battleWins: Int = 0
    @Published var totalCoins: Int = 0
    @Published var lifetimeCoins: Int = 0
    @Published var battleRoundCoins: Int = 0
    @Published var battleWinStreak: Int = 0
    @Published var lastVictoryChestBonus: Int = 0
    @Published var lastCoinPopup: CoinPopupEvent? = nil
    @Published var activeBoardTheme: JungleBoardTheme = .emeraldForest
    @Published var unlockedBoardThemes: Set<JungleBoardTheme> = [.emeraldForest]
    @Published var battleShieldSkillStock: Int = 0
    @Published var battleFrenzySkillStock: Int = 0
    @Published var battleFreezeSkillStock: Int = 0
    @Published var battleHintUnlockedThisTurn: Bool = false
    @Published var battleHintBlockedNotice: Bool = false
    @Published var battleLevelUpMessage: String? = nil

    var isBattleMode: Bool { playMode == .battle }
    var currentLevelConfig: LevelSearchConfig? {
        (isBattleMode && isVsAI) ? JungleLevelSystem.config(for: currentBattleLevel) : nil
    }

    private var currentSimState: SimState {
        SimState(
            frozenPos: frozenPiecePos,
            frozenTurns: frozenTurns,
            blueFrenzyTurns: blueFrenzyRemainingTurns,
            redFrenzyTurns: redFrenzyRemainingTurns
        )
    }

    init(progressStore: JungleProgressStore? = nil) {
        let store = progressStore ?? JungleProgressStore()
        self.progressStore = store
        self.maxUnlockedLevel = store.maxUnlockedLevel
        self.currentBattleLevel = store.selectedLevel
        self.clearedLevelCount = store.clearedLevelCount
        self.freeHintBulbsRemaining = store.freeHintBulbs
        self.battleWins = store.battleWins
        self.totalCoins = store.totalCoins
        self.lifetimeCoins = store.lifetimeCoins
        self.battleWinStreak = store.battleWinStreak
        self.activeBoardTheme = store.activeBoardTheme
        self.unlockedBoardThemes = store.unlockedBoardThemes
        self.battleShieldSkillStock = store.battleShieldSkills
        self.battleFrenzySkillStock = store.battleFrenzySkills
        self.battleFreezeSkillStock = store.battleFreezeSkills
        if CommandLine.arguments.contains("-mockOpponentMove") || CommandLine.arguments.contains("-mockMidGame") {
            self.activeScreen = .learning
        }
        resetGame()
        if CommandLine.arguments.contains("-mockOpponentMove") {
            setupMockOpponentMove()
        } else if CommandLine.arguments.contains("-mockMidGame") {
            setupMockMidGame()
        }
    }

    func selectBattleLevel(_ level: Int) {
        let allowed = max(JungleLevelSystem.minLevel, min(maxUnlockedLevel, level))
        currentBattleLevel = allowed
        progressStore.selectedLevel = allowed
    }

    func enterBattleMode(level: Int? = nil, vsAI: Bool = true) {
        let target = level ?? currentBattleLevel
        let allowed = max(JungleLevelSystem.minLevel, min(maxUnlockedLevel, target))
        currentBattleLevel = allowed
        progressStore.selectedLevel = allowed
        playMode = .battle
        isVsAI = vsAI
        aiDifficulty = .hard
        activeScreen = .battle
        resetGame()
    }

    func enterLearningMode() {
        playMode = .learning
        isVsAI = true
        aiDifficulty = .easy
        activeScreen = .learning
        resetGame()
    }

    func returnToPlayHub() {
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        aiTask?.cancel()
        aiTask = nil
        gameEpoch &+= 1
        isThinking = false
        currentBattleLevel = progressStore.selectedLevel
        battleRoundCoins = 0
        lastVictoryChestBonus = 0
        lastCoinPopup = nil
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        optimalAdvice = nil
        activeScreen = .playHub
    }

    func startNextBattleLevel() {
        if currentBattleLevel < JungleLevelSystem.maxLevel {
            let next = min(maxUnlockedLevel, currentBattleLevel + 1)
            enterBattleMode(level: next, vsAI: true)
        } else {
            resetGame()
        }
    }

    func resetBattleProgressForTesting() {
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
        lastCoinPopup = nil
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        battleLevelUpMessage = nil
    }

    func useBattleHintBulb(synchronous: Bool = false) {
        guard isBattleMode && winner == nil && !isDraw && !isThinking else { return }
        if isVsAI && currentTurn != .blue { return }

        // 同一回合内不重复扣除灯泡
        if battleHintUnlockedThisTurn {
            if optimalAdvice == nil {
                computePlayerOptimalMove()
            }
            autoSelectRecommendedPiece()
            return
        }

        guard freeHintBulbsRemaining > 0 else {
            selectedPos = nil
            validMoves = []
            dangerousMoves = []
            battleHintBlockedNotice = true
            return
        }

        let nextBulbs = freeHintBulbsRemaining - 1
        freeHintBulbsRemaining = nextBulbs
        progressStore.freeHintBulbs = nextBulbs
        battleHintUnlockedThisTurn = true
        battleHintBlockedNotice = false
        playSound(type: .select)

        if synchronous {
            computePlayerOptimalMove()
            autoSelectRecommendedPiece()
        } else {
            computePlayerOptimalMoveAsync()
        }
    }

    private func handleWinDetected(victor: Player, reason: WinReason) {
        winner = victor
        winReason = reason
        winAdvantagePercent = (victor == .blue) ? 100 : 0
        isThinking = false
        battleHintUnlockedThisTurn = false
        optimalAdvice = nil
        playSound(type: .win)

        if isBattleMode && isVsAI && victor == .blue {
            recordBattleVictory()
        } else if isBattleMode && isVsAI && victor == .red {
            // 败局只清零连胜倍率，绝不扣除已有金币（且永不为负）
            battleWinStreak = 0
            progressStore.battleWinStreak = 0
            lastVictoryChestBonus = 0
        }
    }

    private func grantEarnedCoins(_ earned: Int) {
        guard earned > 0 else { return }
        battleRoundCoins += earned
        let nextTotal = max(0, totalCoins + earned)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        let nextLifetime = max(lifetimeCoins + earned, nextTotal)
        lifetimeCoins = nextLifetime
        progressStore.lifetimeCoins = nextLifetime
    }

    /// 阶梯赏金 + 鼠吃象暴击 + 连胜倍率 + 棋盘飘字事件（只在对战模式玩家吃敌子时发放）
    private func awardCaptureCoinIfEligible(capturedPiece: Piece?, attacker: AnimalType, by mover: Player, at position: Position) {
        guard isBattleMode, let captured = capturedPiece, captured.owner != mover else { return }
        guard !isVsAI || mover == .blue else { return }
        let (baseCoins, isCrit) = JungleLevelSystem.baseCaptureReward(attackerRank: attacker.rawValue, capturedRank: captured.type.rawValue)
        let earned = JungleLevelSystem.applyStreakMultiplier(baseCoins: baseCoins, streak: battleWinStreak)
        grantEarnedCoins(earned)
        lastCoinPopup = CoinPopupEvent(
            id: UUID(),
            positionRow: position.row,
            positionCol: position.col,
            amount: earned,
            isCrit: isCrit
        )
    }

    /// 用金币兑换 1 个提示灯泡（余额不足时绝不扣为负数）
    @discardableResult
    func redeemHintBulbWithCoins() -> Bool {
        let cost = JungleLevelSystem.bulbRedeemCost
        guard totalCoins >= cost, freeHintBulbsRemaining < JungleLevelSystem.maxHintBulbsCap else { return false }
        let nextTotal = max(0, totalCoins - cost)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        let nextBulbs = min(JungleLevelSystem.maxHintBulbsCap, freeHintBulbsRemaining + 1)
        freeHintBulbsRemaining = nextBulbs
        progressStore.freeHintBulbs = nextBulbs
        battleHintBlockedNotice = false
        playSound(type: .select)
        return true
    }

    private func redeemSingleBattleSkill(currentStock: Int, updateStock: (Int) -> Void) -> Bool {
        let cost = JungleLevelSystem.singleSkillRedeemCost
        guard totalCoins >= cost, currentStock < JungleLevelSystem.maxSkillStockCap else { return false }
        let nextTotal = max(0, totalCoins - cost)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        updateStock(currentStock + 1)
        playSound(type: .win)
        return true
    }

    /// 用 15 金币兑换 1 次「神兽天降守穴」
    @discardableResult
    func redeemShieldSkillWithCoins() -> Bool {
        redeemSingleBattleSkill(currentStock: battleShieldSkillStock) { nextCount in
            battleShieldSkillStock = nextCount
            progressStore.battleShieldSkills = nextCount
            if isBattleMode {
                blueShieldSkillCount = nextCount
            }
        }
    }

    /// 用 15 金币兑换 1 次「妙手越级」
    @discardableResult
    func redeemFrenzySkillWithCoins() -> Bool {
        redeemSingleBattleSkill(currentStock: battleFrenzySkillStock) { nextCount in
            battleFrenzySkillStock = nextCount
            progressStore.battleFrenzySkills = nextCount
            if isBattleMode {
                blueFrenzySkillCount = nextCount
            }
        }
    }

    /// 用 15 金币兑换 1 次「寒冰禁锢」
    @discardableResult
    func redeemFreezeSkillWithCoins() -> Bool {
        redeemSingleBattleSkill(currentStock: battleFreezeSkillStock) { nextCount in
            battleFreezeSkillStock = nextCount
            progressStore.battleFreezeSkills = nextCount
            if isBattleMode {
                blueFreezeSkillCount = nextCount
            }
        }
    }

    /// 切换已解锁棋盘主题，或消费金币永久解锁新主题
    @discardableResult
    func selectOrUnlockBoardTheme(_ theme: JungleBoardTheme) -> Bool {
        if unlockedBoardThemes.contains(theme) {
            activeBoardTheme = theme
            progressStore.activeBoardTheme = theme
            playSound(type: .select)
            return true
        }
        let cost = theme.unlockCost
        guard totalCoins >= cost else { return false }
        let nextTotal = max(0, totalCoins - cost)
        totalCoins = nextTotal
        progressStore.totalCoins = nextTotal
        var nextUnlocked = unlockedBoardThemes
        nextUnlocked.insert(theme)
        unlockedBoardThemes = nextUnlocked
        progressStore.unlockedBoardThemes = nextUnlocked
        activeBoardTheme = theme
        progressStore.activeBoardTheme = theme
        playSound(type: .win)
        return true
    }

    private func recordBattleVictory() {
        battleWins += 1
        progressStore.battleWins = battleWins
        let nextStreak = battleWinStreak + 1
        battleWinStreak = nextStreak
        progressStore.battleWinStreak = nextStreak
        let chestBonus = JungleLevelSystem.victoryChestReward(level: currentBattleLevel, winStreak: nextStreak)
        lastVictoryChestBonus = chestBonus
        grantEarnedCoins(chestBonus)

        if currentBattleLevel > clearedLevelCount {
            clearedLevelCount = currentBattleLevel
            progressStore.clearedLevelCount = clearedLevelCount
        }
        if currentBattleLevel >= maxUnlockedLevel && maxUnlockedLevel < JungleLevelSystem.maxLevel {
            let unlocked = maxUnlockedLevel + 1
            maxUnlockedLevel = unlocked
            progressStore.maxUnlockedLevel = unlocked
            progressStore.selectedLevel = unlocked
            battleLevelUpMessage = JungleLanguageManager.shared.levelUnlockedToast(unlocked)
        } else if currentBattleLevel == JungleLevelSystem.maxLevel {
            battleLevelUpMessage = JungleLanguageManager.shared.all38ClearedToast
        }
    }
    
    func toggleSoundMute() {
        isSoundMuted.toggle()
        if !isSoundMuted {
            playSound(type: .select)
        }
    }

    func setupMockOpponentMove() {
        let from = Position(row: 2, col: 2)
        let to = Position(row: 3, col: 2)
        let piece = Piece(type: .leopard, owner: .red)
        board.removeValue(forKey: from)
        board[to] = piece
        lastOpponentMove = MoveRecord(from: from, to: to, movedPiece: piece, capturedPiece: nil)
        currentTurn = .blue
        updateRoundEvaluation()
    }
    
    func setupMockMidGame() {
        board.removeAll()
        board[Position(row: 0, col: 0)] = Piece(type: .lion, owner: .red)
        board[Position(row: 0, col: 6)] = Piece(type: .tiger, owner: .red)
        board[Position(row: 1, col: 1)] = Piece(type: .dog, owner: .red)
        board[Position(row: 3, col: 3)] = Piece(type: .wolf, owner: .red)
        board[Position(row: 2, col: 6)] = Piece(type: .elephant, owner: .red)
        board[Position(row: 3, col: 1)] = Piece(type: .rat, owner: .red)
        
        board[Position(row: 4, col: 2)] = Piece(type: .leopard, owner: .blue)
        board[Position(row: 5, col: 4)] = Piece(type: .rat, owner: .blue)
        board[Position(row: 6, col: 0)] = Piece(type: .elephant, owner: .blue)
        board[Position(row: 5, col: 6)] = Piece(type: .lion, owner: .blue)
        board[Position(row: 7, col: 1)] = Piece(type: .cat, owner: .blue)
        board[Position(row: 7, col: 5)] = Piece(type: .dog, owner: .blue)
        board[Position(row: 8, col: 0)] = Piece(type: .tiger, owner: .blue)
        
        currentTurn = .blue
        selectedPos = Position(row: 4, col: 2)
        validMoves = [Position(row: 3, col: 2), Position(row: 4, col: 3), Position(row: 5, col: 2)]
        dangerousMoves = [Position(row: 3, col: 3)]
        updateRoundEvaluation()
    }
    
    nonisolated static func getTileType(at pos: Position) -> TileType {
        let r = pos.row
        let c = pos.col
        
        if r == 0 && c == 3 { return .den(owner: .red) }
        if r == 8 && c == 3 { return .den(owner: .blue) }
        
        if (r == 0 && (c == 2 || c == 4)) || (r == 1 && c == 3) {
            return .trap(owner: .red)
        }
        if (r == 8 && (c == 2 || c == 4)) || (r == 7 && c == 3) {
            return .trap(owner: .blue)
        }
        
        if (3...5).contains(r) && (c == 1 || c == 2 || c == 4 || c == 5) {
            return .river
        }
        
        return .land
    }

    func getTileType(at pos: Position) -> TileType {
        Self.getTileType(at: pos)
    }
    
    func resetGame() {
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        aiTask?.cancel()
        aiTask = nil
        gameEpoch &+= 1
        isThinking = false
        board.removeAll()
        history.removeAll()
        positionHashHistory.removeAll()
        nonProgressPlies = 0
        lastOpponentMove = nil
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
        threatenedPieces = []
        winner = nil
        isDraw = false
        winReason = nil
        optimalAdvice = nil
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false
        battleLevelUpMessage = nil
        battleRoundCoins = 0
        lastVictoryChestBonus = 0
        lastCoinPopup = nil
        winAdvantagePercent = 50
        currentTurn = .blue
        
        if isBattleMode {
            blueShieldSkillCount = battleShieldSkillStock
            blueFrenzySkillCount = battleFrenzySkillStock
            blueFreezeSkillCount = battleFreezeSkillStock
            redShieldSkillCount = isVsAI ? 1 : 0
            redFrenzySkillCount = isVsAI ? 1 : 0
            redFreezeSkillCount = isVsAI ? 1 : 0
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
        frozenPiecePos = nil
        frozenTurns = 0
        skillBannerText = nil
        
        currentDoctrine = StrategicDoctrine.allCases.randomElement() ?? .lionBlitz
        
        // 红方初始
        board[Position(row: 0, col: 0)] = Piece(type: .lion, owner: .red)
        board[Position(row: 0, col: 6)] = Piece(type: .tiger, owner: .red)
        board[Position(row: 1, col: 1)] = Piece(type: .dog, owner: .red)
        board[Position(row: 1, col: 5)] = Piece(type: .cat, owner: .red)
        board[Position(row: 2, col: 0)] = Piece(type: .rat, owner: .red)
        board[Position(row: 2, col: 2)] = Piece(type: .leopard, owner: .red)
        board[Position(row: 2, col: 4)] = Piece(type: .wolf, owner: .red)
        board[Position(row: 2, col: 6)] = Piece(type: .elephant, owner: .red)
        
        // 蓝方初始
        board[Position(row: 8, col: 6)] = Piece(type: .lion, owner: .blue)
        board[Position(row: 8, col: 0)] = Piece(type: .tiger, owner: .blue)
        board[Position(row: 7, col: 5)] = Piece(type: .dog, owner: .blue)
        board[Position(row: 7, col: 1)] = Piece(type: .cat, owner: .blue)
        board[Position(row: 6, col: 6)] = Piece(type: .rat, owner: .blue)
        board[Position(row: 6, col: 4)] = Piece(type: .leopard, owner: .blue)
        board[Position(row: 6, col: 2)] = Piece(type: .wolf, owner: .blue)
        board[Position(row: 6, col: 0)] = Piece(type: .elephant, owner: .blue)
        
        positionHashHistory.append(JungleZobrist.computeHash(board: board, player: currentTurn, state: currentSimState))
        updateRoundEvaluation()
    }

    private func makeSkillSnapshotRecord(from: Position, to: Position, piece: Piece, existing: Piece?) -> MoveRecord {
        MoveRecord(
            from: from, to: to, movedPiece: piece,
            capturedPiece: existing,
            isSkillAction: true,
            blueShieldCount: blueShieldSkillCount,
            redShieldCount: redShieldSkillCount,
            blueFrenzyCount: blueFrenzySkillCount,
            redFrenzyCount: redFrenzySkillCount,
            blueFreezeCount: blueFreezeSkillCount,
            redFreezeCount: redFreezeSkillCount,
            blueFrenzyTurns: blueFrenzyRemainingTurns,
            redFrenzyTurns: redFrenzyRemainingTurns,
            frozenPos: frozenPiecePos,
            frozenTurnsCount: frozenTurns,
            bannerText: skillBannerText,
            previousTurn: currentTurn,
            previousMoveCount: history.count,
            previousNonProgressPlies: nonProgressPlies
        )
    }

    func activateFrenzySkill(for player: Player? = nil) {
        let targetPlayer = player ?? activeControlPlayer
        guard winner == nil && !isDraw && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        if targetPlayer == .blue {
            guard blueFrenzySkillCount > 0 else { return }
            if let anchor = board.first(where: { $0.value.owner == .blue }) {
                history.append(makeSkillSnapshotRecord(from: anchor.key, to: anchor.key, piece: anchor.value, existing: nil))
            }
            blueFrenzySkillCount -= 1
            if isBattleMode {
                battleFrenzySkillStock = max(0, blueFrenzySkillCount)
                progressStore.battleFrenzySkills = battleFrenzySkillStock
            }
            blueFrenzyRemainingTurns = 2
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.frenzyBannerText
                : JungleLanguageManager.shared.pvpFrenzyBannerText(player: JungleLanguageManager.shared.playerName(.blue))
        } else {
            guard redFrenzySkillCount > 0 else { return }
            if let anchor = board.first(where: { $0.value.owner == .red }) {
                history.append(makeSkillSnapshotRecord(from: anchor.key, to: anchor.key, piece: anchor.value, existing: nil))
            }
            redFrenzySkillCount -= 1
            redFrenzyRemainingTurns = 2
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.aiFrenzyBannerText
                : JungleLanguageManager.shared.pvpFrenzyBannerText(player: JungleLanguageManager.shared.playerName(.red))
        }
        if let sel = selectedPos {
            validMoves = calculateValidMoves(from: sel)
            dangerousMoves = !isBattleMode ? calculateDangerousMoves(from: sel, moves: validMoves) : []
        }
        playSound(type: .win)
        updateRoundEvaluation()
    }
    
    func activateShieldRecallSkill(for player: Player? = nil, preferredDefender: Position? = nil) {
        let targetPlayer = player ?? activeControlPlayer
        guard winner == nil && !isDraw && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        let hasCharge = (targetPlayer == .blue) ? (blueShieldSkillCount > 0) : (redShieldSkillCount > 0)
        guard hasCharge else { return }

        let targetGate = (targetPlayer == .blue) ? Position(row: 7, col: 3) : Position(row: 1, col: 3)
        let enemyDen = (targetPlayer == .blue) ? Position(row: 0, col: 3) : Position(row: 8, col: 3)
        var bestPiecePos: Position? = nil
        var bestPiece: Piece? = nil

        if let pref = preferredDefender, let p = board[pref], p.owner == targetPlayer, pref != targetGate {
            bestPiecePos = pref
            bestPiece = p
        } else {
            var bestScore = Int.min
            for (pos, p) in board where p.owner == targetPlayer && pos != targetGate {
                let distToEnemyDen = abs(pos.row - enemyDen.row) + abs(pos.col - enemyDen.col)
                var score = p.type.pieceValue * 10
                // Do not pull back an attacker already threatening opponent's den gate unless forced
                if distToEnemyDen <= 2 { score -= 25000 }
                // Prefer pieces that are NOT already adjacent/defending targetGate
                let distToGate = abs(pos.row - targetGate.row) + abs(pos.col - targetGate.col)
                if distToGate <= 1 { score -= 2500 }
                if score > bestScore {
                    bestScore = score
                    bestPiecePos = pos
                    bestPiece = p
                }
            }
        }

        guard let fromPos = bestPiecePos, let piece = bestPiece else { return }
        let existing = board[targetGate]
        // Store `existing` even for friendly swaps so `undo()` restores both pieces losslessly.
        let record = makeSkillSnapshotRecord(from: fromPos, to: targetGate, piece: piece, existing: existing)
        history.append(record)

        if targetPlayer == .blue {
            blueShieldSkillCount -= 1
            if isBattleMode {
                battleShieldSkillStock = max(0, blueShieldSkillCount)
                progressStore.battleShieldSkills = battleShieldSkillStock
            }
        } else {
            redShieldSkillCount -= 1
        }

        if let existing = existing, existing.owner == targetPlayer {
            board[fromPos] = existing
            board[targetGate] = piece
            if fromPos == frozenPiecePos { frozenPiecePos = targetGate }
            else if targetGate == frozenPiecePos { frozenPiecePos = fromPos }
        } else {
            board.removeValue(forKey: fromPos)
            board[targetGate] = piece
            awardCaptureCoinIfEligible(capturedPiece: existing, attacker: piece.type, by: targetPlayer, at: targetGate)
            if fromPos == frozenPiecePos {
                frozenPiecePos = targetGate
            } else if targetGate == frozenPiecePos {
                // Captured frozen opponent standing at targetGate: clear freeze cleanly
                frozenPiecePos = nil
                frozenTurns = 0
            }
            if existing != nil && checkWin(afterMoveTo: targetGate, by: targetPlayer) {
                selectedPos = nil
                validMoves = []
                dangerousMoves = []
                handleWinDetected(victor: targetPlayer, reason: .allCaptured)
                return
            }
        }

        // Refresh selection hints after board changes
        if selectedPos == fromPos || selectedPos == targetGate {
            selectedPos = nil
            validMoves = []
            dangerousMoves = []
        } else if let sel = selectedPos {
            validMoves = calculateValidMoves(from: sel)
            dangerousMoves = !isBattleMode ? calculateDangerousMoves(from: sel, moves: validMoves) : []
        }

        if targetPlayer == .blue {
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.shieldBannerText(pieceName: piece.type.name)
                : JungleLanguageManager.shared.pvpShieldBannerText(player: JungleLanguageManager.shared.playerName(.blue), pieceName: piece.type.name)
        } else {
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.aiShieldBannerText(pieceName: piece.type.name)
                : JungleLanguageManager.shared.pvpShieldBannerText(player: JungleLanguageManager.shared.playerName(.red), pieceName: piece.type.name)
        }
        playSound(type: .win)
        updateRoundEvaluation()
    }
    
    func activateFreezeSkill(for player: Player? = nil) {
        let targetPlayer = player ?? activeControlPlayer
        guard winner == nil && !isDraw && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        let hasCharge = (targetPlayer == .blue) ? (blueFreezeSkillCount > 0) : (redFreezeSkillCount > 0)
        guard hasCharge else { return }

        let opponent = targetPlayer.opponent
        let defendedDen = (targetPlayer == .blue) ? Position(row: 8, col: 3) : Position(row: 0, col: 3)
        let oppFrenzy = (opponent == .blue) ? blueFrenzyRemainingTurns : redFrenzyRemainingTurns
        let simState = currentSimState
        var targetPos: Position? = nil
        var highestScore = Int.min

        for (pos, p) in board where p.owner == opponent && pos != frozenPiecePos {
            let moves = Self.calculateValidMovesOnBoard(boardState: board, from: pos, state: simState)
            let legalFlag = moves.isEmpty ? 0 : 1
            let distToDen = abs(pos.row - defendedDen.row) + abs(pos.col - defendedDen.col)
            var score = p.type.pieceValue - (distToDen * 150) + (legalFlag * 500)
            if moves.contains(defendedDen) {
                score += 6000
            } else if distToDen <= 2 {
                score += 1800
            }
            if oppFrenzy > 0 && legalFlag > 0 { score += 900 }
            if score > highestScore {
                highestScore = score
                targetPos = pos
            }
        }

        guard let freezeTarget = targetPos, let targetPiece = board[freezeTarget] else { return }
        history.append(makeSkillSnapshotRecord(from: freezeTarget, to: freezeTarget, piece: targetPiece, existing: nil))

        if targetPlayer == .blue {
            blueFreezeSkillCount -= 1
            if isBattleMode {
                battleFreezeSkillStock = max(0, blueFreezeSkillCount)
                progressStore.battleFreezeSkills = battleFreezeSkillStock
            }
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.freezeBannerText(pieceName: targetPiece.type.name)
                : JungleLanguageManager.shared.pvpFreezeBannerText(player: JungleLanguageManager.shared.playerName(.blue), pieceName: targetPiece.type.name)
        } else {
            redFreezeSkillCount -= 1
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.aiFreezeBannerText(pieceName: targetPiece.type.name)
                : JungleLanguageManager.shared.pvpFreezeBannerText(player: JungleLanguageManager.shared.playerName(.red), pieceName: targetPiece.type.name)
        }
        frozenPiecePos = freezeTarget
        frozenTurns = 1
        if let sel = selectedPos {
            validMoves = calculateValidMoves(from: sel)
            dangerousMoves = !isBattleMode ? calculateDangerousMoves(from: sel, moves: validMoves) : []
        }
        playSound(type: .win)
        updateRoundEvaluation()
    }
    
    func handleTileTap(at pos: Position) {
        guard winner == nil && !isDraw && !isThinking else { return }
        if isVsAI && currentTurn != .blue { return }
        
        let clickedPiece = board[pos]
        
        if let selected = selectedPos, validMoves.contains(pos) {
            makeMove(from: selected, to: pos)
            return
        }
        
        if let piece = clickedPiece, piece.owner == currentTurn {
            if pos == frozenPiecePos {
                playSound(type: .select)
                return
            }
            battleHintBlockedNotice = false
            selectedPos = pos
            inspectPiece = piece
            validMoves = calculateValidMoves(from: pos)
            dangerousMoves = !isBattleMode ? calculateDangerousMoves(from: pos, moves: validMoves) : []
            playSound(type: .select)
            return
        }
        
        if let piece = clickedPiece {
            inspectPiece = piece
            selectedPos = nil
            validMoves = []
            dangerousMoves = []
            return
        }
        
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
    }
    
    func makeMove(from: Position, to: Position, preserveSkillBanner: Bool = false) {
        guard winner == nil && !isDraw else { return }
        guard let movingPiece = board[from] else { return }
        let capturedPiece = board[to]
        let isRiverJump = (movingPiece.type == .lion || movingPiece.type == .tiger) &&
                          (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)
        
        let record = MoveRecord(
            from: from, to: to, movedPiece: movingPiece, capturedPiece: capturedPiece,
            isSkillAction: false,
            blueShieldCount: blueShieldSkillCount,
            redShieldCount: redShieldSkillCount,
            blueFrenzyCount: blueFrenzySkillCount,
            redFrenzyCount: redFrenzySkillCount,
            blueFreezeCount: blueFreezeSkillCount,
            redFreezeCount: redFreezeSkillCount,
            blueFrenzyTurns: blueFrenzyRemainingTurns,
            redFrenzyTurns: redFrenzyRemainingTurns,
            frozenPos: frozenPiecePos,
            frozenTurnsCount: frozenTurns,
            bannerText: skillBannerText,
            previousTurn: currentTurn,
            previousMoveCount: history.count,
            previousNonProgressPlies: nonProgressPlies
        )
        history.append(record)
        if movingPiece.owner == .red || !isVsAI {
            lastOpponentMove = record
        } else {
            lastOpponentMove = nil
        }
        
        board.removeValue(forKey: from)
        board[to] = movingPiece
        nonProgressPlies = (capturedPiece != nil) ? 0 : (nonProgressPlies + 1)
        awardCaptureCoinIfEligible(capturedPiece: capturedPiece, attacker: movingPiece.type, by: movingPiece.owner, at: to)
        
        if capturedPiece != nil {
            playSound(type: .capture)
        } else if isRiverJump {
            playSound(type: .move)
        } else {
            playSound(type: .move)
        }
        
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
        threatenedPieces = []
        optimalAdvice = nil
        battleHintUnlockedThisTurn = false
        battleHintBlockedNotice = false

        let nextState = Self.advanceSimState(
            state: currentSimState,
            afterMoveFrom: from,
            to: to,
            mover: movingPiece.owner,
            boardAfterMove: board
        )
        blueFrenzyRemainingTurns = nextState.blueFrenzyTurns
        redFrenzyRemainingTurns = nextState.redFrenzyTurns
        frozenPiecePos = nextState.frozenPos
        frozenTurns = nextState.frozenTurns
        
        if !preserveSkillBanner && blueFrenzyRemainingTurns == 0 && redFrenzyRemainingTurns == 0 && frozenPiecePos == nil {
            skillBannerText = nil
        }
        
        if checkWin(afterMoveTo: to, by: movingPiece.owner) {
            let winR: WinReason
            if case .den(let owner) = Self.getTileType(at: to), owner != movingPiece.owner {
                winR = .denEntry
            } else {
                winR = .allCaptured
            }
            handleWinDetected(victor: movingPiece.owner, reason: winR)
            return
        }
        
        currentTurn = currentTurn.opponent
        
        // 困毙胜负判定：先检查是否仅因寒冰禁锢导致唯一棋子无法动弹，若解除冰封也无合法走步才是真困毙
        if !hasLegalMoves(for: currentTurn) {
            if frozenPiecePos != nil && hasLegalMoves(for: currentTurn, ignoreFreeze: true) {
                let skippedPlayer = currentTurn
                let skippedName = JungleLanguageManager.shared.playerName(skippedPlayer)
                frozenPiecePos = nil
                frozenTurns = 0
                if skippedPlayer == .blue && blueFrenzyRemainingTurns > 0 { blueFrenzyRemainingTurns -= 1 }
                else if skippedPlayer == .red && redFrenzyRemainingTurns > 0 { redFrenzyRemainingTurns -= 1 }
                skillBannerText = JungleLanguageManager.shared.freezeThawedSkipBanner(skippedPlayer: skippedName)
                currentTurn = skippedPlayer.opponent
            } else {
                handleWinDetected(victor: currentTurn.opponent, reason: .stalemate)
                return
            }
        }
        
        let stateHash = JungleZobrist.computeHash(board: board, player: currentTurn, state: currentSimState)
        positionHashHistory.append(stateHash)
        let repCount = positionHashHistory.reduce(0) { $0 + ($1 == stateHash ? 1 : 0) }
        if repCount >= 3 || nonProgressPlies >= 120 {
            isDraw = true
            winReason = nil
            winAdvantagePercent = 50
            optimalAdvice = nil
            isThinking = false
            return
        }
        
        updateRoundEvaluation()
        
        if isVsAI && currentTurn == .red {
            scheduleAIMove()
        }
    }

    private func scheduleAIMove() {
        aiTask?.cancel()
        aiTask = nil
        isThinking = true
        optimalAdvice = nil
        gameEpoch &+= 1
        let epoch = gameEpoch
        let delayNs: UInt64 = 180_000_000

        aiTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: delayNs)
            guard !Task.isCancelled else { return }
            guard let self = self,
                  self.gameEpoch == epoch,
                  self.isVsAI,
                  self.currentTurn == .red,
                  self.winner == nil,
                  !self.isDraw,
                  self.isThinking else { return }

            let bannerBefore = self.skillBannerText
            self.evaluateAndTriggerAISkills()
            let triggeredSkillBanner = (self.skillBannerText != nil && self.skillBannerText != bannerBefore)

            if self.winner != nil || self.isDraw || self.currentTurn != .red {
                self.isThinking = false
                return
            }

            let boardSnap = self.board
            let stateSnap = self.currentSimState
            let historySnap = self.history
            let doctrineSnap = self.currentDoctrine
            let difficultySnap = self.aiDifficulty
            let levelConfigSnap = self.currentLevelConfig
            let repSnap = self.positionHashHistory

            let rawCandidates: [RawMoveCandidate] = await Task.detached(priority: .userInitiated) {
                JungleGameEngine.searchRawCandidates(
                    boardState: boardSnap,
                    playerSide: .red,
                    state: stateSnap,
                    history: historySnap,
                    doctrine: doctrineSnap,
                    difficulty: difficultySnap,
                    repetitionHashes: repSnap,
                    isPlayerHint: false,
                    levelConfig: levelConfigSnap
                )
            }.value

            guard !Task.isCancelled else { return }
            guard self.gameEpoch == epoch,
                  self.isVsAI,
                  self.currentTurn == .red,
                  self.winner == nil,
                  !self.isDraw,
                  self.isThinking else { return }
            self.isThinking = false
            self.commitAIChoice(rawCandidates: rawCandidates, preserveSkillBanner: triggeredSkillBanner)
        }
    }
    
    func hasLegalMoves(for player: Player, ignoreFreeze: Bool = false) -> Bool {
        let state = ignoreFreeze ? SimState(frozenPos: nil, frozenTurns: 0, blueFrenzyTurns: blueFrenzyRemainingTurns, redFrenzyTurns: redFrenzyRemainingTurns) : currentSimState
        for (pos, piece) in board where piece.owner == player {
            if !Self.calculateValidMovesOnBoard(boardState: board, from: pos, state: state).isEmpty {
                return true
            }
        }
        return false
    }
    
    func undo() {
        // 对战模式彻底禁用悔棋
        guard !isBattleMode else { return }
        guard !history.isEmpty, winner == nil, !isDraw else { return }
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        aiTask?.cancel()
        aiTask = nil
        gameEpoch &+= 1
        isThinking = false

        var undoneOnce = false
        while let last = history.popLast() {
            if last.from != last.to {
                board[last.from] = last.movedPiece
                if let captured = last.capturedPiece {
                    board[last.to] = captured
                } else {
                    board.removeValue(forKey: last.to)
                }
            } else {
                board[last.from] = last.movedPiece
            }
            if !last.isSkillAction && positionHashHistory.count > 1 {
                positionHashHistory.removeLast()
            }
            nonProgressPlies = last.previousNonProgressPlies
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

            // In vsAI mode, never stop on Red's turn — keep popping Red's move/skills until Blue's turn is restored.
            if !isVsAI || currentTurn == .blue {
                break
            }
        }

        if isVsAI && currentTurn != .blue && undoneOnce {
            currentTurn = .blue
        }
        
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
        threatenedPieces = []
        lastOpponentMove = history.last(where: { !$0.isSkillAction && $0.movedPiece.owner != currentTurn })
        updateRoundEvaluation()
        playSound(type: .undo)
    }
    
    func executeBestAdvice() {
        guard winner == nil && !isDraw && !isThinking else { return }
        guard currentTurn == .blue || !isVsAI else { return }
        if isBattleMode && !battleHintUnlockedThisTurn { return }
        if let advice = optimalAdvice {
            makeMove(from: advice.from, to: advice.to)
        } else if !isBattleMode {
            computePlayerOptimalMove()
            if let advice = optimalAdvice {
                makeMove(from: advice.from, to: advice.to)
            }
        }
    }
    
    func autoSelectRecommendedPiece() {
        guard winner == nil && !isDraw && !isThinking else { return }
        guard currentTurn == .blue || !isVsAI else { return }
        if let advice = optimalAdvice {
            selectedPos = advice.from
            inspectPiece = advice.piece
            validMoves = calculateValidMoves(from: advice.from)
            dangerousMoves = !isBattleMode ? calculateDangerousMoves(from: advice.from, moves: validMoves) : []
        }
    }
    
    func updateRoundEvaluation() {
        if winner == .blue {
            winAdvantagePercent = 100
            optimalAdvice = nil
            threatenedPieces = []
            return
        }
        if winner == .red {
            winAdvantagePercent = 0
            optimalAdvice = nil
            threatenedPieces = []
            return
        }
        if isDraw {
            winAdvantagePercent = 50
            optimalAdvice = nil
            threatenedPieces = []
            return
        }
        
        let playerTarget: Player = isVsAI ? .blue : currentTurn
        scanThreatenedPieces(for: playerTarget)
        
        var blueDistToDen = 99
        var redDistToDen = 99
        for (pos, piece) in board {
            if piece.owner == .blue {
                let dist = abs(pos.row - 0) + abs(pos.col - 3)
                blueDistToDen = min(blueDistToDen, dist)
            } else {
                let dist = abs(pos.row - 8) + abs(pos.col - 3)
                redDistToDen = min(redDistToDen, dist)
            }
        }
        if currentTurn == .blue && blueDistToDen <= 1 {
            winAdvantagePercent = 99
        } else if currentTurn == .red && redDistToDen <= 1 {
            winAdvantagePercent = 1
        } else {
            let boardScore = Self.evaluateBoardScore(
                customBoard: board,
                for: .blue,
                state: currentSimState,
                doctrine: currentDoctrine,
                moveCount: moveCount
            )
            var percent = Int((100.0 / (1.0 + exp(-Double(boardScore) / 4800.0))).rounded())
            if blueDistToDen <= 3 { percent = max(percent, 85) }
            if blueDistToDen <= 1 { percent = max(percent, 96) }
            if redDistToDen <= 2 { percent = min(percent, 25) }
            if redDistToDen <= 1 && !(currentTurn == .blue && blueDistToDen <= 1) {
                percent = min(percent, 10)
            }
            winAdvantagePercent = max(5, min(99, percent))
        }
        
        if isBattleMode {
            if !battleHintUnlockedThisTurn {
                adviceTask?.cancel()
                adviceTask = nil
                optimalAdvice = nil
            }
            threatenedPieces = []
            return
        }

        if isVsAI && currentTurn == .red {
            adviceTask?.cancel()
            adviceTask = nil
            optimalAdvice = nil
            return
        }
        computePlayerOptimalMoveAsync()
    }
    
    private func scanThreatenedPieces(for player: Player) {
        if isBattleMode {
            self.threatenedPieces = []
            return
        }
        var threatened = Set<Position>()
        let opponent = player.opponent
        let state = currentSimState
        for (oppPos, oppPiece) in board where oppPiece.owner == opponent {
            let oppMoves = Self.calculateValidMovesOnBoard(boardState: board, from: oppPos, state: state)
            for targetPos in oppMoves {
                if let targetPiece = board[targetPos], targetPiece.owner == player {
                    threatened.insert(targetPos)
                }
            }
        }
        self.threatenedPieces = threatened
    }

    nonisolated static func advanceSimState(
        state: SimState,
        afterMoveFrom from: Position,
        to: Position,
        mover: Player,
        boardAfterMove: [Position: Piece]
    ) -> SimState {
        var next = state
        if mover == .blue && next.blueFrenzyTurns > 0 {
            next.blueFrenzyTurns -= 1
        }
        if mover == .red && next.redFrenzyTurns > 0 {
            next.redFrenzyTurns -= 1
        }
        if let fPos = next.frozenPos {
            if boardAfterMove[fPos] == nil || to == fPos {
                next.frozenPos = nil
                next.frozenTurns = 0
            } else if let fPiece = boardAfterMove[fPos], fPiece.owner == mover {
                next.frozenTurns -= 1
                if next.frozenTurns <= 0 {
                    next.frozenPos = nil
                }
            }
        }
        return next
    }
    
    // 检查某个位置的棋子是否正在被敌人直接威胁
    nonisolated static func isPositionThreatened(pos: Position, piece: Piece, boardState: [Position: Piece], state: SimState = SimState()) -> Bool {
        let opponent = piece.owner.opponent
        for (oppPos, oppPiece) in boardState where oppPiece.owner == opponent {
            let oppMoves = calculateValidMovesOnBoard(boardState: boardState, from: oppPos, state: state)
            if oppMoves.contains(pos) {
                return true
            }
        }
        return false
    }

    private func isPositionThreatened(pos: Position, piece: Piece, boardState: [Position: Piece]) -> Bool {
        Self.isPositionThreatened(pos: pos, piece: piece, boardState: boardState, state: currentSimState)
    }
    
    // 检查重复往复循环步数 (禁长捉/破死循环 - 扩大16步检测并捕捉三步绕圈，逃命与吃子绝不惩罚)
    nonisolated static func calculateRepetitionPenalty(
        history: [MoveRecord],
        from: Position,
        to: Position,
        piece: Piece,
        isUnderThreat: Bool,
        isCapture: Bool
    ) -> Int {
        if isUnderThreat || isCapture { return 0 }
        
        var penalty = 0
        let recentMoves = history.filter { !$0.isSkillAction }.suffix(16).filter { $0.movedPiece.owner == piece.owner }
        
        var backAndForthCount = 0
        var visitedCount = 0
        
        for past in recentMoves {
            if past.from == to && past.to == from && past.movedPiece.type == piece.type {
                backAndForthCount += 1
            }
            if past.to == to && past.movedPiece.type == piece.type {
                visitedCount += 1
            }
        }
        
        if backAndForthCount >= 1 {
            penalty += 2500 * backAndForthCount
        }
        if visitedCount >= 2 {
            penalty += 1200 * (visitedCount - 1)
        }
        return penalty
    }
    
    // MARK: - 🧠 棋局估值函数 (宗师级位置热力图与战术矩阵)
    nonisolated static func evaluateBoardScore(
        customBoard: [Position: Piece],
        for player: Player,
        state: SimState = SimState(),
        doctrine: StrategicDoctrine = .lionBlitz,
        moveCount: Int = 20
    ) -> Int {
        return FastSearchEngine.evaluateStaticBoard(customBoard: customBoard, for: player, state: state)
    }

    func evaluateBoardScore(customBoard: [Position: Piece], for player: Player) -> Int {
        Self.evaluateBoardScore(
            customBoard: customBoard,
            for: player,
            state: currentSimState,
            doctrine: currentDoctrine,
            moveCount: moveCount
        )
    }
    
    func isSquareCoveredByFriendly(boardState: [Position: Piece], pos: Position, owner: Player) -> Bool {
        let state = currentSimState
        for (friendPos, friendPiece) in boardState where friendPiece.owner == owner && friendPos != pos {
            let moves = Self.calculateValidMovesOnBoard(boardState: boardState, from: friendPos, state: state)
            if moves.contains(pos) {
                return true
            }
        }
        return false
    }
    
    // MARK: - 👑 宗师级 Alpha-Beta 搜索核心辅助模型与算法
    struct SimMove: Equatable, Sendable {
        let from: Position
        let to: Position
        let piece: Piece
        let captured: Piece?
        var isWin: Bool = false
    }

    private enum TTFlag: Int, Sendable {
        case exact = 0
        case lowerBound = 1
        case upperBound = 2
    }

    private struct TTEntry: Sendable {
        let depth: Int
        let flag: TTFlag
        let score: Int
    }

    private enum AdviceKind: Sendable {
        case win
        case counterKill(invaderType: AnimalType)
        case blockGate(invaderType: AnimalType)
        case fallBack(invaderType: AnimalType)
        case ratSwimEvade
        case ratFlee
        case pieceRetreat
        case huntRiverRat
        case underwaterPursuit
        case protectElephant
        case elephantEscape
        case flankRat
        case profitableTrade(captured: AnimalType, oppKiller: AnimalType?)
        case badTrade(captured: AnimalType)
        case freeCapture(captured: AnimalType, isJumpRiver: Bool)
        case assaultDen
        case approachDen
        case recommended
    }

    private struct RawMoveCandidate: Sendable {
        let from: Position
        let to: Position
        let piece: Piece
        let score: Int
        let kind: AdviceKind
        let bestOppPieceType: AnimalType?
        let isEmergency: Bool
        let isWin: Bool
        let isTrade: Bool
    }
    
    nonisolated private static func getAllSimMovesForPlayer(boardState: [Position: Piece], for player: Player, state: SimState) -> [SimMove] {
        var moves: [SimMove] = []
        moves.reserveCapacity(28)
        for (pos, piece) in boardState where piece.owner == player {
            let dests = calculateValidMovesOnBoard(boardState: boardState, from: pos, state: state)
            for dest in dests {
                let cap = boardState[dest]
                var isWin = false
                if case .den(let owner) = getTileType(at: dest), owner != player {
                    isWin = true
                }
                moves.append(SimMove(from: pos, to: dest, piece: piece, captured: cap, isWin: isWin))
            }
        }
        return moves
    }
    
    nonisolated private static func orderSimMoves(moves: [SimMove], for player: Player) -> [SimMove] {
        let enemyDen = (player == .blue) ? Position(row: 0, col: 3) : Position(row: 8, col: 3)
        return moves.sorted { m1, m2 in
            var s1 = 0
            var s2 = 0
            if m1.isWin { s1 += 1_000_000 }
            if m2.isWin { s2 += 1_000_000 }
            if let cap1 = m1.captured {
                s1 += cap1.type.rawValue * 1000 - m1.piece.type.rawValue * 50
            }
            if let cap2 = m2.captured {
                s2 += cap2.type.rawValue * 1000 - m2.piece.type.rawValue * 50
            }
            if (m1.piece.type == .lion || m1.piece.type == .tiger) && (abs(m1.from.row - m1.to.row) > 1 || abs(m1.from.col - m1.to.col) > 1) {
                s1 += 3000
            }
            if (m2.piece.type == .lion || m2.piece.type == .tiger) && (abs(m2.from.row - m2.to.row) > 1 || abs(m2.from.col - m2.to.col) > 1) {
                s2 += 3000
            }
            let d1 = (abs(m1.from.row - enemyDen.row) + abs(m1.from.col - enemyDen.col)) - (abs(m1.to.row - enemyDen.row) + abs(m1.to.col - enemyDen.col))
            let d2 = (abs(m2.from.row - enemyDen.row) + abs(m2.from.col - enemyDen.col)) - (abs(m2.to.row - enemyDen.row) + abs(m2.to.col - enemyDen.col))
            s1 += d1 * 30
            s2 += d2 * 30
            return s1 > s2
        }
    }
    
    // 静态吃子延伸搜索 (Quiescence Search: 彻底消灭地平线效应与贪吃被杀)
    nonisolated private static func quiescenceSearch(
        boardState: [Position: Piece],
        state: SimState,
        alpha: Int,
        beta: Int,
        player: Player,
        maxQDepth: Int,
        doctrine: StrategicDoctrine,
        moveCount: Int
    ) -> Int {
        var currentAlpha = alpha
        let standPat = evaluateBoardScore(customBoard: boardState, for: player, state: state, doctrine: doctrine, moveCount: moveCount)
        if standPat >= beta { return beta }
        if standPat > currentAlpha { currentAlpha = standPat }
        if maxQDepth <= 0 { return standPat }
        
        let allMoves = getAllSimMovesForPlayer(boardState: boardState, for: player, state: state)
        let tacticalMoves = allMoves.filter { $0.captured != nil || $0.isWin }
        if tacticalMoves.isEmpty { return standPat }
        
        let ordered = orderSimMoves(moves: tacticalMoves, for: player)
        for m in ordered {
            if m.isWin { return 900_000 }
            var nextBoard = boardState
            nextBoard.removeValue(forKey: m.from)
            nextBoard[m.to] = m.piece
            let nextState = advanceSimState(state: state, afterMoveFrom: m.from, to: m.to, mover: player, boardAfterMove: nextBoard)
            
            let score = -quiescenceSearch(
                boardState: nextBoard,
                state: nextState,
                alpha: -beta,
                beta: -currentAlpha,
                player: player.opponent,
                maxQDepth: maxQDepth - 1,
                doctrine: doctrine,
                moveCount: moveCount + 1
            )
            if score >= beta { return beta }
            if score > currentAlpha { currentAlpha = score }
        }
        return currentAlpha
    }
    
    // Alpha-Beta 剪枝 + 置换表搜索
    nonisolated private static func alphaBetaSearch(
        boardState: [Position: Piece],
        state: SimState,
        depth: Int,
        alpha: Int,
        beta: Int,
        player: Player,
        doctrine: StrategicDoctrine,
        moveCount: Int,
        tt: inout [UInt64: TTEntry]
    ) -> Int {
        if depth <= 0 {
            return quiescenceSearch(
                boardState: boardState,
                state: state,
                alpha: alpha,
                beta: beta,
                player: player,
                maxQDepth: 2,
                doctrine: doctrine,
                moveCount: moveCount
            )
        }

        let originalAlpha = alpha
        var currentAlpha = alpha
        var currentBeta = beta
        let key = JungleZobrist.computeHash(board: boardState, player: player, state: state)

        if let entry = tt[key], entry.depth >= depth {
            switch entry.flag {
            case .exact:
                return entry.score
            case .lowerBound:
                currentAlpha = max(currentAlpha, entry.score)
            case .upperBound:
                currentBeta = min(currentBeta, entry.score)
            }
            if currentAlpha >= currentBeta {
                return entry.score
            }
        }
        
        let allMoves = getAllSimMovesForPlayer(boardState: boardState, for: player, state: state)
        if allMoves.isEmpty { return -900_000 }
        
        let ordered = orderSimMoves(moves: allMoves, for: player)
        var bestScore = -99_999_999
        for m in ordered {
            if m.isWin { return 900_000 + depth }
            var nextBoard = boardState
            nextBoard.removeValue(forKey: m.from)
            nextBoard[m.to] = m.piece
            let nextState = advanceSimState(state: state, afterMoveFrom: m.from, to: m.to, mover: player, boardAfterMove: nextBoard)
            
            let score = -alphaBetaSearch(
                boardState: nextBoard,
                state: nextState,
                depth: depth - 1,
                alpha: -currentBeta,
                beta: -currentAlpha,
                player: player.opponent,
                doctrine: doctrine,
                moveCount: moveCount + 1,
                tt: &tt
            )
            if score > bestScore { bestScore = score }
            if bestScore > currentAlpha { currentAlpha = bestScore }
            if currentAlpha >= currentBeta { break }
        }

        if abs(bestScore) < 800_000 && tt.count < 24_000 {
            let flag: TTFlag = (bestScore <= originalAlpha) ? .upperBound : ((bestScore >= beta) ? .lowerBound : .exact)
            tt[key] = TTEntry(depth: depth, flag: flag, score: bestScore)
        }
        return bestScore
    }
    
    // MARK: - 🏆 核心最优解推演中枢 (纯值语义，可安全在后台线程并行推演)
    nonisolated private static func searchRawCandidates(
        boardState: [Position: Piece],
        playerSide: Player,
        state: SimState,
        history: [MoveRecord],
        doctrine: StrategicDoctrine,
        difficulty: AIDifficulty,
        repetitionHashes: [UInt64] = [],
        isPlayerHint: Bool = false,
        levelConfig: LevelSearchConfig? = nil
    ) -> [RawMoveCandidate] {
        let rawResults = FastSearchEngine.searchRoot(
            boardDict: boardState,
            playerSide: playerSide,
            state: state,
            difficulty: difficulty,
            repetitionHashes: repetitionHashes,
            isPlayerHint: isPlayerHint,
            levelConfig: levelConfig
        )
        let myDen = (playerSide == .blue) ? Position(row: 8, col: 3) : Position(row: 0, col: 3)
        let enemyDen = (playerSide == .blue) ? Position(row: 0, col: 3) : Position(row: 8, col: 3)
        let myChokes: Set<Position> = (playerSide == .blue)
            ? [Position(row: 7, col: 3), Position(row: 8, col: 2), Position(row: 8, col: 4)]
            : [Position(row: 1, col: 3), Position(row: 0, col: 2), Position(row: 0, col: 4)]
        let invaders = boardState.compactMap { (pPos, pPiece) -> (pos: Position, piece: Piece, dist: Int)? in
            guard pPiece.owner != playerSide else { return nil }
            let d = abs(pPos.row - myDen.row) + abs(pPos.col - myDen.col)
            return d <= 2 ? (pPos, pPiece, d) : nil
        }.sorted { $0.dist < $1.dist }

        var oppRatPos: Position? = nil
        var myElePos: Position? = nil
        var oppElePos: Position? = nil
        for (pPos, pPiece) in boardState {
            if pPiece.owner != playerSide && pPiece.type == .rat { oppRatPos = pPos }
            if pPiece.owner == playerSide && pPiece.type == .elephant { myElePos = pPos }
            if pPiece.owner != playerSide && pPiece.type == .elephant { oppElePos = pPos }
        }

        var evaluatedMoves: [RawMoveCandidate] = []
        evaluatedMoves.reserveCapacity(rawResults.count)
        for res in rawResults {
            let from = Position(row: res.fromSq / 7, col: res.fromSq % 7)
            let to = Position(row: res.toSq / 7, col: res.toSq % 7)
            guard let piece = boardState[from] else { continue }
            let cap = boardState[to]
            var nextBoard = boardState
            nextBoard.removeValue(forKey: from)
            nextBoard[to] = piece
            let dangerousSet = calculateDangerousMoves(boardState: boardState, from: from, moves: [to], state: state)
            let isDangerousDest = dangerousSet.contains(to)
            let isRiverJump = (piece.type == .lion || piece.type == .tiger) &&
                (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)
            let pvOppType: AnimalType? = {
                guard res.pv1From != res.pv1To else { return nil }
                let oppFrom = Position(row: res.pv1From / 7, col: res.pv1From % 7)
                return nextBoard[oppFrom]?.type
            }()

            if to == enemyDen || res.score >= 850_000 {
                evaluatedMoves.append(RawMoveCandidate(
                    from: from, to: to, piece: piece, score: res.score,
                    kind: .win, bestOppPieceType: nil,
                    isEmergency: false, isWin: true, isTrade: false
                ))
                continue
            }

            var kind: AdviceKind = .recommended
            var isEm = false
            var isTr = false

            if let inv = invaders.first {
                if to == inv.pos {
                    kind = .counterKill(invaderType: inv.piece.type); isEm = true
                } else if myChokes.contains(to) && inv.dist <= 2 {
                    kind = .blockGate(invaderType: inv.piece.type); isEm = true
                } else if abs(to.row - myDen.row) + abs(to.col - myDen.col) < abs(from.row - myDen.row) + abs(from.col - myDen.col) {
                    kind = .fallBack(invaderType: inv.piece.type); isEm = true
                }
            }
            if kindTagIsDefault(kind) {
                if let c = cap {
                    let net = c.type.pieceValue - piece.type.pieceValue
                    if isDangerousDest {
                        if net >= 0 {
                            kind = .profitableTrade(captured: c.type, oppKiller: pvOppType); isTr = true
                        } else {
                            kind = .badTrade(captured: c.type)
                        }
                    } else {
                        kind = .freeCapture(captured: c.type, isJumpRiver: isRiverJump)
                    }
                } else if isPositionThreatened(pos: from, piece: piece, boardState: boardState, state: state) && !isDangerousDest {
                    isEm = true
                    if getTileType(at: to) == .river && piece.type == .rat {
                        kind = .ratSwimEvade
                    } else if piece.type == .rat {
                        kind = .ratFlee
                    } else {
                        kind = .pieceRetreat
                    }
                } else if let rPos = oppRatPos, let ePos = myElePos, rPos != state.frozenPos,
                          getTileType(at: rPos) != .river,
                          abs(rPos.row - ePos.row) + abs(rPos.col - ePos.col) == 1 {
                    if piece.type == .elephant { kind = .elephantEscape; isEm = true }
                    else if abs(to.row - rPos.row) + abs(to.col - rPos.col) < abs(from.row - rPos.row) + abs(from.col - rPos.col) {
                        kind = .flankRat; isEm = true
                    }
                } else if abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col) < abs(from.row - enemyDen.row) + abs(from.col - enemyDen.col) {
                    let newDist = abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col)
                    kind = (newDist <= 2) ? .assaultDen : .approachDen
                } else if oppElePos != nil && piece.type == .rat && getTileType(at: to) == .river {
                    kind = .underwaterPursuit
                }
            }

            evaluatedMoves.append(RawMoveCandidate(
                from: from, to: to, piece: piece, score: res.score,
                kind: kind, bestOppPieceType: pvOppType,
                isEmergency: isEm, isWin: false, isTrade: isTr
            ))
        }
        return evaluatedMoves.sorted { $0.score > $1.score }
    }

    nonisolated private static func kindTagIsDefault(_ kind: AdviceKind) -> Bool {
        if case .recommended = kind { return true }
        return false
    }

    private func buildAdvice(for raw: RawMoveCandidate, playerSide: Player) -> OptimalMoveAdvice {
        let lang = JungleLanguageManager.shared
        let pieceName = lang.animalName(raw.piece.type)
        var headline = lang.recommendedMoveHeadline(raw.piece.type)
        var detail = lang.recommendedMoveDetail
        var badge = lang.recommendedMoveBadge
        var forecastText = ""

        switch raw.kind {
        case .win:
            headline = lang.adviceWinHeadline
            detail = lang.adviceWinDetail
            forecastText = lang.adviceWinForecast(piece: pieceName, winner: lang.playerName(playerSide))
            badge = lang.adviceWinBadge
        case .counterKill(let invType):
            let invName = lang.animalName(invType)
            headline = lang.adviceCounterKillHeadline
            detail = lang.adviceCounterKillDetail(piece: pieceName, inv: invName)
            badge = lang.adviceCounterKillBadge
            forecastText = lang.adviceHomeDefenseForecast(piece: pieceName)
        case .blockGate(let invType):
            let invName = lang.animalName(invType)
            headline = lang.adviceBlockGateHeadline
            detail = lang.adviceBlockGateDetail(piece: pieceName, inv: invName)
            badge = lang.adviceBlockGateBadge
            forecastText = lang.adviceHomeDefenseForecast(piece: pieceName)
        case .fallBack(let invType):
            let invName = lang.animalName(invType)
            headline = lang.adviceFallBackHeadline
            detail = lang.adviceFallBackDetail(piece: pieceName, inv: invName)
            badge = lang.adviceFallBackBadge
            forecastText = lang.adviceHomeDefenseForecast(piece: pieceName)
        case .ratSwimEvade:
            headline = lang.adviceRatSwimEvadeHeadline
            detail = lang.adviceRatSwimEvadeDetail
            badge = lang.adviceRatSwimEvadeBadge
            forecastText = lang.adviceRatSwimEvadeForecast
        case .ratFlee:
            headline = lang.adviceRatFleeHeadline
            detail = lang.adviceRatFleeDetail
            badge = lang.adviceRatFleeBadge
            forecastText = lang.adviceRatFleeForecast
        case .pieceRetreat:
            headline = lang.advicePieceRetreatHeadline(piece: pieceName)
            detail = lang.advicePieceRetreatDetail(piece: pieceName)
            badge = lang.advicePieceRetreatBadge
            forecastText = lang.advicePieceRetreatForecast(piece: pieceName)
        case .huntRiverRat:
            headline = lang.adviceHuntRiverRatHeadline
            detail = lang.adviceHuntRiverRatDetail
            badge = lang.adviceHuntRiverRatBadge
            forecastText = lang.adviceHuntRiverRatForecast
        case .underwaterPursuit:
            headline = lang.adviceUnderwaterPursuitHeadline
            detail = lang.adviceUnderwaterPursuitDetail
            badge = lang.adviceUnderwaterPursuitBadge
            forecastText = lang.adviceUnderwaterPursuitForecast
        case .protectElephant:
            headline = lang.adviceProtectElephantHeadline
            detail = lang.adviceProtectElephantDetail(piece: pieceName)
            badge = lang.adviceProtectElephantBadge
            forecastText = lang.adviceProtectElephantForecast(piece: pieceName)
        case .elephantEscape:
            headline = lang.adviceElephantEscapeHeadline
            detail = lang.adviceElephantEscapeDetail
            badge = lang.adviceElephantEscapeBadge
            forecastText = lang.adviceElephantEscapeForecast
        case .flankRat:
            headline = lang.adviceFlankRatHeadline
            detail = lang.adviceFlankRatDetail(piece: pieceName)
            badge = lang.adviceFlankRatBadge
            forecastText = lang.adviceFlankRatForecast(piece: pieceName)
        case .profitableTrade(let capType, let oppKiller):
            let capName = lang.animalName(capType)
            let netProfit = capType.pieceValue - raw.piece.type.pieceValue
            let isRatElephant = (raw.piece.type == .rat && capType == .elephant)
            headline = lang.adviceProfitableTradeHeadline(piece: pieceName, cap: capName, isRatElephant: isRatElephant)
            detail = lang.adviceProfitableTradeDetail(cap: capName, netProfit: netProfit)
            badge = lang.adviceProfitableTradeBadge(netProfit: netProfit)
            let oppKillerName = oppKiller.map { lang.animalName($0) } ?? lang.enemyStrongPiece
            forecastText = lang.adviceProfitableTradeForecast(
                piece: pieceName, cap: capName, capVal: capType.pieceValue,
                oppKiller: oppKillerName, pieceVal: raw.piece.type.pieceValue, netProfit: netProfit
            )
        case .badTrade(let capType):
            let capName = lang.animalName(capType)
            let netProfit = capType.pieceValue - raw.piece.type.pieceValue
            headline = lang.adviceBadTradeHeadline
            detail = lang.adviceBadTradeDetail(cap: capName, loss: abs(netProfit))
            badge = lang.adviceBadTradeBadge
            forecastText = lang.adviceBadTradeForecast(cap: capName)
        case .freeCapture(let capType, let isJumpRiver):
            let capName = lang.animalName(capType)
            headline = lang.adviceFreeCaptureHeadline(cap: capName, isJumpRiver: isJumpRiver)
            detail = lang.adviceFreeCaptureDetail(piece: pieceName, cap: capName, value: capType.pieceValue)
            badge = lang.adviceFreeCaptureBadge(cap: capName)
            forecastText = lang.adviceFreeCaptureForecast(piece: pieceName, cap: capName)
        case .assaultDen:
            headline = lang.adviceAssaultDenHeadline
            detail = lang.adviceAssaultDenDetail
            badge = lang.adviceAssaultDenBadge
        case .approachDen:
            headline = lang.adviceApproachDenHeadline
            detail = lang.adviceApproachDenDetail(piece: pieceName)
            badge = lang.adviceApproachDenBadge
        case .recommended:
            break
        }

        if forecastText.isEmpty {
            let step1Desc = lang.forecastStep1(raw.piece.type)
            let step2Desc = lang.forecastStep2(raw.bestOppPieceType)
            let step3Desc = lang.forecastStep3
            forecastText = "\(step1Desc) ➔ \(step2Desc) ➔ \(step3Desc)"
        }

        return OptimalMoveAdvice(
            from: raw.from, to: raw.to, piece: raw.piece,
            headline: headline, detailReason: detail,
            forecast3Steps: forecastText, badgeText: badge,
            isEmergency: raw.isEmergency, isWin: raw.isWin, isTrade: raw.isTrade
        )
    }

    func searchOptimalMoveCandidates(for playerSide: Player, levelConfig: LevelSearchConfig? = nil) -> [(from: Position, to: Position, piece: Piece, score: Int, advice: OptimalMoveAdvice)] {
        let raws = Self.searchRawCandidates(
            boardState: board,
            playerSide: playerSide,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: aiDifficulty,
            repetitionHashes: positionHashHistory,
            isPlayerHint: false,
            levelConfig: levelConfig
        )
        return raws.map { ($0.from, $0.to, $0.piece, $0.score, buildAdvice(for: $0, playerSide: playerSide)) }
    }
    
    // 🎯 玩家最优解决策（后台异步计算，仅在人工回合计算推荐；支持同步调用供立即走子/单测使用）
    func computePlayerOptimalMove() {
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        if winner != nil || isDraw || (isVsAI && currentTurn == .red) {
            optimalAdvice = nil
            return
        }
        let playerSide: Player = isVsAI ? .blue : currentTurn
        let raws = Self.searchRawCandidates(
            boardState: board,
            playerSide: playerSide,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: .hard,
            repetitionHashes: positionHashHistory,
            isPlayerHint: true
        )
        if let best = raws.first {
            self.optimalAdvice = buildAdvice(for: best, playerSide: playerSide)
        } else {
            self.optimalAdvice = nil
        }
    }

    func computePlayerOptimalMoveAsync() {
        gameEpoch &+= 1
        adviceTask?.cancel()
        adviceTask = nil
        if winner != nil || isDraw || (isVsAI && currentTurn == .red) {
            optimalAdvice = nil
            return
        }
        let epoch = gameEpoch
        let playerSide: Player = isVsAI ? .blue : currentTurn
        let boardSnap = board
        let stateSnap = currentSimState
        let historySnap = history
        let doctrineSnap = currentDoctrine
        let repSnap = positionHashHistory

        adviceTask = Task { [weak self] in
            let raws: [RawMoveCandidate] = await Task.detached(priority: .userInitiated) {
                JungleGameEngine.searchRawCandidates(
                    boardState: boardSnap,
                    playerSide: playerSide,
                    state: stateSnap,
                    history: historySnap,
                    doctrine: doctrineSnap,
                    difficulty: .hard,
                    repetitionHashes: repSnap,
                    isPlayerHint: true
                )
            }.value
            guard !Task.isCancelled else { return }
            await MainActor.run {
                guard let self = self,
                      self.gameEpoch == epoch,
                      self.winner == nil,
                      !self.isDraw,
                      self.currentTurn == playerSide else { return }
                if self.isBattleMode && !self.battleHintUnlockedThisTurn { return }
                if let best = raws.first {
                    self.optimalAdvice = self.buildAdvice(for: best, playerSide: playerSide)
                    if self.isBattleMode && self.battleHintUnlockedThisTurn {
                        self.autoSelectRecommendedPiece()
                    }
                } else {
                    self.optimalAdvice = nil
                    if self.isBattleMode {
                        self.battleHintUnlockedThisTurn = false
                    }
                }
            }
        }
    }
    
    // MARK: - 🤖 红方电脑走棋与技能决策
    func evaluateAndTriggerAISkills() {
        guard currentTurn == .red && winner == nil && !isDraw else { return }
        if let lvlCfg = currentLevelConfig {
            if !lvlCfg.allowSkillUsage { return }
            if lvlCfg.aiSkillChance < 100 && Int.random(in: 0..<100) >= lvlCfg.aiSkillChance { return }
        }
        let blueDen = Position(row: 8, col: 3)
        let redDen = Position(row: 0, col: 3)
        let simState = currentSimState

        // 若红方已可一步直取蓝方兽穴获胜，直接赢棋，绝不浪费任何技能
        for (pos, piece) in board where piece.owner == .red {
            let moves = Self.calculateValidMovesOnBoard(boardState: board, from: pos, state: simState)
            if moves.contains(blueDen) { return }
        }

        // 1. ❄️ 优先检查即时绝杀威胁：若蓝方下一手可直入红方兽穴（尤其在(0,2)/(0,4)非(1,3)门前），优先冰封阻杀！
        if redFreezeSkillCount > 0 && frozenPiecePos == nil {
            let directDenMate = board.first { pos, piece in
                piece.owner == .blue && Self.calculateValidMovesOnBoard(boardState: board, from: pos, state: simState).contains(redDen)
            }
            if directDenMate != nil {
                activateFreezeSkill(for: .red)
                return
            }
        }

        // 2. 🛡️ 守家神技：当蓝方逼近红穴 (dist <= 2) 且有合适合格后防猛兽（不拉回已兵临蓝穴的功城猛将）
        if redShieldSkillCount > 0 {
            let blueThreatsNearDen = board.filter { pos, piece in
                piece.owner == .blue && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            let gate = Position(row: 1, col: 3)
            let gateDefender = board[gate]
            let gateRank = (gateDefender?.owner == .red) ? (gateDefender?.type.rawValue ?? 0) : 0
            let bestNonFinishingDefender = board.filter { pos, piece in
                piece.owner == .red && pos != gate && (abs(pos.row - blueDen.row) + abs(pos.col - blueDen.col) > 2)
            }.max(by: { $0.value.type.rawValue < $1.value.type.rawValue })
            if !blueThreatsNearDen.isEmpty,
               let candidate = bestNonFinishingDefender,
               candidate.value.type.rawValue > gateRank,
               gateRank < 6 {
                activateShieldRecallSkill(for: .red, preferredDefender: candidate.key)
                return
            }
        }
        
        // 3. ❄️ 控场冰封：当蓝方逼近红方兽穴，或蓝方越级狂暴实际威胁红方高价值棋子/兽穴时
        if redFreezeSkillCount > 0 && frozenPiecePos == nil {
            let playerNearRedDen = board.first { pos, piece in
                piece.owner == .blue && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            let urgentFrenzyThreat = blueFrenzyRemainingTurns > 0 && board.contains { pos, piece in
                guard piece.owner == .blue && pos != frozenPiecePos else { return false }
                return Self.calculateValidMovesOnBoard(boardState: board, from: pos, state: simState).contains { target in
                    if target == redDen { return true }
                    if let victim = board[target], victim.owner == .red, victim.type.rawValue >= 5 { return true }
                    return false
                }
            }
            if playerNearRedDen != nil || urgentFrenzyThreat {
                activateFreezeSkill(for: .red)
                return
            }
        }
        
        // 4. ✨ 逆袭越级：红方未冰封棋子（不含已克制大象的老鼠，也不针对已踩陷阱棋子）开启后可盈利越级捕食高价值敌兽
        if redFrenzySkillCount > 0 && redFrenzyRemainingTurns == 0 {
            var frenzySimState = simState
            frenzySimState.redFrenzyTurns = 2
            for (redPos, redPiece) in board where redPiece.owner == .red && redPiece.type.rawValue >= 2 && redPiece.type.rawValue <= 7 && redPos != frozenPiecePos {
                let legalTargets = Self.calculateValidMovesOnBoard(boardState: board, from: redPos, state: frenzySimState)
                for nPos in legalTargets {
                    guard let bluePiece = board[nPos], bluePiece.owner == .blue else { continue }
                    // 本就能吃的不必浪费狂暴（除非狂暴本身无需：已检查等级差或陷阱）
                    if case .trap(let tOwner) = Self.getTileType(at: nPos), tOwner == .red { continue }
                    if redPiece.type.rawValue >= bluePiece.type.rawValue { continue }
                    if bluePiece.type.pieceValue >= 580 || (abs(nPos.row - redDen.row) + abs(nPos.col - redDen.col) <= 3) {
                        var afterBoard = board
                        afterBoard.removeValue(forKey: redPos)
                        afterBoard[nPos] = redPiece
                        let danger = Self.calculateDangerousMoves(boardState: afterBoard, from: nPos, moves: [nPos], state: simState).contains(nPos)
                        let netGain = bluePiece.type.pieceValue - (danger ? redPiece.type.pieceValue : 0)
                        if netGain >= 150 || (abs(nPos.row - redDen.row) + abs(nPos.col - redDen.col) <= 2) {
                            activateFrenzySkill(for: .red)
                            return
                        }
                    }
                }
            }
        }
    }

    private func commitAIChoice(rawCandidates: [RawMoveCandidate], preserveSkillBanner: Bool = false) {
        guard let first = rawCandidates.first else {
            handleWinDetected(victor: .blue, reason: .stalemate)
            return
        }
        let chosen: RawMoveCandidate = {
            if let lvlCfg = currentLevelConfig {
                if first.score >= 850_000 { return first }
                if lvlCfg.blunderPercent > 0 && rawCandidates.count > 1 && Int.random(in: 0..<100) < lvlCfg.blunderPercent {
                    let band = rawCandidates.filter { $0.score >= first.score - lvlCfg.scoreWindow }
                    let softer = (lvlCfg.level <= 5 && band.count > 1) ? Array(band.dropFirst()) : band
                    return softer.randomElement() ?? first
                }
                if lvlCfg.scoreWindow > 0 {
                    let tightWindow = min(lvlCfg.scoreWindow / 2, 700)
                    let band = rawCandidates.filter { $0.score >= first.score - tightWindow }
                    return band.randomElement() ?? first
                }
                if lvlCfg.level >= 35 && moveCount < 6 && board.count >= 14 && abs(first.score) < 5000 {
                    let topTie = rawCandidates.prefix(2).filter { $0.score >= first.score - 8 }
                    return topTie.randomElement() ?? first
                }
                return first
            }
            // 学习模式：严禁放水乱走，确保三档都聪明扎实
            switch aiDifficulty {
            case .hard:
                if moveCount < 4 && board.count >= 14 && abs(first.score) < 5000 {
                    let topTie = rawCandidates.prefix(2).filter { $0.score >= first.score - 6 }
                    return topTie.randomElement() ?? first
                }
                return first
            case .normal:
                if moveCount < 8 && abs(first.score) < 5000 {
                    let topGroup = rawCandidates.prefix(2).filter { $0.score >= first.score - 12 }
                    return topGroup.randomElement() ?? first
                }
                return first
            case .easy:
                let topGroup = rawCandidates.prefix(2).filter { $0.score >= first.score - 35 }
                return topGroup.randomElement() ?? first
            }
        }()
        self.makeMove(from: chosen.from, to: chosen.to, preserveSkillBanner: preserveSkillBanner)
    }
    
    func triggerAIMove() {
        guard winner == nil && !isDraw && currentTurn == .red else { return }
        let bannerBefore = skillBannerText
        evaluateAndTriggerAISkills()
        let skillUsed = (skillBannerText != nil && skillBannerText != bannerBefore)
        if winner != nil || isDraw || currentTurn != .red { return }
        let rawCandidates = Self.searchRawCandidates(
            boardState: board,
            playerSide: .red,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: aiDifficulty,
            repetitionHashes: positionHashHistory,
            isPlayerHint: false,
            levelConfig: currentLevelConfig
        )
        self.isThinking = false
        commitAIChoice(rawCandidates: rawCandidates, preserveSkillBanner: skillUsed)
    }
    
    // MARK: - 辅助模拟函数 (单一真实规则来源，供棋盘交互与 Alpha-Beta 共用)
    nonisolated static func calculateValidMovesOnBoard(
        boardState: [Position: Piece],
        from: Position,
        state: SimState = SimState()
    ) -> [Position] {
        guard let piece = boardState[from] else { return [] }
        if from == state.frozenPos { return [] }
        var result: [Position] = []
        let directions = [(-1, 0), (1, 0), (0, -1), (0, 1)]
        
        for (dr, dc) in directions {
            let nr = from.row + dr
            let nc = from.col + dc
            let targetPos = Position(row: nr, col: nc)
            guard (0...8).contains(nr) && (0...6).contains(nc) else { continue }
            
            let targetTile = getTileType(at: targetPos)
            if case .den(let owner) = targetTile, owner == piece.owner { continue }
            
            if targetTile == .river {
                if piece.type == .rat {
                    if canOccupyOrCaptureOnBoard(boardState: boardState, attacker: piece, from: from, to: targetPos, state: state) {
                        result.append(targetPos)
                    }
                } else if piece.type == .lion || piece.type == .tiger {
                    if let landing = getRiverJumpLandingOnBoard(boardState: boardState, from: from, dr: dr, dc: dc) {
                        if canOccupyOrCaptureOnBoard(boardState: boardState, attacker: piece, from: from, to: landing, state: state) {
                            result.append(landing)
                        }
                    }
                }
            } else {
                if canOccupyOrCaptureOnBoard(boardState: boardState, attacker: piece, from: from, to: targetPos, state: state) {
                    result.append(targetPos)
                }
            }
        }
        return result
    }

    func calculateValidMovesOnBoard(boardState: [Position: Piece], from: Position) -> [Position] {
        Self.calculateValidMovesOnBoard(boardState: boardState, from: from, state: currentSimState)
    }
    
    nonisolated static func getRiverJumpLandingOnBoard(boardState: [Position: Piece], from: Position, dr: Int, dc: Int) -> Position? {
        var currR = from.row + dr
        var currC = from.col + dc
        while (0...8).contains(currR) && (0...6).contains(currC) {
            let pos = Position(row: currR, col: currC)
            let tile = getTileType(at: pos)
            if tile != .river {
                return pos
            }
            if boardState[pos] != nil {
                return nil
            }
            currR += dr
            currC += dc
        }
        return nil
    }
    
    nonisolated static func canOccupyOrCaptureOnBoard(
        boardState: [Position: Piece],
        attacker: Piece,
        from: Position,
        to: Position,
        state: SimState = SimState()
    ) -> Bool {
        guard let defender = boardState[to] else { return true }
        guard defender.owner != attacker.owner else { return false }
        
        let fromTile = getTileType(at: from)
        let toTile = getTileType(at: to)
        
        // 铁律：水陆相隔无法出入水捕食（即使激活狂暴/越级也绝不违背河流天然屏障）
        if fromTile == .river && toTile != .river { return false }
        if fromTile != .river && toTile == .river { return false }
        
        // 敌方落入我方陷阱：兽力归零，任意己方邻格棋子均可捕获
        if case .trap(let trapOwner) = toTile, trapOwner == attacker.owner {
            return true
        }
        
        let attackerHasFrenzy = (attacker.owner == .blue && state.blueFrenzyTurns > 0) ||
                                (attacker.owner == .red && state.redFrenzyTurns > 0)
        
        // 我方深陷敌方陷阱：普通攻击能力归零，不可向外直接捕食对方正常棋子（除非开启越级神技）
        if case .trap(let trapOwner) = fromTile, trapOwner == defender.owner {
            return attackerHasFrenzy
        }
        
        if attackerHasFrenzy { return true }
        
        if attacker.type == .rat && defender.type == .elephant {
            return true
        }
        if attacker.type == .elephant && defender.type == .rat {
            return false
        }
        
        return attacker.type.rawValue >= defender.type.rawValue
    }
    
    func getActionBadge(for pos: Position, from: Position) -> String? {
        guard let movingPiece = board[from] else { return nil }
        guard movingPiece.owner == .blue || !isVsAI else { return nil }
        guard validMoves.contains(pos) else { return nil }
        if isBattleMode && !battleHintUnlockedThisTurn { return nil }

        if optimalAdvice?.from == from && optimalAdvice?.to == pos {
            return optimalAdvice?.badgeText
        }
        
        if let target = board[pos], target.owner != movingPiece.owner {
            if movingPiece.type == .rat && target.type == .elephant {
                return "⚡️ \(JungleLanguageManager.shared.eatElephantBadge)"
            }
            if target.type == .rat {
                return "🛡️ \(JungleLanguageManager.shared.protectElephantBadge)"
            }
            return "🎯 \(JungleLanguageManager.shared.captureTargetBadge(target.type))"
        }
        
        if (movingPiece.type == .lion || movingPiece.type == .tiger) && (abs(from.row - pos.row) > 1 || abs(from.col - pos.col) > 1) {
            return "🌊 \(JungleLanguageManager.shared.jumpRiverBadge)"
        }
        
        if case .den(let owner) = getTileType(at: pos), owner != movingPiece.owner {
            return "🏆 \(JungleLanguageManager.shared.winGameBadge)"
        }
        
        return nil
    }
    
    nonisolated static func calculateDangerousMoves(
        boardState: [Position: Piece],
        from: Position,
        moves: [Position],
        state: SimState
    ) -> Set<Position> {
        guard let movingPiece = boardState[from] else { return [] }
        var dangerous = Set<Position>()
        let opponent = movingPiece.owner.opponent
        
        for dest in moves {
            var simBoard = boardState
            simBoard.removeValue(forKey: from)
            simBoard[dest] = movingPiece
            let nextState = advanceSimState(state: state, afterMoveFrom: from, to: dest, mover: movingPiece.owner, boardAfterMove: simBoard)
            
            for (oppPos, oppPiece) in simBoard where oppPiece.owner == opponent {
                let oppMoves = calculateValidMovesOnBoard(boardState: simBoard, from: oppPos, state: nextState)
                if oppMoves.contains(dest) {
                    dangerous.insert(dest)
                    break
                }
            }
        }
        return dangerous
    }

    func calculateDangerousMoves(from: Position, moves: [Position]) -> Set<Position> {
        Self.calculateDangerousMoves(boardState: board, from: from, moves: moves, state: currentSimState)
    }
    
    func calculateValidMoves(from: Position) -> [Position] {
        Self.calculateValidMovesOnBoard(boardState: board, from: from, state: currentSimState)
    }
    
    private func checkWin(afterMoveTo to: Position, by player: Player) -> Bool {
        if case .den(let owner) = getTileType(at: to), owner != player {
            return true
        }
        let opponentHasPieces = board.values.contains { $0.owner == player.opponent }
        return !opponentHasPieces
    }
    
    enum SoundEffect { case select, move, capture, undo, win }
    private func playSound(type: SoundEffect) {
        guard !isSoundMuted else { return }
        #if os(iOS)
        switch type {
        case .select:
            AudioServicesPlaySystemSound(1104)
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
        case .move:
            AudioServicesPlaySystemSound(1057)
            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
        case .capture:
            AudioServicesPlaySystemSound(1054)
            UIImpactFeedbackGenerator(style: .heavy).impactOccurred()
        case .undo:
            AudioServicesPlaySystemSound(1105)
            UINotificationFeedbackGenerator().notificationOccurred(.warning)
        case .win:
            AudioServicesPlaySystemSound(1025)
            UINotificationFeedbackGenerator().notificationOccurred(.success)
        }
        #endif
    }
}

// MARK: - 3. 界面设计

struct ContentView: View {
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var engine = JungleGameEngine()
    @ObservedObject private var lang = JungleLanguageManager.shared
    @State private var showRules = CommandLine.arguments.contains("-showRules")
    @State private var showBattleLevelGrid = false
    @State private var showCoinsSheet = false
    @State private var swipeBackOffset: CGFloat = 0
    @State private var isReturningViaSwipe = false
    
    var body: some View {
        GeometryReader { rootGeo in
            let screenW = rootGeo.size.width
            let screenH = rootGeo.size.height
            // Available space for board:
            // Screen height minus all fixed bars (header: 38, difficulty: 30, banner: 20, prompt: 72, superpower: 36, bottom: 44, spacings & paddings: ~36) = ~276pt reserved
            let maxBoardW = screenW - 14.0
            let maxBoardH = max(300.0, screenH - 295.0)
            let cellSize = max(36.0, floor(min(maxBoardW / 7.0, maxBoardH / 9.2)))
            let boardW = cellSize * 7.0
            let boardH = cellSize * 9.2
            
            ZStack {
                LinearGradient(colors: [Color(red: 0.04, green: 0.15, blue: 0.11), Color(red: 0.06, green: 0.22, blue: 0.16)],
                               startPoint: .top, endPoint: .bottom)
                    .ignoresSafeArea()

                if engine.activeScreen == .playHub || swipeBackOffset != 0 {
                    JunglePlayHubView(engine: engine) {
                        showRules = true
                    }
                    .allowsHitTesting(engine.activeScreen == .playHub)
                }

                if engine.activeScreen != .playHub {
                    ZStack {
                        themeGameBackdrop(for: engine.activeBoardTheme,
                                          width: screenW,
                                          height: screenH)
                            .ignoresSafeArea()

                        VStack(spacing: 4) {
                            headerView
                                .frame(height: 38)
                            if engine.isBattleMode {
                                battleStatusBar
                                    .frame(height: 30)
                            } else {
                                difficultySelectorBar
                                    .frame(height: 30)
                            }
                            skillBannerView
                                .frame(height: 20)

                            // 棋盘上方的长方形走棋攻略提示框（完全固定尺寸 90pt，充裕展示不吞字，彻底消除页面抖动与跳跃）
                            fixedPromptCardView
                                .frame(height: 90)

                            Spacer(minLength: 2)

                            // 棋盘主体（根据屏幕尺寸一次性固定绝对像素尺寸，居中渲染，绝不因走子或状态变化而缩放；RTL 语系仍固定棋盘坐标系为从左到右）
                            BoardView(engine: engine, cellSize: cellSize)
                                .frame(width: boardW, height: boardH)
                                .environment(\.layoutDirection, .leftToRight)

                            Spacer(minLength: 2)

                            superpowerBar
                                .frame(height: 36)
                            bottomControls
                                .frame(height: 44)
                        }
                        .padding(.vertical, 4)

                        if engine.activeBoardTheme != .emeraldForest {
                            IOSAmbientThemeParticlesView(theme: engine.activeBoardTheme)
                                .ignoresSafeArea()
                                .allowsHitTesting(false)
                        }

                        if engine.winner != nil || engine.isDraw {
                            VictoryOverlay(
                                winner: engine.winner,
                                isDraw: engine.isDraw,
                                isVsAI: engine.isVsAI,
                                winReason: engine.winReason,
                                isBattleMode: engine.isBattleMode,
                                battleLevel: engine.currentBattleLevel,
                                roundCoins: engine.battleRoundCoins,
                                totalCoins: engine.totalCoins,
                                chestBonus: engine.lastVictoryChestBonus,
                                winStreak: engine.battleWinStreak,
                                levelUpMessage: engine.battleLevelUpMessage,
                                onNextLevel: { engine.startNextBattleLevel() },
                                onReturnHub: { engine.returnToPlayHub() },
                                onRestart: { engine.resetGame() }
                            )
                        }
                    }
                    .offset(x: swipeBackOffset)
                    .simultaneousGesture(swipeToReturnGesture(screenW: screenW))
                }
            }
            .onChange(of: engine.activeScreen) { _, newScreen in
                swipeBackOffset = 0
                isReturningViaSwipe = false
                if newScreen == .playHub {
                    showBattleLevelGrid = false
                    showCoinsSheet = false
                }
            }
        }
        .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        .sheet(isPresented: $showRules) {
            RuleGuideView()
                .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        }
        .sheet(isPresented: $showBattleLevelGrid) {
            JungleLevelSelectSheet(
                engine: engine,
                closeButtonTitle: lang.backToGameCloseBtn
            ) { lv in
                showBattleLevelGrid = false
                if lv != engine.currentBattleLevel || engine.winner != nil || engine.isDraw {
                    engine.enterBattleMode(level: lv, vsAI: engine.isVsAI)
                }
            }
            .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        }
        .sheet(isPresented: $showCoinsSheet) {
            JungleCoinsSheet(engine: engine)
                .environment(\.layoutDirection, lang.currentLanguage.isRTL ? .rightToLeft : .leftToRight)
        }
        .onChange(of: scenePhase) { _, newPhase in
            if newPhase == .active {
                lang.refreshSystemLanguageIfFollowing()
            }
        }
    }

    /// Supports both left-edge swipe right (standard iOS back) and horizontal left swipe to exit Play/Learning mode back to Play Hub.
    private func swipeToReturnGesture(screenW: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: 20, coordinateSpace: .local)
            .onChanged { value in
                guard !isReturningViaSwipe else { return }
                let dx = value.translation.width
                let dy = abs(value.translation.height)
                let isLeftEdgeRightSwipe = value.startLocation.x <= 48 && dx > 0 && dx > dy * 1.2
                let isHorizontalLeftSwipe = dx < 0 && (-dx) > max(20, dy * 1.25)
                if isLeftEdgeRightSwipe || isHorizontalLeftSwipe {
                    swipeBackOffset = dx
                } else if swipeBackOffset != 0 {
                    withAnimation(.spring(response: 0.25, dampingFraction: 0.85)) {
                        swipeBackOffset = 0
                    }
                }
            }
            .onEnded { value in
                guard !isReturningViaSwipe else { return }
                let dx = value.translation.width
                let dy = abs(value.translation.height)
                let predDx = value.predictedEndTranslation.width
                let validRightSwipe = value.startLocation.x <= 48 && dx > 0 && dx > dy * 1.15
                    && (dx > max(58, screenW * 0.16) || predDx > max(100, screenW * 0.28))
                let validLeftSwipe = dx < 0 && (-dx) > dy * 1.2
                    && ((-dx) > max(58, screenW * 0.16) || (-predDx) > max(100, screenW * 0.28))

                if validRightSwipe {
                    triggerSwipeReturnToHub(targetOffset: screenW)
                } else if validLeftSwipe {
                    triggerSwipeReturnToHub(targetOffset: -screenW)
                } else if swipeBackOffset != 0 {
                    withAnimation(.spring(response: 0.26, dampingFraction: 0.86)) {
                        swipeBackOffset = 0
                    }
                }
            }
    }

    private func triggerSwipeReturnToHub(targetOffset: CGFloat) {
        isReturningViaSwipe = true
        withAnimation(.easeOut(duration: 0.16)) {
            swipeBackOffset = targetOffset
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.16) {
            if engine.activeScreen != .playHub {
                engine.returnToPlayHub()
            }
            swipeBackOffset = 0
            isReturningViaSwipe = false
        }
    }
    
    private var headerView: some View {
        HStack(spacing: 6) {
            Button(action: {
                engine.returnToPlayHub()
            }) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(Color(red: 0.15, green: 0.38, blue: 0.15))
                    .frame(width: 28, height: 28)
                    .background(Color.white)
                    .clipShape(Circle())
                    .shadow(color: .black.opacity(0.06), radius: 2)
            }
            .accessibilityLabel(lang.backToPlayHubLabel)

            VStack(alignment: .leading, spacing: 1) {
                if engine.isBattleMode {
                    Button(action: { showBattleLevelGrid = true }) {
                        HStack(spacing: 3) {
                            Text("👑")
                                .font(.system(size: 11))
                            Text(engine.isVsAI ? "Lv.\(engine.currentBattleLevel) \(lang.levelTitle(engine.currentBattleLevel))" : "Lv.\(engine.currentBattleLevel) \(lang.battlePvpLabel)")
                                .font(.system(size: 13.5, weight: .black, design: .rounded))
                                .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51))
                                .lineLimit(1)
                                .minimumScaleFactor(0.65)
                            Image(systemName: "chevron.down")
                                .font(.system(size: 8.5, weight: .bold))
                                .foregroundColor(Color(red: 1.0, green: 0.88, blue: 0.51).opacity(0.85))
                        }
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Color(red: 0.04, green: 0.15, blue: 0.11).opacity(0.9))
                        .overlay(
                            RoundedRectangle(cornerRadius: 10)
                                .stroke(Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.65), lineWidth: 1)
                        )
                        .cornerRadius(10)
                    }
                    .buttonStyle(.plain)
                    .layoutPriority(1)
                    .accessibilityLabel(lang.levelSelectTitle)
                } else {
                    Text(lang.appTitle)
                        .font(.system(size: 15.5, weight: .black, design: .rounded))
                        .foregroundColor(Color(red: 0.91, green: 0.96, blue: 0.91))
                        .lineLimit(1)
                        .minimumScaleFactor(0.65)
                        .layoutPriority(1)
                }
                
                HStack(spacing: 5) {
                    if engine.isVsAI {
                        Text("🔵 \(lang.playerName(.blue)): \(engine.winAdvantagePercent)% · \(lang.moveCountLabel(engine.moveCount))")
                            .font(.system(size: 10.5, weight: .bold))
                            .foregroundColor(Color(red: 0.39, green: 0.71, blue: 0.96))
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                        
                        Text("• 🔴 \(lang.aiSkillsTitle): 🛡️\(engine.redShieldSkillCount) ✨\(engine.redFrenzySkillCount) ❄️\(engine.redFreezeSkillCount)")
                            .font(.system(size: 9.5, weight: .bold))
                            .foregroundColor(Color(red: 1.0, green: 0.47, blue: 0.47))
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    } else {
                        let activeColor: Color = engine.currentTurn == .blue ? Color(red: 0.39, green: 0.71, blue: 0.96) : Color(red: 1.0, green: 0.47, blue: 0.47)
                        let activeDot = engine.currentTurn == .blue ? "🔵" : "🔴"
                        let bluePct = engine.winAdvantagePercent
                        let redPct = 100 - bluePct
                        Text("\(activeDot) \(lang.playerName(engine.currentTurn)) · 🔵\(bluePct)% / 🔴\(redPct)% · \(lang.moveCountLabel(engine.moveCount))")
                            .font(.system(size: 10, weight: .bold))
                            .foregroundColor(activeColor)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                }
            }
            
            Spacer(minLength: 4)

            Button(action: {
                engine.toggleSoundMute()
            }) {
                Image(systemName: engine.isSoundMuted ? "speaker.slash.fill" : "speaker.wave.2.fill")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(engine.isSoundMuted ? .secondary : Color(red: 0.15, green: 0.38, blue: 0.15))
                    .padding(6)
                    .background(Color.white)
                    .clipShape(Circle())
                    .shadow(color: .black.opacity(0.06), radius: 2)
            }
            .accessibilityLabel(lang.soundToggleAccessibility)
            
            Menu {
                Button(action: {
                    lang.setFollowSystem()
                    if !engine.isBattleMode || engine.battleHintUnlockedThisTurn {
                        engine.computePlayerOptimalMove()
                    }
                }) {
                    if lang.isFollowingSystem {
                        Label(lang.systemDefaultText, systemImage: "checkmark")
                    } else {
                        Text(lang.systemDefaultText)
                    }
                }
                Divider()
                ForEach(JungleLanguage.allCases) { item in
                    Button(action: {
                        lang.setLanguage(item)
                        if !engine.isBattleMode || engine.battleHintUnlockedThisTurn {
                            engine.computePlayerOptimalMove()
                        }
                    }) {
                        if !lang.isFollowingSystem && lang.currentLanguage == item {
                            Label(item.displayName, systemImage: "checkmark")
                        } else {
                            Text(item.displayName)
                        }
                    }
                }
            } label: {
                HStack(spacing: 3) {
                    Text(lang.currentLanguage.flag)
                    Image(systemName: "globe")
                        .font(.system(size: 12, weight: .bold))
                }
                .padding(.horizontal, 8)
                .padding(.vertical, 5)
                .background(Color.white)
                .cornerRadius(16)
                .shadow(color: .black.opacity(0.06), radius: 2)
                .contentShape(RoundedRectangle(cornerRadius: 16))
            }
            .menuStyle(.borderlessButton)
            .accessibilityLabel(lang.languagePickerTitle)
            
            Button(action: {
                engine.isVsAI.toggle()
                engine.resetGame()
            }) {
                HStack(spacing: 4) {
                    Image(systemName: engine.isVsAI ? "person.fill" : "person.2.fill")
                    Text(lang.modeName(isVsAI: engine.isVsAI))
                }
                .font(.system(size: 12, weight: .bold))
                .padding(.horizontal, 8)
                .padding(.vertical, 5)
                .background(Color.white)
                .cornerRadius(16)
                .shadow(color: .black.opacity(0.06), radius: 2)
            }
        }
        .padding(.horizontal, 14)
    }
    
    private var battleStatusBar: some View {
        HStack(spacing: 6) {
            Button(action: { showCoinsSheet = true }) {
                HStack(spacing: 5) {
                    JungleGoldCoinIcon(size: 15)
                    Text(lang.battleCoinsBarText(total: engine.totalCoins, round: engine.battleRoundCoins, streak: engine.battleWinStreak))
                        .font(.system(size: 11.5, weight: .black, design: .rounded))
                        .foregroundColor(Color(red: 1.0, green: 0.89, blue: 0.45))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 5)
                .padding(.horizontal, 8)
                .background(Color(red: 0.09, green: 0.27, blue: 0.14))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.6), lineWidth: 1)
                )
                .cornerRadius(8)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(lang.coinsDialogTitle)

            Button(action: { showCoinsSheet = true }) {
                Text("💡 \(lang.hintBulbFraction(engine.freeHintBulbsRemaining))")
                    .font(.system(size: 10.5, weight: .black))
                    .foregroundColor(engine.freeHintBulbsRemaining > 0 ? .orange : .gray)
                    .lineLimit(1)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 5)
                    .background(engine.freeHintBulbsRemaining > 0 ? Color.white.opacity(0.92) : Color.gray.opacity(0.25))
                    .cornerRadius(8)
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 14)
    }

    private var difficultySelectorBar: some View {
        HStack(spacing: 6) {
            ForEach(AIDifficulty.allCases) { diff in
                Button(action: {
                    engine.aiDifficulty = diff
                    engine.resetGame()
                }) {
                    Text(lang.difficultyName(diff))
                        .font(.system(size: 11, weight: engine.aiDifficulty == diff ? .black : .bold))
                        .foregroundColor(engine.aiDifficulty == diff ? .white : .primary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 5)
                        .background(
                            engine.aiDifficulty == diff ?
                            (diff == .hard ? Color.red : (diff == .normal ? Color.orange : Color.green)) :
                            Color.white.opacity(0.85)
                        )
                        .cornerRadius(8)
                        .shadow(color: .black.opacity(0.04), radius: 1)
                }
            }
        }
        .padding(.horizontal, 14)
    }
    
    private var skillBannerView: some View {
        Group {
            if let msg = engine.skillBannerText {
                Text(msg)
                    .font(.system(size: 11, weight: .black))
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 3)
                    .background(LinearGradient(colors: [Color.purple, Color.indigo], startPoint: .leading, endPoint: .trailing))
                    .cornerRadius(6)
                    .padding(.horizontal, 14)
                    .transition(.opacity)
            } else {
                Color.clear
                    .frame(height: 20)
            }
        }
        .frame(height: 20)
    }
    
    private var fixedPromptCardView: some View {
        let visibleAdvice = (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) ? engine.optimalAdvice : nil
        let isRiverBlue = true
        let riverGradient = LinearGradient(
            colors: [
                Color(red: 0.0, green: 0.41, blue: 0.36),
                Color(red: 0.0, green: 0.51, blue: 0.56),
                Color(red: 0.0, green: 0.67, blue: 0.76),
                Color(red: 0.0, green: 0.51, blue: 0.56)
            ],
            startPoint: .leading,
            endPoint: .trailing
        )
        return VStack(alignment: .leading, spacing: 2) {
            if let selected = engine.selectedPos, let piece = engine.board[selected] {
                // 1. 玩家主动选中棋子状态：展示选中棋子吃子规则与指引
                HStack(spacing: 6) {
                    Text("\(piece.type.emoji)")
                        .font(.system(size: 15))
                    Text(lang.formatAnimalTitle(piece.type, isFull: true))
                        .font(.system(size: 13, weight: .black))
                        .foregroundColor(isRiverBlue ? .white : piece.owner.color)
                    
                    Spacer()
                    
                    Text(lang.playerName(piece.owner))
                        .font(.system(size: 10, weight: .black))
                        .foregroundColor(.white)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(piece.owner.color)
                        .cornerRadius(4)
                }
                .frame(height: 22)
                
                Text(lang.animalEatRule(piece.type))
                    .font(.system(size: 11, weight: .bold))
                    .foregroundColor(isRiverBlue ? Color(red: 0.88, green: 0.97, blue: 0.98) : .primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
                    .frame(height: 18)
                
                HStack(spacing: 4) {
                    Text("💡")
                        .font(.system(size: 11))
                    Text(lang.selectedPieceInstruction)
                        .font(.system(size: 9.5, weight: .medium))
                        .foregroundColor(isRiverBlue ? .white : Color(red: 0.1, green: 0.45, blue: 0.15))
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .padding(.horizontal, isRiverBlue ? 6 : 0)
                .padding(.vertical, isRiverBlue ? 2 : 0)
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(height: 36)
                .background(isRiverBlue ? Color(red: 0.0, green: 0.21, blue: 0.25).opacity(0.45) : Color.clear)
                .cornerRadius(5)
            } else if let advice = visibleAdvice {
                // 2. 走棋攻略模式：展示3步推演与大师策略
                HStack(spacing: 6) {
                    Text(advice.isEmergency ? "🚨" : (advice.isWin ? "🏆" : (advice.isTrade ? "⚡️" : "👑")))
                        .font(.system(size: 15))
                    
                    Text(advice.headline)
                        .font(.system(size: 13, weight: .black))
                        .foregroundColor(isRiverBlue ? .white : (advice.isEmergency ? .red : (advice.isWin ? .orange : (advice.isTrade ? Color.purple : Color(red: 0.1, green: 0.55, blue: 0.15)))))
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                    
                    Spacer()
                    
                    Button(action: {
                        engine.autoSelectRecommendedPiece()
                    }) {
                        Text(lang.highlightBtn)
                            .font(.system(size: 10, weight: .bold))
                            .foregroundColor(isRiverBlue ? Color(red: 0.17, green: 0.10, blue: 0.01) : .blue)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(isRiverBlue ? Color(red: 1.0, green: 0.79, blue: 0.16) : Color.blue.opacity(0.1))
                            .cornerRadius(4)
                    }
                }
                .frame(height: 22)
                
                Text(advice.detailReason)
                    .font(.system(size: 11, weight: .bold))
                    .foregroundColor(isRiverBlue ? Color(red: 0.88, green: 0.97, blue: 0.98) : .primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
                    .frame(height: 18)
                
                HStack(alignment: .top, spacing: 4) {
                    Text(lang.depth3DeductionTitle)
                        .font(.system(size: 10, weight: .black))
                        .foregroundColor(isRiverBlue ? Color(red: 1.0, green: 0.88, blue: 0.51) : .purple)
                    Text(advice.forecast3Steps.isEmpty ? lang.depth3DefaultMotto : advice.forecast3Steps)
                        .font(.system(size: 10, weight: .bold))
                        .foregroundColor(isRiverBlue ? .white : Color(red: 0.3, green: 0.2, blue: 0.5))
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .padding(.horizontal, isRiverBlue ? 6 : 0)
                .padding(.vertical, isRiverBlue ? 2 : 0)
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(height: 36)
                .background(isRiverBlue ? Color(red: 0.0, green: 0.21, blue: 0.25).opacity(0.45) : Color.clear)
                .cornerRadius(5)
            } else if engine.isBattleMode {
                // 3. 对战模式默认态：首页河流色号蓝卡片 + 对手战力分差
                let cfg = JungleLevelSystem.config(for: engine.currentBattleLevel)
                let gap = cfg.scoreGap
                HStack(spacing: 6) {
                    Text(engine.isThinking ? "🤖" : (engine.battleHintUnlockedThisTurn ? "💡" : "⚔️"))
                        .font(.system(size: 15))
                    Text(engine.isThinking ? lang.aiThinkingText : (engine.battleHintUnlockedThisTurn ? lang.deducingBestMove : lang.battleModeTitle))
                        .font(.system(size: 12.5, weight: .black))
                        .foregroundColor(engine.isThinking ? Color(red: 1.0, green: 0.88, blue: 0.51) : .white)
                        .lineLimit(1)
                    Spacer()
                    Text(lang.freeHintBulbsBanner(engine.freeHintBulbsRemaining))
                        .font(.system(size: 9.5, weight: .bold))
                        .foregroundColor(engine.freeHintBulbsRemaining > 0 ? Color(red: 1.0, green: 0.84, blue: 0.31) : Color.gray.opacity(0.85))
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(engine.freeHintBulbsRemaining > 0 ? Color(red: 0.0, green: 0.30, blue: 0.25).opacity(0.85) : Color.black.opacity(0.35))
                        .cornerRadius(4)
                }
                .frame(height: 22)

                HStack(spacing: 6) {
                    Text(engine.isVsAI ? lang.battleAiLabel(engine.currentBattleLevel) : lang.battlePvpLabel)
                        .font(.system(size: 11, weight: .bold))
                        .foregroundColor(Color(red: 0.88, green: 0.97, blue: 0.98))
                        .lineLimit(1)
                    Spacer()
                    if engine.isVsAI {
                        Text(lang.battlePowerDeltaBadge(aiRating: cfg.aiRating, scoreGap: gap))
                            .font(.system(size: 9, weight: .bold))
                            .foregroundColor(.white)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 1.5)
                            .background(
                                gap < 0 ? Color(red: 0.11, green: 0.37, blue: 0.13).opacity(0.85) :
                                (gap <= 600 ? Color(red: 0.90, green: 0.32, blue: 0.0).opacity(0.85) : Color(red: 0.72, green: 0.11, blue: 0.11).opacity(0.85))
                            )
                            .cornerRadius(4)
                    }
                }
                .frame(height: 18)

                HStack(spacing: 4) {
                    Text(engine.battleHintBlockedNotice ? "⚠️" : "🛡️")
                        .font(.system(size: 11))
                    Text(engine.battleHintBlockedNotice ? lang.noHintBulbsRemainingMsg : lang.battleIndependentPrompt)
                        .font(.system(size: 9.5, weight: .medium))
                        .foregroundColor(engine.battleHintBlockedNotice ? Color(red: 1.0, green: 0.88, blue: 0.51) : .white)
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(height: 36)
                .background(engine.battleHintBlockedNotice ? Color(red: 0.31, green: 0.20, blue: 0.18).opacity(0.75) : Color(red: 0.0, green: 0.21, blue: 0.25).opacity(0.45))
                .cornerRadius(5)
            } else {
                // 4. 学习模式AI思考/等待中：同样采用首页河流色号蓝与高对比文字
                HStack(spacing: 6) {
                    Text(engine.isThinking ? "🤖" : "💡")
                        .font(.system(size: 15))
                    Text(engine.isThinking ? lang.aiThinkingText : lang.deducingBestMove)
                        .font(.system(size: 12, weight: .black))
                        .foregroundColor(engine.isThinking ? Color(red: 1.0, green: 0.88, blue: 0.51) : .white)
                        .lineLimit(1)
                    Spacer()
                    Text(lang.aiRealtimeBadge)
                        .font(.system(size: 9, weight: .bold))
                        .foregroundColor(Color(red: 0.65, green: 0.84, blue: 0.65))
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(Color(red: 0.0, green: 0.30, blue: 0.25).opacity(0.85))
                        .cornerRadius(4)
                }
                .frame(height: 22)
                
                Text(lang.waitingMoveHint)
                    .font(.system(size: 10.5, weight: .semibold))
                    .foregroundColor(Color(red: 0.88, green: 0.97, blue: 0.98))
                    .lineLimit(1)
                    .frame(height: 18)
                
                HStack(spacing: 4) {
                    Text("💡")
                        .font(.system(size: 11))
                    Text(lang.tacticalDeepSearchHint)
                        .font(.system(size: 9.5, weight: .medium))
                        .foregroundColor(.white)
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(height: 36)
                .background(Color(red: 0.0, green: 0.21, blue: 0.25).opacity(0.45))
                .cornerRadius(5)
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
        .frame(height: 92)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(riverGradient)
        .cornerRadius(10)
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(
                    engine.battleHintBlockedNotice
                    ? Color(red: 1.0, green: 0.79, blue: 0.16)
                    : Color(red: 0.30, green: 0.82, blue: 0.88).opacity(0.72),
                    lineWidth: 1.5
                )
        )
        .shadow(color: .black.opacity(0.08), radius: 3)
        .padding(.horizontal, 14)
        .clipped()
    }
    
    private var superpowerBar: some View {
        let activeOwner = engine.activeControlPlayer
        let controlsLocked = engine.isThinking || engine.winner != nil || engine.isDraw || engine.currentTurn != activeOwner
        let skillCost = JungleLevelSystem.singleSkillRedeemCost
        let shieldNeedsPurchase = engine.isBattleMode && engine.shieldSkillCount == 0
        let frenzyNeedsPurchase = engine.isBattleMode && engine.frenzySkillCount == 0
        let freezeNeedsPurchase = engine.isBattleMode && engine.freezeSkillCount == 0
        return HStack(spacing: 6) {
            Button(action: {
                if shieldNeedsPurchase {
                    showCoinsSheet = true
                } else {
                    engine.activateShieldRecallSkill(for: activeOwner)
                }
            }) {
                HStack(spacing: 3) {
                    Image(systemName: shieldNeedsPurchase ? "lock.fill" : "shield.righthalf.filled")
                    Text(shieldNeedsPurchase ? lang.shieldSkillCoinText(skillCost) : lang.shieldSkillText(engine.shieldSkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .lineLimit(1)
                .minimumScaleFactor(0.72)
                .foregroundColor(engine.shieldSkillCount > 0 ? .white : (shieldNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.88, blue: 0.55) : .secondary))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .padding(.horizontal, 4)
                .background(engine.shieldSkillCount > 0 ? Color.indigo : (shieldNeedsPurchase && !controlsLocked ? Color(red: 0.24, green: 0.22, blue: 0.34).opacity(0.92) : Color.gray.opacity(0.3)))
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(shieldNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.78, blue: 0.25).opacity(0.65) : Color.clear, lineWidth: 1)
                )
                .shadow(color: .indigo.opacity(0.3), radius: 2)
            }
            .disabled((engine.shieldSkillCount == 0 && !engine.isBattleMode) || controlsLocked)
            
            Button(action: {
                if frenzyNeedsPurchase {
                    showCoinsSheet = true
                } else {
                    engine.activateFrenzySkill(for: activeOwner)
                }
            }) {
                HStack(spacing: 3) {
                    Image(systemName: frenzyNeedsPurchase ? "lock.fill" : "sparkles")
                    Text(frenzyNeedsPurchase ? lang.frenzySkillCoinText(skillCost) : lang.frenzySkillText(engine.frenzySkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .lineLimit(1)
                .minimumScaleFactor(0.72)
                .foregroundColor(engine.frenzySkillCount > 0 ? .white : (frenzyNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.88, blue: 0.55) : .secondary))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .padding(.horizontal, 4)
                .background(engine.frenzySkillCount > 0 ? Color.purple : (frenzyNeedsPurchase && !controlsLocked ? Color(red: 0.28, green: 0.20, blue: 0.34).opacity(0.92) : Color.gray.opacity(0.3)))
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(frenzyNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.78, blue: 0.25).opacity(0.65) : Color.clear, lineWidth: 1)
                )
                .shadow(color: .purple.opacity(0.3), radius: 2)
            }
            .disabled((engine.frenzySkillCount == 0 && !engine.isBattleMode) || controlsLocked)
            
            Button(action: {
                if freezeNeedsPurchase {
                    showCoinsSheet = true
                } else {
                    engine.activateFreezeSkill(for: activeOwner)
                }
            }) {
                HStack(spacing: 3) {
                    Image(systemName: freezeNeedsPurchase ? "lock.fill" : "snowflake")
                    Text(freezeNeedsPurchase ? lang.freezeSkillCoinText(skillCost) : lang.freezeSkillText(engine.freezeSkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .lineLimit(1)
                .minimumScaleFactor(0.72)
                .foregroundColor(engine.freezeSkillCount > 0 ? .white : (freezeNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.88, blue: 0.55) : .secondary))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .padding(.horizontal, 4)
                .background(engine.freezeSkillCount > 0 ? Color.cyan.opacity(0.9) : (freezeNeedsPurchase && !controlsLocked ? Color(red: 0.16, green: 0.27, blue: 0.34).opacity(0.92) : Color.gray.opacity(0.3)))
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(freezeNeedsPurchase && !controlsLocked ? Color(red: 1.0, green: 0.78, blue: 0.25).opacity(0.65) : Color.clear, lineWidth: 1)
                )
                .shadow(color: .cyan.opacity(0.3), radius: 2)
            }
            .disabled((engine.freezeSkillCount == 0 && !engine.isBattleMode) || controlsLocked)
        }
        .padding(.horizontal, 14)
    }
    
    private var bottomControls: some View {
        let turnLocked = engine.winner != nil || engine.isDraw || engine.isThinking || (engine.isVsAI && engine.currentTurn != .blue)
        return HStack(spacing: 6) {
            if engine.isBattleMode {
                let hintReady = engine.battleHintUnlockedThisTurn && engine.optimalAdvice != nil
                let hintComputing = engine.battleHintUnlockedThisTurn && engine.optimalAdvice == nil
                Button(action: {
                    if hintReady {
                        engine.executeBestAdvice()
                    } else if !hintComputing {
                        if engine.freeHintBulbsRemaining > 0 {
                            engine.useBattleHintBulb()
                        } else {
                            showCoinsSheet = true
                        }
                    }
                }) {
                    Text(hintReady ? lang.battleHintActiveBtn : (hintComputing ? "⏳ \(lang.deducingBestMove)" : lang.battleHintBulbBtn(engine.freeHintBulbsRemaining)))
                        .font(.system(size: 12.5, weight: .black))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(
                            hintReady
                            ? LinearGradient(colors: [Color.green, Color(red: 0.1, green: 0.6, blue: 0.3)], startPoint: .topLeading, endPoint: .bottomTrailing)
                            : (engine.freeHintBulbsRemaining > 0 || hintComputing
                               ? LinearGradient(colors: [Color.orange, Color(red: 0.9, green: 0.45, blue: 0.0)], startPoint: .topLeading, endPoint: .bottomTrailing)
                               : LinearGradient(colors: [Color.gray.opacity(0.55), Color.gray.opacity(0.45)], startPoint: .topLeading, endPoint: .bottomTrailing))
                        )
                        .foregroundColor(.white)
                        .cornerRadius(12)
                        .shadow(color: .orange.opacity(0.25), radius: 3, y: 1)
                }
                .disabled(turnLocked || hintComputing)
            } else {
                Button(action: { engine.executeBestAdvice() }) {
                    HStack(spacing: 4) {
                        Image(systemName: engine.optimalAdvice?.isEmergency == true ? "shield.fill" : (engine.optimalAdvice?.isWin == true ? "trophy.fill" : "sparkles"))
                        Text(lang.moveForMeBtn)
                            .multilineTextAlignment(.center)
                            .font(.system(size: 12, weight: .black))
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(
                        engine.optimalAdvice?.isEmergency == true ?
                        LinearGradient(colors: [Color.red, Color.orange], startPoint: .topLeading, endPoint: .bottomTrailing) :
                        (engine.optimalAdvice?.isTrade == true ?
                         LinearGradient(colors: [Color.purple, Color.indigo], startPoint: .topLeading, endPoint: .bottomTrailing) :
                         LinearGradient(colors: [Color.green, Color(red: 0.1, green: 0.6, blue: 0.3)], startPoint: .topLeading, endPoint: .bottomTrailing))
                    )
                    .foregroundColor(.white)
                    .cornerRadius(12)
                    .shadow(color: .green.opacity(0.35), radius: 4, y: 2)
                }
                .disabled(turnLocked)
            }
            
            Button(action: { engine.resetGame() }) {
                Label(lang.restartBtn, systemImage: "arrow.clockwise.circle.fill")
                    .font(.system(size: 13, weight: .bold))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 10)
                    .background(Color.white)
                    .foregroundColor(.red)
                    .cornerRadius(12)
                    .shadow(color: .black.opacity(0.06), radius: 2)
            }
            
            Button(action: { showRules = true }) {
                Image(systemName: "questionmark.circle.fill")
                    .font(.system(size: 18, weight: .bold))
                    .padding(10)
                    .background(Color.white)
                    .foregroundColor(.purple)
                    .cornerRadius(12)
                    .shadow(color: .black.opacity(0.06), radius: 2)
            }
        }
        .padding(.horizontal, 14)
    }
}

// MARK: - 4. 棋盘渲染

struct JungleBoardPalette {
    let boardBg: Color
    let landColor: Color
    let borderColor: Color
    let landStroke: Color
    let grassPrimary: Color
    let grassSecondary: Color
    let pondColors: [Color]

    static func forTheme(_ theme: JungleBoardTheme) -> JungleBoardPalette {
        switch theme {
        case .moonlightGrove:
            return JungleBoardPalette(
                boardBg: Color(red: 0.04, green: 0.08, blue: 0.17),
                landColor: Color(red: 0.09, green: 0.14, blue: 0.28),
                borderColor: Color(red: 0.47, green: 0.53, blue: 0.80).opacity(0.60),
                landStroke: Color(red: 0.50, green: 0.80, blue: 0.77).opacity(0.22),
                grassPrimary: Color(red: 0.50, green: 0.80, blue: 0.77).opacity(0.45),
                grassSecondary: Color(red: 0.62, green: 0.72, blue: 0.96).opacity(0.35),
                pondColors: [
                    Color(red: 0.06, green: 0.11, blue: 0.24),
                    Color(red: 0.11, green: 0.23, blue: 0.44),
                    Color(red: 0.15, green: 0.30, blue: 0.47),
                    Color(red: 0.08, green: 0.16, blue: 0.31)
                ]
            )
        case .goldenTemple:
            return JungleBoardPalette(
                boardBg: Color(red: 0.13, green: 0.11, blue: 0.05),
                landColor: Color(red: 0.20, green: 0.17, blue: 0.08),
                borderColor: Color(red: 1.0, green: 0.84, blue: 0.31).opacity(0.65),
                landStroke: Color(red: 0.90, green: 0.78, blue: 0.35).opacity(0.24),
                grassPrimary: Color(red: 0.77, green: 0.88, blue: 0.65).opacity(0.42),
                grassSecondary: Color(red: 1.0, green: 0.88, blue: 0.45).opacity(0.32),
                pondColors: [
                    Color(red: 0.0, green: 0.30, blue: 0.25),
                    Color(red: 0.0, green: 0.47, blue: 0.42),
                    Color(red: 0.15, green: 0.65, blue: 0.60),
                    Color(red: 0.0, green: 0.36, blue: 0.31)
                ]
            )
        case .autumnMaple:
            return JungleBoardPalette(
                boardBg: Color(red: 0.15, green: 0.07, blue: 0.05),
                landColor: Color(red: 0.23, green: 0.11, blue: 0.09),
                borderColor: Color(red: 1.0, green: 0.54, blue: 0.40).opacity(0.60),
                landStroke: Color(red: 1.0, green: 0.72, blue: 0.30).opacity(0.22),
                grassPrimary: Color(red: 1.0, green: 0.72, blue: 0.30).opacity(0.45),
                grassSecondary: Color(red: 1.0, green: 0.54, blue: 0.40).opacity(0.35),
                pondColors: [
                    Color(red: 0.04, green: 0.18, blue: 0.29),
                    Color(red: 0.07, green: 0.33, blue: 0.47),
                    Color(red: 0.11, green: 0.43, blue: 0.55),
                    Color(red: 0.05, green: 0.23, blue: 0.32)
                ]
            )
        case .emeraldForest:
            return JungleBoardPalette(
                boardBg: Color(red: 0.04, green: 0.15, blue: 0.11),
                landColor: Color(red: 0.07, green: 0.23, blue: 0.17),
                borderColor: Color.green.opacity(0.45),
                landStroke: Color(red: 0.51, green: 0.78, blue: 0.52).opacity(0.20),
                grassPrimary: Color.green.opacity(0.45),
                grassSecondary: Color(red: 0.51, green: 0.78, blue: 0.52).opacity(0.35),
                pondColors: [
                    Color(red: 0.0, green: 0.30, blue: 0.28),
                    Color(red: 0.0, green: 0.43, blue: 0.46),
                    Color(red: 0.0, green: 0.53, blue: 0.57),
                    Color(red: 0.0, green: 0.36, blue: 0.36)
                ]
            )
        }
    }
}

struct BoardView: View {
    @ObservedObject var engine: JungleGameEngine
    let cellSize: CGFloat
    @State private var isPulsing: Bool = false
    
    var body: some View {
        let boardW = cellSize * 7.0
        let boardH = cellSize * 9.0
        let palette = JungleBoardPalette.forTheme(engine.activeBoardTheme)

        TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
            let naturePhase = (timeline.date.timeIntervalSinceReferenceDate * 1.1)
                .truncatingRemainder(dividingBy: 2.0 * Double.pi)

            ZStack(alignment: .topLeading) {
                let isScenicTheme = (engine.activeBoardTheme != .emeraldForest)
                let pondRenderColors = isScenicTheme ? palette.pondColors.map { $0.opacity(0.82) } : palette.pondColors

                // 0. 连续动态双池塘背景（波浪滚动 + 锦鲤/游鱼穿梭游动）
                ZStack(alignment: .topLeading) {
                    (isScenicTheme ? palette.boardBg.opacity(0.42) : palette.boardBg)
                    IOSLivingPondView(phase: naturePhase, offsetSeed: 0.0, pondColors: pondRenderColors)
                        .frame(width: cellSize * 2.0 - 3, height: cellSize * 3.0 - 3)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                        .offset(x: cellSize * 1.0 + 1.5, y: cellSize * 3.0 + 1.5)
                    IOSLivingPondView(phase: naturePhase, offsetSeed: 2.4, pondColors: pondRenderColors)
                        .frame(width: cellSize * 2.0 - 3, height: cellSize * 3.0 - 3)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                        .offset(x: cellSize * 4.0 + 1.5, y: cellSize * 3.0 + 1.5)
                }
                .frame(width: boardW, height: boardH)
                .cornerRadius(12)

                // 1. 底层棋盘网格（支持金币解锁的 4 套丛林主题 + 小草随风飘动；河道格保持透明让鱼群清晰游过）
                VStack(spacing: 0) {
                    ForEach(0..<9, id: \.self) { r in
                        HStack(spacing: 0) {
                            ForEach(0..<7, id: \.self) { c in
                                let pos = Position(row: r, col: c)
                                let tileType = engine.getTileType(at: pos)
                                
                                let visibleAdvice = (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) ? engine.optimalAdvice : nil
                                let isRecommendedDest = visibleAdvice?.to == pos && (engine.selectedPos == nil || engine.selectedPos == visibleAdvice?.from)
                                let actionBadge: String? = {
                                    if let selected = engine.selectedPos {
                                        return engine.getActionBadge(for: pos, from: selected)
                                    } else if isRecommendedDest {
                                        return visibleAdvice?.badgeText
                                    }
                                    return nil
                                }()
                                
                                let lastOpMove = engine.lastOpponentMove
                                let isOpponentSource = (lastOpMove?.from == pos) && (lastOpMove?.movedPiece.owner != engine.currentTurn) && (engine.board[pos] == nil)
                                
                                TileView(tileType: tileType,
                                         row: r,
                                         col: c,
                                         naturePhase: naturePhase,
                                         palette: palette,
                                         isScenicTheme: isScenicTheme,
                                         isValidTarget: engine.validMoves.contains(pos),
                                         isDangerous: engine.dangerousMoves.contains(pos),
                                         actionBadgeText: actionBadge,
                                         isGlobalOptimalTarget: isRecommendedDest,
                                         isEmergencyTarget: visibleAdvice?.isEmergency == true && isRecommendedDest,
                                         isSelected: engine.selectedPos == pos,
                                         isOpponentSource: isOpponentSource)
                                    .frame(width: cellSize, height: cellSize)
                                    .onTapGesture {
                                        engine.handleTileTap(at: pos)
                                    }
                            }
                        }
                    }
                }
                .frame(width: boardW, height: boardH)
                .cornerRadius(12)
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(palette.borderColor, lineWidth: 2)
                )
                
                // 2. 棋子层（使用稳定 Piece ID 渲染，移动时实现丝滑飞跃/滑动过渡且无尺寸缩放）
                let orderedPieces = engine.board
                    .map { (pos: $0.key, piece: $0.value) }
                    .sorted { $0.piece.id.uuidString < $1.piece.id.uuidString }
                ForEach(orderedPieces, id: \.piece.id) { item in
                    let pos = item.pos
                    let piece = item.piece
                    let visibleBoardAdvice = (!engine.isBattleMode || engine.battleHintUnlockedThisTurn) ? engine.optimalAdvice : nil
                    let isPlayerPiece = (piece.owner == .blue || !engine.isVsAI)
                    let isOptimalSourcePiece = isPlayerPiece && (engine.currentTurn == piece.owner) && (visibleBoardAdvice?.from == pos)
                    let isOpponentTarget = (engine.lastOpponentMove?.to == pos) && (piece.owner == engine.lastOpponentMove?.movedPiece.owner) && (piece.owner != engine.currentTurn)
                    
                    PieceBadgeView(piece: piece,
                                   isSelected: engine.selectedPos == pos,
                                   isOptimalSourcePiece: isOptimalSourcePiece,
                                   isEmergencyPiece: isOptimalSourcePiece && (visibleBoardAdvice?.isEmergency == true),
                                   isOpponentTarget: isOpponentTarget,
                                   isPulsing: isPulsing,
                                   isFrozen: (pos == engine.frozenPiecePos))
                        .frame(width: cellSize * 0.88, height: cellSize * 0.88)
                        .offset(x: CGFloat(pos.col) * cellSize + cellSize * 0.06,
                                y: CGFloat(pos.row) * cellSize + cellSize * 0.06)
                        .zIndex(engine.selectedPos == pos ? 10 : (isOpponentTarget ? 5 : 1))
                        .animation(.spring(response: 0.32, dampingFraction: 0.8), value: pos)
                        .onTapGesture {
                            engine.handleTileTap(at: pos)
                        }
                }

                // 3. 吃子爆金币飘字特效
                if let popup = engine.lastCoinPopup {
                    FloatingCoinBurstView(popup: popup, cellSize: cellSize)
                        .id(popup.id)
                        .zIndex(30)
                        .allowsHitTesting(false)
                }
            }
            .frame(width: boardW, height: boardH)
        }
        .onAppear {
            withAnimation(Animation.easeInOut(duration: 0.75).repeatForever(autoreverses: true)) {
                isPulsing = true
            }
        }
    }
}

private struct FloatingCoinBurstView: View {
    let popup: CoinPopupEvent
    let cellSize: CGFloat
    @State private var floatUp: Bool = false
    @State private var fadeOut: Bool = false

    var body: some View {
        let baseX = min(cellSize * 6.3, max(cellSize * 0.7, (CGFloat(popup.positionCol) + 0.5) * cellSize))
        let baseY = max(cellSize * 0.55, (CGFloat(popup.positionRow) + 0.28) * cellSize)

        HStack(spacing: 3) {
            if popup.isCrit {
                Text("⚡")
                    .font(.system(size: 11))
            }
            JungleGoldCoinIcon(size: 14)
            Text("+\(popup.amount)")
                .font(.system(size: 13, weight: .black, design: .rounded))
                .foregroundColor(popup.isCrit ? .white : Color(red: 1.0, green: 0.92, blue: 0.45))
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 3)
        .background(
            popup.isCrit
            ? LinearGradient(colors: [Color(red: 0.96, green: 0.32, blue: 0.05), Color(red: 0.90, green: 0.56, blue: 0.0)], startPoint: .leading, endPoint: .trailing)
            : LinearGradient(colors: [Color(red: 0.09, green: 0.25, blue: 0.14).opacity(0.95), Color(red: 0.15, green: 0.36, blue: 0.18).opacity(0.95)], startPoint: .leading, endPoint: .trailing)
        )
        .overlay(
            Capsule().stroke(Color(red: 1.0, green: 0.84, blue: 0.31), lineWidth: 1.2)
        )
        .clipShape(Capsule())
        .shadow(color: .black.opacity(0.35), radius: 4, y: 2)
        .scaleEffect(floatUp ? 1.12 : 0.72)
        .opacity(fadeOut ? 0 : 1)
        .position(x: baseX, y: baseY - (floatUp ? 28 : 0))
        .onAppear {
            withAnimation(.spring(response: 0.45, dampingFraction: 0.65)) {
                floatUp = true
            }
            withAnimation(.easeOut(duration: 0.45).delay(0.55)) {
                fadeOut = true
            }
        }
    }
}

private struct IOSLivingPondView: View {
    let phase: Double
    let offsetSeed: Double
    let pondColors: [Color]

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            context.fill(
                Path(CGRect(origin: .zero, size: size)),
                with: .linearGradient(
                    Gradient(colors: pondColors),
                    startPoint: .zero,
                    endPoint: CGPoint(x: 0, y: h)
                )
            )

            let p = phase + offsetSeed
            for band in 0...5 {
                var wavePath = Path()
                let baseY = h * (0.12 + Double(band) * 0.16)
                let amp = 3.2
                let scrollOffset = p * 2.0 + Double(band) * 1.1
                wavePath.move(to: CGPoint(x: 0, y: baseY + sin(scrollOffset) * amp))
                let steps = 12
                for s in 1...steps {
                    let x = w * (Double(s) / Double(steps))
                    let y = baseY + sin(scrollOffset + Double(s) * 0.85) * amp
                    wavePath.addLine(to: CGPoint(x: x, y: y))
                }
                context.stroke(
                    wavePath,
                    with: .color(Color(red: 0.70, green: 0.92, blue: 0.95).opacity(band % 2 == 0 ? 0.28 : 0.16)),
                    lineWidth: band % 2 == 0 ? 2.0 : 1.4
                )
            }

            let fishSpecs: [(laneY: Double, speed: Double, dir: Double, color: Color, shift: Double)] = [
                (0.24, 1.0, 1.0, Color.orange, 0.2),
                (0.54, 0.85, -1.0, Color(red: 0.50, green: 0.87, blue: 0.92), 2.1),
                (0.80, 1.15, 1.0, Color(red: 1.0, green: 0.54, blue: 0.40), 4.0)
            ]

            for f in fishSpecs {
                let raw = ((phase + offsetSeed * 0.5 + f.shift) * f.speed) / (2.0 * Double.pi)
                let progress = raw - floor(raw)
                let travelFrac = (f.dir > 0) ? (-0.18 + progress * 1.36) : (1.18 - progress * 1.36)
                let fx = w * travelFrac
                let fy = h * f.laneY + sin(phase * 2.2 + f.shift) * 4.5
                let tailWag = sin(phase * 6.5 + f.shift) * 3.0
                let fishLen = w * 0.14
                let fishHalfH = fishLen * 0.34
                let facing = f.dir

                var fishPath = Path()
                fishPath.move(to: CGPoint(x: fx + facing * fishLen * 0.5, y: fy))
                fishPath.addQuadCurve(to: CGPoint(x: fx - facing * fishLen * 0.45, y: fy), control: CGPoint(x: fx, y: fy - fishHalfH))
                fishPath.addLine(to: CGPoint(x: fx - facing * fishLen * 0.78, y: fy - fishHalfH * 0.9 + tailWag))
                fishPath.addLine(to: CGPoint(x: fx - facing * fishLen * 0.65, y: fy))
                fishPath.addLine(to: CGPoint(x: fx - facing * fishLen * 0.78, y: fy + fishHalfH * 0.9 + tailWag))
                fishPath.addLine(to: CGPoint(x: fx - facing * fishLen * 0.45, y: fy))
                fishPath.addQuadCurve(to: CGPoint(x: fx + facing * fishLen * 0.5, y: fy), control: CGPoint(x: fx, y: fy + fishHalfH))
                fishPath.closeSubpath()

                context.fill(fishPath, with: .color(f.color.opacity(0.92)))
                let eyeCenter = CGPoint(x: fx + facing * fishLen * 0.28, y: fy - fishHalfH * 0.2)
                context.fill(Path(ellipseIn: CGRect(x: eyeCenter.x - 1.5, y: eyeCenter.y - 1.5, width: 3, height: 3)), with: .color(Color.black))
            }
        }
    }
}

private struct IOSSwayingGrassView: View {
    let phase: Double
    let seed: Double
    let palette: JungleBoardPalette

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let sway = sin(phase + seed) * 3.0
            let swayAlt = sin(phase * 1.2 + seed + 1.4) * 2.5

            var leftTuft = Path()
            leftTuft.move(to: CGPoint(x: w * 0.14, y: h * 0.88))
            leftTuft.addQuadCurve(to: CGPoint(x: w * 0.08 + sway, y: h * 0.70), control: CGPoint(x: w * 0.12 + sway, y: h * 0.76))
            leftTuft.move(to: CGPoint(x: w * 0.18, y: h * 0.90))
            leftTuft.addQuadCurve(to: CGPoint(x: w * 0.24 + sway, y: h * 0.68), control: CGPoint(x: w * 0.20 + sway, y: h * 0.75))
            context.stroke(leftTuft, with: .color(palette.grassPrimary), lineWidth: 1.5)

            var rightTuft = Path()
            rightTuft.move(to: CGPoint(x: w * 0.78, y: h * 0.26))
            rightTuft.addQuadCurve(to: CGPoint(x: w * 0.72 + swayAlt, y: h * 0.12), control: CGPoint(x: w * 0.76 + swayAlt, y: h * 0.17))
            rightTuft.move(to: CGPoint(x: w * 0.83, y: h * 0.27))
            rightTuft.addQuadCurve(to: CGPoint(x: w * 0.88 + swayAlt, y: h * 0.13), control: CGPoint(x: w * 0.85 + swayAlt, y: h * 0.18))
            context.stroke(rightTuft, with: .color(palette.grassSecondary), lineWidth: 1.3)
        }
    }
}

// 单个格子
struct TileView: View {
    let tileType: TileType
    var row: Int = 0
    var col: Int = 0
    var naturePhase: Double = 0.0
    var palette: JungleBoardPalette = JungleBoardPalette.forTheme(.emeraldForest)
    var isScenicTheme: Bool = false
    let isValidTarget: Bool
    let isDangerous: Bool
    let actionBadgeText: String?
    let isGlobalOptimalTarget: Bool
    let isEmergencyTarget: Bool
    let isSelected: Bool
    var isOpponentSource: Bool = false
    
    var body: some View {
        ZStack {
            Rectangle()
                .fill(tileBackgroundColor)
                .border(
                    tileTypeIsRiver ? Color(red: 0.30, green: 0.82, blue: 0.88).opacity(0.20) : palette.landStroke,
                    width: 0.6
                )

            if case .land = tileType {
                IOSSwayingGrassView(phase: naturePhase, seed: Double(row) * 0.9 + Double(col) * 0.7, palette: palette)
            }
            
            switch tileType {
            case .river:
                EmptyView()
            case .trap(let owner):
                VStack(spacing: -2) {
                    Text("⚠️").font(.system(size: 10))
                    Text(owner == .red ? JungleLanguageManager.shared.redTrapLabel : JungleLanguageManager.shared.blueTrapLabel)
                        .font(.system(size: 7, weight: .bold))
                        .foregroundColor(owner == .red ? Color(red: 1.0, green: 0.54, blue: 0.50) : Color(red: 0.51, green: 0.69, blue: 1.0))
                        .minimumScaleFactor(0.7)
                        .lineLimit(1)
                }
            case .den(let owner):
                VStack(spacing: -2) {
                    Text("🏰").font(.system(size: 12))
                    Text(owner == .red ? JungleLanguageManager.shared.redDenLabel : JungleLanguageManager.shared.blueDenLabel)
                        .font(.system(size: 7, weight: .bold))
                        .foregroundColor(owner == .red ? Color(red: 1.0, green: 0.54, blue: 0.50) : Color(red: 0.51, green: 0.69, blue: 1.0))
                        .minimumScaleFactor(0.7)
                        .lineLimit(1)
                }
            case .land:
                EmptyView()
            }
            
            // 🚨 1. 紧急保命/保卫大本营目标格子 (红标)
            if isEmergencyTarget, let badge = actionBadgeText {
                Text(badge)
                    .font(.system(size: 8, weight: .black))
                    .foregroundColor(.white)
                    .padding(.horizontal, 3)
                    .padding(.vertical, 2)
                    .background(Color.red)
                    .cornerRadius(4)
                    .shadow(radius: 3)
                    .overlay(
                        RoundedRectangle(cornerRadius: 6)
                            .stroke(Color.red, lineWidth: 3)
                    )
            }
            // 🔴 2. 红色危险格子（优先于普通吃子/跳河绿标，防止盲目送吃）
            else if isValidTarget && isDangerous {
                Text("⚠️")
                    .font(.system(size: 10, weight: .black))
                    .foregroundColor(.white)
                    .padding(.horizontal, 3)
                    .padding(.vertical, 2)
                    .background(Color.red.opacity(0.85))
                    .cornerRadius(4)
            }
            // 👑 3. 金色最优推荐或安全行动标牌
            else if (isValidTarget || isGlobalOptimalTarget), let badge = actionBadgeText {
                Text(badge)
                    .font(.system(size: 7.5, weight: .black))
                    .foregroundColor(.white)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .padding(.horizontal, 3)
                    .padding(.vertical, 2)
                    .background((badge.contains("+") || badge.contains("🟣")) ? Color.purple : (isGlobalOptimalTarget ? Color(red: 0.1, green: 0.6, blue: 0.2) : Color(red: 0.15, green: 0.55, blue: 0.2)))
                    .cornerRadius(4)
                    .shadow(radius: 2)
                    .overlay(
                        RoundedRectangle(cornerRadius: 6)
                            .stroke((badge.contains("+") || badge.contains("🟣")) ? Color.pink : Color.green, lineWidth: 2)
                    )
            }
            // 🟢 4. 正常安全格子 (清爽绿圈)
            else if isValidTarget {
                Circle()
                    .fill(Color.green.opacity(0.45))
                    .frame(width: 18, height: 18)
                    .overlay(Circle().stroke(Color.green, lineWidth: 2))
            }
            // 📍 5. 对方行棋起点标记
            else if isOpponentSource {
                VStack(spacing: 1) {
                    Text("📍")
                        .font(.system(size: 9))
                    Text(JungleLanguageManager.shared.lastOpponentSourceBadge)
                        .font(.system(size: 7, weight: .bold))
                        .foregroundColor(Color.red.opacity(0.85))
                        .minimumScaleFactor(0.7)
                        .lineLimit(1)
                }
                .padding(.horizontal, 2)
                .padding(.vertical, 1)
                .background(Color(red: 1.0, green: 0.92, blue: 0.92).opacity(0.9))
                .cornerRadius(4)
                .overlay(
                    RoundedRectangle(cornerRadius: 4)
                        .stroke(Color.red.opacity(0.4), lineWidth: 1)
                )
            }
            
            if isSelected {
                RoundedRectangle(cornerRadius: 6)
                    .stroke(Color.yellow, lineWidth: 3)
            }
        }
    }
    
    private var tileTypeIsRiver: Bool {
        if case .river = tileType { return true }
        return false
    }

    var tileBackgroundColor: Color {
        if isOpponentSource {
            let base = Color(red: 0.24, green: 0.12, blue: 0.14)
            return isScenicTheme ? base.opacity(0.78) : base
        }
        switch tileType {
        case .river: return Color.clear
        case .trap(let owner):
            let base = owner == .red ? Color(red: 0.20, green: 0.11, blue: 0.14) : Color(red: 0.07, green: 0.18, blue: 0.25)
            return isScenicTheme ? base.opacity(0.76) : base
        case .den(let owner):
            let base = owner == .red ? Color(red: 0.29, green: 0.10, blue: 0.13) : Color(red: 0.07, green: 0.21, blue: 0.33)
            return isScenicTheme ? base.opacity(0.80) : base
        case .land:
            return isScenicTheme ? palette.landColor.opacity(0.46) : palette.landColor
        }
    }
}

// 棋子视图
struct PieceBadgeView: View {
    @ObservedObject private var lang = JungleLanguageManager.shared
    let piece: Piece
    let isSelected: Bool
    let isOptimalSourcePiece: Bool
    let isEmergencyPiece: Bool
    var isOpponentTarget: Bool = false
    let isPulsing: Bool
    var isFrozen: Bool = false
    
    var body: some View {
        ZStack {
            // 1. 闪烁光晕外圈 (只改变透明度呼吸，不改变大小，彻底消除尺寸缩放)
            if isOptimalSourcePiece && !isFrozen {
                Circle()
                    .stroke(Color.green.opacity(isPulsing ? 0.95 : 0.35), lineWidth: 3.5)
            } else if isOpponentTarget && !isFrozen {
                Circle()
                    .stroke((piece.owner == .red ? Color(red: 1.0, green: 0.32, blue: 0.32) : piece.owner.color).opacity(isPulsing ? 0.95 : 0.35), lineWidth: 3.5)
            }
            
            // 2. 选中金圈高亮（静态清晰外圈，不缩放，防抖防跳）
            if isSelected {
                Circle()
                    .stroke(Color.yellow, lineWidth: 3.5)
                    .shadow(color: .orange.opacity(0.8), radius: 3)
            }
            
            // 3. 棋子圆盘底色（首页同款墨绿色调圆形徽章，配柔光阵营边缘）
            Circle()
                .fill(isFrozen ? Color(red: 0.09, green: 0.29, blue: 0.37) :
                      (isEmergencyPiece ? Color(red: 0.33, green: 0.10, blue: 0.12) :
                      (isOpponentTarget ? (piece.owner == .red ? Color(red: 0.29, green: 0.09, blue: 0.13) : Color(red: 0.07, green: 0.22, blue: 0.34)) :
                      (isOptimalSourcePiece ? Color(red: 0.11, green: 0.37, blue: 0.18) :
                       (piece.owner == .red ? Color(red: 0.16, green: 0.12, blue: 0.14) : Color(red: 0.07, green: 0.21, blue: 0.27))))))
                .shadow(color: isOpponentTarget ? (piece.owner == .red ? Color.red.opacity(0.4) : Color.blue.opacity(0.4)) : (isOptimalSourcePiece ? Color.green.opacity(0.35) : Color.black.opacity(0.35)),
                        radius: isSelected ? 4 : 2,
                        x: 0,
                        y: isSelected ? 2 : 1)
            
            // 4. 棋子边缘描边
            Circle()
                .stroke(isFrozen ? Color.cyan :
                        (isSelected ? Color.yellow :
                        (isEmergencyPiece ? Color.red :
                        (isOpponentTarget ? (piece.owner == .red ? Color(red: 1.0, green: 0.32, blue: 0.32) : Color(red: 0.26, green: 0.65, blue: 0.96)) :
                        (isOptimalSourcePiece ? Color(red: 0.0, green: 0.90, blue: 0.46) : (piece.owner == .red ? Color(red: 1.0, green: 0.32, blue: 0.32) : Color(red: 0.26, green: 0.65, blue: 0.96)))))),
                        lineWidth: isFrozen ? 3.5 : (isSelected ? 3.5 : (isEmergencyPiece ? 3.5 : 2.2)))
            
            // 5. 动物图标与名称（相对应语言居中，深底高对比度清晰饱满）
            VStack(spacing: -1) {
                Text(piece.type.emoji).font(.system(size: 18))
                Text(lang.animalPieceName(piece.type))
                    .font(.system(size: 10.5, weight: .black))
                    .foregroundColor(isOptimalSourcePiece ? Color(red: 0.41, green: 0.94, blue: 0.68) : (piece.owner == .red ? Color(red: 1.0, green: 0.80, blue: 0.82) : Color(red: 0.73, green: 0.87, blue: 0.98)))
                    .frame(maxWidth: 36)
                    .minimumScaleFactor(0.55)
                    .lineLimit(1)
            }
            
            // 6. 角标提示 (紧急/敌步/推荐)
            if isEmergencyPiece && !isFrozen {
                VStack {
                    HStack {
                        Spacer()
                        Text("🚨")
                            .font(.system(size: 8, weight: .black))
                            .foregroundColor(.white)
                            .padding(.horizontal, 2)
                            .padding(.vertical, 1)
                            .background(Color.red)
                            .cornerRadius(4)
                            .offset(x: 4, y: -4)
                    }
                    Spacer()
                }
            }
            else if isOpponentTarget && !isFrozen {
                VStack {
                    HStack {
                        Spacer()
                        Text(lang.lastOpponentMoveBadge)
                            .font(.system(size: 8, weight: .black))
                            .foregroundColor(.white)
                            .padding(.horizontal, 3)
                            .padding(.vertical, 1.5)
                            .background(piece.owner == .red ? Color(red: 1.0, green: 0.1, blue: 0.25) : piece.owner.color)
                            .cornerRadius(4)
                            .shadow(radius: 2)
                            .offset(x: 4, y: -4)
                    }
                    Spacer()
                }
            }
            
            // 7. ❄️ 冰封覆盖特效
            if isFrozen {
                Circle()
                    .fill(Color.cyan.opacity(0.35))
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        Text("❄️")
                            .font(.system(size: 13))
                            .offset(x: 3, y: 3)
                    }
                }
            }
            else if isOptimalSourcePiece {
                VStack {
                    HStack {
                        Spacer()
                        Text("1️⃣")
                            .font(.system(size: 8, weight: .black))
                            .foregroundColor(.white)
                            .padding(.horizontal, 2)
                            .padding(.vertical, 1)
                            .background(Color.green)
                            .cornerRadius(4)
                            .offset(x: 4, y: -4)
                    }
                    Spacer()
                }
            }
        }
        // 完全固定尺寸，绝不使用 scaleEffect，彻底解决下棋每走一步缩小的Bug
    }
}

// 胜负与和棋弹窗
struct VictoryOverlay: View {
    @ObservedObject private var lang = JungleLanguageManager.shared
    let winner: Player?
    let isDraw: Bool
    let isVsAI: Bool
    let winReason: WinReason?
    var isBattleMode: Bool = false
    var battleLevel: Int = 1
    var roundCoins: Int = 0
    var totalCoins: Int = 0
    var chestBonus: Int = 0
    var winStreak: Int = 0
    var levelUpMessage: String? = nil
    var onNextLevel: (() -> Void)? = nil
    var onReturnHub: (() -> Void)? = nil
    let onRestart: () -> Void
    
    var body: some View {
        let isPositive = !isDraw && winner != nil && (!isVsAI || winner == .blue)
        let titleText: String = {
            if isDraw || winner == nil { return lang.drawTitle }
            if isVsAI {
                return (winner == .blue) ? lang.victoryTitle : lang.defeatTitle
            } else {
                return "\(lang.playerName(winner!)) \(lang.victoryTitle)"
            }
        }()
        let subtitleText: String = {
            if isDraw || winner == nil { return lang.drawReasonRepetition }
            switch winReason {
            case .allCaptured: return "🐾 \(lang.winByCaptureDesc)"
            case .stalemate: return "🚧 \(lang.winByStalemateDesc)"
            case .denEntry, .none: return "🏰 \(lang.playerName(winner!)) \(lang.adviceWinBadge)"
            }
        }()
        let accentColor: Color = {
            if isDraw || winner == nil { return Color(red: 0.15, green: 0.45, blue: 0.72) }
            return isPositive ? .green : .red
        }()
        
        ZStack {
            Color.black.opacity(0.5).ignoresSafeArea()
            
            VStack(spacing: 12) {
                Text(isDraw ? "🤝" : (isPositive ? "🏆" : "💔"))
                    .font(.system(size: 46))
                
                Text(titleText)
                    .font(.system(size: 22, weight: .black, design: .rounded))
                    .foregroundColor(isDraw ? .blue : (isPositive ? .green : .red))
                    .multilineTextAlignment(.center)
                
                if let w = winner, !isDraw {
                    Text("👑 \(lang.playerName(w))")
                        .font(.system(size: 18, weight: .bold))
                        .foregroundColor(w.color)
                }
                
                Text(subtitleText)
                    .font(.system(size: 13, weight: .medium))
                    .foregroundColor(.secondary)
                    .multilineTextAlignment(.center)

                if isBattleMode {
                    HStack(spacing: 5) {
                        JungleGoldCoinIcon(size: 14)
                        Text(lang.victoryCoinsSummary(round: roundCoins, total: totalCoins, chestBonus: chestBonus, streak: winStreak))
                            .font(.system(size: 12, weight: .black, design: .rounded))
                            .foregroundColor(Color(red: 0.72, green: 0.43, blue: 0.0))
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 7)
                    .frame(maxWidth: .infinity)
                    .background(Color(red: 1.0, green: 0.96, blue: 0.82))
                    .cornerRadius(10)
                }

                if let msg = levelUpMessage {
                    Text(msg)
                        .font(.system(size: 12, weight: .bold))
                        .foregroundColor(.orange)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .frame(maxWidth: .infinity)
                        .background(Color.orange.opacity(0.12))
                        .cornerRadius(10)
                }

                if isBattleMode && isPositive && isVsAI && battleLevel < JungleLevelSystem.maxLevel, let nextAction = onNextLevel {
                    Button(action: nextAction) {
                        Text(lang.nextLevelBtn(battleLevel + 1))
                            .font(.system(size: 16, weight: .black))
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(Color(red: 0.18, green: 0.49, blue: 0.20))
                            .cornerRadius(22)
                            .shadow(radius: 4)
                    }
                }
                
                Button(action: onRestart) {
                    Text(lang.playAgainBtn)
                        .font(.system(size: 16, weight: .bold))
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .background(accentColor)
                        .cornerRadius(22)
                        .shadow(radius: 6)
                }
                .padding(.top, 2)

                if let hubAction = onReturnHub {
                    Button(action: hubAction) {
                        Text(lang.backToPlayHubLabel)
                            .font(.system(size: 13.5, weight: .bold))
                            .foregroundColor(.secondary)
                    }
                    .padding(.top, 2)
                }
            }
            .padding(24)
            .background(Color.white)
            .cornerRadius(24)
            .shadow(radius: 12)
            .padding(.horizontal, 30)
        }
    }
}

// MARK: - 主题实景背景与轻量氛围粒子（萤火虫 / 缓慢流星 / 飘落枫叶）

@ViewBuilder
private func themeGameBackdrop(for theme: JungleBoardTheme, width: CGFloat, height: CGFloat) -> some View {
    let imageName: String? = {
        switch theme {
        case .moonlightGrove: return "bg_theme_moonlight"
        case .goldenTemple: return "bg_theme_golden"
        case .autumnMaple: return "bg_theme_autumn"
        case .emeraldForest: return nil
        }
    }()

    if let imageName {
        ZStack {
            Image(imageName)
                .resizable()
                .aspectRatio(contentMode: .fill)
                .frame(width: width, height: height)
                .clipped()

            LinearGradient(
                colors: [
                    Color.black.opacity(0.24),
                    Color.black.opacity(0.12),
                    Color.black.opacity(0.26)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
        }
    } else {
        LinearGradient(
            colors: [Color(red: 0.04, green: 0.15, blue: 0.11), Color(red: 0.06, green: 0.22, blue: 0.16)],
            startPoint: .top,
            endPoint: .bottom
        )
    }
}

/// 主题稀疏意境粒子层（严格控制数量，柔和点缀背景而不喧宾夺主）
struct IOSAmbientThemeParticlesView: View {
    let theme: JungleBoardTheme

    private struct FireflySpec {
        let bx: Double
        let by: Double
        let driftX: Double
        let driftY: Double
        let speed: Double
        let blinkSpeed: Double
        let phase: Double
        let radius: Double
    }

    private struct MeteorSpec {
        let startX: Double
        let startY: Double
        let endX: Double
        let endY: Double
        let period: Double
        let phaseOffset: Double
        let lengthRatio: Double
    }

    private struct LeafSpec {
        let startX: Double
        let period: Double
        let phaseOffset: Double
        let swayAmp: Double
        let swaySpeed: Double
        let rotSpeed: Double
        let size: Double
        let paletteIdx: Int
    }

    private static let fireflies: [FireflySpec] = [
        FireflySpec(bx: 0.11, by: 0.14, driftX: 0.032, driftY: 0.022, speed: 0.42, blinkSpeed: 1.35, phase: 0.4, radius: 14),
        FireflySpec(bx: 0.87, by: 0.17, driftX: 0.028, driftY: 0.026, speed: 0.36, blinkSpeed: 1.15, phase: 1.7, radius: 13),
        FireflySpec(bx: 0.18, by: 0.35, driftX: 0.024, driftY: 0.030, speed: 0.48, blinkSpeed: 1.55, phase: 2.9, radius: 12),
        FireflySpec(bx: 0.83, by: 0.46, driftX: 0.030, driftY: 0.020, speed: 0.34, blinkSpeed: 1.25, phase: 4.1, radius: 14),
        FireflySpec(bx: 0.10, by: 0.67, driftX: 0.026, driftY: 0.025, speed: 0.40, blinkSpeed: 1.45, phase: 5.2, radius: 12),
        FireflySpec(bx: 0.89, by: 0.74, driftX: 0.025, driftY: 0.022, speed: 0.38, blinkSpeed: 1.20, phase: 0.9, radius: 13),
        FireflySpec(bx: 0.52, by: 0.19, driftX: 0.035, driftY: 0.018, speed: 0.32, blinkSpeed: 1.10, phase: 3.4, radius: 11)
    ]

    private static let meteors: [MeteorSpec] = [
        MeteorSpec(startX: 0.90, startY: 0.06, endX: 0.16, endY: 0.25, period: 7.2, phaseOffset: 0.12, lengthRatio: 0.16),
        MeteorSpec(startX: 0.96, startY: 0.21, endX: 0.24, endY: 0.42, period: 8.4, phaseOffset: 0.48, lengthRatio: 0.18),
        MeteorSpec(startX: 0.72, startY: 0.04, endX: 0.06, endY: 0.20, period: 7.8, phaseOffset: 0.82, lengthRatio: 0.14)
    ]

    private static let leaves: [LeafSpec] = [
        LeafSpec(startX: 0.12, period: 13.5, phaseOffset: 0.08, swayAmp: 0.045, swaySpeed: 0.65, rotSpeed: 0.55, size: 13, paletteIdx: 0),
        LeafSpec(startX: 0.88, period: 15.0, phaseOffset: 0.24, swayAmp: 0.040, swaySpeed: 0.55, rotSpeed: -0.48, size: 12, paletteIdx: 1),
        LeafSpec(startX: 0.34, period: 16.5, phaseOffset: 0.43, swayAmp: 0.050, swaySpeed: 0.60, rotSpeed: 0.42, size: 11, paletteIdx: 2),
        LeafSpec(startX: 0.74, period: 14.2, phaseOffset: 0.59, swayAmp: 0.038, swaySpeed: 0.70, rotSpeed: -0.58, size: 14, paletteIdx: 0),
        LeafSpec(startX: 0.20, period: 17.5, phaseOffset: 0.76, swayAmp: 0.042, swaySpeed: 0.50, rotSpeed: 0.50, size: 12, paletteIdx: 1),
        LeafSpec(startX: 0.91, period: 15.8, phaseOffset: 0.91, swayAmp: 0.036, swaySpeed: 0.62, rotSpeed: -0.45, size: 11, paletteIdx: 2)
    ]

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
            let t = timeline.date.timeIntervalSinceReferenceDate
            Canvas { context, size in
                switch theme {
                case .moonlightGrove:
                    drawFireflies(context: &context, size: size, t: t)
                case .goldenTemple:
                    drawGoldenMeteors(context: &context, size: size, t: t)
                case .autumnMaple:
                    drawFallingMapleLeaves(context: &context, size: size, t: t)
                case .emeraldForest:
                    break
                }
            }
        }
    }

    private func drawFireflies(context: inout GraphicsContext, size: CGSize, t: TimeInterval) {
        let w = size.width
        let h = size.height
        for spec in Self.fireflies {
            let cx = w * (spec.bx + sin(t * spec.speed + spec.phase) * spec.driftX)
            let cy = h * (spec.by + cos(t * spec.speed * 0.82 + spec.phase * 1.3) * spec.driftY)
            let blink = 0.34 + 0.66 * (0.5 + 0.5 * sin(t * spec.blinkSpeed + spec.phase))

            let haloRadius = spec.radius * (0.92 + 0.16 * blink)
            let haloRect = CGRect(
                x: cx - haloRadius,
                y: cy - haloRadius,
                width: haloRadius * 2,
                height: haloRadius * 2
            )
            context.fill(
                Path(ellipseIn: haloRect),
                with: .radialGradient(
                    Gradient(colors: [
                        Color(red: 0.78, green: 1.0, blue: 0.45).opacity(0.45 * blink),
                        Color(red: 0.55, green: 0.95, blue: 0.35).opacity(0.14 * blink),
                        Color.clear
                    ]),
                    center: CGPoint(x: cx, y: cy),
                    startRadius: 0,
                    endRadius: haloRadius
                )
            )

            let coreRadius = 2.6
            let coreRect = CGRect(
                x: cx - coreRadius,
                y: cy - coreRadius,
                width: coreRadius * 2,
                height: coreRadius * 2
            )
            context.fill(
                Path(ellipseIn: coreRect),
                with: .color(Color(red: 1.0, green: 0.98, blue: 0.72).opacity(0.95 * blink))
            )
        }
    }

    private func drawGoldenMeteors(context: inout GraphicsContext, size: CGSize, t: TimeInterval) {
        let w = size.width
        let h = size.height
        let activeSpan = 0.82
        for spec in Self.meteors {
            let cycle = (t / spec.period + spec.phaseOffset).truncatingRemainder(dividingBy: 1.0)
            guard cycle <= activeSpan else { continue }
            let p = cycle / activeSpan
            let envelope = sin(Double.pi * p)
            guard envelope > 0.02 else { continue }

            let headX = w * (spec.startX + (spec.endX - spec.startX) * p)
            let headY = h * (spec.startY + (spec.endY - spec.startY) * p)
            let tailProgress = max(0.0, p - spec.lengthRatio)
            let tailX = w * (spec.startX + (spec.endX - spec.startX) * tailProgress)
            let tailY = h * (spec.startY + (spec.endY - spec.startY) * tailProgress)

            var trailPath = Path()
            trailPath.move(to: CGPoint(x: tailX, y: tailY))
            trailPath.addLine(to: CGPoint(x: headX, y: headY))

            let twinkle = 0.78 + 0.22 * sin(t * 7.5 + spec.phaseOffset * 10.0)
            let alpha = envelope * twinkle

            context.stroke(
                trailPath,
                with: .linearGradient(
                    Gradient(colors: [
                        Color.clear,
                        Color(red: 1.0, green: 0.78, blue: 0.25).opacity(0.32 * alpha),
                        Color(red: 1.0, green: 0.95, blue: 0.68).opacity(0.85 * alpha)
                    ]),
                    startPoint: CGPoint(x: tailX, y: tailY),
                    endPoint: CGPoint(x: headX, y: headY)
                ),
                style: StrokeStyle(lineWidth: 2.8, lineCap: .round)
            )

            let glowRadius = 11.0
            context.fill(
                Path(ellipseIn: CGRect(x: headX - glowRadius, y: headY - glowRadius, width: glowRadius * 2, height: glowRadius * 2)),
                with: .radialGradient(
                    Gradient(colors: [
                        Color(red: 1.0, green: 0.97, blue: 0.78).opacity(0.90 * alpha),
                        Color(red: 1.0, green: 0.76, blue: 0.22).opacity(0.32 * alpha),
                        Color.clear
                    ]),
                    center: CGPoint(x: headX, y: headY),
                    startRadius: 0,
                    endRadius: glowRadius
                )
            )

            let starR = 2.4
            context.fill(
                Path(ellipseIn: CGRect(x: headX - starR, y: headY - starR, width: starR * 2, height: starR * 2)),
                with: .color(Color(red: 1.0, green: 0.99, blue: 0.88).opacity(0.95 * alpha))
            )
        }
    }

    private func drawFallingMapleLeaves(context: inout GraphicsContext, size: CGSize, t: TimeInterval) {
        let w = size.width
        let h = size.height
        let leafColors: [Color] = [
            Color(red: 0.88, green: 0.24, blue: 0.18),
            Color(red: 0.94, green: 0.42, blue: 0.14),
            Color(red: 0.96, green: 0.66, blue: 0.16)
        ]

        for spec in Self.leaves {
            let p = (t / spec.period + spec.phaseOffset).truncatingRemainder(dividingBy: 1.0)
            let yNorm = -0.04 + p * 1.08
            let xNorm = spec.startX + sin(t * spec.swaySpeed + spec.phaseOffset * 9.0) * spec.swayAmp
            let fadeIn = min(1.0, p / 0.08)
            let fadeOut = min(1.0, (1.0 - p) / 0.10)
            let alpha = 0.82 * min(fadeIn, fadeOut)
            guard alpha > 0.02 else { continue }

            let cx = w * xNorm
            let cy = h * yNorm
            let angle = Angle.radians(sin(t * spec.rotSpeed + spec.phaseOffset * 6.0) * 0.55)
            let leafColor = leafColors[spec.paletteIdx % leafColors.count].opacity(alpha)
            let leafPath = mapleLeafPath(scale: spec.size)

            context.drawLayer { layer in
                layer.translateBy(x: cx, y: cy)
                layer.rotate(by: angle)
                layer.fill(leafPath, with: .color(leafColor))
                layer.stroke(leafPath, with: .color(Color(red: 0.45, green: 0.12, blue: 0.05).opacity(0.35 * alpha)), lineWidth: 0.7)
            }
        }
    }

    private func mapleLeafPath(scale s: Double) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: 0, y: -s))
        path.addLine(to: CGPoint(x: s * 0.16, y: -s * 0.42))
        path.addLine(to: CGPoint(x: s * 0.58, y: -s * 0.62))
        path.addLine(to: CGPoint(x: s * 0.38, y: -s * 0.18))
        path.addLine(to: CGPoint(x: s * 0.88, y: -s * 0.08))
        path.addLine(to: CGPoint(x: s * 0.42, y: s * 0.24))
        path.addLine(to: CGPoint(x: s * 0.56, y: s * 0.52))
        path.addLine(to: CGPoint(x: s * 0.12, y: s * 0.42))
        path.addLine(to: CGPoint(x: 0.04 * s, y: s * 0.84))
        path.addLine(to: CGPoint(x: -0.04 * s, y: s * 0.84))
        path.addLine(to: CGPoint(x: -s * 0.12, y: s * 0.42))
        path.addLine(to: CGPoint(x: -s * 0.56, y: s * 0.52))
        path.addLine(to: CGPoint(x: -s * 0.42, y: s * 0.24))
        path.addLine(to: CGPoint(x: -s * 0.88, y: -s * 0.08))
        path.addLine(to: CGPoint(x: -s * 0.38, y: -s * 0.18))
        path.addLine(to: CGPoint(x: -s * 0.58, y: -s * 0.62))
        path.addLine(to: CGPoint(x: -s * 0.16, y: -s * 0.42))
        path.closeSubpath()
        return path
    }
}

// 规则指引
struct RuleGuideView: View {
    @ObservedObject private var lang = JungleLanguageManager.shared
    @Environment(\.dismiss) var dismiss
    
    var body: some View {
        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Group {
                        sectionTitle("🎯 \(lang.ruleWinConditionTitle)")
                        Text(lang.ruleWinConditionDesc)
                    }
                    Divider()
                    Group {
                        sectionTitle("🦁 \(lang.ruleHierarchyTitle)")
                        Text("🐘 ＞ 🦁 ＞ 🐯 ＞ 🐆 ＞ 🐺 ＞ 🐶 ＞ 🐱 ＞ 🐭")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundColor(.blue)
                        ForEach(AnimalType.allCases) { type in
                            HStack(alignment: .top, spacing: 6) {
                                Text("\(type.emoji) \(lang.animalName(type)):")
                                    .font(.system(size: 12, weight: .black))
                                    .foregroundColor(.primary)
                                    .frame(width: 80, alignment: .leading)
                                Text(lang.animalEatRule(type))
                                    .font(.system(size: 11))
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                    Divider()
                    Group {
                        sectionTitle("⚡️ \(lang.ruleSpecialAbilitiesTitle)")
                        Text("• 🌊: \(lang.animalName(.rat)) - \(lang.animalEatRule(.rat))")
                        Text("• 🦁 / 🐯: \(lang.animalEatRule(.lion))")
                        Text("• \(lang.ruleTrapDesc)")
                        Text("• \(lang.ruleDrawDesc)")
                        Text("• \(lang.ruleSkillShieldDesc)")
                        Text("• \(lang.ruleSkillFrenzyDesc)")
                        Text("• \(lang.ruleSkillFreezeDesc)")
                        Text("• \(lang.ruleBattleModeDesc)")
                    }
                    Divider()
                    VStack(spacing: 4) {
                        Text(lang.appTitle)
                            .font(.system(size: 13, weight: .bold))
                            .foregroundColor(.primary)
                        let appVersion = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "2.0.0"
                        let buildNumber = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "12"
                        Text("v\(appVersion) (Build \(buildNumber))")
                            .font(.system(size: 11, weight: .medium, design: .monospaced))
                            .foregroundColor(.secondary)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 8)
                }
                .font(.system(size: 13))
                .padding(18)
            }
            .navigationTitle(lang.ruleSheetTitle)
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(lang.closeBtn) { dismiss() }
                        .font(.system(size: 14, weight: .bold))
                }
            }
        }
    }
    
    private func sectionTitle(_ title: String) -> some View {
        Text(title)
            .font(.system(size: 15, weight: .bold))
            .foregroundColor(Color(red: 0.15, green: 0.38, blue: 0.15))
    }
}
