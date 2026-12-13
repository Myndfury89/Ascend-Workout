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
)

data class BossProgress(
    val days: Int,
    val breakthrough: Boolean,
    val damage: Int,
)

object AdaptiveBoss {
    const val HP = 1000
    const val LEVEL_STEP = 5
    fun unlockLevel(index: Int): Int = (index * LEVEL_STEP).coerceAtLeast(1)

    private const val WINDOW_MS = 2419200000L // 28 days
    private const val WINDOW_WEEKS = 4.0
    private const val WEEK_DAYS = 7
    private const val MIN_SAMPLES = 3
    private const val DISTANCE_SCALE = 100.0
    private const val CHALLENGE_FACTOR = 1.05
    private const val MAX_FACTOR = 1.1
    private const val ROUTINE_DAMAGE = 750
    private const val BONUS_DAMAGE = HP - ROUTINE_DAMAGE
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

    fun offer(
        history: List<Workout>,
        now: Long,
        zone: String = ZoneId.systemDefault().id,
        playerLevel: Int = 1,
        index: Int = 0,
    ): BossTrial {
        // One tier ahead earns a gentler catch-up fight, still based on personal performance.
        val ahead = playerLevel >= unlockLevel(index + 1)
        val factor = if (ahead) 1.0 else CHALLENGE_FACTOR
        val recent = valid(history).filter { it.performedAt in (now - WINDOW_MS)..now }
        val days = recent.map { it.performedAt.day(zone) }.distinct().size
        val samples = recent.flatMap { it.totals().entries }.groupBy({ it.key }, { it.value })
        val goal =
            samples.entries.sortedByDescending { it.value.size }.firstNotNullOfOrNull { (key, values) ->
                if (values.size < MIN_SAMPLES) return@firstNotNullOfOrNull null
                val sorted = values.sorted()
                val median = (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
                val scale = if (key.third.startsWith("distance")) DISTANCE_SCALE else 1.0
                val target = (median * factor * scale).roundToInt() / scale
                if ((!ahead && target <= median) || target < median || target > median * MAX_FACTOR) return@firstNotNullOfOrNull null
                BossGoal(key.first, key.second, key.third, median, target)
            }
        val routine = (days / WINDOW_WEEKS).roundToInt()
        val required = if (ahead) routine - 1 else routine
        return BossTrial(now, required.coerceIn(1, WEEK_DAYS), goal, zone)
    }

    fun score(
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
    ): BossProgress {
        val sessions = valid(history).filter { it.performedAt > trial.started && it.performedAt <= now }
        val days = sessions.map { it.performedAt.day(trial.zone) }.distinct().size.coerceAtMost(trial.days)
        val goal = trial.goal
        val hit =
            if (goal == null) {
                days == trial.days
            } else {
                sessions.any { session ->
                    session.totals().any { (key, amount) ->
                        key.first == goal.exercise && key.third == goal.unit && amount >= goal.target
                    }
                }
            }
        return BossProgress(days, hit, ROUTINE_DAMAGE * days / trial.days + if (hit) BONUS_DAMAGE else 0)
    }

    /** Each member has the same 1,000 point budget. Call with the full roster including inactive members. */
    fun dungeonHp(roster: Map<String, BossProgress>): Int {
        require(roster.size in 2..MAX_PARTY)
        return (PARTY_HP_SHARE * roster.size - roster.values.sumOf { it.damage.coerceIn(0, HP) }).coerceAtLeast(0)
    }
}
