package com.example.utils

import com.example.data.CalloutSide
import com.example.data.FlavorId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

object PhysicsAndStoryMath {
    const val TABLE_TURN_DURATION_SEC = 0.92f
    const val TABLE_TURN_MULTI_STEP_SEC = 1.18f
    const val FLANK_SCALE = 0.68f
    val STEP_ANGLE_RAD = (PI * 2.0 / 6.0).toFloat()
    val VISIBLE_HALF_ARC_RAD = (106.0 * PI / 180.0).toFloat()

    fun clamp01(value: Float): Float = value.coerceIn(0f, 1f)

    fun expDamp(current: Float, target: Float, lambda: Float, dt: Float): Float {
        if (dt <= 0f) return current
        val t = 1f - kotlin.math.exp(-lambda * dt)
        return current + (target - current) * t
    }

    fun normalizeSignedAngleRad(angleRad: Float): Float {
        val twoPi = (PI * 2.0).toFloat()
        var wrapped = ((angleRad + PI.toFloat()) % twoPi + twoPi) % twoPi - PI.toFloat()
        if (wrapped <= -PI.toFloat()) wrapped += twoPi
        return wrapped
    }

    data class CarouselLayoutConfig(
        val stepAngleRad: Float,
        val visibleHalfArcRad: Float,
        val wraps: Boolean,
        val seatAngles: List<Float>
    )

    fun computeCarouselLayout(itemCount: Int): CarouselLayoutConfig {
        if (itemCount == 2) {
            val step = (68.0 * PI / 180.0).toFloat()
            return CarouselLayoutConfig(
                stepAngleRad = step,
                visibleHalfArcRad = (118.0 * PI / 180.0).toFloat(),
                wraps = false,
                seatAngles = listOf(0f, step)
            )
        }
        if (itemCount == 4) {
            val step = (PI / 2.0).toFloat()
            return CarouselLayoutConfig(
                stepAngleRad = step,
                visibleHalfArcRad = (128.0 * PI / 180.0).toFloat(),
                wraps = true,
                seatAngles = listOf(0f, step, step * 2f, step * 3f)
            )
        }
        val safeCount = max(1, itemCount)
        val step = if (safeCount == 6) STEP_ANGLE_RAD else (PI * 2.0 / safeCount).toFloat()
        val halfArc = if (safeCount == 6) {
            VISIBLE_HALF_ARC_RAD
        } else {
            min((PI * 0.78).toFloat(), step + (46.0 * PI / 180.0).toFloat())
        }
        return CarouselLayoutConfig(
            stepAngleRad = step,
            visibleHalfArcRad = halfArc,
            wraps = safeCount >= 3,
            seatAngles = List(safeCount) { it * step }
        )
    }

    data class CarouselSeatVisual(
        val visible: Boolean,
        val scale: Float,
        val facingYaw: Float,
        val signedAngleRad: Float
    )

    fun computeCarouselSeatVisuals(
        worldAngleRad: Float,
        explodeHideFactor: Float,
        stepAngleRad: Float,
        visibleHalfArcRad: Float
    ): CarouselSeatVisual {
        val signed = normalizeSignedAngleRad(worldAngleRad)
        val absA = abs(signed)
        if (absA >= visibleHalfArcRad) {
            return CarouselSeatVisual(false, 0f, signed * 0.42f, signed)
        }
        var scale = if (absA <= stepAngleRad) {
            val u = if (stepAngleRad > 0f) absA / stepAngleRad else 0f
            val blend = 0.5f - 0.5f * cos(u * PI.toFloat())
            1f - (1f - FLANK_SCALE) * blend
        } else {
            val u = if (visibleHalfArcRad > stepAngleRad) (absA - stepAngleRad) / (visibleHalfArcRad - stepAngleRad) else 1f
            val fade = 0.5f + 0.5f * cos(min(1f, u) * PI.toFloat())
            FLANK_SCALE * fade
        }
        if (explodeHideFactor > 0f && absA > 0.14f) {
            val mask = min(1f, (absA - 0.14f) / (stepAngleRad * 0.55f))
            scale *= max(0f, 1f - explodeHideFactor * mask)
        }
        return CarouselSeatVisual(scale > 0.015f, scale, signed * 0.42f, signed)
    }

