package com.example.ui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.AnatomyCalloutSpec
import com.example.data.FlavorCatalog
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.utils.PhysicsAndStoryMath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class ProjectedCalloutAnchor(
    val spec: AnatomyCalloutSpec,
    val screenX: Float,
    val screenY: Float
)

@Composable
fun Procedural3DCanvas(
    flavorOrder: List<FlavorId>,
    activeFlavor: FlavorId,
    tableView: Boolean,
    autoSpin: Boolean,
    exploded: Boolean,
    modifier: Modifier = Modifier,
    forcedSpinDeg: Float? = null,
    forcedExplodeProgress: Float? = null,
    interactive: Boolean = true,
    onSwipeDirection: ((Int) -> Unit)? = null,
    onAnchorsUpdated: ((List<ProjectedCalloutAnchor>, Size) -> Unit)? = null
) {
    var userYawRad by remember { mutableFloatStateOf(0f) }
    var userPitchRad by remember { mutableFloatStateOf(0.18f) }
    var spinYawRad by remember { mutableFloatStateOf(0f) }
    var explodeAnim by remember { mutableFloatStateOf(0f) }

    val layout = remember(flavorOrder) { PhysicsAndStoryMath.computeCarouselLayout(flavorOrder.size) }
    val activeIdx = remember(flavorOrder, activeFlavor) {
        flavorOrder.indexOf(activeFlavor).coerceAtLeast(0)
    }
    var turntableAngleRad by remember { mutableFloatStateOf(-(layout.seatAngles.getOrElse(activeIdx) { 0f })) }
    var animStartAngle by remember { mutableFloatStateOf(turntableAngleRad) }
    var animTargetAngle by remember { mutableFloatStateOf(turntableAngleRad) }
    var animElapsed by remember { mutableFloatStateOf(1f) }
    var animDuration by remember { mutableFloatStateOf(PhysicsAndStoryMath.TABLE_TURN_DURATION_SEC) }

    LaunchedEffect(activeFlavor, flavorOrder) {
        val target = -(layout.seatAngles.getOrElse(activeIdx) { 0f })
        val diff = PhysicsAndStoryMath.normalizeSignedAngleRad(target - turntableAngleRad)
        animStartAngle = turntableAngleRad
        animTargetAngle = turntableAngleRad + diff
        animElapsed = 0f
        animDuration = if (abs(diff) > layout.stepAngleRad * 1.4f) {
            PhysicsAndStoryMath.TABLE_TURN_MULTI_STEP_SEC
        } else {
            PhysicsAndStoryMath.TABLE_TURN_DURATION_SEC
        }
        userYawRad = 0f
    }

    var accumDragX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(autoSpin, exploded, tableView, forcedSpinDeg, forcedExplodeProgress) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                val dt = if (lastNs == 0L) 0.016f else ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = frameNs

                if (animElapsed < animDuration) {
                    animElapsed = (animElapsed + dt).coerceAtMost(animDuration)
                    val t = (animElapsed / animDuration).coerceIn(0f, 1f)
                    val eased = PhysicsAndStoryMath.carouselEaseOutBack(t)
                    turntableAngleRad = animStartAngle + (animTargetAngle - animStartAngle) * eased
                } else {
                    turntableAngleRad = PhysicsAndStoryMath.normalizeSignedAngleRad(animTargetAngle)
                }

                if (autoSpin && forcedSpinDeg == null) {
                    spinYawRad += dt * 0.95f
                }

                val targetExplode = forcedExplodeProgress ?: if (exploded) 1f else 0f
                explodeAnim = PhysicsAndStoryMath.expDamp(explodeAnim, targetExplode, 7.5f, dt)
            }
        }
    }

    val gestureModifier = if (interactive) {
        Modifier.pointerInput(flavorOrder, activeFlavor) {
            detectDragGestures(
                onDragStart = { accumDragX = 0f },
                onDragEnd = {
                    if (abs(accumDragX) > 140f && onSwipeDirection != null) {
                        onSwipeDirection(if (accumDragX < 0f) 1 else -1)
                    }
                    accumDragX = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    accumDragX += dragAmount.x
                    userYawRad += dragAmount.x * 0.0085f
                    userPitchRad = (userPitchRad + dragAmount.y * 0.004f).coerceIn(-0.22f, 0.55f)
                }
            )
        }
    } else Modifier

    var lastReportedSize by remember { mutableStateOf(Size.Zero) }

    Canvas(modifier = modifier.fillMaxSize().then(gestureModifier)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val unitScale = min(w, h) * 0.255f
        val centerX = w * 0.5f
        val centerY = h * 0.51f
        val effectiveExplode = forcedExplodeProgress ?: explodeAnim
        val effectiveSpin = forcedSpinDeg?.let { (it * PI / 180.0).toFloat() } ?: (spinYawRad + userYawRad)

        // Subtle studio pedestal / platter ring in tableView
        if (tableView) {
            val platterRadiusX = unitScale * 2.15f
            val platterRadiusY = unitScale * 0.52f
            val platterY = centerY + unitScale * 1.15f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x38D0A473), Color(0x0DFFFFFF), Color.Transparent),
                    center = Offset(centerX, platterY),
                    radius = platterRadiusX
                ),
                topLeft = Offset(centerX - platterRadiusX, platterY - platterRadiusY),
                size = Size(platterRadiusX * 2f, platterRadiusY * 2f)
            )
            drawOval(
                color = Color(0x2ED0A473),
                topLeft = Offset(centerX - platterRadiusX * 0.88f, platterY - platterRadiusY * 0.8f),
                size = Size(platterRadiusX * 1.76f, platterRadiusY * 1.6f),
                style = Stroke(width = 1.6f)
            )
        }

        data class RenderSeat(
            val flavorId: FlavorId,
            val depthOrder: Float,
            val cx: Float,
            val cy: Float,
            val scale: Float,
            val yaw: Float,
            val isActive: Boolean
        )

        val seatsToDraw = mutableListOf<RenderSeat>()
        val carouselRadius = if (tableView) unitScale * 1.45f else 0f

        if (tableView && flavorOrder.size > 1) {
            flavorOrder.forEachIndexed { idx, fId ->
                val seatAngle = layout.seatAngles.getOrElse(idx) { 0f }
                val worldAngle = turntableAngleRad + seatAngle
                val visual = PhysicsAndStoryMath.computeCarouselSeatVisuals(
                    worldAngleRad = worldAngle,
                    explodeHideFactor = effectiveExplode,
                    stepAngleRad = layout.stepAngleRad,
                    visibleHalfArcRad = layout.visibleHalfArcRad
                )
                if (visual.visible) {
                    val sinA = sin(visual.signedAngleRad)
                    val cosA = cos(visual.signedAngleRad)
                    val sx = centerX + sinA * carouselRadius
                    val sy = centerY + (1f - cosA) * unitScale * 0.12f
                    val isAct = fId == activeFlavor && abs(visual.signedAngleRad) < 0.25f
                    seatsToDraw += RenderSeat(
                        flavorId = fId,
                        depthOrder = cosA,
                        cx = sx,
                        cy = sy,
                        scale = unitScale * visual.scale,
                        yaw = if (fId == activeFlavor) effectiveSpin else visual.facingYaw,
                        isActive = fId == activeFlavor
                    )
                }
            }
        } else {
            seatsToDraw += RenderSeat(
                flavorId = activeFlavor,
                depthOrder = 1f,
                cx = centerX,
                cy = centerY,
                scale = unitScale * 1.12f,
                yaw = effectiveSpin,
                isActive = true
            )
        }

        seatsToDraw.sortBy { it.depthOrder }

        var activeAnchors: List<ProjectedCalloutAnchor> = emptyList()
        for (seat in seatsToDraw) {
            val cfg = FlavorCatalog.ITEMS[seat.flavorId] ?: continue
            val exp = if (seat.isActive) effectiveExplode else 0f
            val anchors = drawProceduralHeroModel(
                config = cfg,
                cx = seat.cx,
                cy = seat.cy,
                unit = seat.scale,
                yaw = seat.yaw,
                pitch = userPitchRad,
                explode = exp,
                alpha = if (seat.isActive) 1f else 0.72f
            )
            if (seat.isActive) {
                activeAnchors = anchors
            }
        }

        if (onAnchorsUpdated != null && (activeAnchors.isNotEmpty() || size != lastReportedSize)) {
            lastReportedSize = size
            onAnchorsUpdated(activeAnchors, size)
        }
    }
}

