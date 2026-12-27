@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "LongParameterList")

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.component.PrimaryActionButton
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.AttributeAccent
import com.ascend.core.designsystem.theme.CharcoalOutline
import com.ascend.core.designsystem.theme.CharcoalSurface
import com.ascend.core.designsystem.theme.StatusPalette
import com.ascend.core.designsystem.theme.TextMuted
import com.ascend.core.designsystem.theme.TextPrimary
import com.ascend.core.model.AttributeType
import kotlin.math.roundToInt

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
)

fun RewardCelebrationModel.remainingXp(): Long = (xpToNextLevel - xpIntoLevel).coerceAtLeast(0L)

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
    val spec = LocalMotionSpec.current
    val timeline = remember { Animatable(if (spec.reducedMotion) 1f else 0f) }
    LaunchedEffect(model, spec.reducedMotion) {
        if (spec.reducedMotion) {
            timeline.snapTo(0f)
            timeline.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            timeline.snapTo(0f)
            timeline.animateTo(1f, tween(3390, easing = LinearEasing))
        }
    }
    val p = timeline.value
    val xpShown = if (spec.reducedMotion) model.xp else (model.xp * ((p - 0.30f) / 0.22f).coerceIn(0f, 1f)).roundToInt()
    Box(
        modifier
            .fillMaxSize()
            .background(StatusPalette.groundDeep)
            .safeDrawingPadding()
            .clickable(onClick = {
                // Tap skips the cinematic; Continue still performs the real dismiss.
            }),
    ) {
        BackgroundCharacters()
        if (spec.reducedMotion && p < 1f) {
            Box(Modifier.fillMaxSize().background(Aqua.copy(alpha = 0.10f * (1f - p))))
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                Spacer(Modifier.height(12.dp))
                RequiemDisplayTitle(
                    text = model.title,
                    textAlign = TextAlign.Center,
                    maxFontSize = 32.sp,
                    letterSpacingEm = 0.08f,
                    grungeSeed = 126,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    model.subtitle,
                    color = TextMuted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "+$xpShown XP",
                    color = Aqua,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("EXPERIENCE", color = TextMuted, fontSize = 12.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(14.dp))
                model.gains.filter { it.amount > 0L }.forEach { gain ->
                    GainRow(gain)
                    Spacer(Modifier.height(6.dp))
                }
                LevelCard(model)
                if (model.leveledUp) {
                    Spacer(Modifier.height(8.dp))
                    Text("LEVEL UP", color = Aqua, fontSize = 13.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.height(16.dp))
            }
            TextButton(onClick = onContinue, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Skip", color = Aqua)
            }
            PrimaryActionButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GainRow(gain: CelebrationAttributeGain) {
    val accent = AttributeAccent[gain.attribute.displayName] ?: Aqua
    Row(
        Modifier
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
private fun LevelCard(model: RewardCelebrationModel) {
    val fraction =
        if (model.xpToNextLevel <= 0L) {
            1f
        } else {
            (model.xpIntoLevel.toFloat() / model.xpToNextLevel.toFloat()).coerceIn(0f, 1f)
        }
    Column(
        Modifier
            .fillMaxWidth()
            .background(CharcoalSurface.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
            .border(1.dp, CharcoalOutline, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text("Level ${model.level}", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Text(
            "${model.xpIntoLevel} / ${model.xpToNextLevel} XP",
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Color(0xFF1B2130), RoundedCornerShape(5.dp))
                .drawBehind {
                    drawRoundRect(
                        color = Aqua,
                        size = size.copy(width = size.width * fraction),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${model.remainingXp()} XP until your next level",
            color = TextMuted,
            fontSize = 13.sp,
        )
    }
}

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
