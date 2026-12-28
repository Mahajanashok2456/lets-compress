package com.formready.kb.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.formready.kb.R

/**
 * Genuine 3D clay-gloss emoji assets styled with the Let's Compress logo palette
 * (deep forest teal, golden amber, warm cream, and sky blue).
 */
@Composable
fun Emoji3dPhoto(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.emoji_3d_photo),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Emoji3dPdfDoc(
    size: Dp = 44.dp,
    isShrinkVariant: Boolean = false,
    modifier: Modifier = Modifier
) {
    val resId = if (isShrinkVariant) R.drawable.emoji_3d_pdf_shrink else R.drawable.emoji_3d_images_pdf
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Emoji3dFolder(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.emoji_3d_folder),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Emoji3dShield(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.emoji_3d_shield),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Emoji3dGoldStar(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.emoji_3d_star),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Emoji3dCheckBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.48f
        val r = w * 0.42f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFEA85), Color(0xFFFBC617), Color(0xFFD9820B)),
                center = Offset(cx - r * 0.25f, cy - r * 0.28f),
                radius = r * 1.35f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.35f),
            topLeft = Offset(cx - r * 0.55f, cy - r * 0.75f),
            size = Size(r * 0.85f, r * 0.36f)
        )
        val check = Path().apply {
            moveTo(cx - r * 0.36f, cy + r * 0.02f)
            lineTo(cx - r * 0.08f, cy + r * 0.30f)
            lineTo(cx + r * 0.40f, cy - r * 0.26f)
        }
        drawPath(
            check,
            color = Color(0xFF01443E),
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
