package com.ascend.core.domain.usecase

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.dao.ExerciseDao
import com.ascend.core.database.entity.ExerciseEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TG-1 (GAEP-29): the Training Grounds Phase 1 catalog rows — six new foundational
 * exercises plus the three P4 combat rows — are seeded with the exact approved values,
 * only when missing, without overwriting existing or user-created rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class TrainingGroundsSeedTest {
    private lateinit var db: AscendDatabase
    private lateinit var exerciseDao: ExerciseDao

    @Before
    fun setUp() {
        db = openDatabase()
        exerciseDao = db.exerciseDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `fresh db contains all phase 1 rows with the approved values`() =
        runTest {
            seed()

            for (expected in PHASE_1_ROWS) {
                val row = exerciseDao.getById(expected.id)
                assertTrue("missing seeded id ${expected.id}", row != null)
                row!!
                assertEquals(expected.name, row.name)
                assertEquals(expected.category, row.category)
                assertEquals(expected.primaryAttribute, row.primaryAttribute)
                assertEquals(expected.measurementType, row.measurementType)
                assertEquals(expected.defaultUnit, row.defaultUnit)
                assertEquals(expected.tags, row.tags)
                assertFalse("phase 1 rows are not weighted", row.isWeighted)
                assertNull("preferredSetSize stays null", row.preferredSetSize)
                assertTrue("seeded rows are built-in", row.isBuiltIn)
            }
        }

    @Test
    fun `catalog has 25 built-in rows and ex-run keeps its distance measurement`() =
        runTest {
            seed()

            assertEquals(EXPECTED_BUILT_IN_COUNT, exerciseDao.count())
            // ex-run is unchanged: still DISTANCE, not converted to a duration row.
            assertEquals("DISTANCE", exerciseDao.getById("ex-run")!!.measurementType)
        }

    @Test
    fun `existing rows survive and only missing phase 1 ids are inserted`() =
        runTest {
            // A pre-existing install that has every built-in but with an edited built-in row
            // and a user-created exercise, and is missing the new phase 1 ids.
            seed()
            val edited =
                exerciseDao.getById("ex-plank")!!.copy(
                    name = "My Plank",
                    tags = "CUSTOM",
                    isBuiltIn = false,
                    createdAt = 1L,
                    updatedAt = 2L,
                )
            val user = userExercise()
            exerciseDao.upsert(edited)
            exerciseDao.upsert(user)
            // Rebuild an older install that predates TG-1 (missing the phase 1 ids).
            db.clearAllTables()
            // Rebuild the "old" state: everything except the phase 1 rows, plus the edit and user row.
            val legacy = legacyCatalogBeforePhase1()
            exerciseDao.upsertAll(legacy + edited + user)
            val before = exerciseDao.getAll().associateBy { it.id }

            seed()

            // Edited built-in and user exercise are untouched.
            assertEquals(edited, exerciseDao.getById("ex-plank"))
            assertEquals(user, exerciseDao.getById(user.id))
            // All phase 1 ids now present.
            for (expected in PHASE_1_ROWS) {
                assertTrue("phase 1 id ${expected.id} inserted", exerciseDao.getById(expected.id) != null)
            }
            // Pre-existing legacy rows other than the edited one are byte-equal.
            for (row in legacy) {
                if (row.id == "ex-plank") continue
                assertEquals(before.getValue(row.id), exerciseDao.getById(row.id))
            }
        }

    @Test
    fun `running seed twice is a no-op`() =
        runTest {
            seed()
            val snapshot = exerciseDao.getAll()
            val count = exerciseDao.count()

            seed()

            assertEquals(count, exerciseDao.count())
            assertEquals(snapshot, exerciseDao.getAll())
        }

    private fun legacyCatalogBeforePhase1(): List<ExerciseEntity> {
        val phase1Ids = PHASE_1_ROWS.map { it.id }.toSet()
        // Build the pre-TG-1 catalog by seeding a throwaway db then dropping the phase 1 ids.
        val oracle = openDatabase()
        return try {
            kotlinx.coroutines.runBlocking {
                SeedExerciseCatalogUseCase(oracle.exerciseDao())()
                oracle.exerciseDao().getAll().filter { it.id !in phase1Ids }
            }
        } finally {
            oracle.close()
        }
    }

    private suspend fun seed() = SeedExerciseCatalogUseCase(exerciseDao)()

    private fun userExercise() =
        ExerciseEntity(
            id = "ex-user-cartwheel",
            name = "Cartwheel",
            category = "Skill",
            primaryAttribute = "AGILITY",
            measurementType = "REPETITIONS",
            defaultUnit = "reps",
            isWeighted = false,
            preferredSetSize = 10,
            tags = "BALANCE",
            isBuiltIn = false,
            createdAt = 7L,
            updatedAt = 8L,
        )

    private fun openDatabase(): AscendDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    private data class ExpectedRow(
        val id: String,
        val name: String,
        val category: String,
        val primaryAttribute: String,
        val measurementType: String,
        val defaultUnit: String,
        val tags: String,
    )

    private companion object {
        const val EXPECTED_BUILT_IN_COUNT = 25

        val PHASE_1_ROWS =
            listOf(
                row("ex-walk", "Walking", "Cardio", "ENDURANCE", "STEADY_STATE_CARDIO"),
                row("ex-treadmill-walk", "Treadmill Walk", "Cardio", "ENDURANCE", "STEADY_STATE_CARDIO"),
                row("ex-treadmill-run", "Treadmill Run", "Cardio", "ENDURANCE", "STEADY_STATE_CARDIO"),
                row("ex-indoor-cycling", "Indoor Cycling", "Cardio", "ENDURANCE", "STEADY_STATE_CARDIO"),
                row("ex-swimming", "Swimming", "Cardio", "ENDURANCE", "AQUATIC,STEADY_STATE_CARDIO"),
                row("ex-boxing", "Boxing", "Combat", "ENDURANCE", "COMBAT,HIGH_INTENSITY_CARDIO"),
                row("ex-shadowbox", "Shadowboxing", "Combat", "AGILITY", "COMBAT,HIGH_INTENSITY_CARDIO,EXPLOSIVE"),
                row(
                    "ex-heavybag",
                    "Heavy Bag Rounds",
                    "Combat",
                    "ENDURANCE",
                    "COMBAT,HIGH_INTENSITY_CARDIO,MUSCULAR_ENDURANCE",
                ),
                row("ex-footwork", "Footwork Drills", "Agility", "AGILITY", "COMBAT,EXPLOSIVE,BALANCE"),
            )

        /** Every phase 1 row is DURATION / seconds, so only the varying fields are passed. */
        private fun row(
            id: String,
            name: String,
            category: String,
            primaryAttribute: String,
            tags: String,
        ) = ExpectedRow(id, name, category, primaryAttribute, "DURATION", "seconds", tags)
    }
}
