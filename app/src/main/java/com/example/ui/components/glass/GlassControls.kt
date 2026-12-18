package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassFabBorderDark
import com.example.ui.theme.GlassFabBorderLight
import com.example.ui.theme.GlassFabSurfaceDark
import com.example.ui.theme.GlassFabSurfaceLight
import com.example.ui.theme.GlassSwitchTrackOffDark
import com.example.ui.theme.GlassSwitchTrackOffLight
import com.example.ui.theme.GlassThumbDark
import com.example.ui.theme.GlassThumbLight
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import kotlin.math.roundToInt

enum class GlassButtonVariant {
    PRIMARY,
    TINTED,
    OUTLINE,
    DANGER
}

/**
 * Reusable Liquid Glass Button with specular rim, translucent fill options,
 * minimum 48.dp touch target, and preference-aware spring press physics.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassButtonVariant = GlassButtonVariant.PRIMARY,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = KhataTokens.ControlRadius,
    contentPadding: PaddingValues = PaddingValues(horizontal = KhataTokens.SpacingLg, vertical = KhataTokens.SpacingMd),
    leadingIcon: ImageVector? = null,
    iconContentDescription: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit
) {
    val khataColors = LocalKhataColors.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val resolvedContainer = containerColor ?: when (variant) {
        GlassButtonVariant.PRIMARY -> MaterialTheme.colorScheme.primary
        GlassButtonVariant.TINTED -> khataColors.effectiveGlassCardSurface
        GlassButtonVariant.OUTLINE -> khataColors.effectiveGlassCardSurface.copy(
            alpha = if (khataColors.isDark) 0.56f else 0.78f
        )
        GlassButtonVariant.DANGER -> MaterialTheme.colorScheme.error
    }
    val resolvedContent = contentColor ?: when (variant) {
        GlassButtonVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        GlassButtonVariant.TINTED -> MaterialTheme.colorScheme.primary
        GlassButtonVariant.OUTLINE -> MaterialTheme.colorScheme.onSurface
        GlassButtonVariant.DANGER -> MaterialTheme.colorScheme.onError
    }
    val resolvedBorderTop = borderColor ?: when (variant) {
        GlassButtonVariant.PRIMARY -> Color.White.copy(alpha = if (khataColors.isDark) 0.34f else 0.28f)
        GlassButtonVariant.TINTED -> khataColors.glassBorderTop
        GlassButtonVariant.OUTLINE -> khataColors.glassBorderTop
        GlassButtonVariant.DANGER -> Color.White.copy(alpha = 0.28f)
    }
    val resolvedBorderBottom = borderColor?.copy(alpha = 0.45f) ?: when (variant) {
        GlassButtonVariant.PRIMARY -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        GlassButtonVariant.TINTED -> khataColors.glassBorderBottom
        GlassButtonVariant.OUTLINE -> khataColors.glassBorderBottom
        GlassButtonVariant.DANGER -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
    }
    val borderBrush = remember(resolvedBorderTop, resolvedBorderBottom) {
        Brush.linearGradient(
            colors = listOf(resolvedBorderTop, resolvedBorderBottom),
            start = Offset.Zero,
            end = Offset(420f, 160f)
        )
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (enabled) resolvedContainer else resolvedContainer.copy(alpha = 0.45f),
        contentColor = if (enabled) resolvedContent else resolvedContent.copy(alpha = 0.52f),
        border = BorderStroke(KhataTokens.CardBorderWidth, borderBrush),
        tonalElevation = 0.dp,
        shadowElevation = if (variant == GlassButtonVariant.PRIMARY && enabled) 4.dp else 0.dp,
        modifier = modifier
            .heightIn(min = KhataTokens.ButtonHeight)
            .pressScale(interactionSource)
    ) {
        Row(
            modifier = Modifier
                .liquidGlassRefraction(
                    highlightTop = if (variant == GlassButtonVariant.PRIMARY || variant == GlassButtonVariant.DANGER) {
                        Color.White.copy(alpha = 0.45f)
                    } else {
                        khataColors.glassHighlightTop
                    },
                    highlightBottom = khataColors.glassHighlightBottom,
                    isDark = khataColors.isDark
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = iconContentDescription,
                    modifier = Modifier.size(KhataTokens.IconSizeSm)
                )
                Spacer(Modifier.width(KhataTokens.SpacingSm))
            }
            content()
        }
    }
}

/**
 * Reusable Liquid Glass IconButton maintaining an accessible 48.dp touch target
 * while framing an inner translucent frosted glass orb/tile.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checked: Boolean = false,
    visualSize: Dp = 40.dp,
    shape: Shape = CircleShape,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val khataColors = LocalKhataColors.current
    val bg = containerColor ?: when {
        checked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
        else -> khataColors.effectiveGlassCardSurface
    }
    val fg = contentColor ?: when {
        checked -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val rimTop = borderColor ?: khataColors.glassBorderTop
    val rimBottom = borderColor?.copy(alpha = 0.4f) ?: khataColors.glassBorderBottom

    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource, pressedScale = 0.90f)
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(shape)
                .background(if (enabled) bg else bg.copy(alpha = 0.45f))
                .border(
                    width = KhataTokens.CardBorderWidth,
                    brush = Brush.linearGradient(listOf(rimTop, rimBottom)),
                    shape = shape
                )
                .liquidGlassRefraction(
                    highlightTop = khataColors.glassHighlightTop,
                    highlightBottom = khataColors.glassHighlightBottom,
                    isDark = khataColors.isDark,
                    rimHighlightFraction = 0.72f
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) fg else fg.copy(alpha = 0.45f),
                modifier = Modifier.size(KhataTokens.IconMd)
            )
        }
    }
}

/**
 * Apple Liquid Glass inspired capsule switch with smooth spring physics,
 * translucent recessed track, glowing luminous glass thumb, and 48.dp touch target.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedTrackColor: Color? = null
) {
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val offTrack = uncheckedTrackColor ?: if (khataColors.isDark) GlassSwitchTrackOffDark else GlassSwitchTrackOffLight
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> offTrack.copy(alpha = 0.45f)
            checked -> checkedTrackColor
            else -> offTrack
        },
        animationSpec = KhataMotion.tweenSpec(animPrefs, 190, essential = true),
        label = "glassSwitchTrack"
    )

    val thumbOffsetFraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (!animPrefs.allowEssentialMotion) {
            androidx.compose.animation.core.snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            KhataMotion.pressSpring(animPrefs)
        },
        label = "glassSwitchThumbPos"
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && animPrefs.allowDecorativeMotion) 29.dp else 24.dp,
        animationSpec = KhataMotion.tweenSpec(animPrefs, 130, essential = true),
        label = "glassSwitchThumbWidth"
    )

    val trackW = 52.dp
    val trackH = 30.dp
    val thumbH = 24.dp
    val innerPad = 3.dp
    val density = LocalDensity.current
    val maxTravelPx = remember(density, thumbWidth) {
        with(density) { (trackW - innerPad * 2 - thumbWidth).toPx() }
    }

    val thumbColor = if (khataColors.isDark) GlassThumbDark else GlassThumbLight
    val rimColor = if (checked) Color.White.copy(alpha = 0.42f) else khataColors.glassBorderTop

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
            .alpha(if (enabled) 1f else 0.56f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(trackW)
                .height(trackH)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, rimColor, CircleShape)
                .padding(innerPad),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((maxTravelPx * thumbOffsetFraction).roundToInt(), 0)
                    }
                    .width(thumbWidth)
                    .height(thumbH)
                    .shadow(
                        elevation = if (enabled) 3.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = khataColors.glassShadow,
                        spotColor = khataColors.glassShadow
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                thumbColor,
                                thumbColor.copy(alpha = 0.90f)
                            )
                        )
                    )
                    .border(0.75.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            )
        }
    }
}

/**
 * Translucent Liquid Glass status/metric badge with luminous border and high-contrast label.
 */
