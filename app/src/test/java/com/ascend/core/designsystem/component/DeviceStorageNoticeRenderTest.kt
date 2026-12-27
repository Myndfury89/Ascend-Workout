package com.ascend.core.designsystem.component

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.ascend.core.designsystem.theme.AscendTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** JVM render + accessibility smoke tests for the shared on-device storage notice. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class DeviceStorageNoticeRenderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the notice states that data is on-device and unrecoverable`() {
        compose.setContent {
            AscendTheme(darkTheme = true) {
                DeviceStorageNotice(
                    containerColor = Color(0xFF10151F),
                    borderColor = Color(0xFF6E76A0),
                    textColor = Color(0xFFD9E4FF),
                )
            }
        }
        compose.onNodeWithText("stored on this device", substring = true).assertIsDisplayed()
        compose.onNodeWithText("cannot recover them", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the notice renders at double font size`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2.0f)) {
                AscendTheme(darkTheme = true) {
                    DeviceStorageNotice(
                        containerColor = Color(0xFF0E1220),
                        borderColor = Color(0xFF232B47),
                        textColor = Color(0xFF8A93B5),
                    )
                }
            }
        }
        compose.onNodeWithText("Uninstalling Ascend or clearing app data", substring = true).assertIsDisplayed()
    }
}
