@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "LongParameterList", "CyclomaticComplexMethod", "MaxLineLength")

package com.ascend.core.designsystem.textanim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.component.FullDisplayDialogWindow
import com.ascend.core.designsystem.component.PrimaryActionButton
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.AttributeAccent
import com.ascend.core.designsystem.theme.CharcoalOutline
import com.ascend.core.designsystem.theme.CharcoalSurface
import com.ascend.core.designsystem.theme.TextMuted
import com.ascend.core.designsystem.theme.TextPrimary
import com.ascend.core.model.AttributeType
import com.ascend.core.model.RewardBreakdown
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

const val CELEBRATION_STANDARD_MS = 3390
const val CELEBRATION_LEVEL_UP_MS = 3820

data class CelebrationAttributeGain(
    val attribute: AttributeType,
    val amount: Long,
)

data class RewardCelebrationModel(
    val title: String,
    val subtitle: String,
    val xp: Long,
    val gains: List<CelebrationAttributeGain>,
    val level: Int,
    val leveledUp: Boolean,
    val xpIntoLevel: Long,
    val xpToNextLevel: Long,
    val spokenSummary: String,
    val classAffinityBonusApplied: Boolean = false,
    val levelBefore: Int = level,
    val xpIntoLevelBefore: Long = if (leveledUp) 0L else (xpIntoLevel - xp).coerceAtLeast(0L),
    val xpToNextLevelBefore: Long = xpToNextLevel,
)

fun RewardCelebrationModel.remainingXp(): Long = (xpToNextLevel - xpIntoLevel).coerceAtLeast(0L)

fun RewardBreakdown.classAffinityBonusApplied(): Boolean = (primaryClass?.affinity ?: 0.0) > 0.0 || (secondaryClass?.affinity ?: 0.0) > 0.0

/**
 * Training Grounds / workout / quest completion celebration. All numbers come from
 * [model]; callers must pass live reward results, never preview example values.
 */
@Composable
fun RewardCelebration(
    model: RewardCelebrationModel,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = onContinue,
        properties =
            DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        FullDisplayDialogWindow()
        val atmosphere = androidx.hilt.navigation.compose.hiltViewModel<com.ascend.core.designsystem.realm.RealmAtmosphereViewModel>()
        val realmState by atmosphere.state.collectAsStateWithLifecycle()
        RewardCelebrationContent(
            model = model,
            onContinue = onContinue,
            modifier = modifier,
            realm = realmState.realm,
            showCharacter = realmState.showCharacter,
            classId = realmState.classId,
            sex = realmState.sex,
            lowPerformance = realmState.lowPerformance,
        )
    }
}

