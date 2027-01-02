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
import com.ascend.core.domain.dungeon.WeaknessCategory
import kotlin.math.sin

internal val BossHeroSize = 340.dp
private val EmberCore = Color(0xFFFFF3C4)
private val EmberHot = Color(0xFFFF9A3C)
private val EmberMid = Color(0xFFFF5A2A)
private val EmberDeep = Color(0xFFE02418)
private val RingBright = Color(0xFFFFE0A0)
private val RingHot = Color(0xFFFF6A3D)

/**
 * Hero portrait for the boss card. The near-black art is not recolored. A bright
 * warm-to-red disc, ring stroke, and outer bloom sit behind it so the silhouette reads.
 */
@Composable
internal fun BossPortrait(
    index: Int,
    bossName: String,
    modifier: Modifier = Modifier,
    lowPerformance: Boolean = false,
    overlay: BossPortraitOverlay = BossPortraitOverlay(),
) {
    val pulse = rememberBossGlowPulse(lowPerformance)
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val shrink = if (fontScale >= 1.3f) 0.88f else 1f
        val side = min(maxWidth, BossHeroSize) * shrink
        val bloom = side * 1.08f
        Box(
            modifier = Modifier.fillMaxWidth().height(bloom + 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(bloom)) { drawBrightMedallion(pulse) }
            Image(
                painter = painterResource(BossPortraitCatalog.drawableForIndex(index)),
                contentDescription = bossName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(side * 0.90f).padding(2.dp),
            )
            WeaknessEffectOverlay(
                category = overlay.weaknessEffect,
                lowPerformance = lowPerformance,
                flashWhite = overlay.flashWhite,
                modifier = Modifier.size(side * 0.90f),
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
    return 0.88f + 0.12f * ((sin(t * Math.PI * 2).toFloat() + 1f) / 2f)
}

private fun DrawScope.drawBrightMedallion(pulse: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val bloomRadius = size.minDimension / 2f
    val disc = bloomRadius * 0.90f
    drawCircle(
        brush =
            Brush.radialGradient(
                colorStops =
                    arrayOf(
                        0.00f to Color.Transparent,
                        0.78f to Color.Transparent,
                        0.90f to EmberHot.copy(alpha = 0.55f * pulse),
                        0.97f to EmberDeep.copy(alpha = 0.38f * pulse),
                        1.00f to Color.Transparent,
                    ),
                center = center,
                radius = bloomRadius,
            ),
        radius = bloomRadius,
        center = center,
    )
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        EmberCore.copy(alpha = 0.98f * pulse),
                        EmberHot.copy(alpha = 0.96f * pulse),
                        EmberMid.copy(alpha = 0.92f * pulse),
                        EmberDeep.copy(alpha = 0.88f * pulse),
                    ),
                center = center,
                radius = disc,
            ),
        radius = disc,
        center = center,
    )
    drawCircle(
        color = RingBright.copy(alpha = 0.95f * pulse),
        radius = disc,
        center = center,
        style = Stroke(width = 3.4f, cap = StrokeCap.Round),
    )
    val ring = disc * 0.86f
    drawArc(
        color = RingHot.copy(alpha = 0.8f * pulse),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(center.x - ring, center.y - ring),
        size = Size(ring * 2f, ring * 2f),
        style = Stroke(width = 2f, cap = StrokeCap.Round),
    )
}

internal data class BossPortraitOverlay(
    val weaknessEffect: WeaknessCategory? = null,
    val flashWhite: Boolean = false,
)

internal fun bossBlurSupported(): Boolean = Build.VERSION.SDK_INT >= 31
