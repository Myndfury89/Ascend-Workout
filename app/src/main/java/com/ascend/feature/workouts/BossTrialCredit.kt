package com.ascend.feature.workouts

import android.content.Context
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.model.Workout

/**
 * Credits completed workouts toward an active trial without requiring the boss card to be open.
 * Each workout id is stored once.
 */
internal object BossTrialCredit {
    fun apply(
        context: Context,
        playerId: String,
        history: List<Workout>,
        now: Long = System.currentTimeMillis(),
    ) {
        if (playerId.isEmpty()) return
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(playerId), Context.MODE_PRIVATE)
        val store = BossTrialStore(prefs, playerId)
        val trial = store.readTrial() ?: return
        if (trial.suspended) return
        val credited = AdaptiveBoss.creditedSessions(trial, history, now).map { it.id }
        store.recordCredits(credited)
    }
}
