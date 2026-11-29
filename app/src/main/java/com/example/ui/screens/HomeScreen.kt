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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AllergenScreener
import com.example.domain.MonthlyComplianceAnalytics
import com.example.model.CheckStatus
import com.example.model.ScanReport
import com.example.ui.components.AcademicDisclaimerBanner
import com.example.ui.components.AllergenWatchlistSummaryCard
import com.example.ui.components.ChartLegendDot
import com.example.ui.components.ComplianceDonutChart
import com.example.ui.components.ComplianceStatusBadge
import com.example.ui.components.LabelGuardBrandLogo
import com.example.ui.components.MonthlyComplianceDashboardCard
import com.example.ui.components.PackagingImageThumbnail
import com.example.ui.components.formatScanTimestamp
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusReview
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary

@Composable
fun HomeScreen(
    scanHistory: List<ScanReport>,
    userAllergens: List<String>,
    onOpenAllergenManager: () -> Unit,
    onNavigateToScanner: () -> Unit,
    onTrySampleDemo: () -> Unit,
    onOpenReport: (Long) -> Unit,
    onViewAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalScanned = scanHistory.size
    val compliantCount = scanHistory.count { it.overallStatus == CheckStatus.PASS }
    val needingReviewCount = scanHistory.count { it.overallStatus != CheckStatus.PASS }

    val totalPassedChecks = scanHistory.sumOf { it.passedCount }
    val totalFailedChecks = scanHistory.sumOf { it.failedCount }
    val totalReviewChecks = scanHistory.sumOf { it.reviewCount }

    val monthlySummary = remember(scanHistory) {
        MonthlyComplianceAnalytics.summarizeLastMonth(scanHistory)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App Header with Logo & Name
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LabelGuardBrandLogo(size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispWhite
                        )
                        Text(
                            text = "Legal Metrology & Food Label Compliance",
                            style = MaterialTheme.typography.bodySmall,
                            color = TealBright
                        )
                    }
                    Surface(
                        color = TealContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "PROTOTYPE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Welcome & Primary Scan Product CTA Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        NavySurfaceElevated,
                                        NavySurface,
                                        Color(0xFF0B2838)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "Inspect Food Labels in Seconds",
                                style = MaterialTheme.typography.headlineMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "Capture front, back, and side packaging to extract Legal Metrology declarations with ML Kit OCR & Groq AI and cross-check food additives.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftWhite
                            )

                            Button(
                                onClick = onNavigateToScanner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("home_scan_product_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TealPrimary,
                                    contentColor = TealOnPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.action_scan_product),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onTrySampleDemo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_sample_demo_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = EmeraldAccent
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_try_sample_demo),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 3 Metric Summary Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "Total Scanned",
                        value = totalScanned.toString(),
                        icon = Icons.Filled.DocumentScanner,
                        accent = TealBright,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = "Compliant",
                        value = compliantCount.toString(),
                        icon = Icons.Filled.CheckCircle,
                        accent = StatusPass,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = "Needs Review",
                        value = needingReviewCount.toString(),
                        icon = Icons.Filled.Warning,
                        accent = StatusReview,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Past-Month Compliant vs Non-Compliant Dashboard Chart
            item {
                MonthlyComplianceDashboardCard(
                    summary = monthlySummary,
                    onScanProduct = onNavigateToScanner
                )
            }

            // Personal Allergen Watchlist Quick Card
            item {
                AllergenWatchlistSummaryCard(
                    userAllergens = userAllergens,
                    onManageClick = onOpenAllergenManager
                )
            }

            // Compliance Breakdown Chart Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        val totalChecks = totalPassedChecks + totalFailedChecks + totalReviewChecks
                        val passRate = if (totalChecks > 0) {
                            "${(totalPassedChecks * 100) / totalChecks}%"
                        } else {
                            "—"
                        }

                        ComplianceDonutChart(
                            passed = totalPassedChecks,
                            failed = totalFailedChecks,
                            review = totalReviewChecks,
                            centerLabel = passRate,
                            centerSubtitle = if (totalChecks > 0) "PASS RATE" else "NO SCANS",
                            chartSize = 114.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Rule Check Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = if (totalChecks > 0) {
                                    "Across $totalScanned saved product inspection(s)"
                                } else {
                                    "Scan a product or run the Sample Biscuit Demo to populate metrics"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                            ChartLegendDot(color = StatusPass, label = "Passed", count = totalPassedChecks)
                            ChartLegendDot(color = StatusReview, label = "Needs Review", count = totalReviewChecks)
                            ChartLegendDot(color = StatusFail, label = "Failed", count = totalFailedChecks)
                        }
                    }
                }
            }

            // Recent Scan History Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Scan History",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )
                    if (scanHistory.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onViewAllHistory)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge,
                                color = TealBright
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "View all scan history",
                                tint = TealBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (scanHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = TealBright,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No scans saved yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "Tap Scan Product to photograph or upload a food label, or try the Sample Biscuit Demo to explore PASS, FAIL, and NEEDS REVIEW results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            } else {
                items(scanHistory.take(5), key = { it.id }) { report ->
                    val allergenCount = remember(report.id, report.extractedData.ingredientsList.value, userAllergens) {
                        AllergenScreener.screen(
                            ingredientsText = report.extractedData.ingredientsList.normalizedValue(),
                            userAllergens = userAllergens
                        ).size
                    }
                    RecentScanCard(
                        report = report,
                        matchedAllergenCount = allergenCount,
                        onClick = { onOpenReport(report.id) }
                    )
                }
            }

            item {
                AcademicDisclaimerBanner(
                    text = stringResource(R.string.disclaimer_short)
                )
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentScanCard(
    report: ScanReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    matchedAllergenCount: Int = 0
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(
            1.dp,
            if (matchedAllergenCount > 0) com.example.ui.theme.StatusFailBorder else NavyBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PackagingImageThumbnail(
                imagePath = report.primaryImagePath,
                contentDescription = report.productName,
                modifier = Modifier.size(62.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = report.productName,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (report.isSampleDemo) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (matchedAllergenCount > 0) {
                        Surface(
                            color = com.example.ui.theme.StatusFailBg,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, com.example.ui.theme.StatusFailBorder)
                        ) {
                            Text(
                                text = "ALLERGEN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusFail,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatScanTimestamp(report.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Text(
                    text = "${report.passedCount} Pass • ${report.failedCount} Fail • ${report.reviewCount} Review",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftWhite
                )
            }

            ComplianceStatusBadge(status = report.overallStatus)
        }
    }
}