@Composable
internal fun RewardCelebrationContent(
    model: RewardCelebrationModel,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    realm: com.ascend.core.designsystem.realm.RealmDefinition = com.ascend.core.designsystem.realm.RealmCatalog.realmForLevel(1),
    showCharacter: Boolean = false,
    classId: String? = null,
    sex: com.ascend.core.model.onboarding.OptionalSex = com.ascend.core.model.onboarding.OptionalSex.NOT_SET,
    lowPerformance: Boolean = false,
) {
    val spec = LocalMotionSpec.current
    val durationMs = if (model.leveledUp) CELEBRATION_LEVEL_UP_MS else CELEBRATION_STANDARD_MS
    val clock = remember(model) { Animatable(0f) }
    var skipped by remember(model) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(model, spec.reducedMotion) {
        skipped = false
        clock.snapTo(0f)
        if (spec.reducedMotion) {
            clock.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            clock.animateTo(durationMs.toFloat(), tween(durationMs, easing = LinearEasing))
        }
    }
    val skipToEnd: () -> Unit = {
        skipped = true
        scope.launch { clock.snapTo(if (spec.reducedMotion) 1f else durationMs.toFloat()) }
    }
    val t = if (spec.reducedMotion) clock.value * durationMs else clock.value
    val fade = if (spec.reducedMotion) clock.value else 1f
    val settled = skipped || (!spec.reducedMotion && clock.value >= durationMs - 0.5f) || (spec.reducedMotion && clock.value >= 1f)
    val xpProgress = if (settled || spec.reducedMotion) 1f else stage(t, 1060f, 1820f)
    val xpShown = (model.xp * xpProgress).roundToInt()
    val crestTrace = if (settled || spec.reducedMotion) 1f else stage(t, 0f, 850f)
    val crestStar = if (settled || spec.reducedMotion) 1f else stage(t, 300f, 740f)
    val crestCore = if (settled || spec.reducedMotion) 1f else stage(t, 420f, 680f)
    val crestGlow = if (settled || spec.reducedMotion) 0.7f else stage(t, 200f, 1300f)
    val titleReveal = if (settled || spec.reducedMotion) 1f else stage(t, 380f, 820f)
    val subtitleReveal = if (settled || spec.reducedMotion) 1f else stage(t, 760f, 1020f)
    val xpBlock = if (settled || spec.reducedMotion) 1f else stage(t, 1000f, 1260f)
    val lockPulse =
        if (settled || spec.reducedMotion) {
            1f
        } else {
            val p = stage(t, 1820f, 2200f)
            1f + 0.06f * sin(Math.PI * p).toFloat()
        }
    val levelReveal = if (settled || spec.reducedMotion) 1f else stage(t, 2240f, 2500f)
    val continueReveal =
        if (settled || spec.reducedMotion) {
            1f
        } else {
            stage(
                t,
                if (model.leveledUp) 3460f else 3030f,
                if (model.leveledUp) 3720f else 3290f,
            )
        }
    val affinityReveal =
        if (settled || spec.reducedMotion) {
            1f
        } else {
            stage(
                t,
                if (model.leveledUp) 3360f else 2930f,
                if (model.leveledUp) 3620f else 3190f,
            )
        }

    Box(
        modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .clickable(onClick = skipToEnd),
    ) {
        com.ascend.core.designsystem.realm.RealmEnvironment(
            realm = realm,
            lowPerformance = lowPerformance,
            levelUpTint = if (model.leveledUp) Color(0xFFA98BFF) else null,
        )
        if (showCharacter) {
            com.ascend.core.designsystem.realm.AscendedPortrait(classId = classId, sex = sex)
        }
        if (spec.reducedMotion && clock.value < 1f) {
            val cue = sin(Math.PI * clock.value).toFloat()
            Box(Modifier.fillMaxSize().background(Aqua.copy(alpha = 0.16f * cue)))
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .graphicsLayer { alpha = fade },
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .semantics {
                        liveRegion = LiveRegionMode.Assertive
                        contentDescription = model.spokenSummary
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                CelebrationCrest(trace = crestTrace, star = crestStar, core = crestCore, glow = crestGlow)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().graphicsLayer { alpha = titleReveal }) {
                    RequiemCharacterTitle(
                        text = model.title,
                        elapsedMs = if (settled || spec.reducedMotion) 10_000f else t,
                        startMs = 380,
                        charMs = 440,
                        staggerMs = 30,
                        maxFontSize = 32.sp,
                        letterSpacingEm = 0.14f,
                        reducedMotion = spec.reducedMotion || settled,
                        grungeSeed = 126,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    model.subtitle,
                    color = TextMuted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = subtitleReveal
                                translationY = (1f - subtitleReveal) * 6f
                            },
                )
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.graphicsLayer {
                        alpha = xpBlock
                        translationY = (1f - xpBlock) * 8f
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "+$xpShown XP",
                        color = Aqua,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier.fillMaxWidth().graphicsLayer {
                                scaleX = lockPulse
                                scaleY = lockPulse
                            },
                    )
                    Text("EXPERIENCE", color = TextMuted, fontSize = 12.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.height(14.dp))
                model.gains.filter { it.amount > 0L }.forEachIndexed { index, gain ->
                    val gainReveal =
                        if (settled || spec.reducedMotion) {
                            1f
                        } else {
                            stage(t, 1880f + index * 70f, 1880f + index * 70f + 380f)
                        }
                    GainRow(
                        gain = gain,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = gainReveal
                                translationX = (1f - gainReveal) * -14f
                            },
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Box(
                    Modifier.graphicsLayer {
                        alpha = levelReveal
                        translationY = (1f - levelReveal) * 8f
                    },
                ) {
                    LevelCard(model = model, t = t, settled = settled || spec.reducedMotion)
                }
                if (model.classAffinityBonusApplied) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Class affinity bonus applied",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = affinityReveal },
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            TextButton(
                onClick = skipToEnd,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(if (settled) "Ready" else "Skip", color = Color(0xFFE6EAF2))
            }
            PrimaryActionButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = continueReveal.coerceAtLeast(0.35f) },
            )
        }
    }
}

