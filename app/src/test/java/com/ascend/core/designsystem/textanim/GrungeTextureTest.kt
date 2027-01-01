package com.ascend.core.designsystem.textanim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrungeTextureTest {
    @Test
    fun `mask is deterministic for the same seed and size`() {
        val a = GrungeTexture.alphaMask(64, 32, 0.6f, 26)
        val b = GrungeTexture.alphaMask(64, 32, 0.6f, 26)
        assertTrue(a.contentEquals(b))
    }

    @Test
    fun `a new seed changes the scratch pattern`() {
        val a = GrungeTexture.alphaMask(64, 32, 0.6f, 26)
        val b = GrungeTexture.alphaMask(64, 32, 0.6f, 99)
        assertTrue(!a.contentEquals(b))
    }

    @Test
    fun `alpha stays in range and leaves most of the glyph intact`() {
        val mask = GrungeTexture.alphaMask(80, 40, 0.6f, 26)
        assertEquals(80 * 40, mask.size)
        assertTrue(mask.all { it in 0..255 })
        val mean = mask.average()
        assertTrue("mean alpha $mean should stay readable", mean > 90.0)
    }
}
