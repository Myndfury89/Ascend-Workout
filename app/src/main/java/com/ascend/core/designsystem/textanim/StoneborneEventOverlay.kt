@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "MatchingDeclarationName", "LongParameterList")

package com.ascend.core.designsystem.textanim

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ascend.core.designsystem.component.FullDisplayDialogWindow
import com.ascend.core.designsystem.component.PrimaryActionButton
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.theme.Aqua
import com.ascend.core.designsystem.theme.Charcoal
import com.ascend.core.designsystem.theme.TextMuted
import com.ascend.core.designsystem.theme.TextPrimary

data class StoneborneEventContent(
    val event: StoneborneEvent,
    val title: String,
    val subtitle: String,
    val detail: String,
    val spokenSummary: String,
)

/**
 * Full-screen cinematic beat. Skippable, scrollable, and padded for system bars.
 * Continue stays reachable at large font scales.
 */
@Composable
fun StoneborneEventOverlay(
    content: StoneborneEventContent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    classPreset: StoneborneClassPreset = StoneborneClassPreset.UNBOUND,
) {
    val spec = LocalMotionSpec.current
    var skipped by remember(content) { mutableStateOf(false) }
    val progress = rememberCinematicProgress(content.event.durationMs, play = !skipped)
    LaunchedEffect(progress, skipped) {
        if (progress >= 1f) skipped = true
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        FullDisplayDialogWindow()
        Box(
            modifier
                .fillMaxSize()
                .background(Charcoal.copy(alpha = 0.96f))
                .clickable(onClick = { skipped = true })
                .safeDrawingPadding()
                .graphicsLayer {
                    alpha = if (spec.reducedMotion) progress.coerceIn(0f, 1f) else 1f
                },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    StoneborneText(
                        text = content.title,
                        effect = if (skipped) StoneborneEffect.CINEMATIC_REVEAL else content.event.effect,
                        play = !skipped,
                        color = Color(classPreset.accentArgb),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        content.subtitle,
                        color = TextMuted,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        content.detail,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        content.spokenSummary,
                        color = Color.Transparent,
                        modifier =
                            Modifier.semantics {
                                liveRegion = LiveRegionMode.Assertive
                            },
                    )
                }
                TextButton(
                    onClick = { skipped = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(if (skipped) "Ready" else "Skip", color = Aqua)
                }
                PrimaryActionButton(
                    text = "Continue",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
