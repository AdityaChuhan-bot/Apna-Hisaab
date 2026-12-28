package com.example.ui.components.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnimationPreferences
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rich, multi-layered custom animated vector graphics for the floating Liquid Glass
 * navigation slider (NOT plain outline icons).
 *
 * Each destination has a distinctive colorful graphic with lively spring bounce,
 * wheel rotation, page fanning, roof lift, and smooth magnification as the liquid
 * glass lens glides across the dock.
 */
@Composable
fun AnimatedGlassNavIcon(
    route: String,
    selected: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    proximity: Float = if (selected) 1f else 0f
) {
    val animPrefs = LocalAnimationPreferences.current
    val selectProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (!animPrefs.allowDecorativeMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.58f, stiffness = 380f)
        },
        label = "navGraphicMorph_$route"
    )

    // Extra one-shot lively action pulse whenever a tab becomes actively selected
    val actionPulse = remember { Animatable(0f) }
    LaunchedEffect(selected, animPrefs.allowDecorativeMotion) {
        if (selected && animPrefs.allowDecorativeMotion) {
            actionPulse.snapTo(0f)
            actionPulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520)
            )
        } else if (!selected) {
            actionPulse.snapTo(0f)
        }
    }

    val p1 = remember { Path() }
    val p2 = remember { Path() }
    val p3 = remember { Path() }

    Canvas(
        modifier = modifier
            .size(iconSize)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val clamped = maxOf(selectProgress.coerceIn(0f, 1f), proximity.coerceIn(0f, 1f))
        val pulse = actionPulse.value
        val bounceScale = 1f + 0.14f * sin(pulse * PI).toFloat() * clamped
        val dockScale = 1f + 0.08f * clamped

        scale(scale = dockScale * bounceScale, pivot = center) {
            when (route) {
                "home" -> drawHomeGraphic(clamped, pulse, tint, p1, p2)
                "customers" -> drawCustomersGraphic(clamped, pulse, tint, p1, p2)
                "suppliers" -> drawSuppliersTruckGraphic(clamped, pulse, tint, p1, p2, p3)
                "transactions" -> drawLedgerGraphic(clamped, pulse, tint, p1, p2)
                else -> drawMoreBentoGraphic(clamped, pulse, tint)
            }
        }
    }
}

/**
 * HOME: Layered cobalt house with warm amber roof, glowing golden doorway,
 * cozy window pane, and rising sparkle when focused.
 */
private fun DrawScope.drawHomeGraphic(
    p: Float,
    pulse: Float,
    tint: Color,
    roofPath: Path,
    housePath: Path
) {
    val w = size.width
    val h = size.height
    val roofBounce = -sin(pulse * PI).toFloat() * h * 0.06f

    // Soft ambient glow halo behind house when active
    if (p > 0.05f) {
        drawCircle(
            color = Color(0xFF10B981).copy(alpha = 0.16f * p),
            radius = w * (0.38f + 0.06f * p),
            center = Offset(w * 0.50f, h * 0.54f)
        )
    }

    // House body
    housePath.reset()
    housePath.moveTo(w * 0.18f, h * 0.48f)
    housePath.lineTo(w * 0.50f, h * 0.22f)
    housePath.lineTo(w * 0.82f, h * 0.48f)
    housePath.lineTo(w * 0.82f, h * 0.84f)
    housePath.lineTo(w * 0.18f, h * 0.84f)
    housePath.close()

    val bodyColor = blendColors(tint.copy(alpha = 0.16f), Color(0xFF145A43), p)
    val wallStroke = blendColors(tint, Color(0xFF0E3F2F), p)
    drawPath(housePath, color = bodyColor)
    if (p > 0.05f) {
        drawPath(
            housePath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF10B981).copy(alpha = p), Color(0xFF047857).copy(alpha = p))
            )
        )
    }
    drawPath(
        housePath,
        color = wallStroke,
        style = Stroke(width = w * 0.062f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Chimney rising subtly on right roof
    val chimneyColor = blendColors(tint.copy(alpha = 0.55f), Color(0xFFF59E0B), p)
    drawRoundRect(
        color = chimneyColor,
        topLeft = Offset(w * 0.63f, h * 0.20f + roofBounce * 0.8f),
        size = Size(w * 0.11f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )

    // Warm golden arched doorway
    val doorW = w * 0.24f
    val doorH = h * (0.28f + 0.04f * p)
    val doorColor = blendColors(tint.copy(alpha = 0.5f), Color(0xFFFBBF24), p)
    drawRoundRect(
        color = doorColor,
        topLeft = Offset((w - doorW) / 2f, h * 0.84f - doorH),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.45f, doorW * 0.45f)
    )
    // Door knob dot
    if (p > 0.35f) {
        drawCircle(
            color = Color(0xFF92400E).copy(alpha = p),
            radius = w * 0.025f,
            center = Offset(w * 0.55f, h * 0.72f)
        )
    }

    // Bright little attic window
    drawCircle(
        color = blendColors(tint.copy(alpha = 0.4f), Color(0xFFFEF3C7), p),
        radius = w * 0.062f,
        center = Offset(w * 0.50f, h * 0.42f)
    )

    // Roof chevron lifts slightly with a friendly bounce
    roofPath.reset()
    roofPath.moveTo(w * 0.10f, h * 0.50f + roofBounce)
    roofPath.lineTo(w * 0.50f, h * 0.14f + roofBounce)
    roofPath.lineTo(w * 0.90f, h * 0.50f + roofBounce)
    val roofColor = blendColors(tint, Color(0xFFF97316), p)
    drawPath(
        roofPath,
        color = roofColor,
        style = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Chimney sparkle puff while selecting
    if (pulse > 0.05f && pulse < 0.98f) {
        val puffT = pulse
        drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = (1f - puffT) * 0.9f),
            radius = w * (0.04f + 0.04f * puffT),
            center = Offset(w * (0.69f + 0.08f * puffT), h * (0.14f - 0.10f * puffT))
        )
    }
}

