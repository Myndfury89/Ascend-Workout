package com.ascend.feature.ascended

import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.feature.ascended.model.AscendedClass
import com.ascend.feature.ascended.model.BodyBase
import com.ascend.feature.ascended.presentation.AscendedArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    /**
     * X5 routes the surface that must present every production class. Guard that each of the seven
     * classes round-trips by its id and has its own figure art name and its own sigil [ClassKey], so a
     * newly added class cannot silently fall back to the neutral base once the route is live.
     */
    @Test
    fun `every production class maps to its own avatar, art and sigil`() {
        AscendedClass.entries.forEach { cls ->
            assertEquals("${cls.id} must round-trip to its avatar", cls, productionAvatarClassOf(cls.id))
            BodyBase.entries.forEach { base ->
                assertEquals(
                    "ascended_${cls.id}_${base.name.lowercase()}",
                    AscendedArt.figureResourceName(cls, base),
                )
            }
            val sigil = ClassKey.entries.firstOrNull { it.name.equals(cls.id, ignoreCase = true) }
            assertNotNull("${cls.id} must have its own sigil ClassKey", sigil)
            assertTrue("a class sigil must not be the neutral fallback", sigil != ClassKey.NEUTRAL)
        }
    }
}
