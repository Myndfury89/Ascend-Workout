@file:Suppress("MagicNumber", "MaxLineLength")

package com.ascend.feature.workouts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ascend.core.common.WeightUnit
import com.ascend.core.common.WeightUnits
import com.ascend.core.designsystem.textanim.CelebrationAttributeGain
import com.ascend.core.designsystem.textanim.RewardCelebrationModel
import com.ascend.core.designsystem.textanim.celebrationSummary
import com.ascend.core.designsystem.textanim.classAffinityBonusApplied
import com.ascend.core.domain.repository.CompleteWorkoutResult
import com.ascend.core.domain.repository.NewSetSpec
import com.ascend.core.domain.repository.NewWorkoutSpec
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import com.ascend.core.model.Difficulty
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import com.ascend.core.model.WorkoutSet
import com.ascend.navigation.LogWorkout
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutCompletionInfo(
    val xp: Long,
    val leveledUp: Boolean,
    val newLevel: Int,
    val celebration: RewardCelebrationModel,
)

data class LogWorkoutUiState(
    val exercises: List<Exercise> = emptyList(),
    val title: String = DEFAULT_TITLE,
    val difficulty: Difficulty = Difficulty.MODERATE,
    val sets: List<WorkoutSet> = emptyList(),
    val completion: WorkoutCompletionInfo? = null,
    // Preselected in the picker when entered from Training Grounds; null from the FAB path.
    val preselectedExerciseId: String? = null,
) {
    val canFinish: Boolean get() = sets.isNotEmpty()

    companion object {
        const val DEFAULT_TITLE = "Training Session"
    }
}

