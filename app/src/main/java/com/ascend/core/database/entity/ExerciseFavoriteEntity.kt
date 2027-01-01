package com.ascend.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A user's favorited exercise (schema v19, Training Grounds TG-2). The primary key is the
 * `(userId, exerciseId)` pair, so a favorite is recorded at most once. Rows cascade-delete with
 * their user profile and their exercise. Favorites are local only in Phase 1 — there is no sync.
 */
@Entity(
    tableName = "exercise_favorite",
    primaryKeys = ["userId", "exerciseId"],
    indices = [
        Index(value = ["exerciseId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ExerciseFavoriteEntity(
    val userId: String,
    val exerciseId: String,
    val createdAt: Long,
)
