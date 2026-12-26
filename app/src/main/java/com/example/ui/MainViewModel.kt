package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ResutoranApplication
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorId
import com.example.data.NavSectionId
import com.example.dining.ActorRole
import com.example.dining.DeviceDiningState
import com.example.dining.DiningEngine
import com.example.dining.DiningFlags
import com.example.dining.DiningNotification
import com.example.dining.DiningPreferences
import com.example.dining.DiningState
import com.example.dining.DiningTables
import com.example.dining.DraftLine
import com.example.dining.EngineResult
import com.example.dining.NotificationKind
import com.example.dining.OrderLineInput
import com.example.dining.OrderLimits
import com.example.dining.OrderStatus
import com.example.dining.PlaceOrderInput
import com.example.dining.TableHighlightState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class AppViewMode {
    LANDING,
    SHOWCASE,
    STORY,
    DINING
}

enum class DiningRole {
    CUSTOMER,
    RESTAURANT
}

enum class RestaurantTab(val label: String) {
    ROOM("Live Room"),
    KITCHEN("Kitchen"),
    TABLES("Tables"),
    PRICES("Prices")
}

data class ShowcaseUiState(
    val viewMode: AppViewMode = AppViewMode.LANDING,
    val diningRole: DiningRole = DiningRole.CUSTOMER,
    val restaurantTab: RestaurantTab = RestaurantTab.ROOM,
    val selectedRestaurantTableId: String? = null,
    val showcaseCategory: FlavorCategory = FlavorCategory.ALL,
    val currentFlavor: FlavorId = FlavorId.CLASSIC,
    val slideDirection: Int = 1,
    val tableView: Boolean = true,
    val autoSpin: Boolean = false,
    val exploded: Boolean = false,
    val activeDrawerSection: NavSectionId? = null,
    val shopOpen: Boolean = false,
    val contactOpen: Boolean = false,
    val staffUnlocked: Boolean = !DiningFlags.STAFF_PIN_ENABLED,
    val pinError: String? = null,
    val highlight: TableHighlightState? = null,
    val dismissedToastIds: Set<String> = emptySet(),
    val storyFocusFlavor: FlavorId? = null,
    val diningBannerMessage: String? = null,
    val diningErrorMessage: String? = null,
    val clockMillis: Long = System.currentTimeMillis()
)

