package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossChallengeKind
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
 * Display-only wording for the current trial. A standard trial is one normal workout
 * scaled to the player's recent training. Substitutions stay allowed.
 */
private const val AMOUNT_SCALE = 100.0

internal fun bossChallengeCopy(
    firstTime: Boolean,
    trial: BossTrial,
): BossChallengeCopy {
    val goal = trial.goal
    val toDefeat =
        when {
            firstTime || (goal == null && trial.kind == BossChallengeKind.WORKOUT) -> "Complete 1 normal workout"
            goal == null -> "Complete 1 normal workout"
            else -> performanceRequirement(goal)
        }
    val challengeType =
        when {
            goal == null -> "Workouts"
            goal.unit.startsWith("distance") -> "Distance"
            goal.unit == "reps" -> "Reps"
            goal.unit == "seconds" -> "Time"
            else -> "Workouts"
        }
    return BossChallengeCopy(toDefeat = toDefeat, challengeType = challengeType)
}

private fun performanceRequirement(goal: BossGoal): String {
    val amount = formatGoalAmount(goal.target)
    return when {
        goal.unit.startsWith("distance") -> {
            val unit = goal.unit.removePrefix("distance").trim().ifBlank { "distance" }
            "Cover about $amount $unit in one workout, or a similar substitute"
        }
        goal.unit == "seconds" ->
            "Complete about $amount seconds of ${goal.name} in one workout, or a similar substitute"
        else -> "Complete about $amount ${goal.name} reps in one workout, or a similar substitute"
    }
}

private fun formatGoalAmount(value: Double): String {
    val rounded = (value * AMOUNT_SCALE).roundToInt() / AMOUNT_SCALE
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
