package com.formready.kb.engine

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Minimal pure-Kotlin PDF 1.4 writer that embeds raw JPEG streams directly via /Filter /DCTDecode.
 * Unlike Android's PdfDocument canvas, this avoids re-encoding JPEG bitmaps through Skia,
 * giving predictable, dramatically smaller PDF file sizes.
 */
object DirectPdfWriter {

    data class PageImage(
        val jpegBytes: ByteArray,
        val imageWidthPx: Int,
        val imageHeightPx: Int,
        val pageWidthPt: Int,
        val pageHeightPt: Int,
        val drawLeftPt: Float = 0f,
        val drawBottomPt: Float = 0f,
        val drawWidthPt: Float = pageWidthPt.toFloat(),
        val drawHeightPt: Float = pageHeightPt.toFloat()
    )

    fun buildPdf(pages: List<PageImage>): ByteArray {
        require(pages.isNotEmpty()) { "PDF must have at least one page" }

        val out = ByteArrayOutputStream(pages.sumOf { it.jpegBytes.size + 400 })
        fun writeAscii(text: String) {
            out.write(text.toByteArray(StandardCharsets.US_ASCII))
        }

        // PDF Header + binary marker
        writeAscii("%PDF-1.4\n")
        out.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        val totalObjects = 2 + pages.size * 3
        val offsets = LongArray(totalObjects + 1)

        // 1: Catalog
        offsets[1] = out.size().toLong()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // 2: Pages root
        val kidsRefs = (0 until pages.size).joinToString(" ") { idx ->
            "${3 + idx * 3} 0 R"
        }
        offsets[2] = out.size().toLong()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kidsRefs ] /Count ${pages.size} >>\nendobj\n")

        // Page objects: for each page i -> pageObj = 3 + i*3, contentsObj = 4 + i*3, imageObj = 5 + i*3
        pages.forEachIndexed { idx, page ->
            val pageObjId = 3 + idx * 3
            val contentsObjId = pageObjId + 1
            val imageObjId = pageObjId + 2

            // Page object
            offsets[pageObjId] = out.size().toLong()
            writeAscii(
                "$pageObjId 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${page.pageWidthPt} ${page.pageHeightPt}] " +
                    "/Resources << /ProcSet [/PDF /ImageC] /XObject << /Im0 $imageObjId 0 R >> >> " +
                    "/Contents $contentsObjId 0 R >>\n" +
                    "endobj\n"
            )

            // Content stream: draw image in PDF bottom-left coordinate space
            val contentCmd = String.format(
                Locale.US,
                "q %.2f 0 0 %.2f %.2f %.2f cm /Im0 Do Q",
                page.drawWidthPt,
                page.drawHeightPt,
                page.drawLeftPt,
                page.drawBottomPt
            )
            offsets[contentsObjId] = out.size().toLong()
            writeAscii(
                "$contentsObjId 0 obj\n" +
                    "<< /Length ${contentCmd.length} >>\n" +
                    "stream\n$contentCmd\nendstream\n" +
                    "endobj\n"
            )

            // Image XObject with raw JPEG DCTDecode stream
            offsets[imageObjId] = out.size().toLong()
            writeAscii(
                "$imageObjId 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image /Width ${page.imageWidthPx} /Height ${page.imageHeightPx} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${page.jpegBytes.size} >>\n" +
                    "stream\n"
            )
            out.write(page.jpegBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        val xrefOffset = out.size().toLong()
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[objId]))
        }

        writeAscii(
            "trailer\n" +
                "<< /Size ${totalObjects + 1} /Root 1 0 R >>\n" +
                "startxref\n$xrefOffset\n%%EOF\n"
        )

        return out.toByteArray()
    }
}
