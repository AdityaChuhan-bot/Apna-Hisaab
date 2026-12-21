package com.example.ui.components.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/**
 * Lightweight native Canvas drawing primitives for clean, matte-frosted
 * translucent sliders, switches, segmented controls, and navigation pills.
 *
 * Intentionally avoids overhead light domes, white glare bars, rainbow rims,
 * and expensive GPU shaders so controls look crisp, calm, and run at a rock-solid
 * 60–120fps on Android 7 (API 24) through Android 16 (API 36).
 */
internal object GlassLensOptics {

    /**
     * Draws a clean translucent recessed track channel with a subtle uniform hairline border.
     * No overhead glare or bright white bottom lip.
     */
    fun DrawScope.drawRecessedGlassTrack(
        topLeft: Offset = Offset.Zero,
        trackSize: Size = size,
        cornerRadiusPx: Float,
        baseColor: Color,
        isDark: Boolean
    ) {
        val r = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        // Clean uniform translucent channel fill
        drawRoundRect(
            color = baseColor,
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r
        )

        // Very subtle uniform inner border for crisp edge separation
        drawRoundRect(
            color = if (isDark) Color(0x1FDCE9FC) else Color(0x1A0F1F3D),
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r,
            style = Stroke(width = 0.75.dp.toPx())
        )
    }

    /**
     * Draws a refined, glare-free frosted translucent pill/droplet thumb:
     * - At rest ([lensClarity] near 0f): clean soft-frosted translucent capsule with a calm hairline edge.
     * - Pressed/dragged ([lensClarity] near 1f): smoothly turns clearly translucent so the magnified
     *   track [underlay] shows cleanly underneath without any fake white spotlight above it.
     */
    fun DrawScope.drawLiquidGlassLens(
        topLeft: Offset,
        lensSize: Size,
        cornerRadiusPx: Float,
        lensClarity: Float,
        isDark: Boolean,
        tintColor: Color = Color.Transparent,
        underlay: (DrawScope.() -> Unit)? = null
    ) {
        val c = lensClarity.coerceIn(0f, 1f)
        val r = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        if (underlay != null && c > 0.04f) {
            val clip = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = topLeft.x,
                        top = topLeft.y,
                        right = topLeft.x + lensSize.width,
                        bottom = topLeft.y + lensSize.height,
                        cornerRadius = r
                    )
                )
            }
            clipPath(clip) {
                underlay()
                drawLensBody(topLeft, lensSize, r, c, isDark, tintColor)
            }
        } else {
            drawLensBody(topLeft, lensSize, r, c, isDark, tintColor)
        }

        // Single clean uniform hairline border (no bright top spotlight vs dark bottom contrast)
        val borderColor = if (isDark) {
            Color(0xFFDCE9FC).copy(alpha = lerp(0.18f, 0.28f, c))
        } else {
            Color(0xFF0F1F3D).copy(alpha = lerp(0.11f, 0.16f, c))
        }
        drawRoundRect(
            color = borderColor,
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = r,
            style = Stroke(width = 0.85.dp.toPx())
        )
    }

    private fun DrawScope.drawLensBody(
        topLeft: Offset,
        lensSize: Size,
        cornerRadius: CornerRadius,
        clarity: Float,
        isDark: Boolean,
        tintColor: Color
    ) {
        val restAlpha = if (isDark) 0.84f else 0.94f
        val clearAlpha = if (isDark) 0.26f else 0.30f
        val fillAlpha = lerp(restAlpha, clearAlpha, clarity)
        val baseColor = if (isDark) Color(0xFF283852) else Color(0xFFFDFEFF)

        drawRoundRect(
            color = baseColor.copy(alpha = fillAlpha),
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = cornerRadius
        )

        if (tintColor.alpha > 0.001f) {
            val tintScale = lerp(1.0f, 0.65f, clarity)
            drawRoundRect(
                color = tintColor.copy(alpha = tintColor.alpha * tintScale),
                topLeft = topLeft,
                size = lensSize,
                cornerRadius = cornerRadius
            )
        }
    }

    /**
     * Draws a clean, flat satin active fill along a slider or switch track
     * with no bright white reflection bar along the top edge.
     */
    fun DrawScope.drawActiveLiquidFill(
        topLeft: Offset,
        fillSize: Size,
        cornerRadiusPx: Float,
        accentColor: Color,
        isDark: Boolean
    ) {
        if (fillSize.width <= 1f || fillSize.height <= 1f) return
        val r = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        drawRoundRect(
            color = accentColor.copy(alpha = if (isDark) 0.92f else 0.96f),
            topLeft = topLeft,
            size = fillSize,
            cornerRadius = r
        )
    }

    internal fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction
}
