package com.example.ui.dining

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FlavorId
import com.example.dining.DiningEngine
import com.example.dining.EngineResult
import com.example.dining.OrderStatus
import com.example.ui.MainUiState
import com.example.ui.RestaurantTab
import com.example.ui.theme.NocturneColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestaurantDiningScreen(
    uiState: MainUiState,
    onUnlockStaff: (String) -> Unit,
    onSelectTab: (RestaurantTab) -> Unit,
    onSelectTable: (String?) -> Unit,
    onTransitionOrder: (String, OrderStatus) -> Unit,
    onBillOutTable: (String) -> Unit,
    onMarkNotificationSeen: (String) -> Unit,
    onMarkAllNotificationsSeen: () -> Unit,
    onDismissToast: (String) -> Unit,
    onToggleSound: () -> Unit,
    onSaveMenuPrice: suspend (FlavorId, String) -> EngineResult<Pair<FlavorId, Int>>,
    onResetMenuPrice: (FlavorId?) -> Unit,
    onOpenCustomerTable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val showcase = uiState.showcase
    val dining = uiState.diningState
    val now = showcase.clockMillis

    if (!showcase.staffUnlocked) {
        var pinInput by remember { mutableStateOf("") }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(NocturneColors.BgRadialTop, NocturneColors.BgObsidian)))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NocturneColors.CardSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text("Staff Console PIN", style = MaterialTheme.typography.headlineMedium)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("Enter 4-digit staff PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = showcase.pinError != null,
                        supportingText = showcase.pinError?.let { e -> { Text(e) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUnlockStaff(pinInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Unlock Desk")
                    }
                }
            }
        }
        return
    }

    val tableStates = remember(dining) { DiningEngine.deriveAllTableStates(dining) }
    val kpis = remember(dining, now) { DiningEngine.computeRoomKpis(dining, now) }
    val delivered = remember(dining) { DiningEngine.getDeliveredOrderHistory(dining) }
    val unread = uiState.unreadNotifications
    val activeToasts = remember(unread, showcase.dismissedToastIds) {
        unread.filter { it.id !in showcase.dismissedToastIds }.take(2)
    }

    var bellOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NocturneColors.BgRadialTop, NocturneColors.BgObsidian)))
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
            // Top Console Tabs + Notification Bell
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    RestaurantTab.entries.forEach { tab ->
                        val active = showcase.restaurantTab == tab
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("restaurant_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (active) NocturneColors.CaramelInk else Color.White,
                                    fontSize = 12.sp
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { bellOpen = true },
                        modifier = Modifier.testTag("restaurant_notification_bell")
                    ) {
                        Box {
                            Icon(
                                imageVector = if (unread.isEmpty()) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                                contentDescription = "Order alerts (${unread.size} unread)",
                                tint = if (unread.isNotEmpty()) MaterialTheme.colorScheme.primary else Color.White
                            )
                            if (unread.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = unread.size.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 9.sp)
                                    )
                                }
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = bellOpen,
                        onDismissRequest = { bellOpen = false },
                        modifier = Modifier
                            .widthIn(min = 260.dp, max = 320.dp)
                            .background(NocturneColors.CardElevated)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(if (uiState.preferences.soundEnabled) "Chime Sound: ON" else "Chime Sound: OFF")
                            },
                            leadingIcon = {
                                Icon(
                                    if (uiState.preferences.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    null
                                )
                            },
                            onClick = onToggleSound
                        )
                        if (unread.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Mark all ${unread.size} alerts seen") },
                                onClick = {
                                    onMarkAllNotificationsSeen()
                                    bellOpen = false
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            unread.take(6).forEach { notif ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(notif.message, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = DiningEngine.formatTimeAgo(notif.createdAtMillis, now),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    onClick = {
                                        onMarkNotificationSeen(notif.id)
                                        onSelectTab(RestaurantTab.ROOM)
                                        onSelectTable(notif.tableId)
                                        bellOpen = false
                                    }
                                )
                            }
                        } else {
                            DropdownMenuItem(
                                text = { Text("All caught up — no unread alerts") },
                                onClick = { bellOpen = false }
                            )
                        }
                    }
                }
            }

            // Persistent Order Toast Alerts
            activeToasts.forEach { toast ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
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
                            Text(
                                text = "INCOMING ALERT · ${DiningEngine.formatTimeAgo(toast.createdAtMillis, now).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { onDismissToast(toast.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss alert")
                            }
                        }
                        Text(toast.message, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onMarkNotificationSeen(toast.id)
                                    onSelectTab(RestaurantTab.ROOM)
                                    onSelectTable(toast.tableId)
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("View ${toast.tableLabel}")
                            }
                            OutlinedButton(
                                onClick = { onMarkNotificationSeen(toast.id) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Mark seen")
                            }
                        }
                    }
                }
            }

            // Status banners
            showcase.diningBannerMessage?.let { StatusBannerCard(it, isError = false) }
            showcase.diningErrorMessage?.let { StatusBannerCard(it, isError = true) }

            when (showcase.restaurantTab) {
                RestaurantTab.ROOM -> RoomOverviewSection(
                    kpis = kpis,
                    tableStates = tableStates,
                    selectedTableId = showcase.selectedRestaurantTableId,
                    highlight = showcase.highlight,
                    nowMillis = now,
                    onSelectTable = onSelectTable,
                    onTransitionOrder = onTransitionOrder,
                    onBillOutTable = onBillOutTable
                )

                RestaurantTab.KITCHEN -> KitchenBoardSection(
                    orders = dining.orders,
                    nowMillis = now,
                    onTransitionOrder = onTransitionOrder
                )

                RestaurantTab.TABLES -> TablesAndQrSection(
                    tableStates = tableStates,
                    onBillOutTable = onBillOutTable,
                    onOpenCustomerTable = onOpenCustomerTable
                )

                RestaurantTab.PRICES -> MenuPriceEditorSection(
                    diningState = dining,
                    onSavePrice = onSaveMenuPrice,
                    onResetPrice = onResetMenuPrice
                )
            }

            DeliveredHistorySection(delivered = delivered)
        }
    }
}
