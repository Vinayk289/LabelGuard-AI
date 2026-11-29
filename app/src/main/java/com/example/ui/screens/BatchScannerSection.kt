package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BatchItemStatus
import com.example.model.BatchProductDraft
import com.example.model.CheckStatus
import com.example.model.PackagingSlot
import com.example.ui.components.ComplianceStatusBadge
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
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusReview
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary

fun LazyListScope.batchScannerItems(
    batchQueue: List<BatchProductDraft>,
    isBatchProcessing: Boolean,
    batchProgressText: String?,
    onLaunchSequenceCamera: () -> Unit,
    onLaunchBulkGallery: () -> Unit,
    onAddEmptyProduct: () -> Unit,
    onRenameProduct: (String, String) -> Unit,
    onRemoveProduct: (String) -> Unit,
    onCaptureProductSlot: (String, PackagingSlot) -> Unit,
    onPickProductSlotGallery: (String, PackagingSlot) -> Unit,
    onRemoveProductSlotImage: (String, PackagingSlot) -> Unit,
    onProcessAll: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenReport: (Long) -> Unit
) {
    val readyToProcessCount = batchQueue.count { draft ->
        draft.images.values.any { !it.startsWith("sample://") } &&
            (draft.status is BatchItemStatus.Queued || draft.status is BatchItemStatus.Failed)
    }
    val completedItems = batchQueue.mapNotNull { it.status as? BatchItemStatus.Completed }
    val failedCount = batchQueue.count { it.status is BatchItemStatus.Failed }

    item(key = "batch_launchpad") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Batch & Sequence Queue",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Snap multiple product labels consecutively or pick up to 10 photos at once, then analyse the entire session in one pass.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onLaunchSequenceCamera,
                        enabled = !isBatchProcessing,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("batch_sequence_camera_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealPrimary,
                            contentColor = TealOnPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sequence Cam",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onLaunchBulkGallery,
                        enabled = !isBatchProcessing,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("batch_bulk_upload_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TealBright.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BurstMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bulk Upload",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onAddEmptyProduct,
                    enabled = !isBatchProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("batch_add_empty_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Multi-Angle Product (Front + Back + Side)",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    if (isBatchProcessing) {
        item(key = "batch_processing_banner") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = TealContainer,
                border = BorderStroke(1.dp, TealBright)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = TealBright,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = batchProgressText ?: "Running ML Kit OCR & Groq extraction on queued labels...",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = EmeraldAccent,
                        trackColor = NavyDeep
                    )
                }
            }
        }
    }

    if (batchQueue.isNotEmpty()) {
        item(key = "batch_session_summary") {
            val passedProducts = completedItems.count { it.overallStatus == CheckStatus.PASS }
            val reviewOrFail = completedItems.count { it.overallStatus != CheckStatus.PASS }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NavySurfaceElevated,
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BatchMetricPill(label = "Queued", value = batchQueue.size.toString(), accent = TealBright)
                    BatchMetricPill(label = "Done", value = completedItems.size.toString(), accent = EmeraldAccent)
                    BatchMetricPill(label = "Passed", value = passedProducts.toString(), accent = StatusPass)
                    BatchMetricPill(
                        label = "Flagged",
                        value = (reviewOrFail + failedCount).toString(),
                        accent = if (failedCount > 0) StatusFail else StatusReview
                    )
                }
            }
        }
    }

    if (batchQueue.isEmpty()) {
        item(key = "batch_empty_state") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NavySurface,
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BurstMode,
                        contentDescription = null,
                        tint = TealBright,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No Products in Batch Queue",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Use Sequence Cam to snap products back-to-back, or tap Bulk Upload to import multiple packaging photos from your gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        }
    } else {
        items(batchQueue, key = { it.id }) { draft ->
            BatchProductCard(
                draft = draft,
                isBatchProcessing = isBatchProcessing,
                onRename = { newName -> onRenameProduct(draft.id, newName) },
                onRemoveProduct = { onRemoveProduct(draft.id) },
                onCaptureSlot = { slot -> onCaptureProductSlot(draft.id, slot) },
                onPickSlotGallery = { slot -> onPickProductSlotGallery(draft.id, slot) },
                onRemoveSlotImage = { slot -> onRemoveProductSlotImage(draft.id, slot) },
                onOpenReport = onOpenReport
            )
        }

        item(key = "batch_bottom_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val ctaLabel = when {
                    isBatchProcessing -> "Processing Batch..."
                    readyToProcessCount > 0 && failedCount == readyToProcessCount ->
                        "Retry Failed ($failedCount)"
                    readyToProcessCount > 0 ->
                        "Process All ($readyToProcessCount product${if (readyToProcessCount > 1) "s" else ""})"
                    else -> "All Queued Products Processed"
                }

                Button(
                    onClick = onProcessAll,
                    enabled = readyToProcessCount > 0 && !isBatchProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("batch_process_all_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onClearQueue,
                    enabled = !isBatchProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("batch_clear_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateMuted)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Batch Queue", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun BatchMetricPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted
        )
    }
}

@Composable
private fun BatchProductCard(
    draft: BatchProductDraft,
    isBatchProcessing: Boolean,
    onRename: (String) -> Unit,
    onRemoveProduct: () -> Unit,
    onCaptureSlot: (PackagingSlot) -> Unit,
    onPickSlotGallery: (PackagingSlot) -> Unit,
    onRemoveSlotImage: (PackagingSlot) -> Unit,
    onOpenReport: (Long) -> Unit
) {
    var slotPickerTarget by remember { mutableStateOf<PackagingSlot?>(null) }
    val canModify = !isBatchProcessing && draft.status !is BatchItemStatus.Processing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_item_card_${draft.id}"),
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        border = BorderStroke(
            1.dp,
            when (draft.status) {
                is BatchItemStatus.Processing -> TealBright
                is BatchItemStatus.Completed -> EmeraldAccent.copy(alpha = 0.55f)
                is BatchItemStatus.Failed -> StatusFailBorder
                BatchItemStatus.Queued -> NavyBorder
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft.label,
                    onValueChange = onRename,
                    enabled = canModify,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.titleSmall,
                    placeholder = {
                        Text("Product label", color = SlateDim, style = MaterialTheme.typography.bodySmall)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = NavyBorder,
                        disabledBorderColor = NavyBorder,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        disabledTextColor = CrispWhite,
                        focusedContainerColor = NavyDeep,
                        unfocusedContainerColor = NavyDeep,
                        disabledContainerColor = NavyDeep
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                BatchStatusPill(status = draft.status)

                IconButton(
                    onClick = onRemoveProduct,
                    enabled = draft.status !is BatchItemStatus.Processing && !isBatchProcessing,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("batch_remove_item_${draft.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove ${draft.label} from queue",
                        tint = if (canModify) SlateMuted else SlateDim
                    )
                }
            }

            // Front / Back / Side slot strip for this queued product
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PackagingSlot.entries.forEach { slot ->
                    val imagePath = draft.images[slot]
                    BatchSlotTile(
                        slot = slot,
                        imagePath = imagePath,
                        enabled = canModify,
                        onSelectSource = { slotPickerTarget = slot },
                        onRemoveImage = { onRemoveSlotImage(slot) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (val status = draft.status) {
                is BatchItemStatus.Completed -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = status.productName,
                                style = MaterialTheme.typography.titleSmall,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${status.passedCount} Pass • ${status.reviewCount} Review • ${status.failedCount} Fail • ${status.alertCount} Additive alert(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                            if (status.matchedAllergens.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusFailBg,
                                    border = BorderStroke(1.dp, StatusFailBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = "Allergen warning",
                                            tint = StatusFail,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Allergen Match: ${status.matchedAllergens.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusFail
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { onOpenReport(status.reportId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("batch_view_report_${draft.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TealPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                            ) {
                                Text("View Compliance Report", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                is BatchItemStatus.Failed -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StatusFailBg,
                        border = BorderStroke(1.dp, StatusFailBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Error",
                                tint = StatusFail,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = status.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispWhite
                            )
                        }
                    }
                }

                BatchItemStatus.Queued -> {
                    if (draft.images.isEmpty()) {
                        Text(
                            text = "Tap Front, Back, or Side above to attach at least one packaging photo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusReview
                        )
                    }
                }

                BatchItemStatus.Processing -> {
                    Text(
                        text = "Extracting label text & evaluating Legal Metrology rules...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TealBright
                    )
                }
            }
        }
    }

    val chosenSlot = slotPickerTarget
    if (chosenSlot != null) {
        AlertDialog(
            onDismissRequest = { slotPickerTarget = null },
            containerColor = NavySurface,
            titleContentColor = CrispWhite,
            textContentColor = SoftWhite,
            title = {
                Text(
                    text = "${chosenSlot.label} — ${draft.label}",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "Choose how to attach the ${chosenSlot.label.lowercase()} image (${chosenSlot.hint}).",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        slotPickerTarget = null
                        onCaptureSlot(chosenSlot)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealPrimary,
                        contentColor = TealOnPrimary
                    )
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Camera")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { slotPickerTarget = null }) {
                        Text("Cancel", color = SlateMuted)
                    }
                    OutlinedButton(
                        onClick = {
                            slotPickerTarget = null
                            onPickSlotGallery(chosenSlot)
                        },
                        border = BorderStroke(1.dp, TealPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }
            }
        )
    }
}

@Composable
private fun BatchSlotTile(
    slot: PackagingSlot,
    imagePath: String?,
    enabled: Boolean,
    onSelectSource: () -> Unit,
    onRemoveImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortSlotName = when (slot) {
        PackagingSlot.FRONT -> "Front"
        PackagingSlot.BACK -> "Back"
        PackagingSlot.SIDE -> "Side"
    }

    Box(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavyDeep)
            .border(
                1.dp,
                if (imagePath != null) TealPrimary.copy(alpha = 0.7f) else NavyBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onSelectSource)
    ) {
        if (imagePath != null) {
            PackagingImageThumbnail(
                imagePath = imagePath,
                contentDescription = "$shortSlotName image",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(NavyDeep.copy(alpha = 0.85f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = shortSlotName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CrispWhite
                )
            }
            if (enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(NavyDeep.copy(alpha = 0.85f))
                        .clickable(onClick = onRemoveImage),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove $shortSlotName image",
                        tint = StatusFail,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add $shortSlotName image",
                    tint = if (enabled) TealBright else SlateDim,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = shortSlotName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) SoftWhite else SlateDim
                )
            }
        }
    }
}

@Composable
private fun BatchStatusPill(status: BatchItemStatus) {
    when (status) {
        is BatchItemStatus.Completed -> {
            ComplianceStatusBadge(status = status.overallStatus)
        }
        is BatchItemStatus.Processing -> {
            Surface(
                color = TealContainer,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TealBright)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CircularProgressIndicator(
                        color = TealBright,
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "ANALYSING",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealBright
                    )
                }
            }
        }
        is BatchItemStatus.Failed -> {
            Surface(
                color = StatusFailBg,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, StatusFailBorder)
            ) {
                Text(
                    text = "FAILED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusFail,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        BatchItemStatus.Queued -> {
            Surface(
                color = NavySurfaceElevated,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Text(
                    text = "QUEUED",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
