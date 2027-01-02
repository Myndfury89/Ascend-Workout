package com.ascend.core.domain.dungeon

import com.ascend.core.model.Workout
import java.time.Instant
import java.time.ZoneId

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
    val pausedIntervals: List<PauseInterval> = emptyList(),
    val bossIndex: Int = 0,
)

data class BossProgress(
    val days: Int,
    val breakthrough: Boolean,
    val damage: Int,
    val combatPercent: Int = 0,
    val recap: WeaknessRecap? = null,
)

object AdaptiveBoss {
    const val HP = 1000
    const val LEVEL_STEP = 5
    private const val WINDOW_MS = 2419200000L // 28 days
    private const val MAX_PARTY = 5
    private const val PARTY_HP_SHARE = 800

    val names =
        listOf(
            "The Dormant", "The Hollow King", "The Chainbearer", "The Weight of Yesterday", "Varkos",
            "The Iron Maw", "The Breathless", "The Shattered Knight", "The Endless March", "Malgrath",
            "The Pale Executioner", "The Thousand Hands", "The Devourer", "The False Sovereign", "The Nameless One",
            "The Cathedral of Flesh", "The Eclipsed Sun", "The Architect", "The First Stoneborne", "The Unbound",
        )

    internal fun Workout.totals(): Map<Triple<String, String, String>, Double> =
        sets.groupingBy {
            val unit =
                when {
                    (it.distance ?: 0.0) > 0 -> "distance m"
                    (it.durationSeconds ?: 0) > 0 -> "seconds"
                    else -> "reps"
                }
            Triple(it.exerciseId, it.exerciseName, unit)
        }.fold(0.0) { sum, set ->
            sum + (
                set.distance?.takeIf { it > 0 }?.let { DistanceNormalizer.toMeters(it, set.unit) ?: it }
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
        val resolved = BossTrialScoring.resolveKind(kind, recent) { workout -> workout.totals() }
        val goal =
            if (resolved == BossChallengeKind.WORKOUT) {
                null
            } else {
                BossTrialScoring.typicalGoal(recent, resolved) { workout -> workout.totals() }
            }
        val actualKind = if (goal == null) BossChallengeKind.WORKOUT else resolved
        return BossTrial(now, days.coerceAtMost(1), goal, zone, actualKind)
    }

    fun score(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
        classId: String? = null,
        rewards: BossRewardState = BossRewardState(),
    ): BossProgress {
        val credited = creditedSessions(trial, history, now)
        val hit = credited.isNotEmpty() || trial.creditedWorkoutIds.isNotEmpty()
        if (!hit) return BossProgress(0, false, 0)
        val session = credited.maxByOrNull { it.performedAt }
        val recap =
            session?.let {
                WeaknessResolutionEngine.evaluate(
                    trial.bossIndex,
                    it,
                    history,
                    now,
                    WeaknessEvalContext(classId, trial, rewards),
                )
            }
        val combat = recap?.combatPercent ?: AdaptiveWeaknessBalance.STANDARD_PERCENT
        return BossProgress(1, true, HP, combat, recap)
    }

    fun creditedSessions(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
    ): List<Workout> = BossTrialScoring.creditedSessions(trial, history, now, ::valid) { workout -> workout.totals() }

    fun countsToward(
        trial: BossTrial,
        session: Workout,
        now: Long,
    ): Boolean = BossTrialScoring.countsToward(trial, session, now)

    fun qualifies(
        trial: BossTrial,
        session: Workout,
    ): Boolean = BossTrialScoring.qualifies(trial, session) { workout -> workout.totals() }

    /** Each member has the same 1,000 point budget. Call with the full roster including inactive members. */
    fun dungeonHp(roster: Map<String, BossProgress>): Int {
        require(roster.size in 2..MAX_PARTY)
        return (PARTY_HP_SHARE * roster.size - roster.values.sumOf { it.damage.coerceIn(0, HP) }).coerceAtLeast(0)
    }
}
