package com.formready.kb.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formready.kb.BuildConfig
import com.formready.kb.R
import com.formready.kb.ads.AdBannerBar
import com.formready.kb.ads.AdManager
import com.formready.kb.engine.ImageKbCompressor
import com.formready.kb.engine.PdfKbProcessor
import com.formready.kb.engine.SizingMath
import com.formready.kb.model.AspectOption
import com.formready.kb.model.CompressionProgress
import com.formready.kb.model.CompressionResult
import com.formready.kb.model.NormalizedRect
import com.formready.kb.model.SizeQuickChip
import com.formready.kb.model.SizeUnit
import com.formready.kb.model.UniversalPresets
import com.formready.kb.monetization.BillingManager
import com.formready.kb.monetization.ProEntitlement
import com.formready.kb.storage.OutputExporter
import com.formready.kb.storage.SaveFolderStore
import com.formready.kb.storage.SavedFileEntry
import com.formready.kb.ui.components.AnimatedCoffeeBannerCard
import com.formready.kb.ui.components.AnimatedCoffeeCupBadge
import com.formready.kb.ui.components.AppIcons
import com.formready.kb.ui.components.BuyCoffeeBottomSheet
import com.formready.kb.ui.components.CompressionLoadingDialog
import com.formready.kb.ui.components.CropableImagePreview
import com.formready.kb.ui.components.Emoji3dCheckBadge
import com.formready.kb.ui.components.Emoji3dFolder
import com.formready.kb.ui.components.Emoji3dPdfDoc
import com.formready.kb.ui.components.Emoji3dPhoto
import com.formready.kb.ui.components.Emoji3dShield
import com.formready.kb.ui.components.RedactableImagePreview
import com.formready.kb.ui.theme.RetroPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class FlowStep(val number: Int, val label: String) {
    PICK(1, "Choose"),
    TUNE(2, "Size"),
    DONE(3, "Ready")
}

private enum class WorkMode {
    PHOTO,
    IMAGES_TO_PDF,
    SHRINK_PDF
}

