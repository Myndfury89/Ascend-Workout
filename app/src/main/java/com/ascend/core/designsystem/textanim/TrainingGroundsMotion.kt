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

/**
 * Training Grounds header reveal from the approved grunge preview. Ready for the
 * Training Grounds screen; this module does not own that screen's navigation.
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
    val t = remember { Animatable(if (spec.reducedMotion || !play) 1f else 0f) }
    LaunchedEffect(spec.reducedMotion, play) {
        if (spec.reducedMotion || !play) {
            t.snapTo(1f)
        } else {
            t.snapTo(0f)
            t.animateTo(1f, tween(1580, easing = LinearEasing))
        }
    }
    val p = t.value
    Column(modifier.fillMaxWidth()) {
        Text(
            text = eyebrow,
            color = Aqua,
            fontSize = 11.sp,
            letterSpacing = (4.4f - 2.0f * p).sp,
            modifier =
                Modifier.graphicsLayer {
                    alpha = ((p - 0f) / 0.16f).coerceIn(0f, 1f)
                },
        )
        Spacer(Modifier.height(4.dp))
        RequiemDisplayTitle(
            text = title,
            maxFontSize = 34.sp,
            modifier =
                Modifier.graphicsLayer {
                    alpha = ((p - 0.04f) / 0.55f).coerceIn(0f, 1f)
                    translationY = (1f - ((p - 0.04f) / 0.55f).coerceIn(0f, 1f)) * 12f
                },
        )
        TitleUnderline(progress = ((p - 0.12f) / 0.28f).coerceIn(0f, 1f), sweep = p)
        Spacer(Modifier.height(6.dp))
        Text(
            text = tagline,
            color = TextMuted,
            fontSize = 14.sp,
            modifier =
                Modifier.graphicsLayer {
                    alpha = ((p - 0.28f) / 0.16f).coerceIn(0f, 1f)
                    translationY = (1f - ((p - 0.28f) / 0.16f).coerceIn(0f, 1f)) * 6f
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
    val t = remember { Animatable(if (spec.reducedMotion || !play) 1f else 0f) }
    LaunchedEffect(spec.reducedMotion, play, title) {
        if (spec.reducedMotion || !play) {
            t.snapTo(1f)
        } else {
            t.animateTo(
                1f,
                tween(spec.duration(AscendMotionTokens.STANDARD).coerceAtLeast(AscendVerb.REDUCED_MS), easing = AscendEasing.settle),
            )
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
