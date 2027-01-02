package com.ascend.core.domain.dungeon

/** PROPOSED weakness categories. They describe performance qualities, not exercises. */
enum class WeaknessCategory {
    POWER,
    ENDURANCE,
    VELOCITY,
    PRECISION,
    RESILIENCE,
    DISCIPLINE,
    EVOLUTION,
}

enum class WeaknessRank {
    PRIMARY,
    SECONDARY,
    HIDDEN,
}

/** Data tiers. Advanced metrics are interfaces only until a source actually records them. */
enum class PerformanceDataTier {
    BASIC,
    DETAILED,
    ADVANCED,
}

enum class ActivityExperience {
    BEGINNER,
    INTERMEDIATE,
    VETERAN,
}

enum class MeasuredMetric {
    REPS,
    LOAD,
    VOLUME,
    DISTANCE_METERS,
    DURATION_SECONDS,
    PACE_METERS_PER_SECOND,
    SET_COUNT,
}

/** PROPOSED CRITICAL HIT feedback tiers. Damage stays inside the 120% cap. */
enum class CriticalHitTier {
    NONE,
    STANDARD,
    IMPROVED,
    PERSONAL_RECORD,
}

/**
 * PROPOSED combat feedback hierarchy. Only the highest qualifying improvement
 * bonus applies per scoring event. EXECUTION is the defeat announcement.
 */
enum class CombatFeedback {
    HIT,
    CRITICAL_HIT,
    HEAVY_CRITICAL,
    BREAKTHROUGH,
    EXECUTION,
}

enum class MicroProgressionBand {
    MAINTAIN,
    SMALL,
    MEANINGFUL,
    SIGNIFICANT,
    VERIFIED_PR,
}

data class PauseInterval(
    val startedAt: Long,
    val endedAt: Long?,
)

/**
 * PROPOSED boss identity. Weaknesses never bind a boss to one exercise discipline.
 * Every boss stays beatable by any completed normal workout.
 */
data class BossWeaknessProfile(
    val bossIndex: Int,
    val bossName: String,
    val primary: List<WeaknessCategory>,
    val secondary: WeaknessCategory,
    val hidden: WeaknessCategory?,
    val combatEffect: String,
)

data class ActivityPerformanceProfile(
    val exerciseId: String,
    val exerciseName: String,
    val metric: MeasuredMetric,
    val value: Double,
    val performedAt: Long,
    val tier: PerformanceDataTier,
)

data class PersonalBaseline(
    val exerciseId: String,
    val metric: MeasuredMetric,
    val experience: ActivityExperience,
    val provisional: Double?,
    val typical28Day: Double?,
    val trend90Day: Double?,
    val lifetimePr: Double?,
    val comparableSessions: Int,
)

data class WeaknessExploit(
    val category: WeaknessCategory,
    val metric: MeasuredMetric,
    val exerciseName: String,
    val previousValue: Double,
    val currentValue: Double,
    val improvementPercent: Double,
    val band: MicroProgressionBand,
    val combatBonusPercent: Int,
    val displayUnit: String,
)

data class CriticalHitLine(
    val label: String,
    val metric: String,
    val goal: Double,
    val actual: Double,
    val overPercent: Double,
    val unit: String,
)

data class WeaknessRecap(
    val headline: String,
    val exploit: WeaknessExploit?,
    val combatEffect: String,
    val combatPercent: Int,
    val criticalHits: List<CriticalHitLine> = emptyList(),
    val tier: CriticalHitTier = CriticalHitTier.NONE,
    val hitDamage: Int = 0,
    val verifiedPr: Boolean = false,
    val prExerciseId: String? = null,
    val prMetric: MeasuredMetric? = null,
    val recordMarkEarned: Boolean = false,
    val hasRecordMark: Boolean = false,
    val lifetimePrCount: Int = 0,
    val feedback: CombatFeedback = CombatFeedback.HIT,
    val classAffinity: Boolean = false,
    val overkill: Int = 0,
    val weaknessEffect: WeaknessCategory? = null,
    val recordLine: String? = null,
    val weaknessBonusPercent: Int = 0,
)

