// Composable functions are PascalCase by Compose convention, and a screen's content takes one
// callback per interaction; the detekt baseline is not edited here.
@file:Suppress("FunctionNaming", "LongParameterList")

package com.ascend.feature.training

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.model.Exercise

private const val TITLE = "Training Grounds"
private const val TAGLINE = "Every effort contributes to your ascension."
private const val SEARCH_PLACEHOLDER = "Search by name or category"
private const val TAB_ALL = "All exercises"
private const val TAB_FAVORITES = "Favorites"
private const val FAVORITES_HEADER = "Favorite training"
private const val BACK_LABEL = "‹ Back"
private const val LOADING = "Loading exercises…"
private const val EMPTY_SEARCH = "No exercises match your search."
private const val EMPTY_FAVORITES = "No favorites yet. Tap the star on any exercise to add it here."

/**
 * The Training Grounds library, entered from the Workout tab. Searchable by name or category, with
 * an All exercises / Favorites switch and a per-exercise star. Tapping a row opens Log Workout for
 * that exercise. Copy lives in code (Pathways/Training Grounds convention), not strings.xml.
 */
@Composable
fun TrainingGroundsScreen(
    onBack: () -> Unit = {},
    onOpenLogWorkout: (String) -> Unit = {},
    viewModel: TrainingGroundsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TrainingGroundsContent(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onTabChange = viewModel::onTabChange,
        onToggleFavorite = viewModel::onToggleFavorite,
        onExerciseSelected = onOpenLogWorkout,
    )
}

@Composable
fun TrainingGroundsContent(
    state: TrainingGroundsUiState,
    onBack: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onTabChange: (TrainingGroundsTab) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onExerciseSelected: (String) -> Unit = {},
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        TextButton(onClick = onBack) { Text(BACK_LABEL) }
        Text(TITLE, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            TAGLINE,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            singleLine = true,
            label = { Text(SEARCH_PLACEHOLDER) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.tab == TrainingGroundsTab.ALL,
                onClick = { onTabChange(TrainingGroundsTab.ALL) },
                label = { Text(TAB_ALL) },
            )
            FilterChip(
                selected = state.tab == TrainingGroundsTab.FAVORITES,
                onClick = { onTabChange(TrainingGroundsTab.FAVORITES) },
                label = { Text(TAB_FAVORITES) },
            )
        }
        Spacer(Modifier.height(8.dp))

        if (state.loading) {
            Text(LOADING, style = MaterialTheme.typography.bodyMedium)
        } else if (state.isEmpty) {
            EmptyMessage(state)
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                if (state.favoriteRows.isNotEmpty()) {
                    item { SectionHeader(FAVORITES_HEADER) }
                    items(state.favoriteRows, key = { "fav-${it.exercise.id}" }) { row ->
                        ExerciseRowCard(row, onToggleFavorite, onExerciseSelected)
                    }
                }
                state.sections.forEach { section ->
                    item(key = "cat-${section.category}") { SectionHeader(section.category) }
                    items(section.rows, key = { it.exercise.id }) { row ->
                        ExerciseRowCard(row, onToggleFavorite, onExerciseSelected)
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyMessage(state: TrainingGroundsUiState) {
    val message =
        if (state.tab == TrainingGroundsTab.FAVORITES && state.query.isBlank()) {
            EMPTY_FAVORITES
        } else {
            EMPTY_SEARCH
        }
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 24.dp),
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun ExerciseRowCard(
    row: TrainingGroundsRow,
    onToggleFavorite: (String) -> Unit,
    onExerciseSelected: (String) -> Unit,
) {
    val exercise = row.exercise
    Spacer(Modifier.height(8.dp))
    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().clickable { onExerciseSelected(exercise.id) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        exercise.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AttributeChip(exercise)
                }
            }
            FavoriteStar(exercise, row.isFavorite, onToggleFavorite)
        }
    }
}

@Composable
private fun AttributeChip(exercise: Exercise) {
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(exercise.primaryAttribute.name) },
        colors = AssistChipDefaults.assistChipColors(),
    )
}

@Composable
private fun FavoriteStar(
    exercise: Exercise,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
) {
    val label = if (isFavorite) "Unfavorite ${exercise.name}" else "Favorite ${exercise.name}"
    IconButton(onClick = { onToggleFavorite(exercise.id) }) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = label,
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
