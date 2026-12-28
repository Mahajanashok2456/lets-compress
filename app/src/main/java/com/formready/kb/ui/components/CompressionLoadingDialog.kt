package com.formready.kb.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.formready.kb.model.CompressionProgress
import com.formready.kb.ui.theme.RetroPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompressionLoadingDialog(
    progress: CompressionProgress
) {
    val unitNoun = if (progress.isPdf) "pages" else "photos"
    val pct = (progress.fraction * 100f).roundToInt().coerceIn(0, 100)

    // Cycle fun extra chatter lines every 2.2s so long PDFs always feel alive
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2200)
            tick++
        }
    }

    val playfulExtras = remember(progress.isPdf) {
        if (progress.isPdf) {
            listOf(
                "Parsing pages and shrinking images cleanly...",
                "Converting large pages into a compact PDF.",
                "Balancing text clarity and target file size.",
                "Almost ready. Packing pages locally."
            )
        } else {
            listOf(
                "Shrinking your photos to fit your target...",
                "Clearing hidden camera details and saving locally.",
                "Optimizing resolution and sharpness."
            )
        }
    }
    val speechText = if (progress.buddyMessage.isNotBlank() && tick % 2 == 0) {
        progress.buddyMessage
    } else {
        playfulExtras[tick % playfulExtras.size]
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RetroPalette.SurfaceLowest,
            border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Speech bubble
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RetroPalette.SurfaceLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = speechText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = RetroPalette.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                // Playful animated character playing with a floating page
                PlayfulBuddyAnimation(
                    isPdf = progress.isPdf,
                    modifier = Modifier.size(148.dp)
                )

                // Stage title
                Text(
                    text = progress.stageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = RetroPalette.Ink,
                    textAlign = TextAlign.Center
                )

                // Progress bar + percentage
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress.fraction.coerceAtLeast(0.05f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = RetroPalette.ActionOrange,
                        trackColor = RetroPalette.SurfaceLow
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$pct% complete",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RetroPalette.Navy
                        )
                        Text(
                            text = "Running on your phone",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = RetroPalette.InkSecondary
                        )
                    }
                }

                // Clear Done vs Left counters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProgressStatBox(
                        label = "DONE",
                        value = "${progress.completed}",
                        sub = unitNoun,
                        highlightColor = RetroPalette.Teal,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressStatBox(
                        label = "LEFT TO DO",
                        value = "${progress.remaining}",
                        sub = unitNoun,
                        highlightColor = RetroPalette.ActionOrange,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressStatBox(
                        label = "TOTAL",
                        value = "${progress.total}",
                        sub = unitNoun,
                        highlightColor = RetroPalette.Navy,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressStatBox(
    label: String,
    value: String,
    sub: String,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RetroPalette.Background)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = RetroPalette.InkSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = highlightColor
        )
        Text(
            text = sub,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = RetroPalette.InkSecondary
        )
    }
}

/**
 * Playful animated cartoon buddy bouncing, wiggling big eyebrows, waving arms,
 * and tossing a mini document/photo card into the air while files compress.
 */
