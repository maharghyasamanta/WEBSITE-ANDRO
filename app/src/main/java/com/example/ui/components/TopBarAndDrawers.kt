package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.FlavorCatalog
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.data.NavSectionId
import com.example.dining.DiningEngine
import com.example.ui.AppViewMode
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.NocturneColors

@Composable
fun ResutoranHeader(
    viewMode: AppViewMode,
    cartCount: Int,
    unreadAlerts: Int,
    onBrandClick: () -> Unit,
    onOpenShowcase: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenDining: () -> Unit,
    onOpenDrawer: (NavSectionId) -> Unit,
    onOpenCart: () -> Unit,
    onOpenContact: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NocturneColors.BgObsidian.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Brand + optional back pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onBrandClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("brand_logo_button")
                ) {
                    Text(
                        text = stringResource(R.string.brand_jp),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.brand_en),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NewsreaderFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (viewMode != AppViewMode.LANDING) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        onClick = onBrandClick,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("back_to_menu_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back_all_views),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Hub",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right: Action pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (viewMode != AppViewMode.DINING) {
                    Surface(
                        onClick = onOpenDining,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_order_table_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TableRestaurant,
                                contentDescription = stringResource(R.string.nav_table),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Table",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 12.sp
                                )
                            )
                            if (unreadAlerts > 0) {
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = unreadAlerts.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenCart,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_cart_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = stringResource(R.string.nav_cart),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = cartCount.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("header_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open navigation menu",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(NocturneColors.CardElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Views & Menu") },
                            leadingIcon = { Icon(Icons.Default.RestaurantMenu, null) },
                            onClick = { menuExpanded = false; onBrandClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("3D Studio Showcase") },
                            leadingIcon = { Icon(Icons.Default.ViewInAr, null) },
                            onClick = { menuExpanded = false; onOpenShowcase() }
                        )
                        DropdownMenuItem(
                            text = { Text("Scroll Story") },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                            onClick = { menuExpanded = false; onOpenStory() }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        listOf(
                            NavSectionId.INGREDIENTS,
                            NavSectionId.TASTE,
                            NavSectionId.ECO,
                            NavSectionId.REVIEWS
                        ).forEach { section ->
                            DropdownMenuItem(
                                text = { Text(section.label) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenDrawer(section)
                                }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DropdownMenuItem(
                            text = { Text("Contact Studio") },
                            onClick = { menuExpanded = false; onOpenContact() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionDrawerDialog(
    section: NavSectionId,
    activeFlavor: FlavorConfig,
    priceOverrides: Map<FlavorId, Int>,
    onSelectSection: (NavSectionId) -> Unit,
    onSelectFlavor: (FlavorId) -> Unit,
    onAddToCart: (FlavorId) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = NocturneColors.CardSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeFlavor.name.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close details"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Section tabs
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        NavSectionId.INGREDIENTS,
                        NavSectionId.TASTE,
                        NavSectionId.ECO,
                        NavSectionId.REVIEWS
                    ).forEach { tab ->
                        val selected = tab == section
                        Surface(
                            onClick = { onSelectSection(tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) NocturneColors.CaramelInk else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (section) {
                        NavSectionId.INGREDIENTS, NavSectionId.HOME -> {
                            Text(
                                text = activeFlavor.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            activeFlavor.ingredients.forEach { ing ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NocturneColors.CardElevated,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ing.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = ing.detail,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = ing.amount,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        NavSectionId.TASTE -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlavorCatalog.FLAVOR_ORDER.forEach { fId ->
                                    val cfg = FlavorCatalog.ITEMS[fId] ?: return@forEach
                                    val isCur = fId == activeFlavor.id
                                    Surface(
                                        onClick = { onSelectFlavor(fId) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCur) MaterialTheme.colorScheme.primaryContainer else NocturneColors.CardElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = cfg.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            activeFlavor.tasteProfile.forEach { metric ->
                                val anim by animateFloatAsState(
                                    targetValue = metric.score / 100f,
                                    label = metric.label
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = metric.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${metric.score}/100",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(NocturneColors.CardMuted)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(anim)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(activeFlavor.canAccent, MaterialTheme.colorScheme.primary)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        NavSectionId.ECO -> {
                            FlavorCatalog.ECO_METRICS.forEach { eco ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NocturneColors.CardElevated,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = eco.metric,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.width(68.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = eco.title,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = eco.detail,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        NavSectionId.REVIEWS -> {
                            FlavorCatalog.CUSTOMER_REVIEWS.forEach { rev ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NocturneColors.CardElevated,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(rev.rating) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "\"${rev.quote}\"",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "${rev.author} · ${rev.role}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                val effectivePrice = DiningEngine.getEffectivePrice(activeFlavor.id, priceOverrides)
                Button(
                    onClick = { onAddToCart(activeFlavor.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("drawer_add_to_cart_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Add ${activeFlavor.name} · ${DiningEngine.formatRupees(effectivePrice)}")
                }
            }
        }
    }
}

@Composable
fun CartModalDialog(
    cart: Map<FlavorId, Int>,
    priceOverrides: Map<FlavorId, Int>,
    onUpdateQty: (FlavorId, Int) -> Unit,
    onClearCart: () -> Unit,
    onOpenDineIn: () -> Unit,
    onDismiss: () -> Unit
) {
    var checkedOut by remember { mutableStateOf(false) }
    val cartEntries = remember(cart) {
        cart.entries.filter { it.value > 0 }.mapNotNull { (id, qty) ->
            FlavorCatalog.ITEMS[id]?.let { it to qty }
        }
    }
    val totalAmount = cartEntries.sumOf { (cfg, qty) ->
        DiningEngine.getEffectivePrice(cfg.id, priceOverrides) * qty
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = NocturneColors.CardSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CURATED BAG",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Your Order Selection",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_cart_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close cart")
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (checkedOut) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Order confirmed",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Bag Confirmed",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Ordering at a dine-in table? Open Table Ordering to assign your table & seat and track your kitchen ticket live.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                checkedOut = false
                                onDismiss()
                                onOpenDineIn()
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Send to Table Ordering")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (cartEntries.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NocturneColors.CardElevated,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "Your showcase bag is empty. Add chilled cans or biryanis below.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(cartEntries, key = { it.first.id.key }) { (cfg, qty) ->
                                val unitPrice = DiningEngine.getEffectivePrice(cfg.id, priceOverrides)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NocturneColors.CardElevated,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ItemThumbnail(
                                            flavorId = cfg.id,
                                            modifier = Modifier.size(52.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cfg.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${cfg.volumeLabel} · ${DiningEngine.formatRupees(unitPrice)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onUpdateQty(cfg.id, -1) }) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease ${cfg.name}")
                                        }
                                        Text(
                                            text = qty.toString(),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        IconButton(onClick = { onUpdateQty(cfg.id, 1) }) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase ${cfg.name}")
                                        }
                                        IconButton(onClick = { onUpdateQty(cfg.id, -qty) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Remove ${cfg.name}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "QUICK ADD COLLECTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlavorCatalog.FLAVOR_ORDER.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { fId ->
                                            val cfg = FlavorCatalog.ITEMS[fId]!!
                                            val price = DiningEngine.getEffectivePrice(fId, priceOverrides)
                                            OutlinedButton(
                                                onClick = { onUpdateQty(fId, 1) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(
                                                    text = "+ ${cfg.name} (${DiningEngine.formatRupees(price)})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (cartEntries.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Estimated Total",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DiningEngine.formatRupees(totalAmount),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenDineIn()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Dine-In Table")
                            }
                            Button(
                                onClick = {
                                    onClearCart()
                                    checkedOut = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cart_place_order_button")
                            ) {
                                Text(stringResource(R.string.action_place_order))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactModalDialog(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var validation by remember { mutableStateOf<DiningEngine.ContactValidation?>(null) }
    var submitted by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 500.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = NocturneColors.CardSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RESUTORAN STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Contact & Catering",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close contact dialog")
                    }
                }

                if (submitted) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NocturneColors.EmeraldSurface,
                        border = BorderStroke(1.dp, NocturneColors.EmeraldAvailable.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Thank you, ${name.trim()}!",
                                style = MaterialTheme.typography.titleLarge,
                                color = NocturneColors.EmeraldAvailable
                            )
                            Text(
                                text = "Our culinary desk received your inquiry and will reply to ${email.trim()} shortly.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Done")
                    }
                } else {
                    val tfColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; validation = null },
                        label = { Text("Your Name") },
                        isError = validation?.nameError != null,
                        supportingText = validation?.nameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; validation = null },
                        label = { Text("Email Address") },
                        isError = validation?.emailError != null,
                        supportingText = validation?.emailError?.let { err -> { Text(err) } },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it; validation = null },
                        label = { Text("Message or Table / Event Note") },
                        isError = validation?.messageError != null,
                        supportingText = validation?.messageError?.let { err -> { Text(err) } },
                        minLines = 3,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val res = DiningEngine.validateContactForm(name, email, message)
                            validation = res
                            if (res.valid) submitted = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("contact_submit_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = NocturneColors.CaramelInk
                        )
                    ) {
                        Text("Send Inquiry")
                    }
                }
            }
        }
    }
}
