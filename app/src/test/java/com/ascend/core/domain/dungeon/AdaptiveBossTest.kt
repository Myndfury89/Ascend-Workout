package com.ascend.core.domain.dungeon

import com.ascend.core.model.Difficulty
import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutSet
import com.ascend.core.model.WorkoutStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdaptiveBossTest {
    private val day = 86_400_000L

    @Test
    fun firstBossIsOpenAndScalesWithoutHistoryCountingAsDamage() {
        val logs = (1..16).map { session(it * day) }
        val first = AdaptiveBoss.offer(logs, day * 20, "UTC", playerLevel = 47)
        val current = AdaptiveBoss.offer(logs, day * 20, "UTC", playerLevel = 47, index = 9)
        assertEquals(1, AdaptiveBoss.unlockLevel(0))
        assertEquals(5, AdaptiveBoss.unlockLevel(1))
        assertEquals(3, first.days)
        assertEquals(20.0, first.goal!!.target, 0.0)
        assertEquals(0, AdaptiveBoss.score(first, logs, day * 20).damage)
        assertEquals(4, current.days)
        assertEquals(21.0, current.goal!!.target, 0.0)
    }

    private fun session(
        time: Long,
        count: Int = 20,
    ): Workout {
        val id = time.toString()
        val set =
            WorkoutSet(id, id, "push", "Push-ups", null, 0, count, null, null, null, count.toDouble(), "reps", time)
        return Workout(id, "me", "", null, Difficulty.EASY, WorkoutStatus.COMPLETED, time, null, listOf(set))
    }

    @Test
    fun medianIgnoresOutlierAndLocksTarget() {
        val history = listOf(session(day), session(day * 2), session(day * 3, 100))
        val trial = AdaptiveBoss.offer(history, day * 4, "UTC")
        assertEquals(21.0, trial.goal!!.target, 0.0)
        assertEquals(0, AdaptiveBoss.score(trial, history, day * 5).damage)
        assertEquals(750, AdaptiveBoss.score(trial, history + session(day * 5), day * 5).damage)
        assertEquals(1000, AdaptiveBoss.score(trial, history + session(day * 5, 21), day * 5).damage)
    }

    @Test
    fun fallbackCountsDistinctCompletedDaysOnly() {
        val trial = AdaptiveBoss.offer(listOf(session(day)), day * 31, "UTC").copy(days = 2)
        assertNull(trial.goal)
        val first = session(day * 32)
        val skipped = session(day * 33).copy(status = WorkoutStatus.ABANDONED)
        val logs = listOf(first, first, session(day * 32 + 1), skipped, session(day * 35))
        assertEquals(375, AdaptiveBoss.score(trial, logs, day * 34).damage)
        assertEquals(1000, AdaptiveBoss.score(trial, logs, day * 35).damage)
    }

    @Test
    fun fourOfFiveCanFinishTogether() {
        val party = (1..5).associate { it.toString() to BossProgress(1, it < 5, if (it < 5) 1000 else 0) }
        assertEquals(0, AdaptiveBoss.dungeonHp(party))
        assertEquals(600, AdaptiveBoss.dungeonHp(party.filterKeys { it == "1" || it == "5" }))
    }
}
