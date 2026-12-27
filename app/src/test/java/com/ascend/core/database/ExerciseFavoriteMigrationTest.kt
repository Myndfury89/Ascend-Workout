package com.ascend.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TG-2: v18 -> v19 adds the `exercise_favorite` table and changes nothing else. Existing user,
 * exercise, workout, set, XP, and class rows survive byte-for-byte, and the new table enforces its
 * composite key and foreign keys. The migration is validated against the exported v19 schema.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ExerciseFavoriteMigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AscendDatabase::class.java,
            emptyList(),
            FrameworkSQLiteOpenHelperFactory(),
        )

    @Test
    fun `migration 18 to 19 is registered`() {
        assertTrue(AscendMigrations.ALL.any { it.startVersion == 18 && it.endVersion == 19 })
    }

    @Test
    fun `migrate 18 to 19 preserves data and adds the favorites table`() {
        val dbName = "migration-test-18-19.db"
        helper.createDatabase(dbName, 18).use { db -> seedV18(db) }

        val db = helper.runMigrationsAndValidate(dbName, 19, true, AscendMigrations.MIGRATION_18_19)
        try {
            assertExistingDataUnchanged(db)
            assertFavoritesTableUsable(db)
        } finally {
            db.close()
        }
    }

    private fun seedV18(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO user_profile (id, displayName, createdAt, updatedAt, onboardingCompleted, " +
                "measurementSystem, localOnly, cloudSyncEnabled) " +
                "VALUES ('u1', 'Tester', 1, 2, 1, 'METRIC', 1, 0)",
        )
        db.execSQL(
            "INSERT INTO exercise (id, name, category, primaryAttribute, measurementType, defaultUnit, " +
                "isWeighted, tags, isBuiltIn, createdAt, updatedAt) " +
                "VALUES ('ex-pushup', 'Push-ups', 'Bodyweight', 'STRENGTH', 'REPETITIONS', 'reps', 0, " +
                "'BODYWEIGHT', 1, 3, 4)",
        )
        db.execSQL(
            "INSERT INTO workout (id, userId, title, difficulty, status, performedAt, createdAt, updatedAt) " +
                "VALUES ('w1', 'u1', 'Session', 'MODERATE', 'COMPLETED', 100, 5, 6)",
        )
        db.execSQL(
            "INSERT INTO workout_set (id, workoutId, exerciseId, orderIndex, reps, volume, unit, " +
                "completedAt, createdAt, updatedAt) " +
                "VALUES ('s1', 'w1', 'ex-pushup', 0, 20, 20.0, 'reps', 100, 7, 8)",
        )
        db.execSQL(
            "INSERT INTO xp_transaction (id, userId, amount, transactionType, sourceType, sourceId, " +
                "description, createdAt) " +
                "VALUES ('xp1', 'u1', 240, 'AWARD', 'WORKOUT_COMPLETION', 'w1', 'Workout XP', 9)",
        )
        db.execSQL(
            "INSERT INTO class_xp_transaction (id, userId, classId, amount, transactionType, sourceType, " +
                "sourceId, rewardType, createdAt) " +
                "VALUES ('cxp1', 'u1', 'monk', 120, 'AWARD', 'WORKOUT_COMPLETION', 'w1', 'CLASS_XP', 10)",
        )
    }

    private fun assertExistingDataUnchanged(db: SupportSQLiteDatabase) {
        assertEquals("Tester", stringAt(db, "SELECT displayName FROM user_profile WHERE id = 'u1'"))
        assertEquals("Push-ups", stringAt(db, "SELECT name FROM exercise WHERE id = 'ex-pushup'"))
        assertEquals("BODYWEIGHT", stringAt(db, "SELECT tags FROM exercise WHERE id = 'ex-pushup'"))
        assertEquals("Session", stringAt(db, "SELECT title FROM workout WHERE id = 'w1'"))
        assertEquals("COMPLETED", stringAt(db, "SELECT status FROM workout WHERE id = 'w1'"))
        assertEquals(20.0, doubleAt(db, "SELECT volume FROM workout_set WHERE id = 's1'"), 0.0001)
        assertEquals(240L, longAt(db, "SELECT amount FROM xp_transaction WHERE id = 'xp1'"))
        assertEquals(120L, longAt(db, "SELECT amount FROM class_xp_transaction WHERE id = 'cxp1'"))
        assertEquals("monk", stringAt(db, "SELECT classId FROM class_xp_transaction WHERE id = 'cxp1'"))
        // Row counts unchanged.
        assertEquals(1, intAt(db, "SELECT COUNT(*) FROM workout"))
        assertEquals(1, intAt(db, "SELECT COUNT(*) FROM workout_set"))
        assertEquals(1, intAt(db, "SELECT COUNT(*) FROM xp_transaction"))
        // The new table starts empty.
        assertEquals(0, intAt(db, "SELECT COUNT(*) FROM exercise_favorite"))
    }

    private fun assertFavoritesTableUsable(db: SupportSQLiteDatabase) {
        // The raw migration-helper connection does not enable FK enforcement by default.
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("INSERT INTO exercise_favorite (userId, exerciseId, createdAt) VALUES ('u1', 'ex-pushup', 42)")
        assertEquals(1, intAt(db, "SELECT COUNT(*) FROM exercise_favorite"))
        assertEquals(
            42L,
            longAt(db, "SELECT createdAt FROM exercise_favorite WHERE userId = 'u1' AND exerciseId = 'ex-pushup'"),
        )
        assertDuplicateFavoriteRejected(db)
        assertUnknownExerciseRejected(db)
    }

    private fun assertDuplicateFavoriteRejected(db: SupportSQLiteDatabase) {
        var rejected = false
        try {
            db.execSQL("INSERT INTO exercise_favorite (userId, exerciseId, createdAt) VALUES ('u1', 'ex-pushup', 99)")
        } catch (expected: android.database.sqlite.SQLiteConstraintException) {
            rejected = true
        }
        assertTrue("composite primary key blocks a duplicate favorite", rejected)
    }

    private fun assertUnknownExerciseRejected(db: SupportSQLiteDatabase) {
        var rejected = false
        try {
            db.execSQL("INSERT INTO exercise_favorite (userId, exerciseId, createdAt) VALUES ('u1', 'ex-missing', 1)")
        } catch (expected: android.database.sqlite.SQLiteConstraintException) {
            rejected = true
        }
        assertTrue("foreign key blocks a favorite for an unknown exercise", rejected)
    }

    private fun intAt(
        db: SupportSQLiteDatabase,
        sql: String,
    ): Int =
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getInt(0)
        }

    private fun longAt(
        db: SupportSQLiteDatabase,
        sql: String,
    ): Long =
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun stringAt(
        db: SupportSQLiteDatabase,
        sql: String,
    ): String =
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getString(0)
        }

    private fun doubleAt(
        db: SupportSQLiteDatabase,
        sql: String,
    ): Double =
        db.query(sql).use { cursor ->
            assertTrue(cursor.moveToFirst())
            cursor.getDouble(0)
        }
}
