// Composable functions are PascalCase by Compose convention; the detekt baseline is not edited here.
@file:Suppress("FunctionNaming", "LongParameterList", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.R
import com.ascend.core.designsystem.component.CenteredPlaceholder
import com.ascend.core.designsystem.realm.RealmAtmosphereViewModel
import com.ascend.core.designsystem.realm.RealmCatalog
import com.ascend.core.designsystem.realm.RealmDefinition
import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutStatus
import java.text.DateFormat
import java.util.Date

@Composable
fun WorkoutScreen(
    onResumeWorkout: (String) -> Unit,
    onLogWorkout: () -> Unit,
    onOpenTrainingGrounds: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutsViewModel = hiltViewModel(),
    realmViewModel: RealmAtmosphereViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val realmState by realmViewModel.state.collectAsStateWithLifecycle()
    WorkoutTabContent(
        state = state,
        onResumeWorkout = onResumeWorkout,
        onLogWorkout = onLogWorkout,
        onOpenTrainingGrounds = onOpenTrainingGrounds,
        modifier = modifier,
        realm = realmState.realm,
        lowPerformance = realmState.lowPerformance,
    )
}

@Composable
internal fun WorkoutTabContent(
    state: WorkoutsUiState,
    onResumeWorkout: (String) -> Unit,
    onLogWorkout: () -> Unit,
    onOpenTrainingGrounds: () -> Unit,
    modifier: Modifier = Modifier,
    realm: RealmDefinition = RealmCatalog.realmForLevel(1),
    lowPerformance: Boolean = false,
) {
    var battleVisible by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
        if (battleVisible) {
            BossBattleBottomGlow()
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                TrainingGroundsEntryCard(onOpenTrainingGrounds)
            }
            if (!state.isLoading) {
                item {
                    Spacer(Modifier.height(12.dp))
                    PersonalBattle(
                        state,
                        realm = realm,
                        lowPerformance = lowPerformance,
                        onBattleVisible = { battleVisible = it },
                    )
                }
            }
            if (!state.isLoading && state.workouts.isEmpty()) {
                item {
                    Spacer(Modifier.height(12.dp))
                    CenteredPlaceholder(
                        title = stringResource(R.string.dest_workout),
                        message = stringResource(R.string.workout_empty),
                        icon = Icons.Filled.FitnessCenter,
                    )
                }
            } else {
                items(state.workouts, key = { it.id }) { workout ->
                    Spacer(Modifier.height(12.dp))
                    WorkoutListCard(workout, onResumeWorkout)
                }
            }
            item { Spacer(Modifier.height(88.dp)) }
        }

        ExtendedFloatingActionButton(
            onClick = onLogWorkout,
            // An expanded extended FAB hides its text from accessibility, so the icon carries the label.
            icon = { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.workout_log_action)) },
            text = { Text(stringResource(R.string.workout_log_action)) },
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
        )
    }
}

private val BossGlowMid = Color(0x66C81E1E)
private val BossGlowDeep = Color(0x99A31414)

@Composable
private fun BoxScope.BossBattleBottomGlow() {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(140.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, BossGlowMid, BossGlowDeep),
                ),
            ),
    )
}

private const val TRAINING_GROUNDS_TITLE = "Training Grounds"
private const val TRAINING_GROUNDS_SUBTITLE = "Browse the exercise library, search, and favorite your training."

@Composable
internal fun TrainingGroundsEntryCard(onOpenTrainingGrounds: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenTrainingGrounds),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    TRAINING_GROUNDS_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    TRAINING_GROUNDS_SUBTITLE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun WorkoutListCard(
    workout: Workout,
    onResume: (String) -> Unit,
) {
    val canResume = workout.status == WorkoutStatus.IN_PROGRESS
    val card = if (canResume) Modifier.clickable { onResume(workout.id) } else Modifier
    Card(modifier = card.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (canResume) {
                Text(stringResource(R.string.workout_resume), color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
            }
            Text(workout.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(workout.performedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val summary =
                "${workout.setCount} sets  •  ${workout.totalVolume.toInt()} total volume" +
                    if (canResume) "  •  in progress" else ""
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (workout.status == WorkoutStatus.COMPLETED) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}
