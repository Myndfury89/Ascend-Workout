package com.ascend.feature.workouts

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossGoal
import com.ascend.core.domain.dungeon.BossTrial

private fun SharedPreferences.readTrial(): BossTrial? {
    if (!contains("started")) return null
    val goal =
        getString("exercise", null)?.let {
            BossGoal(
                it,
                getString("name", "").orEmpty(),
                getString("unit", "").orEmpty(),
                getString("baseline", "0")!!.toDouble(),
                getString("target", "0")!!.toDouble(),
            )
        }
    return BossTrial(getLong("started", 0), getInt("days", 1), goal, getString("zone", "UTC")!!)
}

private fun SharedPreferences.save(trial: BossTrial) {
    edit()
        .putLong("started", trial.started)
        .putInt("days", trial.days)
        .putString("zone", trial.zone)
        .putString("exercise", trial.goal?.exercise)
        .putString("name", trial.goal?.name)
        .putString("unit", trial.goal?.unit)
        .putString("baseline", trial.goal?.baseline?.toString())
        .putString("target", trial.goal?.target?.toString())
        .apply()
}

@Suppress("FunctionNaming") // Compose components use PascalCase.
@Composable
internal fun PersonalBattle(state: WorkoutsUiState) {
    val prefs = LocalContext.current.getSharedPreferences("boss_v1_" + state.player, 0)
    var index by remember(prefs) { mutableStateOf(prefs.getInt("index", 0)) }
    var active by remember(prefs) { mutableStateOf(prefs.readTrial()) }
    val name = AdaptiveBoss.names.getOrNull(index)
    val level = AdaptiveBoss.unlockLevel(index)
    Column {
        when {
            name == null -> Text("All 20 adversaries defeated")
            state.level < level -> Text("$name unlocks at level $level")
            else -> {
                val now = System.currentTimeMillis()
                val trial =
                    active ?: remember(state.workouts, state.level, index) {
                        AdaptiveBoss.offer(state.workouts, now, playerLevel = state.level, index = index)
                    }
                val score = AdaptiveBoss.score(trial, state.workouts, System.currentTimeMillis())
                Text("Boss ${index + 1} · $name · ${AdaptiveBoss.HP - score.damage}/1000 HP")
                Text("Scaled to your training · Your level ${state.level}")
                Text("Complete workouts on ${score.days}/${trial.days} days after starting. No deadline.")
                trial.goal?.let {
                    Text("${it.name} · ${it.baseline} → ${it.target} ${it.unit} in one session")
                }

                fun start(value: BossTrial) {
                    prefs.save(value)
                    active = value
                }
                when {
                    active == null -> {
                        if (trial.goal != null) {
                            TextButton(onClick = { start(trial.copy(started = System.currentTimeMillis())) }) {
                                Text("Start challenge")
                            }
                        }
                        TextButton(onClick = { start(trial.copy(started = System.currentTimeMillis(), goal = null)) }) {
                            Text("Start with consistency only")
                        }
                    }
                    score.damage == AdaptiveBoss.HP -> {
                        Text("$name defeated")
                        TextButton(onClick = {
                            prefs.edit().clear().putInt("index", index + 1).apply()
                            index++
                            active = null
                        }) { Text("Record victory") }
                    }
                    score.breakthrough -> Text("Breakthrough earned · +250")
                    trial.goal != null -> {
                        TextButton(onClick = { start(trial.copy(goal = null)) }) {
                            Text("Switch to consistency · keep days")
                        }
                    }
                    else -> Text("Consistency · finish all days for +250")
                }
            }
        }
    }
}
