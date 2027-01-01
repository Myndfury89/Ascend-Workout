package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial
import org.junit.Assert.assertEquals
import org.junit.Test

class BossChallengeCopyTest {
    @Test
    fun starterTrialAsksForOneWorkout() {
        val copy = bossChallengeCopy(firstTime = true, trial = BossTrial(1L, 1, null, "UTC"))
        assertEquals("Complete 1 workout", copy.toDefeat)
        assertEquals("Workouts", copy.challengeType)
    }

    @Test
    fun consistencyTrialUsesTheLockedDayCount() {
        val copy = bossChallengeCopy(firstTime = false, trial = BossTrial(1L, 3, null, "UTC"))
        assertEquals("Log workouts on 3 days", copy.toDefeat)
        assertEquals("Consistency", copy.challengeType)
    }

    @Test
    fun repGoalUsesTheExistingTarget() {
        val goal = BossGoal("push", "Push-ups", "reps", 20.0, 21.0)
        val copy = bossChallengeCopy(firstTime = false, trial = BossTrial(1L, 2, goal, "UTC"))
        assertEquals("Reach 21 Push-ups reps in one session, and log workouts on 2 days", copy.toDefeat)
        assertEquals("Reps", copy.challengeType)
    }

    @Test
    fun distanceGoalUsesTheExistingUnit() {
        val goal = BossGoal("run", "Run", "distance km", 5.0, 5.25)
        val copy = bossChallengeCopy(firstTime = false, trial = BossTrial(1L, 1, goal, "UTC"))
        assertEquals("Cover 5.25 km of Run in one session", copy.toDefeat)
        assertEquals("Distance", copy.challengeType)
    }
}
