@file:Suppress("FunctionNaming", "MagicNumber", "LongParameterList", "LongMethod", "ReturnCount", "MaxLineLength")

package com.ascend.core.designsystem.textanim

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.designsystem.theme.TextPrimary

/**
 * Requiem display title that wraps instead of overflowing. Grunge is applied only
 * to this title. The spoken string is the original [text], not the all-caps drawing.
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
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val startSp = (maxFontSize.value / density.fontScale.coerceAtLeast(1f)).coerceAtLeast(minFontSize.value)
        val fitted =
            remember(text, maxWidthPx, startSp, minFontSize, letterSpacingEm, density.fontScale, density.density, maxLines) {
                fitTitleSize(
                    measurer = measurer,
                    text = text,
                    maxWidthPx = maxWidthPx,
                    maxSp = startSp,
                    minSp = minFontSize.value,
                    letterSpacingEm = letterSpacingEm,
                    maxLines = maxLines,
                    fontScale = density.fontScale,
                )
            }
        Text(
            text = text,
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
                    .semantics { heading() },
        )
    }
}

private fun fitTitleSize(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    maxWidthPx: Int,
    maxSp: Float,
    minSp: Float,
    letterSpacingEm: Float,
    maxLines: Int,
    fontScale: Float,
): Float {
    if (maxWidthPx <= 0) return maxSp
    var size = maxSp
    val scale = fontScale.coerceAtLeast(1f)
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
                maxLines = maxLines,
            )
        // fontScale is already applied by the measurer; keep a small inset so glyphs never kiss the edge.
        val fits = layout.size.width <= (maxWidthPx - 4) && layout.lineCount <= maxLines && !layout.hasVisualOverflow
        if (fits) return size
        size -= 1f
    }
    return (minSp / scale).coerceAtLeast(12f)
}
