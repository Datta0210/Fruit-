package com.example.ui.stage

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import com.example.data.BlendyCatalog
import kotlin.math.min

data class StageMetrics(
    val viewportWidthPx: Float,
    val viewportHeightPx: Float,
    val viewportWidthDp: Float,
    val viewportHeightDp: Float,
    val density: Float,
    val isMobile: Boolean,
    val uDp: Float,
    val uPx: Float,
    val nDp: Float,
    val fyDp: Float,
    val frameWidthPx: Float,
    val frameHeightPx: Float,
    val frameLeftPx: Float,
    val frameTopPx: Float
) {
    companion object {
        fun calculate(
            viewportWidthPx: Float,
            viewportHeightPx: Float,
            density: Float
        ): StageMetrics {
            val safeDensity = density.coerceAtLeast(0.5f)
            val widthDp = viewportWidthPx / safeDensity
            val heightDp = viewportHeightPx / safeDensity
            val isMobile = widthDp <= 820f || heightDp > widthDp

            val uDp: Float
            val fyDp: Float
            val nDp: Float

            if (isMobile) {
                val availableHeight = (heightDp - 200f).coerceAtLeast(180f)
                uDp = min(widthDp / 640f, availableHeight / 620f).coerceAtLeast(0.15f)
                fyDp = 8f
                nDp = 1f
            } else {
                val desktopUnit = min(
                    widthDp / BlendyCatalog.DESIGN_WIDTH,
                    heightDp / BlendyCatalog.DESIGN_HEIGHT
                ).coerceAtLeast(0.15f)
                uDp = desktopUnit
                fyDp = 0f
                nDp = desktopUnit.coerceIn(0.5f, 1.3f)
            }

            val uPx = uDp * safeDensity
            val fyPx = fyDp * safeDensity
            val frameWidthPx = BlendyCatalog.DESIGN_WIDTH * uPx
            val frameHeightPx = BlendyCatalog.DESIGN_HEIGHT * uPx
            val frameLeftPx = viewportWidthPx / 2f - (BlendyCatalog.DESIGN_WIDTH / 2f) * uPx
            val frameTopPx = viewportHeightPx / 2f - (BlendyCatalog.DESIGN_HEIGHT / 2f) * uPx + fyPx

            return StageMetrics(
                viewportWidthPx = viewportWidthPx,
                viewportHeightPx = viewportHeightPx,
                viewportWidthDp = widthDp,
                viewportHeightDp = heightDp,
                density = safeDensity,
                isMobile = isMobile,
                uDp = uDp,
                uPx = uPx,
                nDp = nDp,
                fyDp = fyDp,
                frameWidthPx = frameWidthPx,
                frameHeightPx = frameHeightPx,
                frameLeftPx = frameLeftPx,
                frameTopPx = frameTopPx
            )
        }
    }
}

data class FlavourWordLayout(
    val fontSizeDesign: Float,
    val letterSpacingEm: Float,
    val baselineDesignY: Float
)

object FlavourWordCalculator {
    private const val DEFAULT_FONT_SIZE = 445f
    private const val DEFAULT_LETTER_SPACING = 0.005f
    private const val TIGHT_LETTER_SPACING = -0.035f
    private const val DESKTOP_LONG_THRESHOLD = 1330f
    private const val DESKTOP_TIGHT_MAX_WIDTH = 1400f
    private const val CAP_LINE_CENTER_Y = 403.5f
    private const val POPPINS_CAP_HEIGHT_RATIO = 0.698f

    fun compute(
        word: String,
        metrics: StageMetrics,
        poppinsBold: Typeface?
    ): FlavourWordLayout {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = poppinsBold ?: Typeface.DEFAULT_BOLD
            textSize = 100f
        }
        val bounds = Rect()

        paint.letterSpacing = DEFAULT_LETTER_SPACING
        paint.getTextBounds(word, 0, word.length, bounds)
        val inkAt100Default = bounds.width().toFloat().coerceAtLeast(1f)
        val isLongWord = inkAt100Default * (DEFAULT_FONT_SIZE / 100f) > DESKTOP_LONG_THRESHOLD

        val letterSpacingEm: Float
        val fontSizeDesign: Float

        if (!metrics.isMobile) {
            if (!isLongWord) {
                letterSpacingEm = DEFAULT_LETTER_SPACING
                fontSizeDesign = DEFAULT_FONT_SIZE
            } else {
                letterSpacingEm = TIGHT_LETTER_SPACING
                paint.letterSpacing = TIGHT_LETTER_SPACING
                paint.getTextBounds(word, 0, word.length, bounds)
                val inkAt100Tight = bounds.width().toFloat().coerceAtLeast(1f)
                fontSizeDesign = min(DEFAULT_FONT_SIZE, DESKTOP_TIGHT_MAX_WIDTH * (100f / inkAt100Tight))
            }
        } else {
            val visibleMaxInk = min(
                BlendyCatalog.DESIGN_WIDTH,
                metrics.viewportWidthDp / metrics.uDp
            ) * 0.92f
            letterSpacingEm = if (isLongWord) TIGHT_LETTER_SPACING else DEFAULT_LETTER_SPACING
            paint.letterSpacing = letterSpacingEm
            paint.getTextBounds(word, 0, word.length, bounds)
            val inkAt100 = bounds.width().toFloat().coerceAtLeast(1f)
            fontSizeDesign = min(DEFAULT_FONT_SIZE, visibleMaxInk * (100f / inkAt100))
        }

        val baselineDesignY = CAP_LINE_CENTER_Y + POPPINS_CAP_HEIGHT_RATIO * fontSizeDesign / 2f

        return FlavourWordLayout(
            fontSizeDesign = fontSizeDesign,
            letterSpacingEm = letterSpacingEm,
            baselineDesignY = baselineDesignY
        )
    }
}
