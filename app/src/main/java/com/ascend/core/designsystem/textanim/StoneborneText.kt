@file:Suppress("FunctionNaming", "MagicNumber", "LongParameterList", "LongMethod", "CyclomaticComplexMethod")

package com.ascend.core.designsystem.textanim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.motion.AscendEasing
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.TextPrimary
import kotlin.math.sin

/**
 * Plays one Stoneborne effect on a live Requiem title. Reduced motion jumps to the
 * settled frame with a short fade. Intermediate decode/roll frames stay hidden from
 * TalkBack; the final string is announced once.
 */
@Composable
fun StoneborneText(
    text: String,
    effect: StoneborneEffect,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    play: Boolean = true,
    grungeEnabled: Boolean = true,
) {
    val spec = LocalMotionSpec.current
    val progress = remember(text, effect) { Animatable(if (!play) 1f else 0f) }
    LaunchedEffect(text, effect, spec.reducedMotion, play) {
        if (!play) {
            progress.snapTo(1f)
        } else if (spec.reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 900, easing = AscendEasing.settle))
        }
    }
    val p = progress.value
    val shown = visibleText(text, effect, p)
    Box(
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = text },
        contentAlignment = Alignment.Center,
    ) {
        EffectDecor(effect = effect, progress = p, color = color)
        RequiemDisplayTitle(
            text = shown,
            color = color,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            grungeEnabled = grungeEnabled,
            modifier =
                Modifier
                    .graphicsLayer {
                        applyEffectTransform(effect, p, spec.reducedMotion)
                    }
                    .then(effectDraw(effect, p))
                    .clearAndSetSemantics { },
        )
    }
}

private fun visibleText(
    text: String,
    effect: StoneborneEffect,
    progress: Float,
): String {
    if (progress >= 0.999f) return text
    return when (effect) {
        StoneborneEffect.TYPEWRITER, StoneborneEffect.GLYPH_DECODE, StoneborneEffect.RUNE_REVEAL -> {
            val n = (text.length * progress).toInt().coerceIn(0, text.length)
            if (effect == StoneborneEffect.GLYPH_DECODE && n < text.length) {
                text.take(n) + "·"
            } else {
                text.take(n).ifEmpty { " " }
            }
        }
        else -> text
    }
}

private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyEffectTransform(
    effect: StoneborneEffect,
    p: Float,
    reduced: Boolean,
) {
    if (reduced) {
        alpha = p.coerceIn(0.2f, 1f)
        return
    }
    when (effect) {
        StoneborneEffect.IMPACT, StoneborneEffect.VERTICAL_SLAM -> {
            val slam = if (p < 0.7f) 1.18f - 0.18f * (p / 0.7f) else 1f
            scaleX = slam
            scaleY = slam
            translationY = if (effect == StoneborneEffect.VERTICAL_SLAM) (1f - p) * -48f else 0f
            alpha = p.coerceIn(0f, 1f)
        }
        StoneborneEffect.SPATIAL_COLLAPSE -> {
            scaleX = 0.6f + 0.4f * p
            scaleY = 0.6f + 0.4f * p
            alpha = p
        }
        StoneborneEffect.AFTERIMAGE, StoneborneEffect.SHADOW_ECHO -> {
            alpha = p
            translationX = (1f - p) * 18f
        }
        StoneborneEffect.BREATHING -> {
            val breath = 1f + 0.03f * sin(p * Math.PI).toFloat()
            scaleX = breath
            scaleY = breath
            alpha = 1f
        }
        StoneborneEffect.TRACKING_REVEAL, StoneborneEffect.CINEMATIC_REVEAL -> {
            alpha = p
            translationY = (1f - p) * 10f
        }
        StoneborneEffect.GLITCH -> {
            translationX = if (p < 0.85f) ((p * 17f).toInt() % 3 - 1) * 3f else 0f
            alpha = 1f
        }
        else -> alpha = p.coerceIn(0.15f, 1f)
    }
}

private fun effectDraw(
    effect: StoneborneEffect,
    p: Float,
): Modifier =
    Modifier.drawWithContent {
        when (effect) {
            StoneborneEffect.SLASH_REVEAL -> {
                val cut = size.width * p
                drawContent()
                drawLine(
                    color = Color.White.copy(alpha = (1f - p) * 0.85f),
                    start = Offset(cut, 0f),
                    end = Offset(cut - size.height * 0.35f, size.height),
                    strokeWidth = 3f,
                )
            }
            StoneborneEffect.LIGHT_SWEEP, StoneborneEffect.METALLIC_FORGE -> {
                drawContent()
                val x = size.width * p
                drawRect(
                    brush =
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                            startX = x - 48f,
                            endX = x + 48f,
                        ),
                )
            }
            StoneborneEffect.LIQUID_FILL -> {
                drawContent()
            }
            else -> drawContent()
        }
    }

@Composable
private fun EffectDecor(
    effect: StoneborneEffect,
    progress: Float,
    color: Color,
) {
    if (progress <= 0f) return
    Canvas(Modifier.fillMaxWidth().padding(4.dp).clearAndSetSemantics { }) {
        when (effect) {
            StoneborneEffect.SHOCKWAVE, StoneborneEffect.AURA_PULSE -> {
                val r = size.minDimension * 0.15f + size.minDimension * 0.45f * progress
                drawCircle(
                    color.copy(alpha = (1f - progress) * 0.45f),
                    radius = r,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f),
                )
            }
            StoneborneEffect.SPATIAL_COLLAPSE -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                repeat(8) { i ->
                    val a = i * (Math.PI / 4.0)
                    val inner = size.minDimension * 0.1f * progress
                    val outer = size.minDimension * 0.5f * (1f - progress * 0.4f)
                    drawLine(
                        Aqua.copy(alpha = 0.35f),
                        Offset(cx + kotlin.math.cos(a).toFloat() * outer, cy + kotlin.math.sin(a).toFloat() * outer),
                        Offset(cx + kotlin.math.cos(a).toFloat() * inner, cy + kotlin.math.sin(a).toFloat() * inner),
                        strokeWidth = 1.5f,
                    )
                }
            }
            StoneborneEffect.EMBER_BURN, StoneborneEffect.PARTICLE_ASSEMBLY, StoneborneEffect.ENERGY_ABSORPTION -> {
                repeat(10) { i ->
                    val x = size.width * ((i * 37) % 100) / 100f
                    val y = size.height * (1f - progress) * ((i % 5) / 5f)
                    drawCircle(color.copy(alpha = 0.35f), radius = 2.5f, center = Offset(x, y + 8f))
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun rememberCinematicProgress(
    durationMs: Int,
    play: Boolean,
): Float {
    val spec = LocalMotionSpec.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(durationMs, play, spec.reducedMotion) {
        if (!play) {
            anim.snapTo(1f)
        } else if (spec.reducedMotion) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(AscendVerb.REDUCED_MS, easing = LinearEasing))
        } else {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMs, easing = LinearEasing))
        }
    }
    return anim.value
}
