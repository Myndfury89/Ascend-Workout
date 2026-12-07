package com.ascend.feature.onboarding

import com.ascend.core.domain.classes.ClassCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingClassSelectabilityTest {
    private val berserker = ClassCatalog.BERSERKER
    private val monk = ClassCatalog.MONK
    private val mage = ClassCatalog.MAGE
    private val warden = ClassCatalog.BERSERKER.copy(id = "warden", name = "Warden", startsAwake = false)

    @Test
    fun `starters and the recommendation are selectable`() {
        val selectable =
            selectableClassIds(
                definitions = listOf(berserker, monk, mage, warden),
                awakeIds = setOf("berserker", "monk", "mage"),
                recommendedId = "warden",
            )
        assertEquals(setOf("berserker", "monk", "mage", "warden"), selectable)
    }

    @Test
    fun `a locked non-recommended class is not selectable`() {
        val selectable =
            selectableClassIds(
                definitions = listOf(berserker, monk, mage, warden),
                awakeIds = setOf("berserker", "monk", "mage"),
                recommendedId = "berserker",
            )
        assertTrue(selectable.contains("berserker"))
        assertTrue(selectable.contains("monk"))
        assertTrue(selectable.contains("mage"))
        assertFalse(selectable.contains("warden"))
    }

    @Test
    fun `ids without a definition are never selectable`() {
        val selectable =
            selectableClassIds(
                definitions = listOf(berserker, monk),
                awakeIds = setOf("berserker", "assassin"),
                recommendedId = "ranger",
            )
        assertEquals(setOf("berserker"), selectable)
        assertFalse(selectable.contains("assassin"))
        assertFalse(selectable.contains("ranger"))
    }
}
