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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale

/**
 * Semantic translucency tiers for Apna Hisaab frosted glass surfaces.
 */
enum class GlassSurfaceTier {
    /** Very light translucent glass for nested rows and inline insets. */
    SUBTLE,

    /** Standard frosted translucent card with clean uniform hairline border. */
    FROSTED,

    /** Prominent floating container (dock, dialogs, sheets). */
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
    val fill = customContainerColor ?: when (tier) {
        GlassSurfaceTier.SUBTLE -> khataColors.glassSurface.copy(
            alpha = if (khataColors.isDark) 0.56f else 0.62f
        )
        GlassSurfaceTier.FROSTED -> khataColors.glassSurface
        GlassSurfaceTier.PROMINENT -> khataColors.glassBarSurface
        GlassSurfaceTier.PILL -> khataColors.glassSurface.copy(
            alpha = if (khataColors.isDark) 0.66f else 0.72f
        )
    }
    val border = customBorderColor ?: khataColors.glassBorderTop

    return remember(fill, border, khataColors) {
        GlassSurfaceColors(
            fill = fill,
            borderTop = border,
            borderBottom = border,
            highlightTop = Color.Transparent,
            highlightBottom = Color.Transparent,
            shadow = khataColors.glassShadow
        )
    }
}

/**
 * Lightweight neutral modifier kept for API compatibility.
 * Intentionally avoids white glare lines, diagonal corner reflections, or offscreen
 * layer allocations so frosted cards stay crisp, calm, and fast on all devices.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.liquidGlassRefraction(
    highlightTop: Color,
    highlightBottom: Color,
    isDark: Boolean,
    rimHighlightFraction: Float = 0.84f,
    tintColor: Color = Color.Transparent
): Modifier = if (tintColor.alpha > 0.001f) {
    this.background(tintColor.copy(alpha = if (isDark) 0.03f else 0.02f))
} else {
    this
}

/**
 * Lightweight frosted translucent container without fake RenderEffect blur passes.
 * Renders in a single clean GPU pass (zero wasted offscreen blur textures on API 24–36),
 * with crisp rounded clipping, clean uniform hairline border, and subtle elevation shadow
 * strictly when requested.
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
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        content = content
    )
}

/**
 * High-performance translucent frosted GlassCard designed for 60–120fps scrolling.
 * Uses a single Surface pass (zero RenderEffect blur overhead, zero per-row shadow overdraw
 * inside LazyColumns, zero glaring white specular streaks) with a subtle Material You tonal tint
 * and a clean 0.75.dp hairline border.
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
    shadowElevation: Dp = 0.dp,
    enableBoundedBlur: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val khataColors = LocalKhataColors.current
    val glassColors = rememberGlassSurfaceColors(
        tier = tier,
        customContainerColor = containerColor,
        customBorderColor = borderColor
    )
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val border = remember(glassColors.borderTop) {
        BorderStroke(0.75.dp, glassColors.borderTop)
    }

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

    val primaryTint = MaterialTheme.colorScheme.primary
    val subtleTintColor = if (containerColor == null) {
        primaryTint.copy(alpha = if (khataColors.isDark) 0.03f else 0.018f)
    } else {
        Color.Transparent
    }

    val innerModifier = Modifier
        .background(subtleTintColor)
        .padding(contentPadding)

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = elevatedModifier.pressScale(interactionSource, pressedScale = 0.98f),
            shape = shape,
            color = glassColors.fill,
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
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = innerModifier, content = content)
        }
    }
}
