package com.ascend.feature.workouts

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * TG-4 regression: editing the picker's search field must invalidate the prior exercise selection
 * immediately — even if the exact name is typed back or the query is cleared — so a set can only be
 * logged against an exercise the user explicitly (re)picked, and never carries stale weight.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class LogWorkoutPickerSelectionTest {
    @get:Rule
    val compose = createComposeRule()

    private data class Added(val exerciseId: String, val value: Int, val weight: Double?)

    private fun exercise(
        id: String,
        name: String,
        category: String,
        unit: String,
        weighted: Boolean = false,
    ) = Exercise(
        id = id,
        name = name,
        category = category,
        primaryAttribute = AttributeType.STRENGTH,
        measurementType = if (weighted) ObjectiveType.WEIGHT_AND_REPS else ObjectiveType.DURATION,
        defaultUnit = unit,
        isWeighted = weighted,
        preferredSetSize = null,
        tags = emptySet(),
        isBuiltIn = true,
    )

    private fun render(
        exercises: List<Exercise>,
        preselectedId: String?,
        added: MutableList<Added>,
    ) {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                LogWorkoutContent(
                    state = LogWorkoutUiState(exercises = exercises, preselectedExerciseId = preselectedId),
                    onBack = {},
                    onTitleChange = {},
                    onDifficultyChange = {},
                    onAddSet = { ex, v, w, _ -> added += Added(ex.id, v, w) },
                    onDeleteSet = {},
                    onFinish = {},
                    onDismissCompletion = {},
                    weightUnit = WeightUnit.KILOGRAMS,
                )
            }
        }
    }

    private fun addSetButton() = compose.onNode(hasText("Add set") and hasClickAction())

    @Test
    fun `clearing and retyping the same name still blocks Add Set until an explicit re-pick`() {
        val catalog =
            listOf(
                exercise("ex-walk", "Walking", "AlphaCat", unit = "paces"),
                exercise("ex-box", "Boxing", "BetaCat", unit = "rounds"),
            )
        val added = mutableListOf<Added>()
        render(catalog, preselectedId = "ex-walk", added = added)

        // A valid preselection plus an amount makes Add Set available.
        compose.onNodeWithText("paces").performTextInput("30")
        addSetButton().assertIsEnabled()

        // Clear the field, then type the exact same name back: the old pick must not be reused.
        compose.onNodeWithText("Exercise").performTextClearance()
        compose.onNodeWithText("Exercise").performTextInput("Walking")
        addSetButton().assertIsNotEnabled()

        // An explicit pick from the menu re-enables logging, against the chosen exercise.
        compose.onNodeWithText("AlphaCat", substring = true).performClick()
        addSetButton().assertIsEnabled()
        addSetButton().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, added.size)
        assertEquals("ex-walk", added.single().exerciseId)
        assertEquals(30, added.single().value)
    }

    @Test
    fun `with same-name exercises the explicit pick decides identity, not the typed text`() {
        val catalog =
            listOf(
                exercise("ex-push-a", "Push Up", "CalisthenicsCat", unit = "reps"),
                exercise("ex-push-b", "Push Up", "StrengthCat", unit = "reps"),
            )
        val added = mutableListOf<Added>()
        render(catalog, preselectedId = "ex-push-a", added = added)

        compose.onNodeWithText("reps").performTextInput("12")

        // Retype the shared name; both same-name rows match the query.
        compose.onNodeWithText("Exercise").performTextClearance()
        compose.onNodeWithText("Exercise").performTextInput("Push Up")
        addSetButton().assertIsNotEnabled()

        // Pick the second same-name exercise by its distinct category.
        compose.onNodeWithText("StrengthCat", substring = true).performClick()
        addSetButton().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("ex-push-b"), added.map { it.exerciseId })
    }

    @Test
    fun `switching off a weighted exercise never logs its stale hidden weight`() {
        val catalog =
            listOf(
                exercise("ex-bench", "Bench Press", "WeightsCat", unit = "reps", weighted = true),
                exercise("ex-plank", "Plank", "CoreCat", unit = "seconds"),
            )
        val added = mutableListOf<Added>()
        render(catalog, preselectedId = "ex-bench", added = added)

        // Enter reps and a weight for the weighted exercise. "Weight (kg)" is the input's own label,
        // distinct from the screen's "Weight unit" selector label.
        compose.onNodeWithText("reps").performTextInput("5")
        compose.onNodeWithText("Weight (kg)").performTextInput("50")

        // Change to a non-weighted exercise; its weight field is gone and the weight must not survive.
        compose.onNodeWithText("Exercise").performTextClearance()
        compose.onNodeWithText("Exercise").performTextInput("Plank")
        compose.onNodeWithText("CoreCat", substring = true).performClick()

        // The weight input is hidden for the new exercise, so nothing can submit a stale weight.
        assertTrue(
            "weight field should be hidden for a non-weighted exercise",
            compose.onAllNodes(hasText("Weight (kg)")).fetchSemanticsNodes().isEmpty(),
        )
        addSetButton().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, added.size)
        assertEquals("ex-plank", added.single().exerciseId)
        assertNull("stale weight must not be logged for a non-weighted exercise", added.single().weight)
    }
}
