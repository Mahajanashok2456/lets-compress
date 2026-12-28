package com.formready.kb.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.formready.kb.model.CompressionProgress
import com.formready.kb.model.CompressionResult
import java.io.ByteArrayOutputStream
import kotlin.math.min

object PdfKbProcessor {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val A4_MARGIN_PT = 24f

    fun queryPdfPageCount(context: Context, pdfUri: Uri): Int {
        return runCatching {
            context.contentResolver.openFileDescriptor(pdfUri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            } ?: 0
        }.getOrDefault(0)
    }

    fun imagesToPdfUnderKb(
        context: Context,
        imageUris: List<Uri>,
        targetKb: Int,
        fileBaseName: String = "LetsCompress_Document",
        onProgress: (CompressionProgress) -> Unit = {}
    ): CompressionResult {
        require(imageUris.isNotEmpty()) { "Select at least one image" }
        val targetBytes = SizingMath.kbToBytes(targetKb)
        val total = imageUris.size
        val originalTotal = imageUris.sumOf { ImageKbCompressor.queryUriSize(context, it) }

        val basePages = imageUris.mapIndexed { idx, uri ->
            onProgress(
                CompressionProgress(
                    completed = idx,
                    total = total,
                    stageTitle = "Preparing photo ${idx + 1} of $total",
                    buddyMessage = "Wait! Loading photo ${idx + 1} and fixing rotation... (${total - idx} left)",
                    isPdf = true
                )
            )
            ImageKbCompressor.preparePreviewBitmap(
                context = context,
                uri = uri,
                aspectWidth = null,
                aspectHeight = null,
                cleanSignature = false
            )
        }

        try {
            val estimatedOverhead = 512 + total * 260
            val totalImageBudget = (targetBytes - estimatedOverhead).coerceAtLeast(total * 1024)
            val perPageBudget = (totalImageBudget / total).coerceAtLeast(900)

            var bestBytes: ByteArray? = null
            var bestQuality = 75

            // Pass 1: Fit each photo cleanly inside perPageBudget
            val pageImages = basePages.mapIndexed { idx, bmp ->
                onProgress(
                    CompressionProgress(
                        completed = idx,
                        total = total,
                        stageTitle = "Compressing page ${idx + 1} of $total",
                        buddyMessage = "Converting photo ${idx + 1} into a crisp PDF page... (${total - idx} left)",
                        isPdf = true
                    )
                )
                val encoded = encodeBitmapForBudget(bmp, perPageBudget)
                bestQuality = encoded.quality
                buildA4PageImage(encoded.jpegBytes, encoded.width, encoded.height)
            }

            onProgress(
                CompressionProgress(
                    completed = total,
                    total = total,
                    stageTitle = "Assembling PDF...",
                    buddyMessage = "Packing all $total pages together into one PDF!",
                    isPdf = true
                )
            )
            var candidate = DirectPdfWriter.buildPdf(pageImages)
            bestBytes = candidate

            // If slightly over targetBytes, run one tighter tightening pass
            if (candidate.size > targetBytes) {
                val ratio = (targetBytes - estimatedOverhead).toFloat() / (candidate.size - estimatedOverhead).coerceAtLeast(1).toFloat()
                val tighterBudget = ((perPageBudget * ratio) * 0.92f).toInt().coerceAtLeast(700)
                val tighterPages = basePages.mapIndexed { idx, bmp ->
                    onProgress(
                        CompressionProgress(
                            completed = idx,
                            total = total,
                            stageTitle = "Fine-tuning page ${idx + 1} of $total",
                            buddyMessage = "Almost there! Trimming page ${idx + 1} so it fits your limit...",
                            isPdf = true
                        )
                    )
                    val encoded = encodeBitmapForBudget(bmp, tighterBudget, minQuality = 14, minEdgePx = 180)
                    bestQuality = encoded.quality
                    buildA4PageImage(encoded.jpegBytes, encoded.width, encoded.height)
                }
                val secondCandidate = DirectPdfWriter.buildPdf(tighterPages)
                if (secondCandidate.size < candidate.size) {
                    candidate = secondCandidate
                    bestBytes = candidate
                }
            }

            val finalBytes = bestBytes ?: ByteArray(0)
            return CompressionResult(
                fileName = "${fileBaseName}_${targetKb}kb.pdf",
                mimeType = "application/pdf",
                bytes = finalBytes,
                originalBytes = originalTotal,
                width = A4_WIDTH_PT,
                height = A4_HEIGHT_PT,
                qualityUsed = bestQuality,
                exifStripped = true,
                reachedTarget = finalBytes.size <= targetBytes,
                pageCount = total
            )
        } finally {
            basePages.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    fun compressExistingPdfUnderKb(
        context: Context,
        pdfUri: Uri,
        targetKb: Int,
        fileBaseName: String = "LetsCompress_Compressed",
        onProgress: (CompressionProgress) -> Unit = {}
    ): CompressionResult {
        val targetBytes = SizingMath.kbToBytes(targetKb)
        val originalSize = ImageKbCompressor.queryUriSize(context, pdfUri)

        val descriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
            ?: error("Cannot open selected PDF")

        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val totalPages = renderer.pageCount
                require(totalPages > 0) { "Selected PDF has no pages" }

                val estimatedOverhead = 512 + totalPages * 260
                val totalImageBudget = (targetBytes - estimatedOverhead).coerceAtLeast(totalPages * 900)
                val perPageBudget = (totalImageBudget / totalPages).coerceAtLeast(750)

                // Pick initial render edge from per-page budget so large PDFs stay fast & sharp
                val initialMaxEdge = when {
                    perPageBudget >= 180 * 1024 -> 1500
                    perPageBudget >= 70 * 1024 -> 1200
                    perPageBudget >= 25 * 1024 -> 960
                    perPageBudget >= 10 * 1024 -> 720
                    else -> 520
                }

                var bestQuality = 60
                val firstPassPages = ArrayList<DirectPdfWriter.PageImage>(totalPages)

                for (i in 0 until totalPages) {
                    val remaining = totalPages - i
                    onProgress(
                        CompressionProgress(
                            completed = i,
                            total = totalPages,
                            stageTitle = "Converting page ${i + 1} of $totalPages",
                            buddyMessage = when {
                                i == 0 -> "Reading your PDF! Parsing page 1 of $totalPages..."
                                remaining <= 2 -> "Hang tight! Converting the last $remaining page(s)..."
                                else -> "Reading & shrinking page ${i + 1}... ($remaining pages left)"
                            },
                            isPdf = true
                        )
                    )

                    renderer.openPage(i).use { page ->
                        val pageW = page.width.coerceAtLeast(1)
                        val pageH = page.height.coerceAtLeast(1)
                        val scale = min(1.5f, initialMaxEdge.toFloat() / maxOf(pageW, pageH).toFloat())
                        val renderW = maxOf(1, (pageW * scale).toInt())
                        val renderH = maxOf(1, (pageH * scale).toInt())

                        val rendered = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                        rendered.eraseColor(Color.WHITE)
                        page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val encoded = try {
                            encodeBitmapForBudget(
                                src = rendered,
                                pageBudgetBytes = perPageBudget,
                                minQuality = 18,
                                minEdgePx = 220
                            )
                        } finally {
                            if (!rendered.isRecycled) rendered.recycle()
                        }

                        bestQuality = encoded.quality
                        firstPassPages.add(
                            DirectPdfWriter.PageImage(
                                jpegBytes = encoded.jpegBytes,
                                imageWidthPx = encoded.width,
                                imageHeightPx = encoded.height,
                                pageWidthPt = pageW,
                                pageHeightPt = pageH
                            )
                        )
                    }
                }

                onProgress(
                    CompressionProgress(
                        completed = totalPages,
                        total = totalPages,
                        stageTitle = "Building compressed PDF...",
                        buddyMessage = "Putting all $totalPages shrunk pages together!",
                        isPdf = true
                    )
                )

                var finalBytes = DirectPdfWriter.buildPdf(firstPassPages)

                // If still over target and target wasn't already below physical floor, do one tighter pass
                if (finalBytes.size > targetBytes && perPageBudget > 850) {
                    val ratio = (targetBytes - estimatedOverhead).toFloat() /
                        (finalBytes.size - estimatedOverhead).coerceAtLeast(1).toFloat()
                    val tighterBudget = ((perPageBudget * ratio) * 0.90f).toInt().coerceAtLeast(700)
                    val tighterEdge = if (tighterBudget < 6 * 1024) 360 else min(initialMaxEdge, 640)

                    val secondPassPages = ArrayList<DirectPdfWriter.PageImage>(totalPages)
                    for (i in 0 until totalPages) {
                        onProgress(
                            CompressionProgress(
                                completed = i,
                                total = totalPages,
                                stageTitle = "Extra shrink pass (${i + 1}/$totalPages)",
                                buddyMessage = "Squeezing a little harder on page ${i + 1}... (${totalPages - i} left)",
                                isPdf = true
                            )
                        )
                        renderer.openPage(i).use { page ->
                            val pageW = page.width.coerceAtLeast(1)
                            val pageH = page.height.coerceAtLeast(1)
                            val scale = min(1.2f, tighterEdge.toFloat() / maxOf(pageW, pageH).toFloat())
                            val renderW = maxOf(1, (pageW * scale).toInt())
                            val renderH = maxOf(1, (pageH * scale).toInt())

                            val rendered = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                            rendered.eraseColor(Color.WHITE)
                            page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val encoded = try {
                                encodeBitmapForBudget(
                                    src = rendered,
                                    pageBudgetBytes = tighterBudget,
                                    minQuality = 14,
                                    minEdgePx = 160
                                )
                            } finally {
                                if (!rendered.isRecycled) rendered.recycle()
                            }
                            bestQuality = encoded.quality
                            secondPassPages.add(
                                DirectPdfWriter.PageImage(
                                    jpegBytes = encoded.jpegBytes,
                                    imageWidthPx = encoded.width,
                                    imageHeightPx = encoded.height,
                                    pageWidthPt = pageW,
                                    pageHeightPt = pageH
                                )
                            )
                        }
                    }

                    val secondBytes = DirectPdfWriter.buildPdf(secondPassPages)
                    if (secondBytes.size < finalBytes.size) {
                        finalBytes = secondBytes
                    }
                }

                return CompressionResult(
                    fileName = "${fileBaseName}_${targetKb}kb.pdf",
                    mimeType = "application/pdf",
                    bytes = finalBytes,
                    originalBytes = originalSize,
                    width = A4_WIDTH_PT,
                    height = A4_HEIGHT_PT,
                    qualityUsed = bestQuality,
                    exifStripped = true,
                    reachedTarget = finalBytes.size <= targetBytes,
                    pageCount = totalPages
                )
            }
        }
    }

