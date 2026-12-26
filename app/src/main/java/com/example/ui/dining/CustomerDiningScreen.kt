package com.example.ui.dining

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorId
import com.example.dining.DerivedTableState
import com.example.dining.DiningEngine
import com.example.dining.DiningFlags
import com.example.dining.DiningOrder
import com.example.dining.DiningTables
import com.example.dining.EngineResult
import com.example.dining.FieldErrors
import com.example.dining.OrderLimits
import com.example.dining.OrderStatus
import com.example.dining.TableConfig
import com.example.dining.TableVisualState
import com.example.ui.MainUiState
import com.example.ui.components.ItemThumbnail
import com.example.ui.theme.NocturneColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerDiningScreen(
    uiState: MainUiState,
    onSelectTable: (String?) -> Unit,
    onSelectSeat: (Int?) -> Unit,
    onUpdateGuestName: (String) -> Unit,
    onUpdateOrderNote: (String) -> Unit,
    onUpdateDraftQty: (FlavorId, Int) -> Unit,
    onUpdateDraftNote: (FlavorId, String) -> Unit,
    onClearDraft: () -> Unit,
    onImportShowcaseCart: () -> Unit,
    onPlaceOrder: suspend (String) -> EngineResult<*>,
    onCancelOrder: (String) -> Unit,
    onAttachFoundOrder: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dining = uiState.diningState
    val dev = uiState.deviceState
    val now = uiState.showcase.clockMillis
    val tableStates = remember(dining) { DiningEngine.deriveAllTableStates(dining) }
    val selectedTable = remember(dev.selectedTableId) {
        DiningTables.TABLES.firstOrNull { it.id == dev.selectedTableId }
    }
    val selectedTableState = remember(tableStates, dev.selectedTableId) {
        tableStates.firstOrNull { it.table.id == dev.selectedTableId }
    }

    var hubTabIndex by remember { mutableStateOf(0) } // 0 = Pick Table, 1 = Available Menu
    var menuCategory by remember { mutableStateOf(FlavorCategory.ALL) }
    var tableCodeInput by remember { mutableStateOf("") }
    var fieldErrors by remember { mutableStateOf(FieldErrors()) }
    var submitting by remember { mutableStateOf(false) }
    var findOrderInput by remember { mutableStateOf("") }
    var findOrderError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val myDeviceOrders = remember(dining, dev.selectedTableId, dev.myOrderIdsByTable) {
        val tid = dev.selectedTableId ?: return@remember emptyList()
        DiningEngine.getDeviceOrdersForCurrentSession(
            state = dining,
            tableId = tid,
            deviceOrderIds = dev.myOrderIdsByTable[tid].orEmpty()
        )
    }

    val draftQtyMap = remember(dev.draft) { dev.draft.associate { it.itemId to it.qty } }
    val draftNoteMap = remember(dev.draft) { dev.draft.associate { it.itemId to it.note } }
    val draftUnits = dev.draft.sumOf { it.qty }
    val draftSubtotal = dev.draft.sumOf {
        DiningEngine.getEffectivePrice(it.itemId, dining.priceOverrides) * it.qty
    }
    val showcaseCartCount = uiState.showcaseCart.values.sum()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(NocturneColors.BgRadialTop, NocturneColors.BgObsidian))
            )
    ) {
        val isWide = maxWidth >= 860.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1140.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Banner messages
                uiState.showcase.diningBannerMessage?.let { msg ->
                    StatusBannerCard(message = msg, isError = false)
                }
                uiState.showcase.diningErrorMessage?.let { msg ->
                    StatusBannerCard(message = msg, isError = true)
                }

                if (selectedTable == null) {
                    // HUB MODE: Table Picker vs Available Menu
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Which table are you at?", "Available Menu").forEachIndexed { idx, label ->
                            val active = hubTabIndex == idx
                            Surface(
                                onClick = { hubTabIndex = idx },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (active) NocturneColors.CaramelInk else Color.White
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    if (hubTabIndex == 0) {
                        Text(
                            text = "Select your table to browse the live menu and send orders straight to our kitchen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Table Cards Grid
                        tableStates.chunked(if (isWide) 4 else 2).forEach { rowTables ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTables.forEach { st ->
                                    TablePickerCard(
                                        state = st,
                                        onClick = { onSelectTable(st.table.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowTables.size < (if (isWide) 4 else 2)) Spacer(Modifier.weight(1f))
                            }
                        }

                        Text(
                            text = "TAP A TABLE ON THE FLOOR MAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FloorPlanCanvas(
                            tableStates = tableStates,
                            selectedTableId = null,
                            highlight = uiState.showcase.highlight,
                            nowMillis = now,
                            onSelectTable = { onSelectTable(it) }
                        )
                    } else {
                        // Read-only Available Menu Preview encouraging table selection
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pick your table first to start ordering.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { hubTabIndex = 0 }) {
                                    Text("Choose Table")
                                }
                            }
                        }
                        FlavorCatalog.FLAVOR_ORDER.forEach { fId ->
                            val cfg = FlavorCatalog.ITEMS.getValue(fId)
                            val price = DiningEngine.getEffectivePrice(fId, dining.priceOverrides)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NocturneColors.CardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ItemThumbnail(fId, modifier = Modifier.size(54.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cfg.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${cfg.volumeLabel} · ${cfg.tagline}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = DiningEngine.formatRupees(price),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // TABLE SELECTED MODE
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NocturneColors.CardSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(
                                    onClick = { onSelectTable(null) },
                                    modifier = Modifier.testTag("change_table_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Change table",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${selectedTable.label} · ${selectedTable.area}",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "${selectedTable.seats} seats · ID: ${selectedTableState?.tableCodeId ?: ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                onClick = { onSelectTable(null) },
                                shape = RoundedCornerShape(999.dp),
                                color = NocturneColors.CardElevated,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Switch",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    val menuBrowserBlock: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    FlavorCategory.ALL to "All",
                                    FlavorCategory.DRINKS to "Drinks",
                                    FlavorCategory.BIRYANI to "Biryani"
                                ).forEach { (cat, label) ->
                                    val selected = menuCategory == cat
                                    Surface(
                                        onClick = { menuCategory = cat },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = if (selected) NocturneColors.CaramelInk else Color.White
                                            ),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            FlavorCatalog.filterByCategory(menuCategory).forEach { fId ->
                                val cfg = FlavorCatalog.ITEMS.getValue(fId)
                                val price = DiningEngine.getEffectivePrice(fId, dining.priceOverrides)
                                val qty = draftQtyMap[fId] ?: 0
                                val note = draftNoteMap[fId] ?: ""
                                var noteOpen by remember(fId) { mutableStateOf(note.isNotEmpty()) }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = NocturneColors.CardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (qty > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ItemThumbnail(fId, modifier = Modifier.size(58.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(cfg.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${cfg.volumeLabel} · ${DiningEngine.formatRupees(price)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = cfg.shortNote,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onUpdateDraftQty(fId, -1) },
                                                    enabled = qty > 0,
                                                    modifier = Modifier.testTag("draft_dec_${fId.key}")
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease ${cfg.name}")
                                                }
                                                Text(
                                                    text = qty.toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                )
                                                IconButton(
                                                    onClick = { onUpdateDraftQty(fId, 1) },
                                                    modifier = Modifier.testTag("draft_inc_${fId.key}")
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase ${cfg.name}")
                                                }
                                            }
                                        }
                                        if (qty > 0) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(onClick = { noteOpen = !noteOpen }) {
                                                    Icon(Icons.Default.EditNote, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (note.isBlank()) "Add kitchen note" else "Edit note")
                                                }
                                            }
                                            AnimatedVisibility(visible = noteOpen) {
                                                OutlinedTextField(
                                                    value = note,
                                                    onValueChange = { onUpdateDraftNote(fId, it) },
                                                    label = { Text("Item note (max ${OrderLimits.MAX_ITEM_NOTE_LEN})") },
                                                    isError = fieldErrors.itemNotes.containsKey(fId.key),
                                                    supportingText = fieldErrors.itemNotes[fId.key]?.let { e -> { Text(e) } },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val orderCartAndTrackerBlock: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Draft Order Cart
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NocturneColors.CardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                                text = "TABLE CART",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "$draftUnits items · ${DiningEngine.formatRupees(draftSubtotal)}",
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                        }
                                        if (dev.draft.isNotEmpty()) {
                                            IconButton(onClick = onClearDraft) {
                                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear draft order")
                                            }
                                        }
                                    }

                                    if (showcaseCartCount > 0) {
                                        OutlinedButton(
                                            onClick = onImportShowcaseCart,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Download, null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Import $showcaseCartCount items from 3D Bag")
                                        }
                                    }

                                    // Seat chips
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "SEAT AT ${selectedTable.label.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val anySelected = dev.selectedSeat == null
                                            SeatChip(
                                                label = "Any",
                                                selected = anySelected,
                                                onClick = { onSelectSeat(null) }
                                            )
                                            for (s in 1..selectedTable.seats) {
                                                SeatChip(
                                                    label = "Seat $s",
                                                    selected = dev.selectedSeat == s,
                                                    onClick = { onSelectSeat(s) }
                                                )
                                            }
                                        }
                                    }

                                    val tfColors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                    )
                                    OutlinedTextField(
                                        value = dev.guestName,
                                        onValueChange = { onUpdateGuestName(it); fieldErrors = fieldErrors.copy(guestName = null) },
                                        label = { Text("Guest Name (optional)") },
                                        placeholder = { Text("Guest") },
                                        isError = fieldErrors.guestName != null,
                                        supportingText = fieldErrors.guestName?.let { e -> { Text(e) } },
                                        singleLine = true,
                                        colors = tfColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (DiningFlags.TABLE_CODE_REQUIRED) {
                                        OutlinedTextField(
                                            value = tableCodeInput,
                                            onValueChange = { tableCodeInput = it; fieldErrors = fieldErrors.copy(tableCode = null) },
                                            label = { Text("4-Digit Table Code") },
                                            isError = fieldErrors.tableCode != null,
                                            supportingText = fieldErrors.tableCode?.let { e -> { Text(e) } },
                                            singleLine = true,
                                            colors = tfColors,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    OutlinedTextField(
                                        value = dev.orderNote,
                                        onValueChange = { onUpdateOrderNote(it); fieldErrors = fieldErrors.copy(orderNote = null) },
                                        label = { Text("Order Note (spice level, extra ice, allergies)") },
                                        isError = fieldErrors.orderNote != null,
                                        supportingText = fieldErrors.orderNote?.let { e -> { Text(e) } },
                                        minLines = 2,
                                        colors = tfColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    val bannerError = fieldErrors.tableId ?: fieldErrors.items ?: fieldErrors.cooldown
                                    if (bannerError != null) {
                                        StatusBannerCard(message = bannerError, isError = true)
                                    }

                                    Button(
                                        onClick = {
                                            if (submitting) return@Button
                                            scope.launch {
                                                submitting = true
                                                val res = onPlaceOrder(tableCodeInput)
                                                fieldErrors = when (res) {
                                                    is EngineResult.Failure -> res.fieldErrors
                                                    is EngineResult.Success -> FieldErrors()
                                                }
                                                submitting = false
                                            }
                                        },
                                        enabled = !submitting,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("customer_place_order_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = NocturneColors.CaramelInk
                                        )
                                    ) {
                                        Text(
                                            if (submitting) "Sending Order..."
                                            else "${stringResource(R.string.action_place_order)} · ${DiningEngine.formatRupees(draftSubtotal)}"
                                        )
                                    }
                                }
                            }

                            // Live Order Tracker + Lookup
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NocturneColors.CardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Live Order Tracker",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }

                                    if (myDeviceOrders.isEmpty()) {
                                        Text(
                                            text = "No active orders from this device at ${selectedTable.label} yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        myDeviceOrders.forEach { order ->
                                            CustomerOrderTrackerCard(
                                                order = order,
                                                nowMillis = now,
                                                onCancel = { onCancelOrder(order.id) }
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = "FIND MY ORDER ON ${selectedTable.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = findOrderInput,
                                            onValueChange = { findOrderInput = it; findOrderError = null },
                                            label = { Text("Order ID (e.g. ORD-2001)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                val found = DiningEngine.findOrderByIdAndTable(
                                                    dining,
                                                    findOrderInput,
                                                    selectedTable.id
                                                )
                                                if (found != null) {
                                                    onAttachFoundOrder(selectedTable.id, found.id)
                                                    findOrderInput = ""
                                                    findOrderError = null
                                                } else {
                                                    findOrderError = "Order not found for ${selectedTable.label}."
                                                }
                                            },
                                            modifier = Modifier.height(52.dp)
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = "Find order")
                                        }
                                    }
                                    findOrderError?.let { err ->
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1.2f)) { menuBrowserBlock() }
                            Box(modifier = Modifier.weight(1f)) { orderCartAndTrackerBlock() }
                        }
                    } else {
                        menuBrowserBlock()
                        orderCartAndTrackerBlock()
                    }
                }
            }
        }
    }
}

@Composable
private fun TablePickerCard(
    state: DerivedTableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAvailable = state.status == TableVisualState.AVAILABLE
    val accent = if (isAvailable) NocturneColors.EmeraldAvailable else NocturneColors.CrimsonSoft
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.testTag("pick_table_${state.table.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TableRestaurant,
                    contentDescription = state.table.label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isAvailable) "Available" else "${state.openOrderCount} active",
                        style = MaterialTheme.typography.labelSmall.copy(color = accent, fontSize = 10.sp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(state.table.label, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${state.table.area} · ${state.table.seats} seats",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "ID: ${state.tableCodeId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SeatChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (selected) NocturneColors.CaramelInk else Color.White,
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun CustomerOrderTrackerCard(
    order: DiningOrder,
    nowMillis: Long,
    onCancel: () -> Unit
) {
    val steps = listOf(OrderStatus.NEW, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.SERVED)
    val currentStepIdx = steps.indexOf(order.status)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NocturneColors.CardElevated,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${order.id} · ${order.status.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (order.status == OrderStatus.READY) NocturneColors.EmeraldAvailable
                        else if (order.status == OrderStatus.CANCELLED) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${DiningEngine.formatRupees(order.totalInr)} · ${DiningEngine.formatTimeAgo(order.createdAtMillis, nowMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (order.status == OrderStatus.NEW) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Cancel, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel")
                    }
                }
            }

            if (order.status != OrderStatus.CANCELLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    steps.forEachIndexed { idx, st ->
                        val reached = currentStepIdx >= idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (reached) NocturneColors.EmeraldAvailable else NocturneColors.CardMuted
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reached) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = if (reached) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            order.items.forEach { line ->
                Text(
                    text = "${line.qty}× ${line.name}" + if (line.note.isNotBlank()) " (${line.note})" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.orderNote.isNotBlank()) {
                Text(
                    text = "Note: ${order.orderNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun StatusBannerCard(message: String, isError: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else NocturneColors.EmeraldSurface,
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            else NocturneColors.EmeraldAvailable.copy(alpha = 0.55f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else NocturneColors.EmeraldAvailable
            ),
            modifier = Modifier.padding(12.dp)
        )
    }
}
