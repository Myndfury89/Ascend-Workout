@file:Suppress("FunctionNaming", "MagicNumber", "MatchingDeclarationName", "MaxLineLength")

package com.ascend.core.designsystem.textanim

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize

/**
 * Applies the procedural scratch mask to live title glyphs. The mask is visual only;
 * TalkBack still reads the original string from the semantics node on the title.
 */
fun Modifier.grungeTitleMask(
    enabled: Boolean,
    intensity: Float,
    seed: Int,
    fontScale: Float,
): Modifier {
    if (!enabled || intensity <= 0.02f) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = size.width.toInt().coerceAtLeast(2)
            val h = size.height.toInt().coerceAtLeast(2)
            val texture = grungeImageBitmap(w, h, intensity, seed, fontScale)
            drawImage(
                image = texture,
                dstSize = IntSize(w, h),
                blendMode = BlendMode.DstIn,
            )
        }
}

@Composable
fun rememberGrungeSeed(base: Int = 26): Int = remember { base }

private val textureCache =
    object : LinkedHashMap<String, androidx.compose.ui.graphics.ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, androidx.compose.ui.graphics.ImageBitmap>?): Boolean =
            size > 12
    }

private fun grungeImageBitmap(
    width: Int,
    height: Int,
    intensity: Float,
    seed: Int,
    fontScale: Float,
): androidx.compose.ui.graphics.ImageBitmap {
    val key = "$width:$height:${"%.2f".format(intensity)}:$seed:${"%.2f".format(fontScale)}"
    textureCache[key]?.let { return it }
    val alpha = GrungeTexture.alphaMask(width, height, intensity, seed)
    val pixels = IntArray(alpha.size) { i -> (alpha[i] shl 24) or 0x00FFFFFF }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    val image = bitmap.asImageBitmap()
    textureCache[key] = image
    return image
}

@Composable
fun currentFontScale(): Float = LocalDensity.current.fontScale
