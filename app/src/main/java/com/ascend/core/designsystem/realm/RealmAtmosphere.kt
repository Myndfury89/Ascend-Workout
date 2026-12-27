@file:Suppress("FunctionNaming", "LongParameterList", "MagicNumber", "LoopWithTooManyJumpStatements")

package com.ascend.core.designsystem.realm

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.OnboardingRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.model.onboarding.OptionalSex
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RealmAtmosphereState(
    val realm: RealmDefinition = RealmCatalog.realmForLevel(1),
    val showCharacter: Boolean = false,
    val classId: String? = null,
    val sex: OptionalSex = OptionalSex.NOT_SET,
    val lowPerformance: Boolean = false,
    val pendingUnlock: RealmDefinition? = null,
    val mode: RealmBackgroundMode = RealmBackgroundMode.AUTOMATIC,
    val unlocked: List<RealmDefinition> = RealmCatalog.unlocked(1),
)

@HiltViewModel
class RealmAtmosphereViewModel
    @Inject
    constructor(
        private val realmPreferences: RealmPreferences,
        playerRepository: PlayerRepository,
        classRepository: ClassRepository,
        private val onboardingRepository: OnboardingRepository,
    ) : ViewModel() {
        private val sex = MutableStateFlow(OptionalSex.NOT_SET)

        val state: StateFlow<RealmAtmosphereState> =
            combine(
                realmPreferences.observe(),
                playerRepository.observeProgress(LOCAL_USER_ID),
                classRepository.observeSelection(LOCAL_USER_ID),
                onboardingRepository.observeCompleted(LOCAL_USER_ID),
                sex,
            ) { prefs, progress, selection, completed, sexValue ->
                val level = progress?.level ?: 1
                val highest = maxOf(prefs.highestLevel, level)
                val unlocked = RealmCatalog.unlocked(highest, prefs.thresholds)
                val realm =
                    when (prefs.mode) {
                        RealmBackgroundMode.AUTOMATIC -> RealmCatalog.realmForLevel(level, prefs.thresholds)
                        RealmBackgroundMode.CHOSEN, RealmBackgroundMode.ROTATION ->
                            unlocked.firstOrNull { it.id == prefs.chosenRealm } ?: unlocked.first()
                    }
                val pending = unlocked.firstOrNull { it.id != RealmId.ASHEN && it.id !in prefs.seenUnlocks }
                RealmAtmosphereState(
                    realm = if (completed) realm else RealmCatalog.realmForLevel(1),
                    showCharacter = completed,
                    classId = selection.primaryClassId,
                    sex = sexValue,
                    lowPerformance = prefs.lowPerformance,
                    pendingUnlock = if (completed) pending else null,
                    mode = prefs.mode,
                    unlocked = unlocked,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RealmAtmosphereState())

        init {
            viewModelScope.launch {
                playerRepository.observeProgress(LOCAL_USER_ID).collect { progress ->
                    val level = progress?.level ?: return@collect
                    realmPreferences.recordLevel(level)
                }
            }
            viewModelScope.launch {
                sex.value = onboardingRepository.getAssessment(LOCAL_USER_ID)?.physiology?.sex ?: OptionalSex.NOT_SET
            }
            viewModelScope.launch {
                var latest = RealmPreferenceState()
                launch { realmPreferences.observe().collect { latest = it } }
                while (true) {
                    delay(6_000)
                    if (latest.mode != RealmBackgroundMode.ROTATION) continue
                    val unlocked = RealmCatalog.unlocked(latest.highestLevel, latest.thresholds)
                    if (unlocked.size < 2) continue
                    val index = unlocked.indexOfFirst { it.id == latest.chosenRealm }.coerceAtLeast(0)
                    realmPreferences.setChosenRealm(unlocked[(index + 1) % unlocked.size].id)
                }
            }
        }

        fun dismissUnlock(id: RealmId) {
            viewModelScope.launch { realmPreferences.markUnlockSeen(id) }
        }

        fun setMode(mode: RealmBackgroundMode) {
            viewModelScope.launch { realmPreferences.setMode(mode) }
        }

        fun chooseRealm(id: RealmId) {
            viewModelScope.launch {
                realmPreferences.setChosenRealm(id)
                realmPreferences.setMode(RealmBackgroundMode.CHOSEN)
            }
        }
    }

@Composable
fun RealmAtmosphere(
    onboarding: Boolean,
    modifier: Modifier = Modifier,
    viewModel: RealmAtmosphereViewModel = hiltViewModel(),
    content: @Composable BoxScope.() -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val realm = if (onboarding) RealmCatalog.realmForLevel(1) else state.realm
    Box(modifier.fillMaxSize()) {
        RealmEnvironment(realm = realm, lowPerformance = state.lowPerformance)
        if (!onboarding && state.showCharacter) {
            AscendedPortrait(classId = state.classId, sex = state.sex)
        }
        content()
        val unlock = state.pendingUnlock
        if (!onboarding && unlock != null) {
            RealmUnlockOverlay(
                realm = unlock,
                onContinue = { viewModel.dismissUnlock(unlock.id) },
                lowPerformance = state.lowPerformance,
            )
        }
    }
}
