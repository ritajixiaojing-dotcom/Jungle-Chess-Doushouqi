package com.ritastudio.junglechess.engine

import android.content.Context
import android.content.SharedPreferences
import com.ritastudio.junglechess.model.JungleBoardTheme

/**
 * 38 关渐进式搜索与 AI 参数配置
 *
 * 每个等级不仅拥有独立段位称号，更直接驱动 FastSearchEngine 的真实搜索深度、
 * 思考预算、静止搜索深度、容错噪声带宽（用于模拟初学者失误）及智能技能释放概率。
 */
data class LevelSearchConfig(
    val level: Int,
    val aiRating: Int,
    val maxDepth: Int,
    val minDepth: Int,
    val qDepth: Int,
    val budgetMs: Long,
    val scoreWindow: Int,
    val blunderPercent: Int,
    val contempt: Int,
    val aiSkillChance: Int, // 0..100 触发技能门槛概率
    val allowSkillUsage: Boolean
) {
    val scoreGap: Int
        get() = aiRating - JungleLevelSystem.PLAYER_BASE_RATING
}

enum class BattleTier {
    BRONZE,     // Lv.1 - Lv.7
    SILVER,     // Lv.8 - Lv.15
    GOLD,       // Lv.16 - Lv.23
    EMERALD,    // Lv.24 - Lv.30
    DIAMOND,    // Lv.31 - Lv.35
    KING        // Lv.36 - Lv.38
}

object JungleLevelSystem {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 38
    const val INITIAL_FREE_HINT_BULBS = 8
    const val MAX_HINT_BULBS_CAP = 99
    const val BULB_REDEEM_COST = 6
    const val SINGLE_SKILL_REDEEM_COST = 15
    const val SKILL_PACK_REDEEM_COST = 15
    const val MAX_SKILL_STOCK_CAP = 99
    const val PLAYER_BASE_RATING = 1200

    fun baseCaptureReward(attackerRank: Int, capturedRank: Int): Pair<Int, Boolean> {
        if (attackerRank == 1 && capturedRank == 8) return 5 to true // 鼠吃象暴击
        if (capturedRank >= 8) return 3 to false
        if (capturedRank >= 5) return 2 to false
        return 1 to false
    }

    fun streakMultiplierNumerator(streak: Int): Int = when {
        streak >= 3 -> 4 // x2.0
        streak == 2 -> 3 // x1.5
        else -> 2        // x1.0
    }

    fun applyStreakMultiplier(baseCoins: Int, streak: Int): Int {
        if (baseCoins <= 0) return 0
        val num = streakMultiplierNumerator(streak)
        return ((baseCoins * num + 1) / 2).coerceAtLeast(baseCoins)
    }

    fun victoryChestReward(level: Int, winStreak: Int): Int {
        val lv = clampLevel(level)
        val baseChest = 5 + (lv - 1) / 3
        return applyStreakMultiplier(baseChest, winStreak)
    }

    fun wealthTierIndex(lifetimeCoins: Int): Int = when {
        lifetimeCoins >= 300 -> 4
        lifetimeCoins >= 150 -> 3
        lifetimeCoins >= 60 -> 2
        lifetimeCoins >= 20 -> 1
        else -> 0
    }

    private val LEVEL_RATINGS = intArrayOf(
        // BRONZE Lv.1..7 (弱于我方基准 1200，方便新手渐进通关)
        500, 560, 620, 690, 760, 830, 900,
        // SILVER Lv.8..15 (从弱渐追平基准 1200)
        970, 1040, 1110, 1180, 1250, 1320, 1390, 1460,
        // GOLD Lv.16..23
        1540, 1620, 1700, 1780, 1860, 1940, 2020, 2100,
        // EMERALD Lv.24..30
        2190, 2280, 2370, 2460, 2550, 2640, 2730,
        // DIAMOND Lv.31..35
        2830, 2930, 3030, 3130, 3230,
        // KING Lv.36..38
        3350, 3470, 3600
    )

    fun clampLevel(level: Int): Int = level.coerceIn(MIN_LEVEL, MAX_LEVEL)

    fun tierFor(level: Int): BattleTier {
        return when (clampLevel(level)) {
            in 1..7 -> BattleTier.BRONZE
            in 8..15 -> BattleTier.SILVER
            in 16..23 -> BattleTier.GOLD
            in 24..30 -> BattleTier.EMERALD
            in 31..35 -> BattleTier.DIAMOND
            else -> BattleTier.KING
        }
    }