private fun DrawScope.drawProceduralHeroModel(
    config: FlavorConfig,
    cx: Float,
    cy: Float,
    unit: Float,
    yaw: Float,
    pitch: Float,
    explode: Float,
    alpha: Float
): List<ProjectedCalloutAnchor> {
    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f * alpha),
        topLeft = Offset(cx - unit * 0.72f, cy + unit * 0.96f),
        size = Size(unit * 1.44f, unit * 0.24f)
    )

    when (config.id) {
        FlavorId.CAMPA -> drawCampaBottle3D(config, cx, cy, unit, yaw, pitch, explode, alpha)
        FlavorId.BIRIYANI -> drawBiriyaniHandi3D(config, cx, cy, unit, yaw, pitch, explode, alpha)
        FlavorId.BENGALI -> drawBengaliPlatter3D(config, cx, cy, unit, yaw, pitch, explode, alpha)
        else -> drawAluminumCan3D(config, cx, cy, unit, yaw, pitch, explode, alpha)
    }

    // Project 3D callout anchors -> 2D canvas positions using yaw & explode offset
    val cosY = cos(yaw * 0.45f)
    val sinY = sin(yaw * 0.45f)
    return config.anatomyCallouts.map { spec ->
        val rx = spec.localAnchorX * cosY - spec.localAnchorZ * sinY
        val rz = spec.localAnchorX * sinY + spec.localAnchorZ * cosY
        val ry = spec.localAnchorY + spec.explodeLiftY * explode
        val persp = 1f + rz * 0.14f
        val px = cx + rx * unit * persp
        val py = cy - ry * unit * persp + pitch * unit * 0.08f
        ProjectedCalloutAnchor(spec, px, py)
    }
}

