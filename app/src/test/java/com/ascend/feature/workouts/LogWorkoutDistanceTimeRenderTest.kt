package com.ascend.feature.workouts

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.ascend.core.common.WeightUnit
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import com.ascend.core.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression coverage for the optional distance-set time field (K10 / Pathways PR 9):
 * the field only appears for DISTANCE exercises, a captured time is forwarded as
 * `durationSeconds`, a blank time forwards null, invalid input blocks the Add button,
 * and the logged row surfaces a stored pace time only for distance sets.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class LogWorkoutDistanceTimeRenderTest {
    @get:Rule
    val compose = createComposeRule()

    private val running =
        Exercise(
            id = "ex-run", name = "Running", category = "Cardio", primaryAttribute = AttributeType.ENDURANCE,
            measurementType = ObjectiveType.DISTANCE, defaultUnit = "metres", isWeighted = false,
            preferredSetSize = null, tags = emptySet(), isBuiltIn = true,
        )
    private val pushUps =
        Exercise(
            id = "ex-pushup", name = "Push-ups", category = "Bodyweight", primaryAttribute = AttributeType.STRENGTH,
            measurementType = ObjectiveType.REPETITIONS, defaultUnit = "reps", isWeighted = false,
            preferredSetSize = null, tags = emptySet(), isBuiltIn = true,
        )

    private fun captures(): MutableList<List<Any?>> = mutableListOf()

    private fun setContent(
        exercises: List<Exercise>,
        sets: List<WorkoutSet> = emptyList(),
        preselectedId: String? = null,
        onAddSet: (Exercise, Int, Double?, Long?) -> Unit = { _, _, _, _ -> },
    ) {
        val state = LogWorkoutUiState(exercises = exercises, sets = sets, preselectedExerciseId = preselectedId)
        compose.setContent {
            AscendTheme(darkTheme = true) {
                LogWorkoutContent(
                    state = state, onBack = {}, onTitleChange = {}, onDifficultyChange = {},
                    onAddSet = onAddSet, onDeleteSet = {}, onFinish = {}, onDismissCompletion = {},
                    weightUnit = WeightUnit.KILOGRAMS,
                )
            }
        }
    }

    @Test
    fun `time field shows for a distance exercise`() {
        setContent(exercises = listOf(running))
        compose.onNodeWithText("Time (mm:ss)").assertExists()
    }

    @Test
    fun `repetition exercises omit optional time`() {
        setContent(exercises = listOf(pushUps))
        compose.onNodeWithText("Time (mm:ss)").assertDoesNotExist()
    }

    @Test
    fun `changing the library pick drops the previous time and requires an explicit choice`() {
        val captured = captures()
        val cycling = running.copy(id = "ex-cycle", name = "Cycling", category = "Bike")
        setContent(exercises = listOf(cycling, running), preselectedId = running.id) { ex, v, w, d ->
            captured += listOf(ex.id, v, w, d)
        }
        compose.onNodeWithText("metres").performTextInput("5000")
        compose.onNodeWithText("Time (mm:ss)").performTextInput("25:00")
        compose.onNodeWithText("Exercise").performTextClearance()
        compose.onNodeWithText("Exercise").performTextInput("Cycling")
        compose.onNode(hasText("Add set") and hasClickAction()).assertIsNotEnabled()
        compose.onNodeWithText("Bike", substring = true).performClick()
        compose.onNodeWithText("25:00").assertDoesNotExist()
        compose.onNode(hasText("Add set") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(listOf("ex-cycle", 5000, null, null)), captured)
    }

    @Test
    fun `a valid time is forwarded as durationSeconds`() {
        val captured = captures()
        setContent(exercises = listOf(running), onAddSet = { ex, v, w, d -> captured += listOf(ex.id, v, w, d) })

        compose.onNodeWithText("metres").performTextInput("5000")
        compose.onNodeWithText("Time (mm:ss)").performTextInput("25:00")
        compose.onNode(hasText("Add set") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(listOf("ex-run", 5000, null, 1500L)), captured)
    }

    @Test
    fun `a blank time forwards null duration`() {
        val captured = captures()
        setContent(exercises = listOf(running), onAddSet = { ex, v, w, d -> captured += listOf(ex.id, v, w, d) })

        compose.onNodeWithText("metres").performTextInput("5000")
        compose.onNode(hasText("Add set") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, captured.size)
        assertEquals("ex-run", captured[0][0])
        assertNull(captured[0][3])
    }

    @Test
    fun `an invalid time disables the add button`() {
        setContent(exercises = listOf(running))
        compose.onNodeWithText("metres").performTextInput("5000")
        compose.onNodeWithText("Time (mm:ss)").performTextInput("1:301")
        compose.onNode(hasText("Add set") and hasClickAction()).assertIsNotEnabled()
    }

    @Test
    fun `logged distance set shows the stored time but a duration set does not`() {
        val runSet =
            WorkoutSet(
                id = "s1", workoutId = "w1", exerciseId = "ex-run", exerciseName = "Running", primaryAttribute = null,
                orderIndex = 0, reps = null, weight = null, durationSeconds = 1500L, distance = 5000.0,
                volume = 5000.0, unit = "metres", completedAt = 0,
            )
        val plankSet =
            WorkoutSet(
                id = "s2", workoutId = "w1", exerciseId = "ex-plank", exerciseName = "Plank", primaryAttribute = null,
                orderIndex = 1, reps = null, weight = null, durationSeconds = 60L, distance = null,
                volume = 60.0, unit = "seconds", completedAt = 0,
            )
        setContent(exercises = listOf(running), sets = listOf(runSet, plankSet))

        compose.onNodeWithText("in 25:00", substring = true).assertExists()
        compose.onNodeWithText("Plank", substring = true).assertExists()
        compose.onNodeWithText("in 1:00", substring = true).assertDoesNotExist()
    }
}
