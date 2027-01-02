@file:Suppress("FunctionNaming", "LongParameterList", "MagicNumber", "LongMethod", "TooManyFunctions")

package com.ascend.feature.workouts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.realm.RealmDefinition
import com.ascend.core.designsystem.textanim.RequiemDisplayTitle
import com.ascend.core.designsystem.theme.StatusPalette
import com.ascend.core.domain.dungeon.AdaptiveBoss
import com.ascend.core.domain.dungeon.BossBandAssignment
import com.ascend.core.domain.dungeon.BossChallengeKind
import com.ascend.core.domain.dungeon.BossProgress
import com.ascend.core.domain.dungeon.BossRewardState
import com.ascend.core.domain.dungeon.BossTrial
import com.ascend.core.domain.dungeon.WeaknessCategory
import kotlin.math.sin

internal const val BOSS_STARTER_TITLE = "Starter trial"
internal const val BOSS_STARTER_GOAL =
    "Complete one workout to begin. There is no deadline, and rest is never penalized."
internal const val BOSS_PAUSE_ACTION = "Pause trial"
internal const val BOSS_RESUME_ACTION = "Resume trial"
internal const val BOSS_PAUSED_COPY =
    "This trial is paused. Progress is kept, and rest is never penalized."
internal const val BOSS_ABANDON_ACTION = "Abandon / restart"
internal const val BOSS_ABANDON_TITLE = "Abandon this trial?"
internal const val BOSS_ABANDON_BODY =
    "The current boss trial will reset so you can start again. " +
        "Your workouts and XP stay as they are. Rest is never penalized."
internal const val BOSS_ABANDON_CONFIRM = "Abandon and restart"
internal const val BOSS_ABANDON_KEEP = "Keep going"

private val GlassScrim = Color(0xC20A121C)
private val PanelDeep = Color(0xF20C1016)
private val PanelLift = Color(0xF2282E36)
private val PanelSheen = Color.White.copy(alpha = 0.045f)
private val WarmEdge = Color(0xFFE08A3C)
private val HotEdge = Color(0xFFFF5A32)
private val CardInk = Color.White
private val SecondaryInk = Color.White.copy(alpha = 0.80f)
private val ActionFill = Color(0xFF7A2418)
private val CardShape = RoundedCornerShape(18.dp)
private val StatsShape = RoundedCornerShape(14.dp)
private val PanelShape = RoundedCornerShape(12.dp)