private fun DrawScope.drawAluminumCan3D(
    config: FlavorConfig,
    cx: Float,
    cy: Float,
    unit: Float,
    yaw: Float,
    pitch: Float,
    explode: Float,
    alpha: Float
) {
    val isSleek = config.id != FlavorId.CLASSIC && config.id != FlavorId.BLUE
    val radius = unit * if (isSleek) 0.44f else 0.54f
    val bodyH = unit * if (isSleek) 1.88f else 1.72f
    val topY = cy - bodyH * 0.5f
    val botY = cy + bodyH * 0.5f
    val ovalH = radius * (0.34f + pitch * 0.25f)

    // Exploded internal sparkling core aura
    if (explode > 0.05f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    config.canAccent.copy(alpha = 0.55f * explode * alpha),
                    config.canPrimary.copy(alpha = 0.25f * explode * alpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.5f
            ),
            topLeft = Offset(cx - radius * 1.4f, cy - bodyH * 0.45f),
            size = Size(radius * 2.8f, bodyH * 0.9f)
        )
    }

    val baseLift = explode * unit * 0.34f
    val lidLift = explode * unit * 0.65f
    val sleeveShift = sin(yaw) * radius * 0.35f

    // Bottom chime
    drawOval(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF7D8591), Color(0xFFE6ECF4), Color(0xFF6B7280))
        ),
        topLeft = Offset(cx - radius * 0.88f, botY + baseLift - ovalH * 0.5f),
        size = Size(radius * 1.76f, ovalH * 1.1f),
        alpha = alpha
    )

    // Main cylindrical body
    val bodyPath = Path().apply {
        moveTo(cx - radius, topY + ovalH * 0.5f)
        lineTo(cx - radius, botY - ovalH * 0.4f)
        arcTo(
            Rect(cx - radius, botY - ovalH * 0.9f, cx + radius, botY + ovalH * 0.1f),
            180f, -180f, false
        )
        lineTo(cx + radius, topY + ovalH * 0.5f)
        close()
    }

    clipPath(bodyPath) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    config.canSecondary,
                    config.canPrimary,
                    config.canPrimary.copy(red = min(1f, config.canPrimary.red + 0.12f)),
                    config.canSecondary
                )
            ),
            topLeft = Offset(cx - radius, topY),
            size = Size(radius * 2f, bodyH),
            alpha = alpha
        )

        // Graphics wrap / slash shifting with rotation yaw
        if (config.id == FlavorId.CAMPA_LEMON || config.id == FlavorId.CAMPA_COLA_CAN || config.id == FlavorId.CAMPA_ORANGE) {
            val slash = Path().apply {
                moveTo(cx - radius, cy - bodyH * 0.08f + sleeveShift * 0.2f)
                lineTo(cx + radius, cy - bodyH * 0.30f - sleeveShift * 0.2f)
                lineTo(cx + radius, cy - bodyH * 0.06f - sleeveShift * 0.2f)
                lineTo(cx - radius, cy + bodyH * 0.16f + sleeveShift * 0.2f)
                close()
            }
            drawPath(slash, color = config.canAccent.copy(alpha = 0.92f * alpha))
        } else if (config.id == FlavorId.COFFEE) {
            // Gold dark-roast band + coffee bean motif
            drawRect(
                color = config.canAccent.copy(alpha = 0.9f * alpha),
                topLeft = Offset(cx - radius, cy - bodyH * 0.22f),
                size = Size(radius * 2f, bodyH * 0.05f)
            )
            drawOval(
                color = Color(0xFF4A2511).copy(alpha = alpha),
                topLeft = Offset(cx - radius * 0.28f + sleeveShift * 0.5f, cy - radius * 0.22f),
                size = Size(radius * 0.56f, radius * 0.44f)
            )
        } else {
            drawRect(
                color = config.canAccent.copy(alpha = 0.88f * alpha),
                topLeft = Offset(cx - radius, cy - bodyH * 0.14f),
                size = Size(radius * 2f, bodyH * 0.16f)
            )
        }

        // Studio specular vertical reflection
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.36f * alpha),
                    Color.Transparent
                )
            ),
            topLeft = Offset(cx - radius * 0.58f, topY),
            size = Size(radius * 0.42f, bodyH)
        )

        // Condensation droplets
        for (i in 0..9) {
            val dx = cx + (((i * 37) % 100) / 100f - 0.5f) * radius * 1.45f
            val dy = topY + (((i * 53) % 85) / 100f + 0.1f) * bodyH
            drawCircle(
                color = Color.White.copy(alpha = 0.45f * alpha),
                radius = unit * (0.018f + (i % 3) * 0.008f),
                center = Offset(dx, dy)
            )
        }
    }

    // Can neck taper + floating lid on explode
    val lidCenterY = topY - lidLift
    drawOval(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF9CA3AF), Color(0xFFF3F4F6), Color(0xFF9CA3AF))
        ),
        topLeft = Offset(cx - radius * 0.94f, lidCenterY),
        size = Size(radius * 1.88f, ovalH * 1.15f),
        alpha = alpha
    )
    drawOval(
        color = Color(0xFF4B5563).copy(alpha = 0.65f * alpha),
        topLeft = Offset(cx - radius * 0.82f, lidCenterY + ovalH * 0.14f),
        size = Size(radius * 1.64f, ovalH * 0.82f),
        style = Stroke(width = 2f)
    )
    // Pull-tab ring
    drawRoundRect(
        color = Color(0xFFE5E7EB).copy(alpha = alpha),
        topLeft = Offset(cx - radius * 0.18f + sleeveShift * 0.25f, lidCenterY + ovalH * 0.28f),
        size = Size(radius * 0.36f, ovalH * 0.48f),
        cornerRadius = CornerRadius(6f, 6f)
    )
}

