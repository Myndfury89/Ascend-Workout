package com.ascend.feature.workouts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.navigation.Calendar
import com.ascend.navigation.Progress
import com.ascend.navigation.Quests
import com.ascend.navigation.Status
import com.ascend.navigation.TopLevelDestination
import com.ascend.navigation.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * TG-3: the Workout tab exposes a Training Grounds entry, and the bottom bar still has exactly the
 * same five tabs (no sixth tab was added).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class WorkoutTabTrainingGroundsEntryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the training grounds entry is shown and opens training grounds`() {
        var opened = false
        compose.setContent {
            AscendTheme(darkTheme = true) { TrainingGroundsEntryCard(onOpenTrainingGrounds = { opened = true }) }
        }

        compose.onNodeWithText("Training Grounds").assertIsDisplayed()
        compose.onNodeWithText("Training Grounds").performClick()
        assertTrue(opened)
    }

    @Test
    fun `the bottom bar still has exactly the same five tabs`() {
        val routes = TopLevelDestination.entries.map { it.route }

        assertEquals(5, TopLevelDestination.entries.size)
        assertEquals(listOf(Status, Quests, Workout, Calendar, Progress), routes)
    }
}
