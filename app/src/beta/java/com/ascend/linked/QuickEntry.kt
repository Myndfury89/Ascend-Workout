@file:Suppress("FunctionNaming")

package com.ascend.linked

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.sigil.OrnateSigil
import com.ascend.core.designsystem.sigil.OrnateSigilAnimation
import com.ascend.core.designsystem.sigil.OrnateSigilState
import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.designsystem.sigil.StatusClassVariant
import com.ascend.core.model.onboarding.AgeRange
import com.ascend.feature.onboarding.OnboardingViewModel
import com.ascend.feature.onboarding.SAFETY_NOTE
import com.ascend.feature.onboarding.SingleChoice
import com.ascend.feature.onboarding.ageLabel

@Composable
internal fun QuickEntry(model: OnboardingViewModel) {
    var history by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val training = hiltViewModel<TrainingModel>()
    val background = Brush.verticalGradient(listOf(Color(0xFF242E46), Color(0xFF0B101E), Color(0xFF050810)))
    BackHandler(history != null) { history = null }
    Column(
        Modifier.fillMaxSize().background(background).systemBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (history == null) {
            Welcome({ history = it }, { model.next() })
        } else {
            Basics(model, training, history == true) { history = null }
        }
    }
}

@Composable
private fun ColumnScope.Welcome(
    choose: (Boolean) -> Unit,
    detailed: () -> Unit,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("STONEBORNE", color = ink, fontSize = 17.sp, letterSpacing = 5.sp)
        val seal = OrnateSigilState(RankTier.entries.first(), StatusClassVariant.NEUTRAL, 0f, null, -1, false)
        OrnateSigil(
            state = seal,
            animation = OrnateSigilAnimation(1f, 0f, 1f, 1f, 0f, List(seal.medallionCount) { 0f }, 0f),
            semanticDescription = "Unbound seal",
            modifier = Modifier.size(208.dp),
            frameMotion = false,
            internalGlow = true,
        )
        Text("Your training reveals your class", color = ink, fontSize = 28.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text(
            "Recover XP and discover your class from recent workouts, or begin Unbound. Your class evolves as you train.",
            color = muted,
            textAlign = TextAlign.Center,
        )
    }
    Button(onClick = { choose(true) }, modifier = Modifier.fillMaxWidth()) { Text("Use past workouts") }
    OutlinedButton(onClick = { choose(false) }, modifier = Modifier.fillMaxWidth()) { Text("Start fresh") }
    TextButton(onClick = detailed) { Text("Personalize my training plan", color = blue) }
}

@Composable
private fun ColumnScope.Basics(
    model: OnboardingViewModel,
    training: TrainingModel,
    past: Boolean,
    back: () -> Unit,
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val draft = state.draft
    val context = LocalContext.current
    val ready = draft.ageRange != null && draft.safetyAcknowledged && !state.ageIneligible
    var problem by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    val request =
        rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { grants ->
            if (permission in grants) {
                training.connect(true, true)
                model.startQuickly()
            } else {
                busy = false
                problem = "Access is off. You can connect later in Settings."
            }
        }
    TextButton(onClick = back, enabled = !busy, modifier = Modifier.align(Alignment.Start)) {
        Text("‹  Back", color = blue)
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text("02   /   02", color = blue, letterSpacing = 2.sp)
        Text("Before you begin", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Age range", color = ink)
        SingleChoice(AgeRange.entries.toList(), draft.ageRange, ::ageLabel, model::selectAgeRange)
        Spacer(Modifier.height(18.dp))
        Text(SAFETY_NOTE, color = muted)
        Toggle("I understand", draft.safetyAcknowledged) { value ->
            model.updateDraft { it.copy(safetyAcknowledged = value) }
        }
        Text(
            if (past) {
                "Health Connect will ask to read exercise sessions. We use up to 28 days from apps like JEFIT " +
                    "and Samsung Health. Workouts stay on this phone. No shared sessions? You’ll start Unbound."
            } else {
                "Log a workout today. Your class appears tomorrow. Connect a workout app anytime in Settings."
            },
            color = muted,
        )
        if (problem.isNotEmpty()) Text(problem, color = blue)
    }
    val fresh = {
        busy = true
        training.disconnect()
        model.startQuickly()
    }
    if (past) {
        Button(
            enabled = ready && !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                    busy = true
                    request.launch(setOf(permission))
                } else {
                    problem = "Health Connect is unavailable. Start fresh and connect later in Settings."
                }
            },
        ) { Text("Continue to Health Connect") }
        TextButton(onClick = fresh, enabled = ready && !busy) { Text("Start fresh instead") }
    } else {
        Button(onClick = fresh, enabled = ready && !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Enter Stoneborne")
        }
    }
}
