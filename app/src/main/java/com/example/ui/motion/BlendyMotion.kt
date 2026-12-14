package com.example.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

data class LayerOffsetsPx(
    val word: Float = 0f,
    val shadow: Float = 0f,
    val bottle: Float = 0f,
    val fruit: Float = 0f,
    val corner: Float = 0f
) {
    companion object {
        val Zero = LayerOffsetsPx()

        fun uniform(offsetPx: Float): LayerOffsetsPx = LayerOffsetsPx(
            word = offsetPx,
            shadow = offsetPx,
            bottle = offsetPx,
            fruit = offsetPx,
            corner = offsetPx
        )

        fun parallax(progress: Float, direction: Int, frameWidthPx: Float): LayerOffsetsPx {
            val remaining = (1f - progress).coerceIn(0f, 1f)
            val base = direction * remaining * frameWidthPx
            return LayerOffsetsPx(
                word = base * BlendyMotion.FACTOR_WORD,
                shadow = base * BlendyMotion.FACTOR_SHADOW,
                bottle = base * BlendyMotion.FACTOR_BOTTLE,
                fruit = base * BlendyMotion.FACTOR_FRUIT,
                corner = base * BlendyMotion.FACTOR_CORNER
            )
        }
    }
}

object BlendyMotion {
    const val TRANSITION_DURATION_MS = 970L
    const val OPENING_SLIDE_DURATION_MS = 900
    const val OPENING_UI_DURATION_MS = 1000
    const val OPENING_FAILSAFE_MS = 3000L
    const val UNDERLINE_DURATION_MS = 600
    const val AUTOPLAY_INTERVAL_MS = 2600L
    const val INTERACTION_PAUSE_MS = 6000L

    // Exact parallax factors from Section 7.5 & Section 8
    const val FACTOR_WORD = 0.40f
    const val FACTOR_SHADOW = 0.30f
    const val FACTOR_BOTTLE = 0.15f
    const val FACTOR_FRUIT = 0.55f
    const val FACTOR_CORNER = 0.75f

    // Exact outgoing drift factor from Section 7.4
    const val OUTGOING_DRIFT_FACTOR = 0.14f

    // Opening UI stagger delays (ms) from Section 8
    const val DELAY_LOGO_MS = 250L
    const val DELAY_TABS_MS = 330L
    const val DELAY_ACCOUNT_MS = 410L
    const val DELAY_PREV_ARROW_MS = 490L
    const val DELAY_SHOP_NOW_MS = 570L
    const val DELAY_NEXT_ARROW_MS = 650L

    val OpeningEasing = CubicBezierEasing(0.22f, 0.8f, 0.3f, 1f)
    val UnderlineEasing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    // Measured coverage table from Section 7.2: t -> c
    private val coverTimes = floatArrayOf(
        0.000f, 0.031f, 0.134f, 0.206f, 0.278f, 0.340f, 0.412f, 0.485f,
        0.546f, 0.583f, 0.620f, 0.690f, 0.790f, 0.850f, 0.930f, 1.000f
    )
    private val coverValues = floatArrayOf(
        0.000f, 0.006f, 0.012f, 0.023f, 0.047f, 0.070f, 0.105f, 0.158f,
        0.246f, 0.550f, 0.825f, 0.900f, 0.940f, 0.956f, 0.975f, 1.000f
    )

    fun cover(t: Float): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        for (i in 0 until coverTimes.lastIndex) {
            val t0 = coverTimes[i]
            val t1 = coverTimes[i + 1]
            if (t <= t1) {
                val k = ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)
                val smooth = k * k * (3f - 2f * k) // smoothstep 3k^2 - 2k^3
                return coverValues[i] + (coverValues[i + 1] - coverValues[i]) * smooth
            }
        }
        return 1f
    }

    /**
     * Exact incoming parallax progress k = easeOutQuad((t - 0.5) / 0.42), clamped to 0..1.
     */
    fun incomingProgress(t: Float): Float {
        val raw = ((t - 0.5f) / 0.42f).coerceIn(0f, 1f)
        val inv = 1f - raw
        return 1f - inv * inv
    }
}

/**
 * Clips the outgoing slide exactly like CSS clip-path:
 * - forward (+1): inset(0 c*100% 0 0) -> right edge sweeps right-to-left
 * - backward (-1): inset(0 0 0 c*100%) -> left edge sweeps left-to-right
 */
class WipeClipShape(
    private val coverage: Float,
    private val forward: Boolean
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val c = coverage.coerceIn(0f, 1f)
        val rect = if (forward) {
            Rect(
                left = 0f,
                top = 0f,
                right = size.width * (1f - c),
                bottom = size.height
            )
        } else {
            Rect(
                left = size.width * c,
                top = 0f,
                right = size.width,
                bottom = size.height
            )
        }
        return Outline.Rectangle(rect)
    }
}
