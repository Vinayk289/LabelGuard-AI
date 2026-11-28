package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.ai.LabelExtractionService
import com.example.domain.ComplianceEngine
import com.example.domain.IngredientAnalyzer
import com.example.model.CheckStatus
import com.example.model.ExtractedLabelData
import com.example.model.PackagingSlot
import com.example.model.ScanReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "ScanRepository"

class ScanRepository(
    private val context: Context,
    private val dao: ScanHistoryDao,
    private val extractionService: LabelExtractionService
) {
    val scanHistory: Flow<List<ScanReport>> = dao.getAllScans().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { entity.toDomainModel() }
                .onFailure { Log.e(TAG, "Failed to deserialize scan ${entity.id}", it) }
                .getOrNull()
        }
    }

    suspend fun getScanById(id: Long): ScanReport? {
        return dao.getScanById(id)?.let { entity ->
            runCatching { entity.toDomainModel() }.getOrNull()
        }
    }

    suspend fun extractLabelFromImages(
        images: Map<PackagingSlot, String>,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<ExtractedLabelData> {
        return extractionService.extractLabelData(images, onStatusUpdate)
    }

    suspend fun persistImageLocally(sourceUriOrPath: String): String = withContext(Dispatchers.IO) {
        if (sourceUriOrPath.startsWith("sample://")) return@withContext sourceUriOrPath
        val scansDir = File(context.filesDir, "scans").apply { mkdirs() }
        val existingFile = File(sourceUriOrPath)
        if (existingFile.exists() && existingFile.parentFile == scansDir) {
            return@withContext existingFile.absolutePath
        }

        val destFile = File(scansDir, "pkg_${UUID.randomUUID()}.jpg")
        try {
            if (sourceUriOrPath.startsWith("content://") || sourceUriOrPath.startsWith("file://")) {
                val uri = Uri.parse(sourceUriOrPath)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
            } else if (existingFile.exists()) {
                existingFile.copyTo(destFile, overwrite = true)
            }
            if (destFile.exists() && destFile.length() > 0L) {
                destFile.absolutePath
            } else {
                sourceUriOrPath
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not copy image locally; falling back to original URI", e)
            sourceUriOrPath
        }
    }

    suspend fun evaluateAndSaveReport(
        extractedData: ExtractedLabelData,
        images: Map<PackagingSlot, String>,
        isSampleDemo: Boolean
    ): ScanReport {
        val persistedImages = images.mapValues { (_, path) ->
            persistImageLocally(path)
        }

        val checks = ComplianceEngine.evaluate(extractedData)
        val alerts = IngredientAnalyzer.analyzeIngredients(
            ingredientsText = extractedData.ingredientsList.normalizedValue(),
            context = context
        )
        val passedCount = checks.count { it.status == CheckStatus.PASS }
        val failedCount = checks.count { it.status == CheckStatus.FAIL }
        val reviewCount = checks.count { it.status == CheckStatus.NEEDS_REVIEW }
        val overallStatus = ComplianceEngine.summarizeOverallStatus(checks)

        val productName = extractedData.genericProductName.normalizedValue()
            ?: extractedData.manufacturerName.normalizedValue()?.let { "$it Product" }
            ?: if (isSampleDemo) "Golden Crunch Butter Biscuits" else "Scanned Packaged Food"

        val primaryImage = persistedImages[PackagingSlot.FRONT]
            ?: persistedImages[PackagingSlot.BACK]
            ?: persistedImages[PackagingSlot.SIDE]
            ?: if (isSampleDemo) "sample://biscuit" else null

        val report = ScanReport(
            id = 0L,
            timestampMillis = System.currentTimeMillis(),
            productName = productName,
            primaryImagePath = primaryImage,
            allImagePaths = persistedImages,
            isSampleDemo = isSampleDemo,
            extractedData = extractedData,
            complianceChecks = checks,
            ingredientAlerts = alerts,
            passedCount = passedCount,
            failedCount = failedCount,
            reviewCount = reviewCount,
            overallStatus = overallStatus
        )

        val insertedId = dao.insertScan(ScanHistoryEntity.fromDomainModel(report))
        return report.copy(id = insertedId)
    }

    suspend fun deleteScan(id: Long) {
        dao.deleteScanById(id)
    }

    suspend fun clearHistory() {
        dao.clearAllScans()
        withContext(Dispatchers.IO) {
            File(context.filesDir, "scans").deleteRecursively()
        }
    }
}
