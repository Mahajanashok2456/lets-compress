package com.formready.kb

import com.formready.kb.engine.DirectPdfWriter
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class DirectPdfWriterTest {

    @Test
    fun buildPdf_producesValidPdfHeaderXrefAndPages() {
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val pages = listOf(
            DirectPdfWriter.PageImage(
                jpegBytes = fakeJpeg,
                imageWidthPx = 400,
                imageHeightPx = 600,
                pageWidthPt = 595,
                pageHeightPt = 842
            ),
            DirectPdfWriter.PageImage(
                jpegBytes = fakeJpeg,
                imageWidthPx = 400,
                imageHeightPx = 600,
                pageWidthPt = 595,
                pageHeightPt = 842
            )
        )

        val pdfBytes = DirectPdfWriter.buildPdf(pages)
        val ascii = String(pdfBytes, StandardCharsets.US_ASCII)

        assertTrue(ascii.startsWith("%PDF-1.4\n"))
        assertTrue(ascii.contains("/Count 2"))
        assertTrue(ascii.contains("/Filter /DCTDecode"))
        assertTrue(ascii.contains("xref\n"))
        assertTrue(ascii.endsWith("%%EOF\n"))
        assertTrue(pdfBytes.size < 2048)
    }
}
