package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.database.entity.WorkoutEntity
import com.ascend.core.database.entity.WorkoutSetEntity
import com.ascend.core.domain.build.ActivityFamily
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TG-1 (GAEP-29): the P4 combat catalog rows resolve to ActivityFamily.COMBAT, while
 * ex-run continues to resolve to ActivityFamily.RUN_WALK (no regression). Uses the real
 * seeded catalog so it exercises the shipped tag values.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class CombatFamilyEvidenceTest {
    private lateinit var db: AscendDatabase
    private lateinit var provider: AscendBuildEvidenceProvider
    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java).allowMainThreadQueries().build()
        provider = AscendBuildEvidenceProvider(db.workoutDao(), db.adaptiveTrainingDao())
        runBlocking {
            db.playerDao().upsertProfile(UserProfileEntity(id = "u1", displayName = "U", createdAt = 0, updatedAt = 0))
            SeedExerciseCatalogUseCase(db.exerciseDao())()
        }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun seedWorkout(
        id: String,
        performedAt: Long,
    ) {
        db.workoutDao().upsertWorkout(
            WorkoutEntity(
                id = id,
                userId = "u1",
                title = id,
                status = "COMPLETED",
                performedAt = performedAt,
                durationSeconds = 30 * 60,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
    }

    private suspend fun seedDurationSet(
        id: String,
        workoutId: String,
        exerciseId: String,
    ) {
        db.workoutDao().upsertSet(
            WorkoutSetEntity(
                id = id,
                workoutId = workoutId,
                exerciseId = exerciseId,
                weight = null,
                reps = null,
                distance = null,
                durationSeconds = 180L,
                volume = 180.0,
                unit = "seconds",
                completedAt = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
    }

    @Test
    fun `a workout of the three combat rows contributes COMBAT evidence`() =
        runTest {
            seedWorkout("w-combat", now - 86_400_000L)
            seedDurationSet("s1", "w-combat", "ex-shadowbox")
            seedDurationSet("s2", "w-combat", "ex-heavybag")
            seedDurationSet("s3", "w-combat", "ex-footwork")

            val fams = provider.gather("u1").families.map { it.family }.toSet()

            assertTrue("combat exercises -> COMBAT family", ActivityFamily.COMBAT in fams)
        }

    @Test
    fun `ex-run still resolves to the run-walk family`() =
        runTest {
            seedWorkout("w-run", now - 86_400_000L)
            db.workoutDao().upsertSet(
                WorkoutSetEntity(
                    id = "sr",
                    workoutId = "w-run",
                    exerciseId = "ex-run",
                    weight = null,
                    reps = null,
                    distance = 5_000.0,
                    durationSeconds = 1_500L,
                    volume = 5_000.0,
                    unit = "metres",
                    completedAt = 0,
                    createdAt = 0,
                    updatedAt = 0,
                ),
            )

            val fams = provider.gather("u1").families.map { it.family }.toSet()

            assertTrue("running -> RUN_WALK family", ActivityFamily.RUN_WALK in fams)
            assertTrue("running is not COMBAT", ActivityFamily.COMBAT !in fams)
        }
}
