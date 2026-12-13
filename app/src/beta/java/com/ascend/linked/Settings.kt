@file:Suppress("FunctionNaming")

package com.ascend.linked

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.common.HeightUnits
import com.ascend.core.common.WeightUnit
import com.ascend.core.common.WeightUnits
import com.ascend.core.model.onboarding.BodyMetrics

internal val ground = Color(0xFF12141C)
internal val ink = Color(0xFFF2F3FA)
internal val muted = Color(0xFFACB3C9)
internal val blue = Color(0xFF8EB9FF)

@Composable
internal fun Settings(
    model: TrainingModel,
    close: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var assistants by remember { mutableStateOf(false) }
    val profile by model.profile.collectAsStateWithLifecycle(initialValue = null)
    if (editing) {
        Profile(model, profile?.displayName.orEmpty()) { editing = false }
        return
    }
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        if (assistants) {
            Assistants(model) { assistants = false }
            return@Dialog
        }
        Column(
            Modifier.fillMaxSize().background(ground).systemBarsPadding()
                .verticalScroll(rememberScrollState()).padding(18.dp).padding(bottom = 56.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = close) { Text("‹  Back", color = blue) }
                Text("Settings", color = ink, fontSize = 22.sp)
            }
            Group("ACCOUNT") {
                Setting("Profile", profile?.displayName ?: "…") { editing = profile != null }
            }
            Group("YOUR CLASS") {
                Text(model.identity ?: "Unbound", color = blue, fontSize = 20.sp)
                Text(
                    "Each training day counts once. Your most common training style over the last 28 days " +
                        "determines your class. A tie keeps your current class.",
                    color = ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "General workouts count toward Guardian.",
                    color = ink,
                )
            }
            Preferences(model)
            ConnectedApps(model) { assistants = true }
            Group("HEALTH CONNECT") { Connections(model, false) }
        }
    }
}

@Composable
private fun Preferences(model: TrainingModel) {
    val unit by remember(model) { model.units }.collectAsStateWithLifecycle(initialValue = null)
    val motion by remember(model) { model.motion }.collectAsStateWithLifecycle(initialValue = null)
    val metrics by produceState<BodyMetrics?>(null) { value = model.measurements() }
    Group("UNITS") {
        val selected = unit ?: WeightUnit.KILOGRAMS
        val height = metrics?.heightCm?.let { HeightUnits.format(it, selected.measurementSystem) }
        val weight = metrics?.currentWeightKg?.let { WeightUnits.format(it, selected) }
        val imperial = selected == WeightUnit.POUNDS
        Setting("Height", height ?: if (imperial) "Feet & inches" else "Centimetres") {
            model.setUnit(if (imperial) WeightUnit.KILOGRAMS else WeightUnit.POUNDS)
        }
        Setting("Weight", weight ?: selected.displayName) {
            model.setUnit(if (unit == WeightUnit.POUNDS) WeightUnit.KILOGRAMS else WeightUnit.POUNDS)
        }
        Text("Height and weight switch together. Measurements come from setup.", color = muted)
    }
    Group("DISPLAY") {
        Toggle("Reduce motion", motion?.inApp == true) { model.reduceMotion(it) }
    }
    Group("TRACKING") {
        Text("Exercise sessions only", color = ink)
        Text("Sync runs when you return to the app or tap Sync now. No GPS or background tracking.", color = muted)
    }
}

@Composable
internal fun Group(
    label: String,
    content: @Composable () -> Unit,
) {
    Spacer(Modifier.height(22.dp))
    Text(label, color = muted, fontSize = 12.sp, letterSpacing = 1.sp)
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth().background(Color(0xFF080B12), RoundedCornerShape(14.dp)).padding(14.dp)) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
            content()
        }
    }
}

@Composable
internal fun Setting(
    title: String,
    value: String,
    icon: ImageVector? = null,
    action: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = action).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                it,
                contentDescription = null,
                modifier =
                    Modifier.padding(end = 12.dp)
                        .background(Color(0xFF202944), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                tint = blue,
            )
        }
        Text(title, Modifier.weight(1f), color = ink)
        Text("$value   ›", color = if (value == "No data" || value == "Off") muted else blue)
    }
    HorizontalDivider(color = Color(0xFF202432))
}

@Composable
internal fun Toggle(
    title: String,
    enabled: Boolean,
    change: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = ink)
        Switch(checked = enabled, onCheckedChange = change)
    }
}

@Composable
private fun ConnectedApps(
    model: TrainingModel,
    assistants: () -> Unit,
) {
    val providers = listOf("JEFIT", "Samsung Health", "Fitbit", "Strava")
    Group("CONNECTED APPS") {
        val sync = if (model.linked) "Sync on" else "Off"
        Setting("Health Connect", sync, Icons.Filled.Favorite) { model.openHealthSettings() }
        (providers + model.sources.keys).distinct().forEach { name ->
            val count = model.sources[name]?.let { "$it shared" } ?: "No data"
            val icon =
                when (name) {
                    "JEFIT" -> Icons.Filled.FitnessCenter
                    "Strava" -> Icons.Filled.Terrain
                    else -> Icons.Filled.DirectionsRun
                }
            Setting(name, count, icon) { model.openHealthSettings() }
        }
        Setting("Watch app", "Manage", Icons.Filled.Watch) { model.openHealthSettings() }
        Setting("AI assistants", "Copy & open", Icons.Filled.AutoAwesome, assistants)
    }
    Text("Workout apps use Health Connect. Counts show sessions read at last sync.", color = muted)
}
