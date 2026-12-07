import Foundation

nonisolated enum GamePlayMode: String, Sendable {
    case battle
    case learning
}

nonisolated enum GameScreen: String, Sendable {
    case playHub
    case battle
    case learning
}

nonisolated enum BattleTier: Sendable {
    case bronze    // Lv.1 - Lv.7
    case silver    // Lv.8 - Lv.15
    case gold      // Lv.16 - Lv.23
    case emerald   // Lv.24 - Lv.30
    case diamond   // Lv.31 - Lv.35
    case king      // Lv.36 - Lv.38
}

nonisolated struct LevelSearchConfig: Sendable {
    let level: Int
    let aiRating: Int
    let maxDepth: Int
    let minDepth: Int
    let qDepth: Int
    let budgetMs: Int
    let scoreWindow: Int
    let blunderPercent: Int
    let contempt: Int
    let aiSkillChance: Int
    let allowSkillUsage: Bool

    var scoreGap: Int { aiRating - JungleLevelSystem.playerBaseRating }
}

nonisolated enum JungleLevelSystem {
    static let minLevel = 1
    static let maxLevel = 38
    static let initialFreeHintBulbs = 8
    static let playerBaseRating = 1200

    private static let levelRatings: [Int] = [
        // BRONZE 1..7
        500, 560, 620, 690, 760, 830, 900,
        // SILVER 8..15
        970, 1040, 1110, 1180, 1250, 1320, 1390, 1460,
        // GOLD 16..23
        1540, 1620, 1700, 1780, 1860, 1940, 2020, 2100,
        // EMERALD 24..30
        2190, 2280, 2370, 2460, 2550, 2640, 2730,
        // DIAMOND 31..35
        2830, 2930, 3030, 3130, 3230,
        // KING 36..38
        3350, 3470, 3600
    ]

    static func clampLevel(_ level: Int) -> Int {
        return max(minLevel, min(maxLevel, level))
    }

    static func tier(for level: Int) -> BattleTier {
        switch clampLevel(level) {
        case 1...7: return .bronze
        case 8...15: return .silver
        case 16...23: return .gold
        case 24...30: return .emerald
        case 31...35: return .diamond
        default: return .king
        }
    }

    static func config(for level: Int) -> LevelSearchConfig {
        let lv = clampLevel(level)
        let rating = levelRatings[lv - 1]
        switch lv {
        case 1...4:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 1, minDepth: 1, qDepth: 0,
                budgetMs: 50 + (lv - 1) * 10, scoreWindow: 4200 - (lv - 1) * 550,
                blunderPercent: 55 - (lv - 1) * 7,
                contempt: 0, aiSkillChance: 0, allowSkillUsage: false
            )
        case 5...7:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 2, minDepth: 1, qDepth: 1,
                budgetMs: 90 + (lv - 5) * 18, scoreWindow: 1950 - (lv - 5) * 350,
                blunderPercent: 26 - (lv - 5) * 6,
                contempt: 0, aiSkillChance: 0, allowSkillUsage: false
            )
        case 8...10:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 2, minDepth: 2, qDepth: 2,
                budgetMs: 140 + (lv - 8) * 25, scoreWindow: 950 - (lv - 8) * 200,
                blunderPercent: 8 - (lv - 8) * 3,
                contempt: 15 + (lv - 8) * 10, aiSkillChance: 15 + (lv - 8) * 6, allowSkillUsage: true
            )
        case 11...15:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 3, minDepth: 2, qDepth: lv <= 13 ? 2 : 3,
                budgetMs: 210 + (lv - 11) * 30, scoreWindow: 400 - (lv - 11) * 70,
                blunderPercent: 0,
                contempt: 35 + (lv - 11) * 15, aiSkillChance: 34 + (lv - 11) * 6,
                allowSkillUsage: true
            )
        case 16...22:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 4, minDepth: lv <= 19 ? 2 : 3, qDepth: 3,
                budgetMs: 360 + (lv - 16) * 45, scoreWindow: lv <= 18 ? 80 - (lv - 16) * 25 : 0,
                blunderPercent: 0,
                contempt: 110 + (lv - 16) * 15, aiSkillChance: 64 + (lv - 16) * 3,
                allowSkillUsage: true
            )
        case 23...29:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 5, minDepth: 3, qDepth: lv <= 25 ? 3 : 4,
                budgetMs: 660 + (lv - 23) * 65, scoreWindow: 0,
                blunderPercent: 0,
                contempt: 215 + (lv - 23) * 12, aiSkillChance: 84 + (lv - 23) * 2,
                allowSkillUsage: true
            )
        case 30...34:
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: 6, minDepth: 4, qDepth: 4,
                budgetMs: 1100 + (lv - 30) * 100, scoreWindow: 0,
                blunderPercent: 0,
                contempt: 295 + (lv - 30) * 10, aiSkillChance: min(99, 95 + (lv - 30)),
                allowSkillUsage: true
            )
        default: // 35...38 终极兽王阶
            let md = (lv == 38) ? 9 : ((lv == 37) ? 8 : 7)
            return LevelSearchConfig(
                level: lv, aiRating: rating, maxDepth: md, minDepth: lv >= 37 ? 5 : 4, qDepth: 5,
                budgetMs: 1520 + (lv - 35) * 160, scoreWindow: 0,
                blunderPercent: 0,
                contempt: 340 + (lv - 35) * 15, aiSkillChance: 100,
                allowSkillUsage: true
            )
        }
    }

    static var allConfigs: [LevelSearchConfig] {
        (minLevel...maxLevel).map { config(for: $0) }
    }
}

