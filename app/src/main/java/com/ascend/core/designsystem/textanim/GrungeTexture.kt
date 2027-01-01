@file:Suppress("MagicNumber", "LongParameterList", "LongMethod")

package com.ascend.core.designsystem.textanim

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Procedural scratch mask for Requiem display titles. Matches the approved
 * `makeErosionTexture` formulas: mostly scratches inside the letters, light mottling,
 * few faint erased patches, and no outline displacement.
 *
 * The returned array is row-major alpha in 0..255, size [width] * [height].
 */
object GrungeTexture {
    fun alphaMask(
        width: Int,
        height: Int,
        intensity: Float,
        seed: Int,
    ): IntArray {
        val w = width.coerceAtLeast(2)
        val h = height.coerceAtLeast(2)
        val i = intensity.coerceIn(0f, 1f)
        val alpha = IntArray(w * h)
        val fbm = Fbm(seed)
        val fbm2 = Fbm(seed + 77)
        val rand = Mulberry32(seed + 999)
        val scale = 0.045f
        for (y in 0 until h) {
            for (x in 0 until w) {
                val n = fbm.sample(x * scale, y * scale)
                val fine = fbm2.sample(x * scale * 3.1f, y * scale * 3.1f)
                var e = 1f
                e *= 1f - (0.03f + 0.07f * i) * (1f - n).pow(1.35f)
                val pitT = 0.70f - 0.16f * i
                if (fine > pitT) {
                    val d = (fine - pitT) / (1f - pitT)
                    e *= 1f - (0.08f + 0.14f * i) * min(1f, d * 1.5f)
                }
                if (rand.next() < 0.002f + 0.006f * i) {
                    e *= 1f - (0.20f + 0.25f * i)
                }
                alpha[y * w + x] = (255f * max(0.08f, e)).roundToInt().coerceIn(0, 255)
            }
        }

        val areaScale = (w * h).toFloat() / (520f * 180f)
        val nScr = ((16 + 54 * i) * areaScale).roundToInt().coerceAtLeast(0)
        repeat(nScr) {
            val x = rand.next() * w
            val y = rand.next() * h
            val len = 8f + rand.next() * 34f
            val ang = (rand.next() - 0.5f) * 0.9f + if (rand.next() < 0.55f) 0f else (PI / 2).toFloat()
            stroke(alpha, w, h, x, y, ang, len, 0.55f + rand.next() * 0.9f, 0.28f + 0.55f * i)
        }
        val nScr2 = ((28 + 80 * i) * areaScale).roundToInt().coerceAtLeast(0)
        repeat(nScr2) {
            val x = rand.next() * w
            val y = rand.next() * h
            val len = 14f + rand.next() * 70f
            val pick = rand.next()
            val baseAng =
                when {
                    pick < 0.35f -> (PI / 2).toFloat()
                    pick < 0.5f -> 0.4f
                    else -> -0.35f
                }
            val ang = (rand.next() - 0.5f) * 1.6f + baseAng
            stroke(alpha, w, h, x, y, ang, len, 0.55f + rand.next() * 1.05f, 0.45f + 0.5f * i)
        }
        val nPatch = ((1 + 3 * i) * areaScale).roundToInt().coerceAtLeast(0)
        repeat(nPatch) {
            val cx = rand.next() * w
            val cy = rand.next() * h
            val rx = 3.5f + rand.next() * 8f
            val ry = 2.2f + rand.next() * 5.5f
            val rot = rand.next() * PI.toFloat()
            punchPatch(alpha, w, h, cx, cy, rx, ry, rot, 0.30f + 0.25f * i, rand)
        }
        return alpha
    }

