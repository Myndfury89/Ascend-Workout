package com.ascend.feature.training

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class TrainingGroundsRenderTest {
    @get:Rule
    val compose = createComposeRule()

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

    private fun populatedState(favorites: Set<String> = emptySet()) =
        trainingGroundsUiState(
            listOf(
                exercise("ex-walk", "Walking", "Cardio"),
                exercise("ex-boxing", "Boxing", "Combat"),
            ),
            favorites,
            query = "",
            tab = TrainingGroundsTab.ALL,
        )

    @Test
    fun `renders the header, tagline, category and rows`() {
        compose.setContent { AscendTheme(darkTheme = true) { TrainingGroundsContent(populatedState()) } }

        compose.onNodeWithContentDescription("Training Grounds").assertIsDisplayed()
        compose.onNodeWithText("ASCEND").assertIsDisplayed()
        compose.onNodeWithText("Every effort contributes to your ascension.").assertIsDisplayed()
        // "Cardio" appears as a section header and inside the Walking row.
        compose.onAllNodesWithText("Cardio").onFirst().assertExists()
        compose.onNodeWithText("Walking").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Boxing"))
        compose.onNodeWithText("Boxing").assertExists()
    }

    @Test
    fun `a favorite shows the favorites band first`() {
        compose.setContent {
            AscendTheme(darkTheme = true) { TrainingGroundsContent(populatedState(setOf("ex-boxing"))) }
        }
        compose.onNodeWithText("FAVORITE TRAINING").assertExists()
    }

    @Test
    fun `opening the catalog shows loading instead of a false search result`() {
        compose.setContent { AscendTheme(darkTheme = true) { TrainingGroundsContent(TrainingGroundsUiState()) } }

        compose.onNodeWithText("Loading exercises…").assertIsDisplayed()
        compose.onNodeWithText("No exercises match your search.").assertDoesNotExist()
    }

    @Test
    fun `an empty search result shows a clear message`() {
        val empty = trainingGroundsUiState(emptyList(), emptySet(), query = "zzz", tab = TrainingGroundsTab.ALL)
        compose.setContent { AscendTheme(darkTheme = true) { TrainingGroundsContent(empty) } }

        compose.onNodeWithText("No exercises match your search.").assertIsDisplayed()
    }

    @Test
    fun `an empty favorites tab shows the favorites hint`() {
        val empty = trainingGroundsUiState(emptyList(), emptySet(), query = "", tab = TrainingGroundsTab.FAVORITES)
        compose.setContent { AscendTheme(darkTheme = true) { TrainingGroundsContent(empty) } }

        compose.onNodeWithText("No favorites yet. Tap the star on any exercise to add it here.").assertExists()
    }

    @Test
    fun `tapping the star toggles the favorite`() {
        var toggled: String? = null
        compose.setContent {
            AscendTheme(darkTheme = true) {
                TrainingGroundsContent(populatedState(), onToggleFavorite = { toggled = it })
            }
        }
        compose.onNodeWithContentDescription("Favorite Walking").performClick()
        assertEquals("ex-walk", toggled)
    }

    @Test
    fun `tapping a row selects that exercise`() {
        var selected: String? = null
        compose.setContent {
            AscendTheme(darkTheme = true) {
                TrainingGroundsContent(populatedState(), onExerciseSelected = { selected = it })
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Walking"))
        compose.onNodeWithContentDescription("Open Walking").performTouchInput { click(centerLeft) }
        assertEquals("ex-walk", selected)
    }

    @Test
    fun `the favorites chip switches the tab`() {
        var tab: TrainingGroundsTab? = null
        compose.setContent {
            AscendTheme(darkTheme = true) {
                TrainingGroundsContent(populatedState(), onTabChange = { tab = it })
            }
        }
        compose.onNodeWithText("Favorites").performClick()
        assertEquals(TrainingGroundsTab.FAVORITES, tab)
    }

    @Test
    fun `the back affordance invokes onBack`() {
        var backCalled = false
        compose.setContent {
            AscendTheme(darkTheme = true) { TrainingGroundsContent(populatedState(), onBack = { backCalled = true }) }
        }
        compose.onNodeWithText("‹ Back").performClick()
        assertTrue(backCalled)
    }
}