@Composable
fun GlassBadge(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    borderColor: Color = color.copy(alpha = 0.24f),
    cornerRadius: Dp = KhataTokens.BadgeRadius
) {
    val khataColors = LocalKhataColors.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = shape,
        border = BorderStroke(0.8.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .liquidGlassRefraction(
                    highlightTop = khataColors.glassHighlightTop.copy(alpha = 0.35f),
                    highlightBottom = Color.Transparent,
                    isDark = khataColors.isDark,
                    rimHighlightFraction = 0.65f
                )
                .padding(horizontal = KhataTokens.SpacingSm, vertical = KhataTokens.SpacingXs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating Liquid Glass Search Bar with translucent frosted fill, refractive rim,
 * accessible 48.dp clear action, and optional trailing filter slot.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = KhataTokens.CardRadius,
    trailingActions: (@Composable () -> Unit)? = null
) {
    val khataColors = LocalKhataColors.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val borderBrush = remember(khataColors.glassBorderTop, khataColors.glassBorderBottom) {
        Brush.linearGradient(listOf(khataColors.glassBorderTop, khataColors.glassBorderBottom))
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(KhataTokens.IconMd)
            )
        },
        trailingIcon = if (query.isNotEmpty() || trailingActions != null) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    trailingActions?.invoke()
                }
            }
        } else null,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = khataColors.effectiveGlassCardSurface,
            unfocusedContainerColor = khataColors.effectiveGlassCardSurface,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(KhataTokens.CardBorderWidth, borderBrush, shape)
            .clip(shape)
            .liquidGlassRefraction(
                highlightTop = khataColors.glassHighlightTop,
                highlightBottom = khataColors.glassHighlightBottom,
                isDark = khataColors.isDark
            )
    )
}

