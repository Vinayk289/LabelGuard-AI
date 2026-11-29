package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LabelExtractionService
import com.example.data.LabelGuardDatabase
import com.example.data.ScanRepository
import com.example.domain.AllergenScreener
import com.example.domain.IngredientAnalyzer
import com.example.model.BatchItemStatus
import com.example.model.BatchProductDraft
import com.example.model.ExtractedLabelData
import com.example.model.PackagingSlot
import com.example.model.ScanMode
import com.example.model.ScanReport
import com.example.network.NetworkStatusMonitor
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray

private const val TAG = "LabelGuardViewModel"
private val Context.labelGuardPrefs: DataStore<Preferences> by preferencesDataStore(name = "labelguard_prefs")
private val KEY_HAS_SEEN_SCAN_GUIDE = booleanPreferencesKey("has_seen_scan_guide")
private val KEY_HAS_SEEN_OCR_COACH_MARKS = booleanPreferencesKey("has_seen_ocr_coach_marks")
private val KEY_USER_ALLERGENS_JSON = stringPreferencesKey("user_allergens_json")

sealed interface ExtractionUiState {
    data object Idle : ExtractionUiState
    data class Analyzing(val statusMessage: String? = null) : ExtractionUiState
    data class Reviewing(
        val data: ExtractedLabelData,
        val isSampleDemo: Boolean
    ) : ExtractionUiState
    data class Error(val message: String) : ExtractionUiState
}

class LabelGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ScanRepository by lazy {
        val db = LabelGuardDatabase.getInstance(application)
        val extractionService = LabelExtractionService(application)
        ScanRepository(application, db.scanHistoryDao(), extractionService)
    }

    private val networkMonitor: NetworkStatusMonitor by lazy {
        NetworkStatusMonitor(application)
    }

    val isOffline: StateFlow<Boolean> = networkMonitor.isOnline
        .map { online -> !online }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = !networkMonitor.isCurrentlyOnline()
        )

    val scanHistory: StateFlow<List<ScanReport>> = repository.scanHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val _selectedImages = MutableStateFlow<Map<PackagingSlot, String>>(emptyMap())
    val selectedImages: StateFlow<Map<PackagingSlot, String>> = _selectedImages.asStateFlow()

    private val _extractionState = MutableStateFlow<ExtractionUiState>(ExtractionUiState.Idle)
    val extractionState: StateFlow<ExtractionUiState> = _extractionState.asStateFlow()

    private val _activeReport = MutableStateFlow<ScanReport?>(null)
    val activeReport: StateFlow<ScanReport?> = _activeReport.asStateFlow()

    private val _isSavingReport = MutableStateFlow(false)
    val isSavingReport: StateFlow<Boolean> = _isSavingReport.asStateFlow()

    private val _showScanGuide = MutableStateFlow(false)
    val showScanGuide: StateFlow<Boolean> = _showScanGuide.asStateFlow()

    private val _showOcrCoachMarks = MutableStateFlow(false)
    val showOcrCoachMarks: StateFlow<Boolean> = _showOcrCoachMarks.asStateFlow()

    private val _userAllergens = MutableStateFlow(AllergenScreener.defaultAllergens)
    val userAllergens: StateFlow<List<String>> = _userAllergens.asStateFlow()

    private val _scanMode = MutableStateFlow(ScanMode.SINGLE)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    private val _batchQueue = MutableStateFlow<List<BatchProductDraft>>(emptyList())
    val batchQueue: StateFlow<List<BatchProductDraft>> = _batchQueue.asStateFlow()

    private val _isBatchProcessing = MutableStateFlow(false)
    val isBatchProcessing: StateFlow<Boolean> = _isBatchProcessing.asStateFlow()

    private val _batchProgressText = MutableStateFlow<String?>(null)
    val batchProgressText: StateFlow<String?> = _batchProgressText.asStateFlow()

    private var autoGuideCheckedInSession = false
    private var autoCoachMarksCheckedInSession = false
    private var nextBatchCounter = 1

    init {
        viewModelScope.launch {
            runCatching {
                val storedJson = getApplication<Application>().labelGuardPrefs.data
                    .map { prefs -> prefs[KEY_USER_ALLERGENS_JSON] }
                    .first()
                if (storedJson != null) {
                    val arr = JSONArray(storedJson)
                    val parsed = (0 until arr.length())
                        .mapNotNull { idx -> AllergenScreener.normalizeAllergenName(arr.optString(idx)).takeIf { it.isNotEmpty() } }
                    _userAllergens.value = parsed
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to read saved allergens, using defaults", err)
            }
        }
    }

    fun maybeShowScanGuideOnFirstVisit() {
        if (autoGuideCheckedInSession) return
        autoGuideCheckedInSession = true
        viewModelScope.launch {
            val hasSeen = getApplication<Application>().labelGuardPrefs.data
                .map { prefs -> prefs[KEY_HAS_SEEN_SCAN_GUIDE] ?: false }
                .first()
            if (!hasSeen && _extractionState.value is ExtractionUiState.Idle) {
                _showScanGuide.value = true
            }
        }
    }

    fun openScanGuide() {
        _showScanGuide.value = true
    }

    fun dismissScanGuide(dontShowAgain: Boolean) {
        _showScanGuide.value = false
        if (dontShowAgain) {
            viewModelScope.launch {
                getApplication<Application>().labelGuardPrefs.edit { prefs ->
                    prefs[KEY_HAS_SEEN_SCAN_GUIDE] = true
                }
            }
        }
    }

    fun maybeShowOcrCoachMarksOnCameraOpen() {
        if (autoCoachMarksCheckedInSession) return
        autoCoachMarksCheckedInSession = true
        viewModelScope.launch {
            val hasSeen = getApplication<Application>().labelGuardPrefs.data
                .map { prefs -> prefs[KEY_HAS_SEEN_OCR_COACH_MARKS] ?: false }
                .first()
            if (!hasSeen) {
                _showOcrCoachMarks.value = true
            }
        }
    }

    fun openOcrCoachMarks() {
        _showOcrCoachMarks.value = true
    }

    fun dismissOcrCoachMarks() {
        _showOcrCoachMarks.value = false
        viewModelScope.launch {
            getApplication<Application>().labelGuardPrefs.edit { prefs ->
                prefs[KEY_HAS_SEEN_OCR_COACH_MARKS] = true
            }
        }
    }

    fun addAllergen(rawName: String) {
        val cleaned = AllergenScreener.normalizeAllergenName(rawName)
        if (cleaned.isEmpty()) return
        val current = _userAllergens.value
        if (current.any { it.equals(cleaned, ignoreCase = true) }) return
        val updated = current + cleaned
        _userAllergens.value = updated
        persistAllergens(updated)
    }

    fun removeAllergen(name: String) {
        val updated = _userAllergens.value.filterNot { it.equals(name, ignoreCase = true) }
        _userAllergens.value = updated
        persistAllergens(updated)
    }

    fun toggleAllergen(name: String) {
        val cleaned = AllergenScreener.normalizeAllergenName(name)
        if (cleaned.isEmpty()) return
        val exists = _userAllergens.value.any { it.equals(cleaned, ignoreCase = true) }
        if (exists) {
            removeAllergen(cleaned)
        } else {
            addAllergen(cleaned)
        }
    }

    fun resetDefaultAllergens() {
        _userAllergens.value = AllergenScreener.defaultAllergens
        persistAllergens(AllergenScreener.defaultAllergens)
    }

    private fun persistAllergens(allergens: List<String>) {
        viewModelScope.launch {
            runCatching {
                val json = JSONArray(allergens).toString()
                getApplication<Application>().labelGuardPrefs.edit { prefs ->
                    prefs[KEY_USER_ALLERGENS_JSON] = json
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to persist user allergens", err)
            }
        }
    }

    fun setPackagingImage(slot: PackagingSlot, uriString: String) {
        _selectedImages.value = _selectedImages.value.toMutableMap().apply {
            put(slot, uriString)
        }
        if (_extractionState.value is ExtractionUiState.Error) {
            _extractionState.value = ExtractionUiState.Idle
        }
    }

    fun removePackagingImage(slot: PackagingSlot) {
        _selectedImages.value = _selectedImages.value.toMutableMap().apply {
            remove(slot)
        }
    }

    fun startAiAnalysis() {
        val currentImages = _selectedImages.value.filterValues { !it.startsWith("sample://") }
        if (currentImages.isEmpty()) {
            _extractionState.value = ExtractionUiState.Error(
                "Please capture or upload at least one packaging photo (Front, Back, or Side) first."
            )
            return
        }

        viewModelScope.launch {
            _extractionState.value = ExtractionUiState.Analyzing()
            try {
                val result = repository.extractLabelFromImages(
                    images = currentImages,
                    onStatusUpdate = { status ->
                        _extractionState.value = ExtractionUiState.Analyzing(status)
                    }
                )
                result.fold(
                    onSuccess = { extracted ->
                        _extractionState.value = ExtractionUiState.Reviewing(
                            data = extracted,
                            isSampleDemo = false
                        )
                    },
                    onFailure = { error ->
                        _extractionState.value = ExtractionUiState.Error(
                            error.message ?: "Unable to analyse images right now. You can retry or load the Sample Biscuit Demo."
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during AI analysis", e)
                _extractionState.value = ExtractionUiState.Error(
                    e.localizedMessage ?: "Unexpected error during analysis."
                )
            }
        }
    }

    fun loadSampleBiscuitDemo() {
        _scanMode.value = ScanMode.SINGLE
        _selectedImages.value = mapOf(PackagingSlot.FRONT to "sample://biscuit")
        _extractionState.value = ExtractionUiState.Reviewing(
            data = IngredientAnalyzer.sampleBiscuitExtractedData(),
            isSampleDemo = true
        )
    }

    fun updateExtractedData(transform: (ExtractedLabelData) -> ExtractedLabelData) {
        val current = _extractionState.value
        if (current is ExtractionUiState.Reviewing) {
            _extractionState.value = current.copy(data = transform(current.data))
        }
    }

    fun backToPhotoCapture() {
        _extractionState.value = ExtractionUiState.Idle
    }

    fun runComplianceAndSave(onReportReady: (Long) -> Unit) {
        val current = _extractionState.value as? ExtractionUiState.Reviewing ?: return
        viewModelScope.launch {
            _isSavingReport.value = true
            try {
                val savedReport = repository.evaluateAndSaveReport(
                    extractedData = current.data,
                    images = _selectedImages.value,
                    isSampleDemo = current.isSampleDemo
                )
                _activeReport.value = savedReport
                onReportReady(savedReport.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save compliance report", e)
                _extractionState.value = ExtractionUiState.Error(
                    "Could not save compliance report: ${e.localizedMessage ?: "Unknown error"}"
                )
            } finally {
                _isSavingReport.value = false
            }
        }
    }

    fun openReportById(id: Long) {
        val cached = scanHistory.value.firstOrNull { it.id == id }
        if (cached != null) {
            _activeReport.value = cached
            return
        }
        viewModelScope.launch {
            _activeReport.value = repository.getScanById(id)
        }
    }

    fun resetScanner() {
        _selectedImages.value = emptyMap()
        _extractionState.value = ExtractionUiState.Idle
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            repository.deleteScan(id)
            if (_activeReport.value?.id == id) {
                _activeReport.value = null
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _activeReport.value = null
        }
    }

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun addSequenceCapturedImage(uriString: String, slot: PackagingSlot = PackagingSlot.FRONT) {
        val number = nextBatchCounter++
        val draft = BatchProductDraft(
            id = UUID.randomUUID().toString(),
            label = "Product #$number",
            images = mapOf(slot to uriString),
            status = BatchItemStatus.Queued
        )
        _batchQueue.value = _batchQueue.value + draft
    }

    fun addBulkGalleryImages(uris: List<String>) {
        if (uris.isEmpty()) return
        val newDrafts = uris.map { uri ->
            val number = nextBatchCounter++
            BatchProductDraft(
                id = UUID.randomUUID().toString(),
                label = "Product #$number",
                images = mapOf(PackagingSlot.FRONT to uri),
                status = BatchItemStatus.Queued
            )
        }
        _batchQueue.value = _batchQueue.value + newDrafts
    }

    fun addEmptyBatchProduct() {
        val number = nextBatchCounter++
        val draft = BatchProductDraft(
            id = UUID.randomUUID().toString(),
            label = "Product #$number",
            images = emptyMap(),
            status = BatchItemStatus.Queued
        )
        _batchQueue.value = _batchQueue.value + draft
    }

    fun setBatchProductImage(productId: String, slot: PackagingSlot, uriString: String) {
        _batchQueue.value = _batchQueue.value.map { item ->
            if (item.id != productId) return@map item
            val updatedImages = item.images.toMutableMap().apply { put(slot, uriString) }
            val nextStatus = if (item.status is BatchItemStatus.Failed) BatchItemStatus.Queued else item.status
            item.copy(images = updatedImages, status = nextStatus)
        }
    }

    fun removeBatchProductImage(productId: String, slot: PackagingSlot) {
        _batchQueue.value = _batchQueue.value.map { item ->
            if (item.id != productId) return@map item
            val updatedImages = item.images.toMutableMap().apply { remove(slot) }
            val nextStatus = if (item.status is BatchItemStatus.Failed) BatchItemStatus.Queued else item.status
            item.copy(images = updatedImages, status = nextStatus)
        }
    }

    fun renameBatchProduct(productId: String, newLabel: String) {
        _batchQueue.value = _batchQueue.value.map { item ->
            if (item.id == productId) item.copy(label = newLabel) else item
        }
    }

    fun removeBatchProduct(productId: String) {
        if (_isBatchProcessing.value) {
            val target = _batchQueue.value.firstOrNull { it.id == productId }
            if (target?.status is BatchItemStatus.Processing) return
        }
        _batchQueue.value = _batchQueue.value.filterNot { it.id == productId }
    }

    fun clearBatchQueue() {
        if (_isBatchProcessing.value) return
        _batchQueue.value = emptyList()
        _batchProgressText.value = null
    }

    fun processBatchQueue() {
        if (_isBatchProcessing.value) return
        val eligibleIds = _batchQueue.value
            .filter { item ->
                item.images.values.any { !it.startsWith("sample://") } &&
                    (item.status is BatchItemStatus.Queued || item.status is BatchItemStatus.Failed)
            }
            .map { it.id }

        if (eligibleIds.isEmpty()) return

        viewModelScope.launch {
            _isBatchProcessing.value = true
            try {
                eligibleIds.forEachIndexed { index, productId ->
                    if (index > 0) {
                        delay(650L)
                    }
                    val currentDraft = _batchQueue.value.firstOrNull { it.id == productId }
                        ?: return@forEachIndexed
                    val realImages = currentDraft.images.filterValues { !it.startsWith("sample://") }
                    if (realImages.isEmpty()) return@forEachIndexed

                    _batchProgressText.value =
                        "Processing ${index + 1} of ${eligibleIds.size}: ${currentDraft.label.ifBlank { "Queued Product" }}"
                    updateBatchItemStatus(productId, BatchItemStatus.Processing)

                    try {
                        val itemPrefix = "Processing ${index + 1} of ${eligibleIds.size} (${currentDraft.label.ifBlank { "Queued Product" }})"
                        val result = repository.extractLabelFromImages(
                            images = realImages,
                            onStatusUpdate = { status ->
                                _batchProgressText.value = "$itemPrefix — $status"
                            }
                        )
                        result.fold(
                            onSuccess = { extracted ->
                                val namedExtracted = if (
                                    extracted.genericProductName.normalizedValue() == null &&
                                    currentDraft.label.isNotBlank() &&
                                    !currentDraft.label.startsWith("Product #")
                                ) {
                                    extracted.copy(
                                        genericProductName = extracted.genericProductName.copy(
                                            value = currentDraft.label
                                        )
                                    )
                                } else {
                                    extracted
                                }

                                val savedReport = repository.evaluateAndSaveReport(
                                    extractedData = namedExtracted,
                                    images = realImages,
                                    isSampleDemo = false
                                )
                                _activeReport.value = savedReport
                                _batchQueue.value = _batchQueue.value.map { item ->
                                    if (item.id != productId) return@map item
                                    val resolvedLabel = if (
                                        item.label.startsWith("Product #") &&
                                        savedReport.productName != "Unnamed Packaged Product"
                                    ) {
                                        savedReport.productName
                                    } else {
                                        item.label
                                    }
                                    val matchedAllergens = AllergenScreener.screen(
                                        ingredientsText = savedReport.extractedData.ingredientsList.normalizedValue(),
                                        userAllergens = _userAllergens.value
                                    ).map { it.userAllergen }
                                    item.copy(
                                        label = resolvedLabel,
                                        status = BatchItemStatus.Completed(
                                            reportId = savedReport.id,
                                            productName = savedReport.productName,
                                            overallStatus = savedReport.overallStatus,
                                            passedCount = savedReport.passedCount,
                                            failedCount = savedReport.failedCount,
                                            reviewCount = savedReport.reviewCount,
                                            alertCount = savedReport.ingredientAlerts.size,
                                            matchedAllergens = matchedAllergens
                                        )
                                    )
                                }
                            },
                            onFailure = { error ->
                                updateBatchItemStatus(
                                    productId,
                                    BatchItemStatus.Failed(
                                        error.message ?: "Unable to extract label declarations for this product."
                                    )
                                )
                            }
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Batch item failed for $productId", e)
                        updateBatchItemStatus(
                            productId,
                            BatchItemStatus.Failed(
                                e.localizedMessage ?: "Unexpected error processing this product."
                            )
                        )
                    }
                }
            } finally {
                _isBatchProcessing.value = false
                _batchProgressText.value = null
            }
        }
    }

    private fun updateBatchItemStatus(productId: String, status: BatchItemStatus) {
        _batchQueue.value = _batchQueue.value.map { item ->
            if (item.id == productId) item.copy(status = status) else item
        }
    }
}
