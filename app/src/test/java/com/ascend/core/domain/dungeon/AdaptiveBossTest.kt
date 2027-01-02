package com.ascend.core.domain.dungeon

import com.ascend.core.model.Difficulty
import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutSet
import com.ascend.core.model.WorkoutStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveBossTest {
    private val day = 86_400_000L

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
    fun typicalTargetUsesThePlayersOwnMedianWithoutAStretch() {
        val history = listOf(session(day), session(day * 2), session(day * 3, 100))
        val trial = AdaptiveBoss.offer(history, day * 4, "UTC", BossChallengeKind.REPS)
        assertEquals(20.0, trial.goal!!.target, 0.0)
        assertEquals(0, AdaptiveBoss.score(trial, history, day * 5).damage)
        assertEquals(1000, AdaptiveBoss.score(trial, history + session(day * 5, 20), day * 5).damage)
    }

    @Test
    fun oneNormalWorkoutBeatsAStarterTrial() {
        val trial = AdaptiveBoss.starter(day, "UTC")
        assertNull(trial.goal)
        assertEquals(0, AdaptiveBoss.score(trial, emptyList(), day).damage)
        assertEquals(1000, AdaptiveBoss.score(trial, listOf(session(day * 2)), day * 2).damage)
    }

    @Test
    fun scoringCountsEachWorkoutOnce() {
        val trial = AdaptiveBoss.starter(day, "UTC")
        val logged = session(day * 2)
        val once = AdaptiveBoss.score(trial, listOf(logged), day * 2)
        val twice = AdaptiveBoss.score(trial, listOf(logged, logged), day * 3)
        assertEquals(1000, once.damage)
        assertEquals(once.damage, twice.damage)
        assertEquals(1, AdaptiveBoss.creditedSessions(trial, listOf(logged, logged), day * 3).size)
    }

    @Test
    fun pausedTrialsIgnoreWorkoutsLoggedDuringThePause() {
        val started = AdaptiveBoss.starter(day, "UTC")
        val paused = started.copy(suspended = true, suspendedAt = day * 2)
        val duringPause = session(day * 3)
        assertEquals(0, AdaptiveBoss.score(paused, listOf(duringPause), day * 3).damage)
        val resumed = paused.copy(suspended = false, resumedAt = day * 4)
        assertEquals(0, AdaptiveBoss.score(resumed, listOf(duringPause), day * 5).damage)
        assertEquals(1000, AdaptiveBoss.score(resumed, listOf(duringPause, session(day * 5)), day * 5).damage)
    }

    @Test
    fun unfinishedTrialsHaveNoDeadline() {
        val trial = AdaptiveBoss.starter(day, "UTC")
        val later = session(day * 40)
        assertEquals(1000, AdaptiveBoss.score(trial, listOf(later), day * 40).damage)
    }

    @Test
    fun substitutionsWithTheSameUnitCount() {
        val history = listOf(session(day), session(day * 2), session(day * 3))
        val trial = AdaptiveBoss.offer(history, day * 4, "UTC", BossChallengeKind.REPS)
        val substitute =
            Workout(
                "sub",
                "me",
                "",
                null,
                Difficulty.EASY,
                WorkoutStatus.COMPLETED,
                day * 5,
                null,
                listOf(
                    WorkoutSet(
                        "sub",
                        "sub",
                        "squat",
                        "Squats",
                        null,
                        0,
                        20,
                        null,
                        null,
                        null,
                        20.0,
                        "reps",
                        day * 5,
                    ),
                ),
            )
        assertTrue(AdaptiveBoss.qualifies(trial, substitute))
        assertEquals(1000, AdaptiveBoss.score(trial, history + substitute, day * 5).damage)
    }

    @Test
    fun missingHistoryFallsBackToOneNormalWorkout() {
        val trial = AdaptiveBoss.offer(listOf(session(day)), day * 31, "UTC", BossChallengeKind.DISTANCE)
        assertNull(trial.goal)
        assertEquals(BossChallengeKind.WORKOUT, trial.kind)
        assertEquals(1000, AdaptiveBoss.score(trial, listOf(session(day * 32)), day * 32).damage)
    }

    @Test
    fun fourOfFiveCanFinishTogether() {
        val party = (1..5).associate { it.toString() to BossProgress(1, it < 5, if (it < 5) 1000 else 0) }
        assertEquals(0, AdaptiveBoss.dungeonHp(party))
        assertEquals(600, AdaptiveBoss.dungeonHp(party.filterKeys { it == "1" || it == "5" }))
    }

    @Test
    fun emptyHistoryOffersSafeStarterConsistencyTrial() {
        val trial = AdaptiveBoss.starter(day, "UTC")
        assertNull(trial.goal)
        assertEquals(0, AdaptiveBoss.score(trial, emptyList(), day).damage)
    }

    @Test
    fun trainingGroundsDurationWorkoutCountsTowardTheTrial() {
        val trial = AdaptiveBoss.starter(day * 4, "UTC")
        val logged = boxing(day * 5)
        val progress = AdaptiveBoss.score(trial, listOf(logged), day * 5)
        assertEquals(1, progress.days)
        assertEquals(1000, progress.damage)
    }

    @Test
    fun abandonedSessionsNeverCount() {
        val trial = AdaptiveBoss.starter(day, "UTC")
        val skipped = session(day * 2).copy(status = WorkoutStatus.ABANDONED)
        assertFalse(AdaptiveBoss.score(trial, listOf(skipped), day * 2).breakthrough)
    }

    private fun boxing(
        time: Long,
        seconds: Int = 180,
    ): Workout {
        val id = "tg-$time"
        val set =
            WorkoutSet(
                id,
                id,
                "ex-boxing",
                "Boxing",
                null,
                0,
                null,
                null,
                seconds.toLong(),
                null,
                seconds.toDouble(),
                "seconds",
                time,
            )
        return Workout(
            id,
            "me",
            "Boxing",
            null,
            Difficulty.EASY,
            WorkoutStatus.COMPLETED,
            time,
            seconds.toLong(),
            listOf(set),
        )
    }
}
