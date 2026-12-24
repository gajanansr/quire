package app.quire.android.ui.library

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * The colour a printed cover would be described as.
 *
 * The Library's one coloured area belongs to the book being read, so a book that came
 * with real art has to lend it a colour. Averaging every pixel is the obvious way and
 * gives brown for nearly everything. This finds the hue most of the *coloured* pixels
 * agree on, and then ignores how light or strong it was in print: the result is always
 * deep enough to set white type on, whatever the publisher did.
 */
object CoverTone {

    private const val BUCKETS = 12

    /** A pixel greyer or darker than this has no hue worth counting. */
    private const val MIN_SATURATION = 0.22f
    private const val MIN_VALUE = 0.18f

    /** Fewer coloured pixels than this and the cover is, honestly, black and white. */
    private const val MIN_SHARE = 0.06f

    /**
     * The deep tone for a cover, or null when the cover has no colour to speak of.
     *
     * @param pixels packed ARGB, from a cover already scaled down to a few dozen
     *   pixels a side. More would only make the same answer slower.
     */
    fun of(pixels: IntArray): Color? {
        if (pixels.isEmpty()) return null
        val weight = FloatArray(BUCKETS)
        val hueSum = FloatArray(BUCKETS)
        var coloured = 0

        pixels.forEach { argb ->
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            val hi = max(r, max(g, b))
            val lo = min(r, min(g, b))
            val span = hi - lo
            if (hi < MIN_VALUE || span <= 0f || span / hi < MIN_SATURATION) return@forEach
            coloured++
            val hue = when (hi) {
                r -> ((g - b) / span).mod(6f)
                g -> (b - r) / span + 2f
                else -> (r - g) / span + 4f
            } * 60f
            val bucket = (hue / (360f / BUCKETS)).toInt().coerceIn(0, BUCKETS - 1)
            // Weighted by strength, so a small vivid title outvotes a large faded sky.
            weight[bucket] += span
            hueSum[bucket] += hue * span
        }

        if (coloured < pixels.size * MIN_SHARE) return null
        val best = weight.indices.maxByOrNull { weight[it] } ?: return null
        if (weight[best] <= 0f) return null
        return deep(hueSum[best] / weight[best])
    }

    /** One hue, at the depth the drawn covers use. White on it clears 4.5:1 for every hue. */
    internal fun deep(hue: Float): Color = Color.hsv(hue.mod(360f), 0.46f, 0.36f)
}