/**
 * CUSTOMERS: Friendly duotone pair of people — front navy/indigo person & back emerald companion
 * that smoothly slide apart and pop an accent status dot when active.
 */
private fun DrawScope.drawCustomersGraphic(
    p: Float,
    pulse: Float,
    tint: Color,
    bodyPath: Path,
    shoulderPath: Path
) {
    val w = size.width
    val h = size.height
    val spread = p * w * 0.045f + sin(pulse * PI).toFloat() * w * 0.03f

    if (p > 0.05f) {
        drawCircle(
            color = Color(0xFF10B981).copy(alpha = 0.15f * p),
            radius = w * 0.42f,
            center = Offset(w * 0.52f, h * 0.52f)
        )
    }

    // Companion person (back-right, emerald teal)
    val secCenter = Offset(w * 0.67f + spread, h * 0.34f - p * h * 0.02f)
    val secColor = blendColors(tint.copy(alpha = 0.55f), Color(0xFF10B981), p)
    val secBodyColor = blendColors(tint.copy(alpha = 0.22f), Color(0xFF059669), p)
    drawCircle(
        color = secColor,
        radius = w * 0.12f,
        center = secCenter,
        style = if (p > 0.35f) Fill else Stroke(width = w * 0.06f)
    )
    shoulderPath.reset()
    shoulderPath.moveTo(w * 0.50f + spread * 0.4f, h * 0.80f)
    shoulderPath.quadraticTo(
        w * 0.68f + spread, h * 0.44f,
        w * 0.90f + spread * 0.5f, h * 0.80f
    )
    shoulderPath.close()
    drawPath(shoulderPath, color = secBodyColor)
    drawPath(
        shoulderPath,
        color = secColor,
        style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Primary person (front-left, deep emerald forest)
    val primLift = p * h * 0.03f
    val primCenter = Offset(w * 0.36f - spread * 0.3f, h * 0.31f - primLift)
    val primFill = blendColors(tint.copy(alpha = 0.24f), Color(0xFF145A43), p)
    val primStroke = blendColors(tint, Color(0xFF0E3F2F), p)
    drawCircle(
        color = if (p > 0.25f) Color(0xFF10B981) else tint.copy(alpha = 0.18f),
        radius = w * (0.145f + 0.01f * p),
        center = primCenter
    )
    drawCircle(
        color = primStroke,
        radius = w * (0.145f + 0.01f * p),
        center = primCenter,
        style = Stroke(width = w * 0.06f)
    )

    bodyPath.reset()
    bodyPath.moveTo(w * 0.10f, h * 0.84f)
    bodyPath.quadraticTo(
        w * 0.36f - spread * 0.3f, h * (0.43f - 0.03f * p),
        w * 0.64f, h * 0.84f
    )
    bodyPath.close()
    drawPath(bodyPath, color = primFill)
    drawPath(
        bodyPath,
        color = primStroke,
        style = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Subtle crisp collar notch highlight on active customer
    if (p > 0.4f) {
        drawCircle(
            color = Color(0xFFFEF3C7).copy(alpha = p),
            radius = w * 0.042f,
            center = Offset(w * 0.36f - spread * 0.3f, h * 0.63f)
        )
    }
}

/**
 * SUPPLIERS: Unmistakable animated wholesale **delivery truck** graphic!
 * Cargo box (emerald/teal) + navy cab + bright sky windshield + amber stripe +
 * rotating spoked wheels + gentle cargo bounce & trailing motion lines!
 */
private fun DrawScope.drawSuppliersTruckGraphic(
    p: Float,
    pulse: Float,
    tint: Color,
    cabPath: Path,
    windshieldPath: Path,
    speedPath: Path
) {
    val w = size.width
    val h = size.height
    val driveOffset = sin(pulse * PI).toFloat() * w * 0.05f
    val cargoBounce = -sin(pulse * PI).toFloat() * h * 0.045f
    val wheelDeg = p * 180f + pulse * 360f

    if (p > 0.05f) {
        drawCircle(
            color = Color(0xFFF59E0B).copy(alpha = 0.14f * p),
            radius = w * 0.42f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
    }

    // Animated speed lines trailing behind the truck while arriving
    if (p > 0.15f) {
        val lineAlpha = (0.45f * p + 0.5f * sin(pulse * PI).toFloat()).coerceIn(0f, 0.9f)
        speedPath.reset()
        speedPath.moveTo(w * 0.03f, h * 0.38f)
        speedPath.lineTo(w * 0.11f, h * 0.38f)
        speedPath.moveTo(w * 0.01f, h * 0.50f)
        speedPath.lineTo(w * 0.09f, h * 0.50f)
        drawPath(
            speedPath,
            color = Color(0xFFF59E0B).copy(alpha = lineAlpha),
            style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
        )
    }

    translate(left = driveOffset, top = 0f) {
        // Cargo container box (emerald/teal wholesale supply crate)
        val boxTop = h * 0.25f + cargoBounce
        val boxColor = blendColors(tint.copy(alpha = 0.18f), Color(0xFF059669), p)
        val boxStroke = blendColors(tint, Color(0xFF065F46), p)
        drawRoundRect(
            color = boxColor,
            topLeft = Offset(w * 0.12f, boxTop),
            size = Size(w * 0.48f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        if (p > 0.05f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF10B981).copy(alpha = p), Color(0xFF047857).copy(alpha = p))
                ),
                topLeft = Offset(w * 0.12f, boxTop),
                size = Size(w * 0.48f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
        }
        drawRoundRect(
            color = boxStroke,
            topLeft = Offset(w * 0.12f, boxTop),
            size = Size(w * 0.48f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = w * 0.056f)
        )

        // Amber parcel band / tape stripe on cargo box
        drawLine(
            color = blendColors(tint.copy(alpha = 0.45f), Color(0xFFFBBF24), p),
            start = Offset(w * 0.16f, boxTop + h * 0.16f),
            end = Offset(w * 0.56f, boxTop + h * 0.16f),
            strokeWidth = w * 0.058f,
            cap = StrokeCap.Round
        )

        // Truck driver cab (front right, deep navy)
        cabPath.reset()
        cabPath.moveTo(w * 0.60f, h * 0.36f)
        cabPath.lineTo(w * 0.77f, h * 0.36f)
        cabPath.lineTo(w * 0.90f, h * 0.52f)
        cabPath.lineTo(w * 0.90f, h * 0.68f)
        cabPath.lineTo(w * 0.60f, h * 0.68f)
        cabPath.close()

        val cabColor = blendColors(tint.copy(alpha = 0.22f), Color(0xFFD97706), p)
        val cabStroke = blendColors(tint, Color(0xFF78350F), p)
        drawPath(cabPath, color = cabColor)
        drawPath(
            cabPath,
            color = cabStroke,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Windshield glass pane
        windshieldPath.reset()
        windshieldPath.moveTo(w * 0.65f, h * 0.41f)
        windshieldPath.lineTo(w * 0.75f, h * 0.41f)
        windshieldPath.lineTo(w * 0.83f, h * 0.51f)
        windshieldPath.lineTo(w * 0.65f, h * 0.51f)
        windshieldPath.close()
        drawPath(
            windshieldPath,
            color = blendColors(tint.copy(alpha = 0.35f), Color(0xFFFEF3C7), p)
        )

        // Headlight glow dot
        if (p > 0.25f) {
            drawCircle(
                color = Color(0xFFFDE047).copy(alpha = p),
                radius = w * 0.036f,
                center = Offset(w * 0.89f, h * 0.59f)
            )
        }

        // Front & rear tires with rotating spoked rims
        val wheelY = h * 0.71f
        val wheelR = w * 0.105f
        val rearWheel = Offset(w * 0.28f, wheelY)
        val frontWheel = Offset(w * 0.74f, wheelY)
        val tireColor = blendColors(tint, Color(0xFF1C2622), p)
        val rimColor = blendColors(Color.White.copy(alpha = 0.75f), Color(0xFFE5EAE1), p)

        listOf(rearWheel, frontWheel).forEach { center ->
            drawCircle(color = Color.White.copy(alpha = 0.92f), radius = wheelR * 1.15f, center = center)
            drawCircle(color = tireColor, radius = wheelR, center = center)
            rotate(degrees = wheelDeg, pivot = center) {
                drawLine(
                    color = rimColor,
                    start = Offset(center.x - wheelR * 0.48f, center.y),
                    end = Offset(center.x + wheelR * 0.48f, center.y),
                    strokeWidth = w * 0.032f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rimColor,
                    start = Offset(center.x, center.y - wheelR * 0.48f),
                    end = Offset(center.x, center.y + wheelR * 0.48f),
                    strokeWidth = w * 0.032f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * TRANSACTIONS / LEDGER: Layered account receipt book with fanned back sheet,
 * crisp progressive ink lines, and an emerald rupee badge popping in on focus.
 */
private fun DrawScope.drawLedgerGraphic(
    p: Float,
    pulse: Float,
    tint: Color,
    pagePath: Path,
    inkPath: Path
) {
    val w = size.width
    val h = size.height
    val fanDeg = -10f * p - 5f * sin(pulse * PI).toFloat()

    // Secondary fanned receipt sheet behind main ledger page
    rotate(degrees = fanDeg, pivot = Offset(w * 0.35f, h * 0.75f)) {
        drawRoundRect(
            color = blendColors(tint.copy(alpha = 0.14f), Color(0xFFFCD34D), p),
            topLeft = Offset(w * 0.20f, h * 0.16f),
            size = Size(w * 0.56f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
    }

    // Main receipt page with crisp zigzag bottom edge
    pagePath.reset()
    pagePath.moveTo(w * 0.20f, h * 0.14f)
    pagePath.lineTo(w * 0.76f, h * 0.14f)
    pagePath.lineTo(w * 0.76f, h * 0.84f)
    pagePath.lineTo(w * 0.65f, h * 0.76f)
    pagePath.lineTo(w * 0.54f, h * 0.84f)
    pagePath.lineTo(w * 0.42f, h * 0.76f)
    pagePath.lineTo(w * 0.31f, h * 0.84f)
    pagePath.lineTo(w * 0.20f, h * 0.76f)
    pagePath.close()

    val pageFill = blendColors(tint.copy(alpha = 0.14f), Color(0xFFFFFFFF), p)
    val pageStroke = blendColors(tint, Color(0xFF0E3F2F), p)
    drawPath(pagePath, color = pageFill)
    drawPath(
        pagePath,
        color = pageStroke,
        style = Stroke(width = w * 0.058f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Progressive colorful ledger lines (debit red, credit green, summary navy)
    inkPath.reset()
    val l1 = w * (0.50f + 0.16f * p)
    val l2 = w * (0.45f + 0.18f * p)
    val l3 = w * (0.39f + 0.14f * p)
    drawLine(
        color = blendColors(tint, Color(0xFF10B981), p),
        start = Offset(w * 0.31f, h * 0.32f),
        end = Offset(l1, h * 0.32f),
        strokeWidth = w * 0.068f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = blendColors(tint, Color(0xFFEF4444), p),
        start = Offset(w * 0.31f, h * 0.48f),
        end = Offset(l2, h * 0.48f),
        strokeWidth = w * 0.068f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = blendColors(tint, Color(0xFFD97706), p),
        start = Offset(w * 0.31f, h * 0.64f),
        end = Offset(l3, h * 0.64f),
        strokeWidth = w * 0.068f,
        cap = StrokeCap.Round
    )

    // Popping emerald seal badge at top-right when focused
    if (p > 0.2f) {
        val badgeScale = ((p - 0.2f) / 0.8f).coerceIn(0f, 1f)
        val badgeCenter = Offset(w * 0.78f, h * 0.23f)
        drawCircle(
            color = Color(0xFF10B981),
            radius = w * 0.14f * badgeScale,
            center = badgeCenter
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.055f * badgeScale,
            center = badgeCenter
        )
    }
}

/**
 * MORE: Colorful 4-tile rounded bento grid graphic that smoothly rotates and blooms
 * into vibrant navy, emerald, sky, and amber squircles when selected.
 */
private fun DrawScope.drawMoreBentoGraphic(
    p: Float,
    pulse: Float,
    tint: Color
) {
    val w = size.width
    val h = size.height
    val gap = w * (0.10f + 0.03f * p)
    val tile = (w * 0.72f - gap) / 2f
    val startX = (w - (tile * 2f + gap)) / 2f
    val startY = (h - (tile * 2f + gap)) / 2f
    val radius = CornerRadius(tile * (0.28f + 0.20f * p), tile * (0.28f + 0.20f * p))
    val rot = p * 90f + sin(pulse * PI).toFloat() * 14f

    val tileColors = arrayOf(
        blendColors(tint.copy(alpha = 0.24f), Color(0xFF145A43), p),
        blendColors(tint.copy(alpha = 0.18f), Color(0xFF10B981), p),
        blendColors(tint.copy(alpha = 0.18f), Color(0xFFF59E0B), p),
        blendColors(tint.copy(alpha = 0.24f), Color(0xFFEA580C), p)
    )
    val borderColors = arrayOf(
        blendColors(tint, Color(0xFF0E3F2F), p),
        blendColors(tint, Color(0xFF047857), p),
        blendColors(tint, Color(0xFFB45309), p),
        blendColors(tint, Color(0xFF9A3412), p)
    )

    rotate(degrees = rot, pivot = Offset(w / 2f, h / 2f)) {
        val offsets = arrayOf(
            Offset(startX, startY),
            Offset(startX + tile + gap, startY),
            Offset(startX, startY + tile + gap),
            Offset(startX + tile + gap, startY + tile + gap)
        )
        for (i in 0..3) {
            drawRoundRect(
                color = tileColors[i],
                topLeft = offsets[i],
                size = Size(tile, tile),
                cornerRadius = radius
            )
            drawRoundRect(
                color = borderColors[i],
                topLeft = offsets[i],
                size = Size(tile, tile),
                cornerRadius = radius,
                style = Stroke(width = w * 0.052f)
            )
        }
    }
}

private fun blendColors(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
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
    val strokeW = (glyphRadius * 0.36f).coerceAtLeast(1.5.dp.toPx())
    val activeColor = tint.copy(alpha = if (isDark) 0.96f else 0.95f)

    if (f < 0.48f) {
        val dashT = 1f - (f / 0.48f)
        val halfLen = glyphRadius * (0.48f + 0.18f * dashT)
        drawLine(
            color = activeColor.copy(alpha = 0.58f + 0.35f * dashT),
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
 * expand and glow smoothly as the user presses or drags the lens.
 */
internal fun DrawScope.drawAnimatedSliderGrip(
    center: Offset,
    halfHeight: Float,
    clarity: Float,
    accentColor: Color,
    isDark: Boolean
) {
    val c = clarity.coerceIn(0f, 1f)
    val spread = (3.4.dp.toPx() + 4.4.dp.toPx() * c)
    val barHalfH = halfHeight * (0.35f - 0.04f * c)
    val strokeW = (1.65.dp.toPx() + 0.4.dp.toPx() * c)
    val baseColor = if (isDark) Color(0xFFE4F5EC) else accentColor
    val alpha = 0.50f + 0.46f * c

    if (c > 0.06f) {
        drawCircle(
            color = accentColor.copy(alpha = 0.30f * c),
            radius = 2.6.dp.toPx() * c,
            center = center
        )
    }

    val leftX = center.x - spread
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(leftX + 1.6.dp.toPx() * c, center.y - barHalfH),
        end = Offset(leftX - 0.9.dp.toPx() * c, center.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(leftX - 0.9.dp.toPx() * c, center.y),
        end = Offset(leftX + 1.6.dp.toPx() * c, center.y + barHalfH),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )

    val rightX = center.x + spread
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(rightX - 1.6.dp.toPx() * c, center.y - barHalfH),
        end = Offset(rightX + 0.9.dp.toPx() * c, center.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = baseColor.copy(alpha = alpha),
        start = Offset(rightX + 0.9.dp.toPx() * c, center.y),
        end = Offset(rightX - 1.6.dp.toPx() * c, center.y + barHalfH),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}
