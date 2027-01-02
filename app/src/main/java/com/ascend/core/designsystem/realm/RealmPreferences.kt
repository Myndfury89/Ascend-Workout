package com.ascend.core.designsystem.realm

import kotlinx.coroutines.flow.Flow

data class RealmPreferenceState(
    val highestLevel: Int = 1,
    val mode: RealmBackgroundMode = RealmBackgroundMode.AUTOMATIC,
    val chosenRealm: RealmId = RealmId.ASHEN,
    val seenUnlocks: Set<RealmId> = setOf(RealmId.ASHEN),
    val thresholds: RealmThresholds = RealmThresholds(),
    val lowPerformance: Boolean = false,
)

interface RealmPreferences {
    fun observe(): Flow<RealmPreferenceState>

    suspend fun recordLevel(level: Int)

    suspend fun setMode(mode: RealmBackgroundMode)

    suspend fun setChosenRealm(id: RealmId)

    suspend fun markUnlockSeen(id: RealmId)

    suspend fun setLowPerformance(value: Boolean)
}