/** Local reward state for Record Marks, lifetime boss-battle PRs, and PR bonus cooldowns. */
data class BossRewardState(
    val recordMarks: Set<Int> = emptySet(),
    val recordMarkWorkouts: Map<Int, String> = emptyMap(),
    val lifetimePrCount: Int = 0,
    val lastPrBonusAt: Map<String, Long> = emptyMap(),
    val countedPrWorkoutIds: Set<String> = emptySet(),
)

data class WeaknessEvalContext(
    val classId: String? = null,
    val trial: BossTrial? = null,
    val rewards: BossRewardState = BossRewardState(),
)

/**
 * PROPOSED balancing constants. These are game numbers, not measured training standards.
 * Critical bonuses stay small: no more than 15% from a verified personal record.
 */
object AdaptiveWeaknessBalance {
    const val STANDARD_PERCENT = 100
    const val WEAKNESS_CAP_PERCENT = 15
    const val CLASS_AFFINITY_PERCENT = 5
    const val HARD_CAP_PERCENT = 120

    const val BONUS_MAINTAIN = 0
    const val BONUS_SMALL = 3
    const val BONUS_MEANINGFUL = 5
    const val BONUS_SIGNIFICANT = 10
    const val BONUS_VERIFIED_PR = 15

    const val PROVISIONAL_SESSIONS = 3
    const val WINDOW_28_DAYS_MS = 2_419_200_000L
    const val WINDOW_90_DAYS_MS = 7_776_000_000L

    const val BEGINNER_MAX_SESSIONS = 7
    const val INTERMEDIATE_MAX_SESSIONS = 23

    const val NOISE_BEGINNER = 0.05
    const val NOISE_INTERMEDIATE = 0.03
    const val NOISE_VETERAN = 0.02
    const val NOISE_DISTANCE_EXTRA = 0.03

    const val SMALL_BELOW = 0.05
    const val MEANINGFUL_BELOW = 0.10

    /** PROPOSED: one PR combat bonus per exercise and metric in this window. */
    const val PR_COOLDOWN_MS = 7 * 86_400_000L

    const val FEEDBACK_HIT = "HIT"
    const val FEEDBACK_CRITICAL_HIT = "CRITICAL HIT"
    const val FEEDBACK_HEAVY_CRITICAL = "HEAVY CRITICAL"
    const val FEEDBACK_BREAKTHROUGH = "BREAKTHROUGH"
    const val FEEDBACK_EXECUTION = "EXECUTION"
    const val FEEDBACK_PERSONAL_RECORD = "PERSONAL RECORD"
    const val CLASS_AFFINITY = "ClassAffinity"
    const val CRITICAL_DAMAGE_PR = "+15% CRITICAL DAMAGE"
    const val RECORD_MARK_EARNED = "◆ RECORD MARK EARNED"
    const val BASE_DAMAGE_ZERO = "+0%"
    const val CLASS_RESONANCE_DISPLAY = "CLASS RESONANCE"
    const val CAPPED_AT_HARD_CAP = "CAPPED AT 120%"

    /** PROPOSED overkill presentation thresholds. They never change loot, XP, or requirements. */
    const val OVERKILL_STRONG = 100
    const val OVERKILL_FINISHER = 150
    const val BREAKTHROUGH_SLOW_MS = 280L
    const val BREAKTHROUGH_FLASH_MS = 160L
    const val FEEDBACK_HOLD_MS = 1400L

    const val HEADLINE_CRITICAL_HIT = FEEDBACK_CRITICAL_HIT
    const val HEADLINE_PERSONAL_RECORD = FEEDBACK_BREAKTHROUGH
    const val HEADLINE_TRIAL_COMPLETE = FEEDBACK_HIT
}
