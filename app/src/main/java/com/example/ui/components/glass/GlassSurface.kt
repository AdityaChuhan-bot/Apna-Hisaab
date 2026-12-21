package com.example.ui.components.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.SupportsLiquidBlur
import com.example.ui.theme.pressScale

/**
 * Semantic elevation / translucency tiers for Apna Hisaab Liquid Glass surfaces.
 */
enum class GlassSurfaceTier {
    /** Low-overhead subtle glass for dense rows and inline insets. */
    SUBTLE,

    /** Standard frosted translucent card with specular rim & diagonal refraction sheen. */
    FROSTED,

    /** Prominent floating container (dock, toolbar, dialogs, sheets) with bounded blur backing on API 31+. */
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
        GlassSurfaceTier.SUBTLE -> khataColors.effectiveGlassCardSurface.copy(
            alpha = if (SupportsLiquidBlur) (if (khataColors.isDark) 0.44f else 0.50f) else 0.88f
        )
        GlassSurfaceTier.FROSTED -> khataColors.effectiveGlassCardSurface
        GlassSurfaceTier.PROMINENT -> khataColors.effectiveGlassBarSurface
        GlassSurfaceTier.PILL -> khataColors.effectiveGlassCardSurface.copy(
            alpha = if (SupportsLiquidBlur) (if (khataColors.isDark) 0.54f else 0.64f) else 0.92f
        )
    }
    val borderTop = customBorderColor ?: khataColors.glassBorderTop
    val borderBottom = customBorderColor?.copy(alpha = customBorderColor.alpha * 0.48f)
        ?: khataColors.glassBorderBottom

    return remember(fill, borderTop, borderBottom, khataColors) {
        GlassSurfaceColors(
            fill = fill,
            borderTop = borderTop,
            borderBottom = borderBottom,
            highlightTop = khataColors.glassHighlightTop,
            highlightBottom = khataColors.glassHighlightBottom,
            shadow = khataColors.glassShadow
        )
    }
}

/**
 * Draws cached Liquid Glass inner diagonal refraction sheen, soft feathered top caustic rim,
 * delicate frosted edge wash, and subtle bottom-edge depth tint with zero per-frame allocations.
 */
fun Modifier.liquidGlassRefraction(
    highlightTop: Color,
    highlightBottom: Color,
    isDark: Boolean,
    rimHighlightFraction: Float = 0.84f,
    tintColor: Color = Color.Transparent
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) {
        onDrawBehind {}
    } else {
        // Lightened, airy reflections — subtle satin sheen instead of harsh glare
        val topAlpha = if (isDark) 0.08f else 0.24f
        val rimAlpha = if (isDark) 0.18f else 0.42f
        val sheenBrush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to highlightTop.copy(alpha = topAlpha),
                0.42f to Color.Transparent,
                0.76f to Color.Transparent,
                1.0f to highlightBottom
            ),
            start = Offset.Zero,
            end = Offset(w * 0.85f, h)
        )
        // Subtle vertical frosted depth veil (barely brighter at top, clear in middle)
        val frostVeilBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.045f else 0.14f),
                0.35f to Color.Transparent,
                1.0f to (if (tintColor.alpha > 0f) tintColor.copy(alpha = if (isDark) 0.06f else 0.04f) else Color.Transparent)
            ),
            startY = 0f,
            endY = h
        )
        val inset = ((1f - rimHighlightFraction.coerceIn(0.2f, 1f)) * 0.5f)
        val rimBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                highlightTop.copy(alpha = rimAlpha),
                Color.Transparent
            )
        )
        val strokePx = 0.85.dp.toPx()
        val rimStart = Offset(w * inset, strokePx * 0.8f)
        val rimEnd = Offset(w * (1f - inset), strokePx * 0.8f)

        onDrawBehind {
            drawRect(brush = frostVeilBrush)
            drawRect(brush = sheenBrush)
            drawLine(
                brush = rimBrush,
                start = rimStart,
                end = rimEnd,
                strokeWidth = strokePx
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createBoundedBlurEffect(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect {
    return RenderEffect.createBlurEffect(
        radiusPx,
        radiusPx,
        Shader.TileMode.CLAMP
    ).asComposeRenderEffect()
}

/**
 * Bounded background-only frosted glass layer:
 * Applies GPU RenderEffect blur strictly to a clipped tinted backdrop layer on Android 12+ (API 31+)
 * when Reduce Motion is off, while keeping foreground content crisp and 100% legible.
 * On Android 7–11 (API 24–30) or Reduce Motion, uses a zero-blur calibrated translucent fill.
 */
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
    highlightTop: Color = Color.White,
    highlightBottom: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val animPrefs = LocalAnimationPreferences.current
    val density = LocalDensity.current
    val useBoundedBlur = blurRadius > 0.dp && SupportsLiquidBlur && !animPrefs.reduceMotion
    val blurPx = remember(blurRadius, density) { with(density) { blurRadius.toPx() } }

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
    ) {
        // Under-layer: bounded translucent fill (blurred only on this bounded layer when enabled)
        Surface(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (useBoundedBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
                        Modifier.graphicsLayer {
                            renderEffect = createBoundedBlurEffect(blurPx)
                        }
                    } else {
                        Modifier
                    }
                ),
            shape = shape,
            color = fillColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {}

        // Crisp multi-layered glass frosting + lightened specular sheen + hairline border
        val primaryTint = androidx.compose.material3.MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier.matchParentSize(),
            shape = shape,
            color = Color.Transparent,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(
                modifier = Modifier.liquidGlassRefraction(
                    highlightTop = highlightTop,
                    highlightBottom = highlightBottom,
                    isDark = isDark,
                    tintColor = primaryTint
                )
            )
        }

        Box(content = content)
    }
}

