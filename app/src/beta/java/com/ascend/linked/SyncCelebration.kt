@file:Suppress("FunctionNaming")

package com.ascend.linked

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.core.designsystem.sigil.OrnateSigil
import com.ascend.core.designsystem.sigil.OrnateSigilAnimation
import com.ascend.core.designsystem.sigil.OrnateSigilState
import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.designsystem.sigil.StatusClassVariant
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SyncCelebration(
    reward: SyncReward,
    model: TrainingModel,
) {
    val motion by model.motion.collectAsStateWithLifecycle(initialValue = null)
    val reveal = remember(reward) { Animatable(0f) }
    LaunchedEffect(reward, motion?.effective) {
        when (motion?.effective) {
            false -> reveal.animateTo(1f, tween(1600))
            true -> reveal.snapTo(1f)
            null -> Unit
        }
    }
    val dismiss = { model.celebration = null }
    Dialog(onDismissRequest = dismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(ground, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("MEMORIES RESTORED", color = blue, letterSpacing = 2.sp)
            AwakeningSeal(reward.path, reveal.value)
            val title = if (reward.changed && reward.path != null) "${reward.path} awakened" else "Training restored"
            Text(title, color = ink, fontSize = 24.sp, textAlign = TextAlign.Center)
            Text(if (reward.count == 1) "1 workout" else "${reward.count} workouts", color = muted)
            val gold = Color(0xFFFFDC8E)
            Text("+${(reward.xp * reveal.value.toDouble()).toLong()} XP", color = gold, fontSize = 32.sp)
            reward.level?.let { Text("Level up · Level $it", color = gold, fontSize = 20.sp) }
            if (reward.classXp > 0) Text("+${reward.classXp} ${reward.path ?: "Class"} XP", color = blue)
            Text("Your class evolves as you train.", color = muted, textAlign = TextAlign.Center)
            Button(onClick = dismiss, modifier = Modifier.padding(top = 16.dp)) { Text("Continue") }
        }
    }
}

@Composable
private fun AwakeningSeal(
    path: String?,
    progress: Float,
) {
    val key = ClassKey.entries.firstOrNull { it.name.equals(path, true) } ?: ClassKey.NEUTRAL
    val seal = OrnateSigilState(RankTier.entries.first(), StatusClassVariant.NEUTRAL, 0f, null, -1, false, classKey = key)
    Box(Modifier.size(216.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(Color(0x995848D6), Color.Transparent), center, radius))
            repeat(36) { i ->
                val angle = i * 2.4f + progress
                val reach = radius * (0.12f + progress * (0.58f + i % 7 * 0.045f))
                val star = center + Offset(cos(angle), sin(angle)) * reach
                val ray = Offset(0f, (1 + i % 4).dp.toPx())
                val cross = Offset(ray.y * 0.6f, 0f)
                val tint = if (i % 3 == 0) Color(0xFFFFDC8E) else blue
                drawLine(tint, star - ray, star + ray, 1.dp.toPx())
                drawLine(tint, star - cross, star + cross, 1.dp.toPx())
            }
        }
        OrnateSigil(
            state = seal,
            animation = OrnateSigilAnimation(1f, 0f, 1f, 1f, 0f, List(seal.medallionCount) { 0f }, 0f),
            semanticDescription = "${path ?: "Unbound"} seal",
            modifier = Modifier.size(164.dp),
            frameMotion = false,
            internalGlow = true,
            classGeometry = true,
        )
    }
}
