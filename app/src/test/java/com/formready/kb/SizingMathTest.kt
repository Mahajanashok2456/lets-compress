package com.formready.kb

import com.formready.kb.engine.SizingMath
import com.formready.kb.model.NormalizedRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SizingMathTest {

    @Test
    fun binarySearchQuality_picksHighestQualityUnderTarget() {
        val result = SizingMath.binarySearchQuality(
            targetBytes = 50_000,
            minQuality = 20,
            maxQuality = 95
        ) { q ->
            ByteArray(q * 1000)
        }

        assertTrue(result.hitTarget)
        assertEquals(50, result.quality)
        assertEquals(50_000, result.bytes.size)
    }

    @Test
    fun binarySearchQuality_reportsFalseWhenEvenMinExceedsTarget() {
        val result = SizingMath.binarySearchQuality(
            targetBytes = 10_000,
            minQuality = 20,
            maxQuality = 95
        ) { q ->
            ByteArray(q * 1000)
        }

        assertFalse(result.hitTarget)
        assertEquals(20, result.quality)
        assertEquals(20_000, result.bytes.size)
    }

    @Test
    fun computeAspectCrop_centersWideImageForPortraitPreset() {
        val crop = SizingMath.computeAspectCrop(
            srcWidth = 1000,
            srcHeight = 1000,
            targetAspectW = 3.5f,
            targetAspectH = 4.5f
        )

        assertEquals(1000, crop.height)
        assertEquals(778, crop.width)
        assertEquals(111, crop.left)
        assertEquals(0, crop.top)
    }

    @Test
    fun scaleDimensions_respectsMinimumFloor() {
        val dims = SizingMath.scaleDimensions(
            width = 120,
            height = 100,
            factor = 0.5f,
            minDimension = 96
        )
        assertEquals(96, dims.width)
        assertEquals(80, dims.height)
    }

    @Test
    fun enhanceSignaturePixel_turnsLightPaperWhiteAndInkDark() {
        val whitePaper = SizingMath.enhanceSignaturePixel(0xFFDCDCDC.toInt())
        val darkInk = SizingMath.enhanceSignaturePixel(0xFF222222.toInt())

        assertEquals(0xFFFFFFFF.toInt(), whitePaper)
        assertTrue((darkInk and 0xFF) < 30)
    }

    @Test
    fun sizeConversionAndFormatting_handleKbAndMb() {
        assertEquals(2048, SizingMath.toTargetKb(2, isMegabytes = true))
        assertEquals(150, SizingMath.toTargetKb(150, isMegabytes = false))
        assertEquals("500.0 KB", SizingMath.formatReadableSize(500 * 1024L))
        assertEquals("2.00 MB", SizingMath.formatReadableSize(2 * 1024 * 1024L))
        assertEquals(90, SizingMath.savedPercent(1000L, 100))
    }

    @Test
    fun normalizedCrop_mapsDraggedEdgesToPixelRegion() {
        val region = SizingMath.computeNormalizedCrop(
            srcWidth = 1000,
            srcHeight = 500,
            crop = NormalizedRect(0.1f, 0.2f, 0.9f, 0.8f)
        )
        assertEquals(100, region.left)
        assertEquals(100, region.top)
        assertEquals(800, region.width)
        assertEquals(300, region.height)
    }

    @Test
    fun aspectRatioToNormalizedCrop_createsCenteredNormalizedRect() {
        val rect = SizingMath.aspectRatioToNormalizedCrop(
            srcWidth = 1000,
            srcHeight = 1000,
            targetAspectW = 1f,
            targetAspectH = 2f
        )
        assertEquals(0.25f, rect.left, 0.002f)
        assertEquals(0.0f, rect.top, 0.002f)
        assertEquals(0.75f, rect.right, 0.002f)
        assertEquals(1.0f, rect.bottom, 0.002f)
    }
}