@Composable
internal fun PersonalBattle(
    state: WorkoutsUiState,
    @Suppress("UNUSED_PARAMETER") realm: RealmDefinition,
    lowPerformance: Boolean = false,
    onBattleVisible: (Boolean) -> Unit = {},
) {
    if (state.player.isEmpty()) {
        LaunchedEffect(Unit) { onBattleVisible(false) }
        return
    }
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(BossTrialStore.prefsName(state.player), 0)
    val store = remember(prefs, state.player) { BossTrialStore(prefs, state.player) }
    val rewards = remember(prefs) { BossRewardStore(prefs) }
    var index by remember(store) { mutableStateOf(store.currentBossIndex()) }
    var active by remember(store) { mutableStateOf(store.readTrial()) }
    var rewardState by remember(rewards) { mutableStateOf(rewards.state()) }
    var confirmingAbandon by remember { mutableStateOf(false) }
    val name = AdaptiveBoss.names.getOrNull(index)
    val recommendedLevel = if (index in AdaptiveBoss.names.indices) BossBandAssignment.recommendedLevel(index) else 0
    val firstTime = state.workouts.none { it.isCompleted && it.sets.isNotEmpty() }
    LaunchedEffect(name) { onBattleVisible(name != null) }
    LaunchedEffect(state.workouts, active, state.player) {
        BossTrialCredit.apply(context, state.player, state.workouts)
        active = store.readTrial()
        rewardState = rewards.state()
    }

    if (name == null) return

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .border(1.dp, WarmEdge.copy(alpha = 0.55f), CardShape),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .then(
                    if (bossBlurSupported() && !lowPerformance) {
                        Modifier.blur(10.dp)
                    } else {
                        Modifier
                    },
                )
                .background(GlassScrim),
        )
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.08f),
                        topLeft = Offset(1.5f, 1.5f),
                        size = Size(size.width - 3f, size.height - 3f),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 1.2f),
                    )
                    drawCornerBrackets()
                },
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            ActiveBossCard(
                index = index,
                name = name,
                recommendedLevel = recommendedLevel,
                state = state,
                firstTime = firstTime,
                active = active,
                lowPerformance = lowPerformance,
                variant = store.currentVariant(),
                rewardState = rewardState,
                onStart = { value ->
                    store.save(value)
                    active = value
                },
                onVictory = {
                    store.recordVictory()
                    index = store.currentBossIndex()
                    active = null
                },
                onPause = {
                    store.setPaused(true, System.currentTimeMillis())
                    active = store.readTrial()
                },
                onResume = {
                    store.setPaused(false, System.currentTimeMillis())
                    active = store.readTrial()
                },
                onAbandon = { confirmingAbandon = true },
            )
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
    lowPerformance: Boolean,
    variant: BossChallengeKind,
    rewardState: BossRewardState,
    onStart: (BossTrial) -> Unit,
    onVictory: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAbandon: () -> Unit,
) {
    val now = System.currentTimeMillis()
    val trial =
        (
            active ?: remember(state.workouts, firstTime, variant) {
                if (firstTime) AdaptiveBoss.starter(now) else AdaptiveBoss.offer(state.workouts, now, kind = variant)
            }
        ).copy(bossIndex = index)
    val score =
        AdaptiveBoss.score(trial, state.workouts, System.currentTimeMillis(), state.classId, rewardState)
    val copy = bossChallengeCopy(trial = trial, bossIndex = index)
    var flashWhite by remember(score.recap) { mutableStateOf(false) }
    var beat by remember(score.recap) {
        mutableStateOf(if (score.recap == null) CombatBeat.SETTLED else CombatBeat.ANNOUNCEMENT)
    }
    Box(Modifier.fillMaxWidth()) {
        Column {
            BossDisplayText(BOSS_BATTLE_HEADER, maxFontSize = 22.sp, pulse = 1f, strong = true)
            Spacer(Modifier.height(6.dp))
            BossHeroStage(
                index = index,
                name = name,
                playerLevel = state.level,
                copy = copy,
                lowPerformance = lowPerformance,
                weaknessEffect = score.recap?.weaknessEffect,
                flashWhite = flashWhite,
            )
            Spacer(Modifier.height(8.dp))
            BossStatsPanel(
                name = name,
                recommendedLevel = recommendedLevel,
                firstTime = firstTime,
                active = active,
                trial = trial,
                score = score,
                lowPerformance = lowPerformance,
                rewardState = rewardState,
                feedbackSettled = beat == CombatBeat.SETTLED,
                onStart = onStart,
                onVictory = onVictory,
                onPause = onPause,
                onResume = onResume,
                onAbandon = onAbandon,
            )
        }
        score.recap?.let { recap ->
            CombatFeedbackOverlay(
                recap = recap,
                pulse = 1f,
                onFlash = { flashWhite = it },
                onBeat = { beat = it },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun BossHeroStage(
    index: Int,
    name: String,
    playerLevel: Int,
    copy: BossChallengeCopy,
    lowPerformance: Boolean,
    weaknessEffect: WeaknessCategory? = null,
    flashWhite: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale
    val spec = LocalMotionSpec.current
    val drift = rememberPanelDrift(!spec.reducedMotion && !lowPerformance)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = maxWidth < 320.dp || fontScale >= 1.3f
        if (stack) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BossPortrait(
                    index = index,
                    bossName = name,
                    lowPerformance = lowPerformance,
                    overlay = BossPortraitOverlay(weaknessEffect, flashWhite),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BossInfoPanel(BOSS_PANEL_TO_DEFEAT, copy.toDefeat, Modifier.weight(1f), drift)
                    BossInfoPanel(BOSS_PANEL_CHALLENGE, copy.challengeType, Modifier.weight(1f), -drift)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BossInfoPanel(BOSS_PANEL_LEVEL, playerLevel.toString(), Modifier.weight(1f), -drift)
                    BossInfoPanel(BOSS_PANEL_TYPE, BOSS_TYPE_LABEL, Modifier.weight(1f), drift)
                }
            }
        } else {
            Box(Modifier.fillMaxWidth()) {
                BossPortrait(
                    index = index,
                    bossName = name,
                    lowPerformance = lowPerformance,
                    overlay = BossPortraitOverlay(weaknessEffect, flashWhite),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
                )
                BossInfoPanel(
                    BOSS_PANEL_TO_DEFEAT,
                    copy.toDefeat,
                    Modifier.align(Alignment.TopStart).widthIn(max = 118.dp),
                    drift,
                )
                BossInfoPanel(
                    BOSS_PANEL_CHALLENGE,
                    copy.challengeType,
                    Modifier.align(Alignment.TopEnd).widthIn(max = 118.dp),
                    -drift,
                )
                BossInfoPanel(
                    BOSS_PANEL_LEVEL,
                    playerLevel.toString(),
                    Modifier.align(Alignment.BottomStart).widthIn(max = 110.dp),
                    -drift,
                )
                BossInfoPanel(
                    BOSS_PANEL_TYPE,
                    BOSS_TYPE_LABEL,
                    Modifier.align(Alignment.BottomEnd).widthIn(max = 110.dp),
                    drift,
                )
            }
        }
    }
}

@Composable
private fun rememberPanelDrift(animate: Boolean): Dp {
    val transition = rememberInfiniteTransition(label = "bossPanelDrift")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "bossPanelDriftValue",
    )
    if (!animate) return 0.dp
    return (sin(t * Math.PI * 2).toFloat() * 3f).dp
}

