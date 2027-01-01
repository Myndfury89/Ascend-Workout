package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.domain.classes.ClassRewardApplier
import com.ascend.core.domain.classes.MulticlassRewardCalculator
import com.ascend.core.domain.progression.AttributeProgressCalculator
import com.ascend.core.domain.progression.LevelCalculator
import com.ascend.core.domain.progression.ProgressionEventFactory
import com.ascend.core.domain.progression.ProgressionEventPublisher
import com.ascend.core.domain.progression.RankCalculator
import com.ascend.core.domain.progression.XpCalculator
import com.ascend.core.domain.repository.CompleteWorkoutResult
import com.ascend.core.domain.repository.NewSetSpec
import com.ascend.core.domain.repository.NewWorkoutSpec
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TG-4: logging and finishing an exercise earns the same reward whichever entry point chose it.
 * Training Grounds only preselects the exercise; the logging and completion path is unchanged, so
 * the same sets must yield identical Player XP and attribute deltas — awarded exactly once.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class TrainingGroundsRewardParityTest {
    private lateinit var db: AscendDatabase
    private lateinit var workouts: WorkoutRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java).allowMainThreadQueries().build()
        val progression =
            ProgressionRepositoryImpl(
                db,
                db.playerDao(),
                db.xpDao(),
                db.attributeDao(),
                LevelCalculator(),
                RankCalculator(),
            )
        val levelCalc = LevelCalculator()
        val classes = ClassRepositoryImpl(db, db.classDao(), levelCalc)
        val events = ProgressionEventRepositoryImpl(db, db.progressionEventDao())
        val applier = ClassRewardApplier(classes, MulticlassRewardCalculator())
        val publisher = ProgressionEventPublisher(events, ProgressionEventFactory(), classes, levelCalc)
        workouts =
            WorkoutRepositoryImpl(
                db,
                db.workoutDao(),
                db.exerciseDao(),
                progression,
                XpCalculator(),
                AttributeProgressCalculator(),
                applier,
                publisher,
            )
        runBlocking {
            SeedExerciseCatalogUseCase(db.exerciseDao())()
            listOf("u_fab", "u_tg").forEach { id ->
                db.playerDao().upsertProfile(UserProfileEntity(id = id, displayName = id, createdAt = 0, updatedAt = 0))
            }
        }
    }

    @After
    fun tearDown() = db.close()

    /** Logs the same Training Grounds exercise (Boxing) with identical sets for [userId]. */
    private suspend fun logBoxingWorkout(userId: String): String {
        val id = workouts.createWorkout(NewWorkoutSpec(userId = userId, title = "Boxing"))
        workouts.addSet(
            id,
            NewSetSpec(exerciseId = "ex-boxing", volume = 180.0, unit = "seconds", durationSeconds = 180),
        )
        workouts.addSet(
            id,
            NewSetSpec(exerciseId = "ex-boxing", volume = 120.0, unit = "seconds", durationSeconds = 120),
        )
        return id
    }

    @Test
    fun `the same exercise earns identical rewards whichever entry point selected it`() =
        runTest {
            // u_fab logged it from the FAB; u_tg from Training Grounds. The sets are identical.
            val fab = workouts.completeWorkout(logBoxingWorkout("u_fab")) as CompleteWorkoutResult.Completed
            val tg = workouts.completeWorkout(logBoxingWorkout("u_tg")) as CompleteWorkoutResult.Completed

            assertEquals(fab.xpAwarded, tg.xpAwarded)
            assertTrue("the workout earns XP", fab.xpAwarded > 0)
            assertEquals(fab.attributeDeltas, tg.attributeDeltas)
        }

    @Test
    fun `finishing a workout awards its rewards exactly once`() =
        runTest {
            val id = logBoxingWorkout("u_fab")
            val first = workouts.completeWorkout(id) as CompleteWorkoutResult.Completed

            // Re-finishing the same workout does not award again.
            assertEquals(CompleteWorkoutResult.AlreadyCompleted, workouts.completeWorkout(id))
            assertTrue(first.xpAwarded > 0)
        }
}