private fun DrawScope.drawCampaBottle3D(
    config: FlavorConfig,
    cx: Float,
    cy: Float,
    unit: Float,
    yaw: Float,
    pitch: Float,
    explode: Float,
    alpha: Float
) {
    val w = unit * 0.92f
    val h = unit * 2.15f
    val top = cy - h * 0.5f
    val capLift = explode * unit * 0.62f
    val labelLift = explode * unit * 0.22f
    val sloshTilt = sin(yaw * 1.4f) * unit * 0.08f

    val bottlePath = Path().apply {
        moveTo(cx - w * 0.18f, top + h * 0.14f)
        lineTo(cx + w * 0.18f, top + h * 0.14f)
        cubicTo(cx + w * 0.44f, top + h * 0.34f, cx + w * 0.42f, top + h * 0.48f, cx + w * 0.31f, top + h * 0.58f)
        cubicTo(cx + w * 0.44f, top + h * 0.72f, cx + w * 0.44f, top + h * 0.88f, cx + w * 0.33f, top + h * 0.97f)
        lineTo(cx - w * 0.33f, top + h * 0.97f)
        cubicTo(cx - w * 0.44f, top + h * 0.88f, cx - w * 0.44f, top + h * 0.72f, cx - w * 0.31f, top + h * 0.58f)
        cubicTo(cx - w * 0.42f, top + h * 0.48f, cx - w * 0.44f, top + h * 0.34f, cx - w * 0.18f, top + h * 0.14f)
        close()
    }

    clipPath(bottlePath) {
        // Glass / PET body
        drawRect(
            color = Color(0xFF1A141E).copy(alpha = 0.78f * alpha),
            topLeft = Offset(cx - w * 0.5f, top),
            size = Size(w, h)
        )
        // Caramel cola liquid with sloshing top surface
        val liquidPath = Path().apply {
            moveTo(cx - w * 0.5f, top + h * 0.36f + sloshTilt)
            lineTo(cx + w * 0.5f, top + h * 0.36f - sloshTilt)
            lineTo(cx + w * 0.5f, top + h)
            lineTo(cx - w * 0.5f, top + h)
            close()
        }
        drawPath(
            liquidPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF5A1E12), Color(0xFF1C0706))
            ),
            alpha = alpha
        )
        // Heritage wraparound label
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(config.canSecondary, config.canPrimary, config.canSecondary)
            ),
            topLeft = Offset(cx - w * 0.5f, top + h * 0.44f - labelLift),
            size = Size(w, h * 0.22f),
            alpha = 0.95f * alpha
        )
        drawLine(
            color = config.canAccent.copy(alpha = alpha),
            start = Offset(cx - w * 0.5f, top + h * 0.46f - labelLift),
            end = Offset(cx + w * 0.5f, top + h * 0.46f - labelLift),
            strokeWidth = 4f
        )
        // Specular highlight
        drawRect(
            color = Color.White.copy(alpha = 0.28f * alpha),
            topLeft = Offset(cx - w * 0.24f, top + h * 0.16f),
            size = Size(w * 0.10f, h * 0.78f)
        )
    }

    // Twist cap
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(config.canSecondary, config.canPrimary, Color(0xFF9333EA))
        ),
        topLeft = Offset(cx - w * 0.20f, top + h * 0.04f - capLift),
        size = Size(w * 0.40f, h * 0.11f),
        cornerRadius = CornerRadius(8f, 8f),
        alpha = alpha
    )
}

