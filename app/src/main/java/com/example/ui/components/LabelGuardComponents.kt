package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CheckStatus
import com.example.model.ConfidenceLevel
import com.example.model.RegulatoryStatus
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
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
import com.example.ui.theme.TealPrimary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LabelGuardBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(TealPrimary, EmeraldAccent)
                )
            )
            .border(1.dp, CrispWhite.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "LabelGuard AI Shield Logo",
            tint = Color(0xFF041718),
            modifier = Modifier.size(size * 0.62f)
        )
        Icon(
            imageVector = Icons.Filled.QrCodeScanner,
            contentDescription = null,
            tint = CrispWhite,
            modifier = Modifier.size(size * 0.30f)
        )
    }
}

@Composable
fun ComplianceStatusBadge(
    status: CheckStatus,
    modifier: Modifier = Modifier
) {
    val (bg, border, textCol, icon) = when (status) {
        CheckStatus.PASS -> Quad(StatusPassBg, StatusPassBorder, StatusPass, Icons.Filled.CheckCircle)
        CheckStatus.FAIL -> Quad(StatusFailBg, StatusFailBorder, StatusFail, Icons.Filled.Error)
        CheckStatus.NEEDS_REVIEW -> Quad(StatusReviewBg, StatusReviewBorder, StatusReview, Icons.Filled.Warning)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.displayLabel,
                tint = textCol,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textCol
            )
        }
    }
}

@Composable
fun ConfidenceBadge(
    confidence: ConfidenceLevel,
    modifier: Modifier = Modifier
) {
    val (bg, border, fg) = when (confidence) {
        ConfidenceLevel.HIGH -> Triple(StatusPassBg, StatusPassBorder, StatusPass)
        ConfidenceLevel.MEDIUM -> Triple(TealContainer, TealPrimary, TealBright)
        ConfidenceLevel.LOW -> Triple(StatusReviewBg, StatusReviewBorder, StatusReview)
        ConfidenceLevel.MISSING -> Triple(StatusFailBg, StatusFailBorder, StatusFail)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border.copy(alpha = 0.7f))
    ) {
        Text(
            text = confidence.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RegulatorySeverityBadge(
    jurisdiction: String,
    statusText: String,
    severity: RegulatoryStatus,
    modifier: Modifier = Modifier
) {
    val (bg, border, fg) = when (severity) {
        RegulatoryStatus.BANNED -> Triple(StatusFailBg, StatusFailBorder, StatusFail)
        RegulatoryStatus.RESTRICTED, RegulatoryStatus.NEEDS_REVIEW -> Triple(StatusReviewBg, StatusReviewBorder, StatusReview)
        RegulatoryStatus.APPROVED -> Triple(StatusPassBg, StatusPassBorder, StatusPass)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = jurisdiction.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ComplianceDonutChart(
    passed: Int,
    failed: Int,
    review: Int,
    centerLabel: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    chartSize: Dp = 128.dp
) {
    val total = (passed + failed + review).coerceAtLeast(1)
    val passTarget = passed.toFloat() / total.toFloat()
    val failTarget = failed.toFloat() / total.toFloat()
    val reviewTarget = review.toFloat() / total.toFloat()

    val passFraction by animateFloatAsState(
        targetValue = passTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "passSweep"
    )
    val failFraction by animateFloatAsState(
        targetValue = failTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "failSweep"
    )
    val reviewFraction by animateFloatAsState(
        targetValue = reviewTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "reviewSweep"
    )

    val hasData = (passed + failed + review) > 0

    Box(
        modifier = modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.14f
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Track ring
            drawArc(
                color = NavySurfaceElevated,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            if (hasData) {
                var currentAngle = -90f
                if (passFraction > 0f) {
                    val sweep = passFraction * 360f
                    drawArc(
                        color = StatusPass,
                        startAngle = currentAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    currentAngle += sweep
                }
                if (reviewFraction > 0f) {
                    val sweep = reviewFraction * 360f
                    drawArc(
                        color = StatusReview,
                        startAngle = currentAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    currentAngle += sweep
                }
                if (failFraction > 0f) {
                    val sweep = failFraction * 360f
                    drawArc(
                        color = StatusFail,
                        startAngle = currentAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
fun PackagingImageThumbnail(
    imagePath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurfaceElevated)
            .border(1.dp, NavyBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            imagePath == "sample://biscuit" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_sample_biscuit),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !imagePath.isNullOrBlank() -> {
                val model: Any = if (imagePath.startsWith("/")) File(imagePath) else imagePath
                AsyncImage(
                    model = model,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = contentDescription,
                    tint = SlateMuted,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun AcademicDisclaimerBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NavySurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Disclaimer information",
                tint = TealBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = SoftWhite
            )
        }
    }
}

@Composable
fun ChartLegendDot(
    color: Color,
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = CrispWhite
        )
    }
}

@Composable
fun OfflineStatusBanner(
    cachedCount: Int,
    showHistoryAction: Boolean,
    onViewHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_status_banner"),
        color = StatusReviewBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StatusReviewBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(StatusReview.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = "Device offline",
                    tint = StatusReview,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Offline Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusReview
                    )
                    Surface(
                        color = StatusReview.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$cachedCount CACHED",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "No internet connection. Live AI scanning is unavailable; only cached historical scans are available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite
                )
            }

            if (showHistoryAction) {
                TextButton(
                    onClick = onViewHistory,
                    modifier = Modifier.testTag("offline_view_history_button")
                ) {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StatusReview
                    )
                }
            }
        }
    }
}

fun formatScanTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
