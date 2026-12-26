package com.example.ui.landing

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.dining.DiningEngine
import com.example.ui.DiningRole
import com.example.ui.components.ItemThumbnail
import com.example.ui.theme.ArchivoFontFamily
import com.example.ui.theme.NocturneColors

@Composable
fun LandingScreen(
    clockMillis: Long,
    activeOrdersCount: Int,
    unreadAlertsCount: Int,
    priceOverrides: Map<FlavorId, Int>,
    onOpenDining: (DiningRole) -> Unit,
    onOpenShowcase: (FlavorCategory, FlavorId?) -> Unit,
    onOpenStory: (FlavorId?) -> Unit,
    onAddToCart: (FlavorId) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(FlavorCategory.ALL) }
    val filteredIds = remember(selectedCategory) { FlavorCatalog.filterByCategory(selectedCategory) }
    val foodItems = remember(filteredIds) {
        filteredIds.mapNotNull { FlavorCatalog.ITEMS[it] }.filter { it.category == FlavorCategory.BIRYANI }
    }
    val drinkItems = remember(filteredIds) {
        filteredIds.mapNotNull { FlavorCatalog.ITEMS[it] }.filter { it.category == FlavorCategory.DRINKS }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NocturneColors.BgRadialTop, NocturneColors.BgObsidian, NocturneColors.BgDeep)
                )
            )
    ) {
        val isWide = maxWidth >= 720.dp
        val columns = if (maxWidth >= 980.dp) 3 else if (isWide) 2 else 1

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 74.dp, start = 16.dp, end = 16.dp, bottom = 28.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1140.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Hero Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(R.string.landing_kicker).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            text = DiningEngine.formatLiveTimestamp(clockMillis),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = stringResource(R.string.landing_title),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = ArchivoFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isWide) 40.sp else 32.sp,
                            lineHeight = if (isWide) 44.sp else 36.sp
                        )
                    )
                    Text(
                        text = stringResource(R.string.landing_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Dual Role Cards
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RoleEntryCard(
                            title = stringResource(R.string.customer_view_title),
                            description = stringResource(R.string.customer_view_desc),
                            kicker = "GUEST DINE-IN",
                            badgeText = null,
                            icon = Icons.Default.TableRestaurant,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { onOpenDining(DiningRole.CUSTOMER) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("landing_customer_card")
                        )
                        RoleEntryCard(
                            title = stringResource(R.string.restaurant_view_title),
                            description = stringResource(R.string.restaurant_view_desc),
                            kicker = "STAFF CONSOLE · $activeOrdersCount ACTIVE",
                            badgeText = if (unreadAlertsCount > 0) "$unreadAlertsCount new" else null,
                            icon = Icons.Default.PointOfSale,
                            accentColor = NocturneColors.EmeraldAvailable,
                            onClick = { onOpenDining(DiningRole.RESTAURANT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("landing_restaurant_card")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoleEntryCard(
                            title = stringResource(R.string.customer_view_title),
                            description = stringResource(R.string.customer_view_desc),
                            kicker = "GUEST DINE-IN",
                            badgeText = null,
                            icon = Icons.Default.TableRestaurant,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { onOpenDining(DiningRole.CUSTOMER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("landing_customer_card")
                        )
                        RoleEntryCard(
                            title = stringResource(R.string.restaurant_view_title),
                            description = stringResource(R.string.restaurant_view_desc),
                            kicker = "STAFF CONSOLE · $activeOrdersCount ACTIVE",
                            badgeText = if (unreadAlertsCount > 0) "$unreadAlertsCount new" else null,
                            icon = Icons.Default.PointOfSale,
                            accentColor = NocturneColors.EmeraldAvailable,
                            onClick = { onOpenDining(DiningRole.RESTAURANT) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("landing_restaurant_card")
                        )
                    }
                }

                // Studio Showcase & Story Quick Strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NocturneColors.CardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INTERACTIVE 3D STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Spin bottles, cans & handis or follow the 9-chapter Scroll Story",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenShowcase(FlavorCategory.ALL, null) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("landing_open_3d_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("3D Stage")
                            }
                            Button(
                                onClick = { onOpenStory(null) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("landing_open_story_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = NocturneColors.CaramelInk
                                )
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Story")
                            }
                        }
                    }
                }

                // Available Menu Header + Category Filter + Grid/Story Switcher
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Available Menu",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }

                        Surface(
                            onClick = { onOpenStory(null) },
                            shape = RoundedCornerShape(999.dp),
                            color = NocturneColors.CardElevated,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.GridView, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Grid · Story", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                            }
                        }
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            FlavorCategory.ALL to "All (9)",
                            FlavorCategory.DRINKS to "Beverages (7)",
                            FlavorCategory.BIRYANI to "Food (2)"
                        ).forEach { (cat, label) ->
                            val selected = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("landing_filter_${cat.name.lowercase()}")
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
                }

                // Food Section
                if (foodItems.isNotEmpty()) {
                    Text(
                        text = "DUM BIRYANI & MAINS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    foodItems.chunked(if (isWide) 2 else 1).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { cfg ->
                                MenuCatalogCard(
                                    config = cfg,
                                    priceInr = DiningEngine.getEffectivePrice(cfg.id, priceOverrides),
                                    onAddToCart = { onAddToCart(cfg.id) },
                                    onInspect3D = { onOpenShowcase(cfg.category, cfg.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < (if (isWide) 2 else 1)) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Beverages Section
                if (drinkItems.isNotEmpty()) {
                    Text(
                        text = "CRAFT SODAS & HERITAGE CANS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    drinkItems.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { cfg ->
                                MenuCatalogCard(
                                    config = cfg,
                                    priceInr = DiningEngine.getEffectivePrice(cfg.id, priceOverrides),
                                    onAddToCart = { onAddToCart(cfg.id) },
                                    onInspect3D = { onOpenShowcase(cfg.category, cfg.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleEntryCard(
    title: String,
    description: String,
    kicker: String,
    badgeText: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.16f))
                            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }

                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.error
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MenuCatalogCard(
    config: FlavorConfig,
    priceInr: Int,
    onAddToCart: () -> Unit,
    onInspect3D: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NocturneColors.CardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ItemThumbnail(
                    flavorId = config.id,
                    modifier = Modifier.size(72.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = config.shortNote.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = DiningEngine.formatRupees(priceInr),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = config.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${config.volumeLabel} · ${config.berryLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddToCart,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("landing_add_${config.id.key}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = NocturneColors.CaramelInk
                    )
                ) {
                    Text(stringResource(R.string.action_add_to_cart))
                }
                OutlinedButton(
                    onClick = onInspect3D,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("landing_3d_${config.id.key}"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = "Inspect ${config.name} in 3D",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("3D")
                }
            }
        }
    }
}