private fun DrawScope.drawBiriyaniHandi3D(
    config: FlavorConfig,
    cx: Float,
    cy: Float,
    unit: Float,
    yaw: Float,
    pitch: Float,
    explode: Float,
    alpha: Float
) {
    val potW = unit * 1.56f
    val potH = unit * 0.92f
    val potTop = cy + unit * 0.02f + explode * unit * 0.18f
    val lidLift = explode * unit * 0.58f
    val foodLift = explode * unit * 0.34f
    val rotShift = sin(yaw) * unit * 0.18f

    // Cast brass/copper handi bowl
    val bowlPath = Path().apply {
        moveTo(cx - potW * 0.46f, potTop)
        cubicTo(
            cx - potW * 0.58f, potTop + potH * 0.62f,
            cx - potW * 0.34f, potTop + potH,
            cx, potTop + potH
        )
        cubicTo(
            cx + potW * 0.34f, potTop + potH,
            cx + potW * 0.58f, potTop + potH * 0.62f,
            cx + potW * 0.46f, potTop
        )
        close()
    }
    drawPath(
        bowlPath,
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF5C2409), Color(0xFFD97706), Color(0xFF92400E), Color(0xFF451A03))
        ),
        alpha = alpha
    )

    // Saffron & basmati rice mound
    val riceY = potTop - foodLift
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFB45309))
        ),
        topLeft = Offset(cx - potW * 0.44f, riceY - unit * 0.24f),
        size = Size(potW * 0.88f, unit * 0.46f),
        alpha = alpha
    )

    // Tandoori chicken tangdi drumstick
    drawOval(
        brush = Brush.linearGradient(
            listOf(Color(0xFFDC2626), Color(0xFF7C2D12))
        ),
        topLeft = Offset(cx - unit * 0.36f + rotShift, riceY - unit * 0.32f - explode * unit * 0.12f),
        size = Size(unit * 0.58f, unit * 0.32f),
        alpha = alpha
    )
    // Garnish herbs
    for (i in 0..5) {
        drawCircle(
            color = Color(0xFF22C55E).copy(alpha = 0.85f * alpha),
            radius = unit * 0.03f,
            center = Offset(cx + (i - 2.5f) * unit * 0.14f, riceY - unit * 0.08f + (i % 2) * unit * 0.06f)
        )
    }

    // Hammered copper lid tilted / hovering above handi
    val lidY = potTop - unit * 0.26f - lidLift
    drawArc(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF78350F), Color(0xFFF59E0B), Color(0xFF92400E))
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - potW * 0.45f, lidY - unit * 0.28f),
        size = Size(potW * 0.90f, unit * 0.54f),
        alpha = alpha
    )
    // Brass lid knob
    drawCircle(
        color = Color(0xFFFBBF24).copy(alpha = alpha),
        radius = unit * 0.085f,
        center = Offset(cx, lidY - unit * 0.29f)
    )
}

