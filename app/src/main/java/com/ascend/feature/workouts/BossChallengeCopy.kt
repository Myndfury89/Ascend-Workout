package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossTrial
import com.ascend.core.domain.dungeon.BossWeaknessCatalog

internal const val BOSS_BATTLE_HEADER = "BOSS BATTLE"
internal const val BOSS_TYPE_LABEL = "Stoneborne"
internal const val BOSS_PANEL_TO_DEFEAT = "To defeat"
internal const val BOSS_PANEL_CHALLENGE = "Weaknesses"
internal const val BOSS_CRITICAL_HIT = "CRITICAL HIT"
internal const val BOSS_PR_CRITICAL_HIT = "PERSONAL RECORD — CRITICAL HIT"
internal const val BOSS_IMPROVED_HIT = "Improved"
internal const val BOSS_RECORD_MARK = "Record Mark"
internal const val BOSS_RECORD_MARK_EARNED = "Record Mark earned"
internal const val BOSS_PR_FLAVOR = "Beat your best to land a Personal Record Critical"
internal const val BOSS_PANEL_LEVEL = "Your level"
internal const val BOSS_PANEL_TYPE = "Boss type"

internal data class BossChallengeCopy(
    val toDefeat: String,
    val challengeType: String,
)

/**
 * Display-only wording for the current trial. A standard trial is one normal workout.
 * The second panel shows the boss's proposed weaknesses, not a required exercise.
 */
internal fun bossChallengeCopy(
    trial: BossTrial,
    bossIndex: Int = trial.bossIndex,
): BossChallengeCopy {
    val goal = trial.goal
    val toDefeat =
        if (goal == null) {
            "Complete 1 normal workout"
        } else {
            "Meet your usual ${formatGoal(goal.target)} ${goal.unit} of ${goal.name}"
        }
    val challengeType = BossWeaknessCatalog.panelText(bossIndex)
    return BossChallengeCopy(toDefeat = toDefeat, challengeType = challengeType)
}

private const val GOAL_TENTHS = 10.0
private const val GOAL_WHOLE = 1.0

private fun formatGoal(value: Double): String {
    val rounded = (value * GOAL_TENTHS).toInt() / GOAL_TENTHS
    return if (rounded % GOAL_WHOLE == 0.0) rounded.toInt().toString() else rounded.toString()
}
