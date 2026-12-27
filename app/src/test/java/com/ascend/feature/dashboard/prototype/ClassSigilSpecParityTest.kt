package com.ascend.feature.dashboard.prototype

import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.core.designsystem.sigil.ClassSigilCatalog
import com.ascend.core.designsystem.sigil.SigilClassStyleCatalog
import com.ascend.core.designsystem.sigil.StatusClassVariant
import com.ascend.core.designsystem.sigil.classKey
import com.ascend.core.designsystem.sigil.prototypeVariantOrNull
import com.ascend.core.designsystem.sigil.statusVariant
import com.ascend.core.designsystem.theme.StatusPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Guards that the data catalog reproduces the pre-refactor `accentBlend` colour choices exactly. */
class ClassSigilSpecParityTest {
    @Test
    fun `every variant maps to the class key of the same name`() {
        StatusClassVariant.entries.forEach { assertEquals(it.name, it.classKey().name) }
        assertEquals(StatusClassVariant.entries.size, StatusClassVariant.entries.map { it.classKey() }.toSet().size)
        StatusClassVariant.entries.forEach { assertEquals(it, it.classKey().prototypeVariantOrNull()) }
    }

    @Test
    fun `every class key now has its own prototype variant of the same name`() {
        // PR 8 wired the four Pathways classes 1:1, so no key rides on Neutral anymore.
        ClassKey.entries.forEach { key ->
            assertNotNull("ClassKey ${key.name} must have a prototype variant", key.prototypeVariantOrNull())
            assertEquals(key.name, key.statusVariant().name)
            assertEquals(key.prototypeVariantOrNull(), key.statusVariant())
        }
    }

    @Test
    fun `the four Pathways variants keep the same style as their class key so goldens do not drift`() {
        listOf(
            StatusClassVariant.ASSASSIN to ClassKey.ASSASSIN,
            StatusClassVariant.FIGHTER to ClassKey.FIGHTER,
            StatusClassVariant.RANGER to ClassKey.RANGER,
            StatusClassVariant.GUARDIAN to ClassKey.GUARDIAN,
        ).forEach { (variant, key) ->
            assertEquals(SigilClassStyleCatalog.styleFor(key), SigilClassStyleCatalog.styleFor(variant))
        }
    }

    @Test
    fun `palette matches the original accentBlend`() {
        val c = ClassSigilCatalog
        assertEquals(StatusPalette.ember, c.Berserker.palette.accentFor(warm = true))
        assertEquals(StatusPalette.violetBright, c.Berserker.palette.accentFor(warm = false))
        assertEquals(StatusPalette.cyanSoft, c.Monk.palette.accentFor(warm = true))
        assertEquals(StatusPalette.cyanSoft, c.Monk.palette.accentFor(warm = false))
        assertEquals(StatusPalette.violet, c.Mage.palette.accentFor(warm = true))
        assertEquals(StatusPalette.violet, c.Mage.palette.accentFor(warm = false))
        assertEquals(StatusPalette.infoLine, c.Neutral.palette.accentFor(warm = true))
        assertEquals(StatusPalette.infoLine, c.Neutral.palette.accentFor(warm = false))
        assertEquals(StatusPalette.nightshade, c.Assassin.palette.accentFor(warm = true))
        assertEquals(StatusPalette.nightshade, c.Assassin.palette.accentFor(warm = false))
    }
}
