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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.formready.kb.model.NormalizedRect
import kotlin.math.abs

@Composable
fun RedactableImagePreview(
    bitmap: Bitmap,
    redactions: List<NormalizedRect>,
    maskModeEnabled: Boolean,
    onAddRedaction: (NormalizedRect) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.5f)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    val accentColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (maskModeEnabled) 1.5.dp else 1.dp,
                color = if (maskModeEnabled) accentColor else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .onSizeChanged { boxSize = it }
            .pointerInput(maskModeEnabled, boxSize) {
                if (!maskModeEnabled || boxSize.width <= 0 || boxSize.height <= 0) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        dragStart = start
                        dragEnd = start
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragEnd = change.position
                    },
                    onDragEnd = {
                        val s = dragStart
                        val e = dragEnd
                        if (s != null && e != null && (abs(e.x - s.x) > 12f || abs(e.y - s.y) > 8f)) {
                            val w = boxSize.width.toFloat()
                            val h = boxSize.height.toFloat()
                            onAddRedaction(
                                NormalizedRect(
                                    left = minOf(s.x, e.x) / w,
                                    top = minOf(s.y, e.y) / h,
                                    right = maxOf(s.x, e.x) / w,
                                    bottom = maxOf(s.y, e.y) / h
                                ).clamped()
                            )
                        }
                        dragStart = null
                        dragEnd = null
                    },
                    onDragCancel = {
                        dragStart = null
                        dragEnd = null
                    }
                )
            }
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = "Preview",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            redactions.forEach { rect ->
                val c = rect.clamped()
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(c.left * size.width, c.top * size.height),
                    size = Size(
                        (c.right - c.left) * size.width,
                        (c.bottom - c.top) * size.height
                    )
                )
            }

            val s = dragStart
            val e = dragEnd
            if (s != null && e != null) {
                val left = minOf(s.x, e.x).coerceIn(0f, size.width)
                val top = minOf(s.y, e.y).coerceIn(0f, size.height)
                val right = maxOf(s.x, e.x).coerceIn(0f, size.width)
                val bottom = maxOf(s.y, e.y).coerceIn(0f, size.height)
                drawRect(
                    color = Color.Black.copy(alpha = 0.75f),
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top)
                )
                drawRect(
                    color = accentColor,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    style = Stroke(width = 3f)
                )
            }
        }
    }
}
