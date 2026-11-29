package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AllergenScreener
import com.example.domain.IngredientAnalyzer
import com.example.model.CheckStatus
import com.example.model.ComplianceCheckResult
import com.example.model.HealthConcernLevel
import com.example.model.IngredientAlert
import com.example.model.ScanReport
import com.example.share.ReportShareHelper
import com.example.ui.components.AcademicDisclaimerBanner
import com.example.ui.components.AllergenWarningBanner
import com.example.ui.components.AllergenWatchlistSummaryCard
import com.example.ui.components.ComplianceDonutChart
import com.example.ui.components.ComplianceStatusBadge
import com.example.ui.components.NonCompliantReasonsInfoCard
import com.example.ui.components.PackagingImageThumbnail
import com.example.ui.components.RegulatorySeverityBadge
import com.example.ui.components.ShareReportDialog
import com.example.ui.components.formatScanTimestamp
import kotlinx.coroutines.launch
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusFailBg
import com.example.ui.theme.StatusFailBorder
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPassBorder
import com.example.ui.theme.StatusReview
import com.example.ui.theme.StatusReviewBg
import com.example.ui.theme.StatusReviewBorder
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    report: ScanReport?,
    onBack: () -> Unit,
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier,
    userAllergens: List<String> = emptyList(),
    onOpenAllergenManager: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var showFullReportDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var showNonCompliantGuide by remember(report?.id) {
        mutableStateOf(report?.overallStatus != CheckStatus.PASS)
    }
    val summaryTooltipState = rememberTooltipState(isPersistent = true)

    if (report == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(NavyDeep),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Report not found", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                Button(onClick = onBack) { Text("Go Back") }
            }
        }
        return
    }

    val ingredientText = report.extractedData.ingredientsList.normalizedValue()
    val allergenMatches = remember(ingredientText, userAllergens) {
        AllergenScreener.screen(ingredientText, userAllergens)
    }

    if (showFullReportDialog) {
        val summaryText = remember(report, userAllergens) { report.toSummaryText(userAllergens) }
        AlertDialog(
            onDismissRequest = {
                showFullReportDialog = false
                copiedFeedback = false
            },
            containerColor = NavySurface,
            titleContentColor = CrispWhite,
            textContentColor = SoftWhite,
            title = {
                Text(
                    text = "Compliance Inspection Report",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (copiedFeedback) {
                        Surface(
                            color = StatusPassBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, StatusPassBorder)
                        ) {
                            Text(
                                text = "Report copied to clipboard",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusPass,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftWhite
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(summaryText))
                            copiedFeedback = true
                        },
                        border = BorderStroke(1.dp, TealPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            ReportShareHelper.shareAsText(context, report, userAllergens)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = TealOnPrimary)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showFullReportDialog = false
                    copiedFeedback = false
                }) {
                    Text("Close", color = SlateMuted)
                }
            }
        )
    }

    if (showShareDialog) {
        ShareReportDialog(
            report = report,
            onDismiss = { showShareDialog = false },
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = CrispWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Compliance Results",
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispWhite
                        )
                        Text(
                            text = formatScanTimestamp(report.timestampMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    ComplianceStatusBadge(status = report.overallStatus)
                    IconButton(
                        onClick = { showShareDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("results_top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share compliance report",
                            tint = TealBright
                        )
                    }
                }
            }

            // Product Overview & Packaging Photos
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PackagingImageThumbnail(
                                imagePath = report.primaryImagePath,
                                contentDescription = report.productName,
                                modifier = Modifier.size(76.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = report.productName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CrispWhite
                                )
                                Text(
                                    text = report.extractedData.manufacturerName.normalizedValue()
                                        ?: "Manufacturer not declared",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted
                                )
                                if (report.isSampleDemo) {
                                    Surface(
                                        color = TealContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "SAMPLE BISCUIT DEMONSTRATION",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TealBright,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (report.allImagePaths.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(report.allImagePaths.entries.toList()) { (slot, path) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PackagingImageThumbnail(
                                            imagePath = path,
                                            contentDescription = slot.label,
                                            modifier = Modifier.size(72.dp)
                                        )
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (allergenMatches.isNotEmpty()) {
                item(key = "results_allergen_warning_banner") {
                    AllergenWarningBanner(
                        matches = allergenMatches,
                        onManageAllergens = onOpenAllergenManager
                    )
                }
            }

            // Overall Compliance Summary + Donut Chart + 3 Count Pills
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val total = (report.passedCount + report.failedCount + report.reviewCount).coerceAtLeast(1)
                            ComplianceDonutChart(
                                passed = report.passedCount,
                                failed = report.failedCount,
                                review = report.reviewCount,
                                centerLabel = "${report.passedCount}/$total",
                                centerSubtitle = "PASSED",
                                chartSize = 112.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Overall Summary",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CrispWhite
                                    )
                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = {
                                            PlainTooltip(
                                                containerColor = NavySurfaceElevated,
                                                contentColor = CrispWhite
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.results_non_compliant_tooltip),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        },
                                        state = summaryTooltipState
                                    ) {
                                        IconButton(
                                            onClick = {
                                                showNonCompliantGuide = true
                                                scope.launch { summaryTooltipState.show() }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("summary_non_compliant_tooltip_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                                contentDescription = stringResource(R.string.cd_non_compliant_info),
                                                tint = TealBright,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                val summaryMessage = when (report.overallStatus) {
                                    CheckStatus.PASS -> "All evaluated Legal Metrology checks passed in this prototype inspection."
                                    CheckStatus.FAIL -> "${report.failedCount} mandatory declaration(s) failed and ${report.reviewCount} need manual review."
                                    CheckStatus.NEEDS_REVIEW -> "No critical failures, but ${report.reviewCount} item(s) require manual label verification."
                                }
                                Text(
                                    text = summaryMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftWhite
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResultCountChip(
                                label = "Passed",
                                count = report.passedCount,
                                color = StatusPass,
                                bg = StatusPassBg,
                                border = StatusPassBorder,
                                modifier = Modifier.weight(1f)
                            )
                            ResultCountChip(
                                label = "Failed",
                                count = report.failedCount,
                                color = StatusFail,
                                bg = StatusFailBg,
                                border = StatusFailBorder,
                                modifier = Modifier.weight(1f)
                            )
                            ResultCountChip(
                                label = "Review",
                                count = report.reviewCount,
                                color = StatusReview,
                                bg = StatusReviewBg,
                                border = StatusReviewBorder,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // View Report, Share Report & Scan Another Product Buttons
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showFullReportDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("view_report_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TealPrimary),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_view_report), style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = { showShareDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("results_share_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, EmeraldAccent),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldAccent)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Report", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            Button(
                                onClick = onScanAnother,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("scan_another_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TealPrimary,
                                    contentColor = TealOnPrimary
                                )
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_scan_another), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Legal Metrology Non-Compliance Info & Reference Section
            item {
                NonCompliantReasonsInfoCard(
                    expanded = showNonCompliantGuide,
                    onToggleExpanded = { showNonCompliantGuide = !showNonCompliantGuide }
                )
            }

            // Detailed Legal Metrology Checklist
            item {
                Text(
                    text = "Legal Metrology Compliance Checklist",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
            }

            items(report.complianceChecks, key = { it.id }) { check ->
                ComplianceCheckCard(check = check)
            }

            // Ingredient Alerts Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ingredient & Additive Analyser",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )
                    AllergenWatchlistSummaryCard(
                        userAllergens = userAllergens,
                        onManageClick = onOpenAllergenManager,
                        matchedAllergens = allergenMatches,
                        hasIngredientText = !ingredientText.isNullOrBlank()
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = NavySurfaceElevated,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = IngredientAnalyzer.SAMPLE_DATASET_NOTICE,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                        }
                    }
                }
            }

            if (report.ingredientAlerts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No Matched Flagged Additives",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrispWhite
                            )
                            Text(
                                text = "None of the entries in the sample India/EU/US additive dataset matched the extracted ingredients list.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            } else {
                items(report.ingredientAlerts, key = { it.additiveName }) { alert ->
                    IngredientAlertCard(alert = alert)
                }
            }

            item {
                AcademicDisclaimerBanner(
                    text = stringResource(R.string.disclaimer_full)
                )
            }
        }
    }
}

@Composable
private fun ResultCountChip(
    label: String,
    count: Int,
    color: Color,
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CrispWhite
            )
        }
    }
}

@Composable
private fun ComplianceCheckCard(check: ComplianceCheckResult) {
    val (accent, icon) = when (check.status) {
        CheckStatus.PASS -> StatusPass to Icons.Filled.CheckCircle
        CheckStatus.FAIL -> StatusFail to Icons.Filled.Error
        CheckStatus.NEEDS_REVIEW -> StatusReview to Icons.Filled.Warning
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = check.status.displayLabel,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = check.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite
                        )
                        Text(
                            text = check.ruleReference,
                            style = MaterialTheme.typography.labelSmall,
                            color = TealBright
                        )
                    }
                }
                ComplianceStatusBadge(status = check.status)
            }

            Surface(
                color = NavyDeep,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Text(
                    text = "Extracted: ${check.extractedSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Text(
                text = check.reason,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun IngredientAlertCard(alert: IngredientAlert) {
    val borderCol = when (alert.alertLevel) {
        CheckStatus.FAIL -> StatusFailBorder
        CheckStatus.NEEDS_REVIEW -> StatusReviewBorder
        CheckStatus.PASS -> StatusPassBorder
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.additiveName,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "${alert.category} • Detected as: \"${alert.matchedText}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val (concernFg, concernBg, concernBorder) = when (alert.healthConcernLevel) {
                        HealthConcernLevel.HIGH -> Triple(StatusFail, StatusFailBg, StatusFailBorder)
                        HealthConcernLevel.MODERATE -> Triple(StatusReview, StatusReviewBg, StatusReviewBorder)
                        HealthConcernLevel.LOW -> Triple(StatusPass, StatusPassBg, StatusPassBorder)
                    }
                    Surface(
                        color = concernBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, concernBorder)
                    ) {
                        Text(
                            text = alert.healthConcernLevel.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = concernFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (alert.insOrENumber != null) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = alert.insOrENumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (alert.healthConcerns.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = NavyDeep,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "POTENTIAL HEALTH CONCERNS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealBright
                        )
                        alert.healthConcerns.forEach { concern ->
                            Text(
                                text = "• $concern",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispWhite
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RegulatorySeverityBadge(
                    jurisdiction = "India",
                    statusText = alert.indiaStatus,
                    severity = alert.indiaSeverity,
                    modifier = Modifier.weight(1f)
                )
                RegulatorySeverityBadge(
                    jurisdiction = "EU",
                    statusText = alert.euStatus,
                    severity = alert.euSeverity,
                    modifier = Modifier.weight(1f)
                )
                RegulatorySeverityBadge(
                    jurisdiction = "US",
                    statusText = alert.usStatus,
                    severity = alert.usSeverity,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = alert.warningOrAdvisory,
                style = MaterialTheme.typography.bodySmall,
                color = SoftWhite
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Source: ${alert.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Verified: ${alert.lastVerifiedDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealBright
                )
            }
        }
    }
}
