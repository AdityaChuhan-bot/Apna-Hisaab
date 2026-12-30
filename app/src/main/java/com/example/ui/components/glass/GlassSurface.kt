package com.example.ui.components.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale

/**
 * Semantic translucency tiers for Apna Hisaab Liquid Glass surfaces.
 */
enum class GlassSurfaceTier {
    /** Light translucent glass for nested rows and inline insets. */
    SUBTLE,

    /** Frosted Liquid Glass card with luminous double-wall bevel and ambient color bleed. */
    FROSTED,

    /** Prominent floating container (bottom dock, dialogs, sheets, FAB). */
    PROMINENT,

    /** Compact pill/chip glass surface. */
    PILL
}

@Immutable
data class GlassSurfaceColors(
    val fill: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val highlightTop: Color,
    val highlightBottom: Color,
    val shadow: Color
)

@Composable
fun rememberGlassSurfaceColors(
    tier: GlassSurfaceTier = GlassSurfaceTier.FROSTED,
    customContainerColor: Color? = null,
    customBorderColor: Color? = null
): GlassSurfaceColors {
    val khataColors = LocalKhataColors.current
    val isDark = khataColors.isDark
    val fill = customContainerColor ?: when (tier) {
        GlassSurfaceTier.SUBTLE -> if (isDark) Color(0xD9161F30) else Color(0xE0FFFFFF)
        GlassSurfaceTier.FROSTED -> if (isDark) Color(0xED151D2C) else Color(0xF0FFFFFF)
        GlassSurfaceTier.PROMINENT -> if (isDark) Color(0xF5111826) else Color(0xF6FFFFFF)
        GlassSurfaceTier.PILL -> if (isDark) Color(0xE61A2438) else Color(0xEBFFFFFF)
    }
    val borderTop = customBorderColor ?: if (isDark) Color(0x40E2E8F0) else Color(0xE0FFFFFF)
    val borderBottom = customBorderColor?.copy(alpha = 0.55f)
        ?: if (isDark) Color(0x3660A5FA) else Color(0x281D4ED8)
    val highlightTop = if (isDark) Color(0x16E2E8F0) else Color(0x30FFFFFF)
    val highlightBottom = if (isDark) Color(0x0E60A5FA) else Color(0x0A1D4ED8)

    return remember(fill, borderTop, borderBottom, highlightTop, highlightBottom, khataColors) {
        GlassSurfaceColors(
            fill = fill,
            borderTop = borderTop,
            borderBottom = borderBottom,
            highlightTop = highlightTop,
            highlightBottom = highlightBottom,
            shadow = khataColors.glassShadow
        )
    }
}

/**
 * Native Compose Liquid Glass surface refraction modifier:
 * Draws a gentle concave frosted glass vertical tint + subtle left/right chromatic prism rim
 * so buttons, badges, search bars, and icon orbs feel genuinely glass-layered on API 24–36
 * without harsh white overhead glare lines.
 */
fun Modifier.liquidGlassRefraction(
    highlightTop: Color,
    highlightBottom: Color,
    isDark: Boolean,
    rimHighlightFraction: Float = 0.84f,
    tintColor: Color = Color.Transparent
): Modifier = this.drawBehind {
    if (tintColor.alpha > 0.001f) {
        drawRect(color = tintColor.copy(alpha = if (isDark) 0.08f else 0.05f))
    }

    val safeTop = if (highlightTop.alpha > 0.001f) highlightTop else if (isDark) Color(0x12E2E8F0) else Color(0x26FFFFFF)
    val safeBottom = if (highlightBottom.alpha > 0.001f) highlightBottom else if (isDark) Color(0x0E60A5FA) else Color(0x0A1D4ED8)
    val endY = (size.height * rimHighlightFraction.coerceIn(0.4f, 1f)).coerceAtLeast(1f)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                safeTop.copy(alpha = (safeTop.alpha * 0.72f).coerceIn(0f, 0.24f)),
                Color.Transparent,
                safeBottom.copy(alpha = (safeBottom.alpha * 0.78f).coerceIn(0f, 0.18f))
            ),
            startY = 0f,
            endY = endY
        )
    )

    // Delicate symmetric left/right prism edge glow (sapphire / soft indigo)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF3B82F6).copy(alpha = if (isDark) 0.08f else 0.04f),
                Color.Transparent,
                Color.Transparent,
                Color(0xFF6366F1).copy(alpha = if (isDark) 0.07f else 0.04f)
            )
        )
    )
}

