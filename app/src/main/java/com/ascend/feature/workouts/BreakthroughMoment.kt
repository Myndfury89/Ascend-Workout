@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.domain.dungeon.AdaptiveWeaknessBalance
import com.ascend.core.domain.dungeon.CombatFeedbackResolver
import com.ascend.core.domain.dungeon.WeaknessRecap

private val CardShape = RoundedCornerShape(14.dp)
private val CardFill = Color(0xF20C1016)
private val WarmEdge = Color(0xFFE08A3C)

@Composable
internal fun BreakthroughCard(
    recap: WeaknessRecap,
    pulse: Float,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(CardFill)
                .border(1.dp, WarmEdge, CardShape)
                .padding(12.dp),
    ) {
        BossDisplayText(
            AdaptiveWeaknessBalance.FEEDBACK_PERSONAL_RECORD,
            maxFontSize = 26.sp,
            pulse = pulse,
            strong = true,
            brighter = true,
        )
        recap.exploit?.exerciseName?.let { name ->
            Spacer(Modifier.height(4.dp))
            BossBodyText(name, style = MaterialTheme.typography.bodyMedium, pulse = pulse)
        }
        recap.recordLine?.let { line ->
            Spacer(Modifier.height(4.dp))
            BossBodyText(line, style = MaterialTheme.typography.bodyMedium, pulse = pulse, strong = true)
        }
        Spacer(Modifier.height(6.dp))
        BossDisplayText(
            AdaptiveWeaknessBalance.FEEDBACK_BREAKTHROUGH,
            maxFontSize = 16.sp,
            pulse = pulse,
            strong = true,
            brighter = true,
        )
        Spacer(Modifier.height(4.dp))
        CombatFeedbackResolver.percentCopy(recap).lines.forEach { line ->
            // Requiem's + and % glyphs are empty, so bonus lines use the body face.
            BossBodyText(
                line,
                style = MaterialTheme.typography.titleMedium,
                pulse = pulse,
                strong = true,
            )
            Spacer(Modifier.height(4.dp))
        }
        if (recap.recordMarkEarned) {
            Spacer(Modifier.height(4.dp))
            BossBodyText(
                AdaptiveWeaknessBalance.RECORD_MARK_EARNED,
                style = MaterialTheme.typography.bodyMedium,
                pulse = pulse,
                strong = true,
            )
        }
    }
}
