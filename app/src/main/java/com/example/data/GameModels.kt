package com.example.data

import java.text.Normalizer
import java.util.Locale

enum class LevelCategory(val labelEs: String, val emoji: String) {
    TRICK("TRAMPA", "🎭"),
    HIDDEN("OCULTO", "🕵️"),
    LOGIC("LÓGICA", "🧠"),
    MEMORY("MEMORIA", "⚡"),
    WORDS("PALABRAS", "🔤"),
    VISUAL("VISUAL", "👀"),
    BOSS("JEFE", "👑")
}

enum class PuzzleMechanic {
    TEXT_INPUT,
    /** Pick one of 4 options (used sparingly for classic riddles/series). */
    MULTIPLE_CHOICE,
    /** Tap a specific item or covert word inside the prompt. */
    TAP_TARGET,
    /** Find ALL K matching targets in a grid without a single mistake. */
    MULTI_FIND,
    /** Drag a cover away to reveal a hidden target, then tap it. */
    DRAG_REVEAL,
    /** Drag the right object — or a sneaky word/letter token — onto the target zone! */
    DRAG_TO_TARGET,
    /** Hold a button continuously until full. */
    LONG_PRESS,
    /** Tap a sturdy object N times (knock, crack, wake up!). */
    TAP_COUNT,
    /** Memorize a flashing sequence and replay it. */
    MEMORY_FLASH,
    /** Tap items in the requested order. */
    SORT_TAP,
    /** Crack a 3- or 4-digit secret code using deductive clues. */
    CIPHER_CODE,
    /** Select the exact subset of cards whose values sum to the target. */
    SCALE_SUM,
    /** 3x3 coupled switch matrix: toggle lights to turn all ON within move limit. */
    LIGHTS_MATRIX,
    /** Illustrated Brain Test-style interactive scene: drag props, hide off-screen, combine, or drag prompt word! */
    LATERAL_SCENE,
    /** Physical combination workbench: merge two items to craft the solution tool. */
    COMBINE_ITEMS,
    /** Real phone sensor puzzle: shake, flip upside down, or tilt using accelerometer. */
    DEVICE_SENSOR
}

enum class LateralSceneKind {
    EXAM_SWAP,
    CLOUD_SUNFLOWER,
    NIGHT_OWL,
    STEAK_GUARD_DOG,
    CAVE_LIGHT,
    CAMPFIRE_SPARK,
    RIVER_PROMPT_BRIDGE,
    HIDDEN_RED_CAR,
    FRIDGE_FEED_CAT,
    MAGNET_CRACK_KEY,
    SHADE_ICE_CREAM,
    EXTRA_APPLES_HIDE,
    PROMPT_WORD_SCENE
}

enum class SensorPuzzleKind {
    SHAKE_TREE_APPLES,
    SHAKE_PIGGY_COIN,
    SHAKE_WAKE_BEAR,
    SHAKE_MIX_POTION,
    FLIP_BOTTLE_KEY,
    FLIP_SIX_TO_NINE,
    TILT_MARBLE_GOAL
}

enum class MascotMood {
    IDLE,
    HAPPY,
    TEASE,
    THINKING,
    BOSS,
    CHEST
}

data class TapItem(
    val id: String,
    val label: String,
    val emoji: String = "",
    val sizeScale: Float = 1f,
    val isSecret: Boolean = false,
    val rotationDeg: Float = 0f,
    val isMirrored: Boolean = false
)

