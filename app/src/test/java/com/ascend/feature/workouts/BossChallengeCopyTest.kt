package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossChallengeKind
import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial
import org.junit.Assert.assertEquals
import org.junit.Test

class BossChallengeCopyTest {
    @Test
    fun starterTrialAsksForOneWorkout() {
        val copy = bossChallengeCopy(firstTime = true, trial = BossTrial(1L, 1, null, "UTC"))
        assertEquals("Complete 1 normal workout", copy.toDefeat)
        assertEquals("Workouts", copy.challengeType)
    }

    @Test
    fun workoutTrialUsesPlainWording() {
        val copy = bossChallengeCopy(firstTime = false, trial = BossTrial(1L, 1, null, "UTC"))
        assertEquals("Complete 1 normal workout", copy.toDefeat)
        assertEquals("Workouts", copy.challengeType)
    }

    @Test
    fun repGoalUsesTheExistingTarget() {
        val goal = BossGoal("push", "Push-ups", "reps", 20.0, 20.0)
        val copy =
            bossChallengeCopy(
                firstTime = false,
                trial = BossTrial(1L, 1, goal, "UTC", BossChallengeKind.REPS),
            )
        assertEquals("Complete about 20 Push-ups reps in one workout, or a similar substitute", copy.toDefeat)
        assertEquals("Reps", copy.challengeType)
    }

    @Test
    fun distanceGoalUsesTheExistingUnit() {
        val goal = BossGoal("run", "Run", "distance km", 5.0, 5.0)
        val copy =
            bossChallengeCopy(
                firstTime = false,
                trial = BossTrial(1L, 1, goal, "UTC", BossChallengeKind.DISTANCE),
            )
        assertEquals("Cover about 5 km in one workout, or a similar substitute", copy.toDefeat)
        assertEquals("Distance", copy.challengeType)
    }
}
