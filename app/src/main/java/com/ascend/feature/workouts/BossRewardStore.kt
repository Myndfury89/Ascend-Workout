package com.ascend.feature.workouts

import android.content.SharedPreferences
import com.ascend.core.domain.dungeon.BossRewardState
import com.ascend.core.domain.dungeon.CriticalHitTier
import com.ascend.core.domain.dungeon.WeaknessRecap
import com.ascend.core.domain.dungeon.WeaknessResolutionEngine

/**
 * Local Record Marks, lifetime boss-battle PR count, and PR bonus cooldowns.
 * Rest, deloads, abandon, and victory never remove a Record Mark.
 */
internal class BossRewardStore(
    private val prefs: SharedPreferences,
) {
    fun state(): BossRewardState =
        BossRewardState(
            recordMarks = recordMarks(),
            recordMarkWorkouts = recordMarkWorkouts(),
            lifetimePrCount = prefs.getInt(KEY_LIFETIME_PRS, 0),
            lastPrBonusAt = decodeBonusTimes(prefs.getString(KEY_PR_BONUS, "").orEmpty()),
            countedPrWorkoutIds = prefs.getStringSet(KEY_PR_WORKOUTS, emptySet()).orEmpty().toSet(),
        )

    fun recordMarks(): Set<Int> {
        return prefs.getStringSet(KEY_RECORD_MARKS, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun awardFromRecap(
        recap: WeaknessRecap,
        workoutId: String,
        bossIndex: Int,
        now: Long,
    ) {
        if (!recap.verifiedPr) return
        val counted = prefs.getStringSet(KEY_PR_WORKOUTS, emptySet()).orEmpty().toMutableSet()
        if (workoutId in counted) return
        counted += workoutId
        val marks = prefs.getStringSet(KEY_RECORD_MARKS, emptySet()).orEmpty().toMutableSet()
        val markWorkouts = recordMarkWorkouts().toMutableMap()
        if (bossIndex !in recordMarks()) {
            marks += bossIndex.toString()
            markWorkouts[bossIndex] = workoutId
        }
        val editor =
            prefs
                .edit()
                .putStringSet(KEY_PR_WORKOUTS, counted)
                .putStringSet(KEY_RECORD_MARKS, marks)
                .putString(KEY_MARK_WORKOUTS, encodeMarkWorkouts(markWorkouts))
                .putInt(KEY_LIFETIME_PRS, prefs.getInt(KEY_LIFETIME_PRS, 0) + 1)
        val exerciseId = recap.prExerciseId
        val metric = recap.prMetric
        if (recap.tier == CriticalHitTier.PERSONAL_RECORD && exerciseId != null && metric != null) {
            val times = decodeBonusTimes(prefs.getString(KEY_PR_BONUS, "").orEmpty()).toMutableMap()
            times[WeaknessResolutionEngine.cooldownKey(exerciseId, metric)] = now
            editor.putString(KEY_PR_BONUS, encodeBonusTimes(times))
        }
        editor.apply()
    }

    private fun recordMarkWorkouts(): Map<Int, String> {
        val raw = prefs.getString(KEY_MARK_WORKOUTS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { token ->
            val parts = token.split(":")
            val index = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val workoutId = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            index to workoutId
        }.toMap()
    }

    companion object {
        internal const val KEY_RECORD_MARKS = "recordMarks"
        internal const val KEY_MARK_WORKOUTS = "recordMarkWorkouts"
        internal const val KEY_LIFETIME_PRS = "lifetimePrs"
        internal const val KEY_PR_BONUS = "prBonusAt"
        internal const val KEY_PR_WORKOUTS = "prWorkouts"

        internal fun encodeBonusTimes(times: Map<String, Long>): String {
            return times.entries.joinToString(";") { "${it.key}:${it.value}" }
        }

        internal fun decodeBonusTimes(raw: String): Map<String, Long> {
            if (raw.isBlank()) return emptyMap()
            return raw.split(";").mapNotNull { token ->
                val split = token.lastIndexOf(':')
                if (split <= 0) return@mapNotNull null
                val key = token.substring(0, split)
                val time = token.substring(split + 1).toLongOrNull() ?: return@mapNotNull null
                key to time
            }.toMap()
        }

        internal fun encodeMarkWorkouts(workouts: Map<Int, String>): String {
            return workouts.entries.joinToString(";") { "${it.key}:${it.value}" }
        }
    }
}
