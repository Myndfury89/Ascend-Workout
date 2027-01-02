package com.ascend.feature.workouts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossBandAssignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class BossTrialStoreTest {
    @Test
    fun abandonClearsTheTrialAndKeepsTheBossIndex() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "store-abandon"
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 2).apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))

        assertNotNull(store.readTrial())
        store.abandon()

        assertNull(store.readTrial())
        assertEquals(2, store.currentBossIndex())
    }

    @Test
    fun pauseAndResumeKeepTheSameTrial() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "store-pause"
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))

        store.setPaused(true, 2_000L)
        val paused = store.readTrial()
        assertNotNull(paused)
        assertTrue(paused!!.suspended)
        assertEquals(2_000L, paused.suspendedAt)

        store.setPaused(false, 3_000L)
        val resumed = store.readTrial()
        assertNotNull(resumed)
        assertFalse(resumed!!.suspended)
        assertEquals(3_000L, resumed.resumedAt)
        assertEquals(1_000L, resumed.started)
    }

    @Test
    fun migrationKeepsAnInProgressLegacyTrialAndCurrentBoss() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "store-migrate"
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs
            .edit()
            .clear()
            .putInt("index", 3)
            .putLong("started", 5_000L)
            .putInt("days", 2)
            .putString("zone", "UTC")
            .apply()
        val store = BossTrialStore(prefs, player)

        val trial = store.readTrial()
        assertNotNull(trial)
        assertEquals(5_000L, trial!!.started)
        assertEquals(3, store.currentBossIndex())
        assertEquals(3, prefs.getInt("slot", 0))
        assertEquals(BossBandAssignment.SCHEMA, prefs.getInt("schema", 0))
        assertEquals(AdaptiveBoss.names.size, store.sequence().size)
    }

    @Test
    fun creditedWorkoutsAreStoredOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "store-credit"
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))
        store.recordCredits(listOf("w1"))
        store.recordCredits(listOf("w1", "w1"))
        assertEquals(setOf("w1"), store.readTrial()!!.creditedWorkoutIds)
    }

    @Test
    fun recordMarkIsGrantedOncePerBossAndSurvivesVictoryAndAbandon() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = "store-record-mark"
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))
        val rewards = BossRewardStore(prefs)
        val recap =
            AdaptiveBoss.score(
                store.readTrial()!!.copy(bossIndex = 0),
                listOf(
                    runSession(100L, 5.0),
                    runSession(200L, 5.0),
                    runSession(300L, 5.0),
                    runSession(2_000L, 6.0),
                ),
                2_000L,
            ).recap!!
        rewards.awardFromRecap(recap, "pr-1", 0, 2_000L)
        rewards.awardFromRecap(recap, "pr-1", 0, 2_000L)
        rewards.awardFromRecap(recap.copy(verifiedPr = true), "pr-2", 0, 3_000L)
        assertEquals(setOf(0), rewards.recordMarks())
        assertEquals(2, rewards.state().lifetimePrCount)

        store.recordVictory()
        assertEquals(setOf(0), BossRewardStore(prefs).recordMarks())
        store.save(AdaptiveBoss.starter(4_000L, "UTC"))
        store.abandon()
        assertEquals(setOf(0), BossRewardStore(prefs).recordMarks())
        assertEquals(2, BossRewardStore(prefs).state().lifetimePrCount)
    }

    private fun runSession(
        time: Long,
        km: Double,
    ) = com.ascend.core.model.Workout(
        "run-$time",
        "me",
        "Run",
        null,
        com.ascend.core.model.Difficulty.EASY,
        com.ascend.core.model.WorkoutStatus.COMPLETED,
        time,
        null,
        listOf(
            com.ascend.core.model.WorkoutSet(
                "run-$time",
                "run-$time",
                "run",
                "Run",
                null,
                0,
                null,
                null,
                null,
                km,
                km,
                "km",
                time,
            ),
        ),
    )
}
