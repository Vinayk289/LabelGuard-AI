package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MonthlyComplianceSummary
import com.example.domain.WeeklyComplianceBucket
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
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
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPassBorder
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import kotlin.math.max

@Composable
fun MonthlyComplianceDashboardCard(
    summary: MonthlyComplianceSummary,
    onScanProduct: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_compliance_dashboard_card"),
        shape = RoundedCornerShape(20.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with title + 30-day badge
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TealContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = TealBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_monthly_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CrispWhite
                        )
                        Text(
                            text = stringResource(R.string.dashboard_monthly_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }

                Surface(
                    color = NavySurfaceElevated,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = TealBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "30 DAYS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TealBright
                        )
                    }
                }
            }

            // Compliant vs Non-Compliant KPI tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthlyOutcomePill(
                    label = stringResource(R.string.dashboard_label_compliant),
                    subtitle = "All rules passed",
                    count = summary.compliantCount,
                    total = summary.totalCount,
                    accent = StatusPass,
                    containerColor = StatusPassBg,
                    borderColor = StatusPassBorder,
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("monthly_compliant_count")
                )
                MonthlyOutcomePill(
                    label = stringResource(R.string.dashboard_label_non_compliant),
                    subtitle = "Failed or review",
                    count = summary.nonCompliantCount,
                    total = summary.totalCount,
                    accent = StatusFail,
                    containerColor = StatusFailBg,
                    borderColor = StatusFailBorder,
                    icon = Icons.Filled.Error,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("monthly_non_compliant_count")
                )
            }

            if (summary.totalCount == 0) {
                // Empty state for past 30 days
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, NavyBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_monthly_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite
                        )
                        Text(
                            text = stringResource(R.string.dashboard_monthly_empty_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = onScanProduct,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("monthly_dashboard_scan_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TealPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                        ) {
                            Text(stringResource(R.string.action_scan_product))
                        }
                    }
                }
            } else {
                // Proportional split bar
                MonthlyComplianceSplitBar(
                    compliantCount = summary.compliantCount,
                    nonCompliantCount = summary.nonCompliantCount,
                    compliantPercent = summary.compliantPercent
                )

                // Grouped bar chart over the past 4 weeks
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_compliance_chart"),
                    shape = RoundedCornerShape(14.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, NavyBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Weekly Scan Trend",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftWhite
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                LegendChip(color = StatusPass, label = "Compliant")
                                LegendChip(color = StatusFail, label = "Non-Compliant")
                            }
                        }

                        MonthlyGroupedBarChart(
                            buckets = summary.weeklyBuckets,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyOutcomePill(
    label: String,
    subtitle: String,
    count: Int,
    total: Int,
    accent: Color,
    containerColor: Color,
    borderColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val shareText = if (total > 0) "${(count * 100) / total}%" else "—"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = shareText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = CrispWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthlyComplianceSplitBar(
    compliantCount: Int,
    nonCompliantCount: Int,
    compliantPercent: Int
) {
    val total = (compliantCount + nonCompliantCount).coerceAtLeast(1)
    val targetRatio = compliantCount.toFloat() / total.toFloat()
    val animatedCompliantRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "monthlySplitRatio"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Past-Month Compliance Rate",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted
            )
            Text(
                text = "$compliantPercent% compliant ($total total)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(StatusFail.copy(alpha = 0.85f))
        ) {
            if (animatedCompliantRatio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedCompliantRatio.coerceIn(0f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(EmeraldAccent, StatusPass)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun MonthlyGroupedBarChart(
    buckets: List<WeeklyComplianceBucket>,
    modifier: Modifier = Modifier
) {
    val maxBucketValue = buckets.maxOfOrNull { max(it.compliantCount, it.nonCompliantCount) } ?: 1
    val scaleMax = max(maxBucketValue, 1)

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "barGrowProgress"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Count indicators above each bar pair
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            buckets.forEach { bucket ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = bucket.compliantCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (bucket.compliantCount > 0) StatusPass else SlateDim
                    )
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateDim
                    )
                    Text(
                        text = bucket.nonCompliantCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (bucket.nonCompliantCount > 0) StatusFail else SlateDim
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Responsive Canvas bar plot
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val chartWidth = size.width
            val chartHeight = size.height
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Subtle horizontal reference gridlines (top, mid, baseline)
            listOf(0.15f, 0.55f).forEach { fraction ->
                val y = chartHeight * fraction
                drawLine(
                    color = NavyBorderSubtle,
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 2f,
                    pathEffect = dashEffect
                )
            }
            drawLine(
                color = NavyBorder,
                start = Offset(0f, chartHeight - 2f),
                end = Offset(chartWidth, chartHeight - 2f),
                strokeWidth = 2f
            )

            if (buckets.isNotEmpty()) {
                val groupWidth = chartWidth / buckets.size.toFloat()
                val usableHeight = chartHeight - 8f
                val barWidth = (groupWidth * 0.22f).coerceIn(14f, 34f)
                val barGap = (groupWidth * 0.08f).coerceIn(6f, 16f)
                val corner = CornerRadius(8f, 8f)

                buckets.forEachIndexed { idx, bucket ->
                    val centerX = groupWidth * idx + groupWidth / 2f
                    val compliantX = centerX - barGap / 2f - barWidth
                    val nonCompliantX = centerX + barGap / 2f

                    val compliantHeight = if (bucket.compliantCount > 0) {
                        ((bucket.compliantCount.toFloat() / scaleMax.toFloat()) * usableHeight * animatedProgress)
                            .coerceAtLeast(10f)
                    } else {
                        4f
                    }
                    val nonCompliantHeight = if (bucket.nonCompliantCount > 0) {
                        ((bucket.nonCompliantCount.toFloat() / scaleMax.toFloat()) * usableHeight * animatedProgress)
                            .coerceAtLeast(10f)
                    } else {
                        4f
                    }

                    // Compliant bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (bucket.compliantCount > 0) {
                                listOf(EmeraldAccent, StatusPass)
                            } else {
                                listOf(NavySurfaceElevated, NavySurfaceElevated)
                            }
                        ),
                        topLeft = Offset(compliantX, chartHeight - compliantHeight - 2f),
                        size = Size(barWidth, compliantHeight),
                        cornerRadius = corner
                    )

                    // Non-compliant bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (bucket.nonCompliantCount > 0) {
                                listOf(StatusFail, StatusFail.copy(alpha = 0.72f))
                            } else {
                                listOf(NavySurfaceElevated, NavySurfaceElevated)
                            }
                        ),
                        topLeft = Offset(nonCompliantX, chartHeight - nonCompliantHeight - 2f),
                        size = Size(barWidth, nonCompliantHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        // Week & date-range labels aligned under each bar group
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            buckets.forEach { bucket ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispWhite,
                        maxLines = 1
                    )
                    Text(
                        text = bucket.dateRangeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted
        )
    }
}
