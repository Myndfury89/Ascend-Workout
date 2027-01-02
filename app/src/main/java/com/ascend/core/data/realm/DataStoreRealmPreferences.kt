package com.ascend.core.data.realm

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ascend.core.designsystem.realm.RealmBackgroundMode
import com.ascend.core.designsystem.realm.RealmId
import com.ascend.core.designsystem.realm.RealmPreferenceState
import com.ascend.core.designsystem.realm.RealmPreferences
import com.ascend.core.designsystem.realm.RealmThresholds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.realmPreferencesDataStore by preferencesDataStore(name = "realm_preferences")

@Singleton
class DataStoreRealmPreferences
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : RealmPreferences {
        override fun observe(): Flow<RealmPreferenceState> =
            context.realmPreferencesDataStore.data.map { prefs ->
                RealmPreferenceState(
                    highestLevel = prefs[HIGHEST] ?: 1,
                    mode =
                        prefs[MODE]?.let { runCatching { RealmBackgroundMode.valueOf(it) }.getOrNull() }
                            ?: RealmBackgroundMode.AUTOMATIC,
                    chosenRealm =
                        prefs[CHOSEN]?.let { runCatching { RealmId.valueOf(it) }.getOrNull() }
                            ?: RealmId.ASHEN,
                    seenUnlocks =
                        (prefs[SEEN] ?: setOf(RealmId.ASHEN.name)).mapNotNull {
                            runCatching { RealmId.valueOf(it) }.getOrNull()
                        }.toSet() + RealmId.ASHEN,
                    thresholds =
                        RealmThresholds(
                            thornwatch = prefs[T_THORN] ?: 10,
                            frostspire = prefs[T_FROST] ?: 20,
                            emberfall = prefs[T_EMBER] ?: 35,
                            shatteredVeil = prefs[T_VEIL] ?: 50,
                            crownOfDawn = prefs[T_DAWN] ?: 75,
                        ).sanitized(),
                    lowPerformance = prefs[LOW_PERF] ?: false,
                )
            }

        override suspend fun recordLevel(level: Int) {
            context.realmPreferencesDataStore.edit { prefs ->
                val current = prefs[HIGHEST] ?: 1
                if (level > current) prefs[HIGHEST] = level
            }
        }

        override suspend fun setMode(mode: RealmBackgroundMode) {
            context.realmPreferencesDataStore.edit { it[MODE] = mode.name }
        }

        override suspend fun setChosenRealm(id: RealmId) {
            context.realmPreferencesDataStore.edit { it[CHOSEN] = id.name }
        }

        override suspend fun markUnlockSeen(id: RealmId) {
            context.realmPreferencesDataStore.edit { prefs ->
                prefs[SEEN] = (prefs[SEEN] ?: emptySet()) + id.name
            }
        }

        override suspend fun setLowPerformance(value: Boolean) {
            context.realmPreferencesDataStore.edit { it[LOW_PERF] = value }
        }

        private companion object {
            val HIGHEST = intPreferencesKey("highest_level")
            val MODE = stringPreferencesKey("background_mode")
            val CHOSEN = stringPreferencesKey("chosen_realm")
            val SEEN = stringSetPreferencesKey("seen_unlocks")
            val T_THORN = intPreferencesKey("threshold_thornwatch")
            val T_FROST = intPreferencesKey("threshold_frostspire")
            val T_EMBER = intPreferencesKey("threshold_emberfall")
            val T_VEIL = intPreferencesKey("threshold_veil")
            val T_DAWN = intPreferencesKey("threshold_dawn")
            val LOW_PERF = booleanPreferencesKey("low_performance")
        }
    }