data class LevelDef(
    val number: Int,
    val category: LevelCategory,
    val mechanic: PuzzleMechanic,
    val prompt: String,
    val subPrompt: String = "",
    /** Hint shown when paying focos via the hint button. */
    val hint: String,
    val strongHint: String = "",
    val explanation: String,
    val acceptedAnswers: List<String> = emptyList(),
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = -1,
    val items: List<TapItem> = emptyList(),
    val targetId: String = "",
    val expectedOrderIds: List<String> = emptyList(),
    val visualBadge: String = "",
    val coverEmoji: String = "☁️",
    val coverLabel: String = "",
    val coverGridCount: Int = 6,
    val decoyTreasures: List<String> = emptyList(),
    val holdDurationMs: Long = 2200L,
    val holdTargetLabel: String = "",
    val holdTargetEmoji: String = "🔒",
    val decoyHoldEmojis: List<String> = emptyList(),
    val secretPromptWord: String = "",
    val gridColumns: Int = 4,
    val memoryFlashMs: Long = 440L,
    val reverseMemory: Boolean = false,
    val maxMemoryReplays: Int = 1,
    // DRAG_TO_TARGET fields
    val dropTargetEmoji: String = "🪟",
    val dropTargetLabel: String = "",
    val solvedEffectEmoji: String = "💥",
    val draggableWordToken: String = "",
    val extraWordTokens: List<String> = emptyList(),
    // TAP_COUNT fields
    val requiredTapCount: Int = 3,
    val exactTapCount: Boolean = false,
    val tapObjectEmoji: String = "🚪",
    val tapObjectLabel: String = "",
    // CIPHER_CODE fields
    val cipherClues: List<Pair<String, String>> = emptyList(),
    val cipherLength: Int = 3,
    // SCALE_SUM fields
    val targetSumValue: Int = 0,
    val scaleValues: Map<String, Int> = emptyMap(),
    // LIGHTS_MATRIX fields
    val lightsInitialMask: Int = 0,
    val lightsGridSize: Int = 3,
    val lightsMaxMoves: Int = 8,
    // MULTI_FIND fields
    val multiFindTargetIds: Set<String> = emptySet(),
    // LATERAL_SCENE, COMBINE_ITEMS & DEVICE_SENSOR fields
    val lateralSceneKind: LateralSceneKind = LateralSceneKind.EXAM_SWAP,
    val sensorKind: SensorPuzzleKind = SensorPuzzleKind.SHAKE_TREE_APPLES,
    val draggablePromptWord: String = "",
    val combinePairIds: Pair<String, String>? = null,
    val combinedResultEmoji: String = "✨",
    val combinedResultLabel: String = "",
    val sceneAccentEmoji: String = "🎯",
    // Sub-prototype signature to ensure continuous dynamic rotation
    val subDynamicTag: String = ""
) {
    val isBoss: Boolean get() = number % 10 == 0
    val isChestMilestone: Boolean get() = number % 25 == 0
    val effectiveDynamicKey: String get() = subDynamicTag.ifBlank { mechanic.name }
}

object GameEconomy {
    const val START_POINTS = 100
    const val QUESTIONS_PER_REWARD = 5
    const val BATCH_WIN_REWARD = 5
    const val HINT_LUPA_COST = 10
    const val VIP_HINT_LUPA_COST = 6
    const val SKIP_COST = 25
    const val VIP_SKIP_COST = 15
    const val VIDEO_AD_REWARD = 25
    const val VIP_VIDEO_AD_REWARD = 50
    const val AD_MILESTONE_INTERVAL = 15
    const val VIP_MONTHLY_USD = 4.20
    const val TOTAL_DISPLAY_LEVELS = 2050

    /** Progressive questions needed for each batch reward as difficulty ramps up. */
    fun questionsPerRewardFor(levelNumber: Int): Int = when {
        levelNumber <= 20 -> 5
        levelNumber <= 50 -> 7
        levelNumber <= 60 -> 9
        else -> 10
    }

    fun hintCostFor(isVip: Boolean): Int = if (isVip) VIP_HINT_LUPA_COST else HINT_LUPA_COST
    fun skipCostFor(isVip: Boolean): Int = if (isVip) VIP_SKIP_COST else SKIP_COST
    fun batchRewardFor(isVip: Boolean): Int = if (isVip) BATCH_WIN_REWARD * 2 else BATCH_WIN_REWARD
    fun videoRewardFor(isVip: Boolean): Int = if (isVip) VIP_VIDEO_AD_REWARD else VIDEO_AD_REWARD

    fun chestRewardFor(levelNumber: Int, isVip: Boolean = false): Int {
        val tier = (levelNumber / 25).coerceAtLeast(1)
        val base = (40 + ((tier - 1) % 3) * 15).coerceAtMost(70)
        return if (isVip) base * 2 else base
    }

    fun streakRewardFor(day: Int, isVip: Boolean = false): Int {
        val base = when {
            day <= 1 -> 5
            day == 2 -> 10
            day == 3 -> 10
            day == 4 -> 15
            day == 5 -> 20
            day == 6 -> 25
            else -> 35
        }
        return if (isVip) base * 2 else base
    }
}

