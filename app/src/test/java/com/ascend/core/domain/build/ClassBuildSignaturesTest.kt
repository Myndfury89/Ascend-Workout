package com.ascend.core.domain.build

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassBuildSignaturesTest {
    @Test
    fun `all seven classes have a signature`() {
        assertEquals(BuildClass.entries.toSet(), ClassBuildSignatures.ALL.map { it.buildClass }.toSet())
    }

    @Test
    fun `activity never appears in a class signature`() {
        ClassBuildSignatures.ALL.forEach { sig ->
            assertTrue(
                "${sig.buildClass} must not weight Activity",
                BuildCharacteristic.ACTIVITY !in sig.weights.keys,
            )
        }
    }

    @Test
    fun `every weight is in the open unit range and every class has a defining characteristic`() {
        ClassBuildSignatures.ALL.forEach { sig ->
            sig.weights.forEach { (_, w) -> assertTrue(w.weight > 0.0 && w.weight <= 1.0) }
            assertNotNull("${sig.buildClass} needs a top characteristic", sig.topCharacteristic)
        }
    }

    @Test
    fun `every build class maps to exactly one signature`() {
        // Awakening, not the build vocabulary, decides whether a class is usable, so BuildClass has no
        // `active` flag — every one of the seven is a real class with a signature.
        assertEquals(BuildClass.entries.size, ClassBuildSignatures.ALL.size)
        BuildClass.entries.forEach { assertNotNull("${it.id} needs a signature", ClassBuildSignatures.of(it)) }
    }

    @Test
    fun `speed and distance always carry a metric or product provenance, never tag-only`() {
        ClassBuildSignatures.ALL.forEach { sig ->
            listOf(BuildCharacteristic.SPEED, BuildCharacteristic.DISTANCE).forEach { c ->
                sig.weights[c]?.let { w ->
                    assertTrue(
                        "${sig.buildClass} $c cannot be tag-derived (tags have no speed/distance axis)",
                        WeightSource.METRIC in w.sources || WeightSource.PRODUCT in w.sources,
                    )
                }
            }
        }
    }
}