@Composable
private fun BossInfoPanel(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    drift: Dp = 0.dp,
) {
    Column(
        modifier =
            modifier
                .offset(y = drift)
                .clip(PanelShape)
                .drawBehind { drawGrayPanelFill(12.dp.toPx()) }
                .border(1.dp, WarmEdge.copy(alpha = 0.85f), PanelShape)
                .drawBehind {
                    drawRoundRect(
                        color = HotEdge.copy(alpha = 0.28f),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 6.dp.toPx()),
                    )
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        BossDisplayText(label, maxFontSize = 12.sp, pulse = 1f, strong = false)
        BossBodyText(value, style = MaterialTheme.typography.bodySmall, pulse = 1f)
    }
}

@Composable
private fun BossStatsPanel(
    name: String,
    recommendedLevel: Int,
    firstTime: Boolean,
    active: BossTrial?,
    trial: BossTrial,
    score: BossProgress,
    lowPerformance: Boolean,
    rewardState: BossRewardState,
    feedbackSettled: Boolean,
    onStart: (BossTrial) -> Unit,
    onVictory: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAbandon: () -> Unit,
) {
    val spec = LocalMotionSpec.current
    val animate = !spec.reducedMotion && !lowPerformance
    val pulse =
        if (animate) {
            val transition = rememberInfiniteTransition(label = "bossStatsGlow")
            val t by transition.animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
                label = "bossStatsPulse",
            )
            0.78f + 0.22f * ((sin(t * Math.PI * 2).toFloat() + 1f) / 2f)
        } else {
            1f
        }
    val remaining = AdaptiveBoss.HP - score.damage
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(StatsShape)
                .drawBehind { drawGrayPanelFill(14.dp.toPx()) }
                .drawBehind {
                    val glow = HotEdge.copy(alpha = 0.22f * pulse)
                    drawRoundRect(
                        color = glow,
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 10.dp.toPx()),
                    )
                    drawRoundRect(
                        color = WarmEdge.copy(alpha = 0.95f * pulse),
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 1.6f),
                    )
                    drawRoundRect(
                        color = HotEdge.copy(alpha = 0.7f * pulse),
                        topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                        size = Size(size.width - 12.dp.toPx(), size.height - 12.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1f),
                    )
                }
                .padding(14.dp),
    ) {
        BossDisplayText(name, maxFontSize = 28.sp, pulse = pulse, strong = true)
        Spacer(Modifier.height(8.dp))
        BossBodyText(
            "$remaining/${AdaptiveBoss.HP} HP",
            style = MaterialTheme.typography.titleMedium,
            pulse = pulse,
            strong = true,
        )
        Spacer(Modifier.height(4.dp))
        BossHpBar(fraction = remaining / AdaptiveBoss.HP.toFloat(), pulse = pulse)
        Spacer(Modifier.height(8.dp))
        BossBodyText(
            "Recommended from level $recommendedLevel. Guidance only.",
            style = MaterialTheme.typography.bodySmall,
            pulse = pulse,
            secondary = true,
        )
        if (trial.bossIndex in rewardState.recordMarks) {
            Spacer(Modifier.height(4.dp))
            BossBodyText(BOSS_RECORD_MARK, style = MaterialTheme.typography.bodySmall, pulse = pulse)
        }
        Spacer(Modifier.height(8.dp))
        BossGoalCopy(firstTime = firstTime, active = active, trial = trial, pulse = pulse)
        Spacer(Modifier.height(8.dp))
        BossTrialActions(
            name = name,
            firstTime = firstTime,
            trial = trial,
            active = active,
            score = score,
            pulse = pulse,
            rewardState = rewardState,
            feedbackSettled = feedbackSettled,
            onStart = onStart,
            onVictory = onVictory,
            onPause = onPause,
            onResume = onResume,
            onAbandon = onAbandon,
        )
    }
}

