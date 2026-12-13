@file:Suppress("FunctionNaming")

package com.ascend.linked

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ascend.core.domain.classes.ClassCatalog
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime

internal val linkedTraining = true
internal val active = compositionLocalOf<TrainingModel?> { null }
private const val NOTICE =
    "Stoneborne reads exercise sessions shared with Health Connect. Type, time, duration and source stay on this " +
        "phone for class assignment, workout history and progress. No routes, heart rate or health writes. " +
        "Stop sync here and revoke access in Health Connect. Clearing Beta storage deletes all local beta data."

class ExercisePrivacy : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = NOTICE })
    }
}

@Composable
internal fun trainingName(default: String): String = active.current?.identity ?: default

@Composable
internal fun TrainingHost(content: @Composable () -> Unit) {
    val model = hiltViewModel<TrainingModel>()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, model) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.refresh(false)
                val now = ZonedDateTime.now()
                val tomorrow = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, tomorrow).toMillis().coerceAtLeast(1))
            }
        }
    }
    CompositionLocalProvider(active provides model) { content() }
}

@Composable
internal fun LinkedTraining(setup: Boolean = false) {
    val model = active.current ?: hiltViewModel<TrainingModel>()
    var open by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(model.identity ?: "Unbound")
            Text("Your class adapts as your training changes. Each training day counts once.")
            if (model.identity == null) {
                Text("Use past workouts now or start fresh. Your first class appears after your first training day.")
            }
            if (setup) {
                Connections(model, true)
            } else {
                Button(onClick = { open = true }) { Text("Settings · Connected apps") }
                Text(if (model.linked) model.message else "Sync off · Add extra exercises in Workouts")
            }
        }
    }
    if (open) Settings(model) { open = false }
}

@Composable
internal fun Connections(
    model: TrainingModel,
    setup: Boolean,
) {
    val context = LocalContext.current
    var past by rememberSaveable { mutableStateOf(false) }
    val request =
        rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { grants ->
            if (permission in grants) {
                model.connect(past, setup)
            } else {
                model.message = "No access granted. You can still log workouts."
            }
        }
    val connect: (Boolean) -> Unit = {
        past = it
        request.launch(setOf(permission))
    }
    Text("Connect JEFIT, Samsung Health, Fitbit or a watch through its companion app.")
    Text("Enable sharing of Exercise in that app’s Health Connect settings. Only shared sessions can appear.")
    Text(NOTICE)
    if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
        if (!setup) {
            Toggle("Sync workouts", model.linked) { on ->
                if (on) connect(false) else model.disconnect()
            }
        }
        if (model.linked) {
            Text(if (model.history) "Past 28 days + new workouts" else "New workouts only")
            Button(onClick = { model.refresh(setup) }) { Text(if (setup) "Check workouts" else "Sync now") }
            if (!model.history) {
                TextButton(onClick = { model.connect(true, setup) }) { Text("Include past 28 days") }
            }
        } else {
            Button(onClick = { connect(true) }) { Text("Connect and use past 28 days") }
            if (setup) {
                TextButton(onClick = { connect(false) }) { Text("Connect for new workouts only") }
            }
        }
        TextButton(onClick = {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
            runCatching { context.startActivity(intent) }
                .onFailure { model.message = "Open Health Connect in Settings." }
        }) { Text("Manage data and access") }
    } else {
        Text("Health Connect unavailable. Install or update it on a supported phone, or log manually.")
        TextButton(onClick = {
            val uri = Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                .onFailure { model.message = "Search Google Play for Health Connect." }
        }) { Text("Find Health Connect") }
    }
    if (setup) {
        TextButton(onClick = model::disconnect) { Text("Start fresh · manual only") }
    }
    Text(model.message)
}

@Composable
internal fun trainingTitle(default: String): String {
    val path = active.current?.identity ?: return default
    return ClassCatalog.byId(path.lowercase())?.classTitle ?: default
}

@Composable
internal fun profileName(default: String): String {
    val model = active.current ?: return default
    val profile by model.profile.collectAsStateWithLifecycle(initialValue = null)
    return profile?.displayName ?: default
}
