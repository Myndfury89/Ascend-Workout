package com.ascend.feature.ascended.classsheet

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.designsystem.theme.AscendTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** JVM render + interaction checks for the stateless class sheet body. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class ClassSheetRenderTest {
    @get:Rule
    val compose = createComposeRule()

    private val equipped =
        ClassSheetEntry(
            id = "berserker",
            name = "Berserker",
            title = "Breaker of Limits",
            awake = true,
            equipped = true,
            starter = true,
            classKey = ClassKey.BERSERKER,
            coverage = 0.0,
            progress = null,
            rankTier = RankTier.INITIATE,
        )
    private val awake =
        ClassSheetEntry(
            id = "monk",
            name = "Monk",
            title = "Master of the Vessel",
            awake = true,
            equipped = false,
            starter = true,
            classKey = ClassKey.MONK,
            coverage = 0.0,
            progress = null,
            rankTier = RankTier.INITIATE,
        )
    private val locked =
        ClassSheetEntry(
            id = "assassin",
            name = "Assassin",
            title = "Blade of the Instant",
            awake = false,
            equipped = false,
            starter = false,
            classKey = ClassKey.ASSASSIN,
            coverage = 0.1,
            progress = LockedProgress("Coverage 10% of 50% needed", "Speed: no qualifying training yet"),
            rankTier = RankTier.INITIATE,
        )

    private fun setSheet(
        onEquip: (String) -> Unit = {},
        onMessageShown: () -> Unit = {},
        message: String? = null,
        entries: List<ClassSheetEntry> = listOf(equipped, awake, locked),
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                AscendTheme(darkTheme = true) {
                    ClassSheetContent(
                        state =
                            ClassSheetUiState(
                                loading = false,
                                entries = entries,
                                equippedId = "berserker",
                                message = message,
                            ),
                        onEquip = onEquip,
                        onMessageShown = onMessageShown,
                    )
                }
            }
        }
    }

    @Test
    fun `a locked class is announced as locked with its progress`() {
        setSheet()
        compose.onNodeWithContentDescription("Assassin, locked", substring = true).assertExists()
        compose.onNodeWithContentDescription("Coverage 10% of 50% needed", substring = true).assertExists()
    }

    @Test
    fun `tapping a locked class does not equip`() {
        var equippedId: String? = null
        setSheet(onEquip = { equippedId = it })
        compose.onNodeWithContentDescription("Assassin, locked", substring = true).performClick()
        assertNull(equippedId)
    }

    @Test
    fun `tapping an awake class asks to confirm then equips`() {
        var equippedId: String? = null
        setSheet(onEquip = { equippedId = it })
        compose.onNodeWithText("Monk", substring = true).performClick()
        compose.onNodeWithText("Equip Monk?").assertIsDisplayed()
        compose.onNodeWithText("Equip").performClick()
        assertEquals("monk", equippedId)
    }

    @Test
    fun `the equipped class is marked equipped`() {
        setSheet()
        compose.onNodeWithText("Equipped").assertIsDisplayed()
    }

    @Test
    fun `a refusal message stays visible and is not auto-dismissed`() {
        var dismissed = false
        setSheet(onMessageShown = { dismissed = true }, message = "Assassin hasn't awakened yet.")
        // It must still be on screen after the frame settles — it is never auto-cleared.
        compose.waitForIdle()
        compose.onNodeWithText("Assassin hasn't awakened yet.").assertIsDisplayed()
        assertTrue("the message must not clear itself", !dismissed)
    }

    @Test
    fun `dismissing the refusal reports it shown`() {
        var dismissed = false
        setSheet(onMessageShown = { dismissed = true }, message = "Assassin hasn't awakened yet.")
        compose.onNodeWithText("Dismiss").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `tapping another class clears a lingering refusal`() {
        var dismissed = false
        setSheet(onMessageShown = { dismissed = true }, message = "Assassin hasn't awakened yet.")
        compose.onNodeWithText("Monk", substring = true).performClick()
        assertTrue(dismissed)
    }
}
