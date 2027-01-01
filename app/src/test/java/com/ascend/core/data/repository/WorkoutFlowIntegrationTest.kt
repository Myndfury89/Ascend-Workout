package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.LOCAL_USER_ID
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
import com.ascend.core.model.Difficulty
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
 * End-to-end proof of the Milestone 2 workout flow: seed catalog -> log sets across
 * two exercises -> finish -> XP awarded exactly once -> level up -> the right
 * attributes grow (Strength from push-up volume; Discipline from plank volume +
 * the flat adherence bonus). Completing again must not double-award.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class WorkoutFlowIntegrationTest {
    private lateinit var db: AscendDatabase
    private lateinit var progression: ProgressionRepositoryImpl
    private lateinit var workouts: WorkoutRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java)
                .allowMainThreadQueries().build()
        progression =
            ProgressionRepositoryImpl(
                db, db.playerDao(), db.xpDao(), db.attributeDao(), LevelCalculator(), RankCalculator(),
            )
        val levelCalc = LevelCalculator()
        val classRepo = ClassRepositoryImpl(db, db.classDao(), levelCalc)
        val classApplier = ClassRewardApplier(classRepo, MulticlassRewardCalculator())
        val publisher =
            ProgressionEventPublisher(
                ProgressionEventRepositoryImpl(db, db.progressionEventDao()),
                ProgressionEventFactory(),
                classRepo,
                levelCalc,
            )
        workouts =
            WorkoutRepositoryImpl(
                db, db.workoutDao(), db.exerciseDao(), progression, XpCalculator(),
                AttributeProgressCalculator(), classApplier, publisher,
            )
        runBlocking {
            db.playerDao().upsertProfile(
                UserProfileEntity(id = LOCAL_USER_ID, displayName = "Tester", createdAt = 0, updatedAt = 0),
            )
            SeedExerciseCatalogUseCase(db.exerciseDao())()
        }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `seeded catalog is populated once and is idempotent`() =
        runTest {
            val first = db.exerciseDao().count()
            assertTrue(first > 0)
            SeedExerciseCatalogUseCase(db.exerciseDao())()
            assertEquals("re-seeding does not duplicate rows", first, db.exerciseDao().count())
        }

    @Test
    fun `full workout flow awards xp once, levels up, and grows the right attributes`() =
        runTest {
            val workoutId =
                workouts.createWorkout(
                    NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Upper Body", difficulty = Difficulty.MODERATE),
                )

            // 190 reps of push-ups (STRENGTH) + 60s plank (DISCIPLINE) = 250 total volume.
            workouts.addSet(workoutId, NewSetSpec(exerciseId = "ex-pushup", volume = 100.0, unit = "reps", reps = 100))
            workouts.addSet(workoutId, NewSetSpec(exerciseId = "ex-pushup", volume = 90.0, unit = "reps", reps = 90))
            val plankSet =
                workouts.addSet(
                    workoutId,
                    NewSetSpec(exerciseId = "ex-plank", volume = 90.0, unit = "seconds", durationSeconds = 90),
                )

            var workout = workouts.getWorkout(workoutId)!!
            assertEquals(3, workout.setCount)
            assertEquals(280.0, workout.totalVolume, 0.0001)

            // Trim the plank down to 60s by deleting and re-adding -> 250 total.
            assertTrue(workouts.deleteSet(plankSet))
            workouts.addSet(
                workoutId,
                NewSetSpec(exerciseId = "ex-plank", volume = 60.0, unit = "seconds", durationSeconds = 60),
            )
            workout = workouts.getWorkout(workoutId)!!
            assertEquals(250.0, workout.totalVolume, 0.0001)

            // Finish: workoutBase 100 + duration 0 + intensity(MODERATE) 30 + volume(250 -> full) 100 = 230 XP.
            val result = workouts.completeWorkout(workoutId) as CompleteWorkoutResult.Completed
            assertEquals(230L, result.xpAwarded)
            assertTrue(result.leveledUp)
            // Strength from 190 reps: round(190 * 0.15) = 29.
            assertEquals(29L, result.attributeDeltas[AttributeType.STRENGTH])
            // Discipline from 60s plank volume (round(60*0.15)=9) + flat adherence (10) = 19.
            assertEquals(19L, result.attributeDeltas[AttributeType.DISCIPLINE])

            val progress = progression.getProgress(LOCAL_USER_ID)!!
            assertEquals(230L, progress.lifetimeXp)
            assertEquals(2, progress.level)
            val stats = db.playerDao().getStats(LOCAL_USER_ID)!!
            assertEquals(29L, stats.strength)
            assertEquals(19L, stats.discipline)

            // Completing again must not double-award XP or attributes.
            assertEquals(CompleteWorkoutResult.AlreadyCompleted, workouts.completeWorkout(workoutId))
            assertEquals(230L, progression.getProgress(LOCAL_USER_ID)!!.lifetimeXp)
            assertEquals(29L, db.playerDao().getStats(LOCAL_USER_ID)!!.strength)
        }

    @Test
    fun `completing an empty workout awards nothing`() =
        runTest {
            val workoutId =
                workouts.createWorkout(NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Empty"))
            assertEquals(CompleteWorkoutResult.Empty, workouts.completeWorkout(workoutId))
            assertEquals(0L, progression.getProgress(LOCAL_USER_ID)?.lifetimeXp ?: 0L)
        }

    @Test
    fun `deleting down to one set after resume removes the previous time bonus`() =
        runTest {
            val spec = NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Interrupted")
            val set = NewSetSpec(exerciseId = "ex-pushup", volume = 10.0, unit = "reps", reps = 10)
            val id = requireNotNull(workouts.saveDraft(null, spec, set))
            val dao = db.workoutDao()
            val first = dao.getSets(id).single()
            dao.upsertSet(first.copy(completedAt = first.completedAt - 300_000L))
            workouts.saveDraft(id, spec, set)
            workouts.saveDraft(id, spec, set, resumed = true)
            assertTrue(requireNotNull(workouts.getWorkout(id)?.durationSeconds) >= 300L)

            val logged = dao.getSets(id)
            assertTrue(workouts.deleteSet(logged.last().id))
            assertTrue(workouts.deleteSet(logged.first().id))
            val result = workouts.completeWorkout(id) as CompleteWorkoutResult.Completed
            assertEquals(0L, workouts.getWorkout(id)!!.durationSeconds)
            assertEquals(CompleteWorkoutResult.AlreadyCompleted, workouts.completeWorkout(id))
            assertEquals(result.xpAwarded, progression.getProgress(LOCAL_USER_ID)!!.lifetimeXp)
        }

    @Test
    fun `resuming a saved workout keeps one identity and one award`() =
        runTest {
            val spec = NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Recovery")
            val set = NewSetSpec(exerciseId = "ex-pushup", volume = 100.0, unit = "reps", reps = 100)
            assertEquals(null, workouts.saveDraft(null, spec))
            val id = requireNotNull(workouts.saveDraft(null, spec, set))
            val saved = spec.copy(title = "Tomorrow", difficulty = Difficulty.MODERATE)
            assertEquals(id, workouts.saveDraft(id, saved))
            assertEquals("Tomorrow", workouts.getWorkout(id)!!.title)
            assertEquals(0L, progression.getProgress(LOCAL_USER_ID)?.lifetimeXp ?: 0L)
            assertEquals(id, workouts.saveDraft(id, saved, set, resumed = true))
            val draft = requireNotNull(workouts.getWorkout(id))
            assertEquals(2, draft.setCount)
            assertEquals(0L, draft.durationSeconds)
            val result = workouts.completeWorkout(id) as CompleteWorkoutResult.Completed
            assertTrue(result.xpAwarded > 0)
            assertEquals(CompleteWorkoutResult.AlreadyCompleted, workouts.completeWorkout(id))
            assertEquals(null, workouts.saveDraft(id, spec, set))
            assertTrue(!workouts.deleteSet(draft.sets.first().id))
            assertTrue(!workouts.discardDraft(id, LOCAL_USER_ID))
            assertEquals(2, workouts.getWorkout(id)!!.setCount)
            assertEquals(result.xpAwarded, progression.getProgress(LOCAL_USER_ID)!!.lifetimeXp)
        }

    @Test
    fun `discard only removes the selected draft and never recreates it on stale saves`() =
        runTest {
            val spec = NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Recovery")
            val set = NewSetSpec(exerciseId = "ex-pushup", volume = 100.0, unit = "reps", reps = 100)
            val id = requireNotNull(workouts.saveDraft(null, spec, set))
            val other = requireNotNull(workouts.saveDraft(null, spec, set))
            assertEquals(null, workouts.saveDraft(id, spec.copy(userId = "other"), set))
            assertTrue(!workouts.discardDraft(id, "other"))
            assertTrue(workouts.discardDraft(id, LOCAL_USER_ID))
            assertTrue(db.workoutDao().getSets(id).isEmpty())
            assertEquals(null, workouts.saveDraft(id, spec, set))
            assertEquals(CompleteWorkoutResult.NotFound, workouts.completeWorkout(id))
            assertEquals(1, workouts.getWorkout(other)!!.setCount)
            assertEquals(0L, progression.getProgress(LOCAL_USER_ID)?.lifetimeXp ?: 0L)
        }

    @Test
    fun `completing an unknown workout returns NotFound`() =
        runTest {
            assertEquals(CompleteWorkoutResult.NotFound, workouts.completeWorkout("nope"))
        }

    private val draftSpec = NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Interrupted")
    private val draftSet = NewSetSpec(exerciseId = "ex-pushup", volume = 10.0, unit = "reps", reps = 10)

    /** Ages every logged set, as if [seconds] had passed since. */
    private suspend fun letTimePass(
        workoutId: String,
        seconds: Long,
    ) {
        val dao = db.workoutDao()
        dao.getSets(workoutId).forEach { dao.upsertSet(it.copy(completedAt = it.completedAt - seconds * 1000)) }
    }

    /** Two sets five minutes apart, a one hour break, then one set after resuming: 300 active seconds. */
    private suspend fun resumedDraft(): String {
        val id = requireNotNull(workouts.saveDraft(null, draftSpec, draftSet))
        letTimePass(id, 300)
        workouts.saveDraft(id, draftSpec, draftSet)
        letTimePass(id, 3600)
        workouts.saveDraft(id, draftSpec, draftSet, resumed = true)
        return id
    }

    private suspend fun assertActiveSeconds(
        expected: Long,
        workoutId: String,
    ) {
        val actual = requireNotNull(workouts.getWorkout(workoutId)?.durationSeconds)
        // Saved timestamps use the real clock, so allow a little rounding.
        assertTrue("expected about $expected seconds, was $actual", actual in expected - 2..expected + 2)
    }

    @Test
    fun `deleting the first set of a resumed workout removes only its own time`() =
        runTest {
            val id = resumedDraft()
            assertActiveSeconds(300, id)

            assertTrue(workouts.deleteSet(db.workoutDao().getSets(id).first().id))
            assertActiveSeconds(0, id)
        }

    @Test
    fun `deleting the set after the break keeps the time before it`() =
        runTest {
            val id = resumedDraft()
            assertTrue(workouts.deleteSet(db.workoutDao().getSets(id).last().id))
            assertActiveSeconds(300, id)
        }

    @Test
    fun `deleting every set before the break keeps the time after it`() =
        runTest {
            val id = resumedDraft()
            letTimePass(id, 60)
            workouts.saveDraft(id, draftSpec, draftSet)
            db.workoutDao().getSets(id).take(2).forEach { assertTrue(workouts.deleteSet(it.id)) }
            assertActiveSeconds(60, id)
        }

    @Test
    fun `correcting a set repeatedly after resume does not add its time again`() =
        runTest {
            val id = resumedDraft()
            repeat(5) {
                letTimePass(id, 60)
                workouts.saveDraft(id, draftSpec, draftSet)
                assertTrue(workouts.deleteSet(db.workoutDao().getSets(id).last().id))
            }
            letTimePass(id, 60)
            workouts.saveDraft(id, draftSpec, draftSet)

            // Five minutes before the break and six after it.
            assertActiveSeconds(660, id)
        }
}
