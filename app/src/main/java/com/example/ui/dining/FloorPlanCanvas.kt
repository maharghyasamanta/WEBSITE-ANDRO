package com.example.ui.dining

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dining.DerivedTableState
import com.example.dining.DiningTables
import com.example.dining.TableConfig
import com.example.dining.TableHighlightState
import com.example.dining.TableShape
import com.example.dining.TableVisualState
import com.example.ui.theme.NocturneColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private data class SeatCoord(val seatNum: Int, val x: Float, val y: Float)

private fun computeSeatCoords(table: TableConfig): List<SeatCoord> {
    return if (table.shape == TableShape.ROUND) {
        val r = table.width / 2f + 16f
        (1..table.seats).map { idx ->
            val angle = -PI / 2.0 + (2.0 * PI * (idx - 1)) / table.seats
            SeatCoord(
                seatNum = idx,
                x = table.x + (cos(angle) * r).toFloat(),
                y = table.y + (sin(angle) * r).toFloat()
            )
        }
    } else {
        val perSide = max(1, table.seats / 2)
        val halfW = table.width / 2f
        val halfH = table.height / 2f
        buildList {
            for (i in 0 until perSide) {
                val frac = (i + 0.5f) / perSide
                add(SeatCoord(i + 1, table.x - halfW + frac * table.width, table.y - halfH - 16f))
            }
            for (i in 0 until (table.seats - perSide)) {
                val frac = (i + 0.5f) / max(1, table.seats - perSide)
                add(SeatCoord(perSide + i + 1, table.x - halfW + frac * table.width, table.y + halfH + 16f))
            }
        }
    }
}

