@file:Suppress("FunctionNaming", "MagicNumber", "MaxLineLength", "LongMethod")

package com.ascend.feature.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.neon.NeonBracketLabel
import com.ascend.core.designsystem.neon.NeonGlassPanel
import com.ascend.core.designsystem.neon.NeonSoft
import com.ascend.core.designsystem.neon.NeonViolet
import com.ascend.core.designsystem.neon.RuneBand
import com.ascend.core.designsystem.textanim.RequiemDisplayTitle
import com.ascend.core.model.onboarding.OnboardingStep
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonSoft)
        }
        return
    }
    if (state.ageIneligible) {
        AgeIneligibleScreen()
        return
    }

    when (state.currentStep) {
        OnboardingStep.WELCOME ->
            WelcomeScreen(
                reducedMotion = state.reducedMotion,
                onReducedMotionChange = viewModel::setReducedMotion,
                onBegin = { viewModel.next() },
            )
        OnboardingStep.COMPLETION -> OriginClosingScreen(state, onBegin = viewModel::complete)
        else -> StepScaffold(state, viewModel)
    }
}

@Composable
private fun StepScaffold(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel,
) {
    val step = state.currentStep
    OnboardingScaffold(
        title = titleFor(step),
        subtitle = subtitleFor(step),
        progressIndex = state.progressIndex,
        progressTotal = state.progressTotal,
        onBack = { viewModel.back() },
        onNext = { viewModel.next() },
        nextLabel = if (step == OnboardingStep.ABILITY_SNAPSHOT) "Record my origin" else "Next",
        onSkip = null,
        validationError = state.validationError,
    ) {
        val draft = state.draft
        when (step) {
            OnboardingStep.BASIC_PROFILE -> {
                NeonBracketLabel("Profile")
                BasicProfileStep(draft, viewModel::updateDraft, viewModel::selectAgeRange)
                PhysiologyLimitationsStep(draft, viewModel::updateDraft)
            }
            OnboardingStep.TRAINING_BACKGROUND -> TrainingHistoryStep(draft, state.importAvailable, viewModel::updateDraft)
            OnboardingStep.ABILITY_SNAPSHOT -> {
                NeonBracketLabel("Benchmarks")
                BenchmarkStep(draft, viewModel::updateDraft)
            }
            else -> Unit
        }
    }
}

/**
 * How the user begins. The choice drives navigation only — it is stored as [OnboardingDraft.entryPath]
 * and never recorded as a training frequency, because picking a path says nothing about how often the
 * user trains. Import is listed only when [importAvailable]; when it is not, the step honestly directs
 * to manual entry rather than offering an import action that cannot run.
 */
@Composable
internal fun TrainingHistoryStep(
    draft: OnboardingDraft,
    importAvailable: Boolean,
    onDraft: ((OnboardingDraft) -> OnboardingDraft) -> Unit,
) {
    NeonBracketLabel("History")
    val options =
        buildList {
            if (importAvailable) add(OnboardingEntryPath.IMPORT)
            add(OnboardingEntryPath.MANUAL)
            add(OnboardingEntryPath.START_FRESH)
        }
    if (!importAvailable) {
        OnboardingHint(
            "Training-history import isn't available in this build. Enter your current abilities or start fresh instead.",
        )
    }
    SingleChoice(
        options = options,
        selected = draft.entryPath,
        label = ::entryPathLabel,
    ) { choice ->
        onDraft { it.copy(entryPath = choice) }
    }
    if (draft.entryPath == OnboardingEntryPath.MANUAL) {
        AbilitySnapshotStep(draft, onDraft)
    }
}

private fun entryPathLabel(path: OnboardingEntryPath): String =
    when (path) {
        OnboardingEntryPath.IMPORT -> "Import my training history"
        OnboardingEntryPath.MANUAL -> "Enter my current abilities"
        OnboardingEntryPath.START_FRESH -> "I'm just starting"
    }

