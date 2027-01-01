@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.core.designsystem.textanim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.CharcoalOutline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Approved geometric crest: outer ring, clockwise aqua trace, inscribed star, core.
 * Decorative only.
 */
@Composable
fun CelebrationCrest(
    trace: Float,
    star: Float,
    core: Float,
    glow: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier
            .size(92.dp)
            .clearAndSetSemantics { },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = size.minDimension * 0.46f
        val traceR = size.minDimension * 0.40f
        drawCircle(CharcoalOutline, radius = outer, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
        if (glow > 0f) {
            drawCircle(
                color = Aqua.copy(alpha = 0.45f * glow),
                radius = size.minDimension * 0.38f,
                center = Offset(cx, cy),
            )
        }
        drawArc(
            color = Aqua,
            startAngle = -90f,
            sweepAngle = 360f * trace.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(cx - traceR, cy - traceR),
            size = androidx.compose.ui.geometry.Size(traceR * 2f, traceR * 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )
        if (star > 0f) {
            val starScale = 0.9f + 0.1f * star
            scale(starScale, pivot = Offset(cx, cy)) {
                drawPath(
                    path = inscribedStar(cx, cy, size.minDimension * 0.30f),
                    color = Color(0xFF7FE9FF).copy(alpha = star),
                    style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
                )
            }
        }
        if (core > 0f) {
            drawCircle(Aqua.copy(alpha = core), radius = size.minDimension * 0.04f, center = Offset(cx, cy))
        }
    }
}

private fun inscribedStar(
    cx: Float,
    cy: Float,
    radius: Float,
): Path {
    val path = Path()
    val points = 8
    for (i in 0 until points) {
        val angle = -PI / 2.0 + i * PI / 4.0
        val r = if (i % 2 == 0) radius else radius * 0.42f
        val x = cx + cos(angle).toFloat() * r
        val y = cy + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
