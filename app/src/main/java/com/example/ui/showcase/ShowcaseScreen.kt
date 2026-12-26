package com.example.ui.showcase

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CalloutSide
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.data.NavSectionId
import com.example.dining.DiningEngine
import com.example.ui.theme.ArchivoFontFamily
import com.example.ui.theme.NocturneColors
import com.example.utils.PhysicsAndStoryMath
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ShowcaseScreen(
    category: FlavorCategory,
    activeFlavor: FlavorId,
    tableView: Boolean,
    autoSpin: Boolean,
    exploded: Boolean,
    priceOverrides: Map<FlavorId, Int>,
    onSelectCategory: (FlavorCategory) -> Unit,
    onSelectFlavor: (FlavorId) -> Unit,
    onStepFlavor: (Int) -> Unit,
    onSetTableView: (Boolean) -> Unit,
    onToggleAutoSpin: () -> Unit,
    onToggleExploded: () -> Unit,
    onResetView: () -> Unit,
    onAddToCart: (FlavorId) -> Unit,
    onOpenDrawer: (NavSectionId) -> Unit,
    onOpenStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flavorList = remember(category) { FlavorCatalog.filterByCategory(category) }
    val config = FlavorCatalog.ITEMS[activeFlavor] ?: FlavorCatalog.ITEMS.getValue(FlavorId.CLASSIC)
    val effectivePrice = DiningEngine.getEffectivePrice(config.id, priceOverrides)

    val bgInner by animateColorAsState(config.bgInner, tween(600), label = "bgInner")
    val bgMid by animateColorAsState(config.bgMid, tween(600), label = "bgMid")
    val bgOuter by animateColorAsState(config.bgOuter, tween(600), label = "bgOuter")

    var projectedAnchors by remember { mutableStateOf<List<ProjectedCalloutAnchor>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var studioOpen by remember { mutableStateOf(false) }
    var flyPulseKey by remember { mutableIntStateOf(0) }
    val flyProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(flyPulseKey) {
        if (flyPulseKey > 0) {
            flyProgress.snapTo(0f)
            flyProgress.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(bgInner.copy(alpha = 0.92f), bgMid, bgOuter),
                    radius = 1200f
                )
            )
    ) {
        val isWide = maxWidth >= 720.dp

        // Interactive 3D Stage
        Procedural3DCanvas(
            flavorOrder = flavorList,
            activeFlavor = activeFlavor,
            tableView = tableView,
            autoSpin = autoSpin,
            exploded = exploded,
            onSwipeDirection = onStepFlavor,
            onAnchorsUpdated = { anchors, size ->
                projectedAnchors = anchors
                canvasSize = size
            },
            modifier = Modifier.fillMaxSize()
        )

        // Ingredient Ballet Elbow Leader Lines + Glass Callout Cards when exploded
        if (exploded && projectedAnchors.isNotEmpty() && canvasSize.width > 0f) {
            IngredientCalloutOverlay(
                anchors = projectedAnchors,
                canvasSize = canvasSize,
                accentColor = config.canAccent,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Showcase Controls Row: Category Filter + Ballet Toggle + Story Link
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 74.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        FlavorCategory.ALL to "All",
                        FlavorCategory.DRINKS to "Drinks",
                        FlavorCategory.BIRYANI to "Biryani"
                    ).forEach { (cat, label) ->
                        val selected = cat == category
                        Surface(
                            onClick = { onSelectCategory(cat) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("showcase_cat_${cat.name.lowercase()}")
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
                }

                Surface(
                    onClick = onOpenStory,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("showcase_story_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Open Scroll Story",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Story",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)
                        )
                    }
                }
            }

            // Explode Layers ("Ingredient Ballet") pill
            Surface(
                onClick = onToggleExploded,
                shape = RoundedCornerShape(999.dp),
                color = if (exploded) MaterialTheme.colorScheme.primaryContainer else Color.Black.copy(alpha = 0.42f),
                border = BorderStroke(
                    1.dp,
                    if (exploded) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .testTag("showcase_explode_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (exploded) Icons.Default.LayersClear else Icons.Default.Layers,
                        contentDescription = "Toggle Ingredient Ballet",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (exploded) "Ingredient Ballet · Assemble" else "Ingredient Ballet · Explode Layers",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            color = if (exploded) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                        )
                    )
                }
            }
        }

        // Prev / Next side arrows
        IconButton(
            onClick = { onStepFlavor(-1) },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .testTag("showcase_prev_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous flavor",
                tint = Color.White
            )
        }

        IconButton(
            onClick = { onStepFlavor(1) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .testTag("showcase_next_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next flavor",
                tint = Color.White
            )
        }

        // Flying item feedback dot toward top-right cart
        if (flyProgress.value in 0.01f..0.99f) {
            val t = flyProgress.value
            val startX = canvasSize.width * 0.35f
            val startY = canvasSize.height * 0.72f
            val endX = canvasSize.width * 0.84f
            val endY = 90f
            val arcY = -120f * 4f * t * (1f - t)
            val curX = startX + (endX - startX) * t
            val curY = startY + (endY - startY) * t + arcY
            Box(
                modifier = Modifier
                    .offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .alpha(1f - t * 0.5f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = NocturneColors.CaramelInk,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Bottom Editorial Hero Overlay + Carousel Dots + 3D Studio Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Controls Dock popup panel when expanded
            AnimatedVisibility(
                visible = studioOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ControlsDockPanel(
                    tableView = tableView,
                    autoSpin = autoSpin,
                    exploded = exploded,
                    onSetTableView = onSetTableView,
                    onToggleAutoSpin = onToggleAutoSpin,
                    onToggleExploded = onToggleExploded,
                    onReset = onResetView
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Hero Editorial Block
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.54f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = if (isWide) 520.dp else 440.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${config.shortNote.uppercase()} · ${config.volumeLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = DiningEngine.formatRupees(effectivePrice),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Text(
                            text = "${config.heroLine1} ${config.heroLine2}",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = ArchivoFontFamily,
                                fontWeight = FontWeight.Black
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = config.heroDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onAddToCart(config.id)
                                    scope.launch { flyPulseKey++ }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("showcase_add_to_cart_button"),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = NocturneColors.CaramelInk
                                )
                            ) {
                                Text(stringResource(R.string.action_add_to_cart))
                            }
                            OutlinedButton(
                                onClick = { onOpenDrawer(NavSectionId.INGREDIENTS) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("showcase_learn_more_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = stringResource(R.string.action_learn_more),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                // 3D Studio Toggle Pill
                Surface(
                    onClick = { studioOpen = !studioOpen },
                    shape = RoundedCornerShape(18.dp),
                    color = if (studioOpen) MaterialTheme.colorScheme.primaryContainer else Color.Black.copy(alpha = 0.6f),
                    border = BorderStroke(
                        1.dp,
                        if (studioOpen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("controls_dock_toggle")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "3D Studio Controls",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Carousel Dots / Dashes Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                flavorList.forEach { fId ->
                    val isCurrent = fId == activeFlavor
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectFlavor(fId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (isCurrent) 24.dp else 8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.34f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsDockPanel(
    tableView: Boolean,
    autoSpin: Boolean,
    exploded: Boolean,
    onSetTableView: (Boolean) -> Unit,
    onToggleAutoSpin: () -> Unit,
    onToggleExploded: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NocturneColors.CardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "3D STUDIO CONTROLS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockChip(
                    label = if (tableView) "Table Camera" else "Studio Hero",
                    icon = Icons.Default.ViewInAr,
                    active = tableView,
                    onClick = { onSetTableView(!tableView) }
                )
                DockChip(
                    label = "Auto-Spin",
                    icon = Icons.Default.Autorenew,
                    active = autoSpin,
                    onClick = onToggleAutoSpin
                )
                DockChip(
                    label = "Exploded View",
                    icon = Icons.Default.Layers,
                    active = exploded,
                    onClick = onToggleExploded
                )
                DockChip(
                    label = "Reset View",
                    icon = Icons.Default.Refresh,
                    active = false,
                    onClick = onReset
                )
            }
        }
    }
}

@Composable
private fun DockChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (active) MaterialTheme.colorScheme.primary else NocturneColors.CardElevated,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) NocturneColors.CaramelInk else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    color = if (active) NocturneColors.CaramelInk else Color.White
                )
            )
        }
    }
}

@Composable
private fun IngredientCalloutOverlay(
    anchors: List<ProjectedCalloutAnchor>,
    canvasSize: Size,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(420),
        label = "calloutReveal"
    )
    val density = LocalDensity.current
    val minY = canvasSize.height * 0.22f
    val maxY = canvasSize.height * 0.62f
    val minGap = with(density) { 68.dp.toPx() }

    val slottedY = remember(anchors, canvasSize) {
        PhysicsAndStoryMath.resolveStaggeredCalloutSlots(
            anchors = anchors.map { it.screenY to it.spec.side },
            minY = minY,
            maxY = maxY,
            minGap = minGap
        )
    }

    val geometries = remember(anchors, slottedY, canvasSize) {
        anchors.mapIndexed { idx, anchor ->
            anchor.spec to PhysicsAndStoryMath.computeElbowCalloutGeometry(
                anchorX = anchor.screenX,
                anchorY = anchor.screenY,
                targetLabelY = slottedY[idx],
                side = anchor.spec.side,
                viewportWidth = canvasSize.width
            )
        }
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            geometries.forEach { (_, geo) ->
                val path = Path().apply {
                    moveTo(geo.anchorX, geo.anchorY)
                    lineTo(geo.kneeX, geo.kneeY)
                    lineTo(geo.endX, geo.endY)
                }
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.85f * reveal),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = Color.White.copy(alpha = reveal),
                    radius = 6f,
                    center = Offset(geo.anchorX, geo.anchorY)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.9f * reveal),
                    radius = 10f,
                    center = Offset(geo.anchorX, geo.anchorY),
                    style = Stroke(width = 2f)
                )
            }
        }

        val cardMaxW = 148.dp
        geometries.forEach { (spec, geo) ->
            val cardWidthPx = with(density) { cardMaxW.toPx() }
            val xPx = if (spec.side == CalloutSide.LEFT) {
                (geo.endX - cardWidthPx).coerceAtLeast(with(density) { 8.dp.toPx() })
            } else {
                geo.endX.coerceAtMost(canvasSize.width - cardWidthPx - with(density) { 8.dp.toPx() })
            }
            val yPx = (geo.labelY - with(density) { 26.dp.toPx() }).coerceIn(
                minY - 30f,
                maxY + 20f
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NocturneColors.CardSurface.copy(alpha = 0.86f * reveal),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .widthIn(max = cardMaxW)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.detail,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
