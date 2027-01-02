package com.ascend.feature.workouts

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.realm.RealmCatalog
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossBandAssignment
import com.ascend.core.domain.dungeon.BossWeaknessCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w360dp-h1400dp")
class PersonalBattleRenderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a player with no workouts sees a starter boss card`() {
        val player = "first-time-player"
        clearBossPrefs(player)
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    WorkoutTabContent(
                        state = WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                        onResumeWorkout = {},
                        onLogWorkout = {},
                        onOpenTrainingGrounds = {},
                        realm = RealmCatalog.realmForLevel(1),
                        lowPerformance = true,
                    )
                }
            }
        }

        val opening = AdaptiveBoss.names[BossBandAssignment.sequence(player).first().bossIndex]
        val recommended = BossBandAssignment.recommendedLevel(BossBandAssignment.sequence(player).first().bossIndex)
        compose.onAllNodesWithContentDescription(opening).onFirst().assertIsDisplayed()
        compose.onNodeWithContentDescription(BOSS_BATTLE_HEADER).assertIsDisplayed()
        compose.onNodeWithText("1000/1000 HP").assertIsDisplayed()
        compose.onNodeWithText("Complete 1 normal workout").assertIsDisplayed()
        val weaknesses =
            BossWeaknessCatalog.panelText(BossBandAssignment.sequence(player).first().bossIndex)
        compose.onNodeWithText(weaknesses).assertIsDisplayed()
        compose.onNodeWithContentDescription(BOSS_STARTER_TITLE).assertIsDisplayed()
        compose.onNodeWithText(BOSS_STARTER_GOAL).assertIsDisplayed()
        compose.onNodeWithText("Start starter trial").assertIsDisplayed()
        compose.onNodeWithText("Recommended from level $recommended. Guidance only.").assertIsDisplayed()
        compose.onNodeWithText("Trial 1 of 20").assertDoesNotExist()
    }

    @Test
    fun `boss card stays readable at 200 percent font scale`() {
        val player = "large-font-player"
        clearBossPrefs(player)
        compose.setContent {
            val density = LocalDensity.current
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalMotionSpec provides MotionSpec.Reduced,
                    LocalDensity provides Density(density.density, fontScale = 2f),
                ) {
                    PersonalBattle(
                        WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                        realm = RealmCatalog.realmForLevel(1),
                        lowPerformance = true,
                    )
                }
            }
        }

        val opening = AdaptiveBoss.names[BossBandAssignment.sequence(player).first().bossIndex]
        compose.onAllNodesWithContentDescription(opening).onFirst().assertIsDisplayed()
        compose.onNodeWithContentDescription(BOSS_BATTLE_HEADER).assertIsDisplayed()
        compose.onNodeWithText("1000/1000 HP").assertIsDisplayed()
        compose.onNodeWithText(BOSS_STARTER_GOAL).assertIsDisplayed()
        compose.onNodeWithText("Start starter trial").assertIsDisplayed()
        compose.onNodeWithText("Trial 1 of 20").assertDoesNotExist()
    }

    @Test
    fun `abandon asks for confirmation and then clears only the trial`() {
        val player = "abandon-player"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1L, "UTC"))
        assertNotNull(store.readTrial())

        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    PersonalBattle(
                        WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                        realm = RealmCatalog.realmForLevel(24),
                        lowPerformance = true,
                    )
                }
            }
        }

        compose.onNodeWithText(BOSS_ABANDON_ACTION).assertIsDisplayed().performClick()
        compose.onNodeWithText(BOSS_ABANDON_TITLE).assertIsDisplayed()
        compose.onNodeWithText(BOSS_ABANDON_BODY).assertIsDisplayed()
        compose.onNodeWithText(BOSS_ABANDON_KEEP).performClick()
        compose.onNodeWithText(BOSS_ABANDON_ACTION).assertIsDisplayed()
        assertNotNull(store.readTrial())

        compose.onNodeWithText(BOSS_ABANDON_ACTION).performClick()
        compose.onNodeWithText(BOSS_ABANDON_CONFIRM).performClick()
        compose.onNodeWithText("Start starter trial").assertIsDisplayed()
        assertNull(store.readTrial())
        assertEquals(0, prefs.getInt("slot", 0))
    }

    @Test
    fun `pause keeps the trial and resume restores the active card`() {
        val player = "pause-player"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1L, "UTC"))

        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    PersonalBattle(
                        WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                        realm = RealmCatalog.realmForLevel(24),
                        lowPerformance = true,
                    )
                }
            }
        }

        compose.onNodeWithText(BOSS_PAUSE_ACTION).assertIsDisplayed().performClick()
        compose.onNodeWithText(BOSS_RESUME_ACTION).assertIsDisplayed()
        compose.onNodeWithText(BOSS_PAUSED_COPY).assertIsDisplayed()
        assertTrue(store.readTrial()!!.suspended)

        compose.onNodeWithText(BOSS_RESUME_ACTION).performClick()
        compose.onNodeWithText(BOSS_PAUSE_ACTION).assertIsDisplayed()
        assertFalse(store.readTrial()!!.suspended)
        assertNotNull(store.readTrial())
    }

    @Test
    fun `cleared bosses leave the normal workouts screen with no total`() {
        val player = "cleared-player"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", AdaptiveBoss.names.size).apply()
        compose.setContent {
            AscendTheme(darkTheme = true) {
                CompositionLocalProvider(LocalMotionSpec provides MotionSpec.Reduced) {
                    WorkoutTabContent(
                        state = WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                        onResumeWorkout = {},
                        onLogWorkout = {},
                        onOpenTrainingGrounds = {},
                        realm = RealmCatalog.realmForLevel(1),
                        lowPerformance = true,
                    )
                }
            }
        }

        compose.onNodeWithContentDescription(BOSS_BATTLE_HEADER).assertDoesNotExist()
        compose.onNodeWithText("All 20 adversaries defeated").assertDoesNotExist()
        compose.onNodeWithText("Training Grounds").assertIsDisplayed()
    }

    private fun clearBossPrefs(player: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context
            .getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