/**
 * Reusable Liquid Glass Slider with translucent recessed track, active gradient fill,
 * and luminous refracting glass thumb pill with accessible 48.dp touch height.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    var isDragging by remember { mutableStateOf(false) }

    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalizedTarget = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            androidx.compose.animation.core.snap()
        } else {
            KhataMotion.tweenSpec(animPrefs, 140, essential = true)
        },
        label = "glassSliderFraction"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging && animPrefs.allowDecorativeMotion) 1.16f else 1f,
        animationSpec = KhataMotion.pressSpring(animPrefs),
        label = "glassSliderThumbScale"
    )

    fun quantize(rawNormalized: Float): Float {
        val clamped = rawNormalized.coerceIn(0f, 1f)
        val stepped = if (steps > 0) {
            val divisions = steps + 1
            (clamped * divisions).roundToInt().toFloat() / divisions
        } else {
            clamped
        }
        return valueRange.start + stepped * span
    }

    val trackBg = if (khataColors.isDark) GlassSwitchTrackOffDark else GlassSwitchTrackOffLight
    val thumbColor = if (khataColors.isDark) GlassThumbDark else GlassThumbLight

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KhataTokens.MinTouchTarget)
            .alpha(if (enabled) 1f else 0.50f)
            .semantics {
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps
                )
                if (enabled) {
                    setProgress { target ->
                        onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = if (size.width > 0) offset.x / size.width.toFloat() else 0f
                    onValueChange(quantize(frac))
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = if (size.width > 0) change.position.x / size.width.toFloat() else 0f
                        onValueChange(quantize(frac))
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val thumbW = 28.dp
        val thumbH = 20.dp
        val trackH = 8.dp
        val density = LocalDensity.current
        val totalPx = with(density) { maxWidth.toPx() }
        val thumbWPx = with(density) { thumbW.toPx() }
        val travelPx = (totalPx - thumbWPx).coerceAtLeast(0f)

        // Recessed translucent glass track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackH)
                .clip(CircleShape)
                .background(trackBg)
                .border(0.75.dp, khataColors.glassBorderTop.copy(alpha = 0.55f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceAtLeast(0.02f))
                    .height(trackH)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accentColor.copy(alpha = 0.80f), accentColor)
                        )
                    )
            )
        }

        // Luminous glass pill thumb
        Box(
            modifier = Modifier
                .offset { IntOffset((travelPx * animatedFraction).roundToInt(), 0) }
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .width(thumbW)
                .height(thumbH)
                .shadow(4.dp, CircleShape, ambientColor = khataColors.glassShadow, spotColor = khataColors.glassShadow)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(thumbColor, thumbColor.copy(alpha = 0.88f)))
                )
                .border(1.dp, Color.White.copy(alpha = 0.90f), CircleShape)
        )
    }
}

/**
 * Floating Liquid Glass Action Button supporting both compact icon FAB (text == null)
 * and extended glass pill FAB (text != null) with bounded blur backing on API 31+
 * and crisp specular rim.
 */
@Composable
fun GlassFAB(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    containerColor: Color? = null,
    contentColor: Color = Color.White,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(KhataTokens.HeroRadius),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val khataColors = LocalKhataColors.current
    val fabSurface = containerColor ?: if (khataColors.isDark) GlassFabSurfaceDark else GlassFabSurfaceLight
    val fabRim = borderColor ?: if (khataColors.isDark) GlassFabBorderDark else GlassFabBorderLight
    val borderBrush = remember(fabRim, khataColors.glassBorderBottom) {
        Brush.linearGradient(
            colors = listOf(fabRim, khataColors.glassBorderBottom.copy(alpha = 0.6f))
        )
    }

    BoundedGlassBackdropBox(
        shape = shape,
        fillColor = fabSurface,
        border = BorderStroke(1.dp, borderBrush),
        blurRadius = 12.dp,
        shadowElevation = 8.dp,
        shadowColor = khataColors.heroShadow,
        isDark = true,
        highlightTop = Color.White.copy(alpha = 0.55f),
        highlightBottom = Color.Transparent,
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.92f)
            .semantics(mergeDescendants = true) {}
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = Color.Transparent,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = if (text == null) {
                Modifier.size(56.dp)
            } else {
                Modifier.heightIn(min = 52.dp)
            }
        ) {
            if (text == null) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        modifier = Modifier.size(KhataTokens.IconLg)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
