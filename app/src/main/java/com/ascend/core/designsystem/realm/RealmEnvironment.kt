@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "MaxLineLength")

package com.ascend.core.designsystem.realm

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.ascend.R
import com.ascend.core.designsystem.motion.LocalMotionSpec
import kotlin.math.sin

@Composable
fun RealmEnvironment(
    realm: RealmDefinition,
    modifier: Modifier = Modifier,
    lowPerformance: Boolean = false,
    levelUpTint: Color? = null,
) {
    val spec = LocalMotionSpec.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val onscreen = lifecycle.isAtLeast(Lifecycle.State.STARTED)
    val animate = onscreen && !spec.reducedMotion && !lowPerformance
    val clock =
        if (animate) {
            val transition = rememberInfiniteTransition(label = "realm")
            val t by transition.animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(36000, easing = LinearEasing), RepeatMode.Restart),
                label = "realmClock",
            )
            t
        } else {
            0f
        }
    Box(modifier.fillMaxSize().clearAndSetSemantics { }) {
        Image(
            painter = painterResource(realm.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = if (animate) sin(clock * Math.PI * 2).toFloat() * 8f else 0f
                        translationY = if (animate) sin(clock * Math.PI * 2 * 0.7).toFloat() * 5f else 0f
                        scaleX = 1.04f
                        scaleY = 1.04f
                    },
        )
        if (realm.ashenLayers) {
            Image(
                painter = painterResource(R.drawable.realm_ashen_banner_left),
                contentDescription = null,
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            rotationZ = if (animate) sin(clock * Math.PI * 2 * 4.8).toFloat() * 2.2f else 0f
                        },
            )
            Image(
                painter = painterResource(R.drawable.realm_ashen_banner_right),
                contentDescription = null,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            rotationZ = if (animate) -sin(clock * Math.PI * 2 * 4.8).toFloat() * 2.2f else 0f
                        },
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (animate) {
                repeat(4) { i ->
                    val y = h * (0.28f + i * 0.08f)
                    val drift = ((clock * (0.4f + i * 0.15f) + i * 0.2f) % 1f) * w
                    drawRect(
                        brush =
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x55C9D7EA), Color.Transparent),
                                startX = drift - w * 0.4f,
                                endX = drift + w * 0.4f,
                            ),
                        topLeft = Offset(0f, y),
                        size = androidx.compose.ui.geometry.Size(w, h * 0.08f),
                        alpha = 0.22f,
                    )
                }
                repeat(16) { i ->
                    val life = ((clock * 3f + i * 0.13f) % 1f)
                    val x = w * (0.1f + (i * 0.17f) % 0.8f) + sin(clock * 8f + i) * 10f
                    val y = h * (0.92f - life * 0.55f)
                    drawCircle(Color(0xAAD2E2F0), radius = 1.6f, center = Offset(x, y), alpha = sin(Math.PI * life).toFloat() * 0.7f)
                }
                repeat(12) { i ->
                    val fall = ((clock * 1.4f + i * 0.19f) % 1f)
                    val x = w * ((i * 0.23f) % 1f) + sin(clock * 5f + i) * 12f
                    val y = h * fall
                    drawCircle(Color(0x88E6EAF2), radius = 1.3f, center = Offset(x, y), alpha = 0.28f)
                }
                if (realm.ashenLayers) {
                    val flicker = 0.82f + 0.18f * sin(clock * Math.PI * 2 * 12).toFloat()
                    drawCircle(Color(0x66E8A33D), radius = 28f * flicker, center = Offset(w * 0.12f, h * 0.62f))
                    drawCircle(Color(0x66E8A33D), radius = 28f * flicker, center = Offset(w * 0.88f, h * 0.62f))
                }
            }
            drawRect(Color(0x66030508))
            if (levelUpTint != null) {
                drawRect(levelUpTint.copy(alpha = 0.22f))
            }
        }
    }
}
