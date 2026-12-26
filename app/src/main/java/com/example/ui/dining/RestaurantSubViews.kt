package com.example.ui.dining

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorId
import com.example.dining.DerivedTableState
import com.example.dining.DiningEngine
import com.example.dining.DiningOrder
import com.example.dining.DiningState
import com.example.dining.EngineResult
import com.example.dining.OrderStatus
import com.example.dining.RoomKpis
import com.example.dining.TableHighlightState
import com.example.dining.TableVisualState
import com.example.ui.components.ItemThumbnail
import com.example.ui.theme.NocturneColors
import com.example.utils.QrCodeGenerator
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomOverviewSection(
    kpis: RoomKpis,
    tableStates: List<DerivedTableState>,
    selectedTableId: String?,
    highlight: TableHighlightState?,
    nowMillis: Long,
    onSelectTable: (String?) -> Unit,
    onTransitionOrder: (String, OrderStatus) -> Unit,
    onBillOutTable: (String) -> Unit
) {
    val selectedState = tableStates.firstOrNull { it.table.id == selectedTableId }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 5 KPI Cards
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard("Active Orders", kpis.activeOrders.toString(), MaterialTheme.colorScheme.primary)
            KpiCard("Tables Occupied", "${kpis.tablesOccupied}/${kpis.tablesTotal}", NocturneColors.CrimsonSoft)
            KpiCard("Orders Today", kpis.ordersToday.toString(), Color.White)
            KpiCard("Revenue Today", DiningEngine.formatRupees(kpis.revenueTodayInr), NocturneColors.EmeraldAvailable)
            KpiCard(
                "Avg Prep",
                kpis.avgPrepMinutes?.let { "${it}m" } ?: "—",
                NocturneColors.CaramelBright
            )
        }

        // State Legend
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegendDot(NocturneColors.EmeraldAvailable, "Available / Ready")
            LegendDot(NocturneColors.CrimsonSoft, "Occupied")
            LegendDot(NocturneColors.CaramelGold, "Order Active")
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 860.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1.3f)) {
                        FloorPlanCanvas(
                            tableStates = tableStates,
                            selectedTableId = selectedTableId,
                            highlight = highlight,
                            nowMillis = nowMillis,
                            onSelectTable = { onSelectTable(it) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (selectedState != null) {
                            TableDetailPanel(
                                state = selectedState,
                                nowMillis = nowMillis,
                                onClose = { onSelectTable(null) },
                                onTransitionOrder = onTransitionOrder,
                                onBillOut = { onBillOutTable(selectedState.table.id) }
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NocturneColors.CardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "Tap any table on the floor plan to inspect open orders, mark dishes ready/served, or bill out the table.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FloorPlanCanvas(
                        tableStates = tableStates,
                        selectedTableId = selectedTableId,
                        highlight = highlight,
                        nowMillis = nowMillis,
                        onSelectTable = { onSelectTable(it) }
                    )
                    if (selectedState != null) {
                        TableDetailPanel(
                            state = selectedState,
                            nowMillis = nowMillis,
                            onClose = { onSelectTable(null) },
                            onTransitionOrder = onTransitionOrder,
                            onBillOut = { onBillOutTable(selectedState.table.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, valueColor: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = valueColor,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TableDetailPanel(
    state: DerivedTableState,
    nowMillis: Long,
    onClose: () -> Unit,
    onTransitionOrder: (String, OrderStatus) -> Unit,
    onBillOut: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${state.table.label} · ${state.table.area}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "ID: ${state.tableCodeId} · Session: ${DiningEngine.formatRupees(state.sessionTotalInr)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close table panel")
                }
            }

            if (state.orders.isEmpty()) {
                Text(
                    text = "No open session at ${state.table.label}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.orders.forEach { order ->
                    StaffOrderCard(
                        order = order,
                        nowMillis = nowMillis,
                        onTransition = { next -> onTransitionOrder(order.id, next) }
                    )
                }

                if (state.session != null) {
                    Button(
                        onClick = onBillOut,
                        enabled = state.openOrderCount == 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bill_out_${state.table.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NocturneColors.EmeraldAvailable,
                            contentColor = Color(0xFF041F13)
                        )
                    ) {
                        Icon(Icons.Default.Receipt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.openOrderCount == 0) "Bill Out · ${DiningEngine.formatRupees(state.sessionTotalInr)}"
                            else "Serve/cancel ${state.openOrderCount} open order(s) to Bill Out"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StaffOrderCard(
    order: DiningOrder,
    nowMillis: Long,
    onTransition: (OrderStatus) -> Unit
) {
    val nextStatus = DiningEngine.getNextStaffStatus(order.status)
    val actionLabel = DiningEngine.getStaffActionLabel(order.status)
    val canCancel = DiningEngine.canTransitionOrderStatus(order.status, OrderStatus.CANCELLED, com.example.dining.ActorRole.STAFF)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NocturneColors.CardElevated,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.id} · ${DiningEngine.formatOrderHeading(order.tableLabel, order.seat, order.guestName)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${order.status.label} · ${DiningEngine.formatElapsedCompact(order.createdAtMillis, nowMillis)} · ${DiningEngine.formatRupees(order.totalInr)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            order.items.forEach { item ->
                Text(
                    text = "${item.qty}× ${item.name}" + if (item.note.isNotBlank()) " — \"${item.note}\"" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.orderNote.isNotBlank()) {
                Text(
                    text = "Order Note: ${order.orderNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NocturneColors.CaramelBright
                )
            }

            if (nextStatus != null && actionLabel != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onTransition(nextStatus) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("staff_advance_${order.id}"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(actionLabel)
                    }
                    if (canCancel) {
                        OutlinedButton(
                            onClick = { onTransition(OrderStatus.CANCELLED) },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KitchenBoardSection(
    orders: List<DiningOrder>,
    nowMillis: Long,
    onTransitionOrder: (String, OrderStatus) -> Unit
) {
    val columns = listOf(OrderStatus.NEW, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.SERVED)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 880.dp
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                columns.forEach { status ->
                    val list = orders.filter { it.status == status }.sortedByDescending { it.createdAtMillis }
                    KitchenColumn(
                        status = status,
                        orders = list,
                        nowMillis = nowMillis,
                        onTransitionOrder = onTransitionOrder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                columns.forEach { status ->
                    val list = orders.filter { it.status == status }.sortedByDescending { it.createdAtMillis }
                    KitchenColumn(
                        status = status,
                        orders = list,
                        nowMillis = nowMillis,
                        onTransitionOrder = onTransitionOrder,
                        modifier = Modifier.width(300.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KitchenColumn(
    status: OrderStatus,
    orders: List<DiningOrder>,
    nowMillis: Long,
    onTransitionOrder: (String, OrderStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val headerColor = when (status) {
        OrderStatus.NEW -> MaterialTheme.colorScheme.primary
        OrderStatus.PREPARING -> NocturneColors.AmberPreparing
        OrderStatus.READY -> NocturneColors.EmeraldAvailable
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = headerColor
                )
                Text(
                    text = orders.size.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = headerColor
                )
            }
            if (orders.isEmpty()) {
                Text(
                    text = "No ${status.label.lowercase()} orders",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                orders.take(12).forEach { ord ->
                    StaffOrderCard(
                        order = ord,
                        nowMillis = nowMillis,
                        onTransition = { next -> onTransitionOrder(ord.id, next) }
                    )
                }
            }
        }
    }
}

@Composable
fun TablesAndQrSection(
    tableStates: List<DerivedTableState>,
    onBillOutTable: (String) -> Unit,
    onOpenCustomerTable: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "ACTIVE TABLE SESSIONS & ROTATING QR CODES",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )

        tableStates.forEach { st ->
            val qrPayload = "resutoran://dine/customer/${st.table.id}?code=${st.tableCodeId}"
            val matrix = remember(qrPayload) { QrCodeGenerator.encode(qrPayload) }
            val isOccupied = st.status != TableVisualState.AVAILABLE

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NocturneColors.CardSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Crisp QR Code Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        modifier = Modifier.size(96.dp)
                    ) {
                        Canvas(modifier = Modifier.padding(8.dp)) {
                            val cell = size.width / matrix.size
                            for (r in 0 until matrix.size) {
                                for (c in 0 until matrix.size) {
                                    if (matrix.modules[r][c]) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell + 0.5f, cell + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("${st.table.label} · ${st.table.area}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Rotating ID: ${st.tableCodeId} · PIN: ${st.table.tableCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isOccupied) "Session Total: ${DiningEngine.formatRupees(st.sessionTotalInr)} (${st.openOrderCount} open)"
                            else "Available · ${st.table.seats} seats",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenCustomerTable(st.table.id) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Resutoran ${st.table.label} (${st.table.area})\nTable ID: ${st.tableCodeId}\nLink: $qrPayload"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share ${st.table.label} QR Info"))
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share ${st.table.label} QR", modifier = Modifier.size(16.dp))
                            }
                            if (st.session != null) {
                                Button(
                                    onClick = { onBillOutTable(st.table.id) },
                                    enabled = st.openOrderCount == 0,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Bill Out")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuPriceEditorSection(
    diningState: DiningState,
    onSavePrice: suspend (FlavorId, String) -> EngineResult<Pair<FlavorId, Int>>,
    onResetPrice: (FlavorId?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val groups = listOf(
        "FOOD & DUM BIRYANI" to FlavorCatalog.filterByCategory(FlavorCategory.BIRYANI),
        "BEVERAGES & CRAFT CANS" to FlavorCatalog.filterByCategory(FlavorCategory.DRINKS)
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIVE MENU PRICING (₹)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (diningState.priceOverrides.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onResetPrice(null) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset All")
                }
            }
        }

        groups.forEach { (title, itemIds) ->
            Text(title, style = MaterialTheme.typography.titleMedium)
            itemIds.forEach { fId ->
                val cfg = FlavorCatalog.ITEMS.getValue(fId)
                val currentEffective = DiningEngine.getEffectivePrice(fId, diningState.priceOverrides)
                var text by remember(fId, currentEffective) { mutableStateOf(currentEffective.toString()) }
                var err by remember(fId) { mutableStateOf<String?>(null) }
                val hasOverride = diningState.priceOverrides.containsKey(fId)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NocturneColors.CardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ItemThumbnail(fId, modifier = Modifier.size(48.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cfg.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Default: ${DiningEngine.formatRupees(cfg.price)}" +
                                    if (hasOverride) " · Overridden" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasOverride) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            err?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it; err = null },
                            prefix = { Text("₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(94.dp)
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    when (val res = onSavePrice(fId, text)) {
                                        is EngineResult.Success -> err = null
                                        is EngineResult.Failure -> err = res.error
                                    }
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Save")
                        }
                        if (hasOverride) {
                            IconButton(onClick = { onResetPrice(fId) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset ${cfg.name} price")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveredHistorySection(delivered: List<DiningOrder>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.DoneAll,
                contentDescription = null,
                tint = NocturneColors.EmeraldAvailable,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Delivered Order History (${delivered.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (delivered.isEmpty()) {
            Text(
                text = "Served orders will appear here with timestamps and table codes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            delivered.take(15).forEach { ord ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NocturneColors.CardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ord.id} · ${ord.tableLabel} (${ord.tableCodeId ?: "—"})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = DiningEngine.formatItemsSummary(ord.items),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DiningEngine.formatRupees(ord.totalInr),
                                style = MaterialTheme.typography.titleMedium,
                                color = NocturneColors.EmeraldAvailable
                            )
                            Text(
                                text = DiningEngine.formatClockTime(ord.servedAtMillis ?: ord.updatedAtMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
