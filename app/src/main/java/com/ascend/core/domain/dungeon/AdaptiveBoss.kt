package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

data class BossGoal(
    val exercise: String,
    val name: String,
    val unit: String,
    val baseline: Double,
    val target: Double,
)

data class BossTrial(
    val started: Long,
    val days: Int,
    val goal: BossGoal?,
    val zone: String,
    val kind: BossChallengeKind = BossChallengeKind.WORKOUT,
    val suspended: Boolean = false,
    val suspendedAt: Long? = null,
    val resumedAt: Long? = null,
    val creditedWorkoutIds: Set<String> = emptySet(),
)

data class BossProgress(
    val days: Int,
    val breakthrough: Boolean,
    val damage: Int,
)

object AdaptiveBoss {
    const val HP = 1000
    const val LEVEL_STEP = 5
    private const val WINDOW_MS = 2419200000L // 28 days
    private const val MIN_SAMPLES = 3
    private const val DISTANCE_SCALE = 100.0
    private const val MAX_PARTY = 5
    private const val PARTY_HP_SHARE = 800

    val names =
        listOf(
            "The Dormant", "The Hollow King", "The Chainbearer", "The Weight of Yesterday", "Varkos",
            "The Iron Maw", "The Breathless", "The Shattered Knight", "The Endless March", "Malgrath",
            "The Pale Executioner", "The Thousand Hands", "The Devourer", "The False Sovereign", "The Nameless One",
            "The Cathedral of Flesh", "The Eclipsed Sun", "The Architect", "The First Stoneborne", "The Unbound",
        )

    private fun Workout.totals(): Map<Triple<String, String, String>, Double> =
        sets.groupingBy {
            val unit =
                when {
                    (it.distance ?: 0.0) > 0 -> "distance " + it.unit
                    (it.durationSeconds ?: 0) > 0 -> "seconds"
                    else -> "reps"
                }
            Triple(it.exerciseId, it.exerciseName, unit)
        }.fold(0.0) { sum, set ->
            sum + (
                set.distance?.takeIf { it > 0 }
                    ?: set.durationSeconds?.takeIf { it > 0 }?.toDouble()
                    ?: set.reps?.toDouble() ?: 0.0
            )
        }.filterValues { it.isFinite() && it > 0 }

    private fun Long.day(zone: String) = Instant.ofEpochMilli(this).atZone(ZoneId.of(zone)).toLocalDate()

    private fun valid(log: List<Workout>) = log.filter { it.isCompleted && it.sets.isNotEmpty() }.distinctBy { it.id }

    /**
     * A first-time player has no completed sessions, so the trial is a single safe workout:
     * log one normal session, with no performance target and no deadline.
     */
    fun starter(
        now: Long,
        zone: String = ZoneId.systemDefault().id,
    ): BossTrial = offer(emptyList(), now, zone, BossChallengeKind.WORKOUT)

    fun offer(
        history: List<Workout>,
        now: Long,
        zone: String = ZoneId.systemDefault().id,
        kind: BossChallengeKind = BossChallengeKind.WORKOUT,
    ): BossTrial {
        val recent = valid(history).filter { it.performedAt in (now - WINDOW_MS)..now }
        val days = recent.map { it.performedAt.day(zone) }.distinct().size.coerceAtLeast(1)
        val resolved = resolveKind(kind, recent)
        val goal = if (resolved == BossChallengeKind.WORKOUT) null else typicalGoal(recent, resolved)
        val actualKind = if (goal == null) BossChallengeKind.WORKOUT else resolved
        return BossTrial(now, days.coerceAtMost(1), goal, zone, actualKind)
    }

    fun score(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
    ): BossProgress {
        val credited = creditedSessions(trial, history, now)
        val hit = credited.isNotEmpty() || trial.creditedWorkoutIds.isNotEmpty()
        return BossProgress(if (hit) 1 else 0, hit, if (hit) HP else 0)
    }

    fun creditedSessions(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
    ): List<Workout> {
        val eligible = valid(history).filter { session -> countsToward(trial, session, now) }
        val matching = eligible.filter { qualifies(trial, it) }
        val already = valid(history).filter { it.id in trial.creditedWorkoutIds }
        return (matching + already).distinctBy { it.id }
    }

    fun countsToward(
        trial: BossTrial,
        session: Workout,
        now: Long,
    ): Boolean {
        if (session.performedAt <= trial.started || session.performedAt > now) return false
        val pausedAt = trial.suspendedAt
        val resumedAt = trial.resumedAt
        if (trial.suspended && pausedAt != null && session.performedAt > pausedAt) return false
        if (!trial.suspended && pausedAt != null && resumedAt != null) {
            if (session.performedAt > pausedAt && session.performedAt <= resumedAt) return false
        }
        return true
    }

    fun qualifies(
        trial: BossTrial,
        session: Workout,
    ): Boolean {
        val goal = trial.goal ?: return true
        val unitTotal =
            session.totals().entries
                .filter { (key, _) -> sameUnit(key.third, goal.unit) }
                .sumOf { it.value }
        return unitTotal >= goal.target
    }

    /** Each member has the same 1,000 point budget. Call with the full roster including inactive members. */
    fun dungeonHp(roster: Map<String, BossProgress>): Int {
        require(roster.size in 2..MAX_PARTY)
        return (PARTY_HP_SHARE * roster.size - roster.values.sumOf { it.damage.coerceIn(0, HP) }).coerceAtLeast(0)
    }

    private fun resolveKind(
        requested: BossChallengeKind,
        recent: List<Workout>,
    ): BossChallengeKind {
        if (requested == BossChallengeKind.WORKOUT) return BossChallengeKind.WORKOUT
        return if (samplesFor(recent, requested).isNotEmpty()) requested else BossChallengeKind.WORKOUT
    }

    private fun typicalGoal(
        recent: List<Workout>,
        kind: BossChallengeKind,
    ): BossGoal? {
        val samples = samplesFor(recent, kind)
        val usable = samples.entries.filter { it.value.size >= MIN_SAMPLES }.maxByOrNull { it.value.size } ?: return null
        val sorted = usable.value.sorted()
        val median = (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
        val scale = if (usable.key.third.startsWith("distance")) DISTANCE_SCALE else 1.0
        val target = (median * scale).roundToInt() / scale
        if (target <= 0.0) return null
        return BossGoal(usable.key.first, usable.key.second, usable.key.third, median, target)
    }

    private fun samplesFor(
        recent: List<Workout>,
        kind: BossChallengeKind,
    ): Map<Triple<String, String, String>, List<Double>> =
        recent.flatMap { it.totals().entries }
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
        when {
            expected.startsWith("distance") -> actual.startsWith("distance")
            else -> actual == expected
        }
}