/**
 * Floating Liquid Glass container for bottom dock, dialogs, dropdowns, and FABs.
 * Combines translucent frosted fill, balanced vertical internal sheen, curved chromatic
 * inner bezel, crisp diagonal border, and soft ambient shadow.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun BoundedGlassBackdropBox(
    shape: Shape,
    fillColor: Color,
    border: BorderStroke?,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    shadowColor: Color = Color.Transparent,
    isDark: Boolean = false,
    highlightTop: Color = Color.Transparent,
    highlightBottom: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val effectiveHighlightTop = if (highlightTop.alpha > 0.001f) {
        highlightTop
    } else {
        if (isDark) Color(0x14E2E8F0) else Color(0x36FFFFFF)
    }
    val effectiveHighlightBottom = if (highlightBottom.alpha > 0.001f) {
        highlightBottom
    } else {
        if (isDark) Color(0x1060A5FA) else Color(0x0D1D4ED8)
    }

    Box(
        modifier = modifier
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillColor, shape)
            .drawBehind {
                // Soft internal Liquid Glass sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(effectiveHighlightTop, Color.Transparent, effectiveHighlightBottom)
                    )
                )
                // Subtle symmetric left/right prism edge glow (sapphire / soft indigo)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF3B82F6).copy(alpha = if (isDark) 0.09f else 0.05f),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xFF6366F1).copy(alpha = if (isDark) 0.08f else 0.04f)
                        )
                    )
                )
            }
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/**
 * Rich translucent Liquid Glass card with luminous diagonal gradient border,
 * soft frosted body depth, double-wall inner bevel ring, subtle edge prism,
 * and spring pressScale interaction.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = KhataTokens.CardRadius,
    contentPadding: Dp = KhataTokens.CardPadding,
    tier: GlassSurfaceTier = GlassSurfaceTier.FROSTED,
    containerColor: Color? = null,
    borderColor: Color? = null,
    shadowElevation: Dp = 1.5.dp,
    enableBoundedBlur: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val khataColors = LocalKhataColors.current
    val isDark = khataColors.isDark
    val glassColors = rememberGlassSurfaceColors(
        tier = tier,
        customContainerColor = containerColor,
        customBorderColor = borderColor
    )
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val borderBrush = remember(glassColors.borderTop, glassColors.borderBottom, isDark) {
        Brush.linearGradient(
            colors = listOf(
                glassColors.borderTop,
                if (isDark) Color(0x2860A5FA) else Color(0x40DBEAFE),
                if (isDark) Color(0x24818CF8) else glassColors.borderBottom
            ),
            start = Offset.Zero,
            end = Offset(720f, 520f)
        )
    }
    val border = remember(borderBrush) { BorderStroke(1.dp, borderBrush) }

    val elevatedModifier = if (shadowElevation > 0.dp) {
        modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = glassColors.shadow,
            spotColor = glassColors.shadow
        )
    } else {
        modifier
    }

    val bodyGradient = remember(glassColors.highlightTop, glassColors.highlightBottom, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                glassColors.highlightTop.copy(alpha = if (isDark) 0.14f else 0.34f),
                Color.Transparent,
                glassColors.highlightBottom.copy(alpha = if (isDark) 0.10f else 0.10f)
            )
        )
    }

    val innerModifier = Modifier
        .drawWithContent {
            // Subtle curved frosted glass depth
            drawRect(brush = bodyGradient)
            // Delicate inner chromatic perimeter bevel
            val inset = 1.dp.toPx()
            val cr = (cornerRadius.toPx() - inset).coerceAtLeast(2f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = if (isDark) 0.12f else 0.07f),
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF6366F1).copy(alpha = if (isDark) 0.10f else 0.06f)
                    )
                ),
                topLeft = Offset(inset, inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 0.8.dp.toPx())
            )
            drawContent()
        }
        .padding(contentPadding)

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = elevatedModifier.pressScale(interactionSource, pressedScale = 0.975f),
            shape = shape,
            color = glassColors.fill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = innerModifier, content = content)
        }
    } else {
        Surface(
            modifier = elevatedModifier,
            shape = shape,
            color = glassColors.fill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = innerModifier, content = content)
        }
    }
}
