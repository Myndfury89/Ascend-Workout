package com.ascend.core.designsystem.textanim

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w360dp-h740dp")
class RewardCelebrationRenderTest {
    @get:Rule
    val compose = createComposeRule()

    private fun model() =
        RewardCelebrationModel(
            title = "TRAINING COMPLETE",
            subtitle = "Bench Press · 18 minutes",
            xp = 142,
            gains = listOf(CelebrationAttributeGain(AttributeType.STRENGTH, 4)),
            level = 3,
            leveledUp = false,
            xpIntoLevel = 80,
            xpToNextLevel = 400,
            spokenSummary = "Training complete. Bench Press. 142 XP.",
        )

    @Test
    fun `celebration shows live reward values and continue stays reachable`() {
        var continued = false
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    RewardCelebrationContent(model = model(), onContinue = { continued = true })
                }
            }
        }
        compose.onNodeWithContentDescription("TRAINING COMPLETE").assertExists()
        compose.onNodeWithText("+142 XP").assertExists()
        compose.onNodeWithText("Strength").assertExists()
        compose.onNodeWithText("+4").assertExists()
        compose.onNodeWithText("Level 3").assertExists()
        compose.onNodeWithText("Continue").assertIsDisplayed().performClick()
        assertTrue(continued)
    }

    @Test
    fun `skip jumps the celebration to the settled reward values`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec()) {
                    RewardCelebrationContent(model = model(), onContinue = {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Skip").performClick()
        compose.mainClock.advanceTimeBy(16)
        compose.onNodeWithText("+142 XP").assertExists()
        compose.onNodeWithText("Level 3").assertExists()
        compose.onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun `affinity line appears only when a real bonus is flagged`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    RewardCelebrationContent(
                        model = model().copy(classAffinityBonusApplied = true),
                        onContinue = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Class affinity bonus applied").assertExists()
    }

    @Test
    fun `training grounds header exposes the spoken title`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    TrainingGroundsHeader(play = false)
                }
            }
        }
        compose.onNodeWithContentDescription("Training Grounds").assertExists()
        compose.onNodeWithText("Every effort contributes to your ascension.").assertExists()
        compose.onNodeWithText("ASCEND").assertExists()
    }
}
