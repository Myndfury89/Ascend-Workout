package com.ascend.feature.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.R
import com.ascend.core.common.WeightUnit
import com.ascend.core.common.WeightUnits
import com.ascend.core.designsystem.component.PrimaryActionButton
import com.ascend.core.designsystem.component.QuickProgressButton
import com.ascend.core.designsystem.component.WeightUnitSelector
import com.ascend.core.designsystem.textanim.BackgroundCharacters
import com.ascend.core.designsystem.textanim.RequiemDisplayTitle
import com.ascend.core.designsystem.textanim.RewardCelebration
import com.ascend.core.model.Difficulty
import com.ascend.core.model.Exercise
import com.ascend.core.model.WorkoutSet

@Composable
fun LogWorkoutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LogWorkoutViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val weightUnit by viewModel.weightUnit.collectAsStateWithLifecycle()
    LogWorkoutContent(
        weightUnit = weightUnit,
        onWeightUnitChange = viewModel::setWeightUnit,
        state = state,
        onBack = onBack,
        onTitleChange = viewModel::setTitle,
        onDifficultyChange = viewModel::setDifficulty,
        onAddSet = viewModel::addSet,
        onDeleteSet = viewModel::deleteSet,
        onFinish = viewModel::finish,
        onDismissCompletion = {
            viewModel.dismissCompletion()
            onBack()
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun LogWorkoutContent(
    state: LogWorkoutUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit,
    onAddSet: (Exercise, Int, Double?) -> Unit,
    onDeleteSet: (String) -> Unit,
    onFinish: () -> Unit,
    onDismissCompletion: () -> Unit,
    modifier: Modifier = Modifier,
    weightUnit: WeightUnit = WeightUnit.KILOGRAMS,
    onWeightUnitChange: (WeightUnit) -> Unit = {},
) {
    Box(modifier = modifier.fillMaxSize()) {
        BackgroundCharacters()
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                RequiemDisplayTitle(
                    text = stringResource(R.string.workout_log_action),
                    maxFontSize = 26.sp,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.workout_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.workout_difficulty_label), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { level ->
                    FilterChip(
                        selected = state.difficulty == level,
                        onClick = { onDifficultyChange(level) },
                        label = { Text(level.displayName) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.workout_weight_unit_label), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            WeightUnitSelector(selected = weightUnit, onSelect = onWeightUnitChange)
            Text(
                stringResource(R.string.workout_weight_unit_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))
            AddSetSection(
                exercises = state.exercises,
                preselectedExerciseId = state.preselectedExerciseId,
                weightUnit = weightUnit,
                onAddSet = onAddSet,
            )

            if (state.sets.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.workout_logged_sets), style = MaterialTheme.typography.titleMedium)
                state.sets.forEachIndexed { index, set ->
                    LoggedSetRow(index = index, set = set, weightUnit = weightUnit, onDelete = { onDeleteSet(set.id) })
                }
            }

            Spacer(Modifier.height(24.dp))
            PrimaryActionButton(
                text = stringResource(R.string.workout_finish),
                onClick = onFinish,
                enabled = state.canFinish,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    state.completion?.let { completion ->
        RewardCelebration(
            model = completion.celebration,
            onContinue = onDismissCompletion,
        )
    }
}

// PascalCase is the Compose convention, and this form was already a baselined long method; the
// detekt baseline is not edited here (the signature change for the search/preselect broke its match).
@Suppress("FunctionNaming", "LongMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSetSection(
    exercises: List<Exercise>,
    preselectedExerciseId: String?,
    weightUnit: WeightUnit,
    onAddSet: (Exercise, Int, Double?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var selected by
        remember(exercises, preselectedExerciseId) {
            mutableStateOf(resolvePreselectedExercise(exercises, preselectedExerciseId))
        }
    // The picker field doubles as a search box: typing filters by name or category.
    var search by remember(selected?.id) { mutableStateOf(selected?.name.orEmpty()) }
    var valueText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }

    Text(stringResource(R.string.workout_add_set), style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    // Show the full list when the field still holds the current selection; otherwise filter by text.
    val filtered = if (search == selected?.name) exercises else filterLogExercises(exercises, search)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = search,
            onValueChange = {
                search = it
                expanded = true
            },
            label = { Text(stringResource(R.string.workout_exercise_label)) },
            placeholder = { Text(stringResource(R.string.workout_pick_exercise)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            filtered.forEach { exercise ->
                DropdownMenuItem(
                    text = { Text("${exercise.name}  ·  ${exercise.category}") },
                    onClick = {
                        selected = exercise
                        search = exercise.name
                        expanded = false
                    },
                )
            }
        }
    }

    val exercise = selected
    val weighted = exercise?.isWeighted == true
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = valueText,
            onValueChange = { valueText = it.filter(Char::isDigit).take(5) },
            label = { Text(exercise?.defaultUnit ?: stringResource(R.string.workout_value_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(140.dp),
        )
        if (weighted) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                label = { Text("${stringResource(R.string.workout_weight_label)} (${weightUnit.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(120.dp),
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    val parsedValue = valueText.toIntOrNull()
    QuickProgressButton(
        label = stringResource(R.string.workout_add_set),
        enabled = exercise != null && parsedValue != null && parsedValue > 0,
        onClick = {
            val ex = exercise ?: return@QuickProgressButton
            val v = parsedValue ?: return@QuickProgressButton
            onAddSet(ex, v, weightText.toDoubleOrNull())
            valueText = ""
            weightText = ""
        },
    )
}

/** The exercise to preselect: the one matching [exerciseId], else the first in the catalog. */
internal fun resolvePreselectedExercise(
    exercises: List<Exercise>,
    exerciseId: String?,
): Exercise? = exercises.firstOrNull { it.id == exerciseId } ?: exercises.firstOrNull()

/** Filter the picker by name or category, case-insensitive. A blank query returns everything. */
internal fun filterLogExercises(
    exercises: List<Exercise>,
    query: String,
): List<Exercise> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return exercises
    return exercises.filter {
        it.name.lowercase().contains(needle) || it.category.lowercase().contains(needle)
    }
}

@Composable
private fun LoggedSetRow(
    index: Int,
    set: WorkoutSet,
    weightUnit: WeightUnit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Weight is stored canonically in kg; render it in the selected display unit.
        val weightSuffix = set.weight?.let { " @ ${WeightUnits.format(it, weightUnit)}" }.orEmpty()
        Text(
            "Set ${index + 1}: ${set.exerciseName} — ${set.volume.toInt()} ${set.unit}$weightSuffix",
            style = MaterialTheme.typography.bodyLarge,
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.workout_delete_set))
        }
    }
}
