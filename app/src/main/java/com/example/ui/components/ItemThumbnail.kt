package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.FlavorCatalog
import com.example.data.FlavorCategory
import com.example.data.FlavorConfig
import com.example.data.FlavorId
import com.example.ui.theme.NocturneColors

@Composable
fun ItemThumbnail(
    flavorId: FlavorId,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 14
) {
    val config = FlavorCatalog.ITEMS[flavorId] ?: return
    val shape = RoundedCornerShape(cornerRadius.dp)

    if (config.category == FlavorCategory.BIRYANI) {
        val drawableRes = if (flavorId == FlavorId.BIRIYANI) {
            R.drawable.img_chicken_biriyani
        } else {
            R.drawable.img_bengali_biryani
        }
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(drawableRes)
                .crossfade(true)
                .build(),
            contentDescription = config.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .background(NocturneColors.CardElevated)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(config.bgInner.copy(alpha = 0.85f), config.bgOuter)
                    )
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        ) {
            DrinkMiniatureCanvas(config = config, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun DrinkMiniatureCanvas(config: FlavorConfig, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Subtle studio floor highlight
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(cx - w * 0.24f, h * 0.83f),
            size = Size(w * 0.48f, h * 0.08f)
        )

        if (config.id == FlavorId.CAMPA) {
            // 200ml Campa Cola contour glass/PET bottle
            val bottlePath = Path().apply {
                moveTo(cx - w * 0.08f, h * 0.14f)
                lineTo(cx + w * 0.08f, h * 0.14f)
                lineTo(cx + w * 0.10f, h * 0.28f)
                cubicTo(
                    cx + w * 0.20f, h * 0.36f,
                    cx + w * 0.18f, h * 0.48f,
                    cx + w * 0.14f, h * 0.56f
                )
                cubicTo(
                    cx + w * 0.19f, h * 0.66f,
                    cx + w * 0.19f, h * 0.78f,
                    cx + w * 0.15f, h * 0.86f
                )
                lineTo(cx - w * 0.15f, h * 0.86f)
                cubicTo(
                    cx - w * 0.19f, h * 0.78f,
                    cx - w * 0.19f, h * 0.66f,
                    cx - w * 0.14f, h * 0.56f
                )
                cubicTo(
                    cx - w * 0.18f, h * 0.48f,
                    cx - w * 0.20f, h * 0.36f,
                    cx - w * 0.10f, h * 0.28f
                )
                close()
            }
            clipPath(bottlePath) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1A080C), Color(0xFF4A131A), Color(0xFF120508))
                    ),
                    topLeft = Offset(cx - w * 0.2f, h * 0.14f),
                    size = Size(w * 0.4f, h * 0.74f)
                )
                // Purple/crimson heritage band
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(config.canPrimary, config.canSecondary)
                    ),
                    topLeft = Offset(cx - w * 0.2f, h * 0.40f),
                    size = Size(w * 0.4f, h * 0.24f)
                )
                drawLine(
                    color = config.canAccent,
                    start = Offset(cx - w * 0.2f, h * 0.42f),
                    end = Offset(cx + w * 0.2f, h * 0.42f),
                    strokeWidth = w * 0.03f
                )
            }
            // Bottle cap
            drawRoundRect(
                color = config.canPrimary,
                topLeft = Offset(cx - w * 0.09f, h * 0.10f),
                size = Size(w * 0.18f, h * 0.07f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Specular highlight
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = Offset(cx - w * 0.07f, h * 0.28f),
                end = Offset(cx - w * 0.09f, h * 0.80f),
                strokeWidth = w * 0.03f
            )
        } else {
            val isSleek = config.id != FlavorId.CLASSIC && config.id != FlavorId.BLUE
            val canW = if (isSleek) w * 0.34f else w * 0.40f
            val canH = if (isSleek) h * 0.68f else h * 0.62f
            val left = cx - canW / 2f
            val top = h * 0.50f - canH / 2f

            // Aluminum top rim
            drawRoundRect(
                color = Color(0xFFD6DCE5),
                topLeft = Offset(left + canW * 0.05f, top - h * 0.03f),
                size = Size(canW * 0.90f, h * 0.06f),
                cornerRadius = CornerRadius(canW * 0.18f, canW * 0.18f)
            )

            // Can body
            val bodyPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = left,
                        top = top,
                        right = left + canW,
                        bottom = top + canH,
                        cornerRadius = CornerRadius(canW * 0.12f, canW * 0.12f)
                    )
                )
            }
            clipPath(bodyPath) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            config.canSecondary,
                            config.canPrimary,
                            config.canPrimary.copy(alpha = 0.9f),
                            config.canSecondary
                        )
                    ),
                    topLeft = Offset(left, top),
                    size = Size(canW, canH)
                )
                // Diagonal sash for Campa sleek cans or accent band for classic cans
                if (config.id == FlavorId.CAMPA_LEMON || config.id == FlavorId.CAMPA_COLA_CAN || config.id == FlavorId.CAMPA_ORANGE) {
                    val sash = Path().apply {
                        moveTo(left, top + canH * 0.34f)
                        lineTo(left + canW, top + canH * 0.18f)
                        lineTo(left + canW, top + canH * 0.36f)
                        lineTo(left, top + canH * 0.52f)
                        close()
                    }
                    drawPath(sash, color = config.canAccent)
                } else {
                    drawRect(
                        color = config.canAccent,
                        topLeft = Offset(left, top + canH * 0.36f),
                        size = Size(canW, canH * 0.14f)
                    )
                }
                // Metallic vertical reflection
                drawRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(left + canW * 0.16f, top),
                    size = Size(canW * 0.12f, canH)
                )
            }

            // Bottom chime
            drawRoundRect(
                color = Color(0xFFB8C1CE),
                topLeft = Offset(left + canW * 0.06f, top + canH - h * 0.025f),
                size = Size(canW * 0.88f, h * 0.04f),
                cornerRadius = CornerRadius(canW * 0.14f, canW * 0.14f)
            )
        }
    }
}