    /**
     * 为 Lv.1 .. Lv.38 构建严格按「弱 → 强」递增的搜索实力配置与战力分差。
     * Lv.1..7: 战力 500..900 (分差 -700..-300)，浅层 + 无静搜 + 适度让步，易上手通关；
     * Lv.8..15: 战力 970..1460 (分差 -230..+260)，逐步接近并小幅超越基准；
     * Lv.38: 战力 3600 (分差 +2400)，满深度 9-Ply + QSearch 5 + 0 噪声 + 满技能。
     */
    fun configFor(level: Int): LevelSearchConfig {
        val lv = clampLevel(level)
        val rating = LEVEL_RATINGS[lv - 1]
        return when {
            lv <= 4 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 1,
                minDepth = 1,
                qDepth = 0,
                budgetMs = 50L + (lv - 1) * 10L,
                scoreWindow = 4200 - (lv - 1) * 550, // 4200 -> 2550
                blunderPercent = 55 - (lv - 1) * 7,  // 55% -> 34%
                contempt = 0,
                aiSkillChance = 0,
                allowSkillUsage = false
            )
            lv <= 7 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 2,
                minDepth = 1,
                qDepth = 1,
                budgetMs = 90L + (lv - 5) * 18L,
                scoreWindow = 1950 - (lv - 5) * 350, // 1950 -> 1250
                blunderPercent = 26 - (lv - 5) * 6,  // 26% -> 14%
                contempt = 0,
                aiSkillChance = 0,
                allowSkillUsage = false
            )
            lv <= 10 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 2,
                minDepth = 2,
                qDepth = 2,
                budgetMs = 140L + (lv - 8) * 25L,
                scoreWindow = 950 - (lv - 8) * 200,  // 950 -> 550
                blunderPercent = 8 - (lv - 8) * 3,   // 8% -> 2%
                contempt = 15 + (lv - 8) * 10,
                aiSkillChance = 15 + (lv - 8) * 6,
                allowSkillUsage = true
            )
            lv <= 15 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 3,
                minDepth = 2,
                qDepth = if (lv <= 13) 2 else 3,
                budgetMs = 210L + (lv - 11) * 30L,
                scoreWindow = 400 - (lv - 11) * 70,  // 400 -> 120
                blunderPercent = 0,
                contempt = 35 + (lv - 11) * 15,
                aiSkillChance = 34 + (lv - 11) * 6,
                allowSkillUsage = true
            )
            lv <= 22 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 4,
                minDepth = if (lv <= 19) 2 else 3,
                qDepth = 3,
                budgetMs = 360L + (lv - 16) * 45L,
                scoreWindow = if (lv <= 18) 80 - (lv - 16) * 25 else 0,
                blunderPercent = 0,
                contempt = 110 + (lv - 16) * 15,
                aiSkillChance = 64 + (lv - 16) * 3,
                allowSkillUsage = true
            )
            lv <= 29 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 5,
                minDepth = 3,
                qDepth = if (lv <= 25) 3 else 4,
                budgetMs = 660L + (lv - 23) * 65L,
                scoreWindow = 0,
                blunderPercent = 0,
                contempt = 215 + (lv - 23) * 12,
                aiSkillChance = 84 + (lv - 23) * 2,
                allowSkillUsage = true
            )
            lv <= 34 -> LevelSearchConfig(
                level = lv,
                aiRating = rating,
                maxDepth = 6,
                minDepth = 4,
                qDepth = 4,
                budgetMs = 1100L + (lv - 30) * 100L,
                scoreWindow = 0,
                blunderPercent = 0,
                contempt = 295 + (lv - 30) * 10,
                aiSkillChance = (95 + (lv - 30)).coerceAtMost(99),
                allowSkillUsage = true
            )
            else -> LevelSearchConfig( // Lv.35 - Lv.38 王座兽神级别
                level = lv,
                aiRating = rating,
                maxDepth = when (lv) {
                    35, 36 -> 7
                    37 -> 8
                    else -> 9
                },
                minDepth = if (lv >= 37) 5 else 4,
                qDepth = 5,
                budgetMs = 1520L + (lv - 35) * 160L, // Lv.38 -> 2000ms
                scoreWindow = 0,
                blunderPercent = 0,
                contempt = 340 + (lv - 35) * 15,
                aiSkillChance = 100,
                allowSkillUsage = true
            )
        }
    }

    val allConfigs: List<LevelSearchConfig> by lazy {
        (MIN_LEVEL..MAX_LEVEL).map { configFor(it) }
    }
}

/**
 * 闯关进度与免费提示灯泡本地持久化仓储。
 * 支持在无 Android Context 的 JVM 单元测试中无缝退化为内存存储。
 */
class JungleProgressStore(context: Context? = null) {
    private val prefs: SharedPreferences? = try {
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }

