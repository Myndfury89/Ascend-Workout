package com.ascend.core.domain.repository

import com.ascend.core.common.LOCAL_USER_ID
import kotlinx.coroutines.flow.Flow

/**
 * Per-user exercise favorites for Training Grounds (TG-2). Local only in Phase 1. [add] is
 * idempotent; [remove] deletes only that user's favorite. The default [userId] is the local player.
 */
interface ExerciseFavoriteRepository {
    /** Favorited exercise ids for [userId], newest first. Emits on every change. */
    fun observeFavoriteIds(userId: String = LOCAL_USER_ID): Flow<Set<String>>

    suspend fun favoriteIds(userId: String = LOCAL_USER_ID): Set<String>

    /** Marks [exerciseId] as a favorite. Repeat calls are a no-op. */
    suspend fun add(
        exerciseId: String,
        userId: String = LOCAL_USER_ID,
        createdAt: Long = System.currentTimeMillis(),
    )

    /** Removes [exerciseId] from [userId]'s favorites. Missing favorite is a no-op. */
    suspend fun remove(
        exerciseId: String,
        userId: String = LOCAL_USER_ID,
    )

    /** Toggles favorite state for [exerciseId]; returns the new state (true = now a favorite). */
    suspend fun toggle(
        exerciseId: String,
        userId: String = LOCAL_USER_ID,
    ): Boolean
}
