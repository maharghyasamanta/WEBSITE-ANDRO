package com.example.dining

import com.example.data.FlavorCatalog
import com.example.data.FlavorId
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object DiningEngine {
    private const val TABLE_ID_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val GUEST_NAME_REGEX = Regex("^[\\p{L} .'-]+$")
    private val FOUR_DIGITS_REGEX = Regex("^\\d{4}$")
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val INDIAN_LOCALE = Locale("en", "IN")

    val ALLOWED_STAFF_TRANSITIONS: Map<OrderStatus, Set<OrderStatus>> = mapOf(
        OrderStatus.NEW to setOf(OrderStatus.PREPARING, OrderStatus.CANCELLED),
        OrderStatus.PREPARING to setOf(OrderStatus.READY, OrderStatus.CANCELLED),
        OrderStatus.READY to setOf(OrderStatus.SERVED),
        OrderStatus.SERVED to emptySet(),
        OrderStatus.CANCELLED to emptySet()
    )

    val ALLOWED_CUSTOMER_TRANSITIONS: Map<OrderStatus, Set<OrderStatus>> = mapOf(
        OrderStatus.NEW to setOf(OrderStatus.CANCELLED),
        OrderStatus.PREPARING to emptySet(),
        OrderStatus.READY to emptySet(),
        OrderStatus.SERVED to emptySet(),
        OrderStatus.CANCELLED to emptySet()
    )

    private fun formatTableCodeSuffix(seq: Int): String {
        val safeSeq = max(1, seq).toLong()
        val modulus = 32L * 32L * 32L * 32L
        val mixed = ((safeSeq * 2654435761L) and 0xFFFFFFFFL) % modulus
        var n = mixed.toInt()
        val chars = CharArray(4)
        for (i in 3 downTo 0) {
            chars[i] = TABLE_ID_ALPHABET[n % 32]
            n /= 32
        }
        return String(chars)
    }

    fun generateUniqueTableId(tableId: String, seq: Int): String {
        val match = Regex("(\\d+)$").find(tableId)
        val prefix = if (match != null) {
            "T${match.groupValues[1]}"
        } else {
            tableId.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").take(3).ifEmpty { "TBL" }
        }
        return "$prefix-${formatTableCodeSuffix(seq)}"
    }

    fun buildInitialActiveTableIds(tables: List<TableConfig> = DiningTables.TABLES): Map<String, String> =
        tables.mapIndexed { idx, table -> table.id to generateUniqueTableId(table.id, idx + 1) }.toMap()

    fun createEmptyDiningState(): DiningState = DiningState(
        version = 1,
        orders = emptyList(),
        sessions = emptyList(),
        notifications = emptyList(),
        counters = DiningCounters(),
        activeTableIds = buildInitialActiveTableIds(),
        priceOverrides = emptyMap()
    )

    fun getActiveTableId(state: DiningState, tableId: String): String {
        val existing = state.activeTableIds[tableId]
        if (!existing.isNullOrBlank()) return existing
        val idx = DiningTables.TABLES.indexOfFirst { it.id == tableId }
        return generateUniqueTableId(tableId, if (idx >= 0) idx + 1 else 1)
    }

    private fun allocateNextTableId(
        state: DiningState,
        tableId: String
    ): Triple<String, Map<String, String>, Int> {
        val prevId = getActiveTableId(state, tableId)
        val existingIds = state.activeTableIds.values.toSet()
        var token = max(DiningTables.TABLES.size + 1, state.counters.nextTableTokenNumber)
        var candidate = generateUniqueTableId(tableId, token)
        while (candidate == prevId || candidate in existingIds) {
            token += 1
            candidate = generateUniqueTableId(tableId, token)
        }
        val nextIds = buildInitialActiveTableIds().toMutableMap()
        nextIds.putAll(state.activeTableIds)
        nextIds[tableId] = candidate
        return Triple(candidate, nextIds, token + 1)
    }

    fun getEffectivePrice(itemId: FlavorId, priceOverrides: Map<FlavorId, Int> = emptyMap()): Int {
        val override = priceOverrides[itemId]
        if (override != null && override >= OrderLimits.MIN_MENU_PRICE_INR) {
            return override
        }
        return FlavorCatalog.ITEMS[itemId]?.price ?: 0
    }

    fun validateMenuPrice(raw: String): Result<Int> {
        val text = raw.trim()
        if (text.isEmpty()) return Result.failure(IllegalArgumentException("Enter a price in ₹."))
        val num = text.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Price must be a whole number."))
        if (num < OrderLimits.MIN_MENU_PRICE_INR || num > OrderLimits.MAX_MENU_PRICE_INR) {
            return Result.failure(
                IllegalArgumentException("Price must be between ₹${OrderLimits.MIN_MENU_PRICE_INR} and ₹${OrderLimits.MAX_MENU_PRICE_INR}.")
            )
        }
        return Result.success(num)
    }

    fun setMenuPriceOverride(
        state: DiningState,
        itemId: FlavorId,
        rawPrice: String
    ): EngineResult<Pair<FlavorId, Int>> {
        val item = FlavorCatalog.ITEMS[itemId]
            ?: return EngineResult.Failure("Unknown menu item.")
        val validated = validateMenuPrice(rawPrice)
        val price = validated.getOrElse {
            return EngineResult.Failure(it.message ?: "Invalid price.")
        }
        val nextOverrides = state.priceOverrides.toMutableMap()
        if (price == item.price) {
            nextOverrides.remove(itemId)
        } else {
            nextOverrides[itemId] = price
        }
        return EngineResult.Success(
            state = state.copy(priceOverrides = nextOverrides),
            value = itemId to price
        )
    }

    fun resetMenuPriceOverride(state: DiningState, itemId: FlavorId? = null): DiningState {
        if (itemId == null) {
            return state.copy(priceOverrides = emptyMap())
        }
        val nextOverrides = state.priceOverrides.toMutableMap()
        nextOverrides.remove(itemId)
        return state.copy(priceOverrides = nextOverrides)
    }

    fun getOpenSessionForTable(state: DiningState, tableId: String): TableSession? =
        state.sessions.lastOrNull { it.tableId == tableId && it.closedAtMillis == null }

    fun isOpenOrderStatus(status: OrderStatus): Boolean =
        status == OrderStatus.NEW || status == OrderStatus.PREPARING || status == OrderStatus.READY

    fun validateGuestName(raw: String?): Result<String> {
        val collapsed = (raw ?: "").trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return Result.success("Guest")
        if (collapsed.length > OrderLimits.MAX_GUEST_NAME_LEN) {
            return Result.failure(IllegalArgumentException("Name must be ${OrderLimits.MAX_GUEST_NAME_LEN} characters or fewer."))
        }
        if (!GUEST_NAME_REGEX.matches(collapsed)) {
            return Result.failure(IllegalArgumentException("Name can only contain letters, spaces, ., ' or -."))
        }
        return Result.success(collapsed)
    }

    fun placeOrder(
        state: DiningState,
        input: PlaceOrderInput,
        nowMillis: Long = System.currentTimeMillis()
    ): EngineResult<PlaceOrderValue> {
        var errors = FieldErrors()
        val table = DiningTables.TABLES.firstOrNull { it.id == input.tableId }
        if (table == null) {
            errors = errors.copy(tableId = "Please select a valid table.")
        }

        val resolvedSeat: Int? = if (input.seat != null) {
            if (input.seat < 1 || (table != null && input.seat > table.seats)) {
                errors = errors.copy(
                    seat = if (table != null) "Seat must be a whole number between 1 and ${table.seats}." else "Invalid seat selection."
                )
                null
            } else {
                input.seat
            }
        } else {
            null
        }

        if (table != null && DiningFlags.TABLE_CODE_REQUIRED) {
            val providedCode = input.tableCode.trim()
            if (providedCode.isEmpty()) {
                errors = errors.copy(tableCode = "Enter the 4-digit code shown on your table.")
            } else if (!FOUR_DIGITS_REGEX.matches(providedCode) || providedCode != table.tableCode) {
                errors = errors.copy(tableCode = "That table code does not match this table.")
            }
        }

        val nameResult = validateGuestName(input.guestName)
        val guestName = nameResult.getOrElse {
            errors = errors.copy(guestName = it.message)
            "Guest"
        }

        val orderNote = input.orderNote.trim()
        if (orderNote.length > OrderLimits.MAX_ORDER_NOTE_LEN) {
            errors = errors.copy(orderNote = "Order note must be ${OrderLimits.MAX_ORDER_NOTE_LEN} characters or fewer.")
        }

        val snapshots = mutableListOf<OrderLineSnapshot>()
        val itemNoteErrors = mutableMapOf<String, String>()
        var totalUnits = 0
        var totalInr = 0

        if (input.items.isEmpty()) {
            errors = errors.copy(items = "Add at least one item before placing your order.")
        } else {
            for (line in input.items) {
                val flavorId = FlavorId.fromKey(line.itemId)
                val menuItem = flavorId?.let { FlavorCatalog.ITEMS[it] }
                if (flavorId == null || menuItem == null) {
                    errors = errors.copy(items = "Unknown menu item \"${line.itemId}\".")
                    break
                }
                if (line.qty < OrderLimits.MIN_ITEM_QTY || line.qty > OrderLimits.MAX_ITEM_QTY) {
                    errors = errors.copy(
                        items = "Quantity for ${menuItem.name} must be between ${OrderLimits.MIN_ITEM_QTY} and ${OrderLimits.MAX_ITEM_QTY}."
                    )
                    break
                }
                val trimmedNote = line.note.trim()
                if (trimmedNote.length > OrderLimits.MAX_ITEM_NOTE_LEN) {
                    itemNoteErrors[line.itemId] = "Note for ${menuItem.name} must be ${OrderLimits.MAX_ITEM_NOTE_LEN} characters or fewer."
                }
                val unitPrice = getEffectivePrice(flavorId, state.priceOverrides)
                val lineTotal = unitPrice * line.qty
                totalUnits += line.qty
                totalInr += lineTotal
                snapshots += OrderLineSnapshot(
                    itemId = flavorId,
                    name = menuItem.name,
                    unitPriceInr = unitPrice,
                    qty = line.qty,
                    lineTotalInr = lineTotal,
                    note = trimmedNote
                )
            }
            if (itemNoteErrors.isNotEmpty()) {
                errors = errors.copy(
                    itemNotes = itemNoteErrors,
                    items = errors.items ?: "One or more item notes are too long."
                )
            }
            if (errors.items == null && totalUnits > OrderLimits.MAX_TOTAL_UNITS) {
                errors = errors.copy(items = "Maximum ${OrderLimits.MAX_TOTAL_UNITS} items per order (currently $totalUnits).")
            }
            if (errors.items == null && totalInr > OrderLimits.MAX_ORDER_AMOUNT_INR) {
                errors = errors.copy(items = "Maximum order total is ${formatRupees(OrderLimits.MAX_ORDER_AMOUNT_INR)}.")
            }
        }

        if (DiningFlags.ORDER_COOLDOWN_SECONDS > 0 && input.lastDeviceOrderAtMillis != null) {
            val elapsedSec = (nowMillis - input.lastDeviceOrderAtMillis) / 1000.0
            if (elapsedSec >= 0 && elapsedSec < DiningFlags.ORDER_COOLDOWN_SECONDS) {
                val remaining = ceil(DiningFlags.ORDER_COOLDOWN_SECONDS - elapsedSec).toInt()
                errors = errors.copy(cooldown = "Please wait ${remaining}s before placing another order.")
            }
        }

        if (table != null && errors.tableId == null) {
            val openSession = getOpenSessionForTable(state, table.id)
            if (openSession != null) {
                val openNewCount = state.orders.count { it.sessionId == openSession.id && it.status == OrderStatus.NEW }
                if (openNewCount >= DiningFlags.MAX_NEW_ORDERS_PER_TABLE) {
                    errors = errors.copy(
                        tableId = "${table.label} already has ${DiningFlags.MAX_NEW_ORDERS_PER_TABLE} new orders waiting. Please wait for staff to start preparing them."
                    )
                }
            }
        }

        val firstError = errors.firstMessage()
        if (firstError != null || table == null) {
            return EngineResult.Failure(firstError ?: "Could not place order.", errors)
        }

        val orderNumber = state.counters.nextOrderNumber
        val notificationNumber = state.counters.nextNotificationNumber
        var sessionNumber = state.counters.nextSessionNumber

        val orderId = "ORD-$orderNumber"
        val notificationId = "NTF-$notificationNumber"
        val activeTableCodeId = getActiveTableId(state, table.id)

        val existingSession = getOpenSessionForTable(state, table.id)
        val session: TableSession
        val nextSessions: List<TableSession>
        if (existingSession != null) {
            session = existingSession.copy(
                tableCodeId = existingSession.tableCodeId ?: activeTableCodeId,
                orderIds = existingSession.orderIds + orderId
            )
            nextSessions = state.sessions.map { if (it.id == existingSession.id) session else it }
        } else {
            session = TableSession(
                id = "SES-$sessionNumber",
                tableId = table.id,
                tableCodeId = activeTableCodeId,
                openedAtMillis = nowMillis,
                closedAtMillis = null,
                orderIds = listOf(orderId)
            )
            sessionNumber += 1
            nextSessions = state.sessions + session
        }

        val order = DiningOrder(
            id = orderId,
            sessionId = session.id,
            tableId = table.id,
            tableLabel = table.label,
            tableCodeId = session.tableCodeId ?: activeTableCodeId,
            seat = resolvedSeat,
            guestName = guestName,
            items = snapshots,
            orderNote = orderNote,
            totalUnits = totalUnits,
            totalInr = totalInr,
            status = OrderStatus.NEW,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            history = listOf(OrderStatusEvent(OrderStatus.NEW, nowMillis, ActorRole.CUSTOMER)),
            deviceId = input.deviceId
        )

        val itemsSummary = formatItemsSummary(snapshots)
        val heading = formatOrderHeading(table.label, resolvedSeat, guestName)
        val notification = DiningNotification(
            id = notificationId,
            kind = NotificationKind.NEW_ORDER,
            orderId = order.id,
            tableId = table.id,
            tableLabel = table.label,
            seat = resolvedSeat,
            guestName = guestName,
            itemsSummary = itemsSummary,
            totalInr = totalInr,
            message = "New order · $heading · $itemsSummary · ${formatRupees(totalInr)}",
            createdAtMillis = nowMillis,
            seen = false
        )

        val nextActiveIds = buildInitialActiveTableIds().toMutableMap().apply {
            putAll(state.activeTableIds)
            put(table.id, activeTableCodeId)
        }

        val nextState = state.copy(
            orders = state.orders + order,
            sessions = nextSessions,
            notifications = listOf(notification) + state.notifications,
            counters = state.counters.copy(
                nextOrderNumber = orderNumber + 1,
                nextSessionNumber = sessionNumber,
                nextNotificationNumber = notificationNumber + 1
            ),
            activeTableIds = nextActiveIds
        )

        return EngineResult.Success(nextState, PlaceOrderValue(order, session, notification))
    }

    fun canTransitionOrderStatus(from: OrderStatus, to: OrderStatus, actor: ActorRole): Boolean {
        val allowed = if (actor == ActorRole.STAFF) ALLOWED_STAFF_TRANSITIONS[from] else ALLOWED_CUSTOMER_TRANSITIONS[from]
        return allowed?.contains(to) == true
    }

    fun transitionOrderStatus(
        state: DiningState,
        orderId: String,
        nextStatus: OrderStatus,
        actor: ActorRole,
        nowMillis: Long = System.currentTimeMillis()
    ): EngineResult<TransitionOrderValue> {
        val existing = state.orders.firstOrNull { it.id == orderId }
            ?: return EngineResult.Failure("Order $orderId was not found.")

        if (!canTransitionOrderStatus(existing.status, nextStatus, actor)) {
            val msg = if (actor == ActorRole.CUSTOMER && nextStatus == OrderStatus.CANCELLED) {
                "Orders can only be cancelled while they are still New."
            } else {
                "Cannot move order from ${existing.status.label} to ${nextStatus.label}."
            }
            return EngineResult.Failure(msg)
        }

        val updatedOrder = existing.copy(
            status = nextStatus,
            updatedAtMillis = nowMillis,
            readyAtMillis = if (nextStatus == OrderStatus.READY) nowMillis else existing.readyAtMillis,
            servedAtMillis = if (nextStatus == OrderStatus.SERVED) nowMillis else existing.servedAtMillis,
            cancelledAtMillis = if (nextStatus == OrderStatus.CANCELLED) nowMillis else existing.cancelledAtMillis,
            cancelledBy = if (nextStatus == OrderStatus.CANCELLED) actor else existing.cancelledBy,
            history = existing.history + OrderStatusEvent(nextStatus, nowMillis, actor)
        )

        var notification: DiningNotification? = null
        var nextNotificationNumber = state.counters.nextNotificationNumber
        var nextNotifications = state.notifications

        if (actor == ActorRole.CUSTOMER && nextStatus == OrderStatus.CANCELLED) {
            val heading = formatOrderHeading(existing.tableLabel, existing.seat, existing.guestName)
            notification = DiningNotification(
                id = "NTF-$nextNotificationNumber",
                kind = NotificationKind.ORDER_CANCELLED,
                orderId = existing.id,
                tableId = existing.tableId,
                tableLabel = existing.tableLabel,
                seat = existing.seat,
                guestName = existing.guestName,
                itemsSummary = formatItemsSummary(existing.items),
                totalInr = existing.totalInr,
                message = "Cancelled by guest · $heading · ${existing.id}",
                createdAtMillis = nowMillis,
                seen = false
            )
            nextNotificationNumber += 1
            nextNotifications = listOf(notification) + state.notifications
        } else if (nextStatus == OrderStatus.READY) {
            val heading = formatOrderHeading(existing.tableLabel, existing.seat, existing.guestName)
            notification = DiningNotification(
                id = "NTF-$nextNotificationNumber",
                kind = NotificationKind.ORDER_READY,
                orderId = existing.id,
                tableId = existing.tableId,
                tableLabel = existing.tableLabel,
                seat = existing.seat,
                guestName = existing.guestName,
                itemsSummary = formatItemsSummary(existing.items),
                totalInr = existing.totalInr,
                message = "Ready to serve · $heading · ${existing.id}",
                createdAtMillis = nowMillis,
                seen = false
            )
            nextNotificationNumber += 1
            nextNotifications = listOf(notification) + state.notifications
        }

        var nextActiveIds = state.activeTableIds
        var nextTokenNumber = state.counters.nextTableTokenNumber
        var rotatedTableCodeId: String? = null

        if (nextStatus == OrderStatus.SERVED) {
            val (code, ids, token) = allocateNextTableId(state, existing.tableId)
            rotatedTableCodeId = code
            nextActiveIds = ids
            nextTokenNumber = token
        }

        val nextState = state.copy(
            orders = state.orders.map { if (it.id == orderId) updatedOrder else it },
            notifications = nextNotifications,
            counters = state.counters.copy(
                nextNotificationNumber = nextNotificationNumber,
                nextTableTokenNumber = nextTokenNumber
            ),
            activeTableIds = nextActiveIds
        )

        return EngineResult.Success(nextState, TransitionOrderValue(updatedOrder, notification, rotatedTableCodeId))
    }

    fun closeTableSession(
        state: DiningState,
        tableId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): EngineResult<TableSession> {
        val openSession = getOpenSessionForTable(state, tableId)
            ?: return EngineResult.Failure("This table has no open session.")

        val openOrdersCount = state.orders.count { it.sessionId == openSession.id && isOpenOrderStatus(it.status) }
        if (openOrdersCount > 0) {
            val noun = if (openOrdersCount == 1) "order is" else "orders are"
            val pronoun = if (openOrdersCount == 1) "it" else "them"
            return EngineResult.Failure("Cannot bill out while $openOrdersCount $noun still open. Serve or cancel $pronoun first.")
        }

        val closedSession = openSession.copy(closedAtMillis = nowMillis)
        val (_, nextIds, nextToken) = allocateNextTableId(state, tableId)

        val nextState = state.copy(
            sessions = state.sessions.map { if (it.id == openSession.id) closedSession else it },
            activeTableIds = nextIds,
            counters = state.counters.copy(nextTableTokenNumber = nextToken)
        )
        return EngineResult.Success(nextState, closedSession)
    }

    fun deriveTableState(state: DiningState, table: TableConfig): DerivedTableState {
        val session = getOpenSessionForTable(state, table.id)
        val tableCodeId = getActiveTableId(state, table.id)
        if (session == null) {
            return DerivedTableState(
                table = table,
                tableCodeId = tableCodeId,
                session = null,
                orders = emptyList(),
                openOrders = emptyList(),
                status = TableVisualState.AVAILABLE,
                newOrderCount = 0,
                preparingOrderCount = 0,
                readyOrderCount = 0,
                servedOrderCount = 0,
                openOrderCount = 0,
                sessionTotalInr = 0,
                latestActiveOrder = null
            )
        }

        val orders = state.orders.filter { it.sessionId == session.id }.sortedBy { it.createdAtMillis }
        var newCount = 0
        var prepCount = 0
        var readyCount = 0
        var servedCount = 0
        var sessionTotal = 0
        val openOrders = mutableListOf<DiningOrder>()

        for (order in orders) {
            if (order.status != OrderStatus.CANCELLED) sessionTotal += order.totalInr
            when (order.status) {
                OrderStatus.NEW -> {
                    newCount += 1; openOrders += order
                }
                OrderStatus.PREPARING -> {
                    prepCount += 1; openOrders += order
                }
                OrderStatus.READY -> {
                    readyCount += 1; openOrders += order
                }
                OrderStatus.SERVED -> servedCount += 1
                OrderStatus.CANCELLED -> Unit
            }
        }

        val status = when {
            readyCount > 0 -> TableVisualState.READY_TO_SERVE
            newCount > 0 || prepCount > 0 -> TableVisualState.ORDER_ACTIVE
            else -> TableVisualState.OCCUPIED
        }

        return DerivedTableState(
            table = table,
            tableCodeId = tableCodeId,
            session = session,
            orders = orders,
            openOrders = openOrders,
            status = status,
            newOrderCount = newCount,
            preparingOrderCount = prepCount,
            readyOrderCount = readyCount,
            servedOrderCount = servedCount,
            openOrderCount = openOrders.size,
            sessionTotalInr = sessionTotal,
            latestActiveOrder = openOrders.lastOrNull()
        )
    }

    fun deriveAllTableStates(state: DiningState): List<DerivedTableState> =
        DiningTables.TABLES.map { deriveTableState(state, it) }

    fun computeRoomKpis(state: DiningState, nowMillis: Long): RoomKpis {
        val tableStates = deriveAllTableStates(state)
        val tablesOccupied = tableStates.count { it.session != null }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        var activeOrders = 0
        var ordersToday = 0
        var revenueToday = 0
        var prepTotalMs = 0L
        var prepCount = 0

        for (order in state.orders) {
            if (isOpenOrderStatus(order.status)) activeOrders += 1
            val createdCal = Calendar.getInstance().apply { timeInMillis = order.createdAtMillis }
            val sameDay = createdCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                createdCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
            if (!sameDay) continue

            ordersToday += 1
            if (order.status == OrderStatus.SERVED) revenueToday += order.totalInr
            val finishMillis = order.readyAtMillis ?: order.servedAtMillis
            if (finishMillis != null && finishMillis >= order.createdAtMillis) {
                prepTotalMs += finishMillis - order.createdAtMillis
                prepCount += 1
            }
        }

        val avgPrep = if (prepCount > 0) {
            ((prepTotalMs / prepCount.toDouble() / 60_000.0) * 10.0).roundToInt() / 10.0
        } else null

        return RoomKpis(
            activeOrders = activeOrders,
            tablesOccupied = tablesOccupied,
            tablesTotal = DiningTables.TABLES.size,
            ordersToday = ordersToday,
            revenueTodayInr = revenueToday,
            avgPrepMinutes = avgPrep
        )
    }

    fun getDeliveredOrderHistory(state: DiningState): List<DiningOrder> =
        state.orders
            .filter { it.status == OrderStatus.SERVED }
            .sortedByDescending { it.servedAtMillis ?: it.updatedAtMillis }

    fun getDeviceOrdersForCurrentSession(
        state: DiningState,
        tableId: String,
        deviceOrderIds: List<String>
    ): List<DiningOrder> {
        val session = getOpenSessionForTable(state, tableId) ?: return emptyList()
        val idSet = deviceOrderIds.toSet()
        return state.orders
            .filter { it.sessionId == session.id && it.id in idSet }
            .sortedByDescending { it.createdAtMillis }
    }

    fun findOrderByIdAndTable(state: DiningState, orderId: String, tableId: String): DiningOrder? {
        val normalized = orderId.trim().uppercase(Locale.US)
        if (normalized.isEmpty()) return null
        return state.orders.firstOrNull { it.id.uppercase(Locale.US) == normalized && it.tableId == tableId }
    }

    fun getNextStaffStatus(status: OrderStatus): OrderStatus? = when (status) {
        OrderStatus.NEW -> OrderStatus.PREPARING
        OrderStatus.PREPARING -> OrderStatus.READY
        OrderStatus.READY -> OrderStatus.SERVED
        else -> null
    }

    fun getStaffActionLabel(status: OrderStatus): String? = when (status) {
        OrderStatus.NEW -> "Start preparing"
        OrderStatus.PREPARING -> "Mark ready"
        OrderStatus.READY -> "Mark served"
        else -> null
    }

    fun formatRupees(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(INDIAN_LOCALE)
        return "₹${formatter.format(amount)}"
    }

    fun formatItemsSummary(items: List<OrderLineSnapshot>): String =
        items.joinToString(", ") { "${it.qty}× ${it.name}" }

    fun formatOrderHeading(tableLabel: String, seat: Int?, guestName: String): String =
        buildList {
            add(tableLabel)
            if (seat != null) add("Seat $seat")
            if (guestName.isNotBlank()) add(guestName.trim())
        }.joinToString(" · ")

    fun formatTimeAgo(epochMillis: Long, nowMillis: Long): String {
        val diffSec = max(0L, (nowMillis - epochMillis) / 1000L)
        if (diffSec < 45L) return "just now"
        val diffMin = diffSec / 60L
        if (diffMin < 60L) return "${diffMin}m ago"
        val diffHr = diffMin / 60L
        if (diffHr < 24L) return "${diffHr}h ago"
        return "${diffHr / 24L}d ago"
    }

    fun formatElapsedCompact(epochMillis: Long, nowMillis: Long): String {
        val diffMin = max(0L, (nowMillis - epochMillis) / 60_000L)
        if (diffMin < 1L) return "<1m"
        if (diffMin < 60L) return "${diffMin}m"
        val hr = diffMin / 60L
        val rem = diffMin % 60L
        return if (rem == 0L) "${hr}h" else "${hr}h ${rem}m"
    }

    fun formatClockTime(epochMillis: Long): String =
        SimpleDateFormat("h:mm a", INDIAN_LOCALE).format(Date(epochMillis))

    fun formatShortDate(epochMillis: Long): String =
        SimpleDateFormat("d MMM", INDIAN_LOCALE).format(Date(epochMillis))

    fun formatLiveTimestamp(epochMillis: Long): String =
        SimpleDateFormat("EEEE, dd-MM-yy · h:mm a", INDIAN_LOCALE).format(Date(epochMillis))

    data class ContactValidation(
        val valid: Boolean,
        val nameError: String? = null,
        val emailError: String? = null,
        val messageError: String? = null
    )

    fun validateContactForm(name: String, email: String, message: String): ContactValidation {
        val nameErr = if (name.trim().length < 2) "Please enter your full name (at least 2 characters)." else null
        val emailErr = if (!EMAIL_REGEX.matches(email.trim())) "Please enter a valid email address." else null
        val msgErr = if (message.trim().length < 10) "Please include a short note (at least 10 characters)." else null
        return ContactValidation(
            valid = nameErr == null && emailErr == null && msgErr == null,
            nameError = nameErr,
            emailError = emailErr,
            messageError = msgErr
        )
    }
}
