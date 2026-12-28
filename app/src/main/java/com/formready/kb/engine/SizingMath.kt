package com.formready.kb.engine

import com.formready.kb.model.NormalizedRect
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin sizing and compression math, kept free of Android dependencies
 * so it can be thoroughly unit tested on the JVM.
 */
object SizingMath {

    data class Dimensions(val width: Int, val height: Int)

    data class SearchResult(
        val quality: Int,
        val bytes: ByteArray,
        val hitTarget: Boolean
    )

    fun kbToBytes(kb: Int): Int = kb.coerceAtLeast(1) * 1024

    fun toTargetKb(value: Int, isMegabytes: Boolean): Int {
        val safe = value.coerceAtLeast(1)
        return if (isMegabytes) (safe * 1024).coerceAtMost(50 * 1024) else safe.coerceAtMost(50 * 1024)
    }

    fun formatReadableSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
        } else {
            String.format(java.util.Locale.US, "%.1f KB", kb)
        }
    }

    fun savedPercent(originalBytes: Long, finalBytes: Int): Int {
        if (originalBytes <= 0L) return 0
        val pct = ((originalBytes - finalBytes).toDouble() / originalBytes.toDouble()) * 100.0
        return pct.roundToInt().coerceIn(0, 99)
    }

    /**
     * Computes the power-of-two BitmapFactory inSampleSize for safe decoding.
     */
    fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        maxDimension: Int
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || maxDimension <= 0) return 1
        var sampleSize = 1
        while (rawWidth / sampleSize > maxDimension * 2 || rawHeight / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    /**
     * Returns centered crop bounds for matching a target width:height aspect ratio.
     */
    fun computeAspectCrop(
        srcWidth: Int,
        srcHeight: Int,
        targetAspectW: Float,
        targetAspectH: Float
    ): CropRegion {
        if (srcWidth <= 0 || srcHeight <= 0 || targetAspectW <= 0f || targetAspectH <= 0f) {
            return CropRegion(0, 0, max(1, srcWidth), max(1, srcHeight))
        }
        val targetRatio = targetAspectW / targetAspectH
        val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
        return if (srcRatio > targetRatio) {
            val newWidth = (srcHeight * targetRatio).roundToInt().coerceIn(1, srcWidth)
            val left = (srcWidth - newWidth) / 2
            CropRegion(left, 0, newWidth, srcHeight)
        } else {
            val newHeight = (srcWidth / targetRatio).roundToInt().coerceIn(1, srcHeight)
            val top = (srcHeight - newHeight) / 2
            CropRegion(0, top, srcWidth, newHeight)
        }
    }

    data class CropRegion(val left: Int, val top: Int, val width: Int, val height: Int)

    fun aspectRatioToNormalizedCrop(
        srcWidth: Int,
        srcHeight: Int,
        targetAspectW: Float,
        targetAspectH: Float
    ): NormalizedRect {
        if (srcWidth <= 0 || srcHeight <= 0 || targetAspectW <= 0f || targetAspectH <= 0f) {
            return NormalizedRect(0f, 0f, 1f, 1f)
        }
        val region = computeAspectCrop(srcWidth, srcHeight, targetAspectW, targetAspectH)
        return NormalizedRect(
            left = region.left.toFloat() / srcWidth.toFloat(),
            top = region.top.toFloat() / srcHeight.toFloat(),
            right = (region.left + region.width).toFloat() / srcWidth.toFloat(),
            bottom = (region.top + region.height).toFloat() / srcHeight.toFloat()
        ).clamped()
    }

    fun computeNormalizedCrop(
        srcWidth: Int,
        srcHeight: Int,
        crop: NormalizedRect
    ): CropRegion {
        if (srcWidth <= 0 || srcHeight <= 0) {
            return CropRegion(0, 0, max(1, srcWidth), max(1, srcHeight))
        }
        val c = crop.clamped()
        val left = (c.left * srcWidth).roundToInt().coerceIn(0, srcWidth - 1)
        val top = (c.top * srcHeight).roundToInt().coerceIn(0, srcHeight - 1)
        val right = (c.right * srcWidth).roundToInt().coerceIn(left + 1, srcWidth)
        val bottom = (c.bottom * srcHeight).roundToInt().coerceIn(top + 1, srcHeight)
        return CropRegion(
            left = left,
            top = top,
            width = max(1, right - left),
            height = max(1, bottom - top)
        )
    }

    /**
     * Scales dimensions down proportionally by [factor], never dropping below [minDimension].
     */
    fun scaleDimensions(
        width: Int,
        height: Int,
        factor: Float,
        minDimension: Int = 96
    ): Dimensions {
        val safeFactor = factor.coerceIn(0.1f, 1.0f)
        val longest = max(width, height)
        if (longest <= minDimension) return Dimensions(width, height)
        val scaledW = max(1, (width * safeFactor).roundToInt())
        val scaledH = max(1, (height * safeFactor).roundToInt())
        return if (max(scaledW, scaledH) < minDimension) {
            val clampScale = minDimension.toFloat() / longest.toFloat()
            Dimensions(
                width = max(1, (width * clampScale).roundToInt()),
                height = max(1, (height * clampScale).roundToInt())
            )
        } else {
            Dimensions(scaledW, scaledH)
        }
    }

    /**
     * Binary-searches quality in [minQuality, maxQuality] to find the highest quality
     * whose encoded byte length is <= [targetBytes].
     */
    fun binarySearchQuality(
        targetBytes: Int,
        minQuality: Int = 20,
        maxQuality: Int = 96,
        encoder: (quality: Int) -> ByteArray
    ): SearchResult {
        var low = minQuality.coerceIn(1, 100)
        var high = maxQuality.coerceIn(low, 100)
        var bestUnderQuality = -1
        var bestUnderBytes: ByteArray? = null
        var lowestBytes: ByteArray? = null

        while (low <= high) {
            val mid = (low + high) / 2
            val encoded = encoder(mid)
            if (lowestBytes == null || encoded.size < lowestBytes.size) {
                lowestBytes = encoded
            }
            if (encoded.size <= targetBytes) {
                bestUnderQuality = mid
                bestUnderBytes = encoded
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return if (bestUnderBytes != null) {
            SearchResult(
                quality = bestUnderQuality,
                bytes = bestUnderBytes,
                hitTarget = true
            )
        } else {
            SearchResult(
                quality = minQuality,
                bytes = lowestBytes ?: encoder(minQuality),
                hitTarget = false
            )
        }
    }

    /**
     * Cleans a signature pixel ARGB value: bright paper pixels become pure white,
     * darker ink pixels stay dark with boosted contrast.
     */
    fun enhanceSignaturePixel(argb: Int, backgroundLumaThreshold: Int = 165): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        val luma = (0.299 * r + 0.587 * g + 0.114 * b).roundToInt()
        return if (luma >= backgroundLumaThreshold) {
            0xFFFFFFFF.toInt()
        } else {
            val factor = (luma.toFloat() / backgroundLumaThreshold.toFloat()).coerceIn(0f, 1f)
            val darkened = (factor * factor * 110f).roundToInt().coerceIn(0, 120)
            (0xFF shl 24) or (darkened shl 16) or (darkened shl 8) or darkened
        }
    }
}
