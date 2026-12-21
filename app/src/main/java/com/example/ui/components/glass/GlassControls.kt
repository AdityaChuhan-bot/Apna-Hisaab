package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.glass.GlassLensOptics.drawActiveLiquidFill
import com.example.ui.components.glass.GlassLensOptics.drawLiquidGlassLens
import com.example.ui.components.glass.GlassLensOptics.drawRecessedGlassTrack
import com.example.ui.theme.GlassFabBorderDark
import com.example.ui.theme.GlassFabBorderLight
import com.example.ui.theme.GlassFabSurfaceDark
import com.example.ui.theme.GlassFabSurfaceLight
import com.example.ui.theme.GlassSwitchTrackOffDark
import com.example.ui.theme.GlassSwitchTrackOffLight
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import kotlin.math.abs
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
 * Apple Liquid Glass inspired capsule switch supporting both tap and live horizontal
 * drag-to-slide. Features a recessed carved-glass track, glossy active liquid fill,
 * and a glass droplet thumb that morphs into a crystal-clear refracting magnifying
 * lens on press or drag, with velocity-driven squash & stretch and a 48.dp touch target.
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

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    val targetFraction = dragFraction ?: if (checked) 1f else 0f
    val thumbOffsetFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 460f)
        },
        label = "glassSwitchThumbPos"
    )

    val isLensActive = enabled && (isPressed || isDragging) && animPrefs.allowDecorativeMotion
    val lensClarity by animateFloatAsState(
        targetValue = if (isLensActive) 1f else 0f,
        animationSpec = if (!animPrefs.allowEssentialMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "glassSwitchLensClarity"
    )

    val squashFactor by animateFloatAsState(
        targetValue = if (isDragging && animPrefs.allowDecorativeMotion) {
            (abs(dragVelocity) / 28f).coerceIn(0f, 0.08f)
        } else {
            0f
        },
        animationSpec = KhataMotion.tweenSpec(animPrefs, 100, essential = true),
        label = "glassSwitchSquash"
    )

    val offTrack = uncheckedTrackColor ?: if (khataColors.isDark) GlassSwitchTrackOffDark else GlassSwitchTrackOffLight
    val baseTrackColor = if (enabled) offTrack else offTrack.copy(alpha = 0.45f)

    val trackW = 54.dp
    val trackH = 30.dp
    val innerPad = 3.dp
    val restThumbW = 24.dp
    val restThumbH = 24.dp
    val lensThumbW = 36.dp
    val lensThumbH = 28.dp
    val density = LocalDensity.current
    val trackWPx = remember(density) { with(density) { trackW.toPx() } }
    val trackHPx = remember(density) { with(density) { trackH.toPx() } }
    val innerPadPx = remember(density) { with(density) { innerPad.toPx() } }
    val travelPx = remember(density) { (trackWPx - innerPadPx * 2f - with(density) { restThumbW.toPx() }).coerceAtLeast(1f) }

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
            .pointerInput(enabled, checked) {
                if (!enabled) return@pointerInput
                var currentFrac = if (checked) 1f else 0f
                var lastDragDelta = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        currentFrac = if (checked) 1f else 0f
                        dragFraction = currentFrac
                        lastDragDelta = 0f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragCancel = {
                        isDragging = false
                        dragFraction = null
                        dragVelocity = 0f
                    },
                    onDragEnd = {
                        val finalChecked = when {
                            lastDragDelta > 4f -> true
                            lastDragDelta < -4f -> false
                            else -> currentFrac >= 0.5f
                        }
                        isDragging = false
                        dragFraction = null
                        dragVelocity = 0f
                        if (finalChecked != checked) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(finalChecked)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        lastDragDelta = dragAmount
                        dragVelocity = dragAmount
                        currentFrac = (currentFrac + dragAmount / travelPx).coerceIn(0f, 1f)
                        dragFraction = currentFrac
                    }
                )
            }
            .alpha(if (enabled) 1f else 0.56f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(trackW + 10.dp)
                .height(trackH + 10.dp)
                .graphicsLayer { clip = false }
        ) {
            val trackLeft = (size.width - trackWPx) / 2f
            val trackTop = (size.height - trackHPx) / 2f
            val trackSize = Size(trackWPx, trackHPx)
            val trackRadius = trackHPx / 2f

            // Helper to render track + glossy active liquid fill
            fun drawSwitchTrack(activeFrac: Float) {
                val trackTint = lerpColor(baseTrackColor, checkedTrackColor, activeFrac * 0.25f)
                drawRecessedGlassTrack(
                    topLeft = Offset(trackLeft, trackTop),
                    trackSize = trackSize,
                    cornerRadiusPx = trackRadius,
                    baseColor = trackTint,
                    isDark = khataColors.isDark
                )
                if (activeFrac > 0.01f && enabled) {
                    val fillW = GlassLensOptics.lerp(trackHPx * 0.7f, trackWPx, activeFrac).coerceAtMost(trackWPx)
                    drawActiveLiquidFill(
                        topLeft = Offset(trackLeft, trackTop),
                        fillSize = Size(fillW, trackHPx),
                        cornerRadiusPx = trackRadius,
                        accentColor = checkedTrackColor.copy(alpha = (0.35f + 0.65f * activeFrac).coerceIn(0f, 1f)),
                        isDark = khataColors.isDark
                    )
                }
            }

            drawSwitchTrack(thumbOffsetFraction)

            // Compute droplet lens dimensions & center along track travel
            val baseThumbW = GlassLensOptics.lerp(restThumbW.toPx(), lensThumbW.toPx(), lensClarity)
            val baseThumbH = GlassLensOptics.lerp(restThumbH.toPx(), lensThumbH.toPx(), lensClarity)
            val effW = baseThumbW * (1f + squashFactor)
            val effH = baseThumbH * (1f - squashFactor * 0.6f)
            val restCenterMin = trackLeft + innerPadPx + restThumbW.toPx() / 2f
            val centerX = restCenterMin + travelPx * thumbOffsetFraction
            val centerY = size.height / 2f - 1.dp.toPx() * lensClarity
            val lensTopLeft = Offset(centerX - effW / 2f, centerY - effH / 2f)
            val lensSize = Size(effW, effH)
            val lensRadius = effH / 2f

            // Grounded contact shadow beneath the glass droplet
            val shadowDrop = GlassLensOptics.lerp(2.2.dp.toPx(), 4.2.dp.toPx(), lensClarity)
            drawRoundRect(
                color = khataColors.glassShadow.copy(alpha = if (khataColors.isDark) 0.42f else 0.22f),
                topLeft = Offset(lensTopLeft.x + 1.dp.toPx(), lensTopLeft.y + shadowDrop),
                size = Size((lensSize.width - 2.dp.toPx()).coerceAtLeast(2f), lensSize.height),
                cornerRadius = CornerRadius(lensRadius, lensRadius)
            )

            // Optical Liquid Glass droplet thumb with magnified track edge refraction inside
            drawLiquidGlassLens(
                topLeft = lensTopLeft,
                lensSize = lensSize,
                cornerRadiusPx = lensRadius,
                lensClarity = lensClarity,
                isDark = khataColors.isDark,
                underlay = {
                    scale(scaleX = 1.18f, scaleY = 1.28f, pivot = Offset(centerX, size.height / 2f)) {
                        drawSwitchTrack(thumbOffsetFraction)
                    }
                }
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
 * True optical Liquid Glass Slider with a carved recessed glass track, glossy active
 * liquid column fill, recessed step bead dots, and a translucent droplet thumb that
 * morphs into a crystal-clear magnifying lens on press or drag (revealing a vertically
 * magnified view of the track and fill refracted through the glass), chromatic Fresnel rim,
 * velocity squash & stretch, haptic ticks, and an accessible 48.dp touch target.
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
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var lastStepIndex by remember { mutableIntStateOf(-1) }

    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalizedTarget = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            spring(dampingRatio = 0.72f, stiffness = 480f)
        },
        label = "glassSliderFraction"
    )

    val isLensActive = enabled && (isDragging || isPressed) && animPrefs.allowDecorativeMotion
    val lensClarity by animateFloatAsState(
        targetValue = if (isLensActive) 1.0f else 0.14f,
        animationSpec = if (!animPrefs.allowEssentialMotion) {
            snap()
        } else if (isLensActive) {
            spring(dampingRatio = 0.66f, stiffness = 500f)
        } else {
            spring(dampingRatio = 0.76f, stiffness = 420f)
        },
        label = "glassSliderLensClarity"
    )

    val squashFactor by animateFloatAsState(
        targetValue = if (isDragging && animPrefs.allowDecorativeMotion) {
            (abs(dragVelocity) / 26f).coerceIn(0f, 0.09f)
        } else {
            0f
        },
        animationSpec = KhataMotion.tweenSpec(animPrefs, 95, essential = true),
        label = "glassSliderSquash"
    )

    fun quantizeWithStep(rawNormalized: Float): Pair<Float, Int> {
        val clamped = rawNormalized.coerceIn(0f, 1f)
        return if (steps > 0) {
            val divisions = steps + 1
            val idx = (clamped * divisions).roundToInt().coerceIn(0, divisions)
            Pair(valueRange.start + (idx.toFloat() / divisions) * span, idx)
        } else {
            Pair(valueRange.start + clamped * span, -1)
        }
    }

    val trackBg = if (khataColors.isDark) GlassSwitchTrackOffDark else GlassSwitchTrackOffLight

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KhataTokens.MinTouchTarget)
            .alpha(if (enabled) 1f else 0.50f)
            .graphicsLayer { clip = false }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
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
                val edgePadPx = 16.dp.toPx()
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { offset ->
                        val usableW = (size.width - edgePadPx * 2f).coerceAtLeast(1f)
                        val frac = ((offset.x - edgePadPx) / usableW).coerceIn(0f, 1f)
                        val (nextVal, _) = quantizeWithStep(frac)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(nextVal)
                        onValueChangeFinished?.invoke()
                    }
                )
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                val edgePadPx = 16.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragVelocity = 0f
                        val usableW = (size.width - edgePadPx * 2f).coerceAtLeast(1f)
                        val frac = ((offset.x - edgePadPx) / usableW).coerceIn(0f, 1f)
                        val (_, stepIdx) = quantizeWithStep(frac)
                        lastStepIndex = stepIdx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragEnd = {
                        isDragging = false
                        dragVelocity = 0f
                        lastStepIndex = -1
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        dragVelocity = 0f
                        lastStepIndex = -1
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragVelocity = dragAmount
                        val usableW = (size.width - edgePadPx * 2f).coerceAtLeast(1f)
                        val frac = ((change.position.x - edgePadPx) / usableW).coerceIn(0f, 1f)
                        val (nextVal, stepIdx) = quantizeWithStep(frac)
                        if (steps > 0 && stepIdx != lastStepIndex) {
                            lastStepIndex = stepIdx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onValueChange(nextVal)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val trackHPx = with(density) { 8.dp.toPx() }
        val edgePadPx = with(density) { 16.dp.toPx() }
        val restThumbWPx = with(density) { 32.dp.toPx() }
        val restThumbHPx = with(density) { 22.dp.toPx() }
        val lensThumbWPx = with(density) { 48.dp.toPx() }
        val lensThumbHPx = with(density) { 32.dp.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(KhataTokens.MinTouchTarget)
                .graphicsLayer { clip = false }
        ) {
            val centerY = size.height / 2f
            val trackTop = centerY - trackHPx / 2f
            val usableTrackW = (size.width - edgePadPx * 2f).coerceAtLeast(1f)
            val thumbCenterX = edgePadPx + usableTrackW * animatedFraction

            fun drawTrackAndLiquid(fillFraction: Float) {
                val trackRadius = trackHPx / 2f
                drawRecessedGlassTrack(
                    topLeft = Offset(0f, trackTop),
                    trackSize = Size(size.width, trackHPx),
                    cornerRadiusPx = trackRadius,
                    baseColor = trackBg,
                    isDark = khataColors.isDark
                )

                val fillEnd = edgePadPx + usableTrackW * fillFraction
                if (fillEnd > 2f) {
                    drawActiveLiquidFill(
                        topLeft = Offset(0f, trackTop),
                        fillSize = Size(fillEnd.coerceAtMost(size.width), trackHPx),
                        cornerRadiusPx = trackRadius,
                        accentColor = accentColor,
                        isDark = khataColors.isDark
                    )
                }

                // Recessed glass step beads when stepped
                if (steps > 0) {
                    val divisions = steps + 1
                    val dotRadius = 2.dp.toPx()
                    for (i in 0..divisions) {
                        val dotX = edgePadPx + usableTrackW * (i.toFloat() / divisions)
                        val isPassed = dotX <= fillEnd
                        drawCircle(
                            color = if (isPassed) {
                                Color.White.copy(alpha = 0.72f)
                            } else if (khataColors.isDark) {
                                Color.White.copy(alpha = 0.30f)
                            } else {
                                Color(0xFF0F1F3D).copy(alpha = 0.20f)
                            },
                            radius = dotRadius,
                            center = Offset(dotX, centerY)
                        )
                    }
                }
            }

            // Base track + active liquid fill
            drawTrackAndLiquid(animatedFraction)

            // Optical Liquid Glass droplet thumb (magnifies & refracts track when pressed/dragged)
            val rawW = GlassLensOptics.lerp(restThumbWPx, lensThumbWPx, ((lensClarity - 0.14f) / 0.86f).coerceIn(0f, 1f))
            val rawH = GlassLensOptics.lerp(restThumbHPx, lensThumbHPx, ((lensClarity - 0.14f) / 0.86f).coerceIn(0f, 1f))
            val effW = rawW * (1f + squashFactor)
            val effH = rawH * (1f - squashFactor * 0.65f)
            val liftY = GlassLensOptics.lerp(0f, 1.5.dp.toPx(), lensClarity)
            val lensTopLeft = Offset(thumbCenterX - effW / 2f, centerY - effH / 2f - liftY)
            val lensSize = Size(effW, effH)
            val lensRadius = effH / 2f

            // Grounded shadow beneath droplet
            val shadowDrop = GlassLensOptics.lerp(2.5.dp.toPx(), 5.dp.toPx(), lensClarity)
            drawRoundRect(
                color = khataColors.glassShadow.copy(alpha = if (khataColors.isDark) 0.42f else 0.22f),
                topLeft = Offset(lensTopLeft.x + 1.5.dp.toPx(), lensTopLeft.y + shadowDrop),
                size = Size((lensSize.width - 3.dp.toPx()).coerceAtLeast(2f), lensSize.height),
                cornerRadius = CornerRadius(lensRadius, lensRadius)
            )

            drawLiquidGlassLens(
                topLeft = lensTopLeft,
                lensSize = lensSize,
                cornerRadiusPx = lensRadius,
                lensClarity = lensClarity,
                isDark = khataColors.isDark,
                underlay = {
                    scale(scaleX = 1.0f, scaleY = 1.48f, pivot = Offset(thumbCenterX, centerY)) {
                        drawTrackAndLiquid(animatedFraction)
                    }
                }
            )
        }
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