@Composable
private fun BossHpBar(
    fraction: Float,
    pulse: Float,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val radius = size.height / 2f
        drawRoundRect(
            color = Color(0xFF1A1010),
            cornerRadius = CornerRadius(radius, radius),
        )
        drawRoundRect(
            brush =
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFFFC27A).copy(alpha = pulse),
                        StatusPalette.ember.copy(alpha = pulse),
                        HotEdge.copy(alpha = pulse),
                    ),
                ),
            size = Size(size.width * clamped, size.height),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}

@Composable
private fun BossGoalCopy(
    firstTime: Boolean,
    active: BossTrial?,
    trial: BossTrial,
    pulse: Float,
) {
    if (firstTime) {
        BossDisplayText(BOSS_STARTER_TITLE, maxFontSize = 20.sp, pulse = pulse, strong = false)
        Spacer(Modifier.height(4.dp))
        BossBodyText(BOSS_STARTER_GOAL, style = MaterialTheme.typography.bodyMedium, pulse = pulse)
        if (active != null) {
            Spacer(Modifier.height(4.dp))
            BossBodyText(
                if (trial.suspended) {
                    BOSS_PAUSED_COPY
                } else {
                    "Complete one normal workout after starting. No deadline."
                },
                style = MaterialTheme.typography.bodyMedium,
                pulse = pulse,
            )
        }
    } else {
        BossBodyText(
            if (trial.suspended) {
                BOSS_PAUSED_COPY
            } else {
                "Complete one normal workout after starting. No deadline."
            },
            style = MaterialTheme.typography.bodyMedium,
            pulse = pulse,
        )
        trial.goal?.let {
            Spacer(Modifier.height(4.dp))
            BossBodyText(
                "A usual session is about ${formatUsual(it.baseline)} ${it.unit}. Substitutions are allowed.",
                style = MaterialTheme.typography.bodyMedium,
                pulse = pulse,
            )
        }
        if (active != null && !trial.suspended) {
            Spacer(Modifier.height(4.dp))
            BossBodyText(
                BOSS_PR_FLAVOR,
                style = MaterialTheme.typography.bodySmall,
                pulse = pulse,
                secondary = true,
            )
        }
    }
}

private fun formatUsual(value: Double): String {
    val rounded = (value * 100.0).toInt() / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}

@Composable
private fun BossTrialActions(
    name: String,
    firstTime: Boolean,
    trial: BossTrial,
    active: BossTrial?,
    score: BossProgress,
    pulse: Float,
    rewardState: BossRewardState,
    feedbackSettled: Boolean,
    onStart: (BossTrial) -> Unit,
    onVictory: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAbandon: () -> Unit,
) {
    val primary =
        ButtonDefaults.buttonColors(
            containerColor = ActionFill,
            contentColor = CardInk,
        )
    when {
        active == null -> {
            Button(
                onClick = { onStart(trial.copy(started = System.currentTimeMillis())) },
                colors = primary,
            ) {
                BossBodyText(
                    if (firstTime) "Start starter trial" else "Start trial",
                    style = MaterialTheme.typography.labelLarge,
                    pulse = pulse,
                )
            }
        }
        trial.suspended -> {
            Button(onClick = onResume, colors = primary) {
                BossBodyText(BOSS_RESUME_ACTION, style = MaterialTheme.typography.labelLarge, pulse = pulse)
            }
            TextButton(onClick = onAbandon) {
                BossBodyText(
                    BOSS_ABANDON_ACTION,
                    style = MaterialTheme.typography.labelLarge,
                    pulse = pulse,
                )
            }
        }
        score.damage == AdaptiveBoss.HP -> {
            BossBodyText("$name defeated", style = MaterialTheme.typography.bodyMedium, pulse = pulse)
            if (feedbackSettled) {
                if (trial.bossIndex in rewardState.recordMarks) {
                    Spacer(Modifier.height(4.dp))
                    BossBodyText(BOSS_RECORD_MARK, style = MaterialTheme.typography.bodyMedium, pulse = pulse)
                }
                Button(onClick = onVictory, colors = primary) {
                    BossBodyText("Record victory", style = MaterialTheme.typography.labelLarge, pulse = pulse)
                }
            }
        }
        else -> {
            TextButton(onClick = onPause) {
                BossBodyText(
                    BOSS_PAUSE_ACTION,
                    style = MaterialTheme.typography.labelLarge,
                    pulse = pulse,
                )
            }
            TextButton(onClick = onAbandon) {
                BossBodyText(
                    BOSS_ABANDON_ACTION,
                    style = MaterialTheme.typography.labelLarge,
                    pulse = pulse,
                )
            }
        }
    }
}

