package com.formready.kb.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.formready.kb.model.NormalizedRect
import com.formready.kb.ui.theme.RetroPalette
import kotlin.math.abs
import kotlin.math.hypot

private enum class CropHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    MOVE
}

@Composable
fun CropableImagePreview(
    bitmap: Bitmap,
    crop: NormalizedRect,
    onCropChange: (NormalizedRect) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.5f)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val latestCrop by rememberUpdatedState(crop.clamped())
    val latestOnCropChange by rememberUpdatedState(onCropChange)
    val touchRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }
    val minSpan = 0.12f

    var activeHandle by remember { mutableStateOf<CropHandle?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, RetroPalette.ActionOrange, RoundedCornerShape(12.dp))
            .onSizeChanged { boxSize = it }
            .pointerInput(boxSize) {
                if (boxSize.width <= 0 || boxSize.height <= 0) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        val w = boxSize.width.toFloat()
                        val h = boxSize.height.toFloat()
                        val c = latestCrop
                        val l = c.left * w
                        val t = c.top * h
                        val r = c.right * w
                        val b = c.bottom * h
                        val mx = (l + r) / 2f
                        val my = (t + b) / 2f

                        activeHandle = when {
                            hypot(start.x - l, start.y - t) <= touchRadiusPx -> CropHandle.TOP_LEFT
                            hypot(start.x - r, start.y - t) <= touchRadiusPx -> CropHandle.TOP_RIGHT
                            hypot(start.x - l, start.y - b) <= touchRadiusPx -> CropHandle.BOTTOM_LEFT
                            hypot(start.x - r, start.y - b) <= touchRadiusPx -> CropHandle.BOTTOM_RIGHT
                            abs(start.x - l) <= touchRadiusPx && start.y in (t - touchRadiusPx)..(b + touchRadiusPx) -> CropHandle.LEFT
                            abs(start.x - r) <= touchRadiusPx && start.y in (t - touchRadiusPx)..(b + touchRadiusPx) -> CropHandle.RIGHT
                            abs(start.y - t) <= touchRadiusPx && start.x in (l - touchRadiusPx)..(r + touchRadiusPx) -> CropHandle.TOP
                            abs(start.y - b) <= touchRadiusPx && start.x in (l - touchRadiusPx)..(r + touchRadiusPx) -> CropHandle.BOTTOM
                            start.x in l..r && start.y in t..b -> CropHandle.MOVE
                            else -> {
                                // Nearest side if tapped slightly outside
                                val dists = listOf(
                                    CropHandle.LEFT to abs(start.x - l),
                                    CropHandle.RIGHT to abs(start.x - r),
                                    CropHandle.TOP to abs(start.y - t),
                                    CropHandle.BOTTOM to abs(start.y - b)
                                )
                                dists.minByOrNull { it.second }?.first
                            }
                        }
                        // Touch edge midpoint check keeps compiler happy
                        @Suppress("UNUSED_EXPRESSION")
                        mx + my
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val handle = activeHandle ?: return@detectDragGestures
                        val w = boxSize.width.toFloat().coerceAtLeast(1f)
                        val h = boxSize.height.toFloat().coerceAtLeast(1f)
                        val dx = dragAmount.x / w
                        val dy = dragAmount.y / h
                        val c = latestCrop

                        val next = when (handle) {
                            CropHandle.LEFT -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - minSpan)
                            )
                            CropHandle.RIGHT -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + minSpan, 1f)
                            )
                            CropHandle.TOP -> c.copy(
                                top = (c.top + dy).coerceIn(0f, c.bottom - minSpan)
                            )
                            CropHandle.BOTTOM -> c.copy(
                                bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f)
                            )
                            CropHandle.TOP_LEFT -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                top = (c.top + dy).coerceIn(0f, c.bottom - minSpan)
                            )
                            CropHandle.TOP_RIGHT -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                top = (c.top + dy).coerceIn(0f, c.bottom - minSpan)
                            )
                            CropHandle.BOTTOM_LEFT -> c.copy(
                                left = (c.left + dx).coerceIn(0f, c.right - minSpan),
                                bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f)
                            )
                            CropHandle.BOTTOM_RIGHT -> c.copy(
                                right = (c.right + dx).coerceIn(c.left + minSpan, 1f),
                                bottom = (c.bottom + dy).coerceIn(c.top + minSpan, 1f)
                            )
                            CropHandle.MOVE -> {
                                val spanW = c.right - c.left
                                val spanH = c.bottom - c.top
                                val newL = (c.left + dx).coerceIn(0f, 1f - spanW)
                                val newT = (c.top + dy).coerceIn(0f, 1f - spanH)
                                NormalizedRect(newL, newT, newL + spanW, newT + spanH)
                            }
                        }
                        latestOnCropChange(next.clamped())
                    },
                    onDragEnd = { activeHandle = null },
                    onDragCancel = { activeHandle = null }
                )
            }
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = "Crop preview",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = latestCrop
            val l = c.left * size.width
            val t = c.top * size.height
            val r = c.right * size.width
            val b = c.bottom * size.height
            val cw = (r - l).coerceAtLeast(1f)
            val ch = (b - t).coerceAtLeast(1f)

            val scrim = Color.Black.copy(alpha = 0.55f)
            // Top scrim
            if (t > 0f) drawRect(scrim, Offset.Zero, Size(size.width, t))
            // Bottom scrim
            if (b < size.height) drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
            // Left scrim
            if (l > 0f) drawRect(scrim, Offset(0f, t), Size(l, ch))
            // Right scrim
            if (r < size.width) drawRect(scrim, Offset(r, t), Size(size.width - r, ch))

            // Rule-of-thirds grid lines inside crop area
            val gridColor = Color.White.copy(alpha = 0.45f)
            drawLine(gridColor, Offset(l + cw / 3f, t), Offset(l + cw / 3f, b), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(l + 2f * cw / 3f, t), Offset(l + 2f * cw / 3f, b), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(l, t + ch / 3f), Offset(r, t + ch / 3f), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(l, t + 2f * ch / 3f), Offset(r, t + 2f * ch / 3f), strokeWidth = 1.5f)

            // Main crop rectangle border
            drawRect(
                color = Color.White,
                topLeft = Offset(l, t),
                size = Size(cw, ch),
                style = Stroke(width = 3f)
            )

            // Side drag pills (top, bottom, left, right)
            val pillLong = 34f
            val pillShort = 9f
            val accent = RetroPalette.ActionOrange
            // Top side pill
            drawRoundRect(
                color = accent,
                topLeft = Offset((l + r) / 2f - pillLong / 2f, t - pillShort / 2f),
                size = Size(pillLong, pillShort),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Bottom side pill
            drawRoundRect(
                color = accent,
                topLeft = Offset((l + r) / 2f - pillLong / 2f, b - pillShort / 2f),
                size = Size(pillLong, pillShort),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Left side pill
            drawRoundRect(
                color = accent,
                topLeft = Offset(l - pillShort / 2f, (t + b) / 2f - pillLong / 2f),
                size = Size(pillShort, pillLong),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Right side pill
            drawRoundRect(
                color = accent,
                topLeft = Offset(r - pillShort / 2f, (t + b) / 2f - pillLong / 2f),
                size = Size(pillShort, pillLong),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Corner circles
            val cornerR = 11f
            listOf(
                Offset(l, t),
                Offset(r, t),
                Offset(l, b),
                Offset(r, b)
            ).forEach { pt ->
                drawCircle(color = Color.White, radius = cornerR + 2.5f, center = pt)
                drawCircle(color = accent, radius = cornerR, center = pt)
            }
        }
    }
}
