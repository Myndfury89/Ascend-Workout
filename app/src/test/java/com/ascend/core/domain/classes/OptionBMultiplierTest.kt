package com.ascend.core.domain.classes

import com.ascend.core.model.AttributeType
import com.ascend.core.model.AttributeType.AGILITY
import com.ascend.core.model.AttributeType.DISCIPLINE
import com.ascend.core.model.AttributeType.ENDURANCE
import com.ascend.core.model.AttributeType.RECOVERY
import com.ascend.core.model.AttributeType.STRENGTH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Pins the approved **Option B** attribute multipliers (STR/END/AGI/DIS/REC) for the four promoted
 * classes, from `CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §6. Option A values must not slip in.
 */
class OptionBMultiplierTest {
    private val optionB: Map<String, Map<AttributeType, Double>> =
        mapOf(
            "assassin" to
                mapOf(STRENGTH to 0.85, ENDURANCE to 0.85, AGILITY to 1.50, DISCIPLINE to 1.30, RECOVERY to 0.70),
            "fighter" to
                mapOf(STRENGTH to 1.35, ENDURANCE to 1.30, AGILITY to 1.20, DISCIPLINE to 0.85, RECOVERY to 0.75),
            "ranger" to
                mapOf(STRENGTH to 0.75, ENDURANCE to 1.45, AGILITY to 1.30, DISCIPLINE to 0.95, RECOVERY to 0.80),
            "guardian" to
                mapOf(STRENGTH to 1.40, ENDURANCE to 1.25, AGILITY to 0.70, DISCIPLINE to 1.15, RECOVERY to 1.35),
        )

    @Test
    fun `option B values are exact for all twenty attributes`() {
        optionB.forEach { (id, expected) ->
            val def = ClassCatalog.byId(id)!!
            expected.forEach { (attr, value) ->
                assertEquals("$id $attr", value, def.attributeMultiplier(attr), 0.0)
            }
        }
    }

    @Test
    fun `option A values fail`() {
        // Option A gave the Assassin STR 0.90; Option B trimmed it to 0.85.
        assertNotEquals(0.90, ClassCatalog.ASSASSIN.attributeMultiplier(STRENGTH), 0.0)
        assertEquals(0.85, ClassCatalog.ASSASSIN.attributeMultiplier(STRENGTH), 0.0)
    }

    @Test
    fun `each class keeps its primary as its highest multiplier`() {
        optionB.keys.forEach { id ->
            val def = ClassCatalog.byId(id)!!
            val peak = def.attributeMultipliers.maxByOrNull { it.value }!!.key
            assertEquals("$id peak is a primary", true, peak in def.primaryAttributes)
        }
    }
}
