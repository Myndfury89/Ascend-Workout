@file:Suppress("FunctionNaming", "MagicNumber", "MaxLineLength")

package com.ascend.core.designsystem.neon

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.motion.LocalMotionSpec
import kotlin.math.sin

@Composable
fun RuneBand(
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val spec = LocalMotionSpec.current
    val animate = active && !spec.reducedMotion
    val phase =
        if (animate) {
            val transition = rememberInfiniteTransition(label = "runes")
            val value by transition.animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(5600, easing = LinearEasing), RepeatMode.Restart),
                label = "runePhase",
            )
            value
        } else {
            0.5f
        }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(22.dp)
            .clearAndSetSemantics { },
    ) {
        val y = size.height / 2f
        drawLine(NeonBlue.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        val glyphs = 7
        repeat(glyphs) { i ->
            val cx = size.width * (i + 1) / (glyphs + 1)
            val shimmer = if (animate) 0.45f + 0.55f * ((sin((phase + i * 0.14f) * Math.PI * 2).toFloat() + 1f) / 2f) else 0.8f
            drawPath(runePath(cx, y, 7.dp.toPx(), i), NeonSoft.copy(alpha = shimmer), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun runePath(
    cx: Float,
    cy: Float,
    r: Float,
    kind: Int,
): Path =
    Path().apply {
        when (kind % 4) {
            0 -> {
                moveTo(cx, cy - r)
                lineTo(cx, cy + r)
                moveTo(cx - r * 0.6f, cy)
                lineTo(cx + r * 0.6f, cy)
            }
            1 -> {
                moveTo(cx - r, cy + r * 0.4f)
                lineTo(cx, cy - r)
                lineTo(cx + r, cy + r * 0.4f)
            }
            2 -> {
                moveTo(cx - r * 0.7f, cy - r)
                lineTo(cx + r * 0.7f, cy + r)
                moveTo(cx + r * 0.7f, cy - r)
                lineTo(cx - r * 0.7f, cy + r)
            }
            else -> {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.7f, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.7f, cy)
                close()
            }
        }
    }
