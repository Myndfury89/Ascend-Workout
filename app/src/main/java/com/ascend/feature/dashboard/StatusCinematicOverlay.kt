@file:Suppress("FunctionNaming")

package com.ascend.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ascend.core.designsystem.textanim.StoneborneEvent
import com.ascend.core.designsystem.textanim.StoneborneEventContent
import com.ascend.core.designsystem.textanim.StoneborneEventOverlay
import com.ascend.core.designsystem.textanim.classPresetFor
import com.ascend.core.model.ProgressionEvent
import com.ascend.feature.dashboard.prototype.StatusOverlayKind
import com.ascend.feature.dashboard.prototype.StatusPrototypeData

@Composable
internal fun StatusCinematicOverlay(
    data: StatusPrototypeData,
    batchKey: List<ProgressionEvent>,
    hidden: Boolean,
) {
    val cinematic =
        when (data.overlay.kind) {
            StatusOverlayKind.PLAYER_LEVEL_UP ->
                StoneborneEventContent(
                    event = StoneborneEvent.LEVEL_UP,
                    title = "LEVEL UP",
                    subtitle = "Your level rises",
                    detail = "LV. ${data.level}",
                    spokenSummary = "Level up. Level ${data.level}.",
                )
            StatusOverlayKind.RANK_PROMOTION ->
                StoneborneEventContent(
                    event = StoneborneEvent.ASCENDED,
                    title = "YOU HAVE ASCENDED",
                    subtitle = data.rankLabel,
                    detail = "New heights reached",
                    spokenSummary = "You have ascended. Rank ${data.rankLabel}.",
                )
            else -> null
        }
    var dismissed by remember(batchKey, data.overlay.kind) { mutableStateOf(false) }
    if (cinematic != null && !dismissed && !hidden) {
        StoneborneEventOverlay(
            content = cinematic,
            onDismiss = { dismissed = true },
            classPreset = classPresetFor(data.variant.name.lowercase()),
        )
    }
}