object AnswerMatcher {
    private val leadingArticles = listOf("el ", "la ", "los ", "las ", "un ", "una ", "unos ", "unas ")

    fun normalize(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        val noMarks = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noMarks
            .replace(Regex("[¿?¡!.,;:()\"'“”‘’]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun stripArticle(normalized: String): String {
        for (article in leadingArticles) {
            if (normalized.startsWith(article) && normalized.length > article.length) {
                return normalized.removePrefix(article).trim()
            }
        }
        return normalized
    }

    fun matches(input: String, acceptedAnswers: List<String>): Boolean {
        val userNorm = normalize(input)
        if (userNorm.isEmpty()) return false
        val userNoArt = stripArticle(userNorm)
        return acceptedAnswers.any { accepted ->
            val accNorm = normalize(accepted)
            val accNoArt = stripArticle(accNorm)
            userNorm == accNorm || userNoArt == accNoArt || userNorm == accNoArt || userNoArt == accNorm
        }
    }
}

enum class DailyTaskType {
    SOLVE_ANY,
    SOLVE_FIRST_TRY,
    SOLVE_NO_HINT,
    SOLVE_LOGIC_OR_MEMORY,
    SOLVE_BOSS_OR_VISUAL
}

data class DailyTask(
    val id: String,
    val type: DailyTaskType,
    val title: String,
    val target: Int,
    val progress: Int = 0,
    val reward: Int,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = progress >= target
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val reward: Int
)

object AchievementsCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef("first_win", "Primer Golpe", "Supera tu primer acertijo", "🌱", 5),
        AchievementDef("five_first_try", "Vista de Lince", "5 aciertos al primer intento", "🎯", 10),
        AchievementDef("boss_1", "Cazajefes", "Derrota un Nivel Jefe", "👑", 15),
        AchievementDef("level_10", "En Racha", "Llega al nivel 11", "🚀", 10),
        AchievementDef("level_25", "Cazatesoros", "Llega al nivel 25", "💎", 20),
        AchievementDef("level_50", "Cerebro Pro", "Llega al nivel 50", "🧠", 30),
        AchievementDef("level_100", "Leyenda +1", "Llega al nivel 100", "🏆", 50),
        AchievementDef("no_hints_10", "Sin Pistas", "10 niveles sin usar pista", "🦅", 15),
        AchievementDef("streak_3", "3 Días On", "Racha de 3 días seguidos", "🔥", 15),
        AchievementDef("streak_7", "Imparable", "Racha de 7 días seguidos", "⚡", 35),
        AchievementDef("rich_200", "Ahorrador", "Junta 200 puntos", "💰", 15),
        AchievementDef("chest_1", "Abre Cofres", "Abre tu primer cofre", "🧰", 15)
    )
}

data class GameProgress(
    val highestUnlockedLevel: Int = 1,
    val currentLevel: Int = 1,
    val points: Int = GameEconomy.START_POINTS,
    val muted: Boolean = false,
    val streakDays: Int = 1,
    val lastActiveDate: String = "",
    val lastStreakClaimDate: String = "",
    val dailyTaskDate: String = "",
    val dailyTasks: List<DailyTask> = emptyList(),
    val solvedLevels: Set<Int> = emptySet(),
    val skippedLevels: Set<Int> = emptySet(),
    val claimedChests: Set<Int> = emptySet(),
    val unlockedAchievements: Set<String> = emptySet(),
    val totalFirstTryWins: Int = 0,
    val totalNoHintWins: Int = 0,
    val totalBossWins: Int = 0,
    val softHintsUnlocked: Set<Int> = emptySet(),
    val maxPointsReached: Int = GameEconomy.START_POINTS,
    val batchCount: Int = 0,
    val isVip: Boolean = false,
    val vipCountryCode: String = "",
    val videosWatched: Int = 0,
    val adMilestonesShown: Set<Int> = emptySet()
) {
    val batchProgress: Int get() = batchCount
}

data class RewardSummary(
    val levelNumber: Int,
    val isBoss: Boolean,
    val batchRewardEarned: Int,
    val batchCurrent: Int,
    val batchTarget: Int,
    val alreadySolved: Boolean,
    val explanation: String,
    val newlyUnlockedAchievements: List<AchievementDef> = emptyList(),
    val triggersChestLevel: Int? = null
)
