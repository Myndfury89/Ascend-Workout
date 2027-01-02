package com.ascend.feature.workouts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.domain.dungeon.AdaptiveBoss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "xxxhdpi")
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

    @Test
    fun trialPortraitsHaveNoNearWhiteOuterHalo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BossPortraitCatalog.trials.forEach { entry ->
            val bitmap = BitmapFactory.decodeResource(context.resources, entry.drawable)
            assertNotNull(entry.bossName, bitmap)
            val lightEdge = countNearWhiteOuterHalo(bitmap)
            assertTrue("${entry.bossName} still has a near-white outer halo ($lightEdge)", lightEdge < 600)
        }
    }

    @Test
    fun interiorHighlightsSurviveTheHaloCleanup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val kept =
            listOf(
                "Varkos" to BossPortraitCatalog.trials[4].drawable,
                "The Thousand Hands" to BossPortraitCatalog.trials[11].drawable,
                "The Dormant" to BossPortraitCatalog.trials[0].drawable,
            )
        kept.forEach { (name, drawable) ->
            val bitmap = BitmapFactory.decodeResource(context.resources, drawable)
            assertNotNull(name, bitmap)
            val interiorLight = countInteriorHighlights(bitmap)
            assertTrue("$name lost its interior highlights ($interiorLight)", interiorLight > 20)
        }
    }

    @Test
    fun trialPortraitsKeepEdgeClearance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BossPortraitCatalog.trials.forEach { entry ->
            val bitmap = BitmapFactory.decodeResource(context.resources, entry.drawable)
            assertNotNull(entry.bossName, bitmap)
            var borderHits = 0
            for (x in 0 until bitmap.width) {
                if (bitmap.getPixel(x, 0) ushr 24 != 0) borderHits++
                if (bitmap.getPixel(x, bitmap.height - 1) ushr 24 != 0) borderHits++
            }
            for (y in 0 until bitmap.height) {
                if (bitmap.getPixel(0, y) ushr 24 != 0) borderHits++
                if (bitmap.getPixel(bitmap.width - 1, y) ushr 24 != 0) borderHits++
            }
            assertTrue("${entry.bossName} is clipped at the bitmap edge ($borderHits)", borderHits == 0)
        }
    }

    private fun countNearWhiteOuterHalo(bitmap: Bitmap): Int {
        var lightEdge = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (isNearWhite(bitmap.getPixel(x, y)) && touchesTransparency(bitmap, x, y)) {
                    lightEdge++
                }
            }
        }
        return lightEdge
    }

    private fun countInteriorHighlights(bitmap: Bitmap): Int {
        var interiorLight = 0
        for (y in 1 until bitmap.height - 1) {
            for (x in 1 until bitmap.width - 1) {
                if (isNearWhite(bitmap.getPixel(x, y)) && !touchesTransparency(bitmap, x, y)) {
                    interiorLight++
                }
            }
        }
        return interiorLight
    }

    private fun isNearWhite(pixel: Int): Boolean {
        if (pixel ushr 24 == 0) return false
        val red = pixel shr 16 and 0xFF
        val green = pixel shr 8 and 0xFF
        val blue = pixel and 0xFF
        return red > 180 && green > 180 && blue > 180
    }

    private fun touchesTransparency(
        bitmap: Bitmap,
        x: Int,
        y: Int,
    ): Boolean {
        val onBorder = x == 0 || y == 0 || x == bitmap.width - 1
        if (onBorder || y == bitmap.height - 1) return true
        val neighborAlphas =
            listOf(
                bitmap.getPixel(x - 1, y),
                bitmap.getPixel(x + 1, y),
                bitmap.getPixel(x, y - 1),
                bitmap.getPixel(x, y + 1),
            ).map { it ushr 24 }
        return neighborAlphas.any { it == 0 }
    }
}