    private var memMaxUnlockedLevel: Int = JungleLevelSystem.MIN_LEVEL
    private var memSelectedLevel: Int = JungleLevelSystem.MIN_LEVEL
    private var memClearedLevelCount: Int = 0
    private var memFreeHintBulbs: Int = JungleLevelSystem.INITIAL_FREE_HINT_BULBS
    private var memBattleWins: Int = 0
    private var memTotalCoins: Int = 0
    private var memLifetimeCoins: Int = 0
    private var memBattleWinStreak: Int = 0
    private var memActiveBoardTheme: JungleBoardTheme = JungleBoardTheme.EMERALD_FOREST
    private var memUnlockedThemes: Set<JungleBoardTheme> = setOf(JungleBoardTheme.EMERALD_FOREST)
    private var memBattleShieldSkills: Int = 0
    private var memBattleFrenzySkills: Int = 0
    private var memBattleFreezeSkills: Int = 0

    var maxUnlockedLevel: Int
        get() = (prefs?.getInt(KEY_MAX_UNLOCKED_LEVEL, JungleLevelSystem.MIN_LEVEL) ?: memMaxUnlockedLevel)
            .coerceIn(JungleLevelSystem.MIN_LEVEL, JungleLevelSystem.MAX_LEVEL)
        set(value) {
            val clamped = value.coerceIn(JungleLevelSystem.MIN_LEVEL, JungleLevelSystem.MAX_LEVEL)
            memMaxUnlockedLevel = clamped
            prefs?.edit()?.putInt(KEY_MAX_UNLOCKED_LEVEL, clamped)?.apply()
        }

    var selectedLevel: Int
        get() = (prefs?.getInt(KEY_SELECTED_LEVEL, maxUnlockedLevel) ?: memSelectedLevel)
            .coerceIn(JungleLevelSystem.MIN_LEVEL, maxUnlockedLevel)
        set(value) {
            val clamped = value.coerceIn(JungleLevelSystem.MIN_LEVEL, maxUnlockedLevel)
            memSelectedLevel = clamped
            prefs?.edit()?.putInt(KEY_SELECTED_LEVEL, clamped)?.apply()
        }

    var clearedLevelCount: Int
        get() = (prefs?.getInt(KEY_CLEARED_LEVEL_COUNT, 0) ?: memClearedLevelCount)
            .coerceIn(0, JungleLevelSystem.MAX_LEVEL)
        set(value) {
            val clamped = value.coerceIn(0, JungleLevelSystem.MAX_LEVEL)
            memClearedLevelCount = clamped
            prefs?.edit()?.putInt(KEY_CLEARED_LEVEL_COUNT, clamped)?.apply()
        }

    var freeHintBulbs: Int
        get() = (prefs?.getInt(KEY_FREE_HINT_BULBS, JungleLevelSystem.INITIAL_FREE_HINT_BULBS)
            ?: memFreeHintBulbs).coerceIn(0, JungleLevelSystem.MAX_HINT_BULBS_CAP)
        set(value) {
            val clamped = value.coerceIn(0, JungleLevelSystem.MAX_HINT_BULBS_CAP)
            memFreeHintBulbs = clamped
            prefs?.edit()?.putInt(KEY_FREE_HINT_BULBS, clamped)?.apply()
        }

    var battleWins: Int
        get() = (prefs?.getInt(KEY_BATTLE_WINS, 0) ?: memBattleWins).coerceAtLeast(0)
        set(value) {
            val safe = value.coerceAtLeast(0)
            memBattleWins = safe
            prefs?.edit()?.putInt(KEY_BATTLE_WINS, safe)?.apply()
        }

    var totalCoins: Int
        get() = (prefs?.getInt(KEY_TOTAL_COINS, 0) ?: memTotalCoins).coerceAtLeast(0)
        set(value) {
            val safe = value.coerceAtLeast(0)
            memTotalCoins = safe
            prefs?.edit()?.putInt(KEY_TOTAL_COINS, safe)?.apply()
        }

    var lifetimeCoins: Int
        get() = (prefs?.getInt(KEY_LIFETIME_COINS, memLifetimeCoins.coerceAtLeast(totalCoins))
            ?: memLifetimeCoins).coerceAtLeast(totalCoins)
        set(value) {
            val safe = value.coerceAtLeast(totalCoins)
            memLifetimeCoins = safe
            prefs?.edit()?.putInt(KEY_LIFETIME_COINS, safe)?.apply()
        }

    var battleWinStreak: Int
        get() = (prefs?.getInt(KEY_WIN_STREAK, 0) ?: memBattleWinStreak).coerceAtLeast(0)
        set(value) {
            val safe = value.coerceAtLeast(0)
            memBattleWinStreak = safe
            prefs?.edit()?.putInt(KEY_WIN_STREAK, safe)?.apply()
        }

