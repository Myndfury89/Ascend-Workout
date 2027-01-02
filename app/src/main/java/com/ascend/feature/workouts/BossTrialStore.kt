package com.ascend.feature.workouts

import android.content.SharedPreferences
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossAssignmentSlot
import com.ascend.core.domain.dungeon.BossBandAssignment
import com.ascend.core.domain.dungeon.BossChallengeKind
import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial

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
            editor.putString(KEY_KIND, legacyKind().name)
        }
        editor.apply()
    }

    fun slot(): Int {
        ensureReady()
        return prefs.getInt(KEY_SLOT, 0)
    }

    fun index(): Int = currentBossIndex()

    fun currentBossIndex(): Int {
        ensureReady()
        return currentSlot()?.bossIndex ?: AdaptiveBoss.names.size
    }

    fun currentVariant(): BossChallengeKind {
        ensureReady()
        return currentSlot()?.variant ?: BossChallengeKind.WORKOUT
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
                ?: if (goal == null) BossChallengeKind.WORKOUT else legacyKind()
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

    fun suspendTrial(now: Long) {
        val trial = readTrial() ?: return
        if (trial.suspended) return
        save(trial.copy(suspended = true, suspendedAt = now))
    }

    fun resumeTrial(now: Long) {
        val trial = readTrial() ?: return
        if (!trial.suspended) return
        save(trial.copy(suspended = false, resumedAt = now))
    }

    fun recordCredits(ids: Collection<String>) {
        val trial = readTrial() ?: return
        if (ids.isEmpty()) return
        save(trial.copy(creditedWorkoutIds = trial.creditedWorkoutIds + ids))
    }

    fun recordVictory() {
        ensureReady()
        val next = slot() + 1
        val sequence = prefs.getString(KEY_SEQUENCE, "").orEmpty()
        prefs
            .edit()
            .clear()
            .putInt(KEY_SCHEMA, BossBandAssignment.SCHEMA)
            .putString(KEY_SEQUENCE, sequence)
            .putInt(KEY_SLOT, next)
            .putInt(KEY_INDEX, next)
            .apply()
    }

    /**
     * Drops the current trial and keeps the assigned boss. Workout history and player XP are not
     * stored here, so abandoning never changes them.
     */
    fun abandon() {
        ensureReady()
        val currentSlot = slot()
        val sequence = prefs.getString(KEY_SEQUENCE, "").orEmpty()
        val bossIndex = currentBossIndex()
        prefs
            .edit()
            .clear()
            .putInt(KEY_SCHEMA, BossBandAssignment.SCHEMA)
            .putString(KEY_SEQUENCE, sequence)
            .putInt(KEY_SLOT, currentSlot)
            .putInt(KEY_INDEX, bossIndex)
            .apply()
    }

    private fun currentSlot(): BossAssignmentSlot? = sequenceUnlocked().getOrNull(prefs.getInt(KEY_SLOT, 0))

    private fun sequenceUnlocked(): List<BossAssignmentSlot> = decode(prefs.getString(KEY_SEQUENCE, "").orEmpty())

    private fun legacyKind(): BossChallengeKind {
        val unit = prefs.getString(KEY_UNIT, null) ?: return BossChallengeKind.WORKOUT
        return when {
            unit.startsWith("distance") -> BossChallengeKind.DISTANCE
            unit == "seconds" -> BossChallengeKind.SECONDS
            unit == "reps" -> BossChallengeKind.REPS
            else -> BossChallengeKind.WORKOUT
        }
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

        internal fun encode(sequence: List<BossAssignmentSlot>): String =
            sequence.joinToString(";") { "${it.bossIndex}:${it.variant.name}" }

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
