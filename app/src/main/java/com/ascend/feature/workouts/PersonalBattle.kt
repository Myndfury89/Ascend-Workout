@file:Suppress("FunctionNaming", "LongParameterList", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.realm.RealmCatalog
import com.ascend.core.designsystem.realm.RealmDefinition
import com.ascend.core.designsystem.realm.RealmEnvironment
import com.ascend.core.designsystem.theme.StatusPalette
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossProgress
import com.ascend.core.domain.dungeon.BossTrial

internal const val BOSS_STARTER_TITLE = "Starter trial"
internal const val BOSS_STARTER_GOAL =
    "Complete one workout to begin. There is no deadline, and rest is never penalized."
internal const val BOSS_ABANDON_ACTION = "Abandon / restart"
internal const val BOSS_ABANDON_TITLE = "Abandon this trial?"
internal const val BOSS_ABANDON_BODY =
    "The current boss trial will reset so you can start again. " +
        "Your workouts and XP stay as they are. Rest is never penalized."
internal const val BOSS_ABANDON_CONFIRM = "Abandon and restart"
internal const val BOSS_ABANDON_KEEP = "Keep going"
private val BOSS_CARD_SCRIM = Color(0x6B030710)

@Composable
internal fun PersonalBattle(
    state: WorkoutsUiState,
    realm: RealmDefinition = RealmCatalog.realmForLevel(1),
    lowPerformance: Boolean = false,
) {
    if (state.player.isEmpty()) return
    val prefs = LocalContext.current.getSharedPreferences(BossTrialStore.prefsName(state.player), 0)
    val store = remember(prefs) { BossTrialStore(prefs) }
    var index by remember(store) { mutableStateOf(store.index()) }
    var active by remember(store) { mutableStateOf(store.readTrial()) }
    var confirmingAbandon by remember { mutableStateOf(false) }
    val name = AdaptiveBoss.names.getOrNull(index)
    val recommendedLevel = (index + 1) * AdaptiveBoss.LEVEL_STEP
    val firstTime = state.workouts.none { it.isCompleted && it.sets.isNotEmpty() }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
    ) {
        RealmEnvironment(
            realm = realm,
            modifier = Modifier.matchParentSize(),
            lowPerformance = lowPerformance,
        )
        // Extra scrim so trial copy stays readable over the realm plate, matching unlock overlays.
        Box(Modifier.matchParentSize().background(BOSS_CARD_SCRIM))
        Column(Modifier.padding(16.dp)) {
            if (name == null) {
                Text("All 20 adversaries defeated", color = StatusPalette.textPrimary)
            } else {
                ActiveBossCard(
                    index = index,
                    name = name,
                    recommendedLevel = recommendedLevel,
                    state = state,
                    firstTime = firstTime,
                    active = active,
                    onStart = { value ->
                        store.save(value)
                        active = value
                    },
                    onVictory = {
                        store.recordVictory()
                        index++
                        active = null
                    },
                    onAbandon = { confirmingAbandon = true },
                )
            }
        }
    }

    if (confirmingAbandon) {
        AbandonTrialDialog(
            onConfirm = {
                store.abandon()
                active = null
                confirmingAbandon = false
            },
            onDismiss = { confirmingAbandon = false },
        )
    }
}

@Composable
private fun ActiveBossCard(
    index: Int,
    name: String,
    recommendedLevel: Int,
    state: WorkoutsUiState,
    firstTime: Boolean,
    active: BossTrial?,
    onStart: (BossTrial) -> Unit,
    onVictory: () -> Unit,
    onAbandon: () -> Unit,
) {
    val now = System.currentTimeMillis()
    val trial =
        active ?: remember(state.workouts, firstTime) {
            if (firstTime) AdaptiveBoss.starter(now) else AdaptiveBoss.offer(state.workouts, now)
        }
    val score = AdaptiveBoss.score(trial, state.workouts, System.currentTimeMillis())
    BossPortrait(index = index, bossName = name)
    Spacer(Modifier.height(8.dp))
    Text(
        "$name · ${AdaptiveBoss.HP - score.damage}/1000 HP",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = StatusPalette.textPrimary,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "Recommended from level $recommendedLevel. Guidance only.",
        style = MaterialTheme.typography.bodySmall,
        color = StatusPalette.textMuted,
    )
    Spacer(Modifier.height(8.dp))
    BossGoalCopy(firstTime = firstTime, active = active, trial = trial, score = score)
    Spacer(Modifier.height(8.dp))
    BossTrialActions(
        name = name,
        firstTime = firstTime,
        trial = trial,
        active = active,
        score = score,
        onStart = onStart,
        onVictory = onVictory,
        onAbandon = onAbandon,
    )
}

@Composable
private fun BossGoalCopy(
    firstTime: Boolean,
    active: BossTrial?,
    trial: BossTrial,
    score: BossProgress,
) {
    val ink = StatusPalette.textPrimary
    if (firstTime) {
        Text(BOSS_STARTER_TITLE, fontWeight = FontWeight.Bold, color = ink)
        Spacer(Modifier.height(4.dp))
        Text(BOSS_STARTER_GOAL, style = MaterialTheme.typography.bodyMedium, color = ink)
        if (active != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Complete workouts on ${score.days}/${trial.days} days after starting. No deadline.",
                color = ink,
            )
        }
    } else {
        Text(
            "Complete workouts on ${score.days}/${trial.days} days after starting. No deadline.",
            color = ink,
        )
        trial.goal?.let {
            Spacer(Modifier.height(4.dp))
            Text("${it.name} · ${it.baseline} → ${it.target} ${it.unit} in one session", color = ink)
        }
    }
}

@Composable
private fun BossTrialActions(
    name: String,
    firstTime: Boolean,
    trial: BossTrial,
    active: BossTrial?,
    score: BossProgress,
    onStart: (BossTrial) -> Unit,
    onVictory: () -> Unit,
    onAbandon: () -> Unit,
) {
    val ink = StatusPalette.textPrimary
    when {
        active == null -> {
            if (trial.goal != null) {
                TextButton(onClick = { onStart(trial.copy(started = System.currentTimeMillis())) }) {
                    Text("Start challenge")
                }
            }
            TextButton(onClick = { onStart(trial.copy(started = System.currentTimeMillis(), goal = null)) }) {
                Text(if (firstTime) "Start starter trial" else "Start with consistency only")
            }
        }
        score.damage == AdaptiveBoss.HP -> {
            Text("$name defeated", color = ink)
            TextButton(onClick = onVictory) { Text("Record victory") }
        }
        else -> {
            if (score.breakthrough) {
                Text("Breakthrough earned · +250", color = ink)
            } else if (trial.goal != null) {
                TextButton(onClick = { onStart(trial.copy(goal = null)) }) {
                    Text("Switch to consistency · keep days")
                }
            } else {
                Text("Consistency · finish all days for +250", color = ink)
            }
            TextButton(onClick = onAbandon) { Text(BOSS_ABANDON_ACTION) }
        }
    }
}

@Composable
private fun AbandonTrialDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(BOSS_ABANDON_TITLE) },
        text = { Text(BOSS_ABANDON_BODY) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(BOSS_ABANDON_CONFIRM) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(BOSS_ABANDON_KEEP) }
        },
    )
}
