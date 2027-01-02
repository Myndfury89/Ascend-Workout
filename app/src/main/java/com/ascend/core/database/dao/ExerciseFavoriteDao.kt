package com.ascend.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ascend.core.database.entity.ExerciseFavoriteEntity
import kotlinx.coroutines.flow.Flow

/**
 * Exercise favorites per user (schema v19). Add is insert-or-ignore so re-favoriting is a no-op;
 * remove deletes only the one `(userId, exerciseId)` row.
 */
@Dao
interface ExerciseFavoriteDao {
    /** Row id of the insert, or -1 when `(userId, exerciseId)` is already a favorite. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(entity: ExerciseFavoriteEntity): Long

    @Query("DELETE FROM exercise_favorite WHERE userId = :userId AND exerciseId = :exerciseId")
    suspend fun remove(
        userId: String,
        exerciseId: String,
    )

    @Query("SELECT exerciseId FROM exercise_favorite WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeFavoriteIds(userId: String): Flow<List<String>>

    @Query("SELECT exerciseId FROM exercise_favorite WHERE userId = :userId")
    suspend fun favoriteIds(userId: String): List<String>
}
