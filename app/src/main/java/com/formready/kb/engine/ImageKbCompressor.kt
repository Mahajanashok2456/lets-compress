package com.formready.kb.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.formready.kb.model.CompressionResult
import com.formready.kb.model.NormalizedRect
import java.io.ByteArrayOutputStream

object ImageKbCompressor {

    private const val MAX_DECODE_DIMENSION = 2200

    fun queryUriSize(context: Context, uri: Uri): Long {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0 && c.moveToFirst()) {
                return c.getLong(idx)
            }
        }
        return context.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
    }

    fun preparePreviewBitmap(
        context: Context,
        uri: Uri,
        aspectWidth: Float?,
        aspectHeight: Float?,
        cleanSignature: Boolean,
        maxDimension: Int = MAX_DECODE_DIMENSION,
        customCrop: NormalizedRect? = null
    ): Bitmap {
        val decoded = decodeOrientedBitmap(context, uri, maxDimension)
        val cropped = when {
            customCrop != null -> {
                val crop = SizingMath.computeNormalizedCrop(decoded.width, decoded.height, customCrop)
                val result = Bitmap.createBitmap(decoded, crop.left, crop.top, crop.width, crop.height)
                if (result != decoded) decoded.recycle()
                result
            }
            aspectWidth != null && aspectHeight != null -> {
                val crop = SizingMath.computeAspectCrop(
                    decoded.width,
                    decoded.height,
                    aspectWidth,
                    aspectHeight
                )
                val result = Bitmap.createBitmap(decoded, crop.left, crop.top, crop.width, crop.height)
                if (result != decoded) decoded.recycle()
                result
            }
            else -> decoded
        }
        return if (cleanSignature) {
            val cleaned = applySignatureCleanup(cropped)
            if (cleaned != cropped) cropped.recycle()
            cleaned
        } else {
            cropped
        }
    }

    /**
     * Compresses [preparedBitmap] (with optional normalized privacy redaction bars)
     * strictly under [targetKb] KB, stripping all EXIF metadata by fresh JPEG encoding.
     */
    fun compressPreparedBitmap(
        preparedBitmap: Bitmap,
        targetKb: Int,
        redactions: List<NormalizedRect>,
        fileBaseName: String,
        originalBytes: Long
    ): CompressionResult {
        val targetBytes = SizingMath.kbToBytes(targetKb)
        var working = preparedBitmap.copy(Bitmap.Config.ARGB_8888, true)

        if (redactions.isNotEmpty()) {
            drawRedactions(working, redactions)
        }

        // First try compressing at current dimensions
        var search = SizingMath.binarySearchQuality(
            targetBytes = targetBytes,
            minQuality = 28,
            maxQuality = 95
        ) { quality ->
            encodeJpeg(working, quality)
        }

        // If still larger than targetBytes, progressively scale down and re-search quality
        var attempts = 0
        while (!search.hitTarget && attempts < 10 && maxOf(working.width, working.height) > 96) {
            val nextDims = SizingMath.scaleDimensions(working.width, working.height, 0.82f, minDimension = 96)
            if (nextDims.width == working.width && nextDims.height == working.height) break

            val scaled = Bitmap.createScaledBitmap(working, nextDims.width, nextDims.height, true)
            if (scaled != working) working.recycle()
            working = scaled

            search = SizingMath.binarySearchQuality(
                targetBytes = targetBytes,
                minQuality = 22,
                maxQuality = 92
            ) { quality ->
                encodeJpeg(working, quality)
            }
            attempts++
        }

        // Last-resort ultra-low quality pass if target is tiny (e.g. 10 KB)
        if (!search.hitTarget) {
            search = SizingMath.binarySearchQuality(
                targetBytes = targetBytes,
                minQuality = 5,
                maxQuality = 28
            ) { quality ->
                encodeJpeg(working, quality)
            }
        }

        val finalW = working.width
        val finalH = working.height
        working.recycle()

        return CompressionResult(
            fileName = "${fileBaseName}_${targetKb}kb.jpg",
            mimeType = "image/jpeg",
            bytes = search.bytes,
            originalBytes = originalBytes,
            width = finalW,
            height = finalH,
            qualityUsed = search.quality,
            exifStripped = true, // Fresh Bitmap -> JPEG stream omits all GPS/camera EXIF tags
            reachedTarget = search.bytes.size <= targetBytes
        )
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val sample = SizingMath.calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: error("Could not decode image")

        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val oriented = if (!matrix.isIdentity) {
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated != raw) raw.recycle()
            rotated
        } else {
            raw
        }

        // Flatten transparency onto white paper background so JPEG never turns alpha black
        val flattened = Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flattened)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(oriented, 0f, 0f, null)
        if (oriented != flattened) oriented.recycle()
        return flattened
    }

    private fun applySignatureCleanup(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            pixels[i] = SizingMath.enhanceSignaturePixel(pixels[i])
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun drawRedactions(bitmap: Bitmap, redactions: List<NormalizedRect>) {
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        for (rect in redactions) {
            val c = rect.clamped()
            canvas.drawRect(c.left * w, c.top * h, c.right * w, c.bottom * h, paint)
        }
    }

    private fun encodeJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)
        return out.toByteArray()
    }
}
