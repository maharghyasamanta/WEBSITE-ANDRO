package com.example.ui.story

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlavorCatalog
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.dining.DiningEngine
import com.example.ui.components.ItemThumbnail
import com.example.ui.showcase.Procedural3DCanvas
import com.example.ui.theme.ArchivoFontFamily
import com.example.ui.theme.NocturneColors
import com.example.utils.PhysicsAndStoryMath
import kotlinx.coroutines.launch

@Composable
fun ScrollStoryScreen(
    focusFlavor: FlavorId?,
    priceOverrides: Map<FlavorId, Int>,
    onAddToCart: (FlavorId) -> Unit,
    onOpenIn3D: (FlavorId) -> Unit,
    onOpenDineIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chapters = FlavorCatalog.FLAVOR_ORDER
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val chapterHeightDp = 760.dp
    val chapterHeightPx = with(density) { chapterHeightDp.toPx() }

    LaunchedEffect(focusFlavor) {
        if (focusFlavor != null) {
            val idx = chapters.indexOf(focusFlavor)
            if (idx >= 0) {
                scrollState.animateScrollTo((idx * chapterHeightPx).toInt())
            }
        }
    }

    val scrollInfo by remember {
        derivedStateOf {
            val totalStoryPx = chapterHeightPx * chapters.size
            val y = scrollState.value.toFloat()
            if (y >= totalStoryPx) {
                Triple(chapters.lastIndex, 1f, true)
            } else {
                val rawIdx = (y / chapterHeightPx).toInt().coerceIn(0, chapters.lastIndex)
                val progress = ((y - rawIdx * chapterHeightPx) / chapterHeightPx).coerceIn(0f, 1f)
                Triple(rawIdx, progress, false)
            }
        }
    }

    val activeIdx = scrollInfo.first
    val chapterProgress = scrollInfo.second
    val inSummary = scrollInfo.third
    val activeFlavorId = chapters[activeIdx]
    val activeConfig = FlavorCatalog.ITEMS.getValue(activeFlavorId)

    val bgInner by animateColorAsState(activeConfig.bgInner, tween(500), label = "storyBgInner")
    val bgOuter by animateColorAsState(activeConfig.bgOuter, tween(500), label = "storyBgOuter")

    var ingredientsExpanded by remember(activeFlavorId) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(bgInner.copy(alpha = 0.72f), bgOuter)
                )
            )
    ) {
        val isWide = maxWidth >= 760.dp

        // Sticky background 3D stage while reading chapters
        if (!inSummary) {
            val spinDeg = PhysicsAndStoryMath.computeStorySpinDeg(chapterProgress)
            val explode = PhysicsAndStoryMath.computeStoryExplode(chapterProgress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = if (isWide) 40.dp else 210.dp),
                contentAlignment = Alignment.Center
            ) {
                Procedural3DCanvas(
                    flavorOrder = listOf(activeFlavorId),
                    activeFlavor = activeFlavorId,
                    tableView = false,
                    autoSpin = false,
                    exploded = explode > 0.35f,
                    forcedSpinDeg = spinDeg,
                    forcedExplodeProgress = explode,
                    interactive = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Scrollable chapter track + Summary grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = 68.dp)
        ) {
            chapters.forEachIndexed { idx, fId ->
                val cfg = FlavorCatalog.ITEMS.getValue(fId)
                val progress = if (idx == activeIdx) chapterProgress else if (idx < activeIdx) 1f else 0f
                val price = DiningEngine.getEffectivePrice(fId, priceOverrides)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chapterHeightDp)
                        .padding(start = 16.dp, end = 48.dp, bottom = 24.dp),
                    contentAlignment = if (isWide) Alignment.CenterStart else Alignment.BottomCenter
                ) {
                    StoryChapterCard(
                        index = idx,
                        total = chapters.size,
                        config = cfg,
                        priceInr = price,
                        progress = progress,
                        ingredientsExpanded = ingredientsExpanded,
                        onToggleIngredients = { ingredientsExpanded = !ingredientsExpanded },
                        onAddToCart = { onAddToCart(fId) },
                        onOpenIn3D = { onOpenIn3D(fId) },
                        modifier = Modifier.widthIn(max = if (isWide) 440.dp else 560.dp)
                    )
                }
            }

            // Final Menu Summary Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NocturneColors.BgObsidian.copy(alpha = 0.94f))
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "CHAPTERS COMPLETE · FULL COLLECTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Menu Summary",
                    style = MaterialTheme.typography.displayMedium
                )
                Text(
                    text = "Tap any item to add it straight to your bag, inspect it in 3D, or jump to dine-in table ordering.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                chapters.chunked(if (isWide) 3 else 2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { fId ->
                            val cfg = FlavorCatalog.ITEMS.getValue(fId)
                            val price = DiningEngine.getEffectivePrice(fId, priceOverrides)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = NocturneColors.CardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ItemThumbnail(
                                            flavorId = fId,
                                            modifier = Modifier.size(48.dp)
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
                                                text = "${cfg.volumeLabel} · ${DiningEngine.formatRupees(price)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onAddToCart(fId) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Add", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenIn3D(fId) },
                                            modifier = Modifier.height(48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ViewInAr,
                                                contentDescription = "View ${cfg.name} in 3D",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (rowItems.size < (if (isWide) 3 else 2)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onOpenDineIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("story_summary_dinein_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Order at Dine-In Table")
                }
            }
        }

        // Right-side vertical progress rail (chapter dots + summary diamond)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            chapters.forEachIndexed { idx, fId ->
                val isCurrent = !inSummary && idx == activeIdx
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            scope.launch {
                                scrollState.animateScrollTo((idx * chapterHeightPx).toInt())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 11.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
            // Summary Diamond
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        scope.launch {
                            scrollState.animateScrollTo((chapters.size * chapterHeightPx).toInt())
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .rotate(45f)
                        .background(
                            if (inSummary) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.45f)
                        )
                )
            }
        }
    }
}