@HiltViewModel
class LogWorkoutViewModel
    @Inject
    constructor(
        private val playerRepository: PlayerRepository,
        private val workoutRepository: WorkoutRepository,
        private val seedExerciseCatalog: SeedExerciseCatalogUseCase,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val preselectedExerciseId: String? = savedStateHandle.toRoute<LogWorkout>().exerciseId
        private val userId = MutableStateFlow<String?>(null)
        private val workoutId = MutableStateFlow<String?>(null)
        private val title = MutableStateFlow(LogWorkoutUiState.DEFAULT_TITLE)
        private val difficulty = MutableStateFlow(Difficulty.MODERATE)
        private val completion = MutableStateFlow<WorkoutCompletionInfo?>(null)

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<LogWorkoutUiState> =
            combine(
                workoutRepository.observeExercises(),
                workoutId.flatMapLatest { id ->
                    if (id == null) flowOf(null) else workoutRepository.observeWorkout(id)
                },
                title,
                difficulty,
                completion,
            ) { exercises, workout, title, difficulty, completion ->
                LogWorkoutUiState(
                    exercises = exercises,
                    title = title,
                    difficulty = difficulty,
                    sets = workout?.sets.orEmpty(),
                    completion = completion,
                    preselectedExerciseId = preselectedExerciseId,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogWorkoutUiState())

        /** The display weight unit; canonical storage is always kilograms. */
        @OptIn(ExperimentalCoroutinesApi::class)
        val weightUnit: StateFlow<WeightUnit> =
            userId
                .filterNotNull()
                .flatMapLatest { playerRepository.observeWeightUnit(it) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUnit.KILOGRAMS)

        init {
            viewModelScope.launch {
                val uid = playerRepository.ensureLocalPlayer()
                seedExerciseCatalog()
                userId.value = uid
            }
        }

        fun setWeightUnit(unit: WeightUnit) =
            viewModelScope.launch {
                playerRepository.setWeightUnit(userId.filterNotNull().first(), unit)
            }

        fun setTitle(value: String) {
            title.value = value
        }

        fun setDifficulty(value: Difficulty) {
            difficulty.value = value
        }

        fun addSet(
            exercise: Exercise,
            value: Int,
            weight: Double?,
            durationSeconds: Long? = null,
        ) = viewModelScope.launch {
            if (value <= 0) return@launch
            val uid = userId.filterNotNull().first()
            val id = ensureWorkout(uid)
            // The screen provides the weight in the display unit; store it canonically in kg.
            val canonicalWeight = weight?.let { WeightUnits.toCanonicalKg(it, weightUnit.value) }
            // DISTANCE sets may carry an optional pace time (K10); DURATION still maps the main
            // value to seconds. volume stays the distance, so XP and attribute math are unchanged.
            val storedDuration =
                when (exercise.measurementType) {
                    ObjectiveType.DURATION -> value.toLong()
                    ObjectiveType.DISTANCE -> durationSeconds
                    else -> null
                }
            workoutRepository.addSet(
                id,
                NewSetSpec(
                    exerciseId = exercise.id,
                    volume = value.toDouble(),
                    unit = exercise.defaultUnit,
                    reps = if (exercise.measurementType.isRepBased()) value else null,
                    weight = canonicalWeight,
                    durationSeconds = storedDuration,
                    distance = if (exercise.measurementType == ObjectiveType.DISTANCE) value.toDouble() else null,
                ),
            )
        }

        fun deleteSet(setId: String) =
            viewModelScope.launch {
                workoutRepository.deleteSet(setId)
            }

        fun finish() =
            viewModelScope.launch {
                val id = workoutId.value ?: return@launch
                val uid = userId.filterNotNull().first()
                val before = playerRepository.observeProgress(uid).first()
                when (val result = workoutRepository.completeWorkout(id)) {
                    is CompleteWorkoutResult.Completed -> {
                        val progress = playerRepository.observeProgress(uid).first()
                        val workout = workoutRepository.getWorkout(id)
                        val gains =
                            result.attributeDeltas
                                .filter { it.value > 0L }
                                .map { CelebrationAttributeGain(it.key, it.value) }
                                .sortedBy { it.attribute.ordinal }
                        val subtitle = workoutSubtitle(workout?.title ?: title.value, workout?.durationSeconds, workout?.sets.orEmpty())
                        val level = progress?.level ?: result.newLevel
                        val into = progress?.currentLevelXp ?: 0L
                        val toNext = progress?.xpToNextLevel ?: 0L
                        completion.value =
                            WorkoutCompletionInfo(
                                xp = result.xpAwarded,
                                leveledUp = result.leveledUp,
                                newLevel = result.newLevel,
                                celebration =
                                    RewardCelebrationModel(
                                        title = "TRAINING COMPLETE",
                                        subtitle = subtitle,
                                        xp = result.xpAwarded,
                                        gains = gains,
                                        level = level,
                                        leveledUp = result.leveledUp,
                                        xpIntoLevel = into,
                                        xpToNextLevel = toNext,
                                        classAffinityBonusApplied = result.rewardBreakdown.classAffinityBonusApplied(),
                                        levelBefore = before?.level ?: level,
                                        xpIntoLevelBefore = before?.currentLevelXp ?: 0L,
                                        xpToNextLevelBefore = before?.xpToNextLevel ?: toNext,
                                        spokenSummary =
                                            celebrationSummary(
                                                title = "Training complete",
                                                subtitle = subtitle,
                                                xp = result.xpAwarded,
                                                gains = gains,
                                                level = level,
                                                xpIntoLevel = into,
                                                xpToNextLevel = toNext,
                                            ),
                                    ),
                            )
                    }
                    else -> Unit
                }
            }

        fun dismissCompletion() {
            completion.value = null
        }

        /** Create the backing workout on first set so empty drafts never persist. */
        private suspend fun ensureWorkout(uid: String): String {
            workoutId.value?.let { return it }
            val id =
                workoutRepository.createWorkout(
                    NewWorkoutSpec(
                        userId = uid,
                        title = title.value.ifBlank { LogWorkoutUiState.DEFAULT_TITLE },
                        difficulty = difficulty.value,
                    ),
                )
            workoutId.value = id
            return id
        }

        private fun ObjectiveType.isRepBased(): Boolean = this == ObjectiveType.REPETITIONS || this == ObjectiveType.WEIGHT_AND_REPS
    }

private fun workoutSubtitle(
    title: String,
    durationSeconds: Long?,
    sets: List<WorkoutSet>,
): String {
    val minutes =
        when {
            durationSeconds != null && durationSeconds > 0L -> ((durationSeconds + 59) / 60).toInt()
            else -> {
                val durationSets = sets.mapNotNull { it.durationSeconds }.sum()
                if (durationSets > 0L) ((durationSets + 59) / 60).toInt() else 0
            }
        }
    val names = sets.map { it.exerciseName }.distinct()
    val lead = names.singleOrNull() ?: title.ifBlank { "Training Session" }
    return if (minutes > 0) "$lead · $minutes minutes" else lead
}
