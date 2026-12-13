@file:Suppress("FunctionNaming")

package com.ascend.linked

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.feature.dashboard.prototype.StatusPrototypeData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val WEEK = 7
private const val PERCENT = 100

@Composable
internal fun TodayOverview(data: StatusPrototypeData) {
    val model = active.current ?: return
    val history by model.timeline.collectAsStateWithLifecycle(initialValue = emptyList())
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val sessions =
        history.filter { it.isCompleted }.groupBy { Instant.ofEpochMilli(it.performedAt).atZone(zone).toLocalDate() }
    val days = sessions.keys.count { it <= today && it > today.minusDays(WEEK.toLong()) }
    val recent = sessions[today].orEmpty()
    var detail by remember { mutableStateOf("") }
    val path = model.identity ?: "Unbound"
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
        AccountShortcuts(model)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TODAY", color = muted, letterSpacing = 2.sp)
            Text("$path  ·  Lv ${data.level}", color = ink, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceAround) {
            Gauge("Level XP", data.playerXpFraction, blue) {
                detail = "${data.playerXpInLevel} of ${data.playerXpForLevel} XP toward the next level."
            }
            Gauge("Class XP", data.classXpFraction, Color(0xFFC6ACFF), if (model.identity == null) "—" else null) {
                detail =
                    if (model.identity == null) {
                        "Finish your first training day to reveal your class tomorrow."
                    } else {
                        "$path · ${data.classXpInLevel} of ${data.classXpForLevel} class XP."
                    }
            }
            Gauge("Last 7 days", days.toFloat() / WEEK, Color(0xFFF5C17E), "$days/$WEEK") {
                detail = "$days training days in the past week. Rest days count toward the week too."
            }
        }
        val latest = recent.maxByOrNull { it.performedAt }
        Column(
            Modifier.fillMaxWidth().background(Color(0xFF191F2B), RoundedCornerShape(14.dp))
                .clickable { detail = "" }.padding(14.dp),
        ) {
            val label = if (detail.isBlank()) "TODAY’S WORKOUTS  ·  ${recent.size}" else "PROGRESS  ·  TAP TO CLOSE"
            Text(label, color = blue)
            Text(detail.ifBlank { latest?.title ?: "Sync or log your first session in Workouts." }, color = ink)
        }
    }
}

@Composable
private fun Gauge(
    label: String,
    progress: Float,
    tint: Color,
    value: String? = null,
    action: () -> Unit,
) {
    Column(Modifier.clickable(onClick = action), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.size(72.dp),
                color = tint,
                trackColor = Color(0xFF303848),
                strokeWidth = 4.dp,
            )
            Text(value ?: "${(progress * PERCENT).toInt()}%", color = ink, fontWeight = FontWeight.Bold)
        }
        Text(label, color = muted, fontSize = 12.sp)
    }
}

@Composable
internal fun AccountShortcuts(model: TrainingModel) {
    val profile by model.profile.collectAsStateWithLifecycle(initialValue = null)
    var editing by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { editing = true }, modifier = Modifier.weight(1f), enabled = profile != null) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = blue)
            Text("Profile", Modifier.padding(start = 6.dp), color = ink)
        }
        OutlinedButton(onClick = { settings = true }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.Settings, contentDescription = null, tint = blue)
            Text("Settings", Modifier.padding(start = 6.dp), color = ink)
        }
    }
    if (editing && profile != null) Profile(model, profile?.displayName.orEmpty()) { editing = false }
    if (settings) Settings(model) { settings = false }
}
