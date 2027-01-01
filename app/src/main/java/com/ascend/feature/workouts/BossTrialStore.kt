package com.ascend.feature.workouts

import android.content.SharedPreferences
import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial

/** Local-only persistence for the active personal boss trial. Workouts and XP live elsewhere. */
internal class BossTrialStore(
    private val prefs: SharedPreferences,
) {
    fun index(): Int = prefs.getInt(KEY_INDEX, 0)

    fun readTrial(): BossTrial? {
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
        return BossTrial(
            prefs.getLong(KEY_STARTED, 0),
            prefs.getInt(KEY_DAYS, 1),
            goal,
            prefs.getString(KEY_ZONE, "UTC")!!,
        )
    }

    fun save(trial: BossTrial) {
        prefs
            .edit()
            .putLong(KEY_STARTED, trial.started)
            .putInt(KEY_DAYS, trial.days)
            .putString(KEY_ZONE, trial.zone)
            .putString(KEY_EXERCISE, trial.goal?.exercise)
            .putString(KEY_NAME, trial.goal?.name)
            .putString(KEY_UNIT, trial.goal?.unit)
            .putString(KEY_BASELINE, trial.goal?.baseline?.toString())
            .putString(KEY_TARGET, trial.goal?.target?.toString())
            .apply()
    }

    fun recordVictory() {
        val next = index() + 1
        prefs.edit().clear().putInt(KEY_INDEX, next).apply()
    }

    /**
     * Drops the current trial and keeps the boss index. Workout history and player XP are not
     * stored here, so abandoning never changes them.
     */
    fun abandon() {
        val current = index()
        prefs.edit().clear().putInt(KEY_INDEX, current).apply()
    }

    companion object {
        fun prefsName(player: String) = "boss_v1_$player"

        private const val KEY_INDEX = "index"
        private const val KEY_STARTED = "started"
        private const val KEY_DAYS = "days"
        private const val KEY_ZONE = "zone"
        private const val KEY_EXERCISE = "exercise"
        private const val KEY_NAME = "name"
        private const val KEY_UNIT = "unit"
        private const val KEY_BASELINE = "baseline"
        private const val KEY_TARGET = "target"
    }
}
