package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ScanReport
import com.example.share.ReportShareHelper
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassBg
import com.example.ui.theme.StatusPassBorder
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch

@Composable
fun ShareReportDialog(
    report: ScanReport,
    onDismiss: () -> Unit,
    userAllergens: List<String> = emptyList()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var isPreparingCard by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        titleContentColor = CrispWhite,
        textContentColor = SoftWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = TealBright,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Share Compliance Report",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = report.productName,
                                style = MaterialTheme.typography.titleSmall,
                                color = CrispWhite
                            )
                            Text(
                                text = "${report.passedCount} Pass • ${report.reviewCount} Review • ${report.failedCount} Fail",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                        ComplianceStatusBadge(status = report.overallStatus)
                    }
                }

                if (copiedFeedback) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = StatusPassBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StatusPassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = StatusPass,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Full compliance report copied to clipboard",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusPass
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.StatusFail
                    )
                }

                ShareOptionTile(
                    title = "Visual Report Card (Image + Text)",
                    subtitle = "Generates a branded compliance card for WhatsApp, Instagram, Telegram, or X.",
                    icon = Icons.Filled.Image,
                    accent = EmeraldAccent,
                    isLoading = isPreparingCard,
                    testTag = "share_image_card_button",
                    onClick = {
                        if (isPreparingCard) return@ShareOptionTile
                        scope.launch {
                            isPreparingCard = true
                            errorMessage = null
                            val launched = ReportShareHelper.shareAsImageCard(context, report, userAllergens)
                            isPreparingCard = false
                            if (launched) {
                                onDismiss()
                            } else {
                                errorMessage = "No compatible sharing app found for image cards on this device."
                            }
                        }
                    }
                )

                ShareOptionTile(
                    title = "Formatted Text Summary",
                    subtitle = "Shares concise findings and additive alerts via Messaging, SMS, or Email.",
                    icon = Icons.Filled.ChatBubbleOutline,
                    accent = TealBright,
                    isLoading = false,
                    testTag = "share_text_summary_button",
                    onClick = {
                        val launched = ReportShareHelper.shareAsText(context, report, userAllergens)
                        if (launched) {
                            onDismiss()
                        } else {
                            errorMessage = "No messaging or email app available to receive shared text."
                        }
                    }
                )

                ShareOptionTile(
                    title = "Copy Full Report Text",
                    subtitle = "Copies all 10 extracted fields, rule checklist, and additive notes.",
                    icon = Icons.Filled.ContentCopy,
                    accent = SoftWhite,
                    isLoading = false,
                    testTag = "share_copy_text_button",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(report.toSummaryText(userAllergens)))
                        copiedFeedback = true
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TealBright)
            }
        }
    )
}

@Composable
private fun ShareOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isLoading: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = NavyDeep,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = TealContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = TealBright,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = CrispWhite
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }
    }
}