/**
 * Reusable, configurable Liquid Glass Card with translucent frosted surface,
 * refractive dual-tone specular border, inner top-left highlight sheen,
 * optional bounded blur (for static hero/summary containers), and spring press feedback.
 */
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
    val borderBrush = remember(glassColors.borderTop, glassColors.borderBottom) {
        Brush.linearGradient(
            colors = listOf(glassColors.borderTop, glassColors.borderBottom),
            start = Offset.Zero,
            end = Offset(620f, 620f)
        )
    }
    val border = remember(borderBrush) {
        BorderStroke(0.85.dp, borderBrush)
    }

    // Soft Material You tonal tint layered into the glass interior
    val primaryTint = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val effectiveShadow = if (shadowElevation > 0.dp) shadowElevation else if (khataColors.isDark) 2.dp else 1.5.dp
    val innerRefractionModifier = Modifier
        .liquidGlassRefraction(
            highlightTop = glassColors.highlightTop,
            highlightBottom = glassColors.highlightBottom,
            isDark = khataColors.isDark,
            tintColor = primaryTint
        )
        .padding(contentPadding)

    val elevatedModifier = if (effectiveShadow > 0.dp) {
        modifier.shadow(
            elevation = effectiveShadow,
            shape = shape,
            ambientColor = glassColors.shadow,
            spotColor = glassColors.shadow
        )
    } else {
        modifier
    }

    if (enableBoundedBlur) {
        val interactionSource = remember { MutableInteractionSource() }
        val clickModifier = if (onClick != null) {
            Modifier.pressScale(interactionSource)
        } else {
            Modifier
        }
        BoundedGlassBackdropBox(
            shape = shape,
            fillColor = glassColors.fill,
            border = border,
            blurRadius = 12.dp,
            shadowElevation = shadowElevation,
            shadowColor = glassColors.shadow,
            isDark = khataColors.isDark,
            highlightTop = glassColors.highlightTop,
            highlightBottom = glassColors.highlightBottom,
            modifier = modifier.then(clickModifier)
        ) {
            if (onClick != null) {
                Surface(
                    onClick = onClick,
                    interactionSource = interactionSource,
                    shape = shape,
                    color = Color.Transparent,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(contentPadding), content = content)
                }
            } else {
                Column(modifier = Modifier.padding(contentPadding), content = content)
            }
        }
    } else if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = elevatedModifier.pressScale(interactionSource),
            shape = shape,
            color = glassColors.fill,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = innerRefractionModifier, content = content)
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
            Column(modifier = innerRefractionModifier, content = content)
        }
    }
}
