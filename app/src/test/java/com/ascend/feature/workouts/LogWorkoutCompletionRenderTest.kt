package com.ascend.feature.workouts

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.realm.RealmAtmosphereState
import com.ascend.core.designsystem.realm.RealmAtmosphereViewModel
import com.ascend.core.designsystem.textanim.CelebrationAttributeGain
import com.ascend.core.designsystem.textanim.RewardCelebrationModel
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A finished workout must show the reward celebration with the live result. An earlier integration
 * of the logger branches kept building the model but silently fell back to a plain dialog.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w360dp-h740dp")
class LogWorkoutCompletionRenderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a finished workout shows the reward celebration and continue leaves the logger`() {
        var dismissed = false
        val owner = ownerWithAtmosphere()
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec.Reduced,
                    LocalViewModelStoreOwner provides owner,
                ) {
                    LogWorkoutContent(
                        state = LogWorkoutUiState(ready = true, completion = completion()),
                        onBack = {},
                        onTitleChange = {},
                        onDifficultyChange = {},
                        onAddSet = { _, _, _, _ -> },
                        onDeleteSet = {},
                        onFinish = {},
                        onDismissCompletion = { dismissed = true },
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("TRAINING COMPLETE").assertExists()
        compose.onNodeWithText("+142 XP").assertExists()
        compose.onNodeWithText("Strength").assertExists()
        compose.onNodeWithText("Continue").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    private fun completion() =
        WorkoutCompletionInfo(
            xp = 142,
            leveledUp = false,
            newLevel = 3,
            celebration =
                RewardCelebrationModel(
                    title = "TRAINING COMPLETE",
                    subtitle = "Running",
                    xp = 142,
                    gains = listOf(CelebrationAttributeGain(AttributeType.STRENGTH, 4)),
                    level = 3,
                    leveledUp = false,
                    xpIntoLevel = 80,
                    xpToNextLevel = 400,
                    spokenSummary = "Training complete. Running. 142 XP.",
                ),
        )

    /** The celebration resolves its backdrop ViewModel from the store, so seed it without Hilt. */
    private fun ownerWithAtmosphere(): ViewModelStoreOwner {
        val atmosphere = mockk<RealmAtmosphereViewModel>(relaxed = true)
        every { atmosphere.state } returns MutableStateFlow(RealmAtmosphereState())
        val owner =
            object : ViewModelStoreOwner {
                override val viewModelStore = ViewModelStore()
            }
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = atmosphere as T
            }
        ViewModelProvider(owner, factory)[RealmAtmosphereViewModel::class.java]
        return owner
    }
}
