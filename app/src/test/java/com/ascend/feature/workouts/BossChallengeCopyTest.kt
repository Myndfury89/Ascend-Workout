package com.ascend.feature.workouts

import com.ascend.core.domain.dungeon.BossTrial
import com.ascend.core.domain.dungeon.BossWeaknessCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class BossChallengeCopyTest {
    @Test
    fun starterTrialAsksForOneWorkout() {
        val copy = bossChallengeCopy(trial = BossTrial(1L, 1, null, "UTC"), bossIndex = 0)
        assertEquals("Complete 1 normal workout", copy.toDefeat)
        assertEquals(BossWeaknessCatalog.panelText(0), copy.challengeType)
    }

    @Test
    fun workoutTrialUsesPlainWording() {
        val copy = bossChallengeCopy(trial = BossTrial(1L, 1, null, "UTC"), bossIndex = 4)
        assertEquals("Complete 1 normal workout", copy.toDefeat)
        assertEquals("Precision · Resilience", copy.challengeType)
    }
}
