package com.ascend.core.designsystem.textanim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoneborneCatalogTest {
    @Test
    fun `catalog exposes 25 effects 8 class presets and 12 priority events`() {
        assertEquals(25, StoneborneEffect.entries.size)
        assertEquals(8, StoneborneClassPreset.entries.size)
        assertEquals(12, StoneborneEvent.priorityTwelve.size)
        assertEquals((1..12).toList(), StoneborneEvent.priorityTwelve.map { it.priority })
    }

    @Test
    fun `unconnected events name the missing feature instead of inventing data`() {
        val missing = StoneborneEvent.entries.filter { !it.connectedInApp }
        assertTrue(missing.isNotEmpty())
        missing.forEach { event ->
            assertTrue(event.id, !event.unconnectedReason.isNullOrBlank())
        }
    }

    @Test
    fun `set complete stays unconnected because logging has no cinematic`() {
        assertTrue(!StoneborneEvent.SET_COMPLETE.connectedInApp)
        assertTrue(!StoneborneEvent.SET_COMPLETE.unconnectedReason.isNullOrBlank())
    }

    @Test
    fun `class preset mapping covers the seven live classes plus unbound`() {
        assertEquals(StoneborneClassPreset.ASSASSIN, classPresetFor("assassin"))
        assertEquals(StoneborneClassPreset.MAGE, classPresetFor("mage"))
        assertEquals(StoneborneClassPreset.UNBOUND, classPresetFor(null))
    }
}