    private fun stroke(
        alpha: IntArray,
        w: Int,
        h: Int,
        x0: Float,
        y0: Float,
        ang: Float,
        len: Float,
        lineWidth: Float,
        opacity: Float,
    ) {
        val x1 = x0 + cos(ang) * len
        val y1 = y0 + sin(ang) * len
        val steps = max(1, len.roundToInt())
        val radius = max(0.5f, lineWidth / 2f)
        val cut = (opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        for (s in 0..steps) {
            val t = s / steps.toFloat()
            val x = x0 + (x1 - x0) * t
            val y = y0 + (y1 - y0) * t
            stamp(alpha, w, h, x, y, radius, cut)
        }
    }

    private fun punchPatch(
        alpha: IntArray,
        w: Int,
        h: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        rot: Float,
        opacity: Float,
        rand: Mulberry32,
    ) {
        val steps = 9
        val pts =
            Array(steps + 1) { k ->
                val a = (k / steps.toFloat()) * (PI * 2).toFloat()
                val j = 0.62f + rand.next() * 0.7f
                val px = cos(a) * rx * j
                val py = sin(a) * ry * j
                val c = cos(rot)
                val s = sin(rot)
                (cx + px * c - py * s) to (cy + px * s + py * c)
            }
        val minX = pts.minOf { it.first }.toInt().coerceAtLeast(0)
        val maxX = pts.maxOf { it.first }.toInt().coerceAtMost(w - 1)
        val minY = pts.minOf { it.second }.toInt().coerceAtLeast(0)
        val maxY = pts.maxOf { it.second }.toInt().coerceAtMost(h - 1)
        val cut = (opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                if (pointInPoly(x + 0.5f, y + 0.5f, pts)) {
                    val idx = y * w + x
                    alpha[idx] = (alpha[idx] - cut).coerceAtLeast(0)
                }
            }
        }
    }

    private fun stamp(
        alpha: IntArray,
        w: Int,
        h: Int,
        cx: Float,
        cy: Float,
        radius: Float,
        cut: Int,
    ) {
        val minX = (cx - radius).toInt().coerceAtLeast(0)
        val maxX = (cx + radius).toInt().coerceAtMost(w - 1)
        val minY = (cy - radius).toInt().coerceAtLeast(0)
        val maxY = (cy + radius).toInt().coerceAtMost(h - 1)
        val r2 = radius * radius
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val dx = x + 0.5f - cx
                val dy = y + 0.5f - cy
                if (dx * dx + dy * dy <= r2) {
                    val idx = y * w + x
                    alpha[idx] = (alpha[idx] - cut).coerceAtLeast(0)
                }
            }
        }
    }

    private fun pointInPoly(
        x: Float,
        y: Float,
        pts: Array<Pair<Float, Float>>,
    ): Boolean {
        var inside = false
        var j = pts.lastIndex
        for (i in pts.indices) {
            val xi = pts[i].first
            val yi = pts[i].second
            val xj = pts[j].first
            val yj = pts[j].second
            val intersect = ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / ((yj - yi) + 0.00001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}

internal class Mulberry32(seed: Int) {
    private var state = seed

    fun next(): Float {
        state += 0x6D2B79F5
        var t = state
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + ((t xor (t ushr 7)) * (t or 61)))
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toFloat() / 4294967296f
    }
}

internal class Fbm(seed: Int) {
    private val perm = IntArray(512)

    init {
        val p = IntArray(256) { it }
        val rand = Mulberry32(seed)
        for (i in 255 downTo 1) {
            val j = (rand.next() * (i + 1)).toInt().coerceIn(0, i)
            val tmp = p[i]
            p[i] = p[j]
            p[j] = tmp
        }
        for (i in 0 until 512) perm[i] = p[i and 255]
    }

    fun sample(
        x: Float,
        y: Float,
    ): Float {
        var amp = 0.5f
        var freq = 1f
        var sum = 0f
        var norm = 0f
        repeat(4) {
            sum += amp * valueNoise(x * freq, y * freq)
            norm += amp
            amp *= 0.5f
            freq *= 2f
        }
        return (sum / norm).coerceIn(0f, 1f)
    }

    private fun valueNoise(
        x: Float,
        y: Float,
    ): Float {
        val x0 = kotlin.math.floor(x).toInt()
        val y0 = kotlin.math.floor(y).toInt()
        val fx = fade(x - x0)
        val fy = fade(y - y0)
        val v00 = hash(x0, y0)
        val v10 = hash(x0 + 1, y0)
        val v01 = hash(x0, y0 + 1)
        val v11 = hash(x0 + 1, y0 + 1)
        val a = lerp(v00, v10, fx)
        val b = lerp(v01, v11, fx)
        return lerp(a, b, fy)
    }

    private fun hash(
        x: Int,
        y: Int,
    ): Float {
        val n = perm[(x + perm[y and 255]) and 511]
        return n / 255f
    }

    private fun fade(t: Float): Float = t * t * (3f - 2f * t)

    private fun lerp(
        a: Float,
        b: Float,
        t: Float,
    ): Float = a + (b - a) * t
}
