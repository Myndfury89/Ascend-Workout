@file:Suppress("MaxLineLength")

package com.ascend.feature.workouts

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.realm.RealmCatalog
import com.ascend.core.designsystem.realm.RealmEnvironment
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w390dp-h1100dp-xhdpi")
class PersonalBattleScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun firstTimeBossCardOnAshen() {
        val player = "shot-first-time"
        clearBossPrefs(player)
        capture("realm_boss_first_time.png") {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = false,
            )
        }
    }

    @Test
    fun laterBossVarkosOnAshen() {
        val player = "shot-later-boss"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 4).apply()
        capture("realm_boss_later_varkos.png") {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = false,
            )
        }
    }

    @Test
    fun firstTimeBossCardLightTheme() {
        val player = "shot-light"
        clearBossPrefs(player)
        capture("realm_boss_first_time_light.png", CaptureOptions(darkTheme = false, reducedMotion = true)) {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = true,
            )
        }
    }

    @Test
    fun cursedKnightBossCardOnAshen() {
        val player = "shot-cursed-knight"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 7).apply()
        capture("realm_boss_cursed_knight.png") {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = false,
            )
        }
    }

    @Test
    fun firstTimeBossCardReducedMotion() {
        val player = "shot-reduced-motion"
        clearBossPrefs(player)
        capture("realm_boss_reduced_motion.png", CaptureOptions(reducedMotion = true)) {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = false,
            )
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h1400dp-xhdpi")
    fun firstTimeBossCardLargeFont() {
        val player = "shot-large-font"
        clearBossPrefs(player)
        capture("realm_boss_large_font.png", CaptureOptions(reducedMotion = true, fontScale = 2f)) {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = true,
            )
        }
    }

    @Test
    fun activeTrialBossCardOnFrostspire() {
        val player = "shot-active-trial"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        BossTrialStore(prefs).save(AdaptiveBoss.starter(1L, "UTC"))
        capture("realm_boss_active_trial.png", CaptureOptions(realmLevel = 24)) {
            PersonalBattle(
                WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
                realm = RealmCatalog.realmForLevel(24),
                lowPerformance = false,
            )
        }
    }

    private fun capture(
        file: String,
        options: CaptureOptions = CaptureOptions(),
        card: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            AscendTheme(darkTheme = options.darkTheme) {
                CompositionLocalProvider(
                    LocalMotionSpec provides if (options.reducedMotion) MotionSpec.Reduced else MotionSpec.Full,
                    LocalDensity provides Density(density.density, options.fontScale),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        RealmEnvironment(
                            RealmCatalog.realmForLevel(options.realmLevel),
                            lowPerformance = options.reducedMotion,
                        )
                        Box(Modifier.padding(16.dp)) { card() }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1200)
        compose.onRoot().captureRoboImage("src/test/screenshots/$file")
    }

    private fun clearBossPrefs(player: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context
            .getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    private data class CaptureOptions(
        val darkTheme: Boolean = true,
        val reducedMotion: Boolean = false,
        val realmLevel: Int = 1,
        val fontScale: Float = 1f,
    )
}
