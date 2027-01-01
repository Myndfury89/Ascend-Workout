@file:Suppress("FunctionNaming", "MagicNumber", "MaxLineLength", "LongMethod")

package com.ascend.core.designsystem.realm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.ascend.core.designsystem.motion.AscendVerb
import com.ascend.core.designsystem.motion.LocalMotionSpec
import com.ascend.core.designsystem.neon.NeonBlue
import com.ascend.core.designsystem.neon.NeonGlassPanel
import com.ascend.core.designsystem.neon.NeonSoft
import com.ascend.core.designsystem.neon.RuneBand
import com.ascend.core.designsystem.textanim.RequiemDisplayTitle
import com.ascend.core.designsystem.theme.TextPrimary

@Composable
fun RealmUnlockOverlay(
    realm: RealmDefinition,
    onContinue: () -> Unit,
    lowPerformance: Boolean = false,
) {
    val spec = LocalMotionSpec.current
    val clock = remember { Animatable(0f) }
    LaunchedEffect(realm.id, spec.reducedMotion) {
        clock.snapTo(0f)
        val duration = if (spec.reducedMotion) AscendVerb.REDUCED_MS else 2140
        clock.animateTo(1f, tween(duration, easing = LinearEasing))
    }
    val p = clock.value
    Dialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        FullDisplayDialogWindow()
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            RealmEnvironment(realm = realm, lowPerformance = lowPerformance)
            Box(
                Modifier.fillMaxSize().background(Color(0x6B030710)).clickable {
                    // Tap jumps the reveal to the settled frame; Continue dismisses.
                },
            )
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
                    .graphicsLayer { alpha = if (spec.reducedMotion) p else 1f }
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NeonGlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("NEW REALM UNLOCKED", color = NeonSoft, letterSpacing = 2.sp, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        RuneBand()
                        Spacer(Modifier.height(8.dp))
                        RequiemDisplayTitle(
                            text = realm.displayName,
                            textAlign = TextAlign.Center,
                            maxFontSize = 34.sp,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(realm.unlockLine, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text(realm.theme, color = NeonSoft, textAlign = TextAlign.Center, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "CONTINUE",
                            color = NeonBlue,
                            modifier =
                                Modifier
                                    .clickable(onClick = onContinue)
                                    .padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}
