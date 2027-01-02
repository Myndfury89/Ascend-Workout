package com.ascend.feature.workouts

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.data.repository.ClassRepositoryImpl
import com.ascend.core.data.repository.PlayerRepositoryImpl
import com.ascend.core.data.repository.ProgressionEventRepositoryImpl
import com.ascend.core.data.repository.ProgressionRepositoryImpl
import com.ascend.core.data.repository.WorkoutRepositoryImpl
import com.ascend.core.database.AscendDatabase
import com.ascend.core.domain.classes.ClassRewardApplier
import com.ascend.core.domain.classes.MulticlassRewardCalculator
import com.ascend.core.domain.progression.AttributeProgressCalculator
import com.ascend.core.domain.progression.LevelCalculator
import com.ascend.core.domain.progression.ProgressionEventFactory
import com.ascend.core.domain.progression.ProgressionEventPublisher
import com.ascend.core.domain.progression.RankCalculator
import com.ascend.core.domain.progression.XpCalculator
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import com.ascend.core.model.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The credited training clock of a saved workout that is reopened after a break, driven through the
 * logger itself: time away must never be counted, whatever the player adds, deletes, or corrects.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class LogWorkoutResumeClockTest {
    private lateinit var db: AscendDatabase
    private lateinit var players: PlayerRepositoryImpl
    private lateinit var workouts: WorkoutRepositoryImpl

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db =
            Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                AscendDatabase::class.java,
            ).allowMainThreadQueries().build()
        val levels = LevelCalculator()
        val classes = ClassRepositoryImpl(db, db.classDao(), levels)
        val progression =
            ProgressionRepositoryImpl(db, db.playerDao(), db.xpDao(), db.attributeDao(), levels, RankCalculator())
        val publisher =
            ProgressionEventPublisher(
                ProgressionEventRepositoryImpl(db, db.progressionEventDao()),
                ProgressionEventFactory(),
                classes,
                levels,
            )
        players = PlayerRepositoryImpl(db, db.playerDao(), levels)
        workouts =
            WorkoutRepositoryImpl(
                db, db.workoutDao(), db.exerciseDao(), progression, XpCalculator(),
                AttributeProgressCalculator(), ClassRewardApplier(classes, MulticlassRewardCalculator()), publisher,
            )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `reopening a mixed workout selects the last logged exercise and keeps its time`() =
        runBlocking {
            val logger = openLogger()
            logger.logSet()
            val running = logger.uiState.first { it.ready }.exercises.single { it.id == "ex-run" }
            logger.addSet(running, 5000, null, 1500L).join()
            logger.saveForLater().join()

            val restored = openLogger(draft().id).uiState.first { it.ready && it.exercises.isNotEmpty() }
            val picked = resolvePreselectedExercise(restored.exercises, restored.preselectedExerciseId)
            assertEquals("ex-run", picked?.id)
            assertEquals(1500L, restored.sets.last().durationSeconds)
        }

    @Test
    fun `process restoration prefers the latest remaining set over the original route`() =
        runBlocking {
            val handle = SavedStateHandle(mapOf("exerciseId" to "ex-run", "workoutId" to null))
            val logger = openLogger(handle = handle)
            logger.logSet()
            val restored = openLogger(handle = handle).uiState.first { it.ready && it.exercises.isNotEmpty() }
            assertEquals("ex-pushup", restored.preselectedExerciseId)
            assertEquals(1, restored.sets.size)
        }

    private suspend fun openLogger(
        workoutId: String? = null,
        handle: SavedStateHandle = SavedStateHandle(mapOf("exerciseId" to null, "workoutId" to workoutId)),
    ): LogWorkoutViewModel {
        val logger =
            LogWorkoutViewModel(players, workouts, SeedExerciseCatalogUseCase(db.exerciseDao()), handle)
        logger.uiState.first { it.ready && it.exercises.isNotEmpty() }
        return logger
    }

    private suspend fun LogWorkoutViewModel.logSet() {
        val pushUps: Exercise = uiState.first { it.exercises.isNotEmpty() }.exercises.first { it.id == "ex-pushup" }
        addSet(pushUps, 10, null).join()
    }

    private suspend fun LogWorkoutViewModel.deleteLastSet() {
        deleteSet(db.workoutDao().getSets(draft().id).last().id).join()
    }

    private suspend fun draft() = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first().single()

    /** Ages every logged set, as if [seconds] had passed since. */
    private suspend fun letTimePass(seconds: Long) {
        val dao = db.workoutDao()
        dao.getSets(draft().id).forEach { dao.upsertSet(it.copy(completedAt = it.completedAt - seconds * 1000)) }
    }

    /** Two sets five minutes apart, then an hour away: the reopened logger starts at 300 active seconds. */
    private suspend fun reopenAfterBreak(): LogWorkoutViewModel {
        openLogger().run {
            logSet()
            letTimePass(FIVE_MINUTES)
            logSet()
        }
        letTimePass(ONE_HOUR)
        return openLogger(draft().id)
    }

    private suspend fun assertActiveSeconds(expected: Long) {
        val actual = requireNotNull(draft().durationSeconds)
        // Saved timestamps use the real clock, so allow a little rounding.
        assertTrue("expected about $expected seconds, was $actual", actual in expected - 2..expected + 2)
    }

    @Test
    fun `replacing the only set after a break does not count the break`() =
        runBlocking {
            val logger = reopenAfterBreak()
            logger.logSet()
            logger.deleteLastSet()
            logger.logSet()
            assertActiveSeconds(FIVE_MINUTES)

            // The clock keeps running normally from the replacement set.
            letTimePass(ONE_MINUTE)
            logger.logSet()
            assertActiveSeconds(FIVE_MINUTES + ONE_MINUTE)
        }

    @Test
    fun `deleting every set after a break and starting again does not count the break`() =
        runBlocking {
            val logger = reopenAfterBreak()
            logger.logSet()
            letTimePass(ONE_MINUTE)
            logger.logSet()
            repeat(2) { logger.deleteLastSet() }
            logger.logSet()
            assertActiveSeconds(FIVE_MINUTES)
        }

    @Test
    fun `rest after a kept set still counts when a later set is replaced`() =
        runBlocking {
            val logger = reopenAfterBreak()
            logger.logSet()
            letTimePass(ONE_MINUTE)
            logger.logSet()
            logger.deleteLastSet()
            letTimePass(ONE_MINUTE)
            logger.logSet()
            assertActiveSeconds(FIVE_MINUTES + 2 * ONE_MINUTE)
        }

    @Test
    fun `replacing a set in a workout that was never left keeps using its set times`() =
        runBlocking {
            val logger = openLogger()
            logger.logSet()
            letTimePass(ONE_MINUTE)
            logger.logSet()
            logger.deleteLastSet()
            logger.logSet()
            assertNull(draft().durationSeconds)
        }

    private companion object {
        const val ONE_MINUTE = 60L
        const val FIVE_MINUTES = 300L
        const val ONE_HOUR = 3600L
    }
}