@Composable
fun FloorPlanCanvas(
    tableStates: List<DerivedTableState>,
    selectedTableId: String?,
    highlight: TableHighlightState?,
    nowMillis: Long,
    onSelectTable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val layout = DiningTables.ROOM_LAYOUT
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "floorPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart),
        label = "pulseRing"
    )

    val byId = tableStates.associateBy { it.table.id }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(layout.viewBoxWidth / layout.viewBoxHeight)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B1018))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        val density = LocalDensity.current
        val pxW = with(density) { maxWidth.toPx() }
        val pxH = with(density) { maxHeight.toPx() }
        val sx = pxW / layout.viewBoxWidth
        val sy = pxH / layout.viewBoxHeight
        val u = minOf(sx, sy)

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle architectural grid
            val gridStep = 40f * u
            var gx = gridStep
            while (gx < size.width) {
                drawLine(Color(0x0BFFFFFF), Offset(gx, 0f), Offset(gx, size.height), 1f)
                gx += gridStep
            }
            var gy = gridStep
            while (gy < size.height) {
                drawLine(Color(0x0BFFFFFF), Offset(0f, gy), Offset(size.width, gy), 1f)
                gy += gridStep
            }

            // Room inner perimeter
            drawRoundRect(
                color = Color(0x26FFFFFF),
                topLeft = Offset(14f * sx, 14f * sy),
                size = Size(size.width - 28f * sx, size.height - 28f * sy),
                cornerRadius = CornerRadius(14f * u, 14f * u),
                style = Stroke(width = 1.5f * u)
            )

            // Fixtures: Entrance & Kitchen Pass
            layout.fixtures.forEach { fix ->
                val fx = fix.x * sx
                val fy = fix.y * sy
                val fw = fix.width * sx
                val fh = fix.height * sy
                drawRoundRect(
                    color = Color(0xFF171E2B),
                    topLeft = Offset(fx, fy),
                    size = Size(fw, fh),
                    cornerRadius = CornerRadius(10f * u, 10f * u)
                )
                drawRoundRect(
                    color = Color(0x36D0A473),
                    topLeft = Offset(fx, fy),
                    size = Size(fw, fh),
                    cornerRadius = CornerRadius(10f * u, 10f * u),
                    style = Stroke(
                        width = 1.5f * u,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * u, 4f * u))
                    )
                )
                val labelRes = textMeasurer.measure(
                    text = fix.label.uppercase(),
                    style = TextStyle(
                        color = NocturneColors.CaramelGold,
                        fontSize = (10f * u).coerceIn(8f, 13f).sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                drawText(
                    labelRes,
                    topLeft = Offset(fx + (fw - labelRes.size.width) / 2f, fy + (fh - labelRes.size.height) / 2f)
                )
            }

            // Tables & Seats
            DiningTables.TABLES.forEach { table ->
                val st = byId[table.id]
                val visState = st?.status ?: TableVisualState.AVAILABLE
                val isSelected = selectedTableId == table.id
                val isHighlighted = highlight?.tableId == table.id && highlight.expiresAtMillis > nowMillis

                val fillColor = if (visState == TableVisualState.AVAILABLE) {
                    Color(0xFF103826)
                } else {
                    Color(0xFF4A151B)
                }
                val strokeColor = when {
                    isSelected -> Color.White
                    visState == TableVisualState.READY_TO_SERVE -> NocturneColors.EmeraldAvailable
                    visState == TableVisualState.ORDER_ACTIVE -> NocturneColors.CaramelGold
                    visState == TableVisualState.OCCUPIED -> NocturneColors.CrimsonSoft
                    else -> NocturneColors.EmeraldAvailable.copy(alpha = 0.72f)
                }

                val cx = table.x * sx
                val cy = table.y * sy
                val tw = table.width * sx
                val th = table.height * sy

                // Pulsing highlight halo when incoming order arrived
                if (isHighlighted) {
                    val expand = (8f + pulseProgress * 18f) * u
                    val haloAlpha = (1f - pulseProgress) * 0.85f
                    if (table.shape == TableShape.ROUND) {
                        drawCircle(
                            color = NocturneColors.CaramelBright.copy(alpha = haloAlpha),
                            radius = tw / 2f + expand,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3f * u)
                        )
                    } else {
                        drawRoundRect(
                            color = NocturneColors.CaramelBright.copy(alpha = haloAlpha),
                            topLeft = Offset(cx - tw / 2f - expand, cy - th / 2f - expand),
                            size = Size(tw + expand * 2f, th + expand * 2f),
                            cornerRadius = CornerRadius(18f * u, 18f * u),
                            style = Stroke(width = 3f * u)
                        )
                    }
                }

                // Seats around table
                computeSeatCoords(table).forEach { seat ->
                    val seatSelected = isHighlighted && highlight?.seat == seat.seatNum
                    drawCircle(
                        color = if (seatSelected) NocturneColors.CaramelBright else Color(0xFF1C2331),
                        radius = 8.5f * u,
                        center = Offset(seat.x * sx, seat.y * sy)
                    )
                    drawCircle(
                        color = if (seatSelected) Color.White else Color(0x45FFFFFF),
                        radius = 8.5f * u,
                        center = Offset(seat.x * sx, seat.y * sy),
                        style = Stroke(width = 1.2f * u)
                    )
                }

                // Table surface
                if (table.shape == TableShape.ROUND) {
                    drawCircle(
                        color = fillColor,
                        radius = tw / 2f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = strokeColor,
                        radius = tw / 2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (isSelected) 3.5f * u else 2.2f * u)
                    )
                } else {
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(cx - tw / 2f, cy - th / 2f),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(16f * u, 16f * u)
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(cx - tw / 2f, cy - th / 2f),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(16f * u, 16f * u),
                        style = Stroke(width = if (isSelected) 3.5f * u else 2.2f * u)
                    )
                }

                // Table Label + Area
                val titleRes = textMeasurer.measure(
                    text = table.label,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = (12f * u).coerceIn(9f, 15f).sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                val subRes = textMeasurer.measure(
                    text = "${table.area} · ${st?.tableCodeId ?: ""}",
                    style = TextStyle(
                        color = Color(0xCCFFFFFF),
                        fontSize = (8.5f * u).coerceIn(7f, 11f).sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                drawText(
                    titleRes,
                    topLeft = Offset(cx - titleRes.size.width / 2f, cy - titleRes.size.height)
                )
                drawText(
                    subRes,
                    topLeft = Offset(cx - subRes.size.width / 2f, cy + 2f * u)
                )

                // Open order count badge
                val openCount = st?.openOrderCount ?: 0
                if (openCount > 0) {
                    val bx = cx + tw * 0.36f
                    val by = cy - th * 0.38f
                    drawCircle(
                        color = if ((st?.readyOrderCount ?: 0) > 0) NocturneColors.EmeraldAvailable else NocturneColors.CaramelGold,
                        radius = 12f * u,
                        center = Offset(bx, by)
                    )
                    val badgeTxt = textMeasurer.measure(
                        text = if ((st?.readyOrderCount ?: 0) > 0) "✓" else openCount.toString(),
                        style = TextStyle(
                            color = NocturneColors.CaramelInk,
                            fontSize = (10f * u).coerceIn(8f, 12f).sp,
                            fontWeight = FontWeight.Black
                        )
                    )
                    drawText(
                        badgeTxt,
                        topLeft = Offset(bx - badgeTxt.size.width / 2f, by - badgeTxt.size.height / 2f)
                    )
                }
            }
        }

        // Transparent accessible touch hitboxes over each table
        DiningTables.TABLES.forEach { table ->
            val st = byId[table.id]
            val statusDesc = st?.status?.name?.lowercase()?.replace('_', ' ') ?: "available"
            val wDp = with(density) { (table.width * sx).toDp().coerceAtLeast(48.dp) }
            val hDp = with(density) { (table.height * sy).toDp().coerceAtLeast(48.dp) }
            val leftPx = (table.x * sx - with(density) { wDp.toPx() } / 2f).roundToInt()
            val topPx = (table.y * sy - with(density) { hDp.toPx() } / 2f).roundToInt()
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .minimumInteractiveComponentSize()
                    .size(wDp, hDp)
                    .clickable { onSelectTable(table.id) }
                    .semantics {
                        contentDescription = "${table.label}, ${table.area}, ${table.seats} seats, $statusDesc"
                    }
                    .testTag("floor_table_${table.id}")
            )
        }
    }
}
