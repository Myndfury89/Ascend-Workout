// Composable functions are PascalCase by Compose convention, and a screen's content takes one
// callback per interaction; the detekt baseline is not edited here.
@file:Suppress("FunctionNaming", "LongParameterList", "LongMethod", "CyclomaticComplexMethod", "MagicNumber", "MaxLineLength")

package com.ascend.feature.training

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.motion.AscendEasing
import com.ascend.core.designsystem.motion.AscendMotionTokens
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.textanim.TRAINING_GROUNDS_ENTRANCE_MS
import com.ascend.core.designsystem.textanim.TrainingGroundsHeader
import com.ascend.core.designsystem.textanim.TrainingGroundsSectionHeading
import com.ascend.core.designsystem.textanim.stage
import com.ascend.core.model.Exercise

private const val TITLE = "Training Grounds"
private const val TAGLINE = "Every effort contributes to your ascension."
private const val SEARCH_PLACEHOLDER = "Search by name or category"
private const val TAB_ALL = "All exercises"
private const val TAB_FAVORITES = "Favorites"
private const val FAVORITES_HEADER = "Favorite training"
private const val BACK_LABEL = "‹ Back"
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
    val realmViewModel: com.ascend.core.designsystem.realm.RealmAtmosphereViewModel = hiltViewModel()
    val realmState by realmViewModel.state.collectAsStateWithLifecycle()
    TrainingGroundsContent(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onTabChange = viewModel::onTabChange,
        onToggleFavorite = viewModel::onToggleFavorite,
        onExerciseSelected = onOpenLogWorkout,
        realmBar = {
            com.ascend.core.designsystem.realm.RealmModeBar(
                state = realmState,
                onMode = realmViewModel::setMode,
                onChoose = realmViewModel::chooseRealm,
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingGroundsContent(
    state: TrainingGroundsUiState,
    onBack: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onTabChange: (TrainingGroundsTab) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onExerciseSelected: (String) -> Unit = {},
    realmBar: @Composable () -> Unit = {},
) {
    val spec = LocalMotionSpec.current
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(spec.reducedMotion) {
        entrance.snapTo(0f)
        if (spec.reducedMotion) {
            entrance.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            entrance.animateTo(
                TRAINING_GROUNDS_ENTRANCE_MS.toFloat(),
                tween(TRAINING_GROUNDS_ENTRANCE_MS, easing = LinearEasing),
            )
        }
    }
    val t = if (spec.reducedMotion) TRAINING_GROUNDS_ENTRANCE_MS.toFloat() else entrance.value
    val fade = if (spec.reducedMotion) entrance.value else 1f
    val visibleCount =
        state.favoriteRows.size + state.sections.sumOf { it.rows.size }
    val announcement =
        when {
            state.isEmpty && state.tab == TrainingGroundsTab.FAVORITES && state.query.isBlank() -> EMPTY_FAVORITES
            state.isEmpty -> EMPTY_SEARCH
            visibleCount == 1 -> "1 exercise"
            else -> "$visibleCount exercises"
        }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .graphicsLayer { alpha = fade },
        ) {
            TextButton(onClick = onBack) { Text(BACK_LABEL) }
            TrainingGroundsHeader(title = TITLE, tagline = TAGLINE)
            Spacer(Modifier.height(8.dp))
            com.ascend.core.designsystem.neon.RuneBand()
            Spacer(Modifier.height(8.dp))
            realmBar()
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                singleLine = true,
                label = { Text(SEARCH_PLACEHOLDER) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = if (spec.reducedMotion) 1f else stage(t, 510f, 770f)
                            alpha = p
                            translationY = (1f - p) * 6f
                        },
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier.graphicsLayer {
                        val p = if (spec.reducedMotion) 1f else stage(t, 580f, 840f)
                        alpha = p
                        translationY = (1f - p) * 6f
                    },
            ) {
                FilterChip(
                    selected = state.tab == TrainingGroundsTab.ALL,
                    onClick = { onTabChange(TrainingGroundsTab.ALL) },
                    label = { Text(TAB_ALL, maxLines = 1) },
                )
                FilterChip(
                    selected = state.tab == TrainingGroundsTab.FAVORITES,
                    onClick = { onTabChange(TrainingGroundsTab.FAVORITES) },
                    label = { Text(TAB_FAVORITES, maxLines = 1) },
                )
            }
            Spacer(Modifier.height(8.dp))

            val fadeMs = if (spec.reducedMotion) AscendVerb.REDUCED_MS else AscendMotionTokens.STANDARD
            val fadeEasing = if (spec.reducedMotion) LinearEasing else AscendEasing.settle
            if (state.isEmpty) {
                EmptyMessage(state, announcement)
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = announcement
                    },
                ) {
                    if (state.favoriteRows.isNotEmpty()) {
                        item(key = "fav-header") {
                            TrainingGroundsSectionHeading(
                                title = FAVORITES_HEADER,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                        itemsIndexed(state.favoriteRows, key = { _, row -> "fav-${row.exercise.id}" }) { _, row ->
                            ExerciseRowCard(
                                row = row,
                                onToggleFavorite = onToggleFavorite,
                                onExerciseSelected = onExerciseSelected,
                                modifier =
                                    libraryRowMotion(
                                        reducedMotion = spec.reducedMotion,
                                        fadeMs = fadeMs,
                                        fadeEasing = fadeEasing,
                                    ),
                            )
                        }
                    }
                    state.sections.forEach { section ->
                        item(key = "cat-${section.category}") {
                            TrainingGroundsSectionHeading(
                                title = section.category,
                                countLabel =
                                    if (section.category == state.sections.lastOrNull()?.category) {
                                        "${state.sections.sumOf { it.rows.size }} exercises"
                                    } else {
                                        null
                                    },
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                        itemsIndexed(section.rows, key = { _, row -> row.exercise.id }) { _, row ->
                            ExerciseRowCard(
                                row = row,
                                onToggleFavorite = onToggleFavorite,
                                onExerciseSelected = onExerciseSelected,
                                modifier =
                                    libraryRowMotion(
                                        reducedMotion = spec.reducedMotion,
                                        fadeMs = fadeMs,
                                        fadeEasing = fadeEasing,
                                    ),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyItemScope.libraryRowMotion(
    reducedMotion: Boolean,
    fadeMs: Int,
    fadeEasing: androidx.compose.animation.core.Easing,
): Modifier =
    Modifier
        .animateItem(
            fadeInSpec = tween(fadeMs, easing = fadeEasing),
            fadeOutSpec = tween(if (reducedMotion) fadeMs else 0, easing = fadeEasing),
            placementSpec =
                if (reducedMotion) {
                    snap()
                } else {
                    tween(AscendMotionTokens.STANDARD, easing = AscendEasing.settle)
                },
        )

@Composable
private fun EmptyMessage(
    state: TrainingGroundsUiState,
    announcement: String,
) {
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
        modifier =
            Modifier
                .padding(vertical = 24.dp)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = announcement
                },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseRowCard(
    row: TrainingGroundsRow,
    onToggleFavorite: (String) -> Unit,
    onExerciseSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val exercise = row.exercise
    Spacer(Modifier.height(8.dp))
    com.ascend.core.designsystem.neon.NeonGlassPanel(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { onExerciseSelected(exercise.id) }
                .semantics { contentDescription = "Open ${exercise.name}" },
        contentPadding = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
        label = { Text(exercise.primaryAttribute.name, maxLines = 1) },
        colors =
            AssistChipDefaults.assistChipColors(
                disabledLabelColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            ),
    )
}

@Composable
private fun FavoriteStar(
    exercise: Exercise,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
) {
    val spec = LocalMotionSpec.current
    val scale = remember { Animatable(1f) }
    LaunchedEffect(isFavorite, spec.reducedMotion) {
        if (spec.reducedMotion || !isFavorite) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(0.7f)
            scale.animateTo(1f, tween(AscendVerb.LOCK_MS, easing = com.ascend.core.designsystem.motion.AscendVerbEasing.lock))
        }
    }
    val label = if (isFavorite) "Unfavorite ${exercise.name}" else "Favorite ${exercise.name}"
    IconButton(onClick = { onToggleFavorite(exercise.id) }) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = label,
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
        )
    }
}