@Composable
private fun BenchmarkStep(
    draft: OnboardingDraft,
    onDraft: ((OnboardingDraft) -> OnboardingDraft) -> Unit,
) {
    val rows =
        listOf(
            "Strength" to draft.ability.comfortablePushUps?.let { "$it comfortable push-ups" },
            "Muscular endurance" to draft.ability.comfortableSquats?.let { "$it comfortable squats" },
            "Stamina" to draft.ability.longestRecentCardioMinutes?.let { "$it min cardio" },
            "Endurance" to draft.ability.averageDailySteps?.let { "$it steps" },
            "Mobility" to null,
            "Combat conditioning" to null,
        )
    rows.forEach { (name, value) ->
        NeonGlassPanel(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(name, color = NeonSoft, modifier = Modifier.weight(1f))
                Text(value ?: "Unassessed", color = OnboardingPalette.textPrimary)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    AbilitySnapshotStep(draft, onDraft)
}

@Composable
internal fun OriginClosingScreen(
    state: OnboardingUiState,
    onBegin: () -> Unit,
) {
    val spec = LocalMotionSpec.current
    var reveal by remember { mutableFloatStateOf(if (spec.reducedMotion) 0f else 0f) }
    LaunchedEffect(spec.reducedMotion) {
        reveal = 0f
        val steps = if (spec.reducedMotion) 1 else 8
        repeat(steps) {
            delay(if (spec.reducedMotion) AscendVerb.REDUCED_MS.toLong() else 450L)
            reveal = (it + 1) / steps.toFloat()
        }
        reveal = 1f
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NeonGlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                NeonBracketLabel("System")
                RuneBand()
                Spacer(Modifier.height(8.dp))
                RequiemDisplayTitle(
                    text = "YOUR ORIGIN HAS BEEN RECORDED.",
                    textAlign = TextAlign.Center,
                    maxFontSize = 28.sp,
                )
                if (reveal > 0.35f) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Your current strength is merely the beginning.",
                        color = OnboardingPalette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (reveal > 0.55f) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Every trial will be measured against the Ascended you were yesterday.",
                        color = OnboardingPalette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (reveal > 0.75f) {
                    Spacer(Modifier.height(12.dp))
                    NeonGlassPanel(modifier = Modifier.fillMaxWidth(), accent = NeonViolet) {
                        val bench = state.draft.ability.comfortablePushUps
                        Text(
                            if (bench != null) "Origin · $bench comfortable push-ups" else "Origin · unassessed",
                            color = NeonViolet,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onBegin,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = OnboardingPalette.ground),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("BEGIN YOUR ASCENSION", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun WelcomeScreen(
    reducedMotion: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    onBegin: () -> Unit,
) {
    CenteredMessage(
        title = "Your Ascension Begins",
        body = "A short assessment records your origin. No character is shown until you enter Ascend.",
    ) {
        Button(
            onClick = onBegin,
            colors = ButtonDefaults.buttonColors(containerColor = OnboardingPalette.accent, contentColor = OnboardingPalette.ground),
        ) { Text("Begin Assessment", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.toggleable(value = reducedMotion, role = Role.Switch, onValueChange = onReducedMotionChange),
        ) {
            Switch(checked = reducedMotion, onCheckedChange = null)
            Text("  Reduced motion", color = OnboardingPalette.textMuted, fontSize = 14.sp)
        }
    }
}

@Composable
fun AgeIneligibleScreen() {
    CenteredMessage(
        title = "Not available yet",
        body = "Ascend isn't available for your age group right now. Nothing has been saved. We hope to welcome you in the future.",
    )
}

private fun titleFor(step: OnboardingStep): String =
    when (step) {
        OnboardingStep.BASIC_PROFILE -> "Physical profile"
        OnboardingStep.TRAINING_BACKGROUND -> "Training history"
        OnboardingStep.ABILITY_SNAPSHOT -> "Personal benchmarks"
        else -> ""
    }

private fun subtitleFor(step: OnboardingStep): String? =
    when (step) {
        OnboardingStep.BASIC_PROFILE -> "Age and physiological sex are separate. BMI is calculated from height and weight."
        OnboardingStep.ABILITY_SNAPSHOT -> "Unknown measures stay unassessed. No maximum-effort test is required."
        else -> null
    }
