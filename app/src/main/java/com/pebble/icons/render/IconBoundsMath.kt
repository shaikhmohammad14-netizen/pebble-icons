package com.pebble.icons.render

import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin geometry math for icon layout, aspect-ratio fitting, and launcher safe-zone checks.
 * Shared by IconRenderer, AppScanner, RealApkPackBuilder, and JVM unit tests.
 */
object IconBoundsMath {
    data class RectBounds(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
    }

    /**
     * Standard Android adaptive icon safe zone is the center 66dp of a 108dp canvas (~61.1%),
     * while the visible viewport is the center 72dp of 108dp (~66.7%).
     */
    const val ADAPTIVE_SAFE_ZONE_RATIO = 66f / 108f
    const val ADAPTIVE_VIEWPORT_RATIO = 72f / 108f

    /**
     * Computes a centered fit-inside rectangle preserving exact source aspect ratio (never stretches or crops).
     */
    fun fitCenter(
        srcWidth: Int,
        srcHeight: Int,
        canvasSize: Float,
        insetFraction: Float = 0f,
    ): RectBounds {
        val clampedInset = insetFraction.coerceIn(0f, 0.42f)
        val avail = (canvasSize * (1f - 2f * clampedInset)).coerceAtLeast(1f)
        if (srcWidth <= 0 || srcHeight <= 0) {
            val pad = (canvasSize - avail) / 2f
            return RectBounds(pad, pad, pad + avail, pad + avail)
        }
        val scale = min(avail / srcWidth.toFloat(), avail / srcHeight.toFloat())
        val outW = srcWidth * scale
        val outH = srcHeight * scale
        val left = (canvasSize - outW) / 2f
        val top = (canvasSize - outH) / 2f
        return RectBounds(left, top, left + outW, top + outH)
    }

    /**
     * Computes safe centered draw bounds inside a square centered at (0, 0) for transformed glyphs.
     */
    fun fitCenteredAtOrigin(srcWidth: Int, srcHeight: Int, maxBoxSize: Float): RectBounds {
        val safeBox = max(1f, maxBoxSize)
        if (srcWidth <= 0 || srcHeight <= 0) {
            val half = safeBox / 2f
            return RectBounds(-half, -half, half, half)
        }
        val scale = min(safeBox / srcWidth.toFloat(), safeBox / srcHeight.toFloat())
        val halfW = (srcWidth * scale) / 2f
        val halfH = (srcHeight * scale) / 2f
        return RectBounds(-halfW, -halfH, halfW, halfH)
    }

    /**
     * Returns true if the given bounds sit entirely inside [0, canvasSize] with no edge overflow.
     */
    fun isWithinBounds(bounds: RectBounds, canvasSize: Float, epsilon: Float = 0.01f): Boolean =
        bounds.left >= -epsilon &&
            bounds.top >= -epsilon &&
            bounds.right <= canvasSize + epsilon &&
            bounds.bottom <= canvasSize + epsilon
}
