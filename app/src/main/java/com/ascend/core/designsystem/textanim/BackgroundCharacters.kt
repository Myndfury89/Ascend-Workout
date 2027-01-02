@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod")

package com.ascend.core.designsystem.textanim

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.ascend.R

private data class FigureSlot(
    val drawable: Int,
    val xFraction: Float,
    val heightFraction: Float,
    val mirrored: Boolean = false,
)

private val ENSEMBLE =
    listOf(
        FigureSlot(R.drawable.ascended_berserker_male, 0.08f, 0.42f),
        FigureSlot(R.drawable.ascended_fighter_female, 0.22f, 0.48f),
        FigureSlot(R.drawable.ascended_monk_male, 0.36f, 0.54f),
        FigureSlot(R.drawable.ascended_assassin_female, 0.50f, 0.64f),
        FigureSlot(R.drawable.ascended_ranger_male, 0.64f, 0.54f, mirrored = true),
        FigureSlot(R.drawable.ascended_guardian_female, 0.78f, 0.48f),
        FigureSlot(R.drawable.ascended_mage_male, 0.92f, 0.42f, mirrored = true),
    )

/**
 * Existing class artwork at low opacity. Decorative only: no semantics, no clicks.
 * Figures stay static so reduced motion needs no extra handling.
 */
@Composable
fun BackgroundCharacters(
    modifier: Modifier = Modifier,
    alpha: Float = DEFAULT_BACKGROUND_CHARACTER_ALPHA,
    visible: Boolean = true,
) {
    if (!visible || alpha <= 0f) return
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .alpha(alpha.coerceIn(0f, 0.40f))
            .clearAndSetSemantics { },
    ) {
        val width = maxWidth
        ENSEMBLE.forEach { slot ->
            Image(
                painter = painterResource(slot.drawable),
                contentDescription = null,
                contentScale = ContentScale.FillHeight,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxHeight(slot.heightFraction)
                        .offset(x = width * slot.xFraction - width * 0.08f)
                        .graphicsLayer { scaleX = if (slot.mirrored) -1f else 1f },
            )
        }
    }
}
