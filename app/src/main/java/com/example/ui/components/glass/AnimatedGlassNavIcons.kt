package com.example.ui.components.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnimationPreferences

/**
 * Pure GPU Canvas animated vector graphics for the floating Liquid Glass navigation slider.
 * Renders crisp, lightweight morphing icons (0 bitmap overhead, 0 recompositions per frame,
 * respects system Reduce Motion / Animations Off).
 */
@Composable
fun AnimatedGlassNavIcon(
    route: String,
    selected: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val animPrefs = LocalAnimationPreferences.current
    val progress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (!animPrefs.allowDecorativeMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.62f, stiffness = 420f)
        },
        label = "navIconMorph_$route"
    )

    val roofPath = remember { Path() }
    val bodyPath = remember { Path() }
    val detailPath = remember { Path() }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val p = progress.coerceIn(0f, 1.15f)
        when (route) {
            "home" -> drawAnimatedHome(p, tint, roofPath, bodyPath)
            "customers" -> drawAnimatedCustomers(p, tint, bodyPath)
            "suppliers" -> drawAnimatedSuppliers(p, tint, roofPath, bodyPath)
            "transactions" -> drawAnimatedTransactions(p, tint, bodyPath, detailPath)
            "settings" -> drawAnimatedMoreGrid(p, tint)
            else -> drawAnimatedMoreGrid(p, tint)
        }
    }
}