private enum class PreviewEditMode {
    VIEW,
    CROP,
    HIDE_INFO
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormReadyApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(FlowStep.PICK) }
    var workMode by remember { mutableStateOf(WorkMode.PHOTO) }

    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }

    var sizeUnit by remember { mutableStateOf(SizeUnit.KB) }
    var sizeValueText by remember { mutableStateOf("50") }
    var sizeSliderValue by remember { mutableIntStateOf(50) }

    var cleanSignature by remember { mutableStateOf(false) }
    var showOriginalCompare by remember { mutableStateOf(false) }
    var aspectOption by remember { mutableStateOf(UniversalPresets.aspectOptions.first()) }
    var editMode by remember { mutableStateOf(PreviewEditMode.VIEW) }
    var cropByIndex by remember { mutableStateOf<Map<Int, NormalizedRect>>(emptyMap()) }
    var redactionsByIndex by remember { mutableStateOf<Map<Int, List<NormalizedRect>>>(emptyMap()) }

    var fullPreviewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var uncleanedFullBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var uncleanedPreviewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isPreviewLoading by remember { mutableStateOf(false) }
    var originalSingleBytes by remember { mutableLongStateOf(0L) }
    var originalTotalBytes by remember { mutableLongStateOf(0L) }
    var pdfPageCount by remember { mutableIntStateOf(0) }

    val compressionProgressFlow = remember { MutableStateFlow<CompressionProgress?>(null) }
    val compressionProgress by compressionProgressFlow.collectAsState()

    var exportedResults by remember { mutableStateOf<List<CompressionResult>>(emptyList()) }
    var showDownloadedDialog by remember { mutableStateOf(false) }

    var savedFolderLabel by remember { mutableStateOf(SaveFolderStore.getSavedFolderLabel(context)) }
    val coffeeCount by ProEntitlement.coffeeCountFlow.collectAsState()
    val hasSupportedCoffee by ProEntitlement.proUnlockedFlow.collectAsState()
    val coffeePrices by BillingManager.formattedPrices.collectAsState()
    val isPurchasing by BillingManager.isPurchasing.collectAsState()
    var showCoffeeSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showMyFilesSheet by remember { mutableStateOf(false) }
    var myFilesList by remember { mutableStateOf<List<SavedFileEntry>>(emptyList()) }

    val openSavedFilesLocation: () -> Unit = {
        val openedExternal = OutputExporter.openSavedFolder(context)
        if (!openedExternal) {
            myFilesList = OutputExporter.listSavedFiles(context)
            showMyFilesSheet = true
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            savedFolderLabel = SaveFolderStore.saveFolderUri(context, treeUri)
            Toast.makeText(context, "Auto-saving to $savedFolderLabel", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            workMode = WorkMode.PHOTO
            selectedImageUris = uris
            selectedPdfUri = null
            cropByIndex = emptyMap()
            redactionsByIndex = emptyMap()
            editMode = PreviewEditMode.VIEW
            aspectOption = UniversalPresets.aspectOptions.first()
            exportedResults = emptyList()
            showOriginalCompare = false
            sizeUnit = SizeUnit.KB
            sizeSliderValue = 50
            sizeValueText = "50"
            step = FlowStep.TUNE
        }
    }

    val pdfImagesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            workMode = WorkMode.IMAGES_TO_PDF
            selectedImageUris = uris
            selectedPdfUri = null
            cropByIndex = emptyMap()
            redactionsByIndex = emptyMap()
            editMode = PreviewEditMode.VIEW
            exportedResults = emptyList()
            sizeUnit = SizeUnit.KB
            sizeSliderValue = 200
            sizeValueText = "200"
            step = FlowStep.TUNE
        }
    }

    val existingPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            workMode = WorkMode.SHRINK_PDF
            selectedPdfUri = uri
            selectedImageUris = emptyList()
            cropByIndex = emptyMap()
            redactionsByIndex = emptyMap()
            editMode = PreviewEditMode.VIEW
            exportedResults = emptyList()
            sizeUnit = SizeUnit.KB
            sizeSliderValue = 200
            sizeValueText = "200"
            step = FlowStep.TUNE
        }
    }

    // Query original sizes & page count for any selected photos or PDF
    LaunchedEffect(workMode, selectedImageUris, selectedPdfUri) {
        when (workMode) {
            WorkMode.PHOTO, WorkMode.IMAGES_TO_PDF -> {
                if (selectedImageUris.isNotEmpty()) {
                    val sizes = withContext(Dispatchers.IO) {
                        selectedImageUris.map { ImageKbCompressor.queryUriSize(context, it) }
                    }
                    originalSingleBytes = sizes.firstOrNull() ?: 0L
                    originalTotalBytes = sizes.sum()
                    pdfPageCount = selectedImageUris.size
                } else {
                    originalSingleBytes = 0L
                    originalTotalBytes = 0L
                    pdfPageCount = 0
                }
            }
            WorkMode.SHRINK_PDF -> {
                val pdfUri = selectedPdfUri
                if (pdfUri != null) {
                    val (bytes, pages) = withContext(Dispatchers.IO) {
                        val b = ImageKbCompressor.queryUriSize(context, pdfUri)
                        val p = PdfKbProcessor.queryPdfPageCount(context, pdfUri)
                        b to p
                    }
                    originalTotalBytes = bytes
                    originalSingleBytes = bytes
                    pdfPageCount = pages
                } else {
                    originalTotalBytes = 0L
                    originalSingleBytes = 0L
                    pdfPageCount = 0
                }
            }
        }
    }

    // Step 1: Decode uncropped preview bitmaps for all selected photos
    LaunchedEffect(workMode, selectedImageUris, cleanSignature) {
        if (workMode == WorkMode.PHOTO && selectedImageUris.isNotEmpty()) {
            isPreviewLoading = true
            val previewMaxDim = if (selectedImageUris.size > 1) 1080 else 1800
            runCatching {
                withContext(Dispatchers.IO) {
                    val uncleanedList = ArrayList<Bitmap>(selectedImageUris.size)
                    val processedList = ArrayList<Bitmap>(selectedImageUris.size)
                    for (uri in selectedImageUris) {
                        val uncleaned = ImageKbCompressor.preparePreviewBitmap(
                            context = context,
                            uri = uri,
                            aspectWidth = null,
                            aspectHeight = null,
                            cleanSignature = false,
                            maxDimension = previewMaxDim
                        )
                        val processed = if (cleanSignature) {
                            ImageKbCompressor.preparePreviewBitmap(
                                context = context,
                                uri = uri,
                                aspectWidth = null,
                                aspectHeight = null,
                                cleanSignature = true,
                                maxDimension = previewMaxDim
                            )
                        } else {
                            uncleaned
                        }
                        uncleanedList.add(uncleaned)
                        processedList.add(processed)
                    }
                    uncleanedList to processedList
                }
            }.onSuccess { (uncleanedList, processedList) ->
                uncleanedFullBitmaps = uncleanedList
                fullPreviewBitmaps = processedList
                if (!cleanSignature) showOriginalCompare = false
            }.onFailure {
                Toast.makeText(context, "Could not preview photos", Toast.LENGTH_SHORT).show()
            }
            isPreviewLoading = false
        } else {
            fullPreviewBitmaps = emptyList()
            uncleanedFullBitmaps = emptyList()
            previewBitmaps = emptyList()
            uncleanedPreviewBitmaps = emptyList()
        }
    }

    // Step 2: Apply per-photo drag crop or preset aspect ratio in memory (no disk I/O during drag!)
    LaunchedEffect(
        fullPreviewBitmaps,
        uncleanedFullBitmaps,
        aspectOption,
        cropByIndex,
        editMode
    ) {
        if (fullPreviewBitmaps.isEmpty()) {
            previewBitmaps = emptyList()
            uncleanedPreviewBitmaps = emptyList()
            return@LaunchedEffect
        }
        if (editMode == PreviewEditMode.CROP) return@LaunchedEffect

        val (croppedCleaned, croppedUncleaned) = withContext(Dispatchers.Default) {
            val outCleaned = ArrayList<Bitmap>(fullPreviewBitmaps.size)
            val outUncleaned = ArrayList<Bitmap>(fullPreviewBitmaps.size)
            for (idx in fullPreviewBitmaps.indices) {
                val srcCleaned = fullPreviewBitmaps[idx]
                val srcUncleaned = uncleanedFullBitmaps.getOrElse(idx) { srcCleaned }
                val customRect = cropByIndex[idx]
                val region = when {
                    customRect != null -> SizingMath.computeNormalizedCrop(srcCleaned.width, srcCleaned.height, customRect)
                    aspectOption.width != null && aspectOption.height != null ->
                        SizingMath.computeAspectCrop(srcCleaned.width, srcCleaned.height, aspectOption.width!!, aspectOption.height!!)
                    else -> null
                }
                if (region != null) {
                    outCleaned.add(Bitmap.createBitmap(srcCleaned, region.left, region.top, region.width, region.height))
                    outUncleaned.add(Bitmap.createBitmap(srcUncleaned, region.left, region.top, region.width, region.height))
                } else {
                    outCleaned.add(srcCleaned)
                    outUncleaned.add(srcUncleaned)
                }
            }
            outCleaned to outUncleaned
        }
        previewBitmaps = croppedCleaned
        uncleanedPreviewBitmaps = croppedUncleaned
    }

    val itemCount = when (workMode) {
        WorkMode.PHOTO -> selectedImageUris.size
        WorkMode.IMAGES_TO_PDF -> selectedImageUris.size
        WorkMode.SHRINK_PDF -> if (selectedPdfUri != null) 1 else 0
    }

    Scaffold(
        containerColor = RetroPalette.Background,
        topBar = {
            RetroHeader(
                step = step,
                folderLabel = savedFolderLabel,
                coffeeCount = coffeeCount,
                onBack = {
                    step = when (step) {
                        FlowStep.DONE -> FlowStep.TUNE
                        FlowStep.TUNE -> FlowStep.PICK
                        FlowStep.PICK -> FlowStep.PICK
                    }
                },
                onOpenSavedFolder = openSavedFilesLocation,
                onOpenCoffee = { showCoffeeSheet = true }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .background(RetroPalette.SurfaceLowest)
                    .navigationBarsPadding()
            ) {
                AdBannerBar(
                    visible = !hasSupportedCoffee,
                    onRemoveAds = { showCoffeeSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(RetroPalette.Background)
                .padding(innerPadding)
        ) {
            RetroStepBar(
                currentStep = step,
                onStepTap = { clicked ->
                    if (clicked.number < step.number) {
                        step = clicked
                    }
                }
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(200)) +
                        slideInVertically(animationSpec = tween(200)) { it / 32 }) togetherWith
                        fadeOut(animationSpec = tween(120))
                },
                label = "step_transition",
                modifier = Modifier.weight(1f)
            ) { activeStep ->
                when (activeStep) {
                    FlowStep.PICK -> StepOnePickScreen(
                        savedFolderLabel = savedFolderLabel,
                        coffeeCount = coffeeCount,
                        onPickPhoto = { photoPicker.launch(arrayOf("image/*")) },
                        onPickImagesForPdf = { pdfImagesPicker.launch(arrayOf("image/*")) },
                        onPickExistingPdf = { existingPdfPicker.launch(arrayOf("application/pdf")) },
                        onChangeFolder = { folderPicker.launch(null) },
                        onOpenPrivacyDetails = { showPrivacyDialog = true },
                        onOpenCoffee = { showCoffeeSheet = true }
                    )

                    FlowStep.TUNE -> StepTwoCustomizeScreen(
                        workMode = workMode,
                        selectedImageCount = selectedImageUris.size,
                        originalTotalBytes = originalTotalBytes,
                        originalSingleBytes = originalSingleBytes,
                        pdfPageCount = pdfPageCount,
                        fullPreviewBitmaps = if (showOriginalCompare && cleanSignature) {
                            uncleanedFullBitmaps.ifEmpty { fullPreviewBitmaps }
                        } else {
                            fullPreviewBitmaps
                        },
                        previewBitmaps = if (showOriginalCompare && cleanSignature) {
                            uncleanedPreviewBitmaps.ifEmpty { previewBitmaps }
                        } else {
                            previewBitmaps
                        },
                        isPreviewLoading = isPreviewLoading,
                        showOriginalCompare = showOriginalCompare,
                        sizeUnit = sizeUnit,
                        sizeValueText = sizeValueText,
                        sizeSliderValue = sizeSliderValue,
                        cleanSignature = cleanSignature,
                        aspectOption = aspectOption,
                        editMode = editMode,
                        cropByIndex = cropByIndex,
                        redactionsByIndex = redactionsByIndex,
                        isProcessing = compressionProgress != null,
                        onUnitChange = { unit ->
                            sizeUnit = unit
                            val nextVal = if (unit == SizeUnit.MB) 1 else 100
                            sizeSliderValue = nextVal
                            sizeValueText = nextVal.toString()
                        },
                        onQuickChip = { chip ->
                            sizeUnit = chip.unit
                            sizeSliderValue = chip.value
                            sizeValueText = chip.value.toString()
                        },
                        onSliderChange = { v ->
                            sizeSliderValue = v
                            sizeValueText = v.toString()
                        },
                        onTextChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(4)
                            sizeValueText = clean
                            clean.toIntOrNull()?.let { parsed ->
                                val maxVal = if (sizeUnit == SizeUnit.MB) 20 else 2000
                                sizeSliderValue = parsed.coerceIn(1, maxVal)
                            }
                        },
                        onToggleCleanSignature = { enabled ->
                            cleanSignature = enabled
                            if (!enabled) showOriginalCompare = false
                        },
                        onToggleCompareOriginal = { showOriginalCompare = it },
                        onSelectAspect = { opt, activeIndex ->
                            aspectOption = opt
                            if (opt.isCustom) {
                                // Initialize drag crop box from current preset if this photo wasn't custom cropped yet
                                val srcBmp = fullPreviewBitmaps.getOrNull(activeIndex)
                                if (cropByIndex[activeIndex] == null) {
                                    val initialRect = if (srcBmp != null && aspectOption.width != null && aspectOption.height != null) {
                                        SizingMath.aspectRatioToNormalizedCrop(
                                            srcBmp.width,
                                            srcBmp.height,
                                            aspectOption.width!!,
                                            aspectOption.height!!
                                        )
                                    } else {
                                        NormalizedRect(0f, 0f, 1f, 1f)
                                    }
                                    cropByIndex = cropByIndex + (activeIndex to initialRect)
                                }
                                editMode = PreviewEditMode.CROP
                            } else {
                                val srcBmp = fullPreviewBitmaps.getOrNull(activeIndex)
                                if (opt.width != null && opt.height != null && srcBmp != null) {
                                    val presetRect = SizingMath.aspectRatioToNormalizedCrop(
                                        srcBmp.width,
                                        srcBmp.height,
                                        opt.width,
                                        opt.height
                                    )
                                    cropByIndex = cropByIndex + (activeIndex to presetRect)
                                } else {
                                    cropByIndex = cropByIndex - activeIndex
                                }
                            }
                        },
                        onEditModeChange = { nextMode, activeIndex ->
                            if (nextMode == PreviewEditMode.CROP && cropByIndex[activeIndex] == null) {
                                val srcBmp = fullPreviewBitmaps.getOrNull(activeIndex)
                                val initialRect = if (srcBmp != null && aspectOption.width != null && aspectOption.height != null) {
                                    SizingMath.aspectRatioToNormalizedCrop(
                                        srcBmp.width,
                                        srcBmp.height,
                                        aspectOption.width!!,
                                        aspectOption.height!!
                                    )
                                } else {
                                    NormalizedRect(0f, 0f, 1f, 1f)
                                }
                                cropByIndex = cropByIndex + (activeIndex to initialRect)
                            }
                            editMode = nextMode
                        },
                        onUpdateCrop = { idx, rect ->
                            cropByIndex = cropByIndex + (idx to rect)
                            // Clear old redactions on that photo if crop changes significantly? Keep as-is unless reset
                        },
                        onResetCrop = { idx ->
                            cropByIndex = cropByIndex - idx
                            if (aspectOption.isCustom) {
                                aspectOption = UniversalPresets.aspectOptions.first()
                            }
                        },
                        onAddRedaction = { idx, rect ->
                            val current = redactionsByIndex[idx].orEmpty()
                            redactionsByIndex = redactionsByIndex + (idx to (current + rect))
                        },
                        onUndoRedaction = { idx ->
                            val current = redactionsByIndex[idx].orEmpty()
                            if (current.isNotEmpty()) {
                                redactionsByIndex = redactionsByIndex + (idx to current.dropLast(1))
                            }
                        },
                        onCompress = {
                            val targetKb = SizingMath.toTargetKb(
                                value = sizeValueText.toIntOrNull() ?: sizeSliderValue,
                                isMegabytes = sizeUnit == SizeUnit.MB
                            )
                            scope.launch {
                                compressionProgressFlow.value = CompressionProgress(
                                    completed = 0,
                                    total = itemCount.coerceAtLeast(1),
                                    stageTitle = "Starting...",
                                    buddyMessage = "Warming up! Getting your files ready...",
                                    isPdf = workMode != WorkMode.PHOTO
                                )
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        when (workMode) {
                                            WorkMode.PHOTO -> {
                                                val total = selectedImageUris.size
                                                selectedImageUris.mapIndexed { idx, uri ->
                                                    val left = total - idx
                                                    compressionProgressFlow.value = CompressionProgress(
                                                        completed = idx,
                                                        total = total,
                                                        stageTitle = "Compressing photo ${idx + 1} of $total",
                                                        buddyMessage = "Shrinking photo ${idx + 1} of $total... ($left left to process)",
                                                        isPdf = false
                                                    )
                                                    val orig = ImageKbCompressor.queryUriSize(context, uri)
                                                    val bmp = ImageKbCompressor.preparePreviewBitmap(
                                                        context = context,
                                                        uri = uri,
                                                        aspectWidth = aspectOption.width,
                                                        aspectHeight = aspectOption.height,
                                                        cleanSignature = cleanSignature,
                                                        customCrop = cropByIndex[idx]
                                                    )
                                                    try {
                                                        val baseName = if (total == 1) {
                                                            "LetsCompress_Photo"
                                                        } else {
                                                            "LetsCompress_Photo_${idx + 1}"
                                                        }
                                                        val compressed = ImageKbCompressor.compressPreparedBitmap(
                                                            preparedBitmap = bmp,
                                                            targetKb = targetKb,
                                                            redactions = redactionsByIndex[idx].orEmpty(),
                                                            fileBaseName = baseName,
                                                            originalBytes = orig
                                                        )
                                                        OutputExporter.saveAndPrepareShare(context, compressed)
                                                    } finally {
                                                        if (!bmp.isRecycled) bmp.recycle()
                                                    }
                                                }
                                            }

                                            WorkMode.IMAGES_TO_PDF -> {
                                                val pdf = PdfKbProcessor.imagesToPdfUnderKb(
                                                    context = context,
                                                    imageUris = selectedImageUris,
                                                    targetKb = targetKb,
                                                    fileBaseName = "LetsCompress_PDF",
                                                    onProgress = { p -> compressionProgressFlow.value = p }
                                                )
                                                listOf(OutputExporter.saveAndPrepareShare(context, pdf))
                                            }

                                            WorkMode.SHRINK_PDF -> {
                                                val uri = selectedPdfUri ?: error("No PDF selected")
                                                val pdf = PdfKbProcessor.compressExistingPdfUnderKb(
                                                    context = context,
                                                    pdfUri = uri,
                                                    targetKb = targetKb,
                                                    fileBaseName = "LetsCompress_PDF",
                                                    onProgress = { p -> compressionProgressFlow.value = p }
                                                )
                                                listOf(OutputExporter.saveAndPrepareShare(context, pdf))
                                            }
                                        }
                                    }
                                }.onSuccess { results ->
                                    exportedResults = results
                                    step = FlowStep.DONE
                                    showDownloadedDialog = true
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Compression failed", Toast.LENGTH_SHORT).show()
                                }
                                compressionProgressFlow.value = null
                            }
                        }
                    )

                    FlowStep.DONE -> StepThreeReadyScreen(
                        results = exportedResults,
                        coffeeCount = coffeeCount,
                        onOpenFile = { res ->
                            val targetUri = res.shareUri ?: res.savedUri
                            if (targetUri != null) {
                                val opened = OutputExporter.openSavedFile(context, targetUri, res.mimeType)
                                if (!opened) {
                                    openSavedFilesLocation()
                                }
                            }
                        },
                        onOpenFolder = openSavedFilesLocation,
                        onShare = { res ->
                            res.shareUri?.let { uri ->
                                OutputExporter.launchShareSheet(context, uri, res.mimeType)
                            }
                        },
                        onOpenCoffee = { showCoffeeSheet = true },
                        onStartAnother = {
                            redactionsByIndex = emptyMap()
                            step = FlowStep.PICK
                        }
                    )
                }
            }
        }
    }

    // Playful loading dialog while compressing photos or PDFs
    compressionProgress?.let { progress ->
        CompressionLoadingDialog(progress = progress)
    }

    // Downloaded & Saved pop-up when compression completes
    if (showDownloadedDialog && exportedResults.isNotEmpty()) {
        val first = exportedResults.first()
        val totalFinal = exportedResults.sumOf { it.bytes.size.toLong() }
        val totalOrig = exportedResults.sumOf { it.originalBytes }
        val savedPct = SizingMath.savedPercent(totalOrig, totalFinal.toInt())
        val anyMissedTarget = exportedResults.any { !it.reachedTarget }
        val readableLocation = if (first.savedLocationLabel == "Downloads/LetsCompress") {
            "Internal Storage > Downloads > LetsCompress"
        } else {
            first.savedLocationLabel
        }

        AlertDialog(
            onDismissRequest = { showDownloadedDialog = false },
            containerColor = RetroPalette.SurfaceLowest,
            titleContentColor = RetroPalette.Ink,
            textContentColor = RetroPalette.InkSecondary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Emoji3dCheckBadge(size = 36.dp)
                    Text(
                        text = if (exportedResults.size > 1) {
                            "${exportedResults.size} files downloaded"
                        } else {
                            "Downloaded and saved"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = RetroPalette.Ink
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RetroPalette.Background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Final size",
                                style = MaterialTheme.typography.labelMedium,
                                color = RetroPalette.InkSecondary
                            )
                            Text(
                                text = "${SizingMath.formatReadableSize(totalFinal)} (-$savedPct% smaller)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = RetroPalette.Teal
                            )
                            Text(
                                text = if (exportedResults.size == 1) first.fileName else "${exportedResults.size} compressed files",
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroPalette.Ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RetroPalette.SurfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Emoji3dFolder(
                                size = 20.dp,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Stored in",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RetroPalette.InkSecondary
                                )
                                Text(
                                    text = readableLocation,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = RetroPalette.Ink
                                )
                            }
                        }
                    }

                    if (anyMissedTarget) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RetroPalette.ErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Saved at smallest readable size (${SizingMath.formatReadableSize(totalFinal)}). Multi-page PDFs or detailed photos require a minimum size to stay legible.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroPalette.Ink,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDownloadedDialog = false
                        openSavedFilesLocation()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RetroPalette.ActionOrange,
                        contentColor = RetroPalette.OnActionOrange
                    )
                ) {
                    Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Go to folder", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDownloadedDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RetroPalette.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RetroPalette.SurfaceLowest,
                        contentColor = RetroPalette.Ink
                    )
                ) {
                    Text("Stay here", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    // In-app fallback drawer if system file manager couldn't open folder directly
    if (showMyFilesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMyFilesSheet = false },
            containerColor = RetroPalette.SurfaceLowest,
            contentColor = RetroPalette.Ink,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My saved files",
                            style = MaterialTheme.typography.titleLarge,
                            color = RetroPalette.Ink
                        )
                        Text(
                            text = savedFolderLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = RetroPalette.InkSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showMyFilesSheet = false
                            folderPicker.launch(null)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RetroPalette.Outline)
                    ) {
                        Text("Change folder", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (myFilesList.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RetroPalette.Background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No compressed files found in $savedFolderLabel yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RetroPalette.InkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        myFilesList.take(25).forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RetroPalette.Background,
                                border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RetroPalette.Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = SizingMath.formatReadableSize(entry.sizeBytes),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = RetroPalette.InkSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            OutputExporter.openSavedFile(context, entry.uri, entry.mimeType)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RetroPalette.Ink,
                                            contentColor = RetroPalette.InverseInk
                                        )
                                    ) {
                                        Text("Open", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = RetroPalette.SurfaceLowest,
            titleContentColor = RetroPalette.Ink,
            textContentColor = RetroPalette.InkSecondary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Emoji3dShield(size = 28.dp)
                    Text(
                        text = "Your files stay private",
                        style = MaterialTheme.typography.titleLarge,
                        color = RetroPalette.Ink
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• Photo resizing, blackout boxes, and PDF compression run directly on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.Ink
                    )
                    Text(
                        text = "• Nothing is uploaded to any server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.Ink
                    )
                    Text(
                        text = "• Hidden details like GPS location, camera model, and date taken are automatically removed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.Ink
                    )
                    Text(
                        text = "• Your original photos and PDFs remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.Ink
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RetroPalette.Ink,
                        contentColor = RetroPalette.InverseInk
                    )
                ) {
                    Text("Got it", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (showCoffeeSheet) {
        BuyCoffeeBottomSheet(
            coffeeCount = coffeeCount,
            formattedPrices = coffeePrices,
            isPurchasing = isPurchasing,
            onDismiss = { showCoffeeSheet = false },
            onBuyCoffee = { productId ->
                val activity = context.findActivity()
                if (activity != null) {
                    BillingManager.launchCoffeePurchase(activity, productId)
                } else {
                    Toast.makeText(context, "Cannot launch Play Billing", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

private fun Modifier.tactilePress(interactionSource: MutableInteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun RetroHeader(
    step: FlowStep,
    folderLabel: String,
    coffeeCount: Int,
    onBack: () -> Unit,
    onOpenSavedFolder: () -> Unit,
    onOpenCoffee: () -> Unit
) {
    val folderDisplay = if (folderLabel == "Downloads/LetsCompress") "My Files" else folderLabel

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(RetroPalette.Background)
            .statusBarsPadding()
    ) {
        val isCompact = maxWidth < 400.dp
        val chipHorizPad = if (isCompact) 9.dp else 12.dp
        val compactFolderLabel = if (isCompact && folderDisplay.length > 7) "Files" else folderDisplay

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 14.dp else 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (step != FlowStep.PICK) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(99.dp),
                        color = RetroPalette.SurfaceLowest,
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.ArrowBack,
                                contentDescription = "Back",
                                tint = RetroPalette.Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = if (step == FlowStep.TUNE) "Configure size" else "All done",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isCompact) 16.sp else 18.sp
                        ),
                        color = RetroPalette.Ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "Let's Compress logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (isCompact) 32.dp else 36.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Text(
                        text = "Let's Compress",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isCompact) 16.sp else 18.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = RetroPalette.Ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenSavedFolder,
                    shape = RoundedCornerShape(99.dp),
                    color = RetroPalette.SurfaceLowest,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = chipHorizPad, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Emoji3dFolder(size = if (isCompact) 15.dp else 17.dp)
                        Text(
                            text = compactFolderLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = RetroPalette.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (isCompact) 58.dp else 84.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenCoffee,
                    shape = RoundedCornerShape(99.dp),
                    color = if (coffeeCount > 0) RetroPalette.TealContainer else RetroPalette.LogoGoldSoft,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = chipHorizPad, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AnimatedCoffeeCupBadge(size = if (isCompact) 16.dp else 18.dp)
                        Text(
                            text = if (coffeeCount > 0) "Thanks" else "Coffee",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RetroPalette.LogoGoldInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RetroStepBar(
    currentStep: FlowStep,
    onStepTap: (FlowStep) -> Unit
) {
    // Sleek minimal progress strip only shown once user enters Step 2 or Step 3
    if (currentStep == FlowStep.PICK) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RetroPalette.Background)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowStep.entries.forEach { item ->
            val filled = item.number <= currentStep.number
            val barColor by animateColorAsState(
                targetValue = if (filled) RetroPalette.ActionOrange else RetroPalette.SurfaceDim,
                animationSpec = tween(240),
                label = "progress_seg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(barColor)
                    .clickable(enabled = item.number < currentStep.number) { onStepTap(item) }
            )
        }
    }
}

@Composable
private fun StepOnePickScreen(
    savedFolderLabel: String,
    coffeeCount: Int,
    onPickPhoto: () -> Unit,
    onPickImagesForPdf: () -> Unit,
    onPickExistingPdf: () -> Unit,
    onChangeFolder: () -> Unit,
    onOpenPrivacyDetails: () -> Unit,
    onOpenCoffee: () -> Unit
) {
    val photoInteraction = remember { MutableInteractionSource() }
    val pdfImgInteraction = remember { MutableInteractionSource() }
    val pdfShrinkInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Modern Deep Forest Teal Gradient Hero Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RetroPalette.ActionOrange,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                RetroPalette.ActionOrange,
                                RetroPalette.ActionOrangeDeep
                            )
                        )
                    )
                    .padding(if (true) 18.dp else 20.dp)
            ) {
                val isCompactHero = maxWidth < 340.dp
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "UNLIMITED PHOTOS · OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RetroPalette.LogoGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "Compress photos",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Text(
                                text = "Shrink unlimited photos to exact KB or MB, drag-crop sides, and hide private info.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Emoji3dPhoto(size = if (isCompactHero) 64.dp else 76.dp)
                    }

                    Button(
                        onClick = onPickPhoto,
                        interactionSource = photoInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RetroPalette.LogoGold,
                            contentColor = RetroPalette.LogoGoldInk
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .tactilePress(photoInteraction)
                    ) {
                        Icon(
                            AppIcons.AddPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Select photos",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Modern 2-Up Bento Action Cards for PDF
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onPickImagesForPdf,
                interactionSource = pdfImgInteraction,
                shape = RoundedCornerShape(22.dp),
                color = RetroPalette.SurfaceLowest,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .tactilePress(pdfImgInteraction)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Emoji3dPdfDoc(size = 54.dp, isShrinkVariant = false)
                    Text(
                        text = "Images to PDF",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RetroPalette.Ink
                    )
                    Text(
                        text = "Merge photos into one A4 PDF",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = RetroPalette.ActionOrangeSoft
                    ) {
                        Text(
                            text = "Create PDF",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetroPalette.ActionOrange,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onPickExistingPdf,
                interactionSource = pdfShrinkInteraction,
                shape = RoundedCornerShape(22.dp),
                color = RetroPalette.SurfaceLowest,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .tactilePress(pdfShrinkInteraction)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Emoji3dPdfDoc(size = 54.dp, isShrinkVariant = true)
                    Text(
                        text = "Compress PDF",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RetroPalette.Ink
                    )
                    Text(
                        text = "Make heavy PDFs upload-ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = RetroPalette.LogoGoldSoft
                    ) {
                        Text(
                            text = "Pick PDF",
                            style = MaterialTheme.typography.labelMedium,
                            color = RetroPalette.LogoGoldInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 3. Clean Bento Storage & Privacy Cards
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RetroPalette.SurfaceLowest,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Emoji3dFolder(size = 34.dp)
                    Column {
                        Text(
                            text = "Save location",
                            style = MaterialTheme.typography.labelLarge,
                            color = RetroPalette.Ink
                        )
                        Text(
                            text = savedFolderLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = RetroPalette.InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onChangeFolder,
                    shape = RoundedCornerShape(99.dp),
                    color = RetroPalette.SurfaceLow
                ) {
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium,
                        color = RetroPalette.ActionOrange,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Surface(
            onClick = onOpenPrivacyDetails,
            shape = RoundedCornerShape(20.dp),
            color = RetroPalette.SurfaceLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Emoji3dShield(size = 34.dp)
                    Column {
                        Text(
                            text = "100% On-device privacy",
                            style = MaterialTheme.typography.labelLarge,
                            color = RetroPalette.Ink
                        )
                        Text(
                            text = "GPS & camera details stripped automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = RetroPalette.InkSecondary
                        )
                    }
                }
                Icon(
                    AppIcons.ChevronRight,
                    contentDescription = "Privacy details",
                    tint = RetroPalette.InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedCoffeeBannerCard(
            coffeeCount = coffeeCount,
            onClick = onOpenCoffee
        )
    }
}

@Composable
private fun RetroPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) RetroPalette.ActionOrange else RetroPalette.SurfaceLow,
        animationSpec = tween(180),
        label = "pill_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) RetroPalette.OnActionOrange else RetroPalette.Ink,
        animationSpec = tween(180),
        label = "pill_text"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = bg
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SegmentedUnitSwitch(
    selectedUnit: SizeUnit,
    onUnitChange: (SizeUnit) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(RetroPalette.SurfaceLow)
            .padding(3.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        SizeUnit.entries.forEach { unit ->
            val selected = selectedUnit == unit
            val bg by animateColorAsState(
                targetValue = if (selected) RetroPalette.ActionOrange else Color.Transparent,
                animationSpec = tween(180),
                label = "unit_bg"
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(bg)
                    .clickable { onUnitChange(unit) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = unit.label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) RetroPalette.OnActionOrange else RetroPalette.InkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTwoCustomizeScreen(
    workMode: WorkMode,
    selectedImageCount: Int,
    originalTotalBytes: Long,
    originalSingleBytes: Long,
    pdfPageCount: Int,
    fullPreviewBitmaps: List<Bitmap>,
    previewBitmaps: List<Bitmap>,
    isPreviewLoading: Boolean,
    showOriginalCompare: Boolean,
    sizeUnit: SizeUnit,
    sizeValueText: String,
    sizeSliderValue: Int,
    cleanSignature: Boolean,
    aspectOption: AspectOption,
    editMode: PreviewEditMode,
    cropByIndex: Map<Int, NormalizedRect>,
    redactionsByIndex: Map<Int, List<NormalizedRect>>,
    isProcessing: Boolean,
    onUnitChange: (SizeUnit) -> Unit,
    onQuickChip: (SizeQuickChip) -> Unit,
    onSliderChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onToggleCleanSignature: (Boolean) -> Unit,
    onToggleCompareOriginal: (Boolean) -> Unit,
    onSelectAspect: (AspectOption, Int) -> Unit,
    onEditModeChange: (PreviewEditMode, Int) -> Unit,
    onUpdateCrop: (Int, NormalizedRect) -> Unit,
    onResetCrop: (Int) -> Unit,
    onAddRedaction: (Int, NormalizedRect) -> Unit,
    onUndoRedaction: (Int) -> Unit,
    onCompress: () -> Unit
) {
    // Only show KB chips when KB is selected, and MB chips when MB is selected!
    val quickChips = UniversalPresets.quickSizesFor(
        isPhoto = workMode == WorkMode.PHOTO,
        unit = sizeUnit
    )
    val sliderMax = if (sizeUnit == SizeUnit.MB) 20f else 1000f
    val sliderMin = if (sizeUnit == SizeUnit.MB) 1f else 10f

    val targetKb = SizingMath.toTargetKb(
        value = sizeValueText.toIntOrNull() ?: sizeSliderValue,
        isMegabytes = sizeUnit == SizeUnit.MB
    )
    val targetBytes = SizingMath.kbToBytes(targetKb)
    val comparisonOriginalBytes = when {
        workMode == WorkMode.PHOTO && selectedImageCount > 1 ->
            (originalTotalBytes / selectedImageCount.coerceAtLeast(1)).coerceAtLeast(1L)
        else -> originalTotalBytes
    }
    val estShrinkPct = if (comparisonOriginalBytes > 0L && targetBytes < comparisonOriginalBytes) {
        SizingMath.savedPercent(comparisonOriginalBytes, targetBytes)
    } else {
        0
    }

    val pagerScope = rememberCoroutineScope()
    val totalPreviewPages = maxOf(previewBitmaps.size, fullPreviewBitmaps.size)
    val previewPagerState = rememberPagerState(pageCount = { totalPreviewPages.coerceAtLeast(1) })
    val activePreviewIndex = previewPagerState.currentPage.coerceIn(0, (totalPreviewPages - 1).coerceAtLeast(0))
    val activeRedactions = redactionsByIndex[activePreviewIndex].orEmpty()
    val activeCustomCrop = cropByIndex[activePreviewIndex]
    val maskMode = editMode == PreviewEditMode.HIDE_INFO
    val cropMode = editMode == PreviewEditMode.CROP

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = RetroPalette.InverseInk,
        checkedTrackColor = RetroPalette.Teal,
        checkedBorderColor = RetroPalette.Teal,
        uncheckedThumbColor = RetroPalette.InkSecondary,
        uncheckedTrackColor = RetroPalette.SurfaceLow,
        uncheckedBorderColor = RetroPalette.Outline
    )
    val compressInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Target Size Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = RetroPalette.SurfaceLowest,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target size",
                        style = MaterialTheme.typography.titleLarge,
                        color = RetroPalette.Ink
                    )
                    SegmentedUnitSwitch(
                        selectedUnit = sizeUnit,
                        onUnitChange = onUnitChange
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sizeValueText.ifBlank { sizeSliderValue.toString() },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 42.sp,
                            lineHeight = 46.sp,
                            letterSpacing = (-1.2).sp,
                            fontWeight = FontWeight.Bold,
                            color = RetroPalette.Ink
                        )
                        Text(
                            text = sizeUnit.label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = RetroPalette.ActionOrange,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    OutlinedTextField(
                        value = sizeValueText,
                        onValueChange = onTextChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RetroPalette.ActionOrange,
                            unfocusedBorderColor = RetroPalette.Outline,
                            focusedContainerColor = RetroPalette.Background,
                            unfocusedContainerColor = RetroPalette.Background,
                            focusedTextColor = RetroPalette.Ink,
                            unfocusedTextColor = RetroPalette.Ink,
                            cursorColor = RetroPalette.ActionOrange
                        ),
                        modifier = Modifier.width(92.dp)
                    )
                }

                if (originalTotalBytes > 0L) {
                    val fileLabel = when (workMode) {
                        WorkMode.PHOTO -> if (selectedImageCount > 1) {
                            "$selectedImageCount photos (avg ${SizingMath.formatReadableSize(comparisonOriginalBytes)})"
                        } else {
                            "Original ${SizingMath.formatReadableSize(originalSingleBytes)}"
                        }
                        WorkMode.IMAGES_TO_PDF -> "$selectedImageCount photos (${SizingMath.formatReadableSize(originalTotalBytes)})"
                        WorkMode.SHRINK_PDF -> {
                            val pages = if (pdfPageCount > 0) ", $pdfPageCount pages" else ""
                            "Original ${SizingMath.formatReadableSize(originalTotalBytes)}$pages"
                        }
                    }
                    val reduction = if (targetBytes >= comparisonOriginalBytes) {
                        "Already under target"
                    } else {
                        "~$estShrinkPct% smaller"
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = RetroPalette.ActionOrangeSoft
                    ) {
                        Text(
                            text = "$fileLabel  ·  $reduction",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = RetroPalette.ActionOrange,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickChips.forEach { chip ->
                        val isMatch = chip.unit == sizeUnit && chip.value.toString() == sizeValueText
                        RetroPill(
                            label = chip.label,
                            selected = isMatch,
                            onClick = { onQuickChip(chip) }
                        )
                    }
                }

                Slider(
                    value = sizeSliderValue.toFloat().coerceIn(sliderMin, sliderMax),
                    onValueChange = { onSliderChange(it.roundToInt()) },
                    valueRange = sliderMin..sliderMax,
                    colors = SliderDefaults.colors(
                        thumbColor = RetroPalette.ActionOrange,
                        activeTrackColor = RetroPalette.ActionOrange,
                        inactiveTrackColor = RetroPalette.OutlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (workMode == WorkMode.PHOTO) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RetroPalette.SurfaceLowest,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Photo studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = RetroPalette.Ink
                    )

                    // 1. Clean Paper Background toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Clean paper background",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RetroPalette.Ink
                                )
                                Text(
                                    text = if (cleanSignature) {
                                        "Enabled — check the live preview below"
                                    } else {
                                        "Turns grey paper bright white and sharpens text or signatures"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (cleanSignature) RetroPalette.Teal else RetroPalette.InkSecondary
                                )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = cleanSignature,
                            onCheckedChange = onToggleCleanSignature,
                            colors = switchColors
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = RetroPalette.OutlineVariant)

                    // 2. Predefined + Interactive Drag-to-Crop Shape
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Crop shape (preset or drag sides)",
                            style = MaterialTheme.typography.titleMedium,
                            color = RetroPalette.Ink
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UniversalPresets.aspectOptions.forEach { opt ->
                                val isSelected = if (opt.isCustom) {
                                    cropMode || (activeCustomCrop != null && aspectOption.id == "custom")
                                } else {
                                    !cropMode && aspectOption.id == opt.id && activeCustomCrop == null
                                }
                                RetroPill(
                                    label = opt.label,
                                    selected = isSelected,
                                    onClick = { onSelectAspect(opt, activePreviewIndex) }
                                )
                            }
                        }
                    }

                    // 3. Edit Mode Toggle (Hide Private Info) + Clear Step-by-Step Instructions
                    if (totalPreviewPages > 0) {
                        HorizontalDivider(thickness = 1.dp, color = RetroPalette.OutlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hide private info",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RetroPalette.Ink
                                )
                                Text(
                                    text = "Black out phone numbers, IDs, or faces on each photo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RetroPalette.InkSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeRedactions.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onUndoRedaction(activePreviewIndex) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, RetroPalette.Outline),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = RetroPalette.Background,
                                            contentColor = RetroPalette.Ink
                                        )
                                    ) {
                                        Text(
                                            text = "Undo (${activeRedactions.size})",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = maskMode,
                                    onCheckedChange = { checked ->
                                        onEditModeChange(
                                            if (checked) PreviewEditMode.HIDE_INFO else PreviewEditMode.VIEW,
                                            activePreviewIndex
                                        )
                                    },
                                    colors = switchColors
                                )
                            }
                        }

                        if (cropMode) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RetroPalette.TealContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Crop photo ${activePreviewIndex + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RetroPalette.Teal
                                    )
                                    Text(
                                        text = "Drag any orange side or corner handle on the image below to crop freely, or drag inside the box to move it.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RetroPalette.Ink
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResetCrop(activePreviewIndex) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, RetroPalette.Outline),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = RetroPalette.SurfaceLowest,
                                                contentColor = RetroPalette.Ink
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reset crop", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = { onEditModeChange(PreviewEditMode.VIEW, activePreviewIndex) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RetroPalette.ActionOrange,
                                                contentColor = RetroPalette.OnActionOrange
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Done cropping", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        } else if (maskMode) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RetroPalette.TealContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Hide info on photo ${activePreviewIndex + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RetroPalette.Teal
                                    )
                                    Text(
                                        text = if (activeRedactions.isEmpty()) {
                                            "Touch and drag across the preview image below to draw a black box. Turn off this switch when done to swipe photos."
                                        } else {
                                            "${activeRedactions.size} black box(es) added. Drag below to add more, tap Undo to remove, or turn off this switch when done."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RetroPalette.Ink
                                    )
                                }
                            }
                        }
                    }

                    // 4. Swipeable Live Preview & Per-Photo Editor at the bottom of the card
                    if (totalPreviewPages > 0) {
                        HorizontalDivider(thickness = 1.dp, color = RetroPalette.OutlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (totalPreviewPages > 1) {
                                            "Live preview · Photo ${activePreviewIndex + 1} of $totalPreviewPages"
                                        } else {
                                            "Live preview"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RetroPalette.Ink
                                    )
                                    Text(
                                        text = when {
                                            cropMode -> "Dragging sides crops this photo only"
                                            maskMode -> "Drawing black boxes on this photo"
                                            totalPreviewPages > 1 -> "Slide or tap Prev / Next to edit each photo"
                                            else -> "Tap Drag to Crop above to adjust sides freely"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RetroPalette.InkSecondary
                                    )
                                }
                                if (cleanSignature && !cropMode) {
                                    Surface(
                                        onClick = { onToggleCompareOriginal(!showOriginalCompare) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (showOriginalCompare) RetroPalette.SurfaceLow else RetroPalette.TealContainer
                                    ) {
                                        Text(
                                            text = if (showOriginalCompare) "Original · Tap cleaned" else "Cleaned · Tap original",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RetroPalette.Teal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            if (isPreviewLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp),
                                    color = RetroPalette.Teal,
                                    trackColor = RetroPalette.SurfaceLow
                                )
                            }

                            HorizontalPager(
                                state = previewPagerState,
                                userScrollEnabled = !maskMode && !cropMode,
                                pageSpacing = 10.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { pageIndex ->
                                if (cropMode) {
                                    val fullBmp = fullPreviewBitmaps.getOrNull(pageIndex)
                                    if (fullBmp != null) {
                                        CropableImagePreview(
                                            bitmap = fullBmp,
                                            crop = cropByIndex[pageIndex] ?: NormalizedRect(0f, 0f, 1f, 1f),
                                            onCropChange = { updated -> onUpdateCrop(pageIndex, updated) }
                                        )
                                    }
                                } else {
                                    val bmp = previewBitmaps.getOrNull(pageIndex)
                                        ?: fullPreviewBitmaps.getOrNull(pageIndex)
                                    if (bmp != null) {
                                        RedactableImagePreview(
                                            bitmap = bmp,
                                            redactions = redactionsByIndex[pageIndex].orEmpty(),
                                            maskModeEnabled = maskMode,
                                            onAddRedaction = { rect -> onAddRedaction(pageIndex, rect) }
                                        )
                                    }
                                }
                            }

                            if (totalPreviewPages > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (activePreviewIndex > 0) {
                                                pagerScope.launch {
                                                    previewPagerState.animateScrollToPage(activePreviewIndex - 1)
                                                }
                                            }
                                        },
                                        enabled = activePreviewIndex > 0,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Prev", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val maxDots = minOf(totalPreviewPages, 10)
                                        for (dotIdx in 0 until maxDots) {
                                            val isSelected = dotIdx == activePreviewIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(width = if (isSelected) 16.dp else 6.dp, height = 6.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(
                                                        if (isSelected) RetroPalette.ActionOrange else RetroPalette.Outline
                                                    )
                                                    .clickable {
                                                        pagerScope.launch {
                                                            previewPagerState.animateScrollToPage(dotIdx)
                                                        }
                                                    }
                                            )
                                        }
                                        if (totalPreviewPages > 10) {
                                            Text(
                                                text = "+${totalPreviewPages - 10}",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = RetroPalette.InkSecondary
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (activePreviewIndex < totalPreviewPages - 1) {
                                                pagerScope.launch {
                                                    previewPagerState.animateScrollToPage(activePreviewIndex + 1)
                                                }
                                            }
                                        },
                                        enabled = activePreviewIndex < totalPreviewPages - 1,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Next", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RetroPalette.SurfaceLowest,
                border = BorderStroke(1.dp, RetroPalette.OutlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (workMode == WorkMode.IMAGES_TO_PDF) {
                        "$selectedImageCount page(s) will be combined into one clean A4 PDF locally."
                    } else {
                        val pageStr = if (pdfPageCount > 0) " ($pdfPageCount pages)" else ""
                        "Your PDF$pageStr will be shrunk on your phone to fit under $sizeValueText ${sizeUnit.label}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RetroPalette.InkSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Button(
            onClick = onCompress,
            enabled = !isProcessing && !isPreviewLoading,
            interactionSource = compressInteraction,
            shape = RoundedCornerShape(99.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RetroPalette.ActionOrange,
                contentColor = RetroPalette.OnActionOrange,
                disabledContainerColor = RetroPalette.SurfaceDim,
                disabledContentColor = RetroPalette.InkSecondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .tactilePress(compressInteraction)
        ) {
            Text(
                text = "Compress under $sizeValueText ${sizeUnit.label}",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepThreeReadyScreen(
    results: List<CompressionResult>,
    coffeeCount: Int,
    onOpenFile: (CompressionResult) -> Unit,
    onOpenFolder: () -> Unit,
    onShare: (CompressionResult) -> Unit,
    onOpenCoffee: () -> Unit,
    onStartAnother: () -> Unit
) {
    val context = LocalContext.current
    val first = results.firstOrNull()
    val totalOrig = results.sumOf { it.originalBytes }
    val totalFinal = results.sumOf { it.bytes.size }
    val savedPct = SizingMath.savedPercent(totalOrig, totalFinal)
    val anyMissedTarget = results.any { !it.reachedTarget }
    var quickPreviewResult by remember { mutableStateOf<CompressionResult?>(null) }
    var quickPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(quickPreviewResult) {
        val target = quickPreviewResult
        if (target == null) {
            quickPreviewBitmap = null
        } else {
            quickPreviewBitmap = withContext(Dispatchers.IO) {
                loadResultPreviewBitmap(context, target, maxEdgePx = 1080)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RetroPalette.ActionOrange,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                RetroPalette.ActionOrange,
                                RetroPalette.ActionOrangeDeep
                            )
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Emoji3dCheckBadge(size = 42.dp)
                        Column {
                            Text(
                                text = if (results.size > 1) "${results.size} files saved" else "Saved",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Private details cleared · Stored on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                        }
                    }
                    Text(
                        text = "-$savedPct%",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = RetroPalette.LogoGold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${SizingMath.formatReadableSize(totalOrig)} → ${SizingMath.formatReadableSize(totalFinal.toLong())}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                    if (first != null) {
                        Text(
                            text = first.savedLocationLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = RetroPalette.LogoGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (anyMissedTarget && first != null) {
                    Text(
                        text = "Saved at smallest readable size (${SizingMath.formatReadableSize(totalFinal.toLong())}) so ${first.pageCount} page(s) remain legible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroPalette.LogoGold
                    )
                }

                if (first != null) {
                    Button(
                        onClick = onOpenFolder,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RetroPalette.LogoGold,
                            contentColor = RetroPalette.LogoGoldInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Emoji3dFolder(size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open saved folder", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = RetroPalette.SurfaceLowest,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                results.forEachIndexed { idx, res ->
                    val thumbBitmap by androidx.compose.runtime.produceState<Bitmap?>(initialValue = null, res) {
                        value = withContext(Dispatchers.IO) {
                            loadResultPreviewBitmap(context, res, maxEdgePx = 220)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(RetroPalette.Background)
                                .border(1.dp, RetroPalette.OutlineVariant, RoundedCornerShape(8.dp))
                                .clickable { quickPreviewResult = res },
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = thumbBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Preview of ${res.fileName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    if (res.mimeType == "application/pdf") AppIcons.Pdf else AppIcons.Photo,
                                    contentDescription = null,
                                    tint = RetroPalette.InkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (res.mimeType == "application/pdf") {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(RetroPalette.Ink)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "PDF",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RetroPalette.InverseInk
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = res.fileName,
                                style = MaterialTheme.typography.labelLarge,
                                color = RetroPalette.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val detail = if (res.mimeType == "application/pdf") {
                                "${SizingMath.formatReadableSize(res.bytes.size.toLong())} · ${res.pageCount}p"
                            } else {
                                "${SizingMath.formatReadableSize(res.bytes.size.toLong())} · ${res.width}×${res.height}"
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = RetroPalette.InkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = "Direct open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RetroPalette.ActionOrange,
                                    modifier = Modifier.clickable { onOpenFile(res) }
                                )
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RetroPalette.Ink,
                                    modifier = Modifier.clickable { onShare(res) }
                                )
                                Text(
                                    text = "Zoom",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RetroPalette.InkSecondary,
                                    modifier = Modifier.clickable { quickPreviewResult = res }
                                )
                            }
                        }
                    }

                    if (idx < results.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = RetroPalette.OutlineVariant,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }

        val activePreviewRes = quickPreviewResult
        if (activePreviewRes != null) {
            AlertDialog(
                onDismissRequest = { quickPreviewResult = null },
                containerColor = RetroPalette.SurfaceLowest,
                shape = RoundedCornerShape(18.dp),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = activePreviewRes.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RetroPalette.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activePreviewRes.mimeType == "application/pdf") {
                                "Compressed PDF (Page 1) · ${SizingMath.formatReadableSize(activePreviewRes.bytes.size.toLong())}"
                            } else {
                                "Compressed photo · ${SizingMath.formatReadableSize(activePreviewRes.bytes.size.toLong())} · ${activePreviewRes.width}×${activePreviewRes.height}"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = RetroPalette.Teal
                        )
                    }
                },
                text = {
                    val fullBmp = quickPreviewBitmap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RetroPalette.Background),
                        contentAlignment = Alignment.Center
                    ) {
                        if (fullBmp != null) {
                            Image(
                                bitmap = fullBmp.asImageBitmap(),
                                contentDescription = "Compressed preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                color = RetroPalette.Teal
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            quickPreviewResult = null
                            onOpenFile(activePreviewRes)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RetroPalette.ActionOrange,
                            contentColor = RetroPalette.OnActionOrange
                        )
                    ) {
                        Text("Direct open", style = MaterialTheme.typography.labelMedium)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { quickPreviewResult = null },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RetroPalette.Outline)
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }

        AnimatedCoffeeBannerCard(
            coffeeCount = coffeeCount,
            onClick = onOpenCoffee
        )

        OutlinedButton(
            onClick = onStartAnother,
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, RetroPalette.Outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = RetroPalette.SurfaceLowest,
                contentColor = RetroPalette.Ink
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Compress another file", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun loadResultPreviewBitmap(
    context: Context,
    result: CompressionResult,
    maxEdgePx: Int
): Bitmap? {
    return runCatching {
        if (result.mimeType == "application/pdf") {
            val uri = result.shareUri ?: result.savedUri ?: return null
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val scale = maxEdgePx.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1).toFloat()
                        val w = maxOf(1, (page.width * scale).toInt())
                        val h = maxOf(1, (page.height * scale).toInt())
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(result.bytes, 0, result.bytes.size, bounds)
            val sample = SizingMath.calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(result.bytes, 0, result.bytes.size, opts)
        }
    }.getOrNull()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
