@file:Suppress("MaxLineLength")

package com.ascend.feature.workouts

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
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
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w390dp-h1800dp-xhdpi")
class PersonalBattleScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun firstTimeBossCardOnAshen() {
        val player = "shot-first-time"
        clearBossPrefs(player)
        capture("realm_boss_first_time.png") {
            workoutScreen(player)
        }
    }

    @Test
    fun laterBossVarkosOnAshen() {
        val player = "shot-later-boss"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 4).apply()
        capture("realm_boss_later_varkos.png") {
            workoutScreen(player)
        }
    }

    @Test
    fun firstTimeBossCardLightTheme() {
        val player = "shot-light"
        clearBossPrefs(player)
        capture("realm_boss_first_time_light.png", CaptureOptions(darkTheme = false, reducedMotion = true)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @Test
    fun cursedKnightBossCardOnAshen() {
        val player = "shot-cursed-knight"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", 7).apply()
        capture("realm_boss_cursed_knight.png") {
            workoutScreen(player)
        }
    }

    @Test
    fun firstTimeBossCardReducedMotion() {
        val player = "shot-reduced-motion"
        clearBossPrefs(player)
        capture("realm_boss_reduced_motion.png", CaptureOptions(reducedMotion = true)) {
            workoutScreen(player)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h1800dp-xhdpi")
    fun firstTimeBossCardLargeFont() {
        val player = "shot-large-font"
        clearBossPrefs(player)
        capture("realm_boss_large_font.png", CaptureOptions(reducedMotion = true, fontScale = 2f)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @Test
    fun activeTrialBossCardOnFrostspire() {
        val player = "shot-active-trial"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        BossTrialStore(prefs, player).save(AdaptiveBoss.starter(1L, "UTC"))
        capture("realm_boss_active_trial.png", CaptureOptions(realmLevel = 24)) {
            workoutScreen(player, realmLevel = 24)
        }
    }

    @Test
    fun seededPlayerAlphaBossCard() {
        val player = "seed-five"
        clearBossPrefs(player)
        capture("realm_boss_seed_alpha.png", CaptureOptions(reducedMotion = true)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @Test
    fun seededPlayerBravoBossCard() {
        val player = "player-a"
        clearBossPrefs(player)
        capture("realm_boss_seed_bravo.png", CaptureOptions(reducedMotion = true)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @Test
    fun suspendedTrialBossCard() {
        val player = "shot-suspended-trial"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, player)
        store.save(AdaptiveBoss.starter(1L, "UTC"))
        store.setPaused(true, 2L)
        capture("realm_boss_suspended_trial.png", CaptureOptions(reducedMotion = true)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @Test
    fun hitFeedbackRecap() {
        captureCriticalHit(HitShot("shot-hit", listOf(3.0), "realm_boss_hit.png", listOf(2_000L)))
    }

    @Test
    fun criticalHitMetGoalRecap() {
        captureCriticalHit(HitShot("shot-crit-met", listOf(5.0, 5.0, 5.0, 5.0), "realm_boss_critical_hit_met.png"))
    }

    @Test
    fun heavyCriticalRecap() {
        captureCriticalHit(HitShot("shot-heavy", listOf(5.0, 5.0, 8.0, 5.6), "realm_boss_heavy_critical.png"))
    }

    @Test
    fun personalRecordCriticalHitRecap() {
        captureCriticalHit(HitShot("shot-crit-pr", listOf(5.0, 5.0, 5.0, 6.0), "realm_boss_critical_hit_pr.png"))
    }

    @Test
    fun executionOverkillRecap() {
        captureCriticalHit(HitShot("shot-execution", listOf(5.0, 5.0, 5.0, 6.0), "realm_boss_execution_overkill.png"))
    }

    @Test
    fun weaknessEffectGuardBreak() {
        captureCriticalHit(
            HitShot(
                "shot-weakness",
                listOf(5.0, 5.0, 5.0, 5.0),
                "realm_boss_weakness_guard_break.png",
                lowPerformance = false,
            ),
        )
    }

    @Test
    fun hitFeedbackReducedMotion() {
        captureCriticalHit(
            HitShot("shot-hit-rm", listOf(3.0), "realm_boss_hit_reduced_motion.png", listOf(2_000L), true),
        )
    }

    @Test
    fun criticalHitReducedMotion() {
        captureCriticalHit(
            HitShot(
                "shot-crit-rm",
                listOf(5.0, 5.0, 5.0, 5.0),
                "realm_boss_critical_hit_reduced_motion.png",
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun heavyCriticalReducedMotion() {
        captureCriticalHit(
            HitShot(
                "shot-heavy-rm",
                listOf(5.0, 5.0, 8.0, 5.6),
                "realm_boss_heavy_critical_reduced_motion.png",
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun breakthroughReducedMotion() {
        captureCriticalHit(
            HitShot(
                "shot-pr-rm",
                listOf(5.0, 5.0, 5.0, 6.0),
                "realm_boss_breakthrough_reduced_motion.png",
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun executionReducedMotion() {
        captureCriticalHit(
            HitShot(
                "shot-exec-rm",
                listOf(5.0, 5.0, 5.0, 6.0),
                "realm_boss_execution_reduced_motion.png",
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun weaknessEffectReducedMotion() {
        captureCriticalHit(
            HitShot(
                "shot-weak-rm",
                listOf(5.0, 5.0, 5.0, 5.0),
                "realm_boss_weakness_reduced_motion.png",
                reducedMotion = true,
            ),
        )
    }

    private fun captureCriticalHit(shot: HitShot) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(shot.player), Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val store = BossTrialStore(prefs, shot.player)
        store.save(AdaptiveBoss.starter(1_000L, "UTC"))
        forceOpeningBoss(prefs, store, 0)
        val history =
            shot.times.mapIndexed { index, time ->
                runWorkout("${shot.player}-$time", shot.player, time, shot.distances[index])
            }
        capture(shot.file, CaptureOptions(reducedMotion = shot.reducedMotion)) {
            WorkoutTabContent(
                state = WorkoutsUiState(isLoading = false, workouts = history, player = shot.player, level = 1),
                onResumeWorkout = {},
                onLogWorkout = {},
                onOpenTrainingGrounds = {},
                realm = RealmCatalog.realmForLevel(1),
                lowPerformance = shot.lowPerformance,
            )
        }
    }

    private data class HitShot(
        val player: String,
        val distances: List<Double>,
        val file: String,
        val times: List<Long> = listOf(100L, 200L, 300L, 2_000L),
        val reducedMotion: Boolean = false,
        val lowPerformance: Boolean = true,
    )

    private fun runWorkout(
        id: String,
        player: String,
        time: Long,
        km: Double,
    ) = com.ascend.core.model.Workout(
        id,
        player,
        "Run",
        null,
        com.ascend.core.model.Difficulty.EASY,
        com.ascend.core.model.WorkoutStatus.COMPLETED,
        time,
        null,
        listOf(
            com.ascend.core.model.WorkoutSet(
                id,
                id,
                "run",
                "Run",
                null,
                0,
                null,
                null,
                null,
                km,
                km,
                "km",
                time,
            ),
        ),
    )

    @Test
    fun clearedBossesReturnToNormalWorkouts() {
        val player = "shot-cleared"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BossTrialStore.prefsName(player), Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("index", AdaptiveBoss.names.size).apply()
        capture("realm_boss_ended_normal.png", CaptureOptions(reducedMotion = true)) {
            workoutScreen(player, lowPerformance = true)
        }
    }

    @androidx.compose.runtime.Composable
    private fun workoutScreen(
        player: String,
        realmLevel: Int = 1,
        lowPerformance: Boolean = false,
    ) {
        WorkoutTabContent(
            state = WorkoutsUiState(isLoading = false, workouts = emptyList(), player = player, level = 1),
            onResumeWorkout = {},
            onLogWorkout = {},
            onOpenTrainingGrounds = {},
            realm = RealmCatalog.realmForLevel(realmLevel),
            lowPerformance = lowPerformance,
        )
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
                        card()
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1200)
        compose.onRoot().captureRoboImage("src/test/screenshots/$file")
    }

    private fun forceOpeningBoss(
        prefs: android.content.SharedPreferences,
        store: BossTrialStore,
        bossIndex: Int,
    ) {
        val rest = store.sequence().drop(1).joinToString(";") { "${it.bossIndex}:${it.variant.name}" }
        val opening = "$bossIndex:WORKOUT"
        val sequence = if (rest.isBlank()) opening else "$opening;$rest"
        prefs.edit().putString("sequence", sequence).apply()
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
