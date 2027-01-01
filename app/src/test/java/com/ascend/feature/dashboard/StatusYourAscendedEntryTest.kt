package com.ascend.feature.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ascend.core.designsystem.theme.AscendTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** X5 Status entry: the "Your Ascended" action sits with the Status chrome and routes on tap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class StatusYourAscendedEntryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the Your Ascended entry is shown regardless of the Community flag`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                StatusUtilityActions(
                    communityEnabled = false,
                    onViewBuild = {},
                    onAccount = {},
                )
            }
        }
        compose.onNodeWithText("View your build").assertIsDisplayed()
        compose.onNodeWithText("Your Ascended").assertIsDisplayed()
    }

    @Test
    fun `tapping Your Ascended invokes the route callback`() {
        var opened = false
        compose.setContent {
            AscendTheme(darkTheme = true) {
                StatusUtilityActions(
                    communityEnabled = true,
                    onViewBuild = {},
                    onAccount = {},
                    onYourAscended = { opened = true },
                )
            }
        }
        compose.onNodeWithText("Your Ascended").performClick()
        assertTrue("tapping Your Ascended must invoke onYourAscended", opened)
    }
}
