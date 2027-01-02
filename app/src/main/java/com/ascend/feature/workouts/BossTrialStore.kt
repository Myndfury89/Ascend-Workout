package com.ascend.feature.workouts

import android.content.SharedPreferences
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossAssignmentSlot
import com.ascend.core.domain.dungeon.BossBandAssignment
import com.ascend.core.domain.dungeon.BossChallengeKind
import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial
import com.ascend.core.domain.dungeon.PauseInterval

/** Local-only persistence for the active personal boss trial. Workouts and XP live elsewhere. */
internal class BossTrialStore(
    private val prefs: SharedPreferences,
    private val playerId: String,
) {
    fun ensureReady() {
        if (prefs.getInt(KEY_SCHEMA, 0) >= BossBandAssignment.SCHEMA && prefs.contains(KEY_SEQUENCE)) return
        val hadLegacy = prefs.contains(KEY_INDEX) || prefs.contains(KEY_STARTED)
        val completed = prefs.getInt(KEY_INDEX, 0).coerceIn(0, AdaptiveBoss.names.size)
        val sequence =
            if (hadLegacy) {
                BossBandAssignment.migrateSequence(playerId, completed)
            } else {
                BossBandAssignment.sequence(playerId)
            }
        val editor =
            prefs
                .edit()
                .putInt(KEY_SCHEMA, BossBandAssignment.SCHEMA)
                .putString(KEY_SEQUENCE, encode(sequence))
                .putInt(KEY_SLOT, completed.coerceAtMost(sequence.size))
        if (hadLegacy && prefs.contains(KEY_STARTED) && !prefs.contains(KEY_KIND)) {
            val unit = prefs.getString(KEY_UNIT, null)
            val kind =
                when {
                    unit?.startsWith("distance") == true -> BossChallengeKind.DISTANCE
                    unit == "seconds" -> BossChallengeKind.SECONDS
                    unit == "reps" -> BossChallengeKind.REPS
                    else -> BossChallengeKind.WORKOUT
                }
            editor.putString(KEY_KIND, kind.name)
        }
        editor.apply()
    }

    fun currentBossIndex(): Int {
        ensureReady()
        return decode(prefs.getString(KEY_SEQUENCE, "").orEmpty()).getOrNull(prefs.getInt(KEY_SLOT, 0))?.bossIndex
            ?: AdaptiveBoss.names.size
    }

    fun currentVariant(): BossChallengeKind {
        ensureReady()
        return decode(prefs.getString(KEY_SEQUENCE, "").orEmpty()).getOrNull(prefs.getInt(KEY_SLOT, 0))?.variant
            ?: BossChallengeKind.WORKOUT
    }

    fun sequence(): List<BossAssignmentSlot> {
        ensureReady()
        return decode(prefs.getString(KEY_SEQUENCE, "").orEmpty())
    }

    fun readTrial(): BossTrial? {
        ensureReady()
        if (!prefs.contains(KEY_STARTED)) return null
        val goal =
            prefs.getString(KEY_EXERCISE, null)?.let {
                BossGoal(
                    it,
                    prefs.getString(KEY_NAME, "").orEmpty(),
                    prefs.getString(KEY_UNIT, "").orEmpty(),
                    prefs.getString(KEY_BASELINE, "0")!!.toDouble(),
                    prefs.getString(KEY_TARGET, "0")!!.toDouble(),
                )
            }
        val kind =
            prefs.getString(KEY_KIND, null)?.let { runCatching { BossChallengeKind.valueOf(it) }.getOrNull() }
                ?: BossChallengeKind.WORKOUT
        return BossTrial(
            started = prefs.getLong(KEY_STARTED, 0),
            days = prefs.getInt(KEY_DAYS, 1),
            goal = goal,
            zone = prefs.getString(KEY_ZONE, "UTC")!!,
            kind = kind,
            suspended = prefs.getBoolean(KEY_SUSPENDED, false),
            suspendedAt = prefs.getLong(KEY_SUSPENDED_AT, 0L).takeIf { prefs.contains(KEY_SUSPENDED_AT) },
            resumedAt = prefs.getLong(KEY_RESUMED_AT, 0L).takeIf { prefs.contains(KEY_RESUMED_AT) },
            creditedWorkoutIds = prefs.getStringSet(KEY_CREDITED, emptySet()).orEmpty().toSet(),
            pausedIntervals = decodePauses(prefs.getString(KEY_PAUSES, "").orEmpty()),
            bossIndex = currentBossIndex(),
        )
    }

    fun save(trial: BossTrial) {
        ensureReady()
        val editor =
            prefs
                .edit()
                .putLong(KEY_STARTED, trial.started)
                .putInt(KEY_DAYS, trial.days)
                .putString(KEY_ZONE, trial.zone)
                .putString(KEY_KIND, trial.kind.name)
                .putString(KEY_EXERCISE, trial.goal?.exercise)
                .putString(KEY_NAME, trial.goal?.name)
                .putString(KEY_UNIT, trial.goal?.unit)
                .putString(KEY_BASELINE, trial.goal?.baseline?.toString())
                .putString(KEY_TARGET, trial.goal?.target?.toString())
                .putBoolean(KEY_SUSPENDED, trial.suspended)
                .putStringSet(KEY_CREDITED, trial.creditedWorkoutIds)
                .putString(KEY_PAUSES, encodePauses(trial.pausedIntervals))
        if (trial.suspendedAt != null) {
            editor.putLong(KEY_SUSPENDED_AT, trial.suspendedAt)
        } else {
            editor.remove(KEY_SUSPENDED_AT)
        }
        if (trial.resumedAt != null) {
            editor.putLong(KEY_RESUMED_AT, trial.resumedAt)
        } else {
            editor.remove(KEY_RESUMED_AT)
        }
        editor.apply()
    }

    fun setPaused(
        paused: Boolean,
        now: Long,
    ) {
        val trial = readTrial() ?: return
        if (trial.suspended == paused) return
        if (paused) {
            save(
                trial.copy(
                    suspended = true,
                    suspendedAt = now,
                    pausedIntervals = trial.pausedIntervals + PauseInterval(now, null),
                ),
            )
        } else {
            val closed =
                trial.pausedIntervals.map { interval ->
                    if (interval.endedAt == null) interval.copy(endedAt = now) else interval
                }
            save(trial.copy(suspended = false, resumedAt = now, pausedIntervals = closed))
        }
    }

    fun recordCredits(ids: Collection<String>) {
        val trial = readTrial() ?: return
        if (ids.isEmpty()) return
        save(trial.copy(creditedWorkoutIds = trial.creditedWorkoutIds + ids))
    }

    fun recordVictory() {
        ensureReady()
        val next = prefs.getInt(KEY_SLOT, 0) + 1
        val sequence = prefs.getString(KEY_SEQUENCE, "").orEmpty()
        val marks = prefs.getStringSet(BossRewardStore.KEY_RECORD_MARKS, emptySet())
        val markWorkouts = prefs.getString(BossRewardStore.KEY_MARK_WORKOUTS, "")
        val lifetime = prefs.getInt(BossRewardStore.KEY_LIFETIME_PRS, 0)
        val bonus = prefs.getString(BossRewardStore.KEY_PR_BONUS, "")
        val counted = prefs.getStringSet(BossRewardStore.KEY_PR_WORKOUTS, emptySet())
        prefs
            .edit()
            .clear()
            .putInt(KEY_SCHEMA, BossBandAssignment.SCHEMA)
            .putString(KEY_SEQUENCE, sequence)
            .putInt(KEY_SLOT, next)
            .putInt(KEY_INDEX, next)
            .putStringSet(BossRewardStore.KEY_RECORD_MARKS, marks)
            .putString(BossRewardStore.KEY_MARK_WORKOUTS, markWorkouts)
            .putInt(BossRewardStore.KEY_LIFETIME_PRS, lifetime)
            .putString(BossRewardStore.KEY_PR_BONUS, bonus)
            .putStringSet(BossRewardStore.KEY_PR_WORKOUTS, counted)
            .apply()
    }

    /**
     * Drops the current trial and keeps the assigned boss. Workout history and player XP are not
     * stored here, so abandoning never changes them.
     */
    fun abandon() {
        ensureReady()
        val currentSlot = prefs.getInt(KEY_SLOT, 0)
        val sequence = prefs.getString(KEY_SEQUENCE, "").orEmpty()
        val bossIndex = currentBossIndex()
        val marks = prefs.getStringSet(BossRewardStore.KEY_RECORD_MARKS, emptySet())
        val markWorkouts = prefs.getString(BossRewardStore.KEY_MARK_WORKOUTS, "")
        val lifetime = prefs.getInt(BossRewardStore.KEY_LIFETIME_PRS, 0)
        val bonus = prefs.getString(BossRewardStore.KEY_PR_BONUS, "")
        val counted = prefs.getStringSet(BossRewardStore.KEY_PR_WORKOUTS, emptySet())
        prefs
            .edit()
            .clear()
            .putInt(KEY_SCHEMA, BossBandAssignment.SCHEMA)
            .putString(KEY_SEQUENCE, sequence)
            .putInt(KEY_SLOT, currentSlot)
            .putInt(KEY_INDEX, bossIndex)
            .putStringSet(BossRewardStore.KEY_RECORD_MARKS, marks)
            .putString(BossRewardStore.KEY_MARK_WORKOUTS, markWorkouts)
            .putInt(BossRewardStore.KEY_LIFETIME_PRS, lifetime)
            .putString(BossRewardStore.KEY_PR_BONUS, bonus)
            .putStringSet(BossRewardStore.KEY_PR_WORKOUTS, counted)
            .apply()
    }

    companion object {
        fun prefsName(player: String) = "boss_v1_$player"

        private const val KEY_SCHEMA = "schema"
        private const val KEY_SEQUENCE = "sequence"
        private const val KEY_SLOT = "slot"
        private const val KEY_INDEX = "index"
        private const val KEY_STARTED = "started"
        private const val KEY_DAYS = "days"
        private const val KEY_ZONE = "zone"
        private const val KEY_KIND = "kind"
        private const val KEY_EXERCISE = "exercise"
        private const val KEY_NAME = "name"
        private const val KEY_UNIT = "unit"
        private const val KEY_BASELINE = "baseline"
        private const val KEY_TARGET = "target"
        private const val KEY_SUSPENDED = "suspended"
        private const val KEY_SUSPENDED_AT = "suspendedAt"
        private const val KEY_RESUMED_AT = "resumedAt"
        private const val KEY_CREDITED = "credited"
        private const val KEY_PAUSES = "pauses"

        internal fun encode(sequence: List<BossAssignmentSlot>): String =
            sequence.joinToString(";") { "${it.bossIndex}:${it.variant.name}" }

        internal fun encodePauses(intervals: List<PauseInterval>): String =
            intervals.joinToString(";") { "${it.startedAt}:${it.endedAt ?: ""}" }

        internal fun decodePauses(raw: String): List<PauseInterval> {
            if (raw.isBlank()) return emptyList()
            return raw.split(";").mapNotNull { token ->
                val parts = token.split(":")
                val start = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val end = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.toLongOrNull()
                PauseInterval(start, end)
            }
        }

        internal fun decode(raw: String): List<BossAssignmentSlot> {
            if (raw.isBlank()) return emptyList()
            return raw.split(";").mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size != 2) return@mapNotNull null
                val index = parts[0].toIntOrNull() ?: return@mapNotNull null
                val variant = runCatching { BossChallengeKind.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
                BossAssignmentSlot(index, variant)
            }
        }
    }
}