private fun DrawScope.drawAnimatedHome(
    progress: Float,
    tint: Color,
    roofPath: Path,
    bodyPath: Path
) {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val strokeW = w * 0.082f
    val roofLift = (1f - p) * (h * 0.025f)

    bodyPath.reset()
    bodyPath.moveTo(w * 0.19f, h * 0.45f)
    bodyPath.lineTo(w * 0.50f, h * 0.19f + roofLift)
    bodyPath.lineTo(w * 0.81f, h * 0.45f)
    bodyPath.lineTo(w * 0.81f, h * 0.82f)
    bodyPath.lineTo(w * 0.19f, h * 0.82f)
    bodyPath.close()

    if (p > 0.02f) {
        drawPath(bodyPath, color = tint.copy(alpha = 0.22f + 0.78f * p))
    }
    drawPath(
        path = bodyPath,
        color = tint,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Animated roof chevron lift
    roofPath.reset()
    roofPath.moveTo(w * 0.10f, h * 0.49f + roofLift)
    roofPath.lineTo(w * 0.50f, h * 0.14f - p * h * 0.02f)
    roofPath.lineTo(w * 0.90f, h * 0.49f + roofLift)
    drawPath(
        path = roofPath,
        color = tint,
        style = Stroke(width = strokeW * (1f + 0.18f * p), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Door cutout / rising doorway
    val doorW = w * (0.20f + 0.03f * p)
    val doorH = h * (0.26f + 0.06f * p)
    val doorColor = if (p > 0.45f) Color.White.copy(alpha = (p - 0.35f).coerceIn(0f, 0.95f)) else tint
    drawRoundRect(
        color = doorColor,
        topLeft = Offset((w - doorW) / 2f, h * 0.82f - doorH),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.28f, doorW * 0.28f),
        style = if (p > 0.45f) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeW * 0.85f)
    )
}

private fun DrawScope.drawAnimatedCustomers(
    progress: Float,
    tint: Color,
    bodyPath: Path
) {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val strokeW = w * 0.08f
    val spread = p * w * 0.04f

    // Secondary person (right, gently slides outward on focus)
    val secHeadCenter = Offset(w * 0.69f + spread, h * 0.33f)
    val secRadius = w * 0.115f
    drawCircle(
        color = tint.copy(alpha = 0.55f + 0.35f * p),
        radius = secRadius,
        center = secHeadCenter,
        style = if (p > 0.5f) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeW * 0.9f)
    )
    bodyPath.reset()
    bodyPath.moveTo(w * 0.58f + spread * 0.5f, h * 0.78f)
    bodyPath.quadraticTo(
        w * 0.69f + spread, h * 0.49f,
        w * 0.89f + spread * 0.5f, h * 0.78f
    )
    if (p > 0.5f) {
        drawPath(bodyPath, color = tint.copy(alpha = 0.65f * p))
    }
    drawPath(
        bodyPath,
        color = tint.copy(alpha = 0.60f + 0.30f * p),
        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Primary person (front, lifts slightly & fills smoothly)
    val lift = p * h * 0.03f
    val primHeadCenter = Offset(w * 0.37f - spread * 0.35f, h * 0.31f - lift)
    val primRadius = w * (0.145f + 0.015f * p)
    if (p > 0.15f) {
        drawCircle(color = tint.copy(alpha = p), radius = primRadius, center = primHeadCenter)
    }
    drawCircle(
        color = tint,
        radius = primRadius,
        center = primHeadCenter,
        style = Stroke(width = strokeW)
    )

    bodyPath.reset()
    bodyPath.moveTo(w * 0.13f, h * 0.82f)
    bodyPath.quadraticTo(
        w * 0.37f - spread * 0.35f, h * (0.46f - 0.04f * p),
        w * 0.62f, h * 0.82f
    )
    if (p > 0.15f) {
        bodyPath.close()
        drawPath(bodyPath, color = tint.copy(alpha = p))
    }
    drawPath(
        bodyPath,
        color = tint,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawAnimatedSuppliers(
    progress: Float,
    tint: Color,
    roofPath: Path,
    bodyPath: Path
) {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val strokeW = w * 0.078f
    val awningDrop = p * h * 0.03f

    // Store walls
    bodyPath.reset()
    bodyPath.moveTo(w * 0.18f, h * 0.48f)
    bodyPath.lineTo(w * 0.18f, h * 0.82f)
    bodyPath.lineTo(w * 0.82f, h * 0.82f)
    bodyPath.lineTo(w * 0.82f, h * 0.48f)
    if (p > 0.25f) {
        drawPath(bodyPath, color = tint.copy(alpha = 0.22f * p))
    }
    drawPath(
        bodyPath,
        color = tint,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Storefront awning canopy unfurls gently downward
    roofPath.reset()
    roofPath.moveTo(w * 0.19f, h * 0.20f)
    roofPath.lineTo(w * 0.81f, h * 0.20f)
    roofPath.lineTo(w * 0.89f, h * (0.43f + awningDrop))
    roofPath.quadraticTo(w * 0.77f, h * (0.52f + awningDrop), w * 0.66f, h * (0.43f + awningDrop))
    roofPath.quadraticTo(w * 0.50f, h * (0.53f + awningDrop), w * 0.34f, h * (0.43f + awningDrop))
    roofPath.quadraticTo(w * 0.23f, h * (0.52f + awningDrop), w * 0.11f, h * (0.43f + awningDrop))
    roofPath.close()

    if (p > 0.12f) {
        drawPath(roofPath, color = tint.copy(alpha = p))
    }
    drawPath(
        roofPath,
        color = tint,
        style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Animated shop counter bar
    val doorW = w * 0.24f
    val doorH = h * (0.20f + 0.04f * p)
    drawRoundRect(
        color = tint,
        topLeft = Offset((w - doorW) / 2f, h * 0.82f - doorH),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.22f, doorW * 0.22f),
        style = if (p > 0.5f) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = strokeW * 0.82f)
    )
}

private fun DrawScope.drawAnimatedTransactions(
    progress: Float,
    tint: Color,
    bodyPath: Path,
    detailPath: Path
) {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val strokeW = w * 0.078f

    // Receipt body with crisp zigzag bottom
    bodyPath.reset()
    bodyPath.moveTo(w * 0.22f, h * 0.15f)
    bodyPath.lineTo(w * 0.78f, h * 0.15f)
    bodyPath.lineTo(w * 0.78f, h * 0.84f)
    bodyPath.lineTo(w * 0.67f, h * 0.76f)
    bodyPath.lineTo(w * 0.56f, h * 0.84f)
    bodyPath.lineTo(w * 0.44f, h * 0.76f)
    bodyPath.lineTo(w * 0.33f, h * 0.84f)
    bodyPath.lineTo(w * 0.22f, h * 0.76f)
    bodyPath.close()

    if (p > 0.12f) {
        drawPath(bodyPath, color = tint.copy(alpha = 0.90f * p))
    }
    drawPath(
        bodyPath,
        color = tint,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Progressive animated ink lines sweeping left -> right
    val lineColor = if (p > 0.52f) Color.White.copy(alpha = 0.96f) else tint
    val line1End = w * (0.58f + 0.10f * p)
    val line2End = w * (0.52f + 0.14f * p)
    val line3End = w * (0.44f + 0.12f * p)
    detailPath.reset()
    detailPath.moveTo(w * 0.33f, h * 0.33f)
    detailPath.lineTo(line1End, h * 0.33f)
    detailPath.moveTo(w * 0.33f, h * 0.49f)
    detailPath.lineTo(line2End, h * 0.49f)
    detailPath.moveTo(w * 0.33f, h * 0.64f)
    detailPath.lineTo(line3End, h * 0.64f)
    drawPath(
        detailPath,
        color = lineColor,
        style = Stroke(width = strokeW * 0.88f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawAnimatedMoreGrid(
    progress: Float,
    tint: Color
) {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val gap = w * (0.09f + 0.02f * p)
    val tile = (w * 0.68f - gap) / 2f
    val startX = (w - (tile * 2f + gap)) / 2f
    val startY = (h - (tile * 2f + gap)) / 2f
    val radius = CornerRadius(tile * (0.28f + 0.18f * p), tile * (0.28f + 0.18f * p))
    val strokeW = w * 0.075f
    val rotationDeg = p * 90f

    rotate(degrees = rotationDeg, pivot = Offset(w / 2f, h / 2f)) {
        val offsets = arrayOf(
            Offset(startX, startY),
            Offset(startX + tile + gap, startY),
            Offset(startX, startY + tile + gap),
            Offset(startX + tile + gap, startY + tile + gap)
        )
        for (i in 0..3) {
            val fillAlpha = if (i == 1) 0.35f + 0.65f * p else p
            if (fillAlpha > 0.08f) {
                drawRoundRect(
                    color = tint.copy(alpha = fillAlpha),
                    topLeft = offsets[i],
                    size = Size(tile, tile),
                    cornerRadius = radius
                )
            }
            drawRoundRect(
                color = tint,
                topLeft = offsets[i],
                size = Size(tile, tile),
                cornerRadius = radius,
                style = Stroke(width = strokeW)
            )
        }
    }
}

/**
 * Animated Checkmark <-> Dash morph graphic drawn inside the GlassSwitch liquid droplet thumb.
 */
internal fun DrawScope.drawAnimatedSwitchGlyph(
    center: Offset,
    glyphRadius: Float,
    fraction: Float,
    tint: Color,
    isDark: Boolean
) {
    val f = fraction.coerceIn(0f, 1f)
    val strokeW = (glyphRadius * 0.34f).coerceAtLeast(1.4.dp.toPx())
    val activeColor = tint.copy(alpha = if (isDark) 0.96f else 0.94f)

    if (f < 0.48f) {
        val dashT = 1f - (f / 0.48f)
        val halfLen = glyphRadius * (0.48f + 0.18f * dashT)
        drawLine(
            color = activeColor.copy(alpha = 0.55f + 0.35f * dashT),
            start = Offset(center.x - halfLen, center.y),
            end = Offset(center.x + halfLen, center.y),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    } else {
        val checkT = ((f - 0.48f) / 0.52f).coerceIn(0f, 1f)
        val p0 = Offset(center.x - glyphRadius * 0.58f, center.y + glyphRadius * 0.02f)
        val p1 = Offset(center.x - glyphRadius * 0.14f, center.y + glyphRadius * 0.48f)
        val p2 = Offset(center.x + glyphRadius * 0.62f, center.y - glyphRadius * 0.42f)

        val seg1 = (checkT * 2f).coerceIn(0f, 1f)
        val seg1End = Offset(
            p0.x + (p1.x - p0.x) * seg1,
            p0.y + (p1.y - p0.y) * seg1
        )
        drawLine(color = activeColor, start = p0, end = seg1End, strokeWidth = strokeW, cap = StrokeCap.Round)

        if (checkT > 0.5f) {
            val seg2 = ((checkT - 0.5f) * 2f).coerceIn(0f, 1f)
            val seg2End = Offset(
                p1.x + (p2.x - p1.x) * seg2,
                p1.y + (p2.y - p1.y) * seg2
            )
            drawLine(color = activeColor, start = p1, end = seg2End, strokeWidth = strokeW, cap = StrokeCap.Round)
        }
    }
}

/**
 * Animated dual liquid-droplet grip chevrons inside the GlassSlider thumb that
 * expand and brighten smoothly as the user presses/drags the lens.
 */
internal fun DrawScope.drawAnimatedSliderGrip(
    center: Offset,
    halfHeight: Float,
    clarity: Float,
    accentColor: Color,
    isDark: Boolean
) {
    val c = clarity.coerceIn(0f, 1f)
    val spread = (3.4.dp.toPx() + 3.8.dp.toPx() * c)
    val barHalfH = halfHeight * (0.34f - 0.05f * c)
    val strokeW = (1.6.dp.toPx() + 0.35.dp.toPx() * c)
    val baseColor = if (isDark) Color(0xFFDCE9FC) else accentColor
    val alpha = 0.44f + 0.46f * c

    // Subtle pulsing droplet node in the center when actively sliding
    if (c > 0.08f) {
        drawCircle(
            color = accentColor.copy(alpha = 0.24f * c),
            radius = 2.1.dp.toPx() * c,
            center = center
        )
    }

    // Left expanding arc chevron
    val leftX = center.x - spread
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(leftX + 1.5.dp.toPx() * c, center.y - barHalfH),
        end = Offset(leftX - 0.8.dp.toPx() * c, center.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(leftX - 0.8.dp.toPx() * c, center.y),
        end = Offset(leftX + 1.5.dp.toPx() * c, center.y + barHalfH),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )

    // Right expanding arc chevron
    val rightX = center.x + spread
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(rightX - 1.5.dp.toPx() * c, center.y - barHalfH),
        end = Offset(rightX + 0.8.dp.toPx() * c, center.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(rightX + 0.8.dp.toPx() * c, center.y),
        end = Offset(rightX - 1.5.dp.toPx() * c, center.y + barHalfH),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}
