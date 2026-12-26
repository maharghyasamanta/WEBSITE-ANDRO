package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorId
import com.example.dining.DiningEngine
import com.example.ui.AppViewMode
import com.example.ui.DiningRole
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.CartModalDialog
import com.example.ui.components.ContactModalDialog
import com.example.ui.components.ResutoranHeader
import com.example.ui.components.SectionDrawerDialog
import com.example.ui.dining.CustomerDiningScreen
import com.example.ui.dining.RestaurantDiningScreen
import com.example.ui.landing.LandingScreen
import com.example.ui.showcase.ShowcaseScreen
import com.example.ui.story.ScrollStoryScreen
import com.example.ui.theme.NocturneColors
import com.example.ui.theme.ResutoranTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ResutoranTheme {
                ResutoranApp()
            }
        }
    }
}

@Composable
fun ResutoranApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val showcase = uiState.showcase
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val cartCount = uiState.showcaseCart.values.sum()
    val activeOrdersCount = uiState.diningState.orders.count { DiningEngine.isOpenOrderStatus(it.status) }
    val unreadCount = uiState.unreadCount

    // Back navigation across custom viewMode / drawer / sub-states
    BackHandler(
        enabled = showcase.viewMode != AppViewMode.LANDING ||
            showcase.activeDrawerSection != null ||
            showcase.shopOpen ||
            showcase.contactOpen
    ) {
        when {
            showcase.activeDrawerSection != null -> viewModel.setDrawerSection(null)
            showcase.shopOpen -> viewModel.setShopOpen(false)
            showcase.contactOpen -> viewModel.setContactOpen(false)
            showcase.viewMode == AppViewMode.DINING &&
                showcase.diningRole == DiningRole.CUSTOMER &&
                uiState.deviceState.selectedTableId != null -> viewModel.selectCustomerTable(null)
            else -> viewModel.openLanding()
        }
    }

    val addItemWithFeedback: (FlavorId) -> Unit = { id ->
        viewModel.addToShowcaseCart(id, 1)
        val name = FlavorCatalog.ITEMS[id]?.name ?: id.key
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Added $name to bag")
        }
    }

    Scaffold(
        containerColor = NocturneColors.BgObsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (showcase.viewMode) {
                AppViewMode.LANDING -> LandingScreen(
                    clockMillis = showcase.clockMillis,
                    activeOrdersCount = activeOrdersCount,
                    unreadAlertsCount = unreadCount,
                    priceOverrides = uiState.diningState.priceOverrides,
                    onOpenDining = { role -> viewModel.openDining(role) },
                    onOpenShowcase = { cat, flavor -> viewModel.openShowcase(cat, flavor) },
                    onOpenStory = { flavor -> viewModel.openScrollStory(flavor) },
                    onAddToCart = addItemWithFeedback
                )

                AppViewMode.SHOWCASE -> ShowcaseScreen(
                    category = showcase.showcaseCategory,
                    activeFlavor = showcase.currentFlavor,
                    tableView = showcase.tableView,
                    autoSpin = showcase.autoSpin,
                    exploded = showcase.exploded,
                    priceOverrides = uiState.diningState.priceOverrides,
                    onSelectCategory = viewModel::selectShowcaseCategory,
                    onSelectFlavor = viewModel::selectFlavor,
                    onStepFlavor = viewModel::stepFlavor,
                    onSetTableView = viewModel::setTableView,
                    onToggleAutoSpin = viewModel::toggleAutoSpin,
                    onToggleExploded = viewModel::toggleExploded,
                    onResetView = viewModel::resetShowcaseView,
                    onAddToCart = addItemWithFeedback,
                    onOpenDrawer = viewModel::setDrawerSection,
                    onOpenStory = { viewModel.openScrollStory(showcase.currentFlavor) }
                )

                AppViewMode.STORY -> ScrollStoryScreen(
                    focusFlavor = showcase.storyFocusFlavor,
                    priceOverrides = uiState.diningState.priceOverrides,
                    onAddToCart = addItemWithFeedback,
                    onOpenIn3D = { flavor -> viewModel.openShowcase(FlavorCategory.ALL, flavor) },
                    onOpenDineIn = { viewModel.openDining(DiningRole.CUSTOMER) }
                )

                AppViewMode.DINING -> DiningHostScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }

            // Floating Nocturne Studio Header
            ResutoranHeader(
                viewMode = showcase.viewMode,
                cartCount = cartCount,
                unreadAlerts = unreadCount,
                onBrandClick = viewModel::openLanding,
                onOpenShowcase = { viewModel.openShowcase(FlavorCategory.ALL, null) },
                onOpenStory = { viewModel.openScrollStory(null) },
                onOpenDining = { viewModel.openDining(DiningRole.CUSTOMER) },
                onOpenDrawer = viewModel::setDrawerSection,
                onOpenCart = { viewModel.setShopOpen(true) },
                onOpenContact = { viewModel.setContactOpen(true) },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // Modals & Section Drawers
        showcase.activeDrawerSection?.let { section ->
            val activeCfg = FlavorCatalog.ITEMS[showcase.currentFlavor]
                ?: FlavorCatalog.ITEMS.getValue(FlavorId.CLASSIC)
            SectionDrawerDialog(
                section = section,
                activeFlavor = activeCfg,
                priceOverrides = uiState.diningState.priceOverrides,
                onSelectSection = viewModel::setDrawerSection,
                onSelectFlavor = viewModel::selectFlavor,
                onAddToCart = { fId ->
                    addItemWithFeedback(fId)
                    viewModel.setDrawerSection(null)
                },
                onDismiss = { viewModel.setDrawerSection(null) }
            )
        }

        if (showcase.shopOpen) {
            CartModalDialog(
                cart = uiState.showcaseCart,
                priceOverrides = uiState.diningState.priceOverrides,
                onUpdateQty = viewModel::updateShowcaseCartQty,
                onClearCart = viewModel::clearShowcaseCart,
                onOpenDineIn = { viewModel.openDining(DiningRole.CUSTOMER) },
                onDismiss = { viewModel.setShopOpen(false) }
            )
        }

        if (showcase.contactOpen) {
            ContactModalDialog(onDismiss = { viewModel.setContactOpen(false) })
        }
    }
}