@Composable
private fun GainRow(
    gain: CelebrationAttributeGain,
    modifier: Modifier = Modifier,
) {
    val accent = AttributeAccent[gain.attribute.displayName] ?: Aqua
    Row(
        modifier
            .fillMaxWidth()
            .background(CharcoalSurface.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
            .border(1.dp, CharcoalOutline, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(gain.attribute.displayName, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("+${gain.amount}", color = accent, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LevelCard(
    model: RewardCelebrationModel,
    t: Float,
    settled: Boolean,
) {
    val shownLevel: Int
    val fraction: Float
    val intoShown: Long
    val needShown: Long
    val flash: Float
    if (settled) {
        shownLevel = model.level
        needShown = model.xpToNextLevel
        intoShown = model.xpIntoLevel
        fraction = barFraction(intoShown, needShown)
        flash = 0f
    } else if (!model.leveledUp) {
        shownLevel = model.level
        needShown = model.xpToNextLevel
        val p = stage(t, 2370f, 3130f)
        intoShown = lerpLong(model.xpIntoLevelBefore, model.xpIntoLevel, p)
        fraction = barFraction(intoShown, needShown)
        flash = 0f
    } else {
        val fillToFull = stage(t, 2370f, 2810f)
        val after = stage(t, 3120f, 3560f)
        flash = if (t in 2810f..3120f) sin(Math.PI * ((t - 2810f) / 310f).coerceIn(0f, 1f)).toFloat() else 0f
        if (t < 2990f) {
            shownLevel = model.levelBefore
            needShown = model.xpToNextLevelBefore
            intoShown = lerpLong(model.xpIntoLevelBefore, model.xpToNextLevelBefore, fillToFull)
            fraction = barFraction(intoShown, needShown)
        } else {
            shownLevel = model.level
            needShown = model.xpToNextLevel
            intoShown = lerpLong(0L, model.xpIntoLevel, after)
            fraction = barFraction(intoShown, needShown)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(CharcoalSurface.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
            .border(1.dp, CharcoalOutline, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .drawBehind {
                if (flash > 0f) {
                    drawRect(Color.White.copy(alpha = 0.18f * flash))
                }
            },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Level $shownLevel", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(
                "$intoShown / $needShown XP",
                color = TextMuted,
                fontSize = 13.sp,
            )
        }
        if (model.leveledUp && (settled || t >= 2810f)) {
            Text("LEVEL UP", color = Aqua, fontSize = 13.sp, letterSpacing = 2.sp)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Color(0xFF1B2130), RoundedCornerShape(5.dp))
                .drawBehind {
                    drawRoundRect(
                        color = if (flash > 0.2f) Color.White else Aqua,
                        size = size.copy(width = size.width * fraction),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                },
        )
        Spacer(Modifier.height(6.dp))
        val remain = (needShown - intoShown).coerceAtLeast(0L)
        Text(
            "$remain XP until your next level",
            color = TextMuted,
            fontSize = 13.sp,
        )
    }
}

internal fun stage(
    t: Float,
    start: Float,
    end: Float,
): Float {
    if (end <= start) return if (t >= end) 1f else 0f
    return ((t - start) / (end - start)).coerceIn(0f, 1f)
}

private fun barFraction(
    into: Long,
    need: Long,
): Float = if (need <= 0L) 1f else (into.toFloat() / need.toFloat()).coerceIn(0f, 1f)

private fun lerpLong(
    from: Long,
    to: Long,
    p: Float,
): Long = (from + ((to - from) * p)).roundToInt().toLong()

fun celebrationSummary(
    title: String,
    subtitle: String,
    xp: Long,
    gains: List<CelebrationAttributeGain>,
    level: Int,
    xpIntoLevel: Long,
    xpToNextLevel: Long,
): String {
    val gainText =
        gains.filter { it.amount > 0 }.joinToString { "${it.attribute.displayName} plus ${it.amount}" }
    val remain = (xpToNextLevel - xpIntoLevel).coerceAtLeast(0L)
    return buildString {
        append(title)
        append(". ")
        append(subtitle)
        append(". ")
        append(xp)
        append(" XP.")
        if (gainText.isNotBlank()) {
            append(" ")
            append(gainText)
            append(".")
        }
        append(" Level ")
        append(level)
        append(". ")
        append(xpIntoLevel)
        append(" of ")
        append(xpToNextLevel)
        append(" XP. ")
        append(remain)
        append(" XP until your next level.")
    }
}