@Composable
internal fun BossDisplayText(
    text: String,
    maxFontSize: TextUnit,
    pulse: Float,
    strong: Boolean,
    brighter: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
) {
    val glowAlpha =
        if (brighter) {
            1f
        } else if (strong) {
            0.9f
        } else {
            0.45f
        }
    val glowBlur =
        if (brighter) {
            28f
        } else if (strong) {
            20f
        } else {
            11f
        }
    val glow =
        Shadow(
            color = HotEdge.copy(alpha = glowAlpha * pulse),
            offset = Offset.Zero,
            blurRadius = glowBlur,
        )
    Box(Modifier.fillMaxWidth()) {
        RequiemDisplayTitle(
            text = text,
            color =
                StatusPalette.ember.copy(
                    alpha =
                        (
                            if (brighter) {
                                0.95f
                            } else if (strong) {
                                0.78f
                            } else {
                                0.42f
                            }
                        ) * pulse,
                ),
            maxFontSize = maxFontSize,
            minFontSize = 10.sp,
            textAlign = textAlign,
            grungeEnabled = false,
            shadow = glow,
            announceAsHeading = false,
            modifier =
                Modifier.then(
                    if (bossBlurSupported()) {
                        Modifier.blur(
                            if (brighter) {
                                12.dp
                            } else if (strong) {
                                8.dp
                            } else {
                                4.dp
                            },
                        )
                    } else {
                        Modifier
                    },
                ),
        )
        RequiemDisplayTitle(
            text = text,
            color = CardInk,
            maxFontSize = maxFontSize,
            minFontSize = 10.sp,
            textAlign = textAlign,
            shadow =
                glow.copy(
                    blurRadius =
                        if (brighter) {
                            20f
                        } else if (strong) {
                            14f
                        } else {
                            8f
                        },
                ),
        )
    }
}

@Composable
internal fun BossBodyText(
    text: String,
    style: TextStyle,
    pulse: Float,
    secondary: Boolean = false,
    strong: Boolean = false,
) {
    Text(
        text = text,
        style =
            style.copy(
                color = if (secondary) SecondaryInk else CardInk,
                shadow =
                    Shadow(
                        color = StatusPalette.ember.copy(alpha = (if (strong) 0.9f else 0.42f) * pulse),
                        offset = Offset.Zero,
                        blurRadius = if (strong) 16f else 7f,
                    ),
            ),
    )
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

private fun DrawScope.drawGrayPanelFill(corner: Float) {
    drawRoundRect(
        brush =
            Brush.linearGradient(
                colors = listOf(PanelDeep, PanelLift),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        cornerRadius = CornerRadius(corner, corner),
    )
    val step = 18.dp.toPx()
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(
            color = PanelSheen,
            start = Offset(x, size.height),
            end = Offset(x + size.height, 0f),
            strokeWidth = 1.2f,
        )
        x += step
    }
}

private fun DrawScope.drawCornerBrackets() {
    val arm = 16.dp.toPx()
    val inset = 8.dp.toPx()
    val bracket = WarmEdge.copy(alpha = 0.9f)
    val right = size.width - inset
    val bottom = size.height - inset
    drawLine(bracket, Offset(inset, inset), Offset(inset + arm, inset), strokeWidth = 2f)
    drawLine(bracket, Offset(inset, inset), Offset(inset, inset + arm), strokeWidth = 2f)
    drawLine(bracket, Offset(right, inset), Offset(right - arm, inset), strokeWidth = 2f)
    drawLine(bracket, Offset(right, inset), Offset(right, inset + arm), strokeWidth = 2f)
    drawLine(bracket, Offset(inset, bottom), Offset(inset + arm, bottom), strokeWidth = 2f)
    drawLine(bracket, Offset(inset, bottom), Offset(inset, bottom - arm), strokeWidth = 2f)
    drawLine(bracket, Offset(right, bottom), Offset(right - arm, bottom), strokeWidth = 2f)
    drawLine(bracket, Offset(right, bottom), Offset(right, bottom - arm), strokeWidth = 2f)
}
