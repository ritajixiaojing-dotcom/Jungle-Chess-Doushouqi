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
        case .rat: return 320
        case .cat: return 200
        case .dog: return 280
        case .wolf: return 380
        case .leopard: return 500
        case .tiger: return 720
        case .lion: return 850
        case .elephant: return 950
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
    @Published var aiDifficulty: AIDifficulty = .hard
    @Published var isThinking: Bool = false
    @Published var isSoundMuted: Bool = UserDefaults.standard.bool(forKey: "jungle_chess_sound_muted_v1") {
        didSet {
            UserDefaults.standard.set(isSoundMuted, forKey: "jungle_chess_sound_muted_v1")
        }
    }
    @Published var history: [MoveRecord] = []
    @Published var lastOpponentMove: MoveRecord? = nil
    private var gameEpoch: Int = 0
    
    private var currentSimState: SimState {
        SimState(
            frozenPos: frozenPiecePos,
            frozenTurns: frozenTurns,
            blueFrenzyTurns: blueFrenzyRemainingTurns,
            redFrenzyTurns: redFrenzyRemainingTurns
        )
    }

    init() {
        resetGame()
        if CommandLine.arguments.contains("-mockOpponentMove") {
            setupMockOpponentMove()
        } else if CommandLine.arguments.contains("-mockMidGame") {
            setupMockMidGame()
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
        gameEpoch += 1
        isThinking = false
        board.removeAll()
        history.removeAll()
        lastOpponentMove = nil
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
        threatenedPieces = []
        winner = nil
        currentTurn = .blue
        
        blueShieldSkillCount = 1
        redShieldSkillCount = 1
        blueFrenzySkillCount = 1
        redFrenzySkillCount = 1
        blueFreezeSkillCount = 1
        redFreezeSkillCount = 1
        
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
            bannerText: skillBannerText
        )
    }

    func activateFrenzySkill(for player: Player? = nil) {
        let targetPlayer = player ?? activeControlPlayer
        guard winner == nil && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        if targetPlayer == .blue {
            guard blueFrenzySkillCount > 0 else { return }
            blueFrenzySkillCount -= 1
            blueFrenzyRemainingTurns = 2
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.frenzyBannerText
                : JungleLanguageManager.shared.pvpFrenzyBannerText(player: JungleLanguageManager.shared.playerName(.blue))
        } else {
            guard redFrenzySkillCount > 0 else { return }
            redFrenzySkillCount -= 1
            redFrenzyRemainingTurns = 2
            skillBannerText = isVsAI
                ? JungleLanguageManager.shared.aiFrenzyBannerText
                : JungleLanguageManager.shared.pvpFrenzyBannerText(player: JungleLanguageManager.shared.playerName(.red))
        }
        playSound(type: .win)
        updateRoundEvaluation()
    }
    
    func activateShieldRecallSkill(for player: Player? = nil) {
        let targetPlayer = player ?? activeControlPlayer
        guard winner == nil && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        let hasCharge = (targetPlayer == .blue) ? (blueShieldSkillCount > 0) : (redShieldSkillCount > 0)
        guard hasCharge else { return }

        let targetGate = (targetPlayer == .blue) ? Position(row: 7, col: 3) : Position(row: 1, col: 3)
        var bestPiecePos: Position? = nil
        var bestPiece: Piece? = nil

        for (pos, p) in board where p.owner == targetPlayer {
            if pos != targetGate && (bestPiece == nil || p.type.rawValue > (bestPiece?.type.rawValue ?? 0)) {
                bestPiecePos = pos
                bestPiece = p
            }
        }

        guard let fromPos = bestPiecePos, let piece = bestPiece else { return }
        let existing = board[targetGate]
        // Store `existing` even for friendly swaps so `undo()` restores both pieces losslessly.
        let record = makeSkillSnapshotRecord(from: fromPos, to: targetGate, piece: piece, existing: existing)
        history.append(record)

        if targetPlayer == .blue {
            blueShieldSkillCount -= 1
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
            if fromPos == frozenPiecePos { frozenPiecePos = targetGate }
            if existing != nil && checkWin(afterMoveTo: targetGate, by: targetPlayer) {
                winner = targetPlayer
                playSound(type: .win)
                return
            }
        }

        // Refresh selection hints if the recalled piece was currently selected.
        if selectedPos == fromPos || selectedPos == targetGate {
            selectedPos = nil
            validMoves = []
            dangerousMoves = []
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
        guard winner == nil && !isThinking else { return }
        guard currentTurn == targetPlayer else { return }

        let hasCharge = (targetPlayer == .blue) ? (blueFreezeSkillCount > 0) : (redFreezeSkillCount > 0)
        guard hasCharge else { return }

        let opponent = targetPlayer.opponent
        let defendedDen = (targetPlayer == .blue) ? Position(row: 8, col: 3) : Position(row: 0, col: 3)
        var targetPos: Position? = nil
        var highestScore = -99999

        for (pos, p) in board where p.owner == opponent && pos != frozenPiecePos {
            let distToDen = abs(pos.row - defendedDen.row) + abs(pos.col - defendedDen.col)
            let legalCount = calculateValidMoves(from: pos).isEmpty ? 0 : 1
            let score = p.type.pieceValue - (distToDen * 150) + (legalCount * 500)
            if score > highestScore {
                highestScore = score
                targetPos = pos
            }
        }

        guard let freezeTarget = targetPos, let targetPiece = board[freezeTarget] else { return }
        if targetPlayer == .blue {
            blueFreezeSkillCount -= 1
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
        playSound(type: .win)
        updateRoundEvaluation()
    }
    
    func handleTileTap(at pos: Position) {
        guard winner == nil && !isThinking else { return }
        if isVsAI && currentTurn == .red { return }
        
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
            selectedPos = pos
            inspectPiece = piece
            validMoves = calculateValidMoves(from: pos)
            dangerousMoves = calculateDangerousMoves(from: pos, moves: validMoves)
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
    
    func makeMove(from: Position, to: Position) {
        guard let movingPiece = board[from] else { return }
        let capturedPiece = board[to]
        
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
            bannerText: skillBannerText
        )
        history.append(record)
        if movingPiece.owner == .red || !isVsAI {
            lastOpponentMove = record
        } else {
            lastOpponentMove = nil
        }
        
        board.removeValue(forKey: from)
        board[to] = movingPiece
        
        if capturedPiece != nil {
            playSound(type: .capture)
        } else {
            playSound(type: .move)
        }
        
        selectedPos = nil
        validMoves = []
        dangerousMoves = []
        threatenedPieces = []
        optimalAdvice = nil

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
        
        if blueFrenzyRemainingTurns == 0 && redFrenzyRemainingTurns == 0 && frozenPiecePos == nil {
            skillBannerText = nil
        }
        
        if checkWin(afterMoveTo: to, by: movingPiece.owner) {
            winner = movingPiece.owner
            playSound(type: .win)
            return
        }
        
        currentTurn = currentTurn.opponent
        
        // 困毙胜负判定：先检查是否仅因寒冰禁锢导致唯一棋子无法动弹，若解除冰封也无合法走步才是真困毙
        if !hasLegalMoves(for: currentTurn) {
            if frozenPiecePos != nil && hasLegalMoves(for: currentTurn, ignoreFreeze: true) {
                let skippedName = JungleLanguageManager.shared.playerName(currentTurn)
                frozenPiecePos = nil
                frozenTurns = 0
                skillBannerText = JungleLanguageManager.shared.freezeThawedSkipBanner(skippedPlayer: skippedName)
                currentTurn = currentTurn.opponent
            } else {
                winner = currentTurn.opponent
                playSound(type: .win)
                return
            }
        }
        
        updateRoundEvaluation()
        
        if isVsAI && currentTurn == .red {
            scheduleAIMove()
        }
    }

    private func scheduleAIMove() {
        isThinking = true
        let epoch = gameEpoch
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { [weak self] in
            guard let self = self else { return }
            guard self.gameEpoch == epoch, self.isVsAI, self.currentTurn == .red, self.winner == nil, self.isThinking else { return }
            self.evaluateAndTriggerAISkills()
            if self.winner != nil || self.currentTurn != .red {
                self.isThinking = false
                return
            }

            let boardSnap = self.board
            let stateSnap = self.currentSimState
            let historySnap = self.history
            let doctrineSnap = self.currentDoctrine
            let difficultySnap = self.aiDifficulty

            DispatchQueue.global(qos: .userInitiated).async { [weak self] in
                let rawCandidates = JungleGameEngine.searchRawCandidates(
                    boardState: boardSnap,
                    playerSide: .red,
                    state: stateSnap,
                    history: historySnap,
                    doctrine: doctrineSnap,
                    difficulty: difficultySnap
                )

                DispatchQueue.main.async {
                    guard let self = self else { return }
                    guard self.gameEpoch == epoch, self.isVsAI, self.currentTurn == .red, self.winner == nil, self.isThinking else { return }
                    self.isThinking = false
                    self.commitAIChoice(rawCandidates: rawCandidates)
                }
            }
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
        guard !history.isEmpty, winner == nil else { return }
        gameEpoch += 1
        isThinking = false

        var undoneOnce = false
        while let last = history.popLast() {
            board[last.from] = last.movedPiece
            if let captured = last.capturedPiece {
                board[last.to] = captured
            } else {
                board.removeValue(forKey: last.to)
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

            // In vsAI mode, never stop on Red's turn (deadlock) — keep popping until Blue's action is restored.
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
        guard winner == nil && !isThinking else { return }
        guard currentTurn == .blue || !isVsAI else { return }
        if let advice = optimalAdvice {
            makeMove(from: advice.from, to: advice.to)
        } else {
            computePlayerOptimalMove()
            if let advice = optimalAdvice {
                makeMove(from: advice.from, to: advice.to)
            }
        }
    }
    
    func autoSelectRecommendedPiece() {
        guard winner == nil && !isThinking else { return }
        guard currentTurn == .blue || !isVsAI else { return }
        if let advice = optimalAdvice {
            selectedPos = advice.from
            inspectPiece = advice.piece
            validMoves = calculateValidMoves(from: advice.from)
            dangerousMoves = calculateDangerousMoves(from: advice.from, moves: validMoves)
        }
    }
    
    func updateRoundEvaluation() {
        guard winner == nil else { return }
        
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
        let boardScore = Self.evaluateBoardScore(
            customBoard: board,
            for: .blue,
            state: currentSimState,
            doctrine: currentDoctrine,
            moveCount: moveCount
        )
        var percent = Int((100.0 / (1.0 + exp(-Double(boardScore) / 4800.0))).rounded())
        if blueDistToDen <= 3 { percent = max(percent, 85) }
        if blueDistToDen <= 1 { percent = 98 }
        if redDistToDen <= 2 { percent = min(percent, 25) }
        if redDistToDen <= 1 { percent = min(percent, 10) }
        winAdvantagePercent = max(5, min(99, percent))
        
        computePlayerOptimalMove()
        
        if let advice = optimalAdvice {
            inspectPiece = advice.piece
        }
    }
    
    private func scanThreatenedPieces(for player: Player) {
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
        let blueDen = Position(row: 8, col: 3)
        let redDen = Position(row: 0, col: 3)
        
        if customBoard[redDen]?.owner == .blue {
            return (player == .blue ? 1_000_000 : -1_000_000)
        }
        if customBoard[blueDen]?.owner == .red {
            return (player == .red ? 1_000_000 : -1_000_000)
        }
        
        let myDen = (player == .red ? redDen : blueDen)
        let enemyDen = (player == .red ? blueDen : redDen)
        let myTraps: Set<Position> = (player == .red ?
            [Position(row: 0, col: 2), Position(row: 0, col: 4), Position(row: 1, col: 3)] :
            [Position(row: 8, col: 2), Position(row: 8, col: 4), Position(row: 7, col: 3)])
        let enemyTraps: Set<Position> = (player == .red ?
            [Position(row: 8, col: 2), Position(row: 8, col: 4), Position(row: 7, col: 3)] :
            [Position(row: 0, col: 2), Position(row: 0, col: 4), Position(row: 1, col: 3)])
        
        func pieceBaseValue(_ type: AnimalType) -> Int {
            switch type {
            case .rat: return 3800       // 下水控河、捕杀巨象、侦察突破
            case .cat: return 2000
            case .dog: return 3000       // 守护犬、捕鼠护象
            case .wolf: return 4200
            case .leopard: return 5800   // 中期强力战力
            case .tiger: return 8800     // 纵横飞河伏击
            case .lion: return 10000     // 万兽之王，绝对控盘核心
            case .elephant: return 9200  // 陆地重炮，需防老鼠
            }
        }
        
        var score = 0
        var myElephantPos: Position? = nil
        var oppRatPos: Position? = nil
        var oppElephantPos: Position? = nil
        var myRatPos: Position? = nil
        let isOpening = moveCount < 10
        
        for (pos, piece) in customBoard {
            if piece.owner == player {
                if piece.type == .elephant { myElephantPos = pos }
                if piece.type == .rat { myRatPos = pos }
            } else {
                if piece.type == .elephant { oppElephantPos = pos }
                if piece.type == .rat { oppRatPos = pos }
            }
            
            let isMine = (piece.owner == player)
            let baseVal = pieceBaseValue(piece.type)
            var posBonus = 0
            
            let targetDen = isMine ? enemyDen : myDen
            let distToTarget = abs(pos.row - targetDen.row) + abs(pos.col - targetDen.col)
            
            // 1. 战略推进动力 (平滑梯度)
            posBonus += (12 - distToTarget) * 50
            
            // 2. 攻入大本营绝杀威胁
            if distToTarget == 1 {
                posBonus += 4000
            } else if distToTarget == 2 {
                posBonus += 1800
            } else if distToTarget <= 3 {
                posBonus += 700
            }
            
            // 3. 狮虎抢占跳河发射平台 (河岸关键发射阵位)
            if piece.type == .lion || piece.type == .tiger {
                if pos.row == 2 || pos.row == 6 {
                    posBonus += 600
                    if [1, 2, 4, 5].contains(pos.col) {
                        posBonus += 700
                    }
                }
            }
            
            // 4. 老鼠入河战术价值 (封锁狮虎跳河 + 隐蔽机动)
            if piece.type == .rat && getTileType(at: pos) == .river {
                posBonus += 750
            }

            // 开局棋风流派细微偏好（不干扰战术大局）
            if isOpening {
                switch doctrine {
                case .lionBlitz:
                    if piece.type == .lion || piece.type == .tiger { posBonus += 70 }
                case .elephantTank:
                    if piece.type == .elephant || piece.type == .dog { posBonus += 70 }
                case .ratStealth:
                    if piece.type == .rat { posBonus += 80 }
                case .packHunt:
                    if piece.type == .wolf || piece.type == .leopard { posBonus += 70 }
                }
            }

            // 冰封与越级状态感知
            if state.frozenPos == pos && state.frozenTurns > 0 {
                posBonus -= 450
            }
            
            // 5. 陷阱禁区与防守认知
            if isMine {
                if enemyTraps.contains(pos) {
                    posBonus -= 3500
                }
                if myTraps.contains(pos) {
                    posBonus += 400
                }
                score += (baseVal + posBonus)
            } else {
                if myTraps.contains(pos) {
                    posBonus -= 3500
                }
                if enemyTraps.contains(pos) {
                    posBonus += 400
                }
                score -= (baseVal + posBonus)
            }
        }
        
        // 6. 象鼠克制动态加权
        if let ePos = myElephantPos, let rPos = oppRatPos {
            let dist = abs(ePos.row - rPos.row) + abs(ePos.col - rPos.col)
            if getTileType(at: rPos) != .river {
                if dist == 1 { score -= 5000 }
                else if dist == 2 { score -= 2200 }
            }
        }
        if let rPos = myRatPos, let ePos = oppElephantPos {
            let dist = abs(rPos.row - ePos.row) + abs(rPos.col - ePos.col)
            if getTileType(at: rPos) != .river {
                if dist == 1 { score += 5000 }
                else if dist == 2 { score += 2200 }
            }
        }

        // 7. 越级技能残余价值
        let myFrenzy = (player == .blue) ? state.blueFrenzyTurns : state.redFrenzyTurns
        let oppFrenzy = (player == .blue) ? state.redFrenzyTurns : state.blueFrenzyTurns
        if myFrenzy > 0 { score += 900 }
        if oppFrenzy > 0 { score -= 900 }
        
        return score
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
        difficulty: AIDifficulty
    ) -> [RawMoveCandidate] {
        let enemyDen = (playerSide == .blue ? Position(row: 0, col: 3) : Position(row: 8, col: 3))
        let myDen = (playerSide == .blue ? Position(row: 8, col: 3) : Position(row: 0, col: 3))
        let myChokePoints: Set<Position> = (playerSide == .blue ?
            [Position(row: 8, col: 2), Position(row: 8, col: 4), Position(row: 7, col: 3), Position(row: 7, col: 2), Position(row: 7, col: 4)] :
            [Position(row: 0, col: 2), Position(row: 0, col: 4), Position(row: 1, col: 3), Position(row: 1, col: 2), Position(row: 1, col: 4)])
        let moveCount = history.filter { !$0.isSkillAction }.count
        // Adaptive depth: 6-ply tactical horizon in mid/endgame (<= 12 pieces), 4-ply in crowded opening
        let searchDepth = (difficulty == .hard && boardState.count <= 12) ? 3 : 2
        var tt: [UInt64: TTEntry] = [:]
        tt.reserveCapacity(4096)

        // 🚨 1. 大本营紧急受威胁检测（仅在敌军逼近兽穴 dist <= 2 时进入守家模式，防止中局误判回撤）
        var urgentHomeInvaders: [(pos: Position, piece: Piece, dist: Int)] = []
        for (rPos, rPiece) in boardState where rPiece.owner != playerSide {
            let dist = abs(rPos.row - myDen.row) + abs(rPos.col - myDen.col)
            if dist <= 2 {
                urgentHomeInvaders.append((rPos, rPiece, dist))
            }
        }
        let isHomeUnderSiege = !urgentHomeInvaders.isEmpty
        let closestInvader = urgentHomeInvaders.min(by: { $0.dist < $1.dist })
        
        // 🚨 2. 我方大象受敌鼠威胁检测
        var myElephantPos: Position? = nil
        var oppRatPos: Position? = nil
        for (pos, piece) in boardState {
            if piece.owner == playerSide && piece.type == .elephant { myElephantPos = pos }
            if piece.owner != playerSide && piece.type == .rat { oppRatPos = pos }
        }
        var ratDistToMyElephant = 99
        if let ePos = myElephantPos, let rPos = oppRatPos {
            ratDistToMyElephant = abs(ePos.row - rPos.row) + abs(ePos.col - rPos.col)
        }
        
        // 🌊 3. 水中敌鼠封锁检测
        let isOppRatInRiver: Bool = {
            if let rPos = oppRatPos {
                return getTileType(at: rPos) == .river
            }
            return false
        }()
        
        var evaluatedMoves: [RawMoveCandidate] = []
        
        for (from, piece) in boardState where piece.owner == playerSide {
            let moves = calculateValidMovesOnBoard(boardState: boardState, from: from, state: state)
            let isCurrentPieceUnderThreat = isPositionThreatened(pos: from, piece: piece, boardState: boardState, state: state)
            let dangerousSet = calculateDangerousMoves(boardState: boardState, from: from, moves: moves, state: state)
            
            for to in moves {
                // 🏆 一步直接占穴获胜
                if to == enemyDen {
                    return [RawMoveCandidate(
                        from: from, to: to, piece: piece, score: 10_000_000,
                        kind: .win, bestOppPieceType: nil,
                        isEmergency: false, isWin: true, isTrade: false
                    )]
                }
                
                var simBoard1 = boardState
                let captured1 = simBoard1[to]
                simBoard1.removeValue(forKey: from)
                simBoard1[to] = piece
                let nextState1 = advanceSimState(state: state, afterMoveFrom: from, to: to, mover: playerSide, boardAfterMove: simBoard1)
                
                let minimaxScore = -alphaBetaSearch(
                    boardState: simBoard1,
                    state: nextState1,
                    depth: searchDepth,
                    alpha: -9_999_999,
                    beta: 9_999_999,
                    player: playerSide.opponent,
                    doctrine: doctrine,
                    moveCount: moveCount + 1,
                    tt: &tt
                )
                
                let oppMoves = getAllSimMovesForPlayer(boardState: simBoard1, for: playerSide.opponent, state: nextState1)
                let bestOppMove = orderSimMoves(moves: oppMoves, for: playerSide.opponent).first
                
                let isDangerousDest = dangerousSet.contains(to)
                let toTile = getTileType(at: to)
                let curDist = abs(from.row - enemyDen.row) + abs(from.col - enemyDen.col)
                let newDist = abs(to.row - enemyDen.row) + abs(to.col - enemyDen.col)
                
                var totalScore = minimaxScore
                var kind: AdviceKind = .recommended
                var isEm = false
                var isTr = false
                
                // 🚨 4. 【大本营生死保卫战】
                if isHomeUnderSiege, let inv = closestInvader {
                    let curDistToDen = abs(from.row - myDen.row) + abs(from.col - myDen.col)
                    let newDistToDen = abs(to.row - myDen.row) + abs(to.col - myDen.col)
                    let curDistToInv = abs(from.row - inv.pos.row) + abs(from.col - inv.pos.col)
                    let newDistToInv = abs(to.row - inv.pos.row) + abs(to.col - inv.pos.col)
                    
                    if to == inv.pos {
                        totalScore += isDangerousDest ? 12000 : 25000
                        kind = .counterKill(invaderType: inv.piece.type)
                        isEm = true
                    } else if (to == myDen || myChokePoints.contains(to)) && (!isDangerousDest || inv.dist == 1) {
                        totalScore += isDangerousDest ? 7000 : 15000
                        kind = .blockGate(invaderType: inv.piece.type)
                        isEm = true
                    } else if (newDistToDen < curDistToDen || newDistToInv < curDistToInv) && !isDangerousDest {
                        totalScore += 4500
                        kind = .fallBack(invaderType: inv.piece.type)
                        isEm = true
                    }
                }
                // 🛡️ 5. 【己方受威胁棋子紧急避险/逃入河中】
                else if isCurrentPieceUnderThreat && !isDangerousDest {
                    totalScore += 5500 + piece.type.pieceValue / 2
                    isEm = true
                    
                    if toTile == .river && piece.type == .rat {
                        kind = .ratSwimEvade
                    } else if piece.type == .rat {
                        kind = .ratFlee
                    } else {
                        kind = .pieceRetreat
                    }
                }
                // 🌊 6. 【水中清障·解除跳河封锁】
                else if isOppRatInRiver, let rPos = oppRatPos, piece.type == .rat {
                    if to == rPos {
                        totalScore += 14000
                        kind = .huntRiverRat
                    } else {
                        let curD = abs(from.row - rPos.row) + abs(from.col - rPos.col)
                        let newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                        if newD < curD && !isDangerousDest {
                            totalScore += 3200
                            kind = .underwaterPursuit
                        }
                    }
                }
                // 🐘 7. 【大象遭遇老鼠生死危机】
                else if ratDistToMyElephant <= 2, let rPos = oppRatPos {
                    if piece.type != .elephant && to == rPos {
                        totalScore += 18000
                        kind = .protectElephant
                    } else if ratDistToMyElephant == 1 && piece.type == .elephant {
                        let newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                        if newD > 1 && !isDangerousDest {
                            totalScore += 15000
                            kind = .elephantEscape
                        }
                    } else if ratDistToMyElephant == 2 && piece.type != .elephant {
                        let curD = abs(from.row - rPos.row) + abs(from.col - rPos.col)
                        let newD = abs(to.row - rPos.row) + abs(to.col - rPos.col)
                        if newD < curD && !isDangerousDest {
                            totalScore += 3500
                            kind = .flankRat
                        }
                    }
                }
                // ⚖️ 8. 【正常吃子与战术兑子分析】
                else if let cap = captured1 {
                    let netProfit = cap.type.pieceValue - piece.type.pieceValue
                    if isDangerousDest {
                        if netProfit > 0 {
                            kind = .profitableTrade(captured: cap.type, oppKiller: bestOppMove?.piece.type)
                            isTr = true
                        } else {
                            totalScore -= 6000
                            kind = .badTrade(captured: cap.type)
                        }
                    } else {
                        let isRiverJump = (piece.type == .lion || piece.type == .tiger) && (abs(from.row - to.row) > 1 || abs(from.col - to.col) > 1)
                        kind = .freeCapture(captured: cap.type, isJumpRiver: isRiverJump)
                    }
                }
                // 🚶 9. 正常推进
                else if newDist < curDist && !isDangerousDest {
                    kind = (newDist <= 2) ? .assaultDen : .approachDen
                }
                
                // 🛑 10. 智能禁长捉防循环死锁惩罚
                let repPenalty = calculateRepetitionPenalty(
                    history: history,
                    from: from,
                    to: to,
                    piece: piece,
                    isUnderThreat: isCurrentPieceUnderThreat,
                    isCapture: captured1 != nil
                )
                totalScore -= repPenalty
                
                evaluatedMoves.append(RawMoveCandidate(
                    from: from, to: to, piece: piece, score: totalScore,
                    kind: kind, bestOppPieceType: bestOppMove?.piece.type,
                    isEmergency: isEm, isWin: false, isTrade: isTr
                ))
            }
        }
        
        return evaluatedMoves.sorted { $0.score > $1.score }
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

    func searchOptimalMoveCandidates(for playerSide: Player) -> [(from: Position, to: Position, piece: Piece, score: Int, advice: OptimalMoveAdvice)] {
        let raws = Self.searchRawCandidates(
            boardState: board,
            playerSide: playerSide,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: aiDifficulty
        )
        return raws.map { ($0.from, $0.to, $0.piece, $0.score, buildAdvice(for: $0, playerSide: playerSide)) }
    }
    
    // 🎯 玩家最优解决策 (全面覆盖：大本营保卫 + 己方受威胁紧急逃生/入河避险 + 水中清障 + 战术进攻)
    func computePlayerOptimalMove() {
        let playerSide: Player = isVsAI ? .blue : currentTurn
        let raws = Self.searchRawCandidates(
            boardState: board,
            playerSide: playerSide,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: aiDifficulty
        )
        if let best = raws.first {
            self.optimalAdvice = buildAdvice(for: best, playerSide: playerSide)
        } else {
            self.optimalAdvice = nil
        }
    }
    
    // MARK: - 🤖 红方电脑走棋与技能决策
    func evaluateAndTriggerAISkills() {
        guard isVsAI && currentTurn == .red && winner == nil else { return }
        let blueDen = Position(row: 8, col: 3)
        
        // 1. 🛡️ 守家绝技：当蓝方逼近兽穴 (距离 <= 2) 且门前防守空虚时，召回最强猛兽（不拉回已兵临蓝穴的功城猛将）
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
                activateShieldRecallSkill(for: .red)
                return
            }
        }
        
        // 2. ❄️ 控场冰封：当蓝方逼近红方兽穴，或者蓝方开启了狂暴，红方冰封蓝方最有威胁的核心
        if redFreezeSkillCount > 0 && frozenPiecePos == nil {
            let playerNearRedDen = board.first { pos, piece in
                piece.owner == .blue && (abs(pos.row - 0) + abs(pos.col - 3) <= 2)
            }
            if playerNearRedDen != nil || blueFrenzyRemainingTurns > 0 {
                activateFreezeSkill(for: .red)
                return
            }
        }
        
        // 3. ✨ 逆袭越级：当红方未冰封的弱兽 (鼠猫狗狼) 与蓝方同地形(陆/水)大兽 (狮虎象) 相邻，开启越级完成斩杀
        if redFrenzySkillCount > 0 && redFrenzyRemainingTurns == 0 {
            for (redPos, redPiece) in board where redPiece.owner == .red && redPiece.type.rawValue <= 4 && redPos != frozenPiecePos {
                let redInRiver = (Self.getTileType(at: redPos) == .river)
                let neighbors = [Position(row: redPos.row - 1, col: redPos.col),
                                 Position(row: redPos.row + 1, col: redPos.col),
                                 Position(row: redPos.row, col: redPos.col - 1),
                                 Position(row: redPos.row, col: redPos.col + 1)]
                for nPos in neighbors {
                    guard (0...8).contains(nPos.row) && (0...6).contains(nPos.col) else { continue }
                    let sameMedium = ((Self.getTileType(at: nPos) == .river) == redInRiver)
                    if sameMedium, let bluePiece = board[nPos], bluePiece.owner == .blue, bluePiece.type.rawValue >= 6 {
                        activateFrenzySkill(for: .red)
                        return
                    }
                }
            }
        }
    }

    private func commitAIChoice(rawCandidates: [RawMoveCandidate]) {
        guard let first = rawCandidates.first else {
            self.winner = .blue
            playSound(type: .win)
            return
        }
        let chosen: RawMoveCandidate = {
            switch aiDifficulty {
            case .hard:
                return first
            case .normal:
                let topGroup = rawCandidates.filter { $0.score >= first.score - 300 }
                return topGroup.randomElement() ?? first
            case .easy:
                let topGroup = rawCandidates.filter { $0.score >= first.score - 750 }
                return topGroup.randomElement() ?? first
            }
        }()
        self.makeMove(from: chosen.from, to: chosen.to)
    }
    
    func triggerAIMove() {
        guard winner == nil && currentTurn == .red else { return }
        evaluateAndTriggerAISkills()
        let rawCandidates = Self.searchRawCandidates(
            boardState: board,
            playerSide: .red,
            state: currentSimState,
            history: history,
            doctrine: currentDoctrine,
            difficulty: aiDifficulty
        )
        self.isThinking = false
        commitAIChoice(rawCandidates: rawCandidates)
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
        
        if attacker.owner == .blue && state.blueFrenzyTurns > 0 { return true }
        if attacker.owner == .red && state.redFrenzyTurns > 0 { return true }
        
        if case .trap(let trapOwner) = toTile, trapOwner == attacker.owner {
            return true
        }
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
    @StateObject private var engine = JungleGameEngine()
    @ObservedObject private var lang = JungleLanguageManager.shared
    @State private var showRules = CommandLine.arguments.contains("-showRules")
    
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
                LinearGradient(colors: [Color(red: 0.94, green: 0.98, blue: 0.93), Color(red: 0.88, green: 0.94, blue: 0.86)],
                               startPoint: .top, endPoint: .bottom)
                    .ignoresSafeArea()
                
                VStack(spacing: 4) {
                    headerView
                        .frame(height: 38)
                    difficultySelectorBar
                        .frame(height: 30)
                    skillBannerView
                        .frame(height: 20)
                    
                    // 棋盘上方的长方形走棋攻略提示框（完全固定尺寸 90pt，充裕展示不吞字，彻底消除页面抖动与跳跃）
                    fixedPromptCardView
                        .frame(height: 90)
                    
                    Spacer(minLength: 2)
                    
                    // 棋盘主体（根据屏幕尺寸一次性固定绝对像素尺寸，居中渲染，绝不因走子或状态变化而缩放）
                    BoardView(engine: engine, cellSize: cellSize)
                        .frame(width: boardW, height: boardH)
                    
                    Spacer(minLength: 2)
                    
                    superpowerBar
                        .frame(height: 36)
                    bottomControls
                        .frame(height: 44)
                }
                .padding(.vertical, 4)
                
                if let winner = engine.winner {
                    VictoryOverlay(winner: winner) {
                        engine.resetGame()
                    }
                }
            }
        }
        .sheet(isPresented: $showRules) {
            RuleGuideView()
        }
    }
    
    private var headerView: some View {
        HStack(spacing: 6) {
            VStack(alignment: .leading, spacing: 1) {
                Text(lang.appTitle)
                    .font(.system(size: 18, weight: .black, design: .rounded))
                    .foregroundColor(Color(red: 0.15, green: 0.38, blue: 0.15))
                    .lineLimit(1)
                    .minimumScaleFactor(0.65)
                    .layoutPriority(1)
                
                HStack(spacing: 5) {
                    if engine.isVsAI {
                        Text("🔵 \(lang.playerName(.blue)): \(engine.winAdvantagePercent)% · \(lang.moveCountLabel(engine.moveCount))")
                            .font(.system(size: 10.5, weight: .bold))
                            .foregroundColor(.blue)
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                        
                        Text("• 🔴 \(lang.aiSkillsTitle): 🛡️\(engine.redShieldSkillCount) ✨\(engine.redFrenzySkillCount) ❄️\(engine.redFreezeSkillCount)")
                            .font(.system(size: 9.5, weight: .bold))
                            .foregroundColor(.red)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    } else {
                        let activeColor: Color = engine.currentTurn == .blue ? .blue : .red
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
                    engine.computePlayerOptimalMove()
                }) {
                    HStack {
                        Text(lang.systemDefaultText)
                        if lang.isFollowingSystem {
                            Image(systemName: "checkmark")
                        }
                    }
                }
                
                Divider()
                
                ForEach(JungleLanguage.allCases) { item in
                    Button(action: {
                        lang.setLanguage(item)
                        engine.computePlayerOptimalMove()
                    }) {
                        HStack {
                            Text(item.displayName)
                            if !lang.isFollowingSystem && lang.currentLanguage == item {
                                Image(systemName: "checkmark")
                            }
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
            }
            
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
        VStack(alignment: .leading, spacing: 2) {
            if let selected = engine.selectedPos, let piece = engine.board[selected] {
                // 1. 玩家主动选中棋子状态：展示选中棋子吃子规则与指引
                HStack(spacing: 6) {
                    Text("\(piece.type.emoji)")
                        .font(.system(size: 15))
                    Text(lang.formatAnimalTitle(piece.type, isFull: true))
                        .font(.system(size: 13, weight: .black))
                        .foregroundColor(piece.owner.color)
                    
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
                    .foregroundColor(.primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
                    .frame(height: 18)
                
                HStack(spacing: 4) {
                    Text("💡")
                        .font(.system(size: 11))
                    Text(lang.selectedPieceInstruction)
                        .font(.system(size: 9.5, weight: .medium))
                        .foregroundColor(Color(red: 0.1, green: 0.45, blue: 0.15))
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .frame(height: 36)
            } else if let advice = engine.optimalAdvice {
                // 2. 走棋攻略模式：展示3步推演与大师策略
                HStack(spacing: 6) {
                    Text(advice.isEmergency ? "🚨" : (advice.isWin ? "🏆" : (advice.isTrade ? "⚡️" : "👑")))
                        .font(.system(size: 15))
                    
                    Text(advice.headline)
                        .font(.system(size: 13, weight: .black))
                        .foregroundColor(advice.isEmergency ? .red : (advice.isWin ? .orange : (advice.isTrade ? Color.purple : Color(red: 0.1, green: 0.55, blue: 0.15))))
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                    
                    Spacer()
                    
                    Button(action: {
                        engine.autoSelectRecommendedPiece()
                    }) {
                        Text(lang.highlightBtn)
                            .font(.system(size: 10, weight: .bold))
                            .foregroundColor(.blue)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(Color.blue.opacity(0.1))
                            .cornerRadius(4)
                    }
                }
                .frame(height: 22)
                
                Text(advice.detailReason)
                    .font(.system(size: 11, weight: .bold))
                    .foregroundColor(.primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
                    .frame(height: 18)
                
                HStack(alignment: .top, spacing: 4) {
                    Text(lang.depth3DeductionTitle)
                        .font(.system(size: 10, weight: .black))
                        .foregroundColor(.purple)
                    Text(advice.forecast3Steps.isEmpty ? lang.depth3DefaultMotto : advice.forecast3Steps)
                        .font(.system(size: 10, weight: .bold))
                        .foregroundColor(Color(red: 0.3, green: 0.2, blue: 0.5))
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .frame(height: 36)
            } else {
                // 3. AI思考/等待中：占位文案，确保高度尺寸完全一致
                HStack(spacing: 6) {
                    Text(engine.isThinking ? "🤖" : "💡")
                        .font(.system(size: 15))
                    Text(engine.isThinking ? lang.aiThinkingText : lang.deducingBestMove)
                        .font(.system(size: 12, weight: .bold))
                        .foregroundColor(.secondary)
                        .lineLimit(1)
                    Spacer()
                    Text(lang.aiRealtimeBadge)
                        .font(.system(size: 9, weight: .bold))
                        .foregroundColor(Color(red: 0.1, green: 0.5, blue: 0.2))
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(Color.green.opacity(0.12))
                        .cornerRadius(4)
                }
                .frame(height: 22)
                
                Text(lang.waitingMoveHint)
                    .font(.system(size: 10.5, weight: .medium))
                    .foregroundColor(.secondary.opacity(0.8))
                    .lineLimit(1)
                    .frame(height: 18)
                
                HStack(spacing: 4) {
                    Text("💡")
                        .font(.system(size: 11))
                    Text(lang.tacticalDeepSearchHint)
                        .font(.system(size: 9.5, weight: .medium))
                        .foregroundColor(Color(red: 0.1, green: 0.45, blue: 0.15))
                        .lineLimit(2)
                        .minimumScaleFactor(0.75)
                }
                .frame(height: 36)
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
        .frame(height: 90)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            engine.optimalAdvice?.isEmergency == true ? Color.red.opacity(0.12) :
            (engine.optimalAdvice?.isTrade == true ? Color.purple.opacity(0.12) : Color.white.opacity(0.95))
        )
        .cornerRadius(10)
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(
                    engine.optimalAdvice?.isEmergency == true ? Color.red :
                    (engine.optimalAdvice?.isTrade == true ? Color.purple : Color.green.opacity(0.6)),
                    lineWidth: 1.5
                )
        )
        .shadow(color: .black.opacity(0.04), radius: 2)
        .padding(.horizontal, 14)
        .clipped()
    }
    
    private var superpowerBar: some View {
        let activeOwner = engine.activeControlPlayer
        let controlsLocked = engine.isThinking || engine.winner != nil || engine.currentTurn != activeOwner
        return HStack(spacing: 6) {
            Button(action: { engine.activateShieldRecallSkill(for: activeOwner) }) {
                HStack(spacing: 3) {
                    Image(systemName: "shield.righthalf.filled")
                    Text(lang.shieldSkillText(engine.shieldSkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .foregroundColor(engine.shieldSkillCount > 0 ? .white : .secondary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .background(engine.shieldSkillCount > 0 ? Color.indigo : Color.gray.opacity(0.3))
                .cornerRadius(10)
                .shadow(color: .indigo.opacity(0.3), radius: 2)
            }
            .disabled(engine.shieldSkillCount == 0 || controlsLocked)
            
            Button(action: { engine.activateFrenzySkill(for: activeOwner) }) {
                HStack(spacing: 3) {
                    Image(systemName: "sparkles")
                    Text(lang.frenzySkillText(engine.frenzySkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .foregroundColor(engine.frenzySkillCount > 0 ? .white : .secondary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .background(engine.frenzySkillCount > 0 ? Color.purple : Color.gray.opacity(0.3))
                .cornerRadius(10)
                .shadow(color: .purple.opacity(0.3), radius: 2)
            }
            .disabled(engine.frenzySkillCount == 0 || controlsLocked)
            
            Button(action: { engine.activateFreezeSkill(for: activeOwner) }) {
                HStack(spacing: 3) {
                    Image(systemName: "snowflake")
                    Text(lang.freezeSkillText(engine.freezeSkillCount))
                }
                .font(.system(size: 10, weight: .black))
                .foregroundColor(engine.freezeSkillCount > 0 ? .white : .secondary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .background(engine.freezeSkillCount > 0 ? Color.cyan.opacity(0.9) : Color.gray.opacity(0.3))
                .cornerRadius(10)
                .shadow(color: .cyan.opacity(0.3), radius: 2)
            }
            .disabled(engine.freezeSkillCount == 0 || controlsLocked)
        }
        .padding(.horizontal, 14)
    }
    
    private var bottomControls: some View {
        HStack(spacing: 6) {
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
            .disabled(engine.winner != nil || engine.isThinking || (engine.isVsAI && engine.currentTurn != .blue))
            
            Button(action: { engine.undo() }) {
                Label(lang.undoBtn, systemImage: "arrow.uturn.backward.circle.fill")
                    .font(.system(size: 13, weight: .bold))
                    .padding(.horizontal, 8)
                    .padding(.vertical, 10)
                    .background(Color.white)
                    .foregroundColor(engine.history.isEmpty || engine.winner != nil ? .secondary : .blue)
                    .cornerRadius(12)
                    .shadow(color: .black.opacity(0.06), radius: 2)
            }
            .disabled(engine.history.isEmpty || engine.winner != nil)
            
            Button(action: { engine.resetGame() }) {
                Label(lang.restartBtn, systemImage: "arrow.clockwise.circle.fill")
                    .font(.system(size: 13, weight: .bold))
                    .padding(.horizontal, 8)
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

struct BoardView: View {
    @ObservedObject var engine: JungleGameEngine
    let cellSize: CGFloat
    @State private var isPulsing: Bool = false
    
    var body: some View {
        let boardW = cellSize * 7.0
        let boardH = cellSize * 9.0
        
        ZStack(alignment: .topLeading) {
            // 1. 底层棋盘网格
            VStack(spacing: 0) {
                ForEach(0..<9, id: \.self) { r in
                    HStack(spacing: 0) {
                        ForEach(0..<7, id: \.self) { c in
                            let pos = Position(row: r, col: c)
                            let tileType = engine.getTileType(at: pos)
                            
                            let actionBadge: String? = {
                                if let selected = engine.selectedPos {
                                    return engine.getActionBadge(for: pos, from: selected)
                                } else if engine.optimalAdvice?.to == pos {
                                    return engine.optimalAdvice?.badgeText
                                }
                                return nil
                            }()
                            
                            let lastOpMove = engine.lastOpponentMove
                            let isOpponentSource = (lastOpMove?.from == pos) && (lastOpMove?.movedPiece.owner != engine.currentTurn) && (engine.board[pos] == nil)
                            
                            TileView(tileType: tileType,
                                     isValidTarget: engine.validMoves.contains(pos),
                                     isDangerous: engine.dangerousMoves.contains(pos),
                                     actionBadgeText: actionBadge,
                                     isGlobalOptimalTarget: engine.optimalAdvice?.to == pos,
                                     isEmergencyTarget: engine.optimalAdvice?.isEmergency == true && engine.optimalAdvice?.to == pos,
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
            .background(Color(red: 0.92, green: 0.88, blue: 0.78))
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Color(red: 0.45, green: 0.32, blue: 0.18), lineWidth: 3)
            )
            
            // 2. 棋子层（使用稳定 Piece ID 渲染，移动时实现丝滑飞跃/滑动过渡且无尺寸缩放）
            let orderedPieces = engine.board
                .map { (pos: $0.key, piece: $0.value) }
                .sorted { $0.piece.id.uuidString < $1.piece.id.uuidString }
            ForEach(orderedPieces, id: \.piece.id) { item in
                let pos = item.pos
                let piece = item.piece
                let isPlayerPiece = (piece.owner == .blue || !engine.isVsAI)
                let isOptimalSourcePiece = isPlayerPiece && (engine.currentTurn == piece.owner) && (engine.optimalAdvice?.from == pos)
                let isOpponentTarget = (engine.lastOpponentMove?.to == pos) && (piece.owner == engine.lastOpponentMove?.movedPiece.owner) && (piece.owner != engine.currentTurn)
                
                PieceBadgeView(piece: piece,
                               isSelected: engine.selectedPos == pos,
                               isOptimalSourcePiece: isOptimalSourcePiece,
                               isEmergencyPiece: isOptimalSourcePiece && (engine.optimalAdvice?.isEmergency == true),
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
        }
        .frame(width: boardW, height: boardH)
        .onAppear {
            withAnimation(Animation.easeInOut(duration: 0.75).repeatForever(autoreverses: true)) {
                isPulsing = true
            }
        }
    }
}

// 单个格子
struct TileView: View {
    let tileType: TileType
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
                .border(Color(red: 0.75, green: 0.65, blue: 0.5).opacity(0.4), width: 0.5)
            
            switch tileType {
            case .river:
                Text("🌊").font(.system(size: 15)).opacity(0.7)
            case .trap(let owner):
                VStack(spacing: -2) {
                    Text("⚠️").font(.system(size: 10))
                    Text(owner == .red ? JungleLanguageManager.shared.redTrapLabel : JungleLanguageManager.shared.blueTrapLabel)
                        .font(.system(size: 7, weight: .bold))
                        .foregroundColor(owner.color.opacity(0.8))
                        .minimumScaleFactor(0.7)
                        .lineLimit(1)
                }
            case .den(let owner):
                VStack(spacing: -2) {
                    Text("🏰").font(.system(size: 12))
                    Text(owner == .red ? JungleLanguageManager.shared.redDenLabel : JungleLanguageManager.shared.blueDenLabel)
                        .font(.system(size: 7, weight: .bold))
                        .foregroundColor(owner.color)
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
            // 👑 2. 金色最优推荐或行动标牌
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
            // 🔴 3. 红色危险格子
            else if isValidTarget && isDangerous {
                Text("⚠️")
                    .font(.system(size: 10, weight: .black))
                    .foregroundColor(.white)
                    .padding(.horizontal, 3)
                    .padding(.vertical, 2)
                    .background(Color.red.opacity(0.85))
                    .cornerRadius(4)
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
    
    var tileBackgroundColor: Color {
        if isOpponentSource {
            return Color(red: 1.0, green: 0.94, blue: 0.94)
        }
        switch tileType {
        case .river: return Color(red: 0.65, green: 0.85, blue: 0.95)
        case .trap: return Color(red: 0.98, green: 0.92, blue: 0.8)
        case .den: return Color(red: 0.95, green: 0.85, blue: 0.85)
        case .land: return Color(red: 0.93, green: 0.89, blue: 0.80)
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
                    .stroke((piece.owner == .red ? Color(red: 1.0, green: 0.1, blue: 0.25) : piece.owner.color).opacity(isPulsing ? 0.95 : 0.35), lineWidth: 3.5)
            }
            
            // 2. 选中金圈高亮（静态清晰外圈，不缩放，防抖防跳）
            if isSelected {
                Circle()
                    .stroke(Color.yellow, lineWidth: 3.5)
                    .shadow(color: .orange.opacity(0.8), radius: 3)
            }
            
            // 3. 棋子圆盘底色
            Circle()
                .fill(isFrozen ? Color(red: 0.88, green: 0.96, blue: 1.0) :
                      (isEmergencyPiece ? Color(red: 1.0, green: 0.85, blue: 0.85) :
                      (isOpponentTarget ? (piece.owner == .red ? Color(red: 1.0, green: 0.93, blue: 0.93) : Color(red: 0.93, green: 0.95, blue: 1.0)) :
                      (isOptimalSourcePiece ? Color(red: 0.9, green: 0.98, blue: 0.9) : Color.white))))
                .shadow(color: isOpponentTarget ? (piece.owner == .red ? Color.red.opacity(0.4) : Color.blue.opacity(0.4)) : (isOptimalSourcePiece ? Color.green.opacity(0.35) : Color.black.opacity(0.2)),
                        radius: isSelected ? 4 : 2,
                        x: 0,
                        y: isSelected ? 2 : 1)
            
            // 4. 棋子边缘描边
            Circle()
                .stroke(isFrozen ? Color.cyan :
                        (isSelected ? Color.orange :
                        (isEmergencyPiece ? Color.red :
                        (isOpponentTarget ? (piece.owner == .red ? Color(red: 1.0, green: 0.1, blue: 0.25) : piece.owner.color) :
                        (isOptimalSourcePiece ? Color.green : piece.owner.color)))),
                        lineWidth: isFrozen ? 3.5 : (isSelected ? 3.5 : (isEmergencyPiece ? 3.5 : 3)))
            
            // 5. 动物图标与名称（相对应语言居中，清晰饱满）
            VStack(spacing: -1) {
                Text(piece.type.emoji).font(.system(size: 18))
                Text(lang.animalPieceName(piece.type))
                    .font(.system(size: 10.5, weight: .black))
                    .foregroundColor(isOpponentTarget ? (piece.owner == .red ? Color(red: 0.9, green: 0.1, blue: 0.2) : piece.owner.color) : (isOptimalSourcePiece ? Color(red: 0.05, green: 0.55, blue: 0.15) : piece.owner.color))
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

// 胜利祝贺弹窗
struct VictoryOverlay: View {
    @ObservedObject private var lang = JungleLanguageManager.shared
    let winner: Player
    let onRestart: () -> Void
    
    var body: some View {
        ZStack {
            Color.black.opacity(0.5).ignoresSafeArea()
            
            VStack(spacing: 16) {
                Text(lang.victoryTitle)
                    .font(.system(size: 23, weight: .black, design: .rounded))
                    .foregroundColor(.orange)
                
                Text("👑 \(lang.playerName(winner))")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(winner.color)
                
                Button(action: onRestart) {
                    Text(lang.playAgainBtn)
                        .font(.system(size: 17, weight: .bold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 32)
                        .padding(.vertical, 12)
                        .background(winner.color)
                        .cornerRadius(22)
                        .shadow(radius: 6)
                }
            }
            .padding(26)
            .background(Color.white)
            .cornerRadius(24)
            .shadow(radius: 12)
            .padding(.horizontal, 32)
        }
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
                        Text("• \(lang.shieldSkillText(1))")
                        Text("• \(lang.frenzySkillText(1))")
                        Text("• \(lang.freezeSkillText(1))")
                    }
                    Divider()
                    VStack(spacing: 4) {
                        Text(lang.appTitle)
                            .font(.system(size: 13, weight: .bold))
                            .foregroundColor(.primary)
                        let appVersion = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.4"
                        let buildNumber = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "1"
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
