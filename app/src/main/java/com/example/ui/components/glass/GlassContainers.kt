package com.example.ui.components.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.springScaleEntrance

/**
 * Frosted Liquid Glass Modal Dialog with spring scale entrance, specular rim border,
 * bounded blur backing on Android 12+, and high-contrast readable content.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false)
) {
    val khataColors = LocalKhataColors.current
    val shape = remember { RoundedCornerShape(24.dp) }
    val borderBrush = remember(khataColors.isDark) {
        Brush.linearGradient(
            colors = if (khataColors.isDark) {
                listOf(Color(0x52E4F5EC), Color(0x2E34D399), Color(0x2CE8BA60))
            } else {
                listOf(Color(0xC8FFFFFF), Color(0x4010B981), Color(0x2E145A43))
            },
            start = Offset.Zero,
            end = Offset(720f, 720f)
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        BoundedGlassBackdropBox(
            shape = shape,
            fillColor = khataColors.effectiveGlassSheetSurface.copy(
                alpha = if (khataColors.isDark) 0.90f else 0.92f
            ),
            border = BorderStroke(1.dp, borderBrush),
            shadowElevation = 10.dp,
            shadowColor = khataColors.glassShadow,
            isDark = khataColors.isDark,
            modifier = modifier
                .padding(horizontal = KhataTokens.SpacingLg)
                .widthIn(min = 280.dp, max = 480.dp)
                .springScaleEntrance()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KhataTokens.SpacingXl, vertical = KhataTokens.SpacingXl)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                            icon()
                        }
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingMd))
                }
                if (title != null) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                            ) {
                                title()
                            }
                        }
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingMd))
                }
                if (text != null) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                            text()
                        }
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingXl))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/**
 * Refined Liquid Glass ModalBottomSheet with luminous top caustic rim, translucent frosted sheet fill,
 * sleek drag handle, and built-in navigation bar & IME insets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    topCornerRadius: Dp = KhataTokens.SheetTopRadius,
    content: @Composable ColumnScope.() -> Unit
) {
    val khataColors = LocalKhataColors.current
    val shape = remember(topCornerRadius) {
        RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = shape,
        containerColor = khataColors.effectiveGlassSheetSurface.copy(
            alpha = if (khataColors.isDark) 0.92f else 0.94f
        ),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = if (khataColors.isDark) Color(0x66E4F5EC) else Color(0x40145A43)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF10B981).copy(alpha = if (khataColors.isDark) 0.14f else 0.08f),
                                Color.Transparent,
                                Color.Transparent,
                                Color(0xFFE5B55E).copy(alpha = if (khataColors.isDark) 0.12f else 0.07f)
                            )
                        )
                    )
                }
                .navigationBarsPadding()
                .imePadding(),
            content = content
        )
    }
}

/**
 * Translucent Liquid Glass DropdownMenu with specular border and rounded geometry.
 */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val khataColors = LocalKhataColors.current
    val shape = remember { RoundedCornerShape(KhataTokens.CardRadius) }
    val borderBrush = remember(khataColors.isDark) {
        Brush.linearGradient(
            if (khataColors.isDark) {
                listOf(Color(0x52E4F5EC), Color(0x3034D399), Color(0x28E8BA60))
            } else {
                listOf(Color(0xC8FFFFFF), Color(0x3810B981), Color(0x2C145A43))
            }
        )
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        shape = shape,
        containerColor = khataColors.effectiveGlassSheetSurface.copy(
            alpha = if (khataColors.isDark) 0.90f else 0.92f
        ),
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier,
        content = content
    )
}

/**
 * Styled menu item inside a GlassDropdownMenu preserving standard accessibility and padding.
 */
@Composable
fun GlassDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding
) {
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        contentPadding = contentPadding
    )
}
