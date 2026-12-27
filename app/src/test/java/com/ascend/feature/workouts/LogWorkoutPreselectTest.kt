package com.ascend.feature.workouts

import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * TG-4: the Log Workout picker preselects the exercise named by the route argument and keeps the
 * default (first) when it is null, and its search matches by name or category. The route argument
 * itself defaults to null so the existing FAB navigation keeps working.
 */
class LogWorkoutPreselectTest {
    private fun exercise(
        id: String,
        name: String,
        category: String,
    ) = Exercise(
        id = id,
        name = name,
        category = category,
        primaryAttribute = AttributeType.ENDURANCE,
        measurementType = ObjectiveType.DURATION,
        defaultUnit = "seconds",
        isWeighted = false,
        preferredSetSize = null,
        tags = emptySet(),
        isBuiltIn = true,
    )

    private val catalog =
        listOf(
            exercise("ex-walk", "Walking", "Cardio"),
            exercise("ex-boxing", "Boxing", "Combat"),
            exercise("ex-bench", "Bench Press", "Weights"),
        )

    @Test
    fun `a route exercise id preselects that exercise`() {
        assertEquals("ex-boxing", resolvePreselectedExercise(catalog, "ex-boxing")?.id)
    }

    @Test
    fun `a null route id keeps the default first exercise`() {
        assertEquals("ex-walk", resolvePreselectedExercise(catalog, null)?.id)
    }

    @Test
    fun `an unknown id falls back to the first exercise`() {
        assertEquals("ex-walk", resolvePreselectedExercise(catalog, "ex-missing")?.id)
    }

    @Test
    fun `an empty catalog preselects nothing`() {
        assertNull(resolvePreselectedExercise(emptyList(), "ex-boxing"))
    }

    @Test
    fun `the default route argument is null so the FAB path is unaffected`() {
        assertNull(com.ascend.navigation.LogWorkout().exerciseId)
        assertEquals("ex-boxing", com.ascend.navigation.LogWorkout("ex-boxing").exerciseId)
    }

    @Test
    fun `picker search matches by name case-insensitively`() {
        assertEquals(listOf("Boxing"), filterLogExercises(catalog, "BOX").map { it.name })
    }

    @Test
    fun `picker search matches by category`() {
        assertEquals(listOf("Walking"), filterLogExercises(catalog, "cardio").map { it.name })
    }

    @Test
    fun `a blank query returns the whole catalog and no match returns nothing`() {
        assertEquals(catalog, filterLogExercises(catalog, "  "))
        assertEquals(emptyList<Exercise>(), filterLogExercises(catalog, "zzz"))
    }
}
