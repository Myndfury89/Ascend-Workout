package com.ascend.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutSourceTest {
    @Test
    fun combinedSourcesKeepEverySession() {
        val counts = (List(6) { "je.fit" } + List(3) { "com.sec.android.app.shealth" }).groupingBy(::workoutSourceName)
        assertEquals(mapOf("JEFIT" to 6, "Samsung Health" to 3), counts.eachCount())
        assertEquals("JEFIT", workoutSourceName("com.jefit.jefit"))
    }

    @Test
    fun onlyImportedTitlesChange() {
        assertEquals("Strength · JEFIT", workoutTitle("hc-123", "Strength · je.fit"))
        assertEquals("Strength · je.fit", workoutTitle("manual", "Strength · je.fit"))
    }
}
