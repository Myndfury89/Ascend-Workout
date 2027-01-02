package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.domain.classes.ClassRewardApplier
import com.ascend.core.domain.classes.MulticlassRewardCalculator
import com.ascend.core.domain.dungeon.AdaptiveBoss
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
import com.ascend.feature.workouts.BossTrialCredit
import com.ascend.feature.workouts.BossTrialStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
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
 * Training Grounds only preselects an exercise. The logger still writes a normal completed workout,
 * which the Workouts tab observes and the adaptive boss scores. Abandoning a trial must leave that
 * history and the awarded XP unchanged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class TrainingGroundsBossProgressTest {
    private lateinit var db: AscendDatabase
    private lateinit var progression: ProgressionRepositoryImpl
    private lateinit var workouts: WorkoutRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java).allowMainThreadQueries().build()
        progression =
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
            db.playerDao().upsertProfile(
                UserProfileEntity(id = LOCAL_USER_ID, displayName = "Tester", createdAt = 0, updatedAt = 0),
            )
        }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a workout logged from Training Grounds counts toward the active boss`() =
        runTest {
            val started = System.currentTimeMillis() - 1_000L
            val trial = AdaptiveBoss.starter(started, "UTC")
            val workoutId =
                workouts.createWorkout(NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Boxing"))
            workouts.addSet(
                workoutId,
                NewSetSpec(exerciseId = "ex-boxing", volume = 180.0, unit = "seconds", durationSeconds = 180),
            )
            val completed = workouts.completeWorkout(workoutId) as CompleteWorkoutResult.Completed
            assertTrue(completed.xpAwarded > 0)

            val history = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first()
            val logged = history.single()
            assertEquals(workoutId, logged.id)
            assertTrue(logged.isCompleted)
            assertEquals("ex-boxing", logged.sets.single().exerciseId)
            assertTrue(logged.performedAt > trial.started)

            val progress = AdaptiveBoss.score(trial, history, System.currentTimeMillis())
            assertEquals(1, progress.days)
            assertEquals(AdaptiveBoss.HP, progress.damage)
        }

    @Test
    fun `abandoning a trial leaves workout history and XP unchanged`() =
        runTest {
            val workoutId =
                workouts.createWorkout(NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Boxing"))
            workouts.addSet(
                workoutId,
                NewSetSpec(exerciseId = "ex-boxing", volume = 120.0, unit = "seconds", durationSeconds = 120),
            )
            val completed = workouts.completeWorkout(workoutId) as CompleteWorkoutResult.Completed
            val xpBefore = progression.getProgress(LOCAL_USER_ID)!!.lifetimeXp
            val historyBefore = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first()
            assertEquals(completed.xpAwarded, xpBefore)
            assertEquals(1, historyBefore.size)

            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs =
                context.getSharedPreferences(BossTrialStore.prefsName(LOCAL_USER_ID), Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
            val store = BossTrialStore(prefs, LOCAL_USER_ID)
            store.save(AdaptiveBoss.starter(System.currentTimeMillis(), "UTC"))
            store.abandon()

            assertNull(store.readTrial())
            assertEquals(xpBefore, progression.getProgress(LOCAL_USER_ID)!!.lifetimeXp)
            val historyAfter = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first()
            assertEquals(historyBefore.map { it.id }, historyAfter.map { it.id })
            assertEquals(historyBefore.single().sets.map { it.id }, historyAfter.single().sets.map { it.id })
        }

    @Test
    fun `the same logged workout counts toward the trial only once`() =
        runTest {
            val started = System.currentTimeMillis() - 1_000L
            val trial = AdaptiveBoss.starter(started, "UTC")
            val workoutId =
                workouts.createWorkout(NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Boxing"))
            workouts.addSet(
                workoutId,
                NewSetSpec(exerciseId = "ex-boxing", volume = 180.0, unit = "seconds", durationSeconds = 180),
            )
            workouts.completeWorkout(workoutId)

            val history = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first()
            val first = AdaptiveBoss.score(trial, history, System.currentTimeMillis())
            val second = AdaptiveBoss.score(trial, history + history, System.currentTimeMillis())
            assertEquals(AdaptiveBoss.HP, first.damage)
            assertEquals(first.damage, second.damage)
            assertEquals(1, AdaptiveBoss.creditedSessions(trial, history + history, System.currentTimeMillis()).size)

            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs =
                context.getSharedPreferences(BossTrialStore.prefsName(LOCAL_USER_ID), Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
            val store = BossTrialStore(prefs, LOCAL_USER_ID)
            store.save(trial)
            BossTrialCredit.apply(context, LOCAL_USER_ID, history)
            BossTrialCredit.apply(context, LOCAL_USER_ID, history)
            assertEquals(setOf(workoutId), store.readTrial()!!.creditedWorkoutIds)
        }
}