private fun DrawScope.drawBengaliPlatter3D(
    config: FlavorConfig,
    cx: Float,
    cy: Float,
    unit: Float,
    yaw: Float,
    pitch: Float,
    explode: Float,
    alpha: Float
) {
    val platterW = unit * 1.92f
    val platterH = unit * 0.72f + pitch * unit * 0.22f
    val baseY = cy + unit * 0.24f
    val rotShift = sin(yaw) * unit * 0.22f

    // Porcelain rim & plate
    drawOval(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1))
        ),
        topLeft = Offset(cx - platterW * 0.5f, baseY - platterH * 0.5f),
        size = Size(platterW, platterH),
        alpha = alpha
    )
    drawOval(
        color = Color(0xFFD0A473).copy(alpha = 0.65f * alpha),
        topLeft = Offset(cx - platterW * 0.46f, baseY - platterH * 0.44f),
        size = Size(platterW * 0.92f, platterH * 0.88f),
        style = Stroke(width = 2.5f)
    )

    // Two-tone ivory & saffron Kolkata basmati mound
    val riceY = baseY - explode * unit * 0.20f
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFEF9C3), Color(0xFFFDE047), Color(0xFFCA8A04))
        ),
        topLeft = Offset(cx - platterW * 0.36f, riceY - platterH * 0.48f),
        size = Size(platterW * 0.72f, platterH * 0.74f),
        alpha = alpha
    )

    // Braised chicken chaap
    drawOval(
        brush = Brush.linearGradient(
            listOf(Color(0xFFB45309), Color(0xFF6B270B))
        ),
        topLeft = Offset(cx - unit * 0.54f + rotShift, riceY - unit * 0.36f - explode * unit * 0.45f),
        size = Size(unit * 0.58f, unit * 0.34f),
        alpha = alpha
    )

    // Signature Saffron Golden Aloo
    drawOval(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFACC15), Color(0xFFD97706))
        ),
        topLeft = Offset(cx + unit * 0.02f - rotShift * 0.5f, riceY - unit * 0.30f - explode * unit * 0.36f),
        size = Size(unit * 0.44f, unit * 0.34f),
        alpha = alpha
    )

    // Boiled Egg
    val eggCx = cx + unit * 0.38f + rotShift * 0.4f
    val eggCy = riceY - unit * 0.22f - explode * unit * 0.58f
    drawOval(
        color = Color(0xFFFFFBEB).copy(alpha = alpha),
        topLeft = Offset(eggCx - unit * 0.19f, eggCy - unit * 0.15f),
        size = Size(unit * 0.38f, unit * 0.30f)
    )
    drawCircle(
        color = Color(0xFFF59E0B).copy(alpha = alpha),
        radius = unit * 0.08f,
        center = Offset(eggCx, eggCy)
    )
}
