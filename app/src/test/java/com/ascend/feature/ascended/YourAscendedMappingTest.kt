package com.ascend.feature.ascended

import com.ascend.feature.ascended.model.AscendedClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The class id -> production avatar mapping: all seven classes map; unbound/retired/unknown -> base. */
class YourAscendedMappingTest {
    @Test
    fun `starter classes map to their avatar`() {
        assertEquals(AscendedClass.BERSERKER, productionAvatarClassOf("berserker"))
        assertEquals(AscendedClass.MONK, productionAvatarClassOf("monk"))
        assertEquals(AscendedClass.MAGE, productionAvatarClassOf("mage"))
    }

    @Test
    fun `the four Pathways classes map to their avatar`() {
        assertEquals(AscendedClass.ASSASSIN, productionAvatarClassOf("assassin"))
        assertEquals(AscendedClass.FIGHTER, productionAvatarClassOf("fighter"))
        assertEquals(AscendedClass.RANGER, productionAvatarClassOf("ranger"))
        assertEquals(AscendedClass.GUARDIAN, productionAvatarClassOf("guardian"))
    }

    @Test
    fun `unbound resolves to the neutral base figure`() {
        assertNull(productionAvatarClassOf(null))
    }

    @Test
    fun `retired and unknown classes resolve to the neutral base figure`() {
        assertNull(productionAvatarClassOf("magician")) // retired id must not map after the rename
        assertNull(productionAvatarClassOf("totally-unknown"))
    }
}
