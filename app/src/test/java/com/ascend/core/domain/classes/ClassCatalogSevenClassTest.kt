package com.ascend.core.domain.classes

import com.ascend.core.domain.build.BuildClass
import com.ascend.core.domain.build.ClassBuildSignatures
import com.ascend.core.model.ActivityTags
import com.ascend.core.model.AttributeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the seven-class catalog after Pathways PR 5: the four promoted classes carry the approved
 * titles, favored tags/styles (frozen against the retired preview catalog), Option B multipliers, and
 * presentation keys — while the three starters stay byte-for-byte unchanged.
 */
class ClassCatalogSevenClassTest {
    /** The favored tags the retired preview catalog advertised, frozen so promotion cannot drift them. */
    private val formerPreviewTags: Map<String, Set<String>> =
        mapOf(
            "assassin" to setOf(ActivityTags.EXPLOSIVE, ActivityTags.HIGH_INTENSITY_CARDIO, ActivityTags.COMBAT),
            "fighter" to
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.COMBAT,
                    ActivityTags.HIGH_INTENSITY_CARDIO,
                    ActivityTags.MUSCULAR_ENDURANCE,
                ),
            "ranger" to setOf(ActivityTags.STEADY_STATE_CARDIO, ActivityTags.MUSCULAR_ENDURANCE, ActivityTags.BALANCE),
            "guardian" to
                setOf(
                    ActivityTags.HEAVY_STRENGTH,
                    ActivityTags.MUSCULAR_ENDURANCE,
                    ActivityTags.RECOVERY,
                    ActivityTags.BALANCE,
                ),
        )

    /** The training styles the retired preview catalog advertised, frozen verbatim. */
    private val formerPreviewStyles: Map<String, List<String>> =
        mapOf(
            "assassin" to
                listOf(
                    "Sprint intervals",
                    "Boxing",
                    "Agility drills",
                    "Footwork",
                    "Reaction work",
                    "Explosive calisthenics",
                ),
            "fighter" to
                listOf(
                    "Mixed resistance training",
                    "Boxing or martial arts",
                    "Circuits",
                    "Conditioning",
                    "Functional strength",
                    "Balanced athletic development",
                ),
            "ranger" to
                listOf(
                    "Running",
                    "Hiking",
                    "Walking distance",
                    "Outdoor conditioning",
                    "Coordination",
                    "Steady-state endurance",
                ),
            "guardian" to
                listOf(
                    "Loaded carries",
                    "Core stability",
                    "Controlled strength",
                    "Work capacity",
                    "Recovery consistency",
                    "Injury-conscious substitutions",
                ),
        )

    @Test
    fun `seven unique ids in catalog order`() {
        val ids = ClassCatalog.ALL.map { it.id }
        assertEquals(listOf("berserker", "monk", "mage", "assassin", "fighter", "ranger", "guardian"), ids)
        assertEquals("ids are unique", ids.size, ids.toSet().size)
    }

    @Test
    fun `titles match the approved strings`() {
        assertEquals("Blade of the Instant", ClassCatalog.ASSASSIN.classTitle)
        assertEquals("Champion of the Round", ClassCatalog.FIGHTER.classTitle)
        assertEquals("Walker of the Long Road", ClassCatalog.RANGER.classTitle)
        assertEquals("Bulwark of the Line", ClassCatalog.GUARDIAN.classTitle)
    }

    @Test
    fun `favored tags equal the former preview tags`() {
        formerPreviewTags.forEach { (id, tags) ->
            assertEquals("$id tags", tags, ClassCatalog.byId(id)!!.favoredTags)
        }
    }

    @Test
    fun `favored categories match the former preview styles verbatim`() {
        formerPreviewStyles.forEach { (id, styles) ->
            assertEquals("$id styles", styles, ClassCatalog.byId(id)!!.favoredWorkoutCategories)
        }
    }

    @Test
    fun `new class multipliers are within 0_70 to 1_50 on 0_05 steps and the primary is the peak`() {
        listOf(ClassCatalog.ASSASSIN, ClassCatalog.FIGHTER, ClassCatalog.RANGER, ClassCatalog.GUARDIAN).forEach { def ->
            def.attributeMultipliers.forEach { (attr, v) ->
                assertTrue("${def.id} $attr in range", v in 0.70..1.50)
                assertEquals("${def.id} $attr on 0.05 step", 0.0, Math.round(v * 100).toDouble() % 5.0, 0.0)
            }
        }
    }

    @Test
    fun `every class's highest multiplier is one of its primary attributes`() {
        ClassCatalog.ALL.forEach { def ->
            val peak = def.attributeMultipliers.maxByOrNull { it.value }!!.key
            assertTrue("${def.id} peak $peak must be primary", peak in def.primaryAttributes)
        }
    }

    @Test
    fun `new classes do not start awake`() {
        listOf(ClassCatalog.ASSASSIN, ClassCatalog.FIGHTER, ClassCatalog.RANGER, ClassCatalog.GUARDIAN).forEach {
            assertFalse("${it.id} must stay locked", it.startsAwake)
        }
    }

    @Test
    fun `starter definitions are unchanged by the promotion`() {
        val awake = ClassCatalog.ALL.filter { it.startsAwake }.map { it.id }.toSet()
        assertEquals(setOf("berserker", "monk", "mage"), awake)

        val berserker = ClassCatalog.BERSERKER
        assertEquals("Breaker of Limits", berserker.classTitle)
        assertEquals(1.50, berserker.attributeMultipliers[AttributeType.STRENGTH]!!, 0.0)
        assertEquals("FORCE", berserker.uniqueProficiencyKey)
        assertEquals("ember", berserker.presentation.accentTokenKey)

        val monk = ClassCatalog.MONK
        assertEquals("BODY_MASTERY", monk.uniqueProficiencyKey)
        assertEquals("aqua", monk.presentation.accentTokenKey)
        assertEquals(listOf(AttributeType.DISCIPLINE, AttributeType.AGILITY), monk.primaryAttributes)

        val mage = ClassCatalog.MAGE
        assertEquals("ENERGY_CONTROL", mage.uniqueProficiencyKey)
        assertEquals("recovery", mage.presentation.accentTokenKey)
        assertEquals(1.50, mage.attributeMultipliers[AttributeType.ENDURANCE]!!, 0.0)
    }

    @Test
    fun `every definition maps to a build class and a signature`() {
        ClassCatalog.ALL.forEach { def ->
            val buildClass = BuildClass.fromId(def.id)
            assertNotNull("${def.id} must map to a BuildClass", buildClass)
            assertNotNull("${def.id} must have a build signature", ClassBuildSignatures.of(buildClass!!))
        }
    }

    @Test
    fun `assassin accent token is nightshade, never violet`() {
        assertEquals("nightshade", ClassCatalog.ASSASSIN.presentation.accentTokenKey)
        assertFalse(ClassCatalog.ASSASSIN.presentation.accentTokenKey == "violet")
    }
}
