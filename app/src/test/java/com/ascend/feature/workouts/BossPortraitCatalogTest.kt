package com.ascend.feature.workouts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.domain.dungeon.AdaptiveBoss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class BossPortraitCatalogTest {
    @Test
    fun trialPortraitsMatchTheTwentyAdaptiveBossNames() {
        assertEquals(20, BossPortraitCatalog.trials.size)
        assertEquals(AdaptiveBoss.names, BossPortraitCatalog.trials.map { it.bossName })
        assertEquals("trial_1", BossPortraitCatalog.trials.first().trialId)
        assertEquals("svg/Zombie.svg", BossPortraitCatalog.trials.first().sourceSvg)
        assertEquals("trial_20", BossPortraitCatalog.trials.last().trialId)
        assertEquals("svg/Fallen-Angel.svg", BossPortraitCatalog.trials.last().sourceSvg)
        assertEquals(20, BossPortraitCatalog.trials.map { it.drawable }.toSet().size)
    }

    @Test
    fun everyTrialDrawableAndTheFallbackResolve() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BossPortraitCatalog.trials.forEachIndexed { index, entry ->
            assertEquals(entry.drawable, BossPortraitCatalog.drawableForIndex(index))
            assertNotNull(context.getDrawable(entry.drawable))
        }
        assertNull(BossPortraitCatalog.entryForIndex(-1))
        assertNull(BossPortraitCatalog.entryForIndex(20))
        assertEquals(BossPortraitCatalog.fallback, BossPortraitCatalog.drawableForIndex(-1))
        assertEquals(BossPortraitCatalog.fallback, BossPortraitCatalog.drawableForIndex(20))
        assertNotEquals(0, BossPortraitCatalog.fallback)
        assertNotNull(context.getDrawable(BossPortraitCatalog.fallback))
    }
}
