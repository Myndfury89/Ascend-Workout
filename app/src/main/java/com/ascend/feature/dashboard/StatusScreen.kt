package com.ascend.feature.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.R
import com.ascend.core.common.CommunityAccess
import com.ascend.core.common.CommunityFeatures
import com.ascend.core.common.PrivacyPolicy
import com.ascend.core.designsystem.component.DeviceStorageNotice
import com.ascend.core.designsystem.motion.MotionSpec
import com.ascend.core.designsystem.sigil.SigilState
import com.ascend.core.designsystem.sigil.StatusClassVariant
import com.ascend.core.designsystem.sigil.classAccent
import com.ascend.core.designsystem.sigil.classKey
import com.ascend.core.designsystem.theme.StatusPalette
import com.ascend.feature.dashboard.prototype.AttributeMeters
import com.ascend.feature.dashboard.prototype.BreakthroughBurst
import com.ascend.feature.dashboard.prototype.BurstMode
import com.ascend.feature.dashboard.prototype.EdgeLitStatusPanel
import com.ascend.feature.dashboard.prototype.EntranceMode
import com.ascend.feature.dashboard.prototype.EventOverlayChip
import com.ascend.feature.dashboard.prototype.IdentityBlock
import com.ascend.feature.dashboard.prototype.ProficiencyBlock
import com.ascend.feature.dashboard.prototype.ProgressionBars
import com.ascend.feature.dashboard.prototype.StatusAtmosphere
import com.ascend.feature.dashboard.prototype.StatusFog
import com.ascend.feature.dashboard.prototype.StatusOverlayKind
import com.ascend.feature.dashboard.prototype.StatusParticleField
import com.ascend.feature.dashboard.prototype.StatusPrototypeData
import com.ascend.feature.dashboard.prototype.StatusPrototypeMotion
import com.ascend.feature.dashboard.prototype.sigilDescription
import com.ascend.feature.dashboard.sigil.ClassSigil
import com.ascend.feature.dashboard.sigil.SigilBeat
import com.ascend.feature.dashboard.sigil.SigilHostLayers
import com.ascend.feature.dashboard.sigil.SigilReadouts

private const val ATTRIBUTE_COUNT = 5

/**
 * The production Status screen: the approved ornate composition — a dominant edge-lit panel over a
 * dark holographic field, framed by an outer energy border, with the centred class sigil behind the
 * identity — driven by **real** progression data. Domain facts (level / rank / XP / attributes /
 * class) come from [StatusMotionViewModel]; the entrance and event beats replay the persisted
 * ProgressionEventQueue drained on real quest/workout completions, exactly once. Reduced motion
 * collapses every tween and stops all ambient animation.
 */