    fun carouselEaseOutBack(t: Float): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        val inv = 1f - t
        val core = 1f - inv.pow(3.6f)
        val settle = sin(t * PI.toFloat() * 1.45f) * inv.pow(2.2f) * 0.042f
        return core + settle
    }

    fun getStoryBeatIndex(progress: Float): Int {
        val p = clamp01(progress)
        return when {
            p < 0.34f -> 0
            p < 0.67f -> 1
            else -> 2
        }
    }

    fun computeBeatOpacity(progress: Float, beatIndex: Int): Float {
        val p = clamp01(progress)
        val fade = 0.06f
        return when (beatIndex) {
            0 -> if (p <= 0.34f - fade) 1f else clamp01((0.34f - p) / fade)
            2 -> if (p >= 0.67f + fade) 1f else clamp01((p - 0.67f) / fade)
            else -> when {
                p < 0.34f -> 0f
                p < 0.34f + fade -> clamp01((p - 0.34f) / fade)
                p <= 0.67f - fade -> 1f
                else -> clamp01((0.67f - p) / fade)
            }
        }
    }

    fun computeStorySpinDeg(progress: Float): Float = clamp01(progress) * 360f

    fun computeStoryExplode(progress: Float): Float {
        val p = clamp01(progress)
        if (p <= 0.1f) return 0f
        if (p < 0.42f) {
            val t = (p - 0.1f) / 0.32f
            return t * t * (3f - 2f * t)
        }
        if (p <= 0.76f) return 1f
        if (p < 0.96f) {
            val t = (p - 0.76f) / 0.2f
            return 1f - t * t * (3f - 2f * t)
        }
        return 0f
    }

    data class ElbowGeometry(
        val anchorX: Float,
        val anchorY: Float,
        val kneeX: Float,
        val kneeY: Float,
        val endX: Float,
        val endY: Float,
        val labelX: Float,
        val labelY: Float,
        val isLeft: Boolean
    )

    fun resolveStaggeredCalloutSlots(
        anchors: List<Pair<Float, CalloutSide>>,
        minY: Float,
        maxY: Float,
        minGap: Float
    ): FloatArray {
        val slots = FloatArray(anchors.size) { anchors[it].first.coerceIn(minY, maxY) }
        for (side in listOf(CalloutSide.LEFT, CalloutSide.RIGHT)) {
            val sorted = anchors.indices.filter { anchors[it].second == side }.sortedBy { slots[it] }
            for (i in 1 until sorted.size) {
                val prev = sorted[i - 1]
                val curr = sorted[i]
                if (slots[curr] - slots[prev] < minGap) {
                    slots[curr] = slots[prev] + minGap
                }
            }
            for (i in sorted.lastIndex downTo 0) {
                val curr = sorted[i]
                if (slots[curr] > maxY) slots[curr] = maxY
                if (i > 0) {
                    val prev = sorted[i - 1]
                    if (slots[curr] - slots[prev] < minGap) {
                        slots[prev] = max(minY, slots[curr] - minGap)
                    }
                }
            }
        }
        return slots
    }

    fun computeElbowCalloutGeometry(
        anchorX: Float,
        anchorY: Float,
        targetLabelY: Float,
        side: CalloutSide,
        viewportWidth: Float
    ): ElbowGeometry {
        val isLeft = side == CalloutSide.LEFT
        val marginX = (viewportWidth * 0.24f).coerceIn(96f, 260f)
        val shelfX = if (isLeft) marginX else viewportWidth - marginX
        val dy = targetLabelY - anchorY
        val kneeDx = (abs(shelfX - anchorX) * 0.36f).coerceIn(18f, 64f)
        val kneeX = if (isLeft) {
            min(anchorX - 12f, max(shelfX + 16f, anchorX - kneeDx))
        } else {
            max(anchorX + 12f, min(shelfX - 16f, anchorX + kneeDx))
        }
        val kneeY = targetLabelY - dy * 0.12f
        return ElbowGeometry(
            anchorX = anchorX,
            anchorY = anchorY,
            kneeX = kneeX,
            kneeY = kneeY,
            endX = shelfX,
            endY = targetLabelY,
            labelX = if (isLeft) shelfX - 8f else shelfX + 8f,
            labelY = targetLabelY,
            isLeft = isLeft
        )
    }

    fun computeCartSummary(cart: Map<FlavorId, Int>, priceFor: (FlavorId) -> Int): Pair<Int, Int> {
        var totalItems = 0
        var totalAmount = 0
        for ((id, qty) in cart) {
            if (qty > 0) {
                totalItems += qty
                totalAmount += priceFor(id) * qty
            }
        }
        return totalItems to totalAmount
    }
}
