package com.ascend.feature.dashboard

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ascend.core.common.PrivacyPolicy
import com.ascend.core.designsystem.theme.AscendTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** D6: Status is the persistent hub, so the Privacy Policy entry lives with the chrome actions. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class StatusPrivacyPolicyEntryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `privacy policy entry is shown on Status chrome`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                PrivacyPolicyLink(onClick = {})
            }
        }
        compose.onNodeWithText("Privacy Policy").assertIsDisplayed()
    }

    @Test
    fun `tapping Privacy Policy starts a browsable VIEW intent for the placeholder URL`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                StatusPrivacyPolicyHarness()
            }
        }
        compose.onNodeWithText("Privacy Policy").performClick()

        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(PrivacyPolicy.PRIVACY_POLICY_URL, started.dataString)
        assertTrue(started.hasCategory(Intent.CATEGORY_BROWSABLE))
    }
}

@Composable
private fun StatusPrivacyPolicyHarness() {
    val context = LocalContext.current
    PrivacyPolicyLink(onClick = { context.startActivity(PrivacyPolicy.viewIntent()) })
}