@Composable
private fun DiningHostScreen(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val role = uiState.showcase.diningRole

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NocturneColors.BgObsidian)
            .padding(top = 68.dp)
    ) {
        // Role Switcher Strip
        Surface(
            color = NocturneColors.CardSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoleSwitchPill(
                    label = "Customer View",
                    selected = role == DiningRole.CUSTOMER,
                    onClick = { viewModel.setDiningRole(DiningRole.CUSTOMER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dining_role_customer")
                )
                RoleSwitchPill(
                    label = if (uiState.unreadCount > 0) "Restaurant (${uiState.unreadCount})" else "Restaurant View",
                    selected = role == DiningRole.RESTAURANT,
                    onClick = { viewModel.setDiningRole(DiningRole.RESTAURANT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dining_role_restaurant")
                )
            }
        }

        if (role == DiningRole.CUSTOMER) {
            CustomerDiningScreen(
                uiState = uiState,
                onSelectTable = viewModel::selectCustomerTable,
                onSelectSeat = viewModel::selectCustomerSeat,
                onUpdateGuestName = viewModel::updateGuestName,
                onUpdateOrderNote = viewModel::updateOrderNote,
                onUpdateDraftQty = viewModel::updateDraftQty,
                onUpdateDraftNote = viewModel::updateDraftNote,
                onClearDraft = viewModel::clearDraft,
                onImportShowcaseCart = viewModel::importShowcaseCartIntoDraft,
                onPlaceOrder = viewModel::placeTableOrder,
                onCancelOrder = viewModel::cancelOrderAsCustomer,
                onAttachFoundOrder = viewModel::attachFoundOrderToDevice,
                modifier = Modifier.weight(1f)
            )
        } else {
            RestaurantDiningScreen(
                uiState = uiState,
                onUnlockStaff = viewModel::unlockStaffConsole,
                onSelectTab = viewModel::setRestaurantTab,
                onSelectTable = viewModel::selectRestaurantTable,
                onTransitionOrder = viewModel::transitionOrderAsStaff,
                onBillOutTable = viewModel::billOutTable,
                onMarkNotificationSeen = viewModel::markNotificationSeen,
                onMarkAllNotificationsSeen = viewModel::markAllNotificationsSeen,
                onDismissToast = viewModel::dismissToast,
                onToggleSound = viewModel::toggleSoundEnabled,
                onSaveMenuPrice = viewModel::saveMenuPriceImmediate,
                onResetMenuPrice = viewModel::resetMenuPrice,
                onOpenCustomerTable = { tid -> viewModel.openDining(DiningRole.CUSTOMER, tid) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RoleSwitchPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) NocturneColors.CaramelInk else Color.White
                )
            )
        }
    }
}
