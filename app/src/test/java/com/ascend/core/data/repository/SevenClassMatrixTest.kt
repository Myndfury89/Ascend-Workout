package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.BuildFlags
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassCatalog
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
import com.ascend.core.model.ClassDefinition
import com.ascend.feature.ascended.classsheet.ClassSheetViewModel
import com.ascend.feature.ascended.classsheet.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The seven-class QA matrix (Pathways PR 12). Every class runs the same journey through the
 * production class sheet and workout completion: Locked until awakened, equip, train, switch away
 * and return. `TESTING.md` has the matching device checklist.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class SevenClassMatrixTest(private val classId: String) {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var db: AscendDatabase
    private lateinit var classes: ClassRepositoryImpl
    private lateinit var awakening: ClassAwakeningRepositoryImpl
    private lateinit var workouts: WorkoutRepositoryImpl
    private lateinit var sheet: ClassSheetViewModel

    private val definition: ClassDefinition = ClassCatalog.ALL.single { it.id == classId }

    /** The class equipped before and between steps; always a starter other than the one under test. */
    private val other = if (classId == "berserker") "monk" else "berserker"

    @Before
    fun setUp() {
        val executor = mainRule.dispatcher.asExecutor()
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java)
                .setQueryExecutor(executor)
                .setTransactionExecutor(executor)
                .allowMainThreadQueries()
                .build()
        val levels = LevelCalculator()
        classes = ClassRepositoryImpl(db, db.classDao(), levels)
        awakening = ClassAwakeningRepositoryImpl(db.classAwakeningDao(), db.classDao(), BuildFlags(isDebug = true))
        workouts =
            WorkoutRepositoryImpl(
                db,
                db.workoutDao(),
                db.exerciseDao(),
                ProgressionRepositoryImpl(db, db.playerDao(), db.xpDao(), db.attributeDao(), levels, RankCalculator()),
                XpCalculator(),
                AttributeProgressCalculator(),
                ClassRewardApplier(classes, MulticlassRewardCalculator()),
                ProgressionEventPublisher(
                    ProgressionEventRepositoryImpl(db, db.progressionEventDao()),
                    ProgressionEventFactory(),
                    classes,
                    levels,
                ),
            )
        runBlocking {
            db.playerDao().upsertProfile(
                UserProfileEntity(id = LOCAL_USER_ID, displayName = "Tester", createdAt = 0, updatedAt = 0),
            )
            SeedExerciseCatalogUseCase(db.exerciseDao())()
            classes.seedDefinitions()
            classes.setClasses(LOCAL_USER_ID, primaryClassId = other, secondaryClassId = null)
        }
        sheet =
            ClassSheetViewModel(
                classes,
                awakening,
                BuildProfileRepositoryImpl(db.buildProfileDao()),
                PlayerRepositoryImpl(db, db.playerDao(), levels),
            )
    }

    @After
    fun tearDown() = db.close()

    private fun equip(id: String): String? {
        sheet.equip(id)
        mainRule.dispatcher.scheduler.advanceUntilIdle()
        return runBlocking { classes.getSelection(LOCAL_USER_ID).primaryClassId }
    }

    private suspend fun train(): CompleteWorkoutResult.Completed {
        val id = workouts.createWorkout(NewWorkoutSpec(userId = LOCAL_USER_ID, title = "Matrix"))
        workouts.addSet(id, NewSetSpec(exerciseId = "ex-pushup", volume = 100.0, unit = "reps", reps = 100))
        return workouts.completeWorkout(id) as CompleteWorkoutResult.Completed
    }

    @Test
    fun `locked until awakened, then equips, earns and keeps its own class xp`() =
        runBlocking {
            if (!definition.startsAwake) {
                assertEquals("a locked class must not equip", other, equip(classId))
                assertTrue(awakening.awaken(LOCAL_USER_ID, classId, AwakeningSource.DEBUG_OVERRIDE))
                assertEquals("awakening must not equip", other, classes.getSelection(LOCAL_USER_ID).primaryClassId)
                assertEquals("awakening must not grant XP", 0L, classes.totalClassXp(LOCAL_USER_ID, classId))
            }

            assertEquals(classId, equip(classId))
            val earned = train().rewardBreakdown.primaryClass
            assertEquals(classId, earned?.classId)
            val classXp = classes.totalClassXp(LOCAL_USER_ID, classId)
            assertTrue("class XP is earned", classXp > 0)
            assertEquals(0L, classes.totalClassXp(LOCAL_USER_ID, other))

            assertEquals(other, equip(other))
            train()
            assertEquals("training elsewhere must not change it", classXp, classes.totalClassXp(LOCAL_USER_ID, classId))
            assertEquals(classId, equip(classId))
            assertEquals("class XP survives the round trip", classXp, classes.totalClassXp(LOCAL_USER_ID, classId))
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun classIds(): List<Array<Any>> = ClassCatalog.ALL.map { arrayOf<Any>(it.id) }
    }
}
