package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout
import kotlin.math.roundToInt

/** Session matching and typical-capacity goals for one-workout trials. */
internal object BossTrialScoring {
    private const val MIN_SAMPLES = 3
    private const val DISTANCE_SCALE = 100.0

    fun creditedSessions(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
        valid: (List<Workout>) -> List<Workout>,
        totals: (Workout) -> Map<Triple<String, String, String>, Double>,
    ): List<Workout> {
        val eligible = valid(history).filter { session -> countsToward(trial, session, now) }
        val matching = eligible.filter { qualifies(trial, it, totals) }
        val already = valid(history).filter { it.id in trial.creditedWorkoutIds }
        return (matching + already).distinctBy { it.id }
    }

    fun countsToward(
        trial: BossTrial,
        session: Workout,
        now: Long,
    ): Boolean {
        val inWindow = session.performedAt > trial.started && session.performedAt <= now
        val pausedAt = trial.suspendedAt
        val resumedAt = trial.resumedAt
        val duringPause = trial.suspended && pausedAt != null && session.performedAt > pausedAt
        val inPauseGap =
            !trial.suspended &&
                pausedAt != null &&
                resumedAt != null &&
                session.performedAt > pausedAt &&
                session.performedAt <= resumedAt
        return inWindow && !duringPause && !inPauseGap
    }

    fun qualifies(
        trial: BossTrial,
        session: Workout,
        totals: (Workout) -> Map<Triple<String, String, String>, Double>,
    ): Boolean {
        val goal = trial.goal ?: return true
        val unitTotal =
            totals(session).entries
                .filter { (key, _) -> sameUnit(key.third, goal.unit) }
                .sumOf { it.value }
        return unitTotal >= goal.target
    }

    fun resolveKind(
        requested: BossChallengeKind,
        recent: List<Workout>,
        totals: (Workout) -> Map<Triple<String, String, String>, Double>,
    ): BossChallengeKind {
        if (requested == BossChallengeKind.WORKOUT) return BossChallengeKind.WORKOUT
        return if (samplesFor(recent, requested, totals).isNotEmpty()) requested else BossChallengeKind.WORKOUT
    }

    fun typicalGoal(
        recent: List<Workout>,
        kind: BossChallengeKind,
        totals: (Workout) -> Map<Triple<String, String, String>, Double>,
    ): BossGoal? {
        val samples = samplesFor(recent, kind, totals)
        val usable = samples.entries.filter { it.value.size >= MIN_SAMPLES }.maxByOrNull { it.value.size }
        return usable?.let { entry ->
            val sorted = entry.value.sorted()
            val median = (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
            val scale = if (entry.key.third.startsWith("distance")) DISTANCE_SCALE else 1.0
            val target = (median * scale).roundToInt() / scale
            BossGoal(entry.key.first, entry.key.second, entry.key.third, median, target).takeIf { target > 0.0 }
        }
    }

    private fun samplesFor(
        recent: List<Workout>,
        kind: BossChallengeKind,
        totals: (Workout) -> Map<Triple<String, String, String>, Double>,
    ): Map<Triple<String, String, String>, List<Double>> =
        recent.flatMap { totals(it).entries }
            .groupBy({ it.key }, { it.value })
            .filterKeys { key ->
                when (kind) {
                    BossChallengeKind.REPS -> key.third == "reps"
                    BossChallengeKind.DISTANCE -> key.third.startsWith("distance")
                    BossChallengeKind.SECONDS -> key.third == "seconds"
                    BossChallengeKind.WORKOUT -> false
                }
            }

    private fun sameUnit(
        actual: String,
        expected: String,
    ): Boolean =
        if (expected.startsWith("distance")) {
            actual.startsWith("distance")
        } else {
            actual == expected
        }
}
