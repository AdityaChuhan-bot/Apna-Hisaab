package com.example.ui.components.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/**
 * Lightweight native Canvas optical primitives modeled on AndroidLiquidGlass
 * (`LiquidSlider` / `LiquidToggle` / `LiquidBottomTabs` perimeter refraction physics).
 *
 * Uses symmetric double-wall glass bezels and subtle left/right edge chromatic dispersion
 * when dragged — with zero bright overhead light dome, zero white spotlight above the bar,
 * and zero expensive GPU RenderEffect offscreen passes so controls stay silky 60–120fps
 * on Android 7 (API 24) through Android 16 (API 36).
 */
internal object GlassLensOptics {

    /**
     * Draws a crisp translucent recessed glass channel with a subtle symmetric hairline border.
     */
    fun DrawScope.drawRecessedGlassTrack(
        topLeft: Offset = Offset.Zero,
        trackSize: Size = size,
        cornerRadiusPx: Float,
        baseColor: Color,
        isDark: Boolean
    ) {
        val r = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        drawRoundRect(
            color = baseColor,
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r
        )

        // Subtle uniform glass-wall rim for crisp figure/ground separation
        drawRoundRect(
            color = if (isDark) Color(0x2ADCE9FC) else Color(0x220F1F3D),
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r,
            style = Stroke(width = 0.8.dp.toPx())
        )
    }

    /**
     * Draws an AndroidLiquidGlass-inspired refractive capsule lens:
     * - At rest ([lensClarity] near 0f): frosted translucent glass pill with symmetric double-wall bezel.
     * - Pressed/dragged ([lensClarity] near 1f): smoothly turns crystal-clear so the magnified track
     *   [underlay] bends visibly inside the glass droplet, framed by subtle symmetric left/right edge
     *   chromatic dispersion (zero overhead spotlight glare!).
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

        // Subtle symmetric chromatic dispersion strictly on the LEFT and RIGHT curved glass walls
        // while pressed/dragged (no light sitting on top of the bar!).
        if (c > 0.08f) {
            val dispersionBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = (if (isDark) 0.28f else 0.20f) * c),
                    Color.Transparent,
                    Color.Transparent,
                    Color(0xFFA78BFA).copy(alpha = (if (isDark) 0.24f else 0.17f) * c)
                ),
                startX = topLeft.x,
                endX = topLeft.x + lensSize.width
            )
            drawRoundRect(
                brush = dispersionBrush,
                topLeft = Offset(topLeft.x + 1.dp.toPx(), topLeft.y + 1.dp.toPx()),
                size = Size(
                    (lensSize.width - 2.dp.toPx()).coerceAtLeast(1f),
                    (lensSize.height - 2.dp.toPx()).coerceAtLeast(1f)
                ),
                cornerRadius = CornerRadius(
                    (cornerRadiusPx - 1.dp.toPx()).coerceAtLeast(0f),
                    (cornerRadiusPx - 1.dp.toPx()).coerceAtLeast(0f)
                ),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Symmetric inner glass-thickness bevel ring (gives authentic capsule depth without top glare)
        val innerInset = 1.25.dp.toPx()
        val innerBevelColor = if (isDark) {
            Color(0xFFDCE9FC).copy(alpha = lerp(0.08f, 0.22f, c))
        } else {
            Color(0xFF334155).copy(alpha = lerp(0.05f, 0.11f, c))
        }
        drawRoundRect(
            color = innerBevelColor,
            topLeft = Offset(topLeft.x + innerInset, topLeft.y + innerInset),
            size = Size(
                (lensSize.width - innerInset * 2f).coerceAtLeast(1f),
                (lensSize.height - innerInset * 2f).coerceAtLeast(1f)
            ),
            cornerRadius = CornerRadius(
                (cornerRadiusPx - innerInset).coerceAtLeast(0f),
                (cornerRadiusPx - innerInset).coerceAtLeast(0f)
            ),
            style = Stroke(width = 0.7.dp.toPx())
        )

        // Clean uniform outer perimeter border
        val borderColor = if (isDark) {
            Color(0xFFDCE9FC).copy(alpha = lerp(0.24f, 0.36f, c))
        } else {
            Color(0xFF0F1F3D).copy(alpha = lerp(0.14f, 0.22f, c))
        }
        drawRoundRect(
            color = borderColor,
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = r,
            style = Stroke(width = 0.9.dp.toPx())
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
        val restAlpha = if (isDark) 0.88f else 0.95f
        val clearAlpha = if (isDark) 0.20f else 0.22f
        val fillAlpha = lerp(restAlpha, clearAlpha, clarity)
        val baseColor = if (isDark) Color(0xFF283A56) else Color(0xFFFDFEFF)

        drawRoundRect(
            color = baseColor.copy(alpha = fillAlpha),
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = cornerRadius
        )

        if (tintColor.alpha > 0.001f) {
            val tintScale = lerp(1.0f, 0.58f, clarity)
            drawRoundRect(
                color = tintColor.copy(alpha = tintColor.alpha * tintScale),
                topLeft = topLeft,
                size = lensSize,
                cornerRadius = cornerRadius
            )
        }
    }

    /**
     * Draws a clean satin active liquid fill along a slider or switch track
     * with no white reflection bar along the top edge.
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
            color = accentColor.copy(alpha = if (isDark) 0.94f else 0.96f),
            topLeft = topLeft,
            size = fillSize,
            cornerRadius = r
        )
    }

    internal fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction
}
