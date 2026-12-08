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
import com.ascend.core.model.AttributeType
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
 * Proves the four promoted classes behave like the starters on a real completion: **Player XP stays
 * class-neutral**, while attribute proficiency is reshaped by the class's Option B multipliers. The
 * push-up base distribution (Strength 29, Discipline 10) is the same one [ClassRewardFlowTest] pins
 * for the starters, so these goldens follow directly from the multipliers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class NewClassRewardFlowTest {
    private lateinit var db: AscendDatabase
    private lateinit var workouts: WorkoutRepositoryImpl
    private lateinit var classes: ClassRepositoryImpl

    private val users = listOf("u_assassin", "u_fighter", "u_ranger", "u_guardian", "u_zerk")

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
        classes = ClassRepositoryImpl(db, db.classDao(), levelCalc)
        val events = ProgressionEventRepositoryImpl(db, db.progressionEventDao())
        val applier = ClassRewardApplier(classes, MulticlassRewardCalculator())
        val publisher = ProgressionEventPublisher(events, ProgressionEventFactory(), classes, levelCalc)
        workouts =
            WorkoutRepositoryImpl(
                db, db.workoutDao(), db.exerciseDao(), progression, XpCalculator(),
                AttributeProgressCalculator(), applier, publisher,
            )
        runBlocking {
            SeedExerciseCatalogUseCase(db.exerciseDao())()
            classes.seedDefinitions()
            users.forEach { id ->
                db.playerDao().upsertProfile(UserProfileEntity(id = id, displayName = id, createdAt = 0, updatedAt = 0))
            }
        }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun completePushUps(userId: String): CompleteWorkoutResult.Completed {
        val id = workouts.createWorkout(NewWorkoutSpec(userId = userId, title = "Push Day"))
        workouts.addSet(id, NewSetSpec(exerciseId = "ex-pushup", volume = 100.0, unit = "reps", reps = 100))
        workouts.addSet(id, NewSetSpec(exerciseId = "ex-pushup", volume = 90.0, unit = "reps", reps = 90))
        return workouts.completeWorkout(id) as CompleteWorkoutResult.Completed
    }

    @Test
    fun `each promoted class scales strength and discipline by its Option B multipliers`() =
        runTest {
            classes.setClasses("u_assassin", primaryClassId = "assassin", secondaryClassId = null)
            classes.setClasses("u_fighter", primaryClassId = "fighter", secondaryClassId = null)
            classes.setClasses("u_ranger", primaryClassId = "ranger", secondaryClassId = null)
            classes.setClasses("u_guardian", primaryClassId = "guardian", secondaryClassId = null)

            val assassin = completePushUps("u_assassin")
            val fighter = completePushUps("u_fighter")
            val ranger = completePushUps("u_ranger")
            val guardian = completePushUps("u_guardian")

            // Strength base 29, Discipline base 10; delta = round(base * multiplier).
            assertEquals(25L, assassin.attributeDeltas[AttributeType.STRENGTH]) // 29 * 0.85 = 24.65 -> 25
            assertEquals(13L, assassin.attributeDeltas[AttributeType.DISCIPLINE]) // 10 * 1.30 = 13

            assertEquals(39L, fighter.attributeDeltas[AttributeType.STRENGTH]) // 29 * 1.35 = 39.15 -> 39
            assertEquals(9L, fighter.attributeDeltas[AttributeType.DISCIPLINE]) // 10 * 0.85 = 8.5 -> 9

            assertEquals(22L, ranger.attributeDeltas[AttributeType.STRENGTH]) // 29 * 0.75 = 21.75 -> 22
            assertEquals(10L, ranger.attributeDeltas[AttributeType.DISCIPLINE]) // 10 * 0.95 = 9.5 -> 10

            assertEquals(41L, guardian.attributeDeltas[AttributeType.STRENGTH]) // 29 * 1.40 = 40.6 -> 41
            assertEquals(12L, guardian.attributeDeltas[AttributeType.DISCIPLINE]) // 10 * 1.15 = 11.5 -> 12
        }

    @Test
    fun `player xp is identical across the new classes and a starter`() =
        runTest {
            classes.setClasses("u_assassin", primaryClassId = "assassin", secondaryClassId = null)
            classes.setClasses("u_fighter", primaryClassId = "fighter", secondaryClassId = null)
            classes.setClasses("u_ranger", primaryClassId = "ranger", secondaryClassId = null)
            classes.setClasses("u_guardian", primaryClassId = "guardian", secondaryClassId = null)
            classes.setClasses("u_zerk", primaryClassId = "berserker", secondaryClassId = null)

            val results =
                listOf("u_assassin", "u_fighter", "u_ranger", "u_guardian", "u_zerk").map { completePushUps(it) }
            val baseline = results.first().xpAwarded
            results.forEach {
                assertEquals("player XP must not depend on class", baseline, it.xpAwarded)
                assertEquals(it.xpAwarded, it.rewardBreakdown.basePlayerXp)
            }
        }

    @Test
    fun `a promoted class earns its own class xp line`() =
        runTest {
            classes.setClasses("u_guardian", primaryClassId = "guardian", secondaryClassId = null)
            val guardian = completePushUps("u_guardian")
            val line = guardian.rewardBreakdown.primaryClass!!
            assertEquals("guardian", line.classId)
            assertTrue("class XP is awarded", line.classXp > 0)
            assertEquals(line.classXp, classes.totalClassXp("u_guardian", "guardian"))
        }
}
