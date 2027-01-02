package com.ascend.feature.workouts

import android.content.Context
import android.content.SharedPreferences
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossTrial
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
        val ready = playerId.isNotEmpty()
        if (ready) {
            creditActiveTrial(context, playerId, history, now)
        }
    }

    private fun creditActiveTrial(
        context: Context,
        playerId: String,
        history: List<Workout>,
        now: Long,
    ) {
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(playerId), Context.MODE_PRIVATE)
        val store = BossTrialStore(prefs, playerId)
        val trial = store.readTrial()
        if (trial != null && !trial.suspended) {
            creditAndAward(store, prefs, trial, history, now)
        }
    }

    private fun creditAndAward(
        store: BossTrialStore,
        prefs: SharedPreferences,
        trial: BossTrial,
        history: List<Workout>,
        now: Long,
    ) {
        val credited = AdaptiveBoss.creditedSessions(trial, history, now)
        store.recordCredits(credited.map { it.id })
        val session = credited.maxByOrNull { it.performedAt } ?: return
        val rewards = BossRewardStore(prefs)
        val recap = AdaptiveBoss.score(trial, history, now, rewards = rewards.state()).recap ?: return
        rewards.awardFromRecap(recap, session.id, trial.bossIndex, now)
    }
}
