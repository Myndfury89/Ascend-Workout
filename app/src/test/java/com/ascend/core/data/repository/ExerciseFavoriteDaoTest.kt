package com.ascend.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.dao.ExerciseFavoriteDao
import com.ascend.core.database.entity.ExerciseFavoriteEntity
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TG-2: the favorites DAO + repository. Add is idempotent, remove deletes only the one user's row,
 * and favorites survive being re-read from storage (process-death parity).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ExerciseFavoriteDaoTest {
    private lateinit var db: AscendDatabase
    private lateinit var favoriteDao: ExerciseFavoriteDao
    private lateinit var repository: ExerciseFavoriteRepositoryImpl

    @Before
    fun setUp() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            db = Room.inMemoryDatabaseBuilder(context, AscendDatabase::class.java).allowMainThreadQueries().build()
            favoriteDao = db.exerciseFavoriteDao()
            repository = ExerciseFavoriteRepositoryImpl(favoriteDao)
            // Parent rows for the foreign keys.
            seedUser("u1")
            seedUser("u2")
            SeedExerciseCatalogUseCase(db.exerciseDao())()
        }

    @After
    fun tearDown() = db.close()

    private suspend fun seedUser(id: String) =
        db.playerDao().upsertProfile(UserProfileEntity(id = id, displayName = id, createdAt = 0, updatedAt = 0))

    @Test
    fun `add is idempotent`() =
        runTest {
            val first = favoriteDao.insertOrIgnore(ExerciseFavoriteEntity("u1", "ex-walk", 1))
            val second = favoriteDao.insertOrIgnore(ExerciseFavoriteEntity("u1", "ex-walk", 2))

            assertTrue("first insert stored", first != -1L)
            assertEquals("second insert ignored", -1L, second)
            assertEquals(setOf("ex-walk"), favoriteDao.favoriteIds("u1").toSet())
        }

    @Test
    fun `remove deletes only that user's favorite`() =
        runTest {
            repository.add("ex-walk", userId = "u1")
            repository.add("ex-walk", userId = "u2")
            repository.add("ex-boxing", userId = "u1")

            repository.remove("ex-walk", userId = "u1")

            assertEquals(setOf("ex-boxing"), repository.favoriteIds("u1"))
            assertEquals(setOf("ex-walk"), repository.favoriteIds("u2"))
        }

    @Test
    fun `toggle flips state and persists through a reopened dao`() =
        runTest {
            assertTrue("toggle on returns true", repository.toggle("ex-swimming", userId = "u1"))
            assertEquals(setOf("ex-swimming"), repository.favoriteIds("u1"))

            // A fresh repository over the same storage sees the persisted favorite (process-death parity).
            val reopened = ExerciseFavoriteRepositoryImpl(favoriteDao)
            assertEquals(setOf("ex-swimming"), reopened.favoriteIds("u1"))

            assertFalse("toggle off returns false", reopened.toggle("ex-swimming", userId = "u1"))
            assertTrue(reopened.favoriteIds("u1").isEmpty())
        }

    @Test
    fun `observe emits favorites newest first and updates on change`() =
        runTest {
            repository.add("ex-walk", userId = "u1", createdAt = 10)
            repository.add("ex-boxing", userId = "u1", createdAt = 20)

            assertEquals(listOf("ex-boxing", "ex-walk"), favoriteDao.observeFavoriteIds("u1").first())

            repository.remove("ex-boxing", userId = "u1")
            assertEquals(listOf("ex-walk"), favoriteDao.observeFavoriteIds("u1").first())
        }
}
