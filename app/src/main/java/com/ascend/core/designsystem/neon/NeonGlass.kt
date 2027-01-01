@file:Suppress("FunctionNaming", "MagicNumber", "LongParameterList")

package com.ascend.core.designsystem.neon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val NeonBlue = Color(0xFF3FB8FF)
val NeonSoft = Color(0xFF8FDCFF)
val NeonDeep = Color(0xFF1C6FD6)
val NeonViolet = Color(0xFFA98BFF)
val HoloTop = Color(0xA8050E20)
val HoloBottom = Color(0xCC040B1A)

@Composable
fun NeonGlassPanel(
    modifier: Modifier = Modifier,
    accent: Color = NeonBlue,
    cut: Dp = 10.dp,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .drawBehind {
                val c = cut.toPx()
                val path = cutCornerPath(size.width, size.height, c)
                drawPath(
                    path,
                    brush = Brush.verticalGradient(listOf(HoloTop, HoloBottom)),
                )
                drawPath(path, accent.copy(alpha = 0.86f), style = Stroke(width = 1.4.dp.toPx()))
                val inset = 4.dp.toPx()
                val inner = cutCornerPath(size.width - inset * 2f, size.height - inset * 2f, (c - 2f).coerceAtLeast(4f))
                drawPath(
                    inner,
                    accent.copy(alpha = 0.26f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(contentPadding),
        content = content,
    )
}

fun cutCornerPath(
    width: Float,
    height: Float,
    cut: Float,
): Path =
    Path().apply {
        moveTo(cut, 0f)
        lineTo(width, 0f)
        lineTo(width, height - cut)
        lineTo(width - cut, height)
        lineTo(0f, height)
        lineTo(0f, cut)
        close()
    }

@Composable
fun NeonBracketLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NeonSoft,
) {
    androidx.compose.material3.Text(
        text = "[ ${text.uppercase()} ]",
        color = color,
        modifier = modifier,
        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
    )
}
