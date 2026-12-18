package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassPillIndicatorBorderDark
import com.example.ui.theme.GlassPillIndicatorBorderLight
import com.example.ui.theme.GlassPillIndicatorDark
import com.example.ui.theme.GlassPillIndicatorLight
import com.example.ui.theme.GlassPillTrackDark
import com.example.ui.theme.GlassPillTrackLight
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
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
 * smooth spring-animated selected capsule indicator, icon micro-bounce, and edge-to-edge navigationBarsPadding.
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

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (!animPrefs.allowEssentialMotion) {
            androidx.compose.animation.core.snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 130, essential = true)
        } else {
            KhataMotion.navScaleSpring(animPrefs)
        },
        label = "glassBottomNavIndicator"
    )

    val dockShape = remember { RoundedCornerShape(28.dp) }
    val indicatorShape = remember { RoundedCornerShape(22.dp) }
    val borderBrush = remember(khataColors.glassBorderTop, khataColors.glassBorderBottom) {
        Brush.linearGradient(
            colors = listOf(khataColors.glassBorderTop, khataColors.glassBorderBottom),
            start = Offset.Zero,
            end = Offset(900f, 180f)
        )
    }

    val indicatorFill = if (khataColors.isDark) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    }
    val indicatorBorder = if (khataColors.isDark) {
        GlassPillIndicatorBorderDark
    } else {
        GlassPillIndicatorBorderLight
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        BoundedGlassBackdropBox(
            shape = dockShape,
            fillColor = khataColors.effectiveGlassBarSurface,
            border = BorderStroke(1.dp, borderBrush),
            blurRadius = 16.dp,
            shadowElevation = 10.dp,
            shadowColor = khataColors.glassShadow,
            isDark = khataColors.isDark,
            highlightTop = khataColors.glassHighlightTop,
            highlightBottom = khataColors.glassHighlightBottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                val density = LocalDensity.current
                val slotWidthDp = maxWidth / items.size
                val slotWidthPx = with(density) { slotWidthDp.toPx() }

                // Sliding frosted liquid capsule behind selected destination
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((slotWidthPx * animatedIndex).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .clip(indicatorShape)
                        .background(indicatorFill)
                        .border(0.8.dp, indicatorBorder, indicatorShape)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.route == selectedRoute
                        val interactionSource = remember { MutableInteractionSource() }
                        val iconScaleState = animateFloatAsState(
                            targetValue = if (isSelected && animPrefs.allowDecorativeMotion) 1.12f else 1f,
                            animationSpec = KhataMotion.tabBounceSpring(animPrefs),
                            label = "glassNavScale_${item.route}"
                        )
                        val tintColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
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
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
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
 * Translucent Liquid Glass Tab Bar (segmented capsule) with smooth spring-animated
 * sliding indicator pill. Drop-in enhancement for SingleChoiceSegmentedButtonRow.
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

    val animatedIndex by animateFloatAsState(
        targetValue = clampedIndex.toFloat(),
        animationSpec = if (!animPrefs.allowEssentialMotion) {
            androidx.compose.animation.core.snap()
        } else if (animPrefs.reduceMotion) {
            KhataMotion.tweenSpec(animPrefs, 120, essential = true)
        } else {
            KhataMotion.navScaleSpring(animPrefs)
        },
        label = "glassTabIndicator"
    )

    val outerShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val pillShape = remember(cornerRadius) { RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(8.dp)) }
    val trackColor = if (khataColors.isDark) GlassPillTrackDark else GlassPillTrackLight
    val defaultPillColor = if (khataColors.isDark) GlassPillIndicatorDark else GlassPillIndicatorLight
    val pillBorderColor = if (khataColors.isDark) GlassPillIndicatorBorderDark else GlassPillIndicatorBorderLight
    val activeTab = tabs[clampedIndex]
    val activePillColor by animateColorAsState(
        targetValue = activeTab.activeContainerColor ?: defaultPillColor,
        animationSpec = KhataMotion.tweenSpec(animPrefs, 180, essential = true),
        label = "glassTabPillColor"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(outerShape)
            .background(if (enabled) trackColor else trackColor.copy(alpha = 0.55f))
            .border(
                width = KhataTokens.CardBorderWidth,
                brush = Brush.linearGradient(listOf(khataColors.glassBorderTop, khataColors.glassBorderBottom)),
                shape = outerShape
            )
            .padding(3.dp)
    ) {
        val density = LocalDensity.current
        val slotWidthDp = maxWidth / tabs.size
        val slotWidthPx = with(density) { slotWidthDp.toPx() }
        val pillHeight = (minHeight - 6.dp).coerceAtLeast(40.dp)

        // Sliding frosted pill indicator
        Box(
            modifier = Modifier
                .offset { IntOffset((slotWidthPx * animatedIndex).roundToInt(), 0) }
                .width(slotWidthDp)
                .height(pillHeight)
                .shadow(
                    elevation = if (enabled) 2.dp else 0.dp,
                    shape = pillShape,
                    ambientColor = khataColors.glassShadow,
                    spotColor = khataColors.glassShadow
                )
                .clip(pillShape)
                .background(if (enabled) activePillColor else activePillColor.copy(alpha = 0.65f))
                .border(0.8.dp, pillBorderColor, pillShape)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == clampedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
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
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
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
                    color = khataColors.glassHighlightTop.copy(alpha = if (khataColors.isDark) 0.18f else 0.60f),
                    start = Offset(0f, 0.5f),
                    end = Offset(size.width, 0.5f),
                    strokeWidth = 1.dp.toPx()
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
