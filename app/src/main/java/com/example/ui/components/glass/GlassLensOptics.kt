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
 * Native Canvas optical drawing primitives for true Apple Liquid Glass-inspired
 * sliders, switches, segmented controls, and floating navigation indicators.
 *
 * Works smoothly from Android 7 (API 24) through Android 16 (API 36) using
 * GPU-friendly clipped radial/linear gradients, Fresnel rims, chromatic edge
 * dispersion, and specular caustic arcs with zero shader crashes or blur halo artifacts.
 */
internal object GlassLensOptics {

    /**
     * Draws a recessed carved-glass track channel with subtle top inner shadow,
     * translucent body, bottom lip highlight, and crisp outer hairline border.
     */
    fun DrawScope.drawRecessedGlassTrack(
        topLeft: Offset = Offset.Zero,
        trackSize: Size = size,
        cornerRadiusPx: Float,
        baseColor: Color,
        isDark: Boolean
    ) {
        val r = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        // Base translucent glass body
        drawRoundRect(
            color = baseColor,
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r
        )

        // Inner top shadow (carved recessed channel depth)
        val innerShadowAlpha = if (isDark) 0.42f else 0.16f
        val innerBottomLipAlpha = if (isDark) 0.16f else 0.62f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Black.copy(alpha = innerShadowAlpha),
                    0.42f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = innerBottomLipAlpha)
                ),
                startY = topLeft.y,
                endY = topLeft.y + trackSize.height
            ),
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r
        )

        // Subtle outer bevel border (darker top, brighter bottom lip)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isDark) Color.Black.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.12f),
                    if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.85f)
                ),
                startY = topLeft.y,
                endY = topLeft.y + trackSize.height
            ),
            topLeft = topLeft,
            size = trackSize,
            cornerRadius = r,
            style = Stroke(width = 0.85.dp.toPx())
        )
    }

    /**
     * Draws an optical Liquid Glass droplet/capsule lens:
     * - When [lensClarity] is 0f (at rest), renders a refined translucent milky-crystal capsule
     *   with a curved specular dome, bottom caustic bounce, and crisp Fresnel rim.
     * - When [lensClarity] approaches 1f (pressed/dragging), morphs into a crystal-clear
     *   refracting glass bubble exposing any magnified underlying graphics drawn inside [underlay].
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

        // 1. Subtle chromatic/caustic outer halo when lifted into clear glass lens
        if (c > 0.02f) {
            drawRoundRect(
                color = if (isDark) Color(0xFF7AA7E8).copy(alpha = 0.16f * c) else Color(0xFF0F1F3D).copy(alpha = 0.09f * c),
                topLeft = Offset(topLeft.x - 1.dp.toPx() * c, topLeft.y + 1.5.dp.toPx() * c),
                size = Size(lensSize.width + 2.dp.toPx() * c, lensSize.height + 2.dp.toPx() * c),
                cornerRadius = CornerRadius(cornerRadiusPx + 1.dp.toPx() * c, cornerRadiusPx + 1.dp.toPx() * c)
            )
        }

        // 2. Clipped optical interior
        clipPath(clip) {
            // Optional magnified underlay drawn inside the clear glass droplet
            if (underlay != null && c > 0.01f) {
                underlay()
            }

            // Glass body fill: frosted translucent white/tinted at rest -> ultra-clear glass when dragged
            val restTopAlpha = if (isDark) 0.88f else 0.96f
            val restMidAlpha = if (isDark) 0.72f else 0.88f
            val restBottomAlpha = if (isDark) 0.64f else 0.82f

            val clearTopAlpha = if (isDark) 0.24f else 0.34f
            val clearMidAlpha = if (isDark) 0.06f else 0.08f
            val clearBottomAlpha = if (isDark) 0.20f else 0.26f

            val topA = lerp(restTopAlpha, clearTopAlpha, c)
            val midA = lerp(restMidAlpha, clearMidAlpha, c)
            val botA = lerp(restBottomAlpha, clearBottomAlpha, c)

            val baseGlassWhite = if (isDark) Color(0xFFF1F6FF) else Color.White
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to baseGlassWhite.copy(alpha = topA),
                        0.46f to baseGlassWhite.copy(alpha = midA),
                        1.0f to baseGlassWhite.copy(alpha = botA)
                    ),
                    startY = topLeft.y,
                    endY = topLeft.y + lensSize.height
                ),
                topLeft = topLeft,
                size = lensSize,
                cornerRadius = r
            )

            // Optional subtle semantic tint (e.g., emerald/red in transaction tab bar)
            if (tintColor.alpha > 0.001f) {
                val tintScale = lerp(1.0f, 0.52f, c)
                drawRoundRect(
                    color = tintColor.copy(alpha = tintColor.alpha * tintScale),
                    topLeft = topLeft,
                    size = lensSize,
                    cornerRadius = r
                )
            }

            // Inner lens curvature darkening along vertical edges (meniscus refraction thickness)
            val edgeAlpha = lerp(if (isDark) 0.14f else 0.07f, if (isDark) 0.30f else 0.19f, c)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0A162C).copy(alpha = edgeAlpha),
                        0.16f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to Color(0xFF0A162C).copy(alpha = edgeAlpha)
                    ),
                    startX = topLeft.x,
                    endX = topLeft.x + lensSize.width
                ),
                topLeft = topLeft,
                size = lensSize,
                cornerRadius = r
            )

            // Glossy top-left curved specular dome reflection
            val specHeight = lensSize.height * 0.44f
            val specPadX = lensSize.width * 0.14f
            val specAlpha = lerp(if (isDark) 0.48f else 0.90f, if (isDark) 0.65f else 0.96f, c)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = specAlpha),
                        Color.White.copy(alpha = 0.0f)
                    ),
                    startY = topLeft.y + 1.2.dp.toPx(),
                    endY = topLeft.y + 1.2.dp.toPx() + specHeight
                ),
                topLeft = Offset(topLeft.x + specPadX, topLeft.y + 1.2.dp.toPx()),
                size = Size((lensSize.width - specPadX * 2f).coerceAtLeast(2f), specHeight),
                cornerRadius = CornerRadius(specHeight * 0.5f, specHeight * 0.5f)
            )

            // Opposing internal bottom caustic bounce light (hallmark of thick curved glass)
            val bounceHeight = lensSize.height * 0.24f
            val bouncePadX = lensSize.width * 0.22f
            val bounceAlpha = lerp(0.18f, if (isDark) 0.44f else 0.62f, c)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFD8ECFF).copy(alpha = bounceAlpha)
                    ),
                    startY = topLeft.y + lensSize.height - bounceHeight - 1.dp.toPx(),
                    endY = topLeft.y + lensSize.height - 1.dp.toPx()
                ),
                topLeft = Offset(topLeft.x + bouncePadX, topLeft.y + lensSize.height - bounceHeight - 1.dp.toPx()),
                size = Size((lensSize.width - bouncePadX * 2f).coerceAtLeast(2f), bounceHeight),
                cornerRadius = CornerRadius(bounceHeight * 0.5f, bounceHeight * 0.5f)
            )

            // Subtle prismatic chromatic inner rim (cool cyan top-left, soft mint/warm bottom-right)
            if (c > 0.04f) {
                val inset = 1.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF7DD3FC).copy(alpha = 0.55f * c),
                            0.35f to Color.White.copy(alpha = 0.35f * c),
                            0.65f to Color.Transparent,
                            1.0f to Color(0xFF6EE7B7).copy(alpha = 0.42f * c)
                        ),
                        start = topLeft,
                        end = Offset(topLeft.x + lensSize.width, topLeft.y + lensSize.height)
                    ),
                    topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                    size = Size((lensSize.width - inset * 2f).coerceAtLeast(2f), (lensSize.height - inset * 2f).coerceAtLeast(2f)),
                    cornerRadius = CornerRadius((cornerRadiusPx - inset).coerceAtLeast(0f), (cornerRadiusPx - inset).coerceAtLeast(0f)),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
        }

        // 3. Outer subtle contact ring for definition over bright light surfaces
        drawRoundRect(
            color = if (isDark) Color.Black.copy(alpha = lerp(0.32f, 0.48f, c)) else Color(0xFF0F1F3D).copy(alpha = lerp(0.11f, 0.18f, c)),
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = r,
            style = Stroke(width = 0.9.dp.toPx())
        )

        // 4. Crisp outer Fresnel luminous rim (bright top-left specular arc + cool bottom-right glint)
        val rimStroke = lerp(1.0.dp.toPx(), 1.35.dp.toPx(), c)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = lerp(0.92f, 0.98f, c)),
                    0.38f to Color.White.copy(alpha = lerp(0.32f, 0.20f, c)),
                    0.72f to Color(0xFFC8E4FF).copy(alpha = lerp(0.36f, 0.46f, c)),
                    1.0f to Color.White.copy(alpha = lerp(0.75f, 0.90f, c))
                ),
                start = topLeft,
                end = Offset(topLeft.x + lensSize.width, topLeft.y + lensSize.height)
            ),
            topLeft = topLeft,
            size = lensSize,
            cornerRadius = r,
            style = Stroke(width = rimStroke)
        )
    }

    /**
     * Draws a glossy active liquid fill bar with leading caustic glow and crisp top specular highlight.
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
        val lighterAccent = Color(
            red = (accentColor.red + 0.18f).coerceAtMost(1f),
            green = (accentColor.green + 0.20f).coerceAtMost(1f),
            blue = (accentColor.blue + 0.22f).coerceAtMost(1f),
            alpha = accentColor.alpha
        )

        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.88f),
                    accentColor,
                    lighterAccent
                ),
                startX = topLeft.x,
                endX = topLeft.x + fillSize.width
            ),
            topLeft = topLeft,
            size = fillSize,
            cornerRadius = r
        )

        // Internal glossy top sheen running along the liquid column
        val sheenH = (fillSize.height * 0.46f).coerceAtLeast(1.5f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.40f else 0.50f),
                    Color.Transparent
                ),
                startY = topLeft.y,
                endY = topLeft.y + sheenH
            ),
            topLeft = topLeft,
            size = Size(fillSize.width, sheenH),
            cornerRadius = r
        )
    }

    internal fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction
}
