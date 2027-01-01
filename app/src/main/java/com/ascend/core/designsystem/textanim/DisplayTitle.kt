@file:Suppress("FunctionNaming", "MagicNumber", "LongParameterList", "LongMethod", "ReturnCount", "MaxLineLength")

package com.ascend.core.designsystem.textanim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.theme.TextPrimary

/**
 * Requiem display title that wraps instead of overflowing. Grunge is applied only
 * to this title. The spoken string is the original [text], not the all-caps drawing.
 * Font size is in sp, so accessibility text scaling grows the title until it wraps
 * or reaches [maxLines].
 */
@Composable
fun RequiemDisplayTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    maxFontSize: TextUnit = 34.sp,
    minFontSize: TextUnit = 14.sp,
    letterSpacingEm: Float = 0.04f,
    textAlign: TextAlign = TextAlign.Start,
    grungeEnabled: Boolean = true,
    grungeIntensity: Float = DEFAULT_GRUNGE_INTENSITY,
    grungeSeed: Int = 26,
    maxLines: Int = 3,
    visualText: String = text,
    shadow: Shadow? = null,
    announceAsHeading: Boolean = true,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .then(
                if (announceAsHeading) {
                    Modifier.semantics {
                        heading()
                        contentDescription = text
                    }
                } else {
                    Modifier.clearAndSetSemantics { }
                },
            ),
    ) {
        val maxWidthPx = constraints.maxWidth
        val startSp = maxFontSize.value.coerceAtLeast(minFontSize.value)
        val fitted =
            remember(visualText, maxWidthPx, startSp, minFontSize, letterSpacingEm, density.fontScale, density.density, maxLines) {
                fitTitleSize(
                    measurer = measurer,
                    text = visualText,
                    maxWidthPx = maxWidthPx,
                    maxSp = startSp,
                    minSp = minFontSize.value,
                    letterSpacingEm = letterSpacingEm,
                    maxLines = maxLines,
                )
            }
        Text(
            text = visualText,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = TextOverflow.Visible,
            softWrap = true,
            style =
                TextStyle(
                    fontFamily = RequiemFontFamily,
                    fontSize = fitted.sp,
                    lineHeight = (fitted * 1.18f).sp,
                    letterSpacing = (fitted * letterSpacingEm).sp,
                    shadow = shadow,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .grungeTitleMask(
                        enabled = grungeEnabled,
                        intensity = grungeIntensity,
                        seed = grungeSeed,
                        fontScale = density.fontScale,
                    )
                    .clearAndSetSemantics { },
        )
    }
}

/**
 * Per-character Training Grounds title. Words stay intact when the line wraps.
 * [elapsedMs] is the shared entrance clock; reduced motion should pass a settled clock.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequiemCharacterTitle(
    text: String,
    elapsedMs: Float,
    modifier: Modifier = Modifier,
    startMs: Int = 70,
    charMs: Int = 440,
    staggerMs: Int = 30,
    maxFontSize: TextUnit = 34.sp,
    letterSpacingEm: Float = 0.02f,
    reducedMotion: Boolean = false,
    grungeSeed: Int = 26,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .semantics {
                heading()
                contentDescription = text
            },
    ) {
        val maxWidthPx = constraints.maxWidth
        val fitted =
            remember(text, maxWidthPx, maxFontSize, letterSpacingEm, density.fontScale, density.density) {
                fitTitleSize(
                    measurer = measurer,
                    text = text,
                    maxWidthPx = maxWidthPx,
                    maxSp = maxFontSize.value,
                    minSp = 16f,
                    letterSpacingEm = letterSpacingEm,
                    maxLines = 3,
                )
            }
        val style =
            TextStyle(
                fontFamily = RequiemFontFamily,
                fontSize = fitted.sp,
                lineHeight = (fitted * 1.18f).sp,
                letterSpacing = (fitted * letterSpacingEm).sp,
                color = TextPrimary,
            )
        val words = remember(text) { text.split(' ').filter { it.isNotEmpty() } }
        val forceStack = text == "TRAINING COMPLETE" || text == "QUEST COMPLETE"
        var charIndex = 0
        val titleModifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .grungeTitleMask(
                    enabled = true,
                    intensity = DEFAULT_GRUNGE_INTENSITY,
                    seed = grungeSeed,
                    fontScale = density.fontScale,
                )
                .clearAndSetSemantics { }
        if (forceStack) {
            Column(
                modifier = titleModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                words.forEach { word ->
                    Row {
                        word.forEach { ch ->
                            val index = charIndex++
                            CharacterGlyph(
                                ch = ch,
                                index = index,
                                elapsedMs = elapsedMs,
                                startMs = startMs,
                                charMs = charMs,
                                staggerMs = staggerMs,
                                reducedMotion = reducedMotion,
                                style = style,
                                fitted = fitted,
                                density = density.density,
                            )
                        }
                    }
                }
            }
        } else {
            FlowRow(
                modifier = titleModifier,
                horizontalArrangement = Arrangement.Start,
            ) {
                words.forEachIndexed { wordIndex, word ->
                    Row {
                        word.forEach { ch ->
                            val index = charIndex++
                            CharacterGlyph(
                                ch = ch,
                                index = index,
                                elapsedMs = elapsedMs,
                                startMs = startMs,
                                charMs = charMs,
                                staggerMs = staggerMs,
                                reducedMotion = reducedMotion,
                                style = style,
                                fitted = fitted,
                                density = density.density,
                            )
                        }
                    }
                    if (wordIndex < words.lastIndex) {
                        Text(text = " ", style = style)
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterGlyph(
    ch: Char,
    index: Int,
    elapsedMs: Float,
    startMs: Int,
    charMs: Int,
    staggerMs: Int,
    reducedMotion: Boolean,
    style: TextStyle,
    fitted: Float,
    density: Float,
) {
    val local =
        if (reducedMotion) {
            1f
        } else {
            ((elapsedMs - startMs - index * staggerMs) / charMs.toFloat()).coerceIn(0f, 1f)
        }
    Text(
        text = ch.toString(),
        style = style,
        modifier =
            Modifier.graphicsLayer {
                alpha = local
                translationY = (1f - local) * fitted * density * 0.35f
            },
    )
}

private fun fitTitleSize(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    maxWidthPx: Int,
    maxSp: Float,
    minSp: Float,
    letterSpacingEm: Float,
    maxLines: Int,
): Float {
    if (maxWidthPx <= 0) return maxSp
    var size = maxSp
    while (size > minSp) {
        val layout =
            measurer.measure(
                text = text,
                style =
                    TextStyle(
                        fontFamily = RequiemFontFamily,
                        fontSize = size.sp,
                        letterSpacing = (size * letterSpacingEm).sp,
                    ),
                constraints = Constraints(maxWidth = maxWidthPx),
                maxLines = maxLines,
                softWrap = true,
            )
        val fits = layout.lineCount <= maxLines && !layout.hasVisualOverflow && layout.size.width <= maxWidthPx
        if (fits) return size
        size -= 1f
    }
    return minSp.coerceAtLeast(12f)
}
