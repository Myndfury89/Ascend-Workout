package com.ascend.feature.training

import androidx.lifecycle.viewModelScope
import com.ascend.core.domain.repository.ExerciseFavoriteRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.domain.usecase.SeedExerciseCatalogUseCase
import com.ascend.core.model.AttributeType
import com.ascend.core.model.Exercise
import com.ascend.core.model.ObjectiveType
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TG-3: the Training Grounds projection — search by name or category, the All/Favorites filter, the
 * favorites band, grouping, and empty states — verified without Android via [trainingGroundsUiState].
 */
class TrainingGroundsViewModelTest {
    private fun exercise(
        id: String,
        name: String,
        category: String,
        attribute: AttributeType = AttributeType.ENDURANCE,
    ) = Exercise(
        id = id,
        name = name,
        category = category,
        primaryAttribute = attribute,
        measurementType = ObjectiveType.DURATION,
        defaultUnit = "seconds",
        isWeighted = false,
        preferredSetSize = null,
        tags = emptySet(),
        isBuiltIn = true,
    )

    private val catalog =
        listOf(
            exercise("ex-walk", "Walking", "Cardio"),
            exercise("ex-boxing", "Boxing", "Combat"),
            exercise("ex-shadowbox", "Shadowboxing", "Combat"),
            exercise("ex-bench", "Bench Press", "Weights", AttributeType.STRENGTH),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a first install waits for seeding and keeps the latest search`() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            val exercises = MutableStateFlow(emptyList<Exercise>())
            val ready = CompletableDeferred<Unit>()
            val workouts = mockk<WorkoutRepository>()
            val favorites = mockk<ExerciseFavoriteRepository>()
            val player = mockk<PlayerRepository>()
            val seed = mockk<SeedExerciseCatalogUseCase>()
            every { workouts.observeExercises() } returns exercises
            every { favorites.observeFavoriteIds() } returns flowOf(emptySet())
            coEvery { player.ensureLocalPlayer() } returns "test"
            coEvery { seed() } coAnswers {
                ready.await()
                exercises.value = catalog
            }
            val vm = TrainingGroundsViewModel(workouts, favorites, player, seed)
            try {
                val states = mutableListOf<TrainingGroundsUiState>()
                backgroundScope.launch(dispatcher) { vm.uiState.take(2).toList(states) }
                vm.onQueryChange("boxing")
                assertTrue(vm.uiState.value.loading)
                ready.complete(Unit)
                assertEquals(listOf(true, false), states.map { it.loading })
                assertEquals("boxing", states.last().query)
                assertFalse(states.last().isEmpty)
            } finally {
                vm.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `all tab groups the whole catalog by category, sorted`() {
        val state = trainingGroundsUiState(catalog, emptySet(), query = "", tab = TrainingGroundsTab.ALL)

        assertEquals(listOf("Cardio", "Combat", "Weights"), state.sections.map { it.category })
        // Combat rows are name-sorted: Boxing before Shadowboxing.
        assertEquals(listOf("Boxing", "Shadowboxing"), state.sections[1].rows.map { it.exercise.name })
        assertFalse(state.isEmpty)
    }

    @Test
    fun `search matches name case-insensitively`() {
        val state = trainingGroundsUiState(catalog, emptySet(), query = "box", tab = TrainingGroundsTab.ALL)

        val names = state.sections.flatMap { it.rows }.map { it.exercise.name }
        assertEquals(setOf("Boxing", "Shadowboxing"), names.toSet())
    }

    @Test
    fun `search matches category case-insensitively`() {
        val state = trainingGroundsUiState(catalog, emptySet(), query = "CARDIO", tab = TrainingGroundsTab.ALL)

        assertEquals(listOf("Cardio"), state.sections.map { it.category })
        assertEquals(listOf("Walking"), state.sections[0].rows.map { it.exercise.name })
    }

    @Test
    fun `no match yields an empty state`() {
        val state = trainingGroundsUiState(catalog, emptySet(), query = "zzz", tab = TrainingGroundsTab.ALL)

        assertTrue(state.isEmpty)
        assertTrue(state.sections.isEmpty())
        assertTrue(state.favoriteRows.isEmpty())
    }

    @Test
    fun `favorites band appears first on the all tab in starred order`() {
        // Starred newest-first: shadowbox then walk.
        val favorites = linkedSetOf("ex-shadowbox", "ex-walk")
        val state = trainingGroundsUiState(catalog, favorites, query = "", tab = TrainingGroundsTab.ALL)

        assertEquals(listOf("Shadowboxing", "Walking"), state.favoriteRows.map { it.exercise.name })
        assertTrue("favorite rows are flagged", state.favoriteRows.all { it.isFavorite })
        assertTrue(state.hasAnyFavorites)
        // The same exercises still appear under their categories, flagged as favorites.
        val boxingRow = state.sections.first { it.category == "Cardio" }.rows.first { it.exercise.id == "ex-walk" }
        assertTrue(boxingRow.isFavorite)
    }

    @Test
    fun `favorites tab lists only favorites and shows no separate band`() {
        val favorites = setOf("ex-boxing")
        val state = trainingGroundsUiState(catalog, favorites, query = "", tab = TrainingGroundsTab.FAVORITES)

        assertTrue("no dedicated band on the favorites tab", state.favoriteRows.isEmpty())
        assertEquals(listOf("Combat"), state.sections.map { it.category })
        assertEquals(listOf("Boxing"), state.sections[0].rows.map { it.exercise.name })
    }

    @Test
    fun `favorites tab with no favorites is empty`() {
        val state = trainingGroundsUiState(catalog, emptySet(), query = "", tab = TrainingGroundsTab.FAVORITES)

        assertTrue(state.isEmpty)
        assertFalse(state.hasAnyFavorites)
    }

    @Test
    fun `search applies within the favorites tab`() {
        val favorites = setOf("ex-boxing", "ex-walk")
        val state = trainingGroundsUiState(catalog, favorites, query = "walk", tab = TrainingGroundsTab.FAVORITES)

        assertEquals(listOf("Walking"), state.sections.flatMap { it.rows }.map { it.exercise.name })
    }
}