final class JungleProgressStore {
    private let defaults: UserDefaults?
    private var memMaxUnlockedLevel: Int = JungleLevelSystem.minLevel
    private var memSelectedLevel: Int = JungleLevelSystem.minLevel
    private var memClearedLevelCount: Int = 0
    private var memFreeHintBulbs: Int = JungleLevelSystem.initialFreeHintBulbs
    private var memBattleWins: Int = 0

    private static let keyMaxUnlocked = "jungle_v2_max_unlocked_level"
    private static let keySelectedLevel = "jungle_v2_selected_level"
    private static let keyClearedCount = "jungle_v2_cleared_level_count"
    private static let keyFreeBulbs = "jungle_v2_free_hint_bulbs"
    private static let keyBattleWins = "jungle_v2_battle_wins"

    init(defaults: UserDefaults? = UserDefaults.standard) {
        self.defaults = defaults
        if let d = defaults {
            if d.object(forKey: Self.keyFreeBulbs) == nil {
                d.set(JungleLevelSystem.initialFreeHintBulbs, forKey: Self.keyFreeBulbs)
            }
            if d.object(forKey: Self.keyMaxUnlocked) == nil {
                d.set(JungleLevelSystem.minLevel, forKey: Self.keyMaxUnlocked)
            }
        }
    }

    var maxUnlockedLevel: Int {
        get {
            let raw = defaults?.object(forKey: Self.keyMaxUnlocked) as? Int ?? memMaxUnlockedLevel
            return max(JungleLevelSystem.minLevel, min(JungleLevelSystem.maxLevel, raw))
        }
        set {
            let clamped = max(JungleLevelSystem.minLevel, min(JungleLevelSystem.maxLevel, newValue))
            memMaxUnlockedLevel = clamped
            defaults?.set(clamped, forKey: Self.keyMaxUnlocked)
        }
    }

    var selectedLevel: Int {
        get {
            let raw = defaults?.object(forKey: Self.keySelectedLevel) as? Int ?? maxUnlockedLevel
            return max(JungleLevelSystem.minLevel, min(maxUnlockedLevel, raw))
        }
        set {
            let clamped = max(JungleLevelSystem.minLevel, min(maxUnlockedLevel, newValue))
            memSelectedLevel = clamped
            defaults?.set(clamped, forKey: Self.keySelectedLevel)
        }
    }

    var clearedLevelCount: Int {
        get {
            let raw = defaults?.object(forKey: Self.keyClearedCount) as? Int ?? memClearedLevelCount
            return max(0, min(JungleLevelSystem.maxLevel, raw))
        }
        set {
            let clamped = max(0, min(JungleLevelSystem.maxLevel, newValue))
            memClearedLevelCount = clamped
            defaults?.set(clamped, forKey: Self.keyClearedCount)
        }
    }

    var freeHintBulbs: Int {
        get {
            let raw = defaults?.object(forKey: Self.keyFreeBulbs) as? Int ?? memFreeHintBulbs
            return max(0, min(JungleLevelSystem.initialFreeHintBulbs, raw))
        }
        set {
            let clamped = max(0, min(JungleLevelSystem.initialFreeHintBulbs, newValue))
            memFreeHintBulbs = clamped
            defaults?.set(clamped, forKey: Self.keyFreeBulbs)
        }
    }

    var battleWins: Int {
        get {
            let raw = defaults?.object(forKey: Self.keyBattleWins) as? Int ?? memBattleWins
            return max(0, raw)
        }
        set {
            let safe = max(0, newValue)
            memBattleWins = safe
            defaults?.set(safe, forKey: Self.keyBattleWins)
        }
    }

    func resetAllForTesting() {
        memMaxUnlockedLevel = JungleLevelSystem.minLevel
        memSelectedLevel = JungleLevelSystem.minLevel
        memClearedLevelCount = 0
        memFreeHintBulbs = JungleLevelSystem.initialFreeHintBulbs
        memBattleWins = 0
        defaults?.set(JungleLevelSystem.minLevel, forKey: Self.keyMaxUnlocked)
        defaults?.set(JungleLevelSystem.minLevel, forKey: Self.keySelectedLevel)
        defaults?.set(0, forKey: Self.keyClearedCount)
        defaults?.set(JungleLevelSystem.initialFreeHintBulbs, forKey: Self.keyFreeBulbs)
        defaults?.set(0, forKey: Self.keyBattleWins)
    }
}
