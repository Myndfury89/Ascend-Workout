@file:Suppress("FunctionNaming", "MagicNumber")

package com.ascend.feature.workouts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.theme.StatusPalette

/**
 * Presents the original grayscale boss art on a lit plate with a cyan/violet backlight so the
 * near-black silhouette reads on dark realm ruins. The artwork itself is not recolored or tinted.
 */
@Composable
internal fun BossPortrait(
    index: Int,
    bossName: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().height(176.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(164.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            StatusPalette.cyan.copy(alpha = 0.42f),
                            StatusPalette.violet.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(Color(0xCC0B1220)),
        )
        Image(
            painter = painterResource(BossPortraitCatalog.drawableForIndex(index)),
            contentDescription = bossName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(128.dp),
        )
    }
}
