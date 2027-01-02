package com.ascend.feature.workouts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.domain.dungeon.AdaptiveBoss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        val prefs = context.getSharedPreferences("boss_v1_store_test", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 2).apply()
        val store = BossTrialStore(prefs)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))

        assertNotNull(store.readTrial())
        store.abandon()

        assertNull(store.readTrial())
        assertEquals(2, store.index())
    }
}
