package com.formready.kb.model

enum class SizeUnit(val label: String) {
    KB("KB"),
    MB("MB")
}

data class SizeQuickChip(
    val value: Int,
    val unit: SizeUnit
) {
    val label: String get() = "$value ${unit.label}"
    fun toKb(): Int = if (unit == SizeUnit.MB) value * 1024 else value
}

data class AspectOption(
    val id: String,
    val label: String,
    val width: Float?,
    val height: Float?,
    val isCustom: Boolean = false
)

object UniversalPresets {
    val photoKbQuickSizes = listOf(
        SizeQuickChip(20, SizeUnit.KB),
        SizeQuickChip(50, SizeUnit.KB),
        SizeQuickChip(100, SizeUnit.KB),
        SizeQuickChip(200, SizeUnit.KB),
        SizeQuickChip(500, SizeUnit.KB),
        SizeQuickChip(800, SizeUnit.KB)
    )

    val photoMbQuickSizes = listOf(
        SizeQuickChip(1, SizeUnit.MB),
        SizeQuickChip(2, SizeUnit.MB),
        SizeQuickChip(3, SizeUnit.MB),
        SizeQuickChip(5, SizeUnit.MB),
        SizeQuickChip(10, SizeUnit.MB)
    )

    val pdfKbQuickSizes = listOf(
        SizeQuickChip(100, SizeUnit.KB),
        SizeQuickChip(200, SizeUnit.KB),
        SizeQuickChip(500, SizeUnit.KB),
        SizeQuickChip(800, SizeUnit.KB)
    )

    val pdfMbQuickSizes = listOf(
        SizeQuickChip(1, SizeUnit.MB),
        SizeQuickChip(2, SizeUnit.MB),
        SizeQuickChip(5, SizeUnit.MB),
        SizeQuickChip(10, SizeUnit.MB),
        SizeQuickChip(20, SizeUnit.MB)
    )

    val photoQuickSizes = photoKbQuickSizes + photoMbQuickSizes
    val pdfQuickSizes = pdfKbQuickSizes + pdfMbQuickSizes

    fun quickSizesFor(isPhoto: Boolean, unit: SizeUnit): List<SizeQuickChip> = when {
        isPhoto && unit == SizeUnit.KB -> photoKbQuickSizes
        isPhoto && unit == SizeUnit.MB -> photoMbQuickSizes
        !isPhoto && unit == SizeUnit.KB -> pdfKbQuickSizes
        else -> pdfMbQuickSizes
    }

    val aspectOptions = listOf(
        AspectOption("original", "Original", null, null),
        AspectOption("portrait", "Passport (3.5:4.5)", 3.5f, 4.5f),
        AspectOption("square", "Square (1:1)", 1f, 1f),
        AspectOption("standard", "4:3 Photo", 4f, 3f),
        AspectOption("screen", "16:9 Wide", 16f, 9f),
        AspectOption("wide", "2:1 Banner", 2f, 1f),
        AspectOption("custom", "Drag to Crop", null, null, isCustom = true)
    )
}
