package com.formready.kb.model

import android.net.Uri

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun clamped(): NormalizedRect {
        val l = left.coerceIn(0f, 1f)
        val t = top.coerceIn(0f, 1f)
        val r = right.coerceIn(0f, 1f)
        val b = bottom.coerceIn(0f, 1f)
        return NormalizedRect(
            left = minOf(l, r),
            top = minOf(t, b),
            right = maxOf(l, r),
            bottom = maxOf(t, b)
        )
    }
}

data class CompressionProgress(
    val completed: Int,
    val total: Int,
    val stageTitle: String,
    val buddyMessage: String,
    val isPdf: Boolean
) {
    val remaining: Int get() = (total - completed).coerceAtLeast(0)
    val fraction: Float get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class CompressionResult(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val originalBytes: Long,
    val width: Int,
    val height: Int,
    val qualityUsed: Int,
    val exifStripped: Boolean,
    val reachedTarget: Boolean,
    val savedUri: Uri? = null,
    val shareUri: Uri? = null,
    val savedLocationLabel: String = "Downloads/LetsCompress",
    val pageCount: Int = 1
) {
    val finalKb: Float get() = bytes.size / 1024f
    val originalKb: Float get() = originalBytes / 1024f
}
