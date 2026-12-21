package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.glass.GlassLensOptics.drawLiquidGlassLens
import com.example.ui.components.glass.GlassLensOptics.drawRecessedGlassTrack
import com.example.ui.theme.GlassPillIndicatorDark
import com.example.ui.theme.GlassPillIndicatorLight
import com.example.ui.theme.GlassPillTrackDark
import com.example.ui.theme.GlassPillTrackLight
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class GlassNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

@Immutable
data class GlassTabItem(
    val label: String,
    val testTag: String? = null,
    val activeContainerColor: Color? = null,
    val activeContentColor: Color? = null
)

/**
 * Floating translucent Liquid Glass Bottom Navigation bar with bounded frosted backing on API 31+,
 * optical Liquid Glass sliding lens indicator with live horizontal drag-to-slide, specular dome,
 * caustic bounce, Fresnel rim, squash & stretch, icon micro-bounce, and navigationBarsPadding.
 */
@Composable
fun GlassBottomNavigation(
    items: List<GlassNavItem>,
    selectedRoute: String?,
    onSelect: (GlassNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    var dragIndex by remember { mutableStateOf<Float?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }

    val targetIndex = dragIndex ?: selectedIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 130, essential = true)
        } else {
            spring(dampingRatio = 0.72f, stiffness = 430f)
        },
        label = "glassBottomNavIndicator"
    )

    val isMoving = isDragging || abs(animatedIndex - selectedIndex.toFloat()) > 0.04f
    val lensClarity by animateFloatAsState(
        targetValue = if (isMoving && animPrefs.allowDecorativeMotion) 0.78f else 0.16f,
        animationSpec = if (!animPrefs.allowEssentialMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "glassBottomNavLensClarity"
    )
    val stretchFactor by animateFloatAsState(
        targetValue = if (animPrefs.allowDecorativeMotion) {
            val travelVel = abs(animatedIndex - selectedIndex.toFloat()).coerceIn(0f, 0.5f) * 0.08f
            val dragVel = (abs(dragVelocity) / 36f).coerceIn(0f, 0.06f)
            if (isDragging) dragVel else travelVel
        } else {
            0f
        },
        animationSpec = KhataMotion.tweenSpec(animPrefs, 95, essential = true),
        label = "glassBottomNavStretch"
    )

    val dockShape = remember { RoundedCornerShape(30.dp) }
    val indicatorShape = remember { RoundedCornerShape(24.dp) }
    val borderBrush = remember(khataColors.glassBorderTop, khataColors.glassBorderBottom) {
        Brush.linearGradient(
            colors = listOf(khataColors.glassBorderTop, khataColors.glassBorderBottom),
            start = Offset.Zero,
            end = Offset(900f, 180f)
        )
    }
    val indicatorTint = if (khataColors.isDark) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.44f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        BoundedGlassBackdropBox(
            shape = dockShape,
            fillColor = khataColors.effectiveGlassBarSurface,
            border = BorderStroke(0.85.dp, borderBrush),
            blurRadius = 20.dp,
            shadowElevation = 8.dp,
            shadowColor = khataColors.glassShadow,
            isDark = khataColors.isDark,
            highlightTop = khataColors.glassHighlightTop,
            highlightBottom = khataColors.glassHighlightBottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .pointerInput(items, selectedIndex) {
                        if (items.size <= 1) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragVelocity = 0f
                                lastHapticSlot = selectedIndex
                                val slotW = (size.width.toFloat() / items.size).coerceAtLeast(1f)
                                dragIndex = ((offset.x / slotW) - 0.5f).coerceIn(0f, items.lastIndex.toFloat())
                            },
                            onDragCancel = {
                                isDragging = false
                                dragIndex = null
                                dragVelocity = 0f
                            },
                            onDragEnd = {
                                val target = (dragIndex ?: selectedIndex.toFloat())
                                    .roundToInt()
                                    .coerceIn(0, items.lastIndex)
                                isDragging = false
                                dragIndex = null
                                dragVelocity = 0f
                                if (target != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(items[target])
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragVelocity = dragAmount
                                val slotW = (size.width.toFloat() / items.size).coerceAtLeast(1f)
                                val nextFloat = ((change.position.x / slotW) - 0.5f).coerceIn(0f, items.lastIndex.toFloat())
                                dragIndex = nextFloat
                                val nearest = nextFloat.roundToInt().coerceIn(0, items.lastIndex)
                                if (nearest != lastHapticSlot) {
                                    lastHapticSlot = nearest
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
            ) {
                val density = LocalDensity.current
                val pillRadiusPx = with(density) { 22.dp.toPx() }

                // Optical Liquid Glass sliding lens capsule
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { clip = false }
                ) {
                    val slotW = size.width / items.size
                    val centerX = slotW * (animatedIndex + 0.5f)
                    val effW = slotW * (1f + stretchFactor)
                    val effH = size.height * (1f - stretchFactor * 0.25f)
                    val topLeft = Offset(
                        (centerX - effW / 2f).coerceIn(0f, (size.width - effW).coerceAtLeast(0f)),
                        (size.height - effH) / 2f
                    )
                    val lensSize = Size(effW, effH)

                    // Grounded soft shadow beneath the glass pill
                    drawRoundRect(
                        color = khataColors.glassShadow.copy(alpha = if (khataColors.isDark) 0.34f else 0.14f),
                        topLeft = Offset(topLeft.x + 1.dp.toPx(), topLeft.y + 2.dp.toPx()),
                        size = Size((lensSize.width - 2.dp.toPx()).coerceAtLeast(2f), lensSize.height),
                        cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx)
                    )

                    drawLiquidGlassLens(
                        topLeft = topLeft,
                        lensSize = lensSize,
                        cornerRadiusPx = pillRadiusPx,
                        lensClarity = lensClarity,
                        isDark = khataColors.isDark,
                        tintColor = indicatorTint
                    )
                }

                val activeVisualIndex = if (isDragging) {
                    (dragIndex ?: selectedIndex.toFloat()).roundToInt().coerceIn(0, items.lastIndex)
                } else {
                    selectedIndex
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = item.route == selectedRoute
                        val isVisuallyFocused = idx == activeVisualIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val iconScaleState = animateFloatAsState(
                            targetValue = if (isVisuallyFocused && animPrefs.allowDecorativeMotion) 1.12f else 1f,
                            animationSpec = KhataMotion.tabBounceSpring(animPrefs),
                            label = "glassNavScale_${item.route}"
                        )
                        val tintColor by animateColorAsState(
                            targetValue = if (isVisuallyFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = KhataMotion.tweenSpec(animPrefs, 160, essential = true),
                            label = "glassNavTint_${item.route}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(indicatorShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(item)
                                }
                                .pressScale(interactionSource, pressedScale = 0.92f)
                                .semantics { selected = isSelected }
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box {
                                    Icon(
                                        imageVector = if (isVisuallyFocused) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = tintColor,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                val s = iconScaleState.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                    )
                                    if (item.badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-2).dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isVisuallyFocused) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = tintColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Optical Liquid Glass Tab Bar (segmented capsule slider) with a carved recessed glass channel,
 * live horizontal drag-to-slide, and a sliding Liquid Glass lens capsule with specular dome,
 * bottom caustic bounce, chromatic inner Fresnel rim, and velocity squash & stretch.
 * Drop-in enhancement for SingleChoiceSegmentedButtonRow and TabRow.
 */
@Composable
fun GlassTabBar(
    tabs: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 46.dp,
    cornerRadius: Dp = KhataTokens.ControlRadius
) {
    if (tabs.isEmpty()) return
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val clampedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    var dragIndex by remember { mutableStateOf<Float?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var lastHapticTab by remember { mutableIntStateOf(clampedIndex) }

    val targetIndex = dragIndex ?: clampedIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            spring(dampingRatio = 0.70f, stiffness = 450f)
        },
        label = "glassTabIndicator"
    )

    val isMoving = isDragging || abs(animatedIndex - clampedIndex.toFloat()) > 0.04f
    val lensClarity by animateFloatAsState(
        targetValue = if (isMoving && animPrefs.allowDecorativeMotion) 0.78f else 0.12f,
        animationSpec = if (!animPrefs.allowEssentialMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "glassTabLensClarity"
    )
    val stretchFactor by animateFloatAsState(
        targetValue = if (animPrefs.allowDecorativeMotion) {
            val slideVel = abs(animatedIndex - clampedIndex.toFloat()).coerceIn(0f, 0.5f) * 0.09f
            val dragVel = (abs(dragVelocity) / 34f).coerceIn(0f, 0.07f)
            if (isDragging) dragVel else slideVel
        } else {
            0f
        },
        animationSpec = KhataMotion.tweenSpec(animPrefs, 95, essential = true),
        label = "glassTabStretch"
    )

    val outerShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val pillCorner = (cornerRadius - 3.dp).coerceAtLeast(8.dp)
    val pillShape = remember(pillCorner) { RoundedCornerShape(pillCorner) }
    val trackColor = if (khataColors.isDark) GlassPillTrackDark else GlassPillTrackLight
    val defaultPillColor = if (khataColors.isDark) GlassPillIndicatorDark else GlassPillIndicatorLight
    val visualIndex = if (isDragging) {
        (dragIndex ?: clampedIndex.toFloat()).roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        clampedIndex
    }
    val activeTab = tabs[visualIndex]
    val activePillColor by animateColorAsState(
        targetValue = activeTab.activeContainerColor ?: defaultPillColor,
        animationSpec = KhataMotion.tweenSpec(animPrefs, 180, essential = true),
        label = "glassTabPillColor"
    )
    val density = LocalDensity.current
    val outerRadiusPx = with(density) { cornerRadius.toPx() }
    val pillRadiusPx = with(density) { pillCorner.toPx() }
    val padPx = with(density) { 3.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(outerShape)
            .pointerInput(enabled, tabs.size, clampedIndex) {
                if (!enabled || tabs.size <= 1) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragVelocity = 0f
                        lastHapticTab = clampedIndex
                        val slotW = ((size.width - padPx * 2f) / tabs.size).coerceAtLeast(1f)
                        dragIndex = (((offset.x - padPx) / slotW) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                    },
                    onDragCancel = {
                        isDragging = false
                        dragIndex = null
                        dragVelocity = 0f
                    },
                    onDragEnd = {
                        val target = (dragIndex ?: clampedIndex.toFloat())
                            .roundToInt()
                            .coerceIn(0, tabs.lastIndex)
                        isDragging = false
                        dragIndex = null
                        dragVelocity = 0f
                        if (target != clampedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(target)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragVelocity = dragAmount
                        val slotW = ((size.width - padPx * 2f) / tabs.size).coerceAtLeast(1f)
                        val nextFloat = (((change.position.x - padPx) / slotW) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                        dragIndex = nextFloat
                        val nearest = nextFloat.roundToInt().coerceIn(0, tabs.lastIndex)
                        if (nearest != lastHapticTab) {
                            lastHapticTab = nearest
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        val pillHeight = (minHeight - 6.dp).coerceAtLeast(40.dp)

        // Recessed glass channel + sliding optical Liquid Glass lens capsule
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { clip = false }
        ) {
            drawRecessedGlassTrack(
                topLeft = Offset.Zero,
                trackSize = size,
                cornerRadiusPx = outerRadiusPx,
                baseColor = if (enabled) trackColor else trackColor.copy(alpha = 0.55f),
                isDark = khataColors.isDark
            )

            val innerW = (size.width - padPx * 2f).coerceAtLeast(1f)
            val innerH = (size.height - padPx * 2f).coerceAtLeast(1f)
            val slotW = innerW / tabs.size
            val centerX = padPx + slotW * (animatedIndex + 0.5f)
            val effW = slotW * (1f + stretchFactor)
            val effH = innerH * (1f - stretchFactor * 0.25f)
            val lensLeft = (centerX - effW / 2f).coerceIn(padPx, (size.width - padPx - effW).coerceAtLeast(padPx))
            val lensTop = (size.height - effH) / 2f
            val lensSize = Size(effW, effH)

            if (enabled) {
                drawRoundRect(
                    color = khataColors.glassShadow.copy(alpha = if (khataColors.isDark) 0.36f else 0.16f),
                    topLeft = Offset(lensLeft + 1.dp.toPx(), lensTop + 2.dp.toPx()),
                    size = Size((lensSize.width - 2.dp.toPx()).coerceAtLeast(2f), lensSize.height),
                    cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx)
                )
            }

            // Semantic tint (e.g. red/emerald for You Gave / You Got) shows luminously through lens
            val hasCustomTint = activeTab.activeContainerColor != null
            val lensTint = if (hasCustomTint) {
                activePillColor.copy(alpha = if (enabled) 0.72f else 0.42f)
            } else {
                Color.Transparent
            }
            drawLiquidGlassLens(
                topLeft = Offset(lensLeft, lensTop),
                lensSize = lensSize,
                cornerRadiusPx = pillRadiusPx,
                lensClarity = if (enabled) lensClarity else 0.08f,
                isDark = khataColors.isDark,
                tintColor = lensTint
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == clampedIndex
                val isFocused = index == visualIndex
                val interactionSource = remember { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (isFocused) {
                        tab.activeContentColor ?: MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = KhataMotion.tweenSpec(animPrefs, 150, essential = true),
                    label = "glassTabTextColor_$index"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = pillHeight)
                        .clip(pillShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                        .pressScale(interactionSource, pressedScale = 0.96f)
                        .semantics { selected = isSelected }
                        .then(if (tab.testTag != null) Modifier.testTag(tab.testTag) else Modifier)
                        .padding(horizontal = KhataTokens.SpacingSm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Reusable Liquid Glass Top Toolbar with frosted translucent backing, specular top rim,
 * subtle bottom refractive hairline divider, optional back navigation, and flexible title slot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassToolbar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val khataColors = LocalKhataColors.current
    val barColor = khataColors.effectiveGlassBarSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barColor)
            .drawBehind {
                drawLine(
                    color = khataColors.glassHighlightTop.copy(alpha = if (khataColors.isDark) 0.10f else 0.30f),
                    start = Offset(0f, 0.5f),
                    end = Offset(size.width, 0.5f),
                    strokeWidth = 0.85.dp.toPx()
                )
            }
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                if (titleContent != null) {
                    titleContent()
                } else {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .then(
                                if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            )
        )
        HorizontalDivider(
            thickness = KhataTokens.DividerThickness,
            color = khataColors.glassBorderBottom.copy(alpha = if (khataColors.isDark) 0.55f else 0.38f)
        )
    }
}
