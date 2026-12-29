package com.ascend.feature.ascended

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.feature.ascended.model.AscendedClass
import com.ascend.feature.ascended.model.BodyBase
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** X5 back affordance: Your Ascended is a pushed screen and offers a Back control that pops. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class YourAscendedBackTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a bound figure shows a Back control that invokes onBack`() {
        var backInvoked = false
        compose.setContent {
            AscendTheme(darkTheme = true) {
                YourAscendedContent(
                    state =
                        YourAscendedUiState(
                            loading = false,
                            figureClass = AscendedClass.BERSERKER,
                            className = "Berserker",
                            bodyBase = BodyBase.MALE,
                            needsBodyBaseChoice = false,
                        ),
                    onChooseBodyBase = {},
                    onBack = { backInvoked = true },
                )
            }
        }
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        assertTrue("clicking Back must invoke onBack", backInvoked)
    }

    @Test
    fun `the first-open body base chooser still offers Back`() {
        var backInvoked = false
        compose.setContent {
            AscendTheme(darkTheme = true) {
                YourAscendedContent(
                    state = YourAscendedUiState(loading = false, needsBodyBaseChoice = true),
                    onChooseBodyBase = {},
                    onBack = { backInvoked = true },
                )
            }
        }
        compose.onNodeWithContentDescription("Back").performClick()
        assertTrue("Back must work from the body-base chooser too", backInvoked)
    }
}
