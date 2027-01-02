package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial
import kotlin.math.roundToInt

internal const val BOSS_BATTLE_HEADER = "BOSS BATTLE"
internal const val BOSS_TYPE_LABEL = "Stoneborne"
internal const val BOSS_PANEL_TO_DEFEAT = "To defeat"
internal const val BOSS_PANEL_CHALLENGE = "Challenge type"
internal const val BOSS_PANEL_LEVEL = "Your level"
internal const val BOSS_PANEL_TYPE = "Boss type"

internal data class BossChallengeCopy(
    val toDefeat: String,
    val challengeType: String,
)

/**
 * Display-only wording for the current trial. Uses the existing starter, day count,
 * and optional performance goal. Does not change scoring.
 */
private const val AMOUNT_SCALE = 100.0

internal fun bossChallengeCopy(
    firstTime: Boolean,
    trial: BossTrial,
): BossChallengeCopy {
    val goal = trial.goal
    val days = trial.days.coerceAtLeast(1)
    val toDefeat =
        when {
            firstTime || (goal == null && days == 1) -> "Complete 1 workout"
            goal == null -> "Log workouts on $days days"
            days <= 1 -> performanceRequirement(goal)
            else -> "${performanceRequirement(goal)}, and log workouts on $days days"
        }
    val challengeType =
        when {
            goal == null && (firstTime || days == 1) -> "Workouts"
            goal == null -> "Consistency"
            goal.unit.startsWith("distance") -> "Distance"
            goal.unit == "reps" -> "Reps"
            else -> "Workouts"
        }
    return BossChallengeCopy(toDefeat = toDefeat, challengeType = challengeType)
}

private fun performanceRequirement(goal: BossGoal): String {
    val amount = formatGoalAmount(goal.target)
    return when {
        goal.unit.startsWith("distance") -> {
            val unit = goal.unit.removePrefix("distance").trim().ifBlank { "distance" }
            "Cover $amount $unit of ${goal.name} in one session"
        }
        goal.unit == "seconds" -> "Complete $amount seconds of ${goal.name} in one session"
        else -> "Reach $amount ${goal.name} reps in one session"
    }
}

private fun formatGoalAmount(value: Double): String {
    val rounded = (value * AMOUNT_SCALE).roundToInt() / AMOUNT_SCALE
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
