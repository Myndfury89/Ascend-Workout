@file:Suppress("MagicNumber", "MaxLineLength")

package com.ascend.feature.workouts

import android.content.Context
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
import com.ascend.core.model.PlayerProgress
import com.ascend.core.model.WorkoutSet
import com.ascend.core.model.WorkoutStatus
import com.ascend.navigation.LogWorkout
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class WorkoutCompletionInfo(
    val xp: Long,
    val leveledUp: Boolean,
    val newLevel: Int,
    val celebration: RewardCelebrationModel,
)

data class LogWorkoutUiState(
    val ready: Boolean = false,
    val hasDraft: Boolean = false,
    val closed: Boolean = false,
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
@Suppress("TooManyFunctions")
class LogWorkoutViewModel
    @Inject
    constructor(
        private val playerRepository: PlayerRepository,
        private val workoutRepository: WorkoutRepository,
        private val seedExerciseCatalog: SeedExerciseCatalogUseCase,
        private val savedStateHandle: SavedStateHandle,
        @param:ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val route = savedStateHandle.toRoute<LogWorkout>()
        private val userId = MutableStateFlow<String?>(null)
        private var workoutId: String? = savedStateHandle["draftId"] ?: route.workoutId
        private var resumed = workoutId != null

        // Sets logged before this resume; null for a workout that was never left.
        private var setsBeforeBreak: Set<String>? = null
        private val editor = MutableStateFlow(LogWorkoutUiState(preselectedExerciseId = route.exerciseId))
        private val writes = Mutex()

        val uiState: StateFlow<LogWorkoutUiState> =
            combine(workoutRepository.observeExercises(), editor) { exercises, state ->
                state.copy(exercises = exercises)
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
                val id = workoutId
                if (id == null) {
                    editor.value = editor.value.copy(ready = true)
                } else {
                    val draft = workoutRepository.getWorkout(id)
                    setsBeforeBreak = draft?.sets.orEmpty().map { it.id }.toSet()
                    editor.value =
                        if (draft?.userId == uid && draft.status == WorkoutStatus.IN_PROGRESS) {
                            LogWorkoutUiState(
                                ready = true,
                                hasDraft = true,
                                title = draft.title,
                                difficulty = draft.difficulty,
                                sets = draft.sets,
                            )
                        } else {
                            editor.value.copy(closed = true)
                        }
                }
            }
        }

        fun setWeightUnit(unit: WeightUnit) =
            viewModelScope.launch {
                playerRepository.setWeightUnit(userId.filterNotNull().first(), unit)
            }

        fun setTitle(value: String) {
            editor.value = editor.value.copy(title = value)
        }

        fun setDifficulty(value: Difficulty) {
            editor.value = editor.value.copy(difficulty = value)
        }

        fun addSet(
            exercise: Exercise,
            value: Int,
            weight: Double?,
            durationSeconds: Long? = null,
        ) = edit {
            if (value <= 0) return@edit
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
            save(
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
            edit {
                if (editor.value.sets.any { it.id == setId } && workoutRepository.deleteSet(setId)) {
                    refreshSets()
                    // With no set left from after the break, the next one would be timed from before it
                    // and count the time away. Treat it as the first set after resuming again.
                    setsBeforeBreak?.let { before ->
                        if (editor.value.sets.all { it.id in before }) resumed = true
                    }
                }
            }

        fun saveForLater() =
            edit {
                if (workoutId == null || save()) close()
            }

        fun discard() =
            edit {
                val id = workoutId ?: return@edit
                workoutRepository.discardDraft(id, requireNotNull(userId.value))
                close()
            }

        fun finish() =
            edit {
                val id = workoutId ?: return@edit
                if (!save()) return@edit
                val uid = requireNotNull(userId.value)
                val before = playerRepository.observeProgress(uid).first()
                when (val result = workoutRepository.completeWorkout(id)) {
                    is CompleteWorkoutResult.Completed ->
                        showCompletion(uid, id, result, before)
                    CompleteWorkoutResult.Empty -> refreshSets()
                    else -> close()
                }
            }

        private suspend fun creditActiveTrial(uid: String) {
            val history = workoutRepository.observeWorkoutsForUser(uid).first()
            BossTrialCredit.apply(context, uid, history)
        }

        private suspend fun showCompletion(
            uid: String,
            id: String,
            result: CompleteWorkoutResult.Completed,
            before: PlayerProgress?,
        ) {
            creditActiveTrial(uid)
            val progress = playerRepository.observeProgress(uid).first()
            val workout = workoutRepository.getWorkout(id)
            val gains =
                result.attributeDeltas
                    .filter { it.value > 0L }
                    .map { CelebrationAttributeGain(it.key, it.value) }
                    .sortedBy { it.attribute.ordinal }
            val subtitle =
                workoutSubtitle(
                    workout?.title ?: editor.value.title,
                    workout?.durationSeconds,
                    workout?.sets.orEmpty(),
                )
            val level = progress?.level ?: result.newLevel
            val into = progress?.currentLevelXp ?: 0L
            val toNext = progress?.xpToNextLevel ?: 0L
            editor.value =
                editor.value.copy(
                    completion =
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
                        ),
                )
        }

        private fun close() {
            editor.value = editor.value.copy(closed = true)
        }

        // Serialize taps, including Back during the first insert and repeated Finish taps.
        private fun edit(action: suspend () -> Unit) =
            viewModelScope.launch {
                writes.withLock {
                    val state = editor.value
                    if (state.ready && !state.closed && state.completion == null) action()
                }
            }

        private suspend fun refreshSets() {
            val workout = workoutRepository.getWorkout(requireNotNull(workoutId))
            editor.value = editor.value.copy(hasDraft = true, sets = workout?.sets.orEmpty())
        }

        private suspend fun save(set: NewSetSpec? = null): Boolean {
            val state = editor.value
            val spec =
                NewWorkoutSpec(
                    userId = requireNotNull(userId.value),
                    title = state.title.ifBlank { LogWorkoutUiState.DEFAULT_TITLE },
                    difficulty = state.difficulty,
                )
            val id = workoutRepository.saveDraft(workoutId, spec, set, resumed)
            if (id == null) {
                close()
                return false
            }
            workoutId = id
            savedStateHandle["draftId"] = id
            if (set != null) {
                resumed = false
                refreshSets()
            }
            return true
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
