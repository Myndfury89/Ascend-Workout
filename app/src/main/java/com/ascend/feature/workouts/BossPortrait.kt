@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.feature.workouts

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.StatusPalette
import kotlin.math.sin

internal val BossHeroSize = 300.dp
private val EmberCore = Color(0xFFFFB15A)
private val EmberMid = StatusPalette.ember
private val EmberDeep = Color(0xFF8E1E16)
private val RingGold = Color(0xFFE6B15A)
private val RingHot = Color(0xFFFF6A3D)

/**
 * Hero portrait for the boss card. The near-black art is not recolored. A warm ember
 * backlight and thin ring arcs sit behind it so the silhouette reads on the cold realm.
 */
@Composable
internal fun BossPortrait(
    index: Int,
    bossName: String,
    modifier: Modifier = Modifier,
    lowPerformance: Boolean = false,
) {
    val pulse = rememberBossGlowPulse(lowPerformance)
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val shrink = if (fontScale >= 1.3f) 0.86f else 1f
        val side = min(maxWidth, BossHeroSize) * shrink
        Box(
            modifier = Modifier.fillMaxWidth().height(side + 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(side)) { drawEmberBacklight(pulse) }
            Image(
                painter = painterResource(BossPortraitCatalog.drawableForIndex(index)),
                contentDescription = bossName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(side * 0.92f).padding(4.dp),
            )
        }
    }
}

@Composable
private fun rememberBossGlowPulse(lowPerformance: Boolean): Float {
    val spec = LocalMotionSpec.current
    val animate = !spec.reducedMotion && !lowPerformance
    val transition = rememberInfiniteTransition(label = "bossGlow")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "bossGlowPulse",
    )
    if (!animate) return 1f
    return 0.82f + 0.18f * ((sin(t * Math.PI * 2).toFloat() + 1f) / 2f)
}

private fun DrawScope.drawEmberBacklight(pulse: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        EmberCore.copy(alpha = 0.55f * pulse),
                        EmberMid.copy(alpha = 0.38f * pulse),
                        EmberDeep.copy(alpha = 0.22f * pulse),
                        Color.Transparent,
                    ),
                center = center,
                radius = radius,
            ),
        radius = radius,
        center = center,
    )
    val ring = radius * 0.78f
    drawArc(
        color = RingGold.copy(alpha = 0.85f * pulse),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(center.x - ring, center.y - ring),
        size = Size(ring * 2f, ring * 2f),
        style = Stroke(width = 2.2f, cap = StrokeCap.Round),
    )
    val inner = radius * 0.68f
    drawArc(
        color = RingHot.copy(alpha = 0.7f * pulse),
        startAngle = 20f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - inner, center.y - inner),
        size = Size(inner * 2f, inner * 2f),
        style = Stroke(width = 1.6f, cap = StrokeCap.Round),
    )
}

internal fun bossBlurSupported(): Boolean = Build.VERSION.SDK_INT >= 31
