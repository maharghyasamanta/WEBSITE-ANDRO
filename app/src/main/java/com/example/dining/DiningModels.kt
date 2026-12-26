package com.example.dining

import com.example.data.FlavorId

enum class OrderStatus(val label: String) {
    NEW("New"),
    PREPARING("Preparing"),
    READY("Ready"),
    SERVED("Served"),
    CANCELLED("Cancelled")
}

enum class ActorRole {
    CUSTOMER,
    STAFF
}

enum class TableVisualState {
    AVAILABLE,
    OCCUPIED,
    ORDER_ACTIVE,
    READY_TO_SERVE
}

enum class NotificationKind {
    NEW_ORDER,
    ORDER_CANCELLED,
    ORDER_READY
}

data class OrderLineInput(
    val itemId: String,
    val qty: Int,
    val note: String = ""
)

data class OrderLineSnapshot(
    val itemId: FlavorId,
    val name: String,
    val unitPriceInr: Int,
    val qty: Int,
    val lineTotalInr: Int,
    val note: String = ""
)

data class OrderStatusEvent(
    val status: OrderStatus,
    val atMillis: Long,
    val actor: ActorRole
)

data class DiningOrder(
    val id: String,
    val sessionId: String,
    val tableId: String,
    val tableLabel: String,
    val tableCodeId: String? = null,
    val seat: Int? = null,
    val guestName: String,
    val items: List<OrderLineSnapshot>,
    val orderNote: String,
    val totalUnits: Int,
    val totalInr: Int,
    val status: OrderStatus,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val readyAtMillis: Long? = null,
    val servedAtMillis: Long? = null,
    val cancelledAtMillis: Long? = null,
    val cancelledBy: ActorRole? = null,
    val history: List<OrderStatusEvent>,
    val deviceId: String? = null
)

data class TableSession(
    val id: String,
    val tableId: String,
    val tableCodeId: String? = null,
    val openedAtMillis: Long,
    val closedAtMillis: Long? = null,
    val orderIds: List<String>
)

data class DiningNotification(
    val id: String,
    val kind: NotificationKind,
    val orderId: String,
    val tableId: String,
    val tableLabel: String,
    val seat: Int? = null,
    val guestName: String,
    val itemsSummary: String,
    val totalInr: Int,
    val message: String,
    val createdAtMillis: Long,
    val seen: Boolean = false
)

data class DiningCounters(
    val nextOrderNumber: Int = 2001,
    val nextSessionNumber: Int = 1001,
    val nextNotificationNumber: Int = 3001,
    val nextTableTokenNumber: Int = DiningTables.TABLES.size + 1
)

data class DiningState(
    val version: Int = 1,
    val orders: List<DiningOrder> = emptyList(),
    val sessions: List<TableSession> = emptyList(),
    val notifications: List<DiningNotification> = emptyList(),
    val counters: DiningCounters = DiningCounters(),
    val activeTableIds: Map<String, String> = emptyMap(),
    val priceOverrides: Map<FlavorId, Int> = emptyMap()
)

data class DiningPreferences(
    val soundEnabled: Boolean = false
)

data class DraftLine(
    val itemId: FlavorId,
    val qty: Int,
    val note: String = ""
)

data class DeviceDiningState(
    val deviceId: String,
    val selectedTableId: String? = null,
    val selectedSeat: Int? = null,
    val guestName: String = "",
    val orderNote: String = "",
    val draft: List<DraftLine> = emptyList(),
    val lastOrderAtMillis: Long? = null,
    val myOrderIdsByTable: Map<String, List<String>> = emptyMap()
)

data class PlaceOrderInput(
    val tableId: String,
    val seat: Int? = null,
    val guestName: String = "",
    val tableCode: String = "",
    val orderNote: String = "",
    val items: List<OrderLineInput>,
    val deviceId: String? = null,
    val lastDeviceOrderAtMillis: Long? = null
)

data class FieldErrors(
    val tableId: String? = null,
    val seat: String? = null,
    val guestName: String? = null,
    val tableCode: String? = null,
    val orderNote: String? = null,
    val items: String? = null,
    val itemNotes: Map<String, String> = emptyMap(),
    val cooldown: String? = null
) {
    fun firstMessage(): String? =
        tableId ?: seat ?: tableCode ?: guestName ?: orderNote ?: items ?: cooldown
}

sealed interface EngineResult<out T> {
    data class Success<T>(val state: DiningState, val value: T) : EngineResult<T>
    data class Failure(val error: String, val fieldErrors: FieldErrors = FieldErrors()) : EngineResult<Nothing>
}

data class PlaceOrderValue(
    val order: DiningOrder,
    val session: TableSession,
    val notification: DiningNotification
)

data class TransitionOrderValue(
    val order: DiningOrder,
    val notification: DiningNotification?,
    val rotatedTableCodeId: String?
)

data class DerivedTableState(
    val table: TableConfig,
    val tableCodeId: String,
    val session: TableSession?,
    val orders: List<DiningOrder>,
    val openOrders: List<DiningOrder>,
    val status: TableVisualState,
    val newOrderCount: Int,
    val preparingOrderCount: Int,
    val readyOrderCount: Int,
    val servedOrderCount: Int,
    val openOrderCount: Int,
    val sessionTotalInr: Int,
    val latestActiveOrder: DiningOrder?
)

data class RoomKpis(
    val activeOrders: Int,
    val tablesOccupied: Int,
    val tablesTotal: Int,
    val ordersToday: Int,
    val revenueTodayInr: Int,
    val avgPrepMinutes: Double?
)

data class TableHighlightState(
    val tableId: String,
    val seat: Int?,
    val expiresAtMillis: Long
)
