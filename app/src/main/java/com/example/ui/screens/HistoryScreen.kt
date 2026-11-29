package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AllergenScreener
import com.example.model.CheckStatus
import com.example.model.ScanReport
import com.example.ui.components.ComplianceStatusBadge
import com.example.ui.components.PackagingImageThumbnail
import com.example.ui.components.ShareReportDialog
import com.example.ui.components.formatScanTimestamp
import com.example.ui.theme.CrispWhite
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal enum class HistoryFilter(val label: String) {
    ALL("All"),
    PASS("Compliant"),
    NEEDS_REVIEW("Needs Review"),
    FAIL("Failed")
}

private val SEARCH_DATE_PATTERNS = listOf(
    "dd MMM yyyy, HH:mm",
    "d MMM yyyy",
    "d MMMM yyyy",
    "yyyy-MM-dd",
    "dd/MM/yyyy",
    "d/M/yyyy",
    "dd-MM-yyyy"
)

internal fun filterHistoryReports(
    reports: List<ScanReport>,
    query: String,
    statusFilter: HistoryFilter,
    locale: Locale = Locale.getDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): List<ScanReport> {
    val statusMatched = when (statusFilter) {
        HistoryFilter.ALL -> reports
        HistoryFilter.PASS -> reports.filter { it.overallStatus == CheckStatus.PASS }
        HistoryFilter.NEEDS_REVIEW -> reports.filter { it.overallStatus == CheckStatus.NEEDS_REVIEW }
        HistoryFilter.FAIL -> reports.filter { it.overallStatus == CheckStatus.FAIL }
    }

    val tokens = query.trim()
        .lowercase(locale)
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    if (tokens.isEmpty()) return statusMatched

    val formatters = SEARCH_DATE_PATTERNS.map { pattern ->
        SimpleDateFormat(pattern, locale).apply { this.timeZone = timeZone }
    }

    return statusMatched.filter { report ->
        val dateObj = Date(report.timestampMillis)
        val dateText = formatters.joinToString(separator = " ") { formatter ->
            formatter.format(dateObj)
        }
        val searchableText = buildString {
            append(report.productName)
            report.extractedData.genericProductName.normalizedValue()?.let {
                append(' ')
                append(it)
            }
            report.extractedData.manufacturerName.normalizedValue()?.let {
                append(' ')
                append(it)
            }
            append(' ')
            append(dateText)
        }.lowercase(locale)

        tokens.all { token -> searchableText.contains(token) }
    }
}

@Composable
fun HistoryScreen(
    scanHistory: List<ScanReport>,
    onOpenReport: (Long) -> Unit,
    onDeleteScan: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onNavigateToScanner: () -> Unit,
    modifier: Modifier = Modifier,
    userAllergens: List<String> = emptyList()
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var shareTargetReport by remember { mutableStateOf<ScanReport?>(null) }
    val focusManager = LocalFocusManager.current

    val filteredHistory = remember(scanHistory, selectedFilter, searchQuery) {
        filterHistoryReports(
            reports = scanHistory,
            query = searchQuery,
            statusFilter = selectedFilter
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavySurface,
            titleContentColor = CrispWhite,
            textContentColor = SoftWhite,
            title = { Text("Clear Scan History?") },
            text = { Text("This will permanently remove all locally saved scan reports and packaging snapshots from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusFail, contentColor = CrispWhite)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TealBright)
                }
            }
        )
    }

    val reportToShare = shareTargetReport
    if (reportToShare != null) {
        ShareReportDialog(
            report = reportToShare,
            onDismiss = { shareTargetReport = null },
            userAllergens = userAllergens
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyDeep),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Scan History",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = if (searchQuery.isNotBlank() || selectedFilter != HistoryFilter.ALL) {
                                "Showing ${filteredHistory.size} of ${scanHistory.size} report(s)"
                            } else {
                                "${scanHistory.size} report(s) stored locally on device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }

                    if (scanHistory.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_history_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusFail.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusFail)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Clear History",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_clear_history),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (scanHistory.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input"),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = TealBright
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("history_clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = SlateMuted
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.history_search_placeholder),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = NavyBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            cursorColor = TealBright,
                            focusedContainerColor = NavySurfaceElevated,
                            unfocusedContainerColor = NavySurface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HistoryFilter.entries) { filter ->
                            val isSelected = filter == selectedFilter
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilter = filter },
                                modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}"),
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealContainer,
                                    selectedLabelColor = TealBright,
                                    containerColor = NavySurface,
                                    labelColor = SlateMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = TealPrimary
                                )
                            )
                        }
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (scanHistory.isNotEmpty() && searchQuery.isNotBlank()) {
                                    Icons.Filled.SearchOff
                                } else {
                                    Icons.Filled.History
                                },
                                contentDescription = null,
                                tint = TealBright,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = when {
                                    scanHistory.isEmpty() -> "No Saved Reports Yet"
                                    searchQuery.isNotBlank() -> "No Scans Match Search"
                                    else -> "No Scans Match Filter"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = when {
                                    scanHistory.isEmpty() -> {
                                        "Completed label scans and sample biscuit demonstrations are stored locally so you can reopen full reports anytime."
                                    }
                                    searchQuery.isNotBlank() -> {
                                        "No saved reports matched \"${searchQuery.trim()}\". Try a different product name, scan date (e.g. 28 Nov), or reset filters."
                                    }
                                    else -> {
                                        "Try switching the filter chip above to view other compliance statuses."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                textAlign = TextAlign.Center
                            )
                            if (scanHistory.isEmpty()) {
                                Button(
                                    onClick = onNavigateToScanner,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealPrimary,
                                        contentColor = TealOnPrimary
                                    )
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Scanning")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedFilter = HistoryFilter.ALL
                                    },
                                    modifier = Modifier.testTag("history_reset_filters_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                                ) {
                                    Text(stringResource(R.string.action_reset_filters))
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredHistory, key = { it.id }) { report ->
                    val matchedAllergens = remember(report.id, report.extractedData.ingredientsList.value, userAllergens) {
                        AllergenScreener.screen(
                            ingredientsText = report.extractedData.ingredientsList.normalizedValue(),
                            userAllergens = userAllergens
                        ).map { it.userAllergen }
                    }
                    HistoryReportItemCard(
                        report = report,
                        matchedAllergens = matchedAllergens,
                        onOpen = { onOpenReport(report.id) },
                        onShare = { shareTargetReport = report },
                        onDelete = { onDeleteScan(report.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryReportItemCard(
    report: ScanReport,
    matchedAllergens: List<String>,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(
            1.dp,
            if (matchedAllergens.isNotEmpty()) StatusFailBorder else NavyBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PackagingImageThumbnail(
                imagePath = report.primaryImagePath,
                contentDescription = report.productName,
                modifier = Modifier.size(66.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = report.productName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatScanTimestamp(report.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComplianceStatusBadge(status = report.overallStatus)
                    if (matchedAllergens.isNotEmpty()) {
                        Surface(
                            color = StatusFailBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StatusFailBorder)
                        ) {
                            Text(
                                text = "${matchedAllergens.size} allergen(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusFail,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    } else if (report.ingredientAlerts.isNotEmpty()) {
                        Surface(
                            color = NavySurfaceElevated,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${report.ingredientAlerts.size} additive alert(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("history_share_${report.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Share report ${report.productName}",
                    tint = TealBright
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete report ${report.productName}",
                    tint = SlateMuted
                )
            }
        }
    }
}
