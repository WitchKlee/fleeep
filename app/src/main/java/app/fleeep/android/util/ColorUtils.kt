package app.fleeep.android.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object ColorUtils {

    fun parseHexOrNull(hex: String): Int? {
        val cleaned = hex.trim().removePrefix("#")
        val normalized = when (cleaned.length) {
            3 -> cleaned.map { "$it$it" }.joinToString("")
            6 -> cleaned
            8 -> cleaned
            else -> return null
        }
        return try {
            AndroidColor.parseColor("#$normalized")
        } catch (_: Exception) {
            null
        }
    }

    fun parseComposeColor(hex: String, fallback: Color = Color(0xFFCCCCCC)): Color {
        val argb = parseHexOrNull(hex) ?: return fallback
        return Color(argb)
    }

    fun normalizeHex(hex: String): String? {
        val argb = parseHexOrNull(hex) ?: return null
        return String.format("#%06X", 0xFFFFFF and argb)
    }

    fun intToHex(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)

    fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(AndroidColor.red(argb))
        val g = channel(AndroidColor.green(argb))
        val b = channel(AndroidColor.blue(argb))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(hex1: String, hex2: String): Double {
        val c1 = parseHexOrNull(hex1) ?: return 1.0
        val c2 = parseHexOrNull(hex2) ?: return 1.0
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun idealTextColorOn(hex: String): Color {
        val argb = parseHexOrNull(hex) ?: return Color(0xFF111111)
        return if (relativeLuminance(argb) > 0.34) Color(0xFF1A1A1A) else Color(0xFFFAFAFA)
    }

    /**
     * Extracts up to [maxColors] harmonious dominant HEX colors from a Bitmap
     * using lightweight k-means clustering sorted from lightest to darkest (like Fleeep).
     */
    fun extractPaletteFromBitmap(bitmap: Bitmap, maxColors: Int = 5): List<String> {
        val targetSize = 64
        val scale = min(
            1f,
            targetSize.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1)
        )
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)

        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small != bitmap) small.recycle()

        val samples = ArrayList<IntArray>(pixels.size)
        for (p in pixels) {
            if (AndroidColor.alpha(p) < 128) continue
            samples.add(intArrayOf(AndroidColor.red(p), AndroidColor.green(p), AndroidColor.blue(p)))
        }
        if (samples.isEmpty()) return listOf("#ECEAE4", "#CDCFC6", "#A3AB9C", "#66705F", "#2F3530")

        val k = min(maxColors, samples.size).coerceAtLeast(1)
        // Spread initial centroids deterministically using luminance sorting
        samples.sortBy { 0.299 * it[0] + 0.587 * it[1] + 0.114 * it[2] }
        val centroids = Array(k) { i ->
            val idx = ((i + 0.5) * samples.size / k).toInt().coerceIn(0, samples.lastIndex)
            samples[idx].copyOf()
        }

        repeat(8) {
            val sumR = LongArray(k)
            val sumG = LongArray(k)
            val sumB = LongArray(k)
            val counts = IntArray(k)

            for (s in samples) {
                var best = 0
                var bestDist = Int.MAX_VALUE
                for (c in 0 until k) {
                    val dr = s[0] - centroids[c][0]
                    val dg = s[1] - centroids[c][1]
                    val db = s[2] - centroids[c][2]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestDist) {
                        bestDist = d
                        best = c
                    }
                }
                sumR[best] += s[0]
                sumG[best] += s[1]
                sumB[best] += s[2]
                counts[best]++
            }
            for (c in 0 until k) {
                if (counts[c] > 0) {
                    centroids[c][0] = (sumR[c] / counts[c]).toInt()
                    centroids[c][1] = (sumG[c] / counts[c]).toInt()
                    centroids[c][2] = (sumB[c] / counts[c]).toInt()
                }
            }
        }

        // Deduplicate very similar colors and sort from lightest to darkest
        val distinct = mutableListOf<Int>()
        for (c in centroids) {
            val argb = AndroidColor.rgb(c[0], c[1], c[2])
            if (distinct.none { rgbDistance(it, argb) < 28.0 }) {
                distinct.add(argb)
            }
        }
        distinct.sortByDescending { relativeLuminance(it) }
        return distinct.map { intToHex(it) }
    }

    private fun rgbDistance(c1: Int, c2: Int): Double {
        val dr = AndroidColor.red(c1) - AndroidColor.red(c2)
        val dg = AndroidColor.green(c1) - AndroidColor.green(c2)
        val db = AndroidColor.blue(c1) - AndroidColor.blue(c2)
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }

    /**
     * Checks whether a candidate color matches a search filter swatch
     * using HSV hue/saturation/value proximity so color search feels intuitive.
     */
    fun matchesFilterColor(candidateHex: String, filterHex: String): Boolean {
        val c1 = parseHexOrNull(candidateHex) ?: return false
        val c2 = parseHexOrNull(filterHex) ?: return false

        val hsv1 = FloatArray(3)
        val hsv2 = FloatArray(3)
        AndroidColor.colorToHSV(c1, hsv1)
        AndroidColor.colorToHSV(c2, hsv2)

        // Black / dark filter swatch
        if (hsv2[2] < 0.22f) {
            return hsv1[2] < 0.34f && hsv1[1] < 0.45f
        }
        // Warm neutral / beige / grey swatch (#D2C7B8)
        if (hsv2[1] < 0.20f) {
            return hsv1[1] < 0.26f && hsv1[2] in 0.45f..0.96f
        }
        // Brown swatch (#8C5932)
        if (filterHex.equals("#8C5932", ignoreCase = true)) {
            val hueDiff = hueDistance(hsv1[0], hsv2[0])
            return hueDiff <= 24f && hsv1[1] >= 0.22f && hsv1[2] in 0.22f..0.68f
        }
        // Chromatic colors
        val hueDiff = hueDistance(hsv1[0], hsv2[0])
        return hueDiff <= 26f && hsv1[1] >= 0.16f && hsv1[2] >= 0.22f
    }

    private fun hueDistance(h1: Float, h2: Float): Float {
        val d = abs(h1 - h2)
        return min(d, 360f - d)
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format("%d:%02d", m, s)
    }

    fun formatRelativeTime(timestamp: Long): String {
        val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> "${minutes} 分钟前"
            hours < 24 -> "${hours} 小时前"
            days < 30 -> "${days} 天前"
            else -> "${days / 30} 个月前"
        }
    }
}
