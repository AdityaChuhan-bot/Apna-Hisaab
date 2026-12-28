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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Clean, lightweight floating frosted Bottom Navigation dock with smooth spring-animated
 * translucent pill indicator, horizontal drag-to-slide, zero fake glare lines, and zero blur lag.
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
    var lastHapticSlot by remember { mutableIntStateOf(selectedIndex) }

    val targetIndex = dragIndex ?: selectedIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            spring(dampingRatio = 0.58f, stiffness = 380f)
        },
        label = "glassBottomNavIndicator"
    )
    val baseDragClarity by animateFloatAsState(
        targetValue = if (isDragging) 0.92f else 0.22f,
        animationSpec = if (!animPrefs.allowEssentialMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "glassBottomNavLensClarity"
    )

    val dockShape = remember { RoundedCornerShape(28.dp) }
    val indicatorShape = remember { RoundedCornerShape(22.dp) }
    val borderBrush = remember(khataColors.isDark) {
        Brush.linearGradient(
            if (khataColors.isDark) {
                listOf(Color(0x52E4F5EC), Color(0x3234D399), Color(0x2EE8BA60))
            } else {
                listOf(Color(0xD4FFFFFF), Color(0x3E10B981), Color(0x2A145A43))
            },
            start = Offset.Zero,
            end = Offset(900f, 180f)
        )
    }
    val border = remember(borderBrush) { BorderStroke(1.dp, borderBrush) }
    val dockFill = if (khataColors.isDark) Color(0xC4121D19) else Color(0xCEFFFFFF)
    val indicatorTint = if (khataColors.isDark) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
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
            fillColor = dockFill,
            border = border,
            shadowElevation = 8.dp,
            shadowColor = khataColors.glassShadow,
            isDark = khataColors.isDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .pointerInput(items, selectedIndex) {
                        if (items.size <= 1) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                lastHapticSlot = selectedIndex
                                val slotW = (size.width.toFloat() / items.size).coerceAtLeast(1f)
                                dragIndex = ((offset.x / slotW) - 0.5f).coerceIn(0f, items.lastIndex.toFloat())
                            },
                            onDragCancel = {
                                isDragging = false
                                dragIndex = null
                            },
                            onDragEnd = {
                                val target = (dragIndex ?: selectedIndex.toFloat())
                                    .roundToInt()
                                    .coerceIn(0, items.lastIndex)
                                isDragging = false
                                dragIndex = null
                                if (target != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(items[target])
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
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
                val pillRadiusPx = remember(density) { with(density) { 22.dp.toPx() } }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val slotW = size.width / items.size
                    val baseLeft = (slotW * animatedIndex).coerceIn(0f, (size.width - slotW).coerceAtLeast(0f))
                    val travelFactor = if (animPrefs.allowDecorativeMotion) {
                        (abs(targetIndex - animatedIndex) * 1.4f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // Fluid liquid droplet stretch when sliding fast or dragging
                    val stretchAmount = if (isDragging) 0.10f else travelFactor * 0.14f
                    val pillW = (slotW * (1f + stretchAmount)).coerceAtMost(size.width)
                    val pillH = size.height * (1f - stretchAmount * 0.28f)
                    val centerX = (baseLeft + slotW / 2f).coerceIn(pillW / 2f, (size.width - pillW / 2f).coerceAtLeast(pillW / 2f))
                    val pillTop = (size.height - pillH) / 2f
                    val effectiveClarity = maxOf(baseDragClarity, 0.22f + 0.68f * travelFactor).coerceIn(0f, 0.94f)
                    drawLiquidGlassLens(
                        topLeft = Offset(centerX - pillW / 2f, pillTop),
                        lensSize = Size(pillW, pillH),
                        cornerRadiusPx = pillRadiusPx,
                        lensClarity = effectiveClarity,
                        isDark = khataColors.isDark,
                        tintColor = indicatorTint,
                        showAmbientPrism = true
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
                        val tintColor = if (isVisuallyFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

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
                                .pressScale(interactionSource, pressedScale = 0.94f)
                                .semantics { selected = isSelected }
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box {
                                    val proximity = (1f - abs(animatedIndex - idx)).coerceIn(0f, 1f)
                                    AnimatedGlassNavIcon(
                                        route = item.route,
                                        selected = isVisuallyFocused,
                                        tint = tintColor,
                                        contentDescription = item.label,
                                        iconSize = 26.dp,
                                        proximity = proximity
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
 * Clean, lightweight translucent Tab Bar (segmented capsule) with live horizontal drag-to-slide
 * and a glare-free frosted pill indicator.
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
    var lastHapticTab by remember { mutableIntStateOf(clampedIndex) }

    val targetIndex = dragIndex ?: clampedIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = if (isDragging || !animPrefs.allowEssentialMotion) {
            snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            spring(dampingRatio = 0.60f, stiffness = 400f)
        },
        label = "glassTabIndicator"
    )
    val baseTabClarity by animateFloatAsState(
        targetValue = if (isDragging && enabled) 0.88f else 0.16f,
        animationSpec = if (!animPrefs.allowEssentialMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "glassTabClarity"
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
        animationSpec = KhataMotion.tweenSpec(animPrefs, 150, essential = true),
        label = "glassTabPillColor"
    )
    val density = LocalDensity.current
    val outerRadiusPx = remember(density, cornerRadius) { with(density) { cornerRadius.toPx() } }
    val pillRadiusPx = remember(density, pillCorner) { with(density) { pillCorner.toPx() } }
    val padPx = remember(density) { with(density) { 3.dp.toPx() } }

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
                        lastHapticTab = clampedIndex
                        val slotW = ((size.width - padPx * 2f) / tabs.size).coerceAtLeast(1f)
                        dragIndex = (((offset.x - padPx) / slotW) - 0.5f).coerceIn(0f, tabs.lastIndex.toFloat())
                    },
                    onDragCancel = {
                        isDragging = false
                        dragIndex = null
                    },
                    onDragEnd = {
                        val target = (dragIndex ?: clampedIndex.toFloat())
                            .roundToInt()
                            .coerceIn(0, tabs.lastIndex)
                        isDragging = false
                        dragIndex = null
                        if (target != clampedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(target)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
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

        Canvas(modifier = Modifier.matchParentSize()) {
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
            val lensLeft = (padPx + slotW * animatedIndex).coerceIn(padPx, (size.width - padPx - slotW).coerceAtLeast(padPx))
            val hasCustomTint = activeTab.activeContainerColor != null
            val lensTint = if (hasCustomTint) {
                activePillColor.copy(alpha = if (enabled) 0.85f else 0.45f)
            } else {
                Color.Transparent
            }
            val tabTravel = if (animPrefs.allowDecorativeMotion) {
                (abs(targetIndex - animatedIndex) * 1.4f).coerceIn(0f, 1f)
            } else {
                0f
            }
            val stretch = if (isDragging && enabled) 0.08f else tabTravel * 0.10f
            val effW = (slotW * (1f + stretch)).coerceAtMost(innerW)
            val effH = innerH * (1f - stretch * 0.24f)
            val baseCenter = padPx + slotW * animatedIndex + slotW / 2f
            val clampedCenter = baseCenter.coerceIn(padPx + effW / 2f, (size.width - padPx - effW / 2f).coerceAtLeast(padPx + effW / 2f))
            val lensTop = padPx + (innerH - effH) / 2f
            val effectiveTabClarity = if (enabled) maxOf(baseTabClarity, 0.16f + 0.66f * tabTravel).coerceIn(0f, 0.90f) else 0f
            drawLiquidGlassLens(
                topLeft = Offset(clampedCenter - effW / 2f, lensTop),
                lensSize = Size(effW, effH),
                cornerRadiusPx = pillRadiusPx,
                lensClarity = effectiveTabClarity,
                isDark = khataColors.isDark,
                tintColor = lensTint,
                showAmbientPrism = enabled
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
                val textColor = if (isFocused) {
                    tab.activeContentColor ?: MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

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
 * Clean translucent Top Toolbar with subtle bottom hairline divider and zero top glare lines.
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

    val toolbarFill = if (khataColors.isDark) Color(0xCC121D19) else Color(0xD6FFFFFF)
    val prismHairline = Brush.horizontalGradient(
        colorStops = if (khataColors.isDark) {
            arrayOf(
                0f to Color(0x4734D399),
                0.5f to khataColors.glassBorderBottom,
                1f to Color(0x47E8BA60)
            )
        } else {
            arrayOf(
                0f to Color(0x3D10B981),
                0.5f to khataColors.glassBorderBottom,
                1f to Color(0x3DD99B26)
            )
        }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(toolbarFill)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(KhataTokens.DividerThickness)
                .background(prismHairline)
        )
    }
}
