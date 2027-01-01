package com.ascend.core.designsystem.textanim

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
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import com.ascend.feature.training.TrainingGroundsContent
import com.ascend.feature.training.TrainingGroundsTab
import com.ascend.feature.training.trainingGroundsUiState
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class TextAnimationScreenshotTest(
    private val name: String,
    private val qualifiers: String,
) {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun applyQualifiers() {
        RuntimeEnvironment.setQualifiers(qualifiers)
    }

    @Test
    fun celebrationFitsScreen() {
        captureCelebration(reduced = true, suffix = "reduced")
    }

    @Test
    fun celebrationFullMotionSettledFitsScreen() {
        captureCelebration(reduced = false, suffix = "full")
    }

    @Test
    fun trainingGroundsLibraryFitsScreen() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            val scaled = if (name == "font2") Density(density.density, fontScale = 2f) else density
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec.Reduced,
                    LocalDensity provides scaled,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        TrainingGroundsContent(libraryState())
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.onRoot().captureRoboImage("src/test/screenshots/textanim_tg_library_${name}_reduced.png")
    }

    @Test
    fun trainingGroundsLibraryFullMotionFitsScreen() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            val scaled = if (name == "font2") Density(density.density, fontScale = 2f) else density
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec(),
                    LocalDensity provides scaled,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        TrainingGroundsContent(libraryState())
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1800)
        compose.onRoot().captureRoboImage("src/test/screenshots/textanim_tg_library_${name}_full.png")
    }

    @Test
    fun trainingGroundsHeaderFitsScreen() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            val scaled = if (name == "font2") Density(density.density, fontScale = 2f) else density
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec.Reduced,
                    LocalDensity provides scaled,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        BackgroundCharacters()
                        TrainingGroundsHeader(play = false)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.onRoot().captureRoboImage("src/test/screenshots/textanim_tg_header_$name.png")
    }

    private fun captureCelebration(
        reduced: Boolean,
        suffix: String,
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            val scaled = if (name == "font2") Density(density.density, fontScale = 2f) else density
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides if (reduced) MotionSpec.Reduced else MotionSpec(),
                    LocalDensity provides scaled,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        RewardCelebrationContent(
                            model = celebrationModel(),
                            onContinue = {},
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(if (reduced) 500 else 4000)
        compose.onRoot().captureRoboImage("src/test/screenshots/textanim_celebration_${name}_$suffix.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data(): List<Array<String>> =
            listOf(
                arrayOf("small", "w320dp-h640dp-hdpi"),
                arrayOf("phone", "w390dp-h844dp-xhdpi"),
                arrayOf("large", "w412dp-h915dp-xxhdpi"),
                arrayOf("landscape", "w844dp-h390dp-xhdpi"),
                arrayOf("font2", "w360dp-h740dp-xhdpi"),
            )

        private fun celebrationModel() =
            RewardCelebrationModel(
                title = "TRAINING COMPLETE",
                subtitle = "A very long localized exercise name that must wrap cleanly · 128 minutes",
                xp = 1280,
                gains =
                    listOf(
                        CelebrationAttributeGain(AttributeType.STRENGTH, 12),
                        CelebrationAttributeGain(AttributeType.ENDURANCE, 9),
                        CelebrationAttributeGain(AttributeType.DISCIPLINE, 3),
                    ),
                level = 12,
                leveledUp = true,
                xpIntoLevel = 240,
                xpToNextLevel = 1800,
                spokenSummary = "Training complete.",
                levelBefore = 11,
                xpIntoLevelBefore = 1600,
                xpToNextLevelBefore = 1700,
            )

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

        private fun libraryState() =
            trainingGroundsUiState(
                listOf(
                    exercise("ex-walk", "Walking", "Cardio"),
                    exercise("ex-box", "Boxing", "Combat"),
                    exercise("ex-bench", "Bench Press", "Weights"),
                    exercise("ex-run", "Treadmill Run", "Cardio"),
                ),
                favoriteIds = setOf("ex-walk", "ex-box"),
                query = "",
                tab = TrainingGroundsTab.ALL,
            )
    }
}
