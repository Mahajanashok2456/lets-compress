package com.formready.kb.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formready.kb.BuildConfig
import com.formready.kb.R
import com.formready.kb.monetization.ProEntitlement
import com.formready.kb.ui.theme.RetroPalette
import kotlin.math.PI
import kotlin.math.sin

data class CoffeeTier(
    val productId: String,
    val title: String,
    val subtitle: String,
    val cups: Int,
    val fallbackPrice: String
)

private val CoffeeTiers = listOf(
    CoffeeTier(
        productId = ProEntitlement.COFFEE_SMALL_ID,
        title = "Espresso",
        subtitle = "1 coffee",
        cups = 1,
        fallbackPrice = "₹49"
    ),
    CoffeeTier(
        productId = ProEntitlement.COFFEE_MEDIUM_ID,
        title = "Cappuccino",
        subtitle = "2 coffees",
        cups = 2,
        fallbackPrice = "₹99"
    ),
    CoffeeTier(
        productId = ProEntitlement.COFFEE_LARGE_ID,
        title = "Dev Mug",
        subtitle = "3 coffees",
        cups = 3,
        fallbackPrice = "₹199"
    )
)

/**
 * Compact animated steaming coffee cup used inside the header badge and Home/Ready support card.
 */
@Composable
fun AnimatedCoffeeCupBadge(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "coffee_badge")
    val steamProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "steam"
    )
    val tilt by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Three gently drifting steam wisps above the mug
        val xs = listOf(0.35f, 0.50f, 0.65f)
        xs.forEachIndexed { idx, xFrac ->
            val phase = (steamProgress + idx * 0.33f) % 1f
            val yStart = h * 0.38f - phase * (h * 0.24f)
            val yEnd = yStart - h * 0.16f
            val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.85f
            val sway = sin((phase * 2.0 + idx) * PI).toFloat() * (w * 0.05f)
            val p = Path().apply {
                moveTo(w * xFrac + sway * 0.5f, yStart)
                quadraticTo(
                    w * xFrac - sway,
                    (yStart + yEnd) / 2f,
                    w * xFrac + sway * 0.6f,
                    yEnd
                )
            }
            drawPath(
                path = p,
                color = RetroPalette.LogoAmber.copy(alpha = alpha),
                style = Stroke(width = (w * 0.075f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            )
        }

        rotate(degrees = tilt, pivot = Offset(w * 0.5f, h * 0.68f)) {
            // Handle
            drawArc(
                color = RetroPalette.ActionOrange,
                startAngle = -80f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(w * 0.63f, h * 0.48f),
                size = Size(w * 0.22f, h * 0.26f),
                style = Stroke(width = (w * 0.09f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            )
            // Mug body
            drawRoundRect(
                color = RetroPalette.ActionOrange,
                topLeft = Offset(w * 0.22f, h * 0.42f),
                size = Size(w * 0.50f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            // Gold warm band on cup
            drawRoundRect(
                color = RetroPalette.LogoGold,
                topLeft = Offset(w * 0.24f, h * 0.54f),
                size = Size(w * 0.46f, h * 0.12f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            // Espresso rim highlight
            drawOval(
                color = Color(0xFF4A2511),
                topLeft = Offset(w * 0.25f, h * 0.38f),
                size = Size(w * 0.44f, h * 0.10f)
            )
            // Saucer base
            drawLine(
                color = RetroPalette.ActionOrangeDeep,
                start = Offset(w * 0.18f, h * 0.87f),
                end = Offset(w * 0.78f, h * 0.87f),
                strokeWidth = (w * 0.08f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Friendly Bento card on the Home and Ready screens celebrating that batch photos are free
 * and inviting users to buy the developer a coffee with a gentle steaming animation.
 */
@Composable
fun AnimatedCoffeeBannerCard(
    coffeeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "coffee_card_pulse")
    val pillScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pill_pulse"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = RetroPalette.SurfaceLowest,
        border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    RetroPalette.LogoGoldSoft,
                                    RetroPalette.ActionOrangeSoft
                                )
                            )
                        )
                ) {
                    AnimatedCoffeeCupBadge(size = 30.dp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (coffeeCount > 0) {
                            "Thanks for supporting! ($coffeeCount ☕)"
                        } else {
                            "Buy the developer a coffee"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = RetroPalette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Unlimited batch photos are free — fuel updates!",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.InkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (coffeeCount > 0) RetroPalette.TealContainer else RetroPalette.LogoGoldSoft,
                modifier = Modifier.graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
            ) {
                Text(
                    text = if (coffeeCount > 0) "Cheers!" else "Coffee ☕",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = RetroPalette.LogoGoldInk,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Large animated steaming coffee celebration scene for the bottom sheet.
 */
@Composable
private fun AnimatedCoffeeHeroScene(
    hasSupported: Boolean,
    cupsSelected: Int
) {
    val transition = rememberInfiniteTransition(label = "coffee_hero")
    val steam by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_steam"
    )
    val bob by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_bob"
    )
    val glowScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_glow"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        RetroPalette.ActionOrange,
                        RetroPalette.ActionOrangeDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.size(width = 220.dp, height = 126.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            // Soft golden halo behind mug
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RetroPalette.LogoGold.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.62f),
                    radius = w * 0.34f * glowScale
                ),
                center = Offset(cx, h * 0.62f),
                radius = w * 0.34f * glowScale
            )

            // Floating rising steam wisps + warm sparkles / hearts
            val xOffsets = listOf(-22f, 0f, 22f)
            xOffsets.forEachIndexed { idx, xOff ->
                val phase = (steam + idx * 0.33f) % 1f
                val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                val y0 = h * 0.42f - phase * (h * 0.24f)
                val y1 = y0 - h * 0.14f
                val sway = sin((phase * 2.0 + idx * 0.8) * PI).toFloat() * 7f

                val path = Path().apply {
                    moveTo(cx + xOff + sway * 0.4f, y0)
                    quadraticTo(cx + xOff - sway, (y0 + y1) / 2f, cx + xOff + sway * 0.6f, y1)
                }
                drawPath(
                    path = path,
                    color = RetroPalette.LogoGold.copy(alpha = alpha * 0.90f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )

                // Floating golden sparkle / heart dot
                val dotY = h * 0.34f - ((phase + 0.18f) % 1f) * (h * 0.24f)
                drawCircle(
                    color = if (hasSupported) Color(0xFFFF8A80).copy(alpha = alpha) else RetroPalette.LogoSky.copy(alpha = alpha * 0.85f),
                    radius = if (hasSupported) 5.5f else 3.8f,
                    center = Offset(cx + xOff * 1.9f + sway, dotY)
                )
            }

            // Gently bobbing porcelain mug
            val mugCenterY = h * 0.64f + bob
            val mugW = 78f
            val mugH = 60f
            val left = cx - mugW / 2f
            val top = mugCenterY - mugH / 2f

            // Mug handle
            drawArc(
                color = Color(0xFFFFF8EC),
                startAngle = -75f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(left + mugW - 14f, top + 12f),
                size = Size(26f, 34f),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
            // Mug body
            drawRoundRect(
                color = Color(0xFFFFFBF2),
                topLeft = Offset(left, top),
                size = Size(mugW, mugH),
                cornerRadius = CornerRadius(18f, 18f)
            )
            // Golden cup sleeve
            drawRoundRect(
                color = RetroPalette.LogoGold,
                topLeft = Offset(left + 4f, top + 20f),
                size = Size(mugW - 8f, 20f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Cup coffee surface + crema
            drawOval(
                color = Color(0xFF3E1F0D),
                topLeft = Offset(left + 6f, top - 7f),
                size = Size(mugW - 12f, 15f)
            )
            drawOval(
                color = Color(0xFFC47A3C),
                topLeft = Offset(left + 16f, top - 3f),
                size = Size(mugW - 32f, 8f)
            )
            // Saucer
            drawRoundRect(
                color = Color(0xFFEAE3D0),
                topLeft = Offset(cx - 52f, mugCenterY + mugH / 2f + 3f),
                size = Size(104f, 8f),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Tiny badge showing cup multiplier (e.g. 1x/2x/3x)
            drawCircle(
                color = RetroPalette.LogoGold,
                radius = 13f,
                center = Offset(cx + mugW / 2f + 16f, top + 6f)
            )
            val innerColor = if (hasSupported) Color(0xFF015951) else RetroPalette.LogoGoldInk
            for (dotIdx in 0 until cupsSelected.coerceIn(1, 3)) {
                val dx = (dotIdx - (cupsSelected - 1) / 2f) * 6.5f
                drawCircle(
                    color = innerColor,
                    radius = 2.4f,
                    center = Offset(cx + mugW / 2f + 16f + dx, top + 6f)
                )
            }
        }
    }
}

/**
 * Animated 3D thank-you celebration showing two friends sitting together sharing coffee
 * with rising steam wisps, floating warm hearts, and gentle cozy breathing motion.
 */
@Composable
private fun AnimatedCoffeeThankYouScene() {
    val transition = rememberInfiniteTransition(label = "coffee_thankyou_3d")
    val steam by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ty_steam"
    )
    val breathe by transition.animateFloat(
        initialValue = 1.00f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ty_breathe"
    )
    val floatY by transition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ty_float"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFFBF9F2))
    ) {
        Image(
            painter = painterResource(id = R.drawable.coffee_thankyou_3d),
            contentDescription = "Two people sitting together enjoying coffee",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                    translationY = floatY
                }
        )

        // Overlay rising animated steam plumes from the clinking mugs + floating hearts
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f

            // Two curling steam wisps rising between the two cups
            listOf(-18f, 16f).forEachIndexed { idx, xShift ->
                val phase = (steam + idx * 0.45f) % 1f
                val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                val y0 = h * 0.52f - phase * (h * 0.22f)
                val y1 = y0 - h * 0.14f
                val sway = sin((phase * 2.2 + idx) * PI).toFloat() * 8f
                val p = Path().apply {
                    moveTo(cx + xShift + sway * 0.3f, y0)
                    quadraticTo(cx + xShift - sway, (y0 + y1) / 2f, cx + xShift + sway * 0.6f, y1)
                }
                drawPath(
                    path = p,
                    color = Color(0xFFFFF8E1).copy(alpha = alpha),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }

            // Floating celebratory golden & coral sparkles rising softly
            val sparkOffsets = listOf(-0.24f, -0.09f, 0.0f, 0.11f, 0.26f)
            sparkOffsets.forEachIndexed { idx, xFrac ->
                val phase = (steam + idx * 0.21f) % 1f
                val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f) * 0.90f
                val px = cx + w * xFrac + sin((phase * 2f + idx) * PI).toFloat() * 10f
                val py = h * 0.44f - phase * (h * 0.36f)
                drawCircle(
                    color = if (idx % 2 == 0) RetroPalette.LogoGold.copy(alpha = alpha)
                    else Color(0xFFFF7043).copy(alpha = alpha),
                    radius = if (idx % 2 == 0) 5.5f else 4.5f,
                    center = Offset(px, py)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = RetroPalette.ActionOrangeDeep.copy(alpha = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = "Cheers! Having a coffee together ☕",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = RetroPalette.LogoGold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyCoffeeBottomSheet(
    coffeeCount: Int,
    formattedPrices: Map<String, String>,
    isPurchasing: Boolean,
    onDismiss: () -> Unit,
    onBuyCoffee: (String) -> Unit
) {
    var selectedTierIndex by remember { mutableStateOf(0) } // 0..2 = presets, 3 = Custom
    var customAmountText by remember { mutableStateOf("150") }
    val isCustom = selectedTierIndex == 3
    val selectedTier = CoffeeTiers[selectedTierIndex.coerceIn(0, CoffeeTiers.lastIndex)]
    val customRupees = customAmountText.toIntOrNull() ?: 0
    val resolvedProductId = if (!isCustom) {
        selectedTier.productId
    } else {
        when {
            customRupees < 75 -> ProEntitlement.COFFEE_SMALL_ID
            customRupees < 150 -> ProEntitlement.COFFEE_MEDIUM_ID
            else -> ProEntitlement.COFFEE_LARGE_ID
        }
    }
    val selectedPriceLabel = if (isCustom) {
        if (customRupees > 0) "₹$customRupees" else "₹—"
    } else {
        formattedPrices[selectedTier.productId] ?: selectedTier.fallbackPrice
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = RetroPalette.SurfaceLowest,
        contentColor = RetroPalette.Ink,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedContent(
                targetState = coffeeCount > 0,
                transitionSpec = {
                    fadeIn(animationSpec = tween(350)) togetherWith fadeOut(animationSpec = tween(250))
                },
                label = "coffee_scene_switch"
            ) { showThankYou3d ->
                if (showThankYou3d) {
                    AnimatedCoffeeThankYouScene()
                } else {
                    AnimatedCoffeeHeroScene(
                        hasSupported = false,
                        cupsSelected = if (isCustom) {
                            when {
                                customRupees >= 150 -> 3
                                customRupees >= 75 -> 2
                                else -> 1
                            }
                        } else {
                            selectedTier.cups
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = RetroPalette.TealContainer
                ) {
                    Text(
                        text = "UNLIMITED PHOTOS · ALWAYS FREE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RetroPalette.Teal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = if (coffeeCount > 0) {
                        "Thank you for the coffee! ☕"
                    } else {
                        "Buy the developer a coffee"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = RetroPalette.Ink
                )

                Text(
                    text = "Every feature — including unlimited photos and PDFs — is 100% free and offline. If this app saves you time, you can treat the developer to a coffee!",
                    style = MaterialTheme.typography.bodySmall,
                    color = RetroPalette.InkSecondary
                )
            }

            if (coffeeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RetroPalette.TealContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You've shared $coffeeCount coffee(s) — thank you for keeping Let's Compress free and offline!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RetroPalette.Teal,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // 2x2 Bento grid so preset & custom cards never squeeze on narrow screens or large fonts
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 1).forEach { idx ->
                        val tier = CoffeeTiers[idx]
                        val isSelected = selectedTierIndex == idx
                        val priceText = formattedPrices[tier.productId] ?: tier.fallbackPrice
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) RetroPalette.ActionOrangeSoft else RetroPalette.SurfaceLow,
                            label = "coffee_tier_bg_$idx"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) RetroPalette.ActionOrange else RetroPalette.OutlineVariant,
                            label = "coffee_tier_border_$idx"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.02f else 1f,
                            animationSpec = spring(stiffness = 500f),
                            label = "coffee_tier_scale_$idx"
                        )
                        Surface(
                            onClick = { selectedTierIndex = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = "☕".repeat(tier.cups), fontSize = 13.sp, maxLines = 1)
                                    Text(
                                        text = priceText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RetroPalette.ActionOrange
                                    )
                                }
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = RetroPalette.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val idx = 2
                    val tier = CoffeeTiers[idx]
                    val isSelected = selectedTierIndex == idx
                    val priceText = formattedPrices[tier.productId] ?: tier.fallbackPrice
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) RetroPalette.ActionOrangeSoft else RetroPalette.SurfaceLow,
                        label = "coffee_tier_bg_$idx"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) RetroPalette.ActionOrange else RetroPalette.OutlineVariant,
                        label = "coffee_tier_border_$idx"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.02f else 1f,
                        animationSpec = spring(stiffness = 500f),
                        label = "coffee_tier_scale_$idx"
                    )
                    Surface(
                        onClick = { selectedTierIndex = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "☕".repeat(tier.cups), fontSize = 12.sp, maxLines = 1)
                                Text(
                                    text = priceText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RetroPalette.ActionOrange
                                )
                            }
                            Text(
                                text = tier.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RetroPalette.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val customBg by animateColorAsState(
                        targetValue = if (isCustom) RetroPalette.ActionOrangeSoft else RetroPalette.SurfaceLow,
                        label = "coffee_custom_bg"
                    )
                    val customBorder by animateColorAsState(
                        targetValue = if (isCustom) RetroPalette.ActionOrange else RetroPalette.OutlineVariant,
                        label = "coffee_custom_border"
                    )
                    Surface(
                        onClick = { selectedTierIndex = 3 },
                        shape = RoundedCornerShape(14.dp),
                        color = customBg,
                        border = BorderStroke(if (isCustom) 2.dp else 1.dp, customBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "✨", fontSize = 13.sp)
                                Text(
                                    text = if (isCustom && customRupees > 0) "₹$customRupees" else "Any ₹",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RetroPalette.ActionOrange
                                )
                            }
                            Text(
                                text = "Custom",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RetroPalette.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isCustom) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(5)
                            customAmountText = digits
                        },
                        label = { Text("Custom amount (₹)") },
                        prefix = {
                            Text(
                                text = "₹ ",
                                fontWeight = FontWeight.Bold,
                                color = RetroPalette.ActionOrange
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RetroPalette.ActionOrange,
                            unfocusedBorderColor = RetroPalette.Outline,
                            cursorColor = RetroPalette.ActionOrange
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("150", "250", "500").forEach { preset ->
                            Surface(
                                onClick = { customAmountText = preset },
                                shape = RoundedCornerShape(99.dp),
                                color = if (customAmountText == preset) RetroPalette.ActionOrange else RetroPalette.SurfaceLow
                            ) {
                                Text(
                                    text = "₹$preset",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (customAmountText == preset) RetroPalette.OnActionOrange else RetroPalette.Ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Google Play settles at the nearest store tier (₹49 / ₹99 / ₹199).",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = RetroPalette.InkSecondary
                    )
                }
            }

            val canBuy = !isPurchasing && (!isCustom || customRupees >= 10)
            Button(
                onClick = { onBuyCoffee(resolvedProductId) },
                enabled = canBuy,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RetroPalette.LogoGold,
                    contentColor = RetroPalette.LogoGoldInk,
                    disabledContainerColor = RetroPalette.SurfaceDim,
                    disabledContentColor = RetroPalette.InkSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = when {
                        isPurchasing -> "Opening Google Play..."
                        isCustom && customRupees < 10 -> "Enter at least ₹10"
                        isCustom -> "Buy Custom Coffee · $selectedPriceLabel"
                        else -> "Buy ${selectedTier.title} · $selectedPriceLabel"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
