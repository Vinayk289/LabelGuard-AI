package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import com.example.domain.AllergenScreener
import com.example.model.BatchProductDraft
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import com.example.model.PackagingSlot
import com.example.model.ScanMode
import com.example.ui.components.AllergenWarningBanner
import com.example.ui.components.AllergenWatchlistSummaryCard
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.HowToScanOverlay
import com.example.ui.components.PackagingImageThumbnail
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateDim
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusFailBorder
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.ExtractionUiState

private sealed interface CameraLaunchTarget {
    val initialSlot: PackagingSlot
    data class SingleSlot(override val initialSlot: PackagingSlot) : CameraLaunchTarget
    data class BatchItemSlot(val productId: String, override val initialSlot: PackagingSlot) : CameraLaunchTarget
    data class BatchSequence(override val initialSlot: PackagingSlot = PackagingSlot.FRONT) : CameraLaunchTarget
}

private sealed interface GalleryLaunchTarget {
    data class SingleSlot(val slot: PackagingSlot) : GalleryLaunchTarget
    data class BatchItemSlot(val productId: String, val slot: PackagingSlot) : GalleryLaunchTarget
}

@Composable
fun ScannerScreen(
    selectedImages: Map<PackagingSlot, String>,
    extractionState: ExtractionUiState,
    isSavingReport: Boolean,
    onImageSelected: (PackagingSlot, String) -> Unit,
    onRemoveImage: (PackagingSlot) -> Unit,
    onScanAndAnalyse: () -> Unit,
    onLoadSampleDemo: () -> Unit,
    onUpdateExtractedData: ((ExtractedLabelData) -> ExtractedLabelData) -> Unit,
    onBackToPhotos: () -> Unit,
    onRunComplianceCheck: () -> Unit,
    showScanGuide: Boolean,
    onOpenScanGuide: () -> Unit,
    onDismissScanGuide: (Boolean) -> Unit,
    showOcrCoachMarks: Boolean,
    onMaybeAutoShowOcrCoachMarks: () -> Unit,
    onOpenOcrCoachMarks: () -> Unit,
    onDismissOcrCoachMarks: () -> Unit,
    scanMode: ScanMode,
    onSelectScanMode: (ScanMode) -> Unit,
    batchQueue: List<BatchProductDraft>,
    isBatchProcessing: Boolean,
    batchProgressText: String?,
    onSequenceImageCaptured: (PackagingSlot, String) -> Unit,
    onBulkGallerySelected: (List<String>) -> Unit,
    onAddEmptyBatchProduct: () -> Unit,
    onRenameBatchProduct: (String, String) -> Unit,
    onRemoveBatchProduct: (String) -> Unit,
    onSetBatchProductImage: (String, PackagingSlot, String) -> Unit,
    onRemoveBatchProductImage: (String, PackagingSlot) -> Unit,
    onProcessBatchQueue: () -> Unit,
    onClearBatchQueue: () -> Unit,
    onOpenBatchReport: (Long) -> Unit,
    userAllergens: List<String> = emptyList(),
    onOpenAllergenManager: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeCameraTarget by remember { mutableStateOf<CameraLaunchTarget?>(null) }
    var pendingCameraTargetForPerm by remember { mutableStateOf<CameraLaunchTarget?>(null) }
    var pendingGalleryTarget by remember { mutableStateOf<GalleryLaunchTarget?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingCameraTargetForPerm
        if (granted && target != null) {
            permissionMessage = null
            activeCameraTarget = target
        } else {
            permissionMessage = "Camera permission is required for the live CameraX scanner. You can grant permission when retrying, upload from Gallery, or try the Sample Biscuit Demo."
        }
        pendingCameraTargetForPerm = null
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingGalleryTarget
        if (uri != null && target != null) {
            when (target) {
                is GalleryLaunchTarget.SingleSlot -> onImageSelected(target.slot, uri.toString())
                is GalleryLaunchTarget.BatchItemSlot -> onSetBatchProductImage(target.productId, target.slot, uri.toString())
            }
            permissionMessage = null
        }
        pendingGalleryTarget = null
    }

    val bulkGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onBulkGallerySelected(uris.map { it.toString() })
            permissionMessage = null
        }
    }

    fun launchCamera(target: CameraLaunchTarget) {
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPerm) {
            permissionMessage = null
            activeCameraTarget = target
        } else {
            pendingCameraTargetForPerm = target
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery(target: GalleryLaunchTarget) {
        pendingGalleryTarget = target
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchBulkGallery() {
        bulkGalleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val liveCameraTarget = activeCameraTarget
    if (liveCameraTarget != null) {
        val isSequence = liveCameraTarget is CameraLaunchTarget.BatchSequence
        CameraXCaptureView(
            initialSlot = liveCameraTarget.initialSlot,
            sequenceMode = isSequence,
            sequenceCount = batchQueue.size,
            onImageCaptured = { capturedSlot, uriString ->
                when (liveCameraTarget) {
                    is CameraLaunchTarget.SingleSlot -> {
                        onImageSelected(capturedSlot, uriString)
                        activeCameraTarget = null
                    }
                    is CameraLaunchTarget.BatchItemSlot -> {
                        onSetBatchProductImage(liveCameraTarget.productId, capturedSlot, uriString)
                        activeCameraTarget = null
                    }
                    is CameraLaunchTarget.BatchSequence -> {
                        onSequenceImageCaptured(capturedSlot, uriString)
                    }
                }
            },
            onDoneSequence = { activeCameraTarget = null },
            onClose = { activeCameraTarget = null },
            showCoachMarks = showOcrCoachMarks,
            onMaybeAutoShowCoachMarks = onMaybeAutoShowOcrCoachMarks,
            onOpenCoachMarks = onOpenOcrCoachMarks,
            onDismissCoachMarks = onDismissOcrCoachMarks,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyDeep),
        contentAlignment = Alignment.TopCenter
    ) {
        when (extractionState) {
            is ExtractionUiState.Analyzing -> {
                AiProcessingScreen(
                    imageCount = selectedImages.size,
                    statusMessage = extractionState.statusMessage,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                )
            }

            is ExtractionUiState.Reviewing -> {
                EditableExtractionReviewScreen(
                    data = extractionState.data,
                    isSampleDemo = extractionState.isSampleDemo,
                    isSavingReport = isSavingReport,
                    userAllergens = userAllergens,
                    onOpenAllergenManager = onOpenAllergenManager,
                    onUpdateData = onUpdateExtractedData,
                    onBackToPhotos = onBackToPhotos,
                    onRunComplianceCheck = onRunComplianceCheck,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                )
            }

            else -> {
                val realImages = selectedImages.filterValues { !it.startsWith("sample://") }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Product Scanner",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "Use the live CameraX viewfinder or upload Front, Back, and Side packaging photos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onOpenScanGuide,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NavySurface)
                                        .border(1.dp, NavyBorder, RoundedCornerShape(12.dp))
                                        .testTag("scanner_how_to_scan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = "How to Scan Guide",
                                        tint = TealBright
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (scanMode == ScanMode.BATCH) {
                                            launchCamera(CameraLaunchTarget.BatchSequence(PackagingSlot.FRONT))
                                        } else {
                                            val nextEmptySlot = PackagingSlot.entries.firstOrNull { !realImages.containsKey(it) }
                                                ?: PackagingSlot.FRONT
                                            launchCamera(CameraLaunchTarget.SingleSlot(nextEmptySlot))
                                        }
                                    },
                                    modifier = Modifier.testTag("open_live_camerax_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealContainer,
                                        contentColor = TealBright
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Open Live CameraX",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (scanMode == ScanMode.BATCH) "Sequence" else "Live Cam",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    // Mode Switcher: Single Scan | Batch & Sequence
                    item(key = "scan_mode_switcher") {
                        ScanModeSwitcher(
                            selectedMode = scanMode,
                            batchCount = batchQueue.size,
                            enabled = !isBatchProcessing,
                            onSelectMode = onSelectScanMode
                        )
                    }

                    item(key = "scanner_allergen_watchlist") {
                        AllergenWatchlistSummaryCard(
                            userAllergens = userAllergens,
                            onManageClick = onOpenAllergenManager
                        )
                    }

                    // Permission or Extraction Error Banner
                    if (permissionMessage != null) {
                        item {
                            ErrorFallbackBanner(
                                message = permissionMessage!!,
                                showSampleFallback = true,
                                onSampleDemo = onLoadSampleDemo,
                                onDismiss = { permissionMessage = null }
                            )
                        }
                    }

                    if (scanMode == ScanMode.SINGLE) {
                        if (extractionState is ExtractionUiState.Error) {
                            item {
                                ErrorFallbackBanner(
                                    message = extractionState.message,
                                    showSampleFallback = true,
                                    onSampleDemo = onLoadSampleDemo,
                                    onRetry = if (realImages.isNotEmpty()) onScanAndAnalyse else null,
                                    onDismiss = null
                                )
                            }
                        }

                        // 3 Packaging Slots: Front, Back, Side
                        PackagingSlot.entries.forEach { slot ->
                            item(key = slot.name) {
                                PackagingSlotCard(
                                    slot = slot,
                                    imagePath = realImages[slot],
                                    onCaptureCamera = { launchCamera(CameraLaunchTarget.SingleSlot(slot)) },
                                    onPickGallery = { launchGallery(GalleryLaunchTarget.SingleSlot(slot)) },
                                    onRemove = { onRemoveImage(slot) }
                                )
                            }
                        }

                        // Primary Scan & Analyse CTA
                        item {
                            Button(
                                onClick = onScanAndAnalyse,
                                enabled = realImages.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("scan_and_analyse_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TealPrimary,
                                    contentColor = TealOnPrimary,
                                    disabledContainerColor = NavySurfaceElevated,
                                    disabledContentColor = SlateDim
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (realImages.isEmpty()) {
                                        "Add at least 1 image to Analyse"
                                    } else {
                                        "Scan & Analyse (${realImages.size} image${if (realImages.size > 1) "s" else ""})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Sample Biscuit Demonstration Card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = NavySurface,
                                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_sample_biscuit),
                                        contentDescription = "Sample Biscuit Product",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Sample Biscuit Demo Mode",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CrispWhite
                                        )
                                        Text(
                                            text = "Demonstrates PASS, FAIL, NEEDS REVIEW & additive alerts (INS 171, Potassium bromate) offline.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted
                                        )
                                        OutlinedButton(
                                            onClick = onLoadSampleDemo,
                                            modifier = Modifier.testTag("scanner_sample_demo_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, EmeraldAccent),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Science,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.action_try_sample_demo),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        batchScannerItems(
                            batchQueue = batchQueue,
                            isBatchProcessing = isBatchProcessing,
                            batchProgressText = batchProgressText,
                            onLaunchSequenceCamera = {
                                launchCamera(CameraLaunchTarget.BatchSequence(PackagingSlot.FRONT))
                            },
                            onLaunchBulkGallery = { launchBulkGallery() },
                            onAddEmptyProduct = onAddEmptyBatchProduct,
                            onRenameProduct = onRenameBatchProduct,
                            onRemoveProduct = onRemoveBatchProduct,
                            onCaptureProductSlot = { productId, slot ->
                                launchCamera(CameraLaunchTarget.BatchItemSlot(productId, slot))
                            },
                            onPickProductSlotGallery = { productId, slot ->
                                launchGallery(GalleryLaunchTarget.BatchItemSlot(productId, slot))
                            },
                            onRemoveProductSlotImage = onRemoveBatchProductImage,
                            onProcessAll = onProcessBatchQueue,
                            onClearQueue = onClearBatchQueue,
                            onOpenReport = onOpenBatchReport
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showScanGuide) {
            val realImages = selectedImages.filterValues { !it.startsWith("sample://") }
            HowToScanOverlay(
                showDontShowAgainOption = true,
                onDismiss = onDismissScanGuide,
                onStartLiveCamera = { dontShowAgain ->
                    onDismissScanGuide(dontShowAgain)
                    if (scanMode == ScanMode.BATCH) {
                        launchCamera(CameraLaunchTarget.BatchSequence(PackagingSlot.FRONT))
                    } else {
                        val nextEmptySlot = PackagingSlot.entries.firstOrNull { !realImages.containsKey(it) }
                            ?: PackagingSlot.FRONT
                        launchCamera(CameraLaunchTarget.SingleSlot(nextEmptySlot))
                    }
                }
            )
        }
    }
}

@Composable
private fun ScanModeSwitcher(
    selectedMode: ScanMode,
    batchCount: Int,
    enabled: Boolean,
    onSelectMode: (ScanMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScanMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val label = if (mode == ScanMode.BATCH && batchCount > 0) {
                    "${mode.label} ($batchCount)"
                } else {
                    mode.label
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { onSelectMode(mode) }
                        .testTag(
                            if (mode == ScanMode.SINGLE) "mode_single_tab" else "mode_batch_tab"
                        ),
                    color = if (isSelected) TealContainer else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) BorderStroke(1.dp, TealPrimary) else null
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TealBright else SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PackagingSlotCard(
    slot: PackagingSlot,
    imagePath: String?,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (imagePath != null) TealPrimary.copy(alpha = 0.6f) else NavyBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = slot.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                if (imagePath != null) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("remove_${slot.name.lowercase()}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove ${slot.label} image",
                            tint = StatusFail
                        )
                    }
                }
            }

            AnimatedVisibility(visible = imagePath != null) {
                if (imagePath != null) {
                    PackagingImageThumbnail(
                        imagePath = imagePath,
                        contentDescription = "${slot.label} preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCaptureCamera,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("camera_${slot.name.lowercase()}_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                ) {
                    Icon(
                        imageVector = if (imagePath != null) Icons.Filled.Refresh else Icons.Filled.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (imagePath != null) "Retake" else "Camera",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("gallery_${slot.name.lowercase()}_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (imagePath != null) "Replace" else "Gallery",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AiProcessingScreen(
    imageCount: Int,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scannerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val scanLineY by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLineY"
    )

    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(NavySurface)
                .border(1.dp, TealPrimary.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = TealPrimary.copy(alpha = 0.22f),
                    radius = (size.minDimension * 0.42f) * pulseScale,
                    style = Stroke(width = 4f)
                )
                val y = size.height * scanLineY
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, TealBright, EmeraldAccent, Color.Transparent)
                    ),
                    start = Offset(20f, y),
                    end = Offset(size.width - 20f, y),
                    strokeWidth = 6f
                )
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Extracting label text with OCR and Groq AI",
                tint = TealBright,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Analysing Packaging Labels",
            style = MaterialTheme.typography.headlineSmall,
            color = CrispWhite
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = statusMessage
                ?: "ML Kit OCR is reading text and Groq (openai/gpt-oss-20b) is structuring manufacturer, net quantity, MRP, dates, consumer care, and ingredients from $imageCount image(s)...",
            style = MaterialTheme.typography.bodyMedium,
            color = if (statusMessage?.contains("Retrying", ignoreCase = true) == true ||
                statusMessage?.contains("Switching", ignoreCase = true) == true
            ) {
                TealBright
            } else {
                SlateMuted
            }
        )
        Spacer(modifier = Modifier.height(20.dp))
        CircularProgressIndicator(
            color = TealBright,
            trackColor = NavySurfaceElevated
        )
    }
}

@Composable
private fun ErrorFallbackBanner(
    message: String,
    showSampleFallback: Boolean,
    onSampleDemo: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StatusFailBg,
        border = BorderStroke(1.dp, StatusFailBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Error",
                    tint = StatusFail,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispWhite,
                    modifier = Modifier.weight(1f)
                )
                if (onDismiss != null) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = SlateMuted)
                    }
                }
            }
            if (onRetry != null || showSampleFallback) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onRetry != null) {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scanner_retry_analysis_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealPrimary,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                    if (showSampleFallback) {
                        OutlinedButton(
                            onClick = onSampleDemo,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sample Demo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableExtractionReviewScreen(
    data: ExtractedLabelData,
    isSampleDemo: Boolean,
    isSavingReport: Boolean,
    userAllergens: List<String>,
    onOpenAllergenManager: () -> Unit,
    onUpdateData: ((ExtractedLabelData) -> ExtractedLabelData) -> Unit,
    onBackToPhotos: () -> Unit,
    onRunComplianceCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ingredientText = data.ingredientsList.normalizedValue()
    val allergenMatches = remember(ingredientText, userAllergens) {
        AllergenScreener.screen(ingredientText, userAllergens)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onBackToPhotos) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TealBright)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Photos", color = TealBright)
                }

                Surface(
                    color = if (isSampleDemo) TealContainer else NavySurfaceElevated,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = if (isSampleDemo) "SAMPLE BISCUIT DEMO" else "AI EXTRACTED FIELDS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Verify & Edit Extracted Fields",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispWhite
                )
                Text(
                    text = "Unreadable fields remain null/blank. Review or correct any field before running the Legal Metrology compliance engine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }

        if (allergenMatches.isNotEmpty()) {
            item(key = "review_allergen_warning") {
                AllergenWarningBanner(
                    matches = allergenMatches,
                    onManageAllergens = onOpenAllergenManager
                )
            }
        } else {
            item(key = "review_allergen_summary") {
                AllergenWatchlistSummaryCard(
                    userAllergens = userAllergens,
                    onManageClick = onOpenAllergenManager,
                    matchedAllergens = allergenMatches,
                    hasIngredientText = !ingredientText.isNullOrBlank()
                )
            }
        }

        item {
            EditableExtractedFieldCard(
                label = "1. Manufacturer Name",
                field = data.manufacturerName,
                placeholder = "null (Not found on label)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(manufacturerName = updateField(it.manufacturerName, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "2. Manufacturer Address",
                field = data.manufacturerAddress,
                placeholder = "null (Not found on label)",
                singleLine = false,
                onValueChange = { newVal ->
                    onUpdateData { it.copy(manufacturerAddress = updateField(it.manufacturerAddress, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "3. Generic Product Name",
                field = data.genericProductName,
                placeholder = "null (e.g., Butter Biscuits)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(genericProductName = updateField(it.genericProductName, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "4. Net Quantity",
                field = data.netQuantity,
                placeholder = "null (e.g., 150 g, 500 ml)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(netQuantity = updateField(it.netQuantity, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "5. Maximum Retail Price (MRP)",
                field = data.mrp,
                placeholder = "null (e.g., ₹30.00 Incl. of all taxes)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(mrp = updateField(it.mrp, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "6. Manufacturing / Packing Date",
                field = data.manufacturingOrPackingDate,
                placeholder = "null (e.g., PKD 10/2026)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(manufacturingOrPackingDate = updateField(it.manufacturingOrPackingDate, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "7. Best Before / Expiry Date",
                field = data.bestBeforeOrExpiryDate,
                placeholder = "null (e.g., Best before 6 months)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(bestBeforeOrExpiryDate = updateField(it.bestBeforeOrExpiryDate, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "8. Consumer Care Details",
                field = data.consumerCareDetails,
                placeholder = "null (Phone, email, or care address)",
                singleLine = false,
                onValueChange = { newVal ->
                    onUpdateData { it.copy(consumerCareDetails = updateField(it.consumerCareDetails, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "9. Country of Origin",
                field = data.countryOfOrigin,
                placeholder = "null (e.g., India)",
                onValueChange = { newVal ->
                    onUpdateData { it.copy(countryOfOrigin = updateField(it.countryOfOrigin, newVal)) }
                }
            )
        }
        item {
            EditableExtractedFieldCard(
                label = "10. Ingredients List",
                field = data.ingredientsList,
                placeholder = "null (Comma-separated ingredients & INS/E codes)",
                singleLine = false,
                onValueChange = { newVal ->
                    onUpdateData { it.copy(ingredientsList = updateField(it.ingredientsList, newVal)) }
                }
            )
        }

        // Imported product toggle
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Imported Food Product",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite
                        )
                        Text(
                            text = "Enforces mandatory Country of Origin FAIL rule if origin is missing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = data.isImportedProduct,
                        onCheckedChange = { checked ->
                            onUpdateData { it.copy(isImportedProduct = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TealOnPrimary,
                            checkedTrackColor = TealPrimary
                        )
                    )
                }
            }
        }

        item {
            Button(
                onClick = onRunComplianceCheck,
                enabled = !isSavingReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("run_compliance_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = TealOnPrimary
                )
            ) {
                if (isSavingReport) {
                    CircularProgressIndicator(
                        color = TealOnPrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_run_compliance),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EditableExtractedFieldCard(
    label: String,
    field: ExtractedField,
    placeholder: String,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = SoftWhite,
                    modifier = Modifier.weight(1f)
                )
                ConfidenceBadge(confidence = field.confidence)
            }

            OutlinedTextField(
                value = field.value.orEmpty(),
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 4,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateDim
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = NavyBorder,
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite,
                    cursorColor = TealBright,
                    focusedContainerColor = NavySurfaceElevated,
                    unfocusedContainerColor = NavyDeep
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
}

private fun updateField(existing: ExtractedField, newText: String): ExtractedField {
    val cleaned = newText.takeIf { it.isNotBlank() }
    return if (cleaned == null) {
        existing.copy(value = null, confidence = ConfidenceLevel.MISSING)
    } else {
        val nextConfidence = if (existing.confidence == ConfidenceLevel.MISSING) {
            ConfidenceLevel.HIGH
        } else {
            existing.confidence
        }
        existing.copy(value = newText, confidence = nextConfidence)
    }
}
