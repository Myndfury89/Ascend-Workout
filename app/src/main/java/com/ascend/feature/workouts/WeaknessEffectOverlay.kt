@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.domain.dungeon.WeaknessCategory
import kotlin.math.cos
import kotlin.math.sin

private val EffectInk = Color(0xFFFFE0A0)
private val EffectHot = Color(0xFFFF6A3D)

/** Compose-only weakness effect over the silhouette. No raster art. */
@Composable
internal fun WeaknessEffectOverlay(
    category: WeaknessCategory?,
    lowPerformance: Boolean,
    flashWhite: Boolean,
    modifier: Modifier = Modifier,
) {
    if (category == null && !flashWhite) return
    val spec = LocalMotionSpec.current
    val animate = !spec.reducedMotion && !lowPerformance
    val t = rememberEffectPhase(animate)
    Canvas(modifier.fillMaxSize()) {
        if (flashWhite) {
            drawRect(Color.White.copy(alpha = 0.55f))
        }
        if (category != null) {
            drawWeaknessEffect(category, t, subtle = lowPerformance || spec.reducedMotion)
        }
    }
}

@Composable
private fun rememberEffectPhase(animate: Boolean): Float {
    val transition = rememberInfiniteTransition(label = "weaknessEffect")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "weaknessEffectPhase",
    )
    return if (animate) t else 0.35f
}

private fun DrawScope.drawWeaknessEffect(
    category: WeaknessCategory,
    t: Float,
    subtle: Boolean,
) {
    val alpha = if (subtle) 0.72f else 0.9f
    when (category) {
        WeaknessCategory.POWER -> drawArmorBreak(t, alpha, subtle)
        WeaknessCategory.ENDURANCE -> drawGuardBreak(t, alpha)
        WeaknessCategory.VELOCITY -> drawSwiftStrikes(alpha)
        WeaknessCategory.PRECISION -> drawTrueStrike(alpha)
        WeaknessCategory.RESILIENCE -> drawUnyielding(t, alpha)
        WeaknessCategory.DISCIPLINE -> drawMomentum(t, alpha)
        WeaknessCategory.EVOLUTION -> drawEvolutionAura(t, alpha)
    }
}

private fun DrawScope.drawArmorBreak(
    t: Float,
    alpha: Float,
    subtle: Boolean,
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawLine(EffectInk.copy(alpha = alpha), Offset(cx - 40f, cy - 50f), Offset(cx + 10f, cy + 20f), 3f)
    drawLine(EffectHot.copy(alpha = alpha), Offset(cx + 8f, cy - 30f), Offset(cx - 18f, cy + 36f), 2.4f)
    if (!subtle) {
        val drift = t * 18f
        drawCircle(EffectInk.copy(alpha = alpha * 0.7f), 3.5f, Offset(cx + 28f, cy + 10f + drift))
        drawCircle(EffectHot.copy(alpha = alpha * 0.6f), 2.5f, Offset(cx - 32f, cy + 24f + drift))
    }
}

private fun DrawScope.drawGuardBreak(
    t: Float,
    alpha: Float,
) {
    val radius = size.minDimension * (0.22f + 0.18f * t)
    val center = Offset(size.width / 2f, size.height / 2f)
    drawCircle(
        color = EffectInk.copy(alpha = alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 5f),
    )
    drawCircle(
        color = EffectHot.copy(alpha = alpha * 0.8f),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = 3f),
    )
}

private fun DrawScope.drawSwiftStrikes(alpha: Float) {
    drawLine(
        EffectInk.copy(alpha = alpha),
        Offset(size.width * 0.28f, size.height * 0.30f),
        Offset(size.width * 0.72f, size.height * 0.68f),
        3.2f,
        StrokeCap.Round,
    )
    drawLine(
        EffectHot.copy(alpha = alpha),
        Offset(size.width * 0.34f, size.height * 0.26f),
        Offset(size.width * 0.78f, size.height * 0.62f),
        2.2f,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawTrueStrike(alpha: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawLine(EffectInk.copy(alpha = alpha), Offset(cx, cy - 54f), Offset(cx, cy + 54f), 3f, StrokeCap.Round)
    drawCircle(EffectHot.copy(alpha = alpha), 8f, Offset(cx, cy), style = Stroke(width = 2.4f))
}

private fun DrawScope.drawUnyielding(
    t: Float,
    alpha: Float,
) {
    val radius = size.minDimension * (0.22f + 0.04f * t)
    drawCircle(
        color = EffectInk.copy(alpha = alpha * 0.8f),
        radius = radius,
        center = Offset(size.width / 2f, size.height / 2f),
        style = Stroke(width = 4f),
    )
}

private fun DrawScope.drawMomentum(
    t: Float,
    alpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    repeat(3) { index ->
        val radius = size.minDimension * (0.14f + index * 0.07f + t * 0.02f)
        drawCircle(
            color = EffectInk.copy(alpha = alpha * (1f - index * 0.2f)),
            radius = radius,
            center = center,
            style = Stroke(width = 2.2f),
        )
    }
}

private fun DrawScope.drawEvolutionAura(
    t: Float,
    alpha: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension * (0.20f + 0.08f * t)
    drawCircle(EffectHot.copy(alpha = alpha * 0.35f), radius, center)
    repeat(6) { index ->
        val angle = index * 1.047f
        val dist = radius + 10f
        drawCircle(
            EffectInk.copy(alpha = alpha),
            3f,
            Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist),
        )
    }
}
