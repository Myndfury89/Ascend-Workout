@file:Suppress("MaxLineLength", "MagicNumber")

package com.ascend.core.designsystem.realm

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.textanim.RewardCelebrationContent
import com.ascend.core.designsystem.textanim.RewardCelebrationModel
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import com.ascend.core.model.onboarding.OptionalSex
import com.ascend.feature.onboarding.OnboardingScaffold
import com.ascend.feature.onboarding.OnboardingUiState
import com.ascend.feature.onboarding.OriginClosingScreen
import com.ascend.feature.training.TrainingGroundsContent
import com.ascend.feature.training.TrainingGroundsTab
import com.ascend.feature.training.trainingGroundsUiState
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w390dp-h844dp-xhdpi")
class RealmWorldScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onboardingPhysicalProfile() {
        capture("realm_onboarding_profile.png", fontScale = 1f) {
            Box(Modifier.fillMaxSize()) {
                RealmEnvironment(RealmCatalog.realmForLevel(1), lowPerformance = true)
                OnboardingScaffold(
                    title = "Physical profile",
                    subtitle = "Age and physiological sex are separate.",
                    progressIndex = 1,
                    progressTotal = 3,
                    onBack = {},
                    onNext = {},
                ) {
                    com.ascend.feature.onboarding.BasicProfileStep(
                        com.ascend.feature.onboarding.OnboardingDraft(displayName = "Kai"),
                        {},
                        {},
                    )
                }
            }
        }
    }

    @Test
    fun onboardingClosingScreen() {
        capture("realm_onboarding_closing.png", fontScale = 1f) {
            Box(Modifier.fillMaxSize()) {
                RealmEnvironment(RealmCatalog.realmForLevel(1), lowPerformance = true)
                OriginClosingScreen(OnboardingUiState(loading = false), onBegin = {})
            }
        }
    }

    @Test
    fun trainingGroundsFrostspire() {
        capture("realm_training_grounds_frostspire.png", fontScale = 1f) {
            Box(Modifier.fillMaxSize()) {
                RealmEnvironment(RealmCatalog.realmForLevel(24), lowPerformance = true)
                AscendedPortrait(classId = "assassin", sex = OptionalSex.FEMALE)
                TrainingGroundsContent(libraryState())
            }
        }
    }

    @Test
    fun workoutCompletionFrostspire() {
        capture("realm_workout_complete_frostspire.png", fontScale = 1f) {
            RewardCelebrationContent(
                model =
                    RewardCelebrationModel(
                        title = "TRAINING COMPLETE",
                        subtitle = "Boxing · 40 minutes",
                        xp = 320,
                        gains = emptyList(),
                        level = 24,
                        leveledUp = false,
                        xpIntoLevel = 400,
                        xpToNextLevel = 1000,
                        spokenSummary = "Training complete.",
                    ),
                onContinue = {},
                realm = RealmCatalog.realmForLevel(24),
                showCharacter = true,
                classId = "assassin",
                sex = OptionalSex.FEMALE,
                lowPerformance = true,
            )
        }
    }

    @Test
    fun frostspireUnlockReveal() {
        capture("realm_unlock_frostspire.png", fontScale = 1f) {
            RealmUnlockOverlay(realm = RealmCatalog.realmForLevel(20), onContinue = {}, lowPerformance = true)
        }
    }

    @Test
    fun trainingGroundsTwoHundredPercent() {
        capture("realm_training_grounds_font2.png", fontScale = 2f) {
            Box(Modifier.fillMaxSize()) {
                RealmEnvironment(RealmCatalog.realmForLevel(24), lowPerformance = true)
                AscendedPortrait(classId = "assassin", sex = OptionalSex.FEMALE)
                TrainingGroundsContent(libraryState())
            }
        }
    }

    private fun capture(
        file: String,
        fontScale: Float,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec.Reduced,
                    LocalDensity provides Density(density.density, fontScale),
                ) {
                    content()
                }
            }
        }
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("src/test/screenshots/$file")
    }

    private fun exercise(
        id: String,
        name: String,
        category: String,
        attribute: AttributeType,
    ) = Exercise(id, name, category, attribute, ObjectiveType.DURATION, "seconds", false, null, emptySet(), true)

    private fun libraryState() =
        trainingGroundsUiState(
            listOf(
                exercise("ex-walk", "Walking", "Cardio", AttributeType.ENDURANCE),
                exercise("ex-box", "Boxing", "Combat", AttributeType.AGILITY),
                exercise("ex-bench", "Bench Press", "Weights", AttributeType.STRENGTH),
            ),
            favoriteIds = setOf("ex-walk", "ex-box"),
            query = "",
            tab = TrainingGroundsTab.ALL,
        )
}
