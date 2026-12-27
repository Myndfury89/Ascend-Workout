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
                        RewardCelebration(
                            model =
                                RewardCelebrationModel(
                                    title = "TRAINING COMPLETE",
                                    subtitle =
                                        "A very long localized exercise name that must wrap cleanly · 128 minutes",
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
                                ),
                            onContinue = {},
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("src/test/screenshots/textanim_celebration_$name.png")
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
    }
}