@Suppress("FunctionNaming", "LongMethod")
@Composable
fun StatusScreen(
    onViewBuild: () -> Unit = {},
    onYourAscended: () -> Unit = {},
    onAccount: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: StatusMotionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val domain = state.domain

    if (state.phase == StatusPhase.LOADING || domain == null) {
        Box(modifier.fillMaxSize().background(StatusPalette.groundDeep), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val data =
        StatusComposition.map(
            hunterName = state.hunterName,
            domain = domain,
            classInfo = state.classInfo,
            batch = state.pendingBatch,
            reducedMotion = state.reducedMotion,
        )
    val reduced = state.reducedMotion
    val motionSpec = MotionSpec(reducedMotion = reduced)
    val context = LocalContext.current
    // Adopted refined direction: warm Berserker (handoff hue ~25); Monk/Mage unchanged.
    val accent = classAccent(data.variant, warm = true)

    val motion = remember { StatusPrototypeMotion(ATTRIBUTE_COUNT) }

    // Entrance: fast, low-ceremony everyday open. Replays when the ViewModel bumps entranceKey.
    LaunchedEffect(state.entranceKey, domain.level, domain.rank) {
        motion.play(data, motionSpec, EntranceMode.EVERYDAY_OPEN)
    }
    // A real earning batch drained from the queue: play its beat (cinematic for a major unlock),
    // then mark it consumed so it never replays.
    LaunchedEffect(state.pendingBatch) {
        val batch = state.pendingBatch
        if (batch.isNotEmpty()) {
            val mode = if (data.majorUnlock) EntranceMode.MAJOR_EVENT else EntranceMode.EVERYDAY_OPEN
            motion.play(data, motionSpec, mode)
            viewModel.onBatchPlayed(batch.map { it.id })
        }
    }

    // Ambient motion — off entirely under reduced motion.
    val ambient = !reduced
    val infinite = rememberInfiniteTransition(label = "ambient")
    val rotation by infinite.animateFloat(
        0f,
        if (ambient) 360f else 0f,
        infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "rot",
    )
    val scan by infinite.animateFloat(
        0f,
        if (ambient) 1f else 0f,
        infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "scan",
    )
    val sweep by infinite.animateFloat(
        0f,
        if (ambient) 1f else 0.5f,
        infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )

    Box(modifier.fillMaxSize()) {
        StatusAtmosphere(sweep = sweep)
        StatusFog(running = ambient)
        StatusParticleField(running = ambient)

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusFramedPanel(data, motion, accent, rotation, scan, ambient)
            Spacer(Modifier.height(20.dp))
            StatusControls(
                reducedMotion = state.inAppReducedMotion,
                onReplay = viewModel::replayEntrance,
                onReducedMotionChange = viewModel::setReducedMotion,
            )
            Spacer(Modifier.height(12.dp))
            StatusUtilityActions(
                communityEnabled = CommunityFeatures.isEnabled,
                onViewBuild = onViewBuild,
                onYourAscended = onYourAscended,
                onAccount = onAccount,
            )
            Spacer(Modifier.height(10.dp))
            PrivacyPolicyLink(onClick = { context.startActivity(PrivacyPolicy.viewIntent()) })
            Spacer(Modifier.height(20.dp))
            // Persistent on-device storage notice below the core Status content, so existing users
            // (who never see onboarding again) can still discover where their data lives.
            DeviceStorageNotice(
                containerColor = Color(0xFF10151F).copy(alpha = 0.85f),
                borderColor = StatusPalette.label,
                textColor = StatusPalette.infoLine,
            )
            Spacer(Modifier.height(28.dp))
        }

        // The Daily Quest completion window — a non-modal floating overlay driven by the SAME drained
        // batch (data.questComplete), assembled by the motion layer. It neither blocks input nor the
        // queue (markConsumed already ran after the plan); the optional dismiss only hides it locally
        // and changes no rewards or queue state. Reset per batch so a new completion shows again.
        val questSummary = data.questComplete
        var questDismissed by remember(state.pendingBatch) { mutableStateOf(false) }
        val questReveal = if (questSummary == null || questDismissed) 0f else motion.questWindowReveal.value
        val questHudVisible = questSummary != null && questReveal > 0.001f
        if (questSummary != null && questHudVisible) {
            Box(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                QuestCompleteHud(
                    summary = questSummary,
                    accent = accent,
                    reveal = questReveal,
                    pulse = if (reduced) 1f else motion.questWindowPulse.value,
                    onDismiss = { questDismissed = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        StatusCinematicOverlay(
            data = data,
            batchKey = state.pendingBatch,
            hidden = questHudVisible,
        )
    }
}

/**
 * Structure A: a single dominant edge-lit panel whose own edge-lighting *is* the outer energy frame
 * (no separate wrapping shell). The frame energy/pulse/rotation ride the panel's perimeter.
 */
@Composable
private fun StatusFramedPanel(
    data: StatusPrototypeData,
    motion: StatusPrototypeMotion,
    accent: Color,
    rotation: Float,
    scan: Float,
    ambient: Boolean,
) {
    Box(Modifier.fillMaxWidth()) {
        EdgeLitStatusPanel(
            accent = accent,
            materialize = motion.panelMaterialize.value,
            scan = scan,
            modifier = Modifier.fillMaxWidth(),
            selfFraming = true,
            frameEnergy = motion.frameEnergy.value,
            framePulse = motion.eventFlash.value,
            frameRotation = rotation,
            frameMotion = ambient,
        ) {
            StatusPanelContent(data, accent, motion, ambient)
        }
        // Reduced-motion recognition cue: a brief flat accent flash across the panel so a Reward event
        // (e.g. a personal record) is never silent when all kinetic motion is collapsed.
        if (motion.recognitionCue.value > 0.001f) {
            Box(Modifier.matchParentSize().background(accent.copy(alpha = motion.recognitionCue.value * 0.16f)))
        }
        // The Quest Complete window carries the quest identity itself, so the small overlay chip is
        // suppressed for a quest-only batch (a quest that also levels/ranks up still shows that chip).
        if (data.overlay.kind != StatusOverlayKind.QUEST_COMPLETE) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp)) {
                EventOverlayChip(data.overlay, accent, motion.overlayReveal.value, motion.eventFlash.value)
            }
        }
    }
}

/** The Status screen's XP rings, medallions and entrance/event beat for [ClassSigil]. */
private fun statusSigilLayers(
    data: StatusPrototypeData,
    motion: StatusPrototypeMotion,
): SigilHostLayers {
    val hasClass = data.variant != StatusClassVariant.NEUTRAL
    val classFraction = if (hasClass) data.classXpFraction else null
    return SigilHostLayers(
        readouts =
            SigilReadouts(
                playerRing = data.playerXpFraction,
                classRing = classFraction,
                playerRingTrim = motion.xpFill.value,
                classRingTrim = motion.classXpFill.value,
                activeMedallion = data.activeMedallionIndex,
                medallionPulse = motion.attrPulse.map { it.value },
                showProficiency = data.showProficiencyMedallion,
                proficiencyPulse = motion.proficiencyPulse.value,
            ),
        beat =
            SigilBeat(
                assembly = motion.sigilAssembly.value,
                glow = motion.eventFlash.value,
                wave = motion.wave.value,
            ),
        semanticDescription = sigilDescription(data, data.playerXpFraction, classFraction, data.activeMedallionIndex),
    )
}

@Suppress("FunctionNaming") // Compose convention; signature changed so it left the detekt baseline.
@Composable
private fun StatusPanelContent(
    data: StatusPrototypeData,
    accent: Color,
    motion: StatusPrototypeMotion,
    ambient: Boolean,
) {
    val hasClass = data.variant != StatusClassVariant.NEUTRAL
    // A rank seal forged by a major unlock (not an attribute beat) is the LevelUp state; otherwise
    // the seal idles. The entrance/event choreography stays in StatusPrototypeMotion and rides in as
    // the beat; the XP rings and medallions are the tracked-data readouts.
    val sigilState =
        if (data.majorUnlock && data.overlay.emphasizedAttribute == null) SigilState.LevelUp else SigilState.Idle

    Box(Modifier.fillMaxWidth().clipToBounds()) {
        // The ornate seal sits BEHIND the readable content at low opacity — atmospheric.
        // Production ClassSigil: class-distinct geometry, only the ceremonial middle rotates, and
        // reduced motion (read from the app-root LocalMotionSpec) stops every loop and settles to the end frame.
        ClassSigil(
            classKey = data.variant.classKey(),
            state = sigilState,
            rank = data.rankTier,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.98f)
                    .aspectRatio(1f)
                    .offset(y = (-28).dp),
            host = statusSigilLayers(data, motion),
        )
        // Level-up breakthrough burst — radiates from the sigil centre during a major-unlock flash and
        // settles as the flash recedes. Skipped under reduced motion (the value lock is the cue).
        if (data.majorUnlock && ambient && motion.eventFlash.value > 0.01f) {
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth(0.98f).aspectRatio(1f).offset(y = (-28).dp),
                contentAlignment = Alignment.Center,
            ) {
                BreakthroughBurst(
                    accent = accent,
                    pulse = motion.eventFlash.value,
                    mode = BurstMode.PRE_AUTHORED,
                    modifier = Modifier.fillMaxWidth(0.55f).aspectRatio(1f).graphicsLayer { alpha = motion.eventFlash.value },
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            IdentityBlock(data, accent, motion.levelReveal.value)
            Spacer(Modifier.height(20.dp))
            ProgressionBars(data, accent, motion.xpFill.value, motion.classXpFill.value, motion.secondaryXpFill.value)
            Spacer(Modifier.height(22.dp))
            AttributeMeters(
                data,
                reveals = motion.attrReveal.map { it.value },
                values = motion.attrValue.map { it.value },
                pulses = motion.attrPulse.map { it.value },
            )
            if (hasClass) {
                Spacer(Modifier.height(6.dp))
                ProficiencyBlock(data, accent, motion.proficiencyReveal.value, motion.proficiencyPulse.value)
            }
        }
    }
}

/**
 * Production Status controls — presentation only. Progression is earned from real quest and workout
 * completions (which enqueue the animated events), so there is nothing to "simulate": the controls
 * just re-run the entrance and toggle reduced motion.
 */
@Composable
private fun StatusControls(
    reducedMotion: Boolean,
    onReplay: () -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
) {
    Surface(
        color = Color(0xFF10151F).copy(alpha = 0.85f),
        shape = androidx.compose.material3.MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("STATUS", color = StatusPalette.label, fontSize = 11.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onReplay, modifier = Modifier.fillMaxWidth()) { Text("Replay entrance") }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = reducedMotion, onCheckedChange = onReducedMotionChange)
                Text("  Reduced motion", color = StatusPalette.infoLine)
            }
        }
    }
}

/**
 * Status chrome actions below the framed panel. "View your build" is part of the core loop.
 * "Your Ascended" opens the production Ascended surface (figure + class sheet) in release, with no
 * debug launcher. "Account" is the only in-app path into Community (sign-in, friends, share settings)
 * and is omitted when [communityEnabled] is false.
 */
@Suppress("FunctionNaming")
@Composable
internal fun StatusUtilityActions(
    communityEnabled: Boolean,
    onViewBuild: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
    onYourAscended: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedButton(onClick = onViewBuild, modifier = Modifier.fillMaxWidth()) {
            Text("View your build")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onYourAscended, modifier = Modifier.fillMaxWidth()) {
            Text("Your Ascended")
        }
        if (CommunityAccess.accountEntryVisible(communityEnabled)) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onAccount, modifier = Modifier.fillMaxWidth()) {
                Text("Account")
            }
        }
    }
}

/**
 * Always-visible privacy policy entry. Status is the persistent hub existing users return to, and
 * the app has no separate settings/about screen.
 */
@Suppress("FunctionNaming")
@Composable
internal fun PrivacyPolicyLink(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Text(stringResource(R.string.privacy_policy))
    }
}
