package com.ascend.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.onboarding.PrimaryGoal
import com.ascend.core.model.onboarding.TrainingDaysPerWeek
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** JVM render + accessibility smoke tests for the onboarding UI (no emulator, no animation clock). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class OnboardingRenderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the eligibility screen is neutral and non-shaming`() {
        compose.setContent { AscendTheme { AgeIneligibleScreen() } }
        compose.onNodeWithText("Not available yet").assertIsDisplayed()
        compose.onNodeWithText("Nothing has been saved.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the scaffold shows an accessible step indicator and advances on next`() {
        var advanced = false
        compose.setContent {
            AscendTheme {
                OnboardingScaffold(
                    title = "Your goals",
                    subtitle = null,
                    progressIndex = 3,
                    progressTotal = 10,
                    onBack = {},
                    onNext = { advanced = true },
                ) { OnboardingHint("hint") }
            }
        }
        compose.onNodeWithContentDescription("Step 3 of 10").assertIsDisplayed()
        compose.onNodeWithText("Your goals").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        assertTrue(advanced)
    }

    @Test
    fun `selection is exposed to accessibility as selected, not colour alone`() {
        compose.setContent {
            AscendTheme {
                SingleChoice(
                    options = PrimaryGoal.entries.toList(),
                    selected = PrimaryGoal.STRENGTH,
                    label = { it.displayName },
                    onSelect = {},
                )
            }
        }
        compose.onNodeWithContentDescription("Strength, selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Endurance, not selected").assertExists()
    }

    @Test
    fun `the stepper renders under large font scaling`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.8f)) {
                AscendTheme {
                    OnboardingScaffold(
                        title = "Equipment & environment",
                        subtitle = "Optional",
                        progressIndex = 5,
                        progressTotal = 10,
                        onBack = {},
                        onNext = {},
                    ) { OnboardingHint("Your plan only suggests what you can do.") }
                }
            }
        }
        compose.onNodeWithText("Equipment & environment").assertIsDisplayed()
    }

    @Test
    fun `training history omits import and honestly directs to manual when import is unavailable`() {
        compose.setContent {
            AscendTheme {
                TrainingHistoryStep(draft = OnboardingDraft(), importAvailable = false, onDraft = {})
            }
        }
        // The two honest, available paths are offered...
        compose.onNodeWithText("Enter my current abilities").assertIsDisplayed()
        compose.onNodeWithText("I'm just starting").assertIsDisplayed()
        // ...but import is not presented as a working action, and the user is directed to manual entry.
        compose.onAllNodesWithText("Import my training history").assertCountEquals(0)
        compose.onNodeWithText("import isn't available", substring = true).assertIsDisplayed()
    }

    @Test
    fun `training history offers import only when it is available`() {
        compose.setContent {
            AscendTheme {
                TrainingHistoryStep(draft = OnboardingDraft(), importAvailable = true, onDraft = {})
            }
        }
        compose.onNodeWithText("Import my training history").assertIsDisplayed()
        compose.onAllNodesWithText("import isn't available", substring = true).assertCountEquals(0)
    }

    @Test
    fun `the review distinguishes unanswered days from choosing flexible`() {
        val draft = mutableStateOf(OnboardingDraft())
        compose.setContent { AscendTheme { PlanReviewStep(draft.value, null) } }
        compose.onNodeWithText("— · —").assertExists()
        compose.onNodeWithText("Flexible", substring = true).assertDoesNotExist()

        compose.runOnIdle { draft.value = draft.value.copy(trainingDays = TrainingDaysPerWeek.FLEXIBLE) }
        compose.onNodeWithText("Flexible · —").assertExists()
        compose.runOnIdle { draft.value = draft.value.copy(trainingDays = TrainingDaysPerWeek.ONE) }
        compose.onNodeWithText("1 day · —").assertExists()
    }

    @Test
    fun `the centered message renders welcome-style content`() {
        compose.setContent {
            AscendTheme { CenteredMessage("Your Ascension Begins", "Begin your assessment.") { OnboardingHint("Reduced motion") } }
        }
        compose.onNodeWithText("Your Ascension Begins").assertIsDisplayed()
    }

    @Test
    fun `the profile shows the storage warning before entering a name`() {
        compose.setContent {
            AscendTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BasicProfileStep(draft = OnboardingDraft(), onDraft = {}, onAge = {})
                }
            }
        }
        compose.onNodeWithText("stored on this device", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ascend cannot recover them if you lose this device", substring = true).assertExists()
    }

    @Test
    fun `the required safety switch is labelled and toggles from its text`() {
        var draft by mutableStateOf(OnboardingDraft())
        compose.setContent {
            AscendTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PhysiologyLimitationsStep(draft) { update -> draft = update(draft) }
                }
            }
        }
        val row = compose.onNodeWithContentDescription("I understand the safety note")
        row.performScrollTo().assertIsOff()
        compose.onNodeWithText("I understand", substring = true).performClick()
        row.assertIsOn()
        assertTrue(draft.safetyAcknowledged)
    }

    @Test
    fun `the welcome reduced motion switch is labelled and toggles from its text`() {
        var reduced by mutableStateOf(false)
        compose.setContent { AscendTheme { WelcomeScreen(reduced, { reduced = it }, onBegin = {}) } }
        compose.onNodeWithText("Reduced motion", substring = true).assertIsOff().performClick().assertIsOn()
        assertTrue(reduced)
    }
}