@Composable
private fun StoryChapterCard(
    index: Int,
    total: Int,
    config: FlavorConfig,
    priceInr: Int,
    progress: Float,
    ingredientsExpanded: Boolean,
    onToggleIngredients: () -> Unit,
    onAddToCart: () -> Unit,
    onOpenIn3D: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beat = PhysicsAndStoryMath.getStoryBeatIndex(progress)
    val beat0Alpha = PhysicsAndStoryMath.computeBeatOpacity(progress, 0).coerceAtLeast(if (beat == 0) 0.9f else 0f)
    val beat1Alpha = PhysicsAndStoryMath.computeBeatOpacity(progress, 1)
    val beat2Alpha = PhysicsAndStoryMath.computeBeatOpacity(progress, 2)

    val numPrefix = (index + 1).toString().padStart(2, '0')
    val totalStr = total.toString().padStart(2, '0')

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box {
            // Royal gold corner brackets
            Canvas(modifier = Modifier.matchParentSize()) {
                val len = 18.dp.toPx()
                val stroke = 2.dp.toPx()
                val c = NocturneColors.CaramelGold.copy(alpha = 0.7f)
                // Top-left
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                // Bottom-right
                drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$numPrefix / $totalStr · ${config.volumeLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DiningEngine.formatRupees(priceInr),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Text(
                    text = "${config.heroLine1} ${config.heroLine2}",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = ArchivoFontFamily,
                        fontWeight = FontWeight.Black
                    )
                )

                // Active Beat Display
                when {
                    beat == 0 || beat0Alpha > 0.45f -> {
                        Column(
                            modifier = Modifier.alpha(beat0Alpha.coerceIn(0.3f, 1f)),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onToggleIngredients),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "01 · INGREDIENTS (${config.ingredients.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (ingredientsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle ingredients",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = config.heroDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AnimatedVisibility(visible = ingredientsExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    config.ingredients.forEach { ing ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = ing.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = ing.amount,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    beat == 1 -> {
                        Column(
                            modifier = Modifier.alpha(beat1Alpha.coerceIn(0.3f, 1f)),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "02 · TASTE PROFILE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            config.tasteProfile.forEach { metric ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = metric.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.width(120.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(NocturneColors.CardMuted)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(metric.score / 100f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    Text(
                                        text = "${metric.score}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.alpha(beat2Alpha.coerceIn(0.3f, 1f)),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "03 · PRICE & CRAFT NOTES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            config.notes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Persistent Chapter CTAs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAddToCart,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("story_add_${config.id.key}"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = NocturneColors.CaramelInk
                        )
                    ) {
                        Text(stringResource(R.string.action_add_to_cart))
                    }
                    OutlinedButton(
                        onClick = onOpenIn3D,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("story_3d_${config.id.key}"),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = "Inspect in 3D",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("3D", color = Color.White)
                    }
                }
            }
        }
    }
}