@Composable
private fun PlayfulBuddyAnimation(
    isPdf: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "buddy_anim")
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val wave by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val jumpY = -bounce * (h * 0.06f)

        // Floor shadow
        val shadowScale = 1f - bounce * 0.22f
        drawOval(
            color = Color(0x26171717),
            topLeft = Offset(cx - w * 0.22f * shadowScale, h * 0.88f),
            size = Size(w * 0.44f * shadowScale, h * 0.07f)
        )

        // Floating playful paper/PDF card juggled above hand
        val cardAngle = spin
        val cardArcY = h * 0.20f + sin(Math.toRadians(spin.toDouble())).toFloat() * (h * 0.07f)
        val cardCenter = Offset(w * 0.80f, cardArcY)
        rotate(degrees = sin(Math.toRadians(cardAngle.toDouble())).toFloat() * 18f, pivot = cardCenter) {
            val cw = w * 0.19f
            val ch = h * 0.23f
            drawRoundRect(
                color = if (isPdf) RetroPalette.LogoGoldSoft else RetroPalette.ActionOrangeSoft,
                topLeft = Offset(cardCenter.x - cw / 2f, cardCenter.y - ch / 2f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = if (isPdf) RetroPalette.LogoAmber else RetroPalette.Teal,
                topLeft = Offset(cardCenter.x - cw / 2f, cardCenter.y - ch / 2f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 3f)
            )
            // Tiny lines on paper
            drawLine(
                color = RetroPalette.Ink,
                start = Offset(cardCenter.x - cw * 0.26f, cardCenter.y - ch * 0.15f),
                end = Offset(cardCenter.x + cw * 0.26f, cardCenter.y - ch * 0.15f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = RetroPalette.InkSecondary,
                start = Offset(cardCenter.x - cw * 0.26f, cardCenter.y + ch * 0.08f),
                end = Offset(cardCenter.x + cw * 0.18f, cardCenter.y + ch * 0.08f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }

        // Legs + yellow shoes
        val hipY = h * 0.72f + jumpY
        val legKick = wave * 7f
        drawLine(
            color = Color(0xFFFFD1A9),
            start = Offset(cx - w * 0.07f, hipY),
            end = Offset(cx - w * 0.10f - legKick, h * 0.85f + jumpY * 0.5f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFD1A9),
            start = Offset(cx + w * 0.07f, hipY),
            end = Offset(cx + w * 0.10f + legKick, h * 0.85f + jumpY * 0.5f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
        drawOval(
            color = RetroPalette.LogoGold,
            topLeft = Offset(cx - w * 0.16f - legKick, h * 0.83f + jumpY * 0.5f),
            size = Size(w * 0.11f, h * 0.06f)
        )
        drawOval(
            color = RetroPalette.LogoGold,
            topLeft = Offset(cx + w * 0.05f + legKick, h * 0.83f + jumpY * 0.5f),
            size = Size(w * 0.11f, h * 0.06f)
        )

        // Logo gold shorts
        drawRoundRect(
            color = RetroPalette.LogoGold,
            topLeft = Offset(cx - w * 0.13f, h * 0.65f + jumpY),
            size = Size(w * 0.26f, h * 0.10f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = RetroPalette.Ink,
            topLeft = Offset(cx - w * 0.13f, h * 0.65f + jumpY),
            size = Size(w * 0.26f, h * 0.10f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.5f)
        )

        // Logo teal tee
        val shirtTop = h * 0.48f + jumpY
        drawRoundRect(
            color = RetroPalette.ActionOrange,
            topLeft = Offset(cx - w * 0.14f, shirtTop),
            size = Size(w * 0.28f, h * 0.19f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = RetroPalette.Ink,
            topLeft = Offset(cx - w * 0.14f, shirtTop),
            size = Size(w * 0.28f, h * 0.19f),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 2.5f)
        )

        // Waving arms
        val leftHandY = h * 0.43f + jumpY - wave * 12f
        val rightHandY = h * 0.39f + jumpY + wave * 10f
        drawLine(
            color = Color(0xFFFFD1A9),
            start = Offset(cx - w * 0.13f, h * 0.53f + jumpY),
            end = Offset(cx - w * 0.27f, leftHandY),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFD1A9),
            start = Offset(cx + w * 0.13f, h * 0.53f + jumpY),
            end = Offset(cx + w * 0.27f, rightHandY),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )

        // Round expressive head + classic puffy cheek silhouette
        val headY = h * 0.31f + jumpY
        val headR = w * 0.18f
        // Ear
        drawCircle(
            color = Color(0xFFFFD1A9),
            radius = w * 0.042f,
            center = Offset(cx - headR * 0.95f, headY + headR * 0.1f)
        )
        // Head base
        drawOval(
            color = Color(0xFFFFD1A9),
            topLeft = Offset(cx - headR * 1.05f, headY - headR * 0.92f),
            size = Size(headR * 2.1f, headR * 1.84f)
        )
        drawOval(
            color = RetroPalette.Ink,
            topLeft = Offset(cx - headR * 1.05f, headY - headR * 0.92f),
            size = Size(headR * 2.1f, headR * 1.84f),
            style = Stroke(width = 3f)
        )

        // Short cropped hair cap
        val hairPath = Path().apply {
            moveTo(cx - headR * 0.98f, headY - headR * 0.18f)
            quadraticTo(cx - headR * 0.85f, headY - headR * 0.98f, cx, headY - headR * 0.95f)
            quadraticTo(cx + headR * 0.85f, headY - headR * 0.98f, cx + headR * 0.96f, headY - headR * 0.25f)
            quadraticTo(cx + headR * 0.25f, headY - headR * 0.45f, cx - headR * 0.98f, headY - headR * 0.18f)
            close()
        }
        drawPath(hairPath, color = RetroPalette.Ink)

        // Rosy cheeks
        drawCircle(
            color = Color(0x66FF6B6B),
            radius = w * 0.042f,
            center = Offset(cx - headR * 0.56f, headY + headR * 0.28f)
        )
        drawCircle(
            color = Color(0x66FF6B6B),
            radius = w * 0.042f,
            center = Offset(cx + headR * 0.58f, headY + headR * 0.28f)
        )

        // Signature thick playful eyebrows (wiggle slightly!)
        val browLift = bounce * 3.5f
        drawLine(
            color = RetroPalette.Ink,
            start = Offset(cx - headR * 0.58f, headY - headR * 0.26f - browLift),
            end = Offset(cx - headR * 0.15f, headY - headR * 0.30f - browLift),
            strokeWidth = 7.5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = RetroPalette.Ink,
            start = Offset(cx + headR * 0.14f, headY - headR * 0.30f - browLift),
            end = Offset(cx + headR * 0.58f, headY - headR * 0.26f - browLift),
            strokeWidth = 7.5f,
            cap = StrokeCap.Round
        )

        // Big expressive eyes
        drawCircle(
            color = Color.White,
            radius = w * 0.045f,
            center = Offset(cx - headR * 0.36f, headY - headR * 0.02f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.045f,
            center = Offset(cx + headR * 0.36f, headY - headR * 0.02f)
        )
        drawCircle(
            color = RetroPalette.Ink,
            radius = w * 0.025f,
            center = Offset(cx - headR * 0.33f + wave * 1.5f, headY - headR * 0.02f)
        )
        drawCircle(
            color = RetroPalette.Ink,
            radius = w * 0.025f,
            center = Offset(cx + headR * 0.39f + wave * 1.5f, headY - headR * 0.02f)
        )

        // Cheerful cheeky smile
        drawArc(
            color = Color(0xFFD64545),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = true,
            topLeft = Offset(cx - headR * 0.22f, headY + headR * 0.30f),
            size = Size(headR * 0.44f, headR * 0.32f)
        )
        drawArc(
            color = RetroPalette.Ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - headR * 0.22f, headY + headR * 0.30f),
            size = Size(headR * 0.44f, headR * 0.32f),
            style = Stroke(width = 2.5f)
        )
    }
}
