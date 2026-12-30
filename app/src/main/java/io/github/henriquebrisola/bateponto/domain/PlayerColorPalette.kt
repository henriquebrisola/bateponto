package io.github.henriquebrisola.bateponto.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Curated Minimalist Swiss Flat color palette (Proposta 1), dynamic unique color generation
 * for arbitrary player counts, and W3C relative luminance contrast calculation.
 */
object PlayerColorPalette {

    /**
     * Curated flat Material 3 / Swiss colors starting with the 4 hero brand quadrants.
     */
    val curatedColors: List<Long> = listOf(
        0xFFEF5350L, // Coral Red
        0xFF2979FFL, // Cobalt Blue
        0xFFFFCA28L, // Amber Yellow
        0xFF26A69AL, // Emerald Teal
        0xFF7E57C2L, // Vivid Purple
        0xFFFF7043L, // Tangy Orange
        0xFFEC407AL, // Hot Pink
        0xFF9CCC65L, // Fresh Lime
        0xFF26C6DAL, // Sky Cyan
        0xFF5C6BC0L, // Indigo
        0xFF66BB6AL, // Mint Green
        0xFFFFA726L, // Warm Apricot
        0xFF42A5F5L, // Bright Azure
        0xFFAB47BCL, // Berry Orchid
        0xFFD4E157L, // Zesty Citron
        0xFF546E7AL, // Charcoal Slate
    )

    const val LIGHT_CONTENT_ARGB: Long = 0xFFFFFFFFL
    const val DARK_CONTENT_ARGB: Long = 0xFF181A1FL

    private const val GOLDEN_ANGLE = 137.508f

    /**
     * Returns the first unused color from [curatedColors], or dynamically generates
     * a distinct, high-saturation HSL color not present in [usedColors].
     */
    fun nextUniqueColor(usedColors: Set<Long>, seedOffset: Int = 0): Long {
        if (seedOffset == 0) {
            curatedColors.firstOrNull { it !in usedColors }?.let { return it }
        }
        var step = usedColors.size + seedOffset + 1
        while (step < 10_000) {
            val candidate = generateDynamicColor(step)
            if (candidate !in usedColors) {
                return candidate
            }
            step++
        }
        // Unreachable in practice, deterministic fallback
        return hslToArgb((step * GOLDEN_ANGLE) % 360f, 0.72f, 0.50f)
    }

    /**
     * Generates a fresh dynamic color guaranteed not to collide with [usedColors] or [curatedColors].
     */
    fun generateDistinctExtraColor(usedColors: Set<Long>, attemptSeed: Int = 0): Long {
        val excluded = usedColors + curatedColors
        var step = attemptSeed + usedColors.size + 1
        while (step < 10_000) {
            val candidate = generateDynamicColor(step)
            if (candidate !in excluded) {
                return candidate
            }
            step++
        }
        return nextUniqueColor(usedColors, attemptSeed + 1)
    }

    internal fun generateDynamicColor(index: Int): Long {
        val hue = ((index * GOLDEN_ANGLE) + 19f) % 360f
        val tier = index % 3
        val saturation = when (tier) {
            0 -> 0.74f
            1 -> 0.64f
            else -> 0.80f
        }
        val lightness = when (tier) {
            0 -> 0.50f
            1 -> 0.42f
            else -> 0.58f
        }
        return hslToArgb(hue, saturation, lightness)
    }

    /**
     * Returns `true` if dark text ([DARK_CONTENT_ARGB]) should be used on top of [backgroundArgb]
     * to maintain comfortable contrast (WCAG relative luminance).
     */
    fun shouldUseDarkContent(backgroundArgb: Long): Boolean {
        return relativeLuminance(backgroundArgb) > 0.40
    }

    fun contentColorArgb(backgroundArgb: Long): Long {
        return if (shouldUseDarkContent(backgroundArgb)) DARK_CONTENT_ARGB else LIGHT_CONTENT_ARGB
    }

    internal fun relativeLuminance(argb: Long): Double {
        val r = linearizeChannel(((argb shr 16) and 0xFF) / 255.0)
        val g = linearizeChannel(((argb shr 8) and 0xFF) / 255.0)
        val b = linearizeChannel((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearizeChannel(channel: Double): Double {
        return if (channel <= 0.03928) {
            channel / 12.92
        } else {
            ((channel + 0.055) / 1.055).pow(2.4)
        }
    }

    internal fun hslToArgb(hue: Float, saturation: Float, lightness: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val c = (1f - abs(2f * lightness - 1f)) * saturation
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = lightness - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }
}
