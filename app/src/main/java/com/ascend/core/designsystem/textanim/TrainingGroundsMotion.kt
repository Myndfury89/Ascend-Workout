@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "LongParameterList", "MaxLineLength")

package com.ascend.core.designsystem.textanim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.motion.AscendEasing
import com.ascend.core.designsystem.motion.AscendMotionTokens
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.CharcoalOutline
import com.ascend.core.designsystem.theme.TextMuted
import com.ascend.core.designsystem.theme.TextPrimary
import kotlin.math.sin

const val TRAINING_GROUNDS_ENTRANCE_MS = 1580

/**
 * Training Grounds header reveal from the approved grunge preview.
 */
@Composable
fun TrainingGroundsHeader(
    modifier: Modifier = Modifier,
    eyebrow: String = "ASCEND",
    title: String = "Training Grounds",
    tagline: String = "Every effort contributes to your ascension.",
    play: Boolean = true,
) {
    val spec = LocalMotionSpec.current
    val clock = remember { Animatable(if (!play) TRAINING_GROUNDS_ENTRANCE_MS.toFloat() else 0f) }
    LaunchedEffect(spec.reducedMotion, play) {
        if (!play) {
            clock.snapTo(TRAINING_GROUNDS_ENTRANCE_MS.toFloat())
        } else if (spec.reducedMotion) {
            clock.snapTo(0f)
            clock.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            clock.snapTo(0f)
            clock.animateTo(TRAINING_GROUNDS_ENTRANCE_MS.toFloat(), tween(TRAINING_GROUNDS_ENTRANCE_MS, easing = LinearEasing))
        }
    }
    val reduced = spec.reducedMotion
    val fade = if (reduced) clock.value else 1f
    val t = if (reduced || !play) TRAINING_GROUNDS_ENTRANCE_MS.toFloat() else clock.value
    Column(modifier.fillMaxWidth().graphicsLayer { alpha = fade }) {
        Text(
            text = eyebrow,
            color = Aqua,
            fontSize = 11.sp,
            letterSpacing = if (reduced) 2.4.sp else (4.4f - 2.0f * stage(t, 0f, 260f)).sp,
            modifier =
                Modifier.graphicsLayer {
                    alpha = if (reduced) 1f else stage(t, 0f, 260f)
                },
        )
        Spacer(Modifier.height(4.dp))
        RequiemCharacterTitle(
            text = title,
            elapsedMs = t,
            reducedMotion = reduced || !play,
        )
        TitleUnderline(
            progress = if (reduced) 1f else stage(t, 200f, 640f),
            sweep = if (reduced) 1f else stage(t, 200f, 960f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tagline,
            color = TextMuted,
            fontSize = 14.sp,
            modifier =
                Modifier.graphicsLayer {
                    val p = if (reduced) 1f else stage(t, 440f, 700f)
                    alpha = p
                    translationY = (1f - p) * 6f
                },
        )
    }
}

@Composable
fun TrainingGroundsSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    countLabel: String? = null,
    play: Boolean = true,
) {
    val spec = LocalMotionSpec.current
    val t = remember { Animatable(if (!play) 1f else 0f) }
    LaunchedEffect(spec.reducedMotion, play, title) {
        if (!play) {
            t.snapTo(1f)
        } else if (spec.reducedMotion) {
            t.snapTo(0f)
            t.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            t.snapTo(0f)
            t.animateTo(1f, tween(AscendMotionTokens.DELIBERATE, easing = AscendEasing.settle))
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = t.value }
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            color = TextPrimary,
            fontSize = 12.sp,
            letterSpacing = (3.4f - 1.5f * t.value).sp,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(CharcoalOutline)
                .graphicsLayer { scaleX = t.value },
        )
        if (countLabel != null) {
            Spacer(Modifier.width(8.dp))
            Text(countLabel, color = TextMuted, fontSize = 11.sp)
        }
    }
}

/** Placement/fade helper for library rows. Callers keep stable keys (exercise id). */
fun trainingGroundsRowAlpha(
    index: Int,
    progress: Float,
    reducedMotion: Boolean,
): Float {
    if (reducedMotion) return progress.coerceIn(0f, 1f)
    val start = (index.coerceAtMost(8) * 0.06f)
    return ((progress - start) / 0.28f).coerceIn(0f, 1f)
}

@Composable
private fun TitleUnderline(
    progress: Float,
    sweep: Float,
) {
    Box(
        Modifier
            .padding(top = 4.dp)
            .fillMaxWidth()
            .height(8.dp)
            .drawBehind {
                val y = size.height / 2f
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Aqua, Aqua.copy(alpha = 0f))),
                    start = Offset(0f, y),
                    end = Offset(size.width * progress, y),
                    strokeWidth = 2.dp.toPx(),
                )
                val sweepX = size.width * sweep
                val glow = sin(Math.PI * sweep).toFloat().coerceAtLeast(0f)
                drawLine(
                    color = Aqua.copy(alpha = 0.55f * glow),
                    start = Offset((sweepX - 32.dp.toPx()).coerceAtLeast(0f), y),
                    end = Offset((sweepX + 32.dp.toPx()).coerceAtMost(size.width), y),
                    strokeWidth = 6.dp.toPx(),
                )
            },
    )
}