    var activeBoardTheme: JungleBoardTheme
        get() {
            val raw = prefs?.getString(KEY_ACTIVE_THEME, memActiveBoardTheme.storageKey)
            return JungleBoardTheme.fromKey(raw)
        }
        set(value) {
            memActiveBoardTheme = value
            prefs?.edit()?.putString(KEY_ACTIVE_THEME, value.storageKey)?.apply()
        }

    var unlockedBoardThemes: Set<JungleBoardTheme>
        get() {
            val saved = prefs?.getString(KEY_UNLOCKED_THEMES, null)
            val parsed = if (saved != null) {
                saved.split(",").filter { it.isNotBlank() }.map { JungleBoardTheme.fromKey(it) }.toMutableSet()
            } else {
                memUnlockedThemes.toMutableSet()
            }
            parsed.add(JungleBoardTheme.EMERALD_FOREST)
            return parsed
        }
        set(value) {
            val normalized = (value + JungleBoardTheme.EMERALD_FOREST).toSet()
            memUnlockedThemes = normalized
            prefs?.edit()?.putString(KEY_UNLOCKED_THEMES, normalized.joinToString(",") { it.storageKey })?.apply()
        }

    var battleShieldSkills: Int
        get() = (prefs?.getInt(KEY_BATTLE_SHIELD_SKILLS, memBattleShieldSkills) ?: memBattleShieldSkills)
            .coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
        set(value) {
            val clamped = value.coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
            memBattleShieldSkills = clamped
            prefs?.edit()?.putInt(KEY_BATTLE_SHIELD_SKILLS, clamped)?.apply()
        }

    var battleFrenzySkills: Int
        get() = (prefs?.getInt(KEY_BATTLE_FRENZY_SKILLS, memBattleFrenzySkills) ?: memBattleFrenzySkills)
            .coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
        set(value) {
            val clamped = value.coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
            memBattleFrenzySkills = clamped
            prefs?.edit()?.putInt(KEY_BATTLE_FRENZY_SKILLS, clamped)?.apply()
        }

    var battleFreezeSkills: Int
        get() = (prefs?.getInt(KEY_BATTLE_FREEZE_SKILLS, memBattleFreezeSkills) ?: memBattleFreezeSkills)
            .coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
        set(value) {
            val clamped = value.coerceIn(0, JungleLevelSystem.MAX_SKILL_STOCK_CAP)
            memBattleFreezeSkills = clamped
            prefs?.edit()?.putInt(KEY_BATTLE_FREEZE_SKILLS, clamped)?.apply()
        }

    fun resetAllForTesting() {
        memMaxUnlockedLevel = JungleLevelSystem.MIN_LEVEL
        memSelectedLevel = JungleLevelSystem.MIN_LEVEL
        memClearedLevelCount = 0
        memFreeHintBulbs = JungleLevelSystem.INITIAL_FREE_HINT_BULBS
        memBattleWins = 0
        memTotalCoins = 0
        memLifetimeCoins = 0
        memBattleWinStreak = 0
        memActiveBoardTheme = JungleBoardTheme.EMERALD_FOREST
        memUnlockedThemes = setOf(JungleBoardTheme.EMERALD_FOREST)
        memBattleShieldSkills = 0
        memBattleFrenzySkills = 0
        memBattleFreezeSkills = 0
        prefs?.edit()?.clear()?.apply()
    }

    companion object {
        private const val PREFS_NAME = "jungle_chess_battle_progress"
        private const val KEY_MAX_UNLOCKED_LEVEL = "max_unlocked_level"
        private const val KEY_SELECTED_LEVEL = "selected_level"
        private const val KEY_CLEARED_LEVEL_COUNT = "cleared_level_count"
        private const val KEY_FREE_HINT_BULBS = "free_hint_bulbs"
        private const val KEY_BATTLE_WINS = "battle_wins"
        private const val KEY_TOTAL_COINS = "total_coins"
        private const val KEY_LIFETIME_COINS = "lifetime_coins"
        private const val KEY_WIN_STREAK = "battle_win_streak"
        private const val KEY_ACTIVE_THEME = "active_board_theme"
        private const val KEY_UNLOCKED_THEMES = "unlocked_board_themes"
        private const val KEY_BATTLE_SHIELD_SKILLS = "battle_shield_skills"
        private const val KEY_BATTLE_FRENZY_SKILLS = "battle_frenzy_skills"
        private const val KEY_BATTLE_FREEZE_SKILLS = "battle_freeze_skills"
    }
}
