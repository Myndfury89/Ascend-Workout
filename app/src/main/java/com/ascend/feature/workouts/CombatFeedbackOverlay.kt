@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.domain.dungeon.AdaptiveWeaknessBalance
import com.ascend.core.domain.dungeon.CombatFeedback
import com.ascend.core.domain.dungeon.WeaknessRecap
import kotlinx.coroutines.delay

internal enum class CombatBeat {
    ANNOUNCEMENT,
    EXECUTION,
    SETTLED,
}

/** Screenshot and preview hook. When set, the overlay stays on that beat. */
internal object CombatFeedbackStage {
    @Volatile
    var freeze: CombatBeat? = null
}

private val Scrim = Color(0x990A121C)
private val BreakthroughScrim = Color(0xCC05080C)

@Composable
internal fun CombatFeedbackOverlay(
    recap: WeaknessRecap,
    pulse: Float,
    onFlash: (Boolean) -> Unit,
    onBeat: (CombatBeat) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalMotionSpec.current
    var beat by remember(recap) { mutableStateOf(CombatFeedbackStage.freeze ?: CombatBeat.ANNOUNCEMENT) }
    LaunchedEffect(recap, spec.reducedMotion) {
        val frozen = CombatFeedbackStage.freeze
        if (frozen != null) {
            beat = frozen
            onBeat(frozen)
            onFlash(false)
            return@LaunchedEffect
        }
        beat = CombatBeat.ANNOUNCEMENT
        onBeat(beat)
        if (recap.feedback == CombatFeedback.BREAKTHROUGH && !spec.reducedMotion) {
            delay(AdaptiveWeaknessBalance.BREAKTHROUGH_SLOW_MS)
            onFlash(true)
            delay(AdaptiveWeaknessBalance.BREAKTHROUGH_FLASH_MS)
            onFlash(false)
            // Sound hook: play breakthrough audio when an asset exists.
        }
        delay(AdaptiveWeaknessBalance.FEEDBACK_HOLD_MS)
        beat = CombatBeat.EXECUTION
        onBeat(beat)
        delay(AdaptiveWeaknessBalance.FEEDBACK_HOLD_MS)
        beat = CombatBeat.SETTLED
        onBeat(beat)
    }
    if (beat == CombatBeat.SETTLED) return
    val breakthrough = recap.feedback == CombatFeedback.BREAKTHROUGH && beat == CombatBeat.ANNOUNCEMENT
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(if (breakthrough) BreakthroughScrim else Scrim)
                .padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (beat == CombatBeat.ANNOUNCEMENT) {
            AnnouncementBeat(recap = recap, pulse = pulse)
        } else {
            ExecutionBeat(recap = recap, pulse = pulse)
        }
    }
}

@Composable
private fun AnnouncementBeat(
    recap: WeaknessRecap,
    pulse: Float,
) {
    val size = announcementSize(recap.feedback)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (recap.feedback != CombatFeedback.BREAKTHROUGH) {
            BossDisplayText(
                recap.headline,
                maxFontSize = size,
                pulse = pulse,
                strong = true,
                brighter = recap.feedback != CombatFeedback.HIT,
            )
            Spacer(Modifier.height(8.dp))
        }
        BossDisplayText(
            recap.hitDamage.toString(),
            maxFontSize = damageSize(recap.feedback),
            pulse = pulse,
            strong = true,
            brighter = recap.feedback == CombatFeedback.BREAKTHROUGH,
        )
        Spacer(Modifier.height(8.dp))
        BossBodyText(recap.combatEffect, style = MaterialTheme.typography.bodyMedium, pulse = pulse)
        if (recap.feedback == CombatFeedback.BREAKTHROUGH) {
            Spacer(Modifier.height(12.dp))
            BreakthroughCard(recap = recap, pulse = pulse)
        }
    }
}

@Composable
private fun ExecutionBeat(
    recap: WeaknessRecap,
    pulse: Float,
) {
    val strong = recap.overkill >= AdaptiveWeaknessBalance.OVERKILL_STRONG
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BossDisplayText(
            AdaptiveWeaknessBalance.FEEDBACK_EXECUTION,
            maxFontSize = if (strong) 32.sp else 26.sp,
            pulse = pulse,
            strong = true,
            brighter = strong,
        )
        if (recap.overkill > 0) {
            Spacer(Modifier.height(8.dp))
            BossBodyText(
                "Overkill ${recap.overkill}",
                style = MaterialTheme.typography.titleMedium,
                pulse = pulse,
                strong = strong,
            )
        }
    }
}

private fun announcementSize(feedback: CombatFeedback) =
    when (feedback) {
        CombatFeedback.HIT -> 22.sp
        CombatFeedback.CRITICAL_HIT -> 28.sp
        CombatFeedback.HEAVY_CRITICAL -> 32.sp
        CombatFeedback.BREAKTHROUGH -> 22.sp
        CombatFeedback.EXECUTION -> 26.sp
    }

private fun damageSize(feedback: CombatFeedback) =
    when (feedback) {
        CombatFeedback.HIT -> 30.sp
        CombatFeedback.CRITICAL_HIT -> 36.sp
        CombatFeedback.HEAVY_CRITICAL -> 40.sp
        CombatFeedback.BREAKTHROUGH -> 40.sp
        CombatFeedback.EXECUTION -> 34.sp
    }