    private data class EncodedPage(
        val jpegBytes: ByteArray,
        val width: Int,
        val height: Int,
        val quality: Int
    )

    private fun encodeBitmapForBudget(
        src: Bitmap,
        pageBudgetBytes: Int,
        minQuality: Int = 20,
        minEdgePx: Int = 240
    ): EncodedPage {
        var working = src
        var ownsWorking = false
        try {
            var search = SizingMath.binarySearchQuality(
                targetBytes = pageBudgetBytes,
                minQuality = minQuality.coerceAtLeast(24),
                maxQuality = 88
            ) { quality ->
                encodeJpegBytes(working, quality)
            }

            var attempts = 0
            while (!search.hitTarget && attempts < 8 && maxOf(working.width, working.height) > minEdgePx) {
                val nextDims = SizingMath.scaleDimensions(working.width, working.height, 0.78f, minDimension = minEdgePx)
                if (nextDims.width == working.width && nextDims.height == working.height) break

                val scaled = Bitmap.createScaledBitmap(working, nextDims.width, nextDims.height, true)
                if (ownsWorking && working != scaled && !working.isRecycled) working.recycle()
                working = scaled
                ownsWorking = true

                search = SizingMath.binarySearchQuality(
                    targetBytes = pageBudgetBytes,
                    minQuality = minQuality,
                    maxQuality = 84
                ) { quality ->
                    encodeJpegBytes(working, quality)
                }
                attempts++
            }

            if (!search.hitTarget) {
                search = SizingMath.binarySearchQuality(
                    targetBytes = pageBudgetBytes,
                    minQuality = minQuality.coerceAtMost(14),
                    maxQuality = minQuality.coerceAtLeast(20)
                ) { quality ->
                    encodeJpegBytes(working, quality)
                }
            }

            return EncodedPage(
                jpegBytes = search.bytes,
                width = working.width,
                height = working.height,
                quality = search.quality
            )
        } finally {
            if (ownsWorking && working != src && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    private fun buildA4PageImage(jpegBytes: ByteArray, imgW: Int, imgH: Int): DirectPdfWriter.PageImage {
        val availW = A4_WIDTH_PT - A4_MARGIN_PT * 2f
        val availH = A4_HEIGHT_PT - A4_MARGIN_PT * 2f
        val fitScale = min(availW / imgW.coerceAtLeast(1), availH / imgH.coerceAtLeast(1))
        val drawW = imgW * fitScale
        val drawH = imgH * fitScale
        val left = (A4_WIDTH_PT - drawW) / 2f
        val bottom = (A4_HEIGHT_PT - drawH) / 2f
        return DirectPdfWriter.PageImage(
            jpegBytes = jpegBytes,
            imageWidthPx = imgW,
            imageHeightPx = imgH,
            pageWidthPt = A4_WIDTH_PT,
            pageHeightPt = A4_HEIGHT_PT,
            drawLeftPt = left,
            drawBottomPt = bottom,
            drawWidthPt = drawW,
            drawHeightPt = drawH
        )
    }

    private fun encodeJpegBytes(src: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        src.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(10, 95), baos)
        return baos.toByteArray()
    }
}
