package com.ascend.core.domain.classes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TrainingPathsTest {
    private val today = LocalDate.of(2026, 12, 13)
    private val first = TrainingDay(today, "fighter")

    @Test
    fun freshStartWaitsForTomorrow() {
        assertNull(TrainingPaths.assign(emptyList(), today, null, true))
        assertNull(TrainingPaths.assign(listOf(first), today, null, false))
        assertEquals("fighter", TrainingPaths.assign(listOf(first), today.plusDays(1), null, false))
        assertEquals("fighter", TrainingPaths.assign(listOf(first), today, null, true))
    }

    @Test
    fun evolutionCountsDaysAndKeepsTies() {
        val run = TrainingDay(today.minusDays(1), "ranger")
        val mixed = listOf(first, run, run)
        assertEquals("fighter", TrainingPaths.assign(mixed, today.plusDays(1), "fighter", false))
        val shifted = mixed + run.copy(date = today.minusDays(2))
        assertEquals("ranger", TrainingPaths.assign(shifted, today.plusDays(1), "fighter", false))
    }
}
