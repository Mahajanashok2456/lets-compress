package com.formready.kb

import com.formready.kb.model.CompressionProgress
import com.formready.kb.model.NormalizedRect
import com.formready.kb.model.SizeUnit
import com.formready.kb.model.UniversalPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormPresetTest {

    @Test
    fun universalQuickSizes_convertProperlyToKb() {
        assertTrue(UniversalPresets.photoQuickSizes.isNotEmpty())
        assertTrue(UniversalPresets.pdfQuickSizes.isNotEmpty())

        val oneMb = UniversalPresets.photoQuickSizes.first { it.unit == SizeUnit.MB && it.value == 1 }
        assertEquals(1024, oneMb.toKb())

        val fiftyKb = UniversalPresets.photoQuickSizes.first { it.unit == SizeUnit.KB && it.value == 50 }
        assertEquals(50, fiftyKb.toKb())
    }

    @Test
    fun quickSizesFor_separatesKbAndMbProperly() {
        val photoKb = UniversalPresets.quickSizesFor(isPhoto = true, unit = SizeUnit.KB)
        val photoMb = UniversalPresets.quickSizesFor(isPhoto = true, unit = SizeUnit.MB)
        val pdfKb = UniversalPresets.quickSizesFor(isPhoto = false, unit = SizeUnit.KB)
        val pdfMb = UniversalPresets.quickSizesFor(isPhoto = false, unit = SizeUnit.MB)

        assertTrue(photoKb.all { it.unit == SizeUnit.KB })
        assertTrue(photoMb.all { it.unit == SizeUnit.MB })
        assertTrue(pdfKb.all { it.unit == SizeUnit.KB })
        assertTrue(pdfMb.all { it.unit == SizeUnit.MB })
    }

    @Test
    fun aspectOptions_includesPredefinedAndCustom() {
        assertTrue(UniversalPresets.aspectOptions.any { !it.isCustom && it.width != null })
        assertTrue(UniversalPresets.aspectOptions.any { it.isCustom })
    }

    @Test
    fun compressionProgress_computesRemainingAndFraction() {
        val progress = CompressionProgress(
            completed = 3,
            total = 10,
            stageTitle = "Step",
            buddyMessage = "Working",
            isPdf = true
        )
        assertEquals(7, progress.remaining)
        assertEquals(0.3f, progress.fraction, 0.001f)
    }

    @Test
    fun normalizedRect_clampsAndOrdersCoordinates() {
        val rect = NormalizedRect(left = 1.2f, top = 0.8f, right = -0.3f, bottom = 0.2f).clamped()
        assertEquals(0.0f, rect.left, 0.0001f)
        assertEquals(0.2f, rect.top, 0.0001f)
        assertEquals(1.0f, rect.right, 0.0001f)
        assertEquals(0.8f, rect.bottom, 0.0001f)
    }
}
