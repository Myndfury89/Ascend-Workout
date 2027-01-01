package com.ascend.core.data.repository

import com.ascend.core.database.dao.ExerciseFavoriteDao
import com.ascend.core.database.entity.ExerciseFavoriteEntity
import com.ascend.core.domain.repository.ExerciseFavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseFavoriteRepositoryImpl
    @Inject
    constructor(
        private val favoriteDao: ExerciseFavoriteDao,
    ) : ExerciseFavoriteRepository {
        override fun observeFavoriteIds(userId: String): Flow<Set<String>> =
            favoriteDao.observeFavoriteIds(userId).map { it.toCollection(LinkedHashSet()) }

        override suspend fun favoriteIds(userId: String): Set<String> = favoriteDao.favoriteIds(userId).toSet()

        override suspend fun add(
            exerciseId: String,
            userId: String,
            createdAt: Long,
        ) {
            favoriteDao.insertOrIgnore(
                ExerciseFavoriteEntity(userId = userId, exerciseId = exerciseId, createdAt = createdAt),
            )
        }

        override suspend fun remove(
            exerciseId: String,
            userId: String,
        ) = favoriteDao.remove(userId, exerciseId)

        override suspend fun toggle(
            exerciseId: String,
            userId: String,
        ): Boolean =
            if (exerciseId in favoriteDao.favoriteIds(userId)) {
                favoriteDao.remove(userId, exerciseId)
                false
            } else {
                favoriteDao.insertOrIgnore(
                    ExerciseFavoriteEntity(
                        userId = userId,
                        exerciseId = exerciseId,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                true
            }
    }
