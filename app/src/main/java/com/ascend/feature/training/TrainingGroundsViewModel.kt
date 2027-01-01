package com.ascend.feature.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.domain.repository.ExerciseFavoriteRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import com.ascend.core.model.Exercise
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keep the combined flow warm briefly across config changes, matching the other view models. */
private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L

/** Which slice of the library is shown. */
enum class TrainingGroundsTab {
    ALL,
    FAVORITES,
}

/** One library row: the movement plus whether it is a favorite for the current user. */
data class TrainingGroundsRow(
    val exercise: Exercise,
    val isFavorite: Boolean,
)

/** A category heading and its rows, used to group the full library. */
data class TrainingGroundsSection(
    val category: String,
    val rows: List<TrainingGroundsRow>,
)

data class TrainingGroundsUiState(
    val loading: Boolean = true,
    val query: String = "",
    val tab: TrainingGroundsTab = TrainingGroundsTab.ALL,
    // Favorites shown first (All tab only, when non-empty), newest-starred first.
    val favoriteRows: List<TrainingGroundsRow> = emptyList(),
    // The library grouped by category (already filtered by query and tab).
    val sections: List<TrainingGroundsSection> = emptyList(),
    val hasAnyFavorites: Boolean = false,
) {
    /** No rows match the current query/tab — the screen shows an explicit empty message. */
    val isEmpty: Boolean get() = favoriteRows.isEmpty() && sections.isEmpty()
}

@HiltViewModel
class TrainingGroundsViewModel
    @Inject
    constructor(
        private val workoutRepository: WorkoutRepository,
        private val favoriteRepository: ExerciseFavoriteRepository,
        private val playerRepository: PlayerRepository,
        private val seedExerciseCatalog: SeedExerciseCatalogUseCase,
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val tab = MutableStateFlow(TrainingGroundsTab.ALL)

        // Subscribe after the first seed so a fresh install cannot emit an empty catalog first.
        private val catalogReady =
            viewModelScope.async {
                playerRepository.ensureLocalPlayer()
                seedExerciseCatalog()
            }

        val uiState: StateFlow<TrainingGroundsUiState> =
            combine(
                workoutRepository.observeExercises().onStart { catalogReady.await() },
                favoriteRepository.observeFavoriteIds(),
                query,
                tab,
            ) { exercises, favoriteIds, q, t ->
                trainingGroundsUiState(exercises, favoriteIds, q, t)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS), TrainingGroundsUiState())

        fun onQueryChange(value: String) {
            query.value = value
        }

        fun onTabChange(value: TrainingGroundsTab) {
            tab.value = value
        }

        fun onToggleFavorite(exerciseId: String) {
            viewModelScope.launch { favoriteRepository.toggle(exerciseId) }
        }
    }

/**
 * Pure projection of the Training Grounds state from its inputs, so search, the All/Favorites
 * filter, and grouping are testable without Android. Matching on name or category is
 * case-insensitive. [favoriteIds] preserves its iteration order (newest first).
 */
internal fun trainingGroundsUiState(
    exercises: List<Exercise>,
    favoriteIds: Set<String>,
    query: String,
    tab: TrainingGroundsTab,
): TrainingGroundsUiState {
    val needle = query.trim().lowercase()

    fun matches(exercise: Exercise): Boolean =
        needle.isEmpty() ||
            exercise.name.lowercase().contains(needle) ||
            exercise.category.lowercase().contains(needle)

    val byId = exercises.associateBy { it.id }
    // Favorites in starred order, resolved against the catalog and the query.
    val favoriteRows =
        favoriteIds.mapNotNull { byId[it] }
            .filter(::matches)
            .map { TrainingGroundsRow(it, isFavorite = true) }

    val visible =
        when (tab) {
            TrainingGroundsTab.ALL -> exercises
            TrainingGroundsTab.FAVORITES -> exercises.filter { it.id in favoriteIds }
        }.filter(::matches)

    val sections =
        visible
            .groupBy { it.category }
            .toSortedMap()
            .map { (category, rows) ->
                TrainingGroundsSection(
                    category = category,
                    rows =
                        rows.sortedBy { it.name.lowercase() }
                            .map { TrainingGroundsRow(it, isFavorite = it.id in favoriteIds) },
                )
            }

    return TrainingGroundsUiState(
        loading = false,
        query = query,
        tab = tab,
        // The dedicated favorites band is only for the All tab; the Favorites tab already lists them.
        favoriteRows = if (tab == TrainingGroundsTab.ALL) favoriteRows else emptyList(),
        sections = sections,
        hasAnyFavorites = favoriteIds.any { byId.containsKey(it) },
    )
}