data class MainUiState(
    val showcase: ShowcaseUiState = ShowcaseUiState(),
    val diningState: DiningState = DiningEngine.createEmptyDiningState(),
    val deviceState: DeviceDiningState = DeviceDiningState(deviceId = "dev-local"),
    val showcaseCart: Map<FlavorId, Int> = emptyMap(),
    val preferences: DiningPreferences = DiningPreferences()
) {
    val unreadNotifications: List<DiningNotification>
        get() = diningState.notifications.filter { !it.seen }

    val unreadCount: Int
        get() = unreadNotifications.size

    fun effectivePrice(id: FlavorId): Int =
        DiningEngine.getEffectivePrice(id, diningState.priceOverrides)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as ResutoranApplication).container.diningRepository
    private val uiState = MutableStateFlow(ShowcaseUiState())
    private var lastSeenNewestNotifId: String? = null

    val state: StateFlow<MainUiState> = combine(
        uiState,
        repository.diningStateFlow,
        repository.deviceStateFlow,
        repository.showcaseCartFlow,
        repository.preferencesFlow
    ) { showcase, dining, device, cart, prefs ->
        MainUiState(
            showcase = showcase,
            diningState = dining,
            deviceState = device,
            showcaseCart = cart,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        viewModelScope.launch {
            while (true) {
                delay(DiningFlags.CLOCK_TICK_MS)
                val now = System.currentTimeMillis()
                uiState.update { current ->
                    val expiredHighlight = current.highlight?.takeIf { it.expiresAtMillis > now }
                    current.copy(clockMillis = now, highlight = expiredHighlight)
                }
            }
        }
        viewModelScope.launch {
            repository.diningStateFlow.collect { dining ->
                val newest = dining.notifications.firstOrNull()
                if (newest != null && newest.id != lastSeenNewestNotifId) {
                    val wasInitialized = lastSeenNewestNotifId != null
                    lastSeenNewestNotifId = newest.id
                    if (wasInitialized && !newest.seen && newest.kind == NotificationKind.NEW_ORDER) {
                        triggerHighlight(newest.tableId, newest.seat)
                        val s = state.value
                        if (s.preferences.soundEnabled &&
                            s.showcase.viewMode == AppViewMode.DINING &&
                            s.showcase.diningRole == DiningRole.RESTAURANT
                        ) {
                            playOrderChime()
                        }
                    }
                } else if (newest == null && lastSeenNewestNotifId == null) {
                    lastSeenNewestNotifId = ""
                }
            }
        }
    }

    private fun triggerHighlight(tableId: String, seat: Int?) {
        val expires = System.currentTimeMillis() + DiningFlags.HIGHLIGHT_DURATION_MS
        uiState.update {
            it.copy(highlight = TableHighlightState(tableId, seat, expires))
        }
        viewModelScope.launch {
            delay(DiningFlags.HIGHLIGHT_DURATION_MS + 100L)
            val now = System.currentTimeMillis()
            uiState.update { current ->
                if (current.highlight != null && current.highlight.expiresAtMillis <= now) {
                    current.copy(highlight = null)
                } else {
                    current
                }
            }
        }
    }

    private fun playOrderChime() {
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        }
    }

    // Navigation & View Modes
    fun openLanding() {
        uiState.update {
            it.copy(
                viewMode = AppViewMode.LANDING,
                activeDrawerSection = null,
                shopOpen = false,
                contactOpen = false
            )
        }
    }

    fun openShowcase(category: FlavorCategory = FlavorCategory.ALL, initialFlavor: FlavorId? = null) {
        val filtered = FlavorCatalog.filterByCategory(category)
        val targetFlavor = when {
            initialFlavor != null && initialFlavor in filtered -> initialFlavor
            uiState.value.currentFlavor in filtered -> uiState.value.currentFlavor
            else -> filtered.firstOrNull() ?: FlavorId.CLASSIC
        }
        uiState.update {
            it.copy(
                viewMode = AppViewMode.SHOWCASE,
                showcaseCategory = category,
                currentFlavor = targetFlavor,
                exploded = false,
                activeDrawerSection = null
            )
        }
    }

    fun openScrollStory(focusFlavor: FlavorId? = null) {
        uiState.update {
            it.copy(
                viewMode = AppViewMode.STORY,
                storyFocusFlavor = focusFlavor,
                activeDrawerSection = null
            )
        }
    }

    fun openDining(role: DiningRole, tableId: String? = null) {
        uiState.update {
            it.copy(
                viewMode = AppViewMode.DINING,
                diningRole = role,
                activeDrawerSection = null,
                shopOpen = false,
                contactOpen = false,
                diningBannerMessage = null,
                diningErrorMessage = null
            )
        }
        if (role == DiningRole.CUSTOMER && tableId != null) {
            selectCustomerTable(tableId)
        }
    }

    fun setDiningRole(role: DiningRole) {
        uiState.update {
            it.copy(
                diningRole = role,
                diningBannerMessage = null,
                diningErrorMessage = null
            )
        }
    }

    fun setRestaurantTab(tab: RestaurantTab) {
        uiState.update { it.copy(restaurantTab = tab) }
    }

    fun selectRestaurantTable(tableId: String?) {
        uiState.update { it.copy(selectedRestaurantTableId = tableId) }
    }

    fun unlockStaffConsole(pin: String) {
        if (pin.trim() == DiningFlags.STAFF_PIN) {
            uiState.update { it.copy(staffUnlocked = true, pinError = null) }
        } else {
            uiState.update { it.copy(pinError = "Incorrect staff PIN.") }
        }
    }

    // Showcase actions
    fun selectShowcaseCategory(category: FlavorCategory) {
        val list = FlavorCatalog.filterByCategory(category)
        uiState.update { current ->
            val nextFlavor = if (current.currentFlavor in list) {
                current.currentFlavor
            } else {
                list.firstOrNull() ?: FlavorId.CLASSIC
            }
            current.copy(
                showcaseCategory = category,
                currentFlavor = nextFlavor,
                exploded = false,
                slideDirection = 1
            )
        }
    }

    fun selectFlavor(target: FlavorId) {
        val list = FlavorCatalog.filterByCategory(uiState.value.showcaseCategory)
        val currIdx = list.indexOf(uiState.value.currentFlavor)
        val nextIdx = list.indexOf(target)
        val dir = if (currIdx >= 0 && nextIdx >= 0 && list.size > 1) {
            val forward = (nextIdx - currIdx + list.size) % list.size
            val backward = (currIdx - nextIdx + list.size) % list.size
            if (forward <= backward) 1 else -1
        } else 1
        uiState.update {
            it.copy(
                currentFlavor = target,
                slideDirection = dir,
                exploded = false
            )
        }
    }

    fun stepFlavor(direction: Int) {
        val list = FlavorCatalog.filterByCategory(uiState.value.showcaseCategory)
        if (list.size <= 1) return
        val next = FlavorCatalog.nextFlavorId(list, uiState.value.currentFlavor, direction)
        uiState.update {
            it.copy(
                currentFlavor = next,
                slideDirection = if (direction >= 0) 1 else -1,
                exploded = false
            )
        }
    }

    fun setTableView(enabled: Boolean) {
        uiState.update { it.copy(tableView = enabled) }
    }

    fun toggleAutoSpin() {
        uiState.update { it.copy(autoSpin = !it.autoSpin) }
    }

    fun toggleExploded() {
        uiState.update { it.copy(exploded = !it.exploded) }
    }

    fun resetShowcaseView() {
        uiState.update {
            it.copy(tableView = true, autoSpin = false, exploded = false)
        }
    }

    fun setDrawerSection(section: NavSectionId?) {
        uiState.update { it.copy(activeDrawerSection = section) }
    }

    fun setShopOpen(open: Boolean) {
        uiState.update { it.copy(shopOpen = open) }
    }

    fun setContactOpen(open: Boolean) {
        uiState.update { it.copy(contactOpen = open) }
    }

    // Showcase Cart
    fun addToShowcaseCart(flavorId: FlavorId, quantity: Int = 1) {
        if (quantity <= 0) return
        viewModelScope.launch {
            val current = state.value.showcaseCart.toMutableMap()
            current[flavorId] = (current[flavorId] ?: 0) + quantity
            repository.saveShowcaseCart(current)
        }
    }

    fun updateShowcaseCartQty(flavorId: FlavorId, delta: Int) {
        viewModelScope.launch {
            val current = state.value.showcaseCart.toMutableMap()
            val next = (current[flavorId] ?: 0) + delta
            if (next <= 0) current.remove(flavorId) else current[flavorId] = next
            repository.saveShowcaseCart(current)
        }
    }

    fun clearShowcaseCart() {
        viewModelScope.launch {
            repository.saveShowcaseCart(emptyMap())
        }
    }

    // Customer Dining actions
    fun selectCustomerTable(tableId: String?) {
        viewModelScope.launch {
            repository.mutateDeviceState { dev ->
                val maxSeats = DiningTables.TABLES.firstOrNull { it.id == tableId }?.seats ?: 0
                val validSeat = dev.selectedSeat?.takeIf { it in 1..maxSeats }
                dev.copy(selectedTableId = tableId, selectedSeat = validSeat)
            }
        }
    }

    fun selectCustomerSeat(seat: Int?) {
        viewModelScope.launch {
            repository.mutateDeviceState { it.copy(selectedSeat = seat) }
        }
    }

    fun updateGuestName(name: String) {
        viewModelScope.launch {
            repository.mutateDeviceState { it.copy(guestName = name) }
        }
    }

    fun updateOrderNote(note: String) {
        viewModelScope.launch {
            repository.mutateDeviceState { it.copy(orderNote = note) }
        }
    }

    fun updateDraftQty(itemId: FlavorId, delta: Int) {
        viewModelScope.launch {
            repository.mutateDeviceState { dev ->
                val list = dev.draft.toMutableList()
                val idx = list.indexOfFirst { it.itemId == itemId }
                if (idx >= 0) {
                    val existing = list[idx]
                    val nextQty = (existing.qty + delta).coerceAtMost(OrderLimits.MAX_ITEM_QTY)
                    if (nextQty <= 0) list.removeAt(idx) else list[idx] = existing.copy(qty = nextQty)
                } else if (delta > 0) {
                    list.add(DraftLine(itemId = itemId, qty = delta.coerceAtMost(OrderLimits.MAX_ITEM_QTY)))
                }
                dev.copy(draft = list)
            }
        }
    }

    fun updateDraftNote(itemId: FlavorId, note: String) {
        viewModelScope.launch {
            repository.mutateDeviceState { dev ->
                val list = dev.draft.map {
                    if (it.itemId == itemId) it.copy(note = note.take(OrderLimits.MAX_ITEM_NOTE_LEN)) else it
                }
                dev.copy(draft = list)
            }
        }
    }

    fun clearDraft() {
        viewModelScope.launch {
            repository.mutateDeviceState { it.copy(draft = emptyList(), orderNote = "") }
        }
    }

    fun importShowcaseCartIntoDraft() {
        val cart = state.value.showcaseCart
        if (cart.isEmpty()) return
        viewModelScope.launch {
            repository.mutateDeviceState { dev ->
                val merged = dev.draft.associateBy { it.itemId }.toMutableMap()
                for ((id, qty) in cart) {
                    if (qty > 0) {
                        val curr = merged[id]
                        val nextQty = ((curr?.qty ?: 0) + qty).coerceAtMost(OrderLimits.MAX_ITEM_QTY)
                        merged[id] = DraftLine(id, nextQty, curr?.note ?: "")
                    }
                }
                dev.copy(draft = merged.values.toList())
            }
            uiState.update { it.copy(diningBannerMessage = "Imported showcase bag items into your table order.") }
        }
    }

    suspend fun placeTableOrder(tableCode: String = ""): EngineResult<*> {
        val snapshot = state.value
        val dev = snapshot.deviceState
        val tableId = dev.selectedTableId
            ?: return EngineResult.Failure("Please select a table first.")
        val now = System.currentTimeMillis()
        val input = PlaceOrderInput(
            tableId = tableId,
            seat = dev.selectedSeat,
            guestName = dev.guestName,
            tableCode = tableCode,
            orderNote = dev.orderNote,
            items = dev.draft.map { OrderLineInput(it.itemId.key, it.qty, it.note) },
            deviceId = dev.deviceId,
            lastDeviceOrderAtMillis = dev.lastOrderAtMillis
        )
        val result = repository.mutateDiningState { current ->
            when (val res = DiningEngine.placeOrder(current, input, now)) {
                is EngineResult.Success -> res.state to res
                is EngineResult.Failure -> current to res
            }
        }
        if (result is EngineResult.Success) {
            val placed = result.value.order
            repository.mutateDeviceState { currDev ->
                val updatedMap = currDev.myOrderIdsByTable.toMutableMap()
                val existingIds = updatedMap[tableId].orEmpty()
                updatedMap[tableId] = (existingIds + placed.id).distinct()
                currDev.copy(
                    draft = emptyList(),
                    orderNote = "",
                    lastOrderAtMillis = now,
                    myOrderIdsByTable = updatedMap
                )
            }
            triggerHighlight(placed.tableId, placed.seat)
            uiState.update {
                it.copy(
                    diningBannerMessage = "Order ${placed.id} sent to the kitchen for ${placed.tableLabel}.",
                    diningErrorMessage = null
                )
            }
        }
        return result
    }

    fun cancelOrderAsCustomer(orderId: String) {
        viewModelScope.launch {
            val res = repository.mutateDiningState { current ->
                when (val r = DiningEngine.transitionOrderStatus(current, orderId, OrderStatus.CANCELLED, ActorRole.CUSTOMER)) {
                    is EngineResult.Success -> r.state to r
                    is EngineResult.Failure -> current to r
                }
            }
            when (res) {
                is EngineResult.Success -> uiState.update {
                    it.copy(diningBannerMessage = "Order $orderId cancelled.", diningErrorMessage = null)
                }
                is EngineResult.Failure -> uiState.update {
                    it.copy(diningErrorMessage = res.error)
                }
            }
        }
    }

    fun attachFoundOrderToDevice(tableId: String, orderId: String) {
        viewModelScope.launch {
            repository.mutateDeviceState { dev ->
                val updated = dev.myOrderIdsByTable.toMutableMap()
                val list = updated[tableId].orEmpty()
                if (orderId !in list) {
                    updated[tableId] = list + orderId
                }
                dev.copy(myOrderIdsByTable = updated)
            }
        }
    }

    // Restaurant Desk actions
    fun transitionOrderAsStaff(orderId: String, nextStatus: OrderStatus) {
        viewModelScope.launch {
            val res = repository.mutateDiningState { current ->
                when (val r = DiningEngine.transitionOrderStatus(current, orderId, nextStatus, ActorRole.STAFF)) {
                    is EngineResult.Success -> r.state to r
                    is EngineResult.Failure -> current to r
                }
            }
            when (res) {
                is EngineResult.Success -> {
                    val rotated = res.value.rotatedTableCodeId
                    val msg = if (rotated != null) {
                        "Order $orderId marked ${nextStatus.label} · New table ID: $rotated"
                    } else {
                        "Order $orderId moved to ${nextStatus.label}."
                    }
                    uiState.update { it.copy(diningBannerMessage = msg, diningErrorMessage = null) }
                }
                is EngineResult.Failure -> uiState.update {
                    it.copy(diningErrorMessage = res.error)
                }
            }
        }
    }

    fun billOutTable(tableId: String) {
        viewModelScope.launch {
            val res = repository.mutateDiningState { current ->
                when (val r = DiningEngine.closeTableSession(current, tableId)) {
                    is EngineResult.Success -> r.state to r
                    is EngineResult.Failure -> current to r
                }
            }
            when (res) {
                is EngineResult.Success -> {
                    val tableLabel = DiningTables.TABLES.firstOrNull { it.id == tableId }?.label ?: tableId
                    uiState.update {
                        it.copy(
                            diningBannerMessage = "$tableLabel billed out and ready for the next party.",
                            diningErrorMessage = null
                        )
                    }
                }
                is EngineResult.Failure -> uiState.update {
                    it.copy(diningErrorMessage = res.error)
                }
            }
        }
    }

    fun markNotificationSeen(notificationId: String) {
        viewModelScope.launch {
            repository.mutateDiningState { current ->
                val next = current.notifications.map {
                    if (it.id == notificationId) it.copy(seen = true) else it
                }
                current.copy(notifications = next) to Unit
            }
            uiState.update { it.copy(dismissedToastIds = it.dismissedToastIds + notificationId) }
        }
    }

    fun markAllNotificationsSeen() {
        viewModelScope.launch {
            repository.mutateDiningState { current ->
                val next = current.notifications.map { it.copy(seen = true) }
                current.copy(notifications = next) to Unit
            }
        }
    }

    fun dismissToast(notificationId: String) {
        uiState.update { it.copy(dismissedToastIds = it.dismissedToastIds + notificationId) }
    }

    fun toggleSoundEnabled() {
        val next = !state.value.preferences.soundEnabled
        viewModelScope.launch {
            repository.setSoundEnabled(next)
            if (next) playOrderChime()
        }
    }

    suspend fun saveMenuPriceImmediate(itemId: FlavorId, rawPrice: String): EngineResult<Pair<FlavorId, Int>> {
        val res = repository.mutateDiningState { current ->
            when (val r = DiningEngine.setMenuPriceOverride(current, itemId, rawPrice)) {
                is EngineResult.Success -> r.state to r
                is EngineResult.Failure -> current to r
            }
        }
        when (res) {
            is EngineResult.Success -> {
                val name = FlavorCatalog.ITEMS[itemId]?.name ?: itemId.key
                uiState.update {
                    it.copy(
                        diningBannerMessage = "$name price updated to ${DiningEngine.formatRupees(res.value.second)}.",
                        diningErrorMessage = null
                    )
                }
            }
            is EngineResult.Failure -> uiState.update {
                it.copy(diningErrorMessage = res.error)
            }
        }
        return res
    }

    fun resetMenuPrice(itemId: FlavorId? = null) {
        viewModelScope.launch {
            repository.mutateDiningState { current ->
                DiningEngine.resetMenuPriceOverride(current, itemId) to Unit
            }
            val msg = if (itemId == null) {
                "All menu prices reset to catalog defaults."
            } else {
                val name = FlavorCatalog.ITEMS[itemId]?.name ?: itemId.key
                "$name price reset to catalog default."
            }
            uiState.update { it.copy(diningBannerMessage = msg, diningErrorMessage = null) }
        }
    }

    fun clearDiningMessages() {
        uiState.update { it.copy(diningBannerMessage = null, diningErrorMessage = null) }
    }
}
