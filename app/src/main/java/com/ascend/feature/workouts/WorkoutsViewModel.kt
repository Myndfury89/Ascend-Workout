package com.ascend.feature.workouts

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import com.ascend.core.domain.usecase.SeedExerciseVariationsUseCase
import com.ascend.core.model.Workout
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutsUiState(
    val isLoading: Boolean = true,
    val workouts: List<Workout> = emptyList(),
    val player: String = "",
    val level: Int = 0,
    val classId: String? = null,
)

@HiltViewModel
class WorkoutsViewModel
    @Inject
    constructor(
        private val playerRepository: PlayerRepository,
        private val workoutRepository: WorkoutRepository,
        private val seedExerciseCatalog: SeedExerciseCatalogUseCase,
        private val seedExerciseVariations: SeedExerciseVariationsUseCase,
        private val classRepository: ClassRepository,
        @param:ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val userId = MutableStateFlow<String?>(null)

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<WorkoutsUiState> =
            userId
                .filterNotNull()
                .flatMapLatest { uid ->
                    val history = workoutRepository.observeWorkoutsForUser(uid)
                    combine(
                        history,
                        playerRepository.observeProgress(uid),
                        classRepository.observeSelection(uid),
                    ) { workouts, progress, selection ->
                        BossTrialCredit.apply(context, uid, workouts)
                        WorkoutsUiState(false, workouts, uid, progress?.level ?: 1, selection.primaryClassId)
                    }
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutsUiState())

        init {
            viewModelScope.launch {
                val uid = playerRepository.ensureLocalPlayer()
                seedExerciseCatalog()
                seedExerciseVariations()
                userId.value = uid
            }
        }
    }
