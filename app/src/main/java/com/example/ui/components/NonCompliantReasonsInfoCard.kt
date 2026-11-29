package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusReview
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary

data class NonCompliantReasonItem(
    val ruleReference: String,
    val title: String,
    val explanation: String
)

internal val commonLegalMetrologyNonCompliantReasons = listOf(
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(a)",
        title = "Incomplete Manufacturer / Packer Details",
        explanation = "Brand name appears without the legal name and complete registered postal address (including city and PIN code)."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(b)",
        title = "Missing Generic / Common Product Name",
        explanation = "Only a trademark or fancy brand title is printed without clearly stating the generic commodity name (e.g., Butter Biscuits)."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(c) & Rule 11",
        title = "Non-Standard or Missing Net Quantity",
        explanation = "Net weight, volume, or count is missing or uses non-metric units instead of standard metric symbols (g, kg, ml, L, Nos)."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(e)",
        title = "Incomplete MRP Declaration",
        explanation = "Retail price lacks currency indicator (₹ / Rs.) or omits the mandatory \"Inclusive of all taxes\" wording."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(d), 6(1)(da) & FSSAI",
        title = "Missing or Unreadable Mfg / Expiry Dates",
        explanation = "Month and year of manufacture/packing or Best Before / Use By date is absent, cropped, or smudged on inkjet stamps."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(2)",
        title = "Missing Consumer Care Contact",
        explanation = "Consumer grievance helpline phone number, email address, or customer care address is absent or incomplete."
    ),
    NonCompliantReasonItem(
        ruleReference = "LM(PC) Rule 6(1)(f) & 6(10)",
        title = "Missing Country of Origin",
        explanation = "Imported packaged goods omit the Country of Origin declaration or importer details required for retail and e-commerce."
    )
)

@Composable
fun NonCompliantReasonsInfoCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("non_compliant_info_card"),
        shape = RoundedCornerShape(18.dp),
        color = NavySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) TealPrimary.copy(alpha = 0.65f) else NavyBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onToggleExpanded)
                    .padding(14.dp)
                    .testTag("non_compliant_info_toggle_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = TealContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.cd_non_compliant_info),
                            tint = TealBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.results_non_compliant_guide_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispWhite
                    )
                    Text(
                        text = stringResource(R.string.results_non_compliant_guide_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse Legal Metrology guide" else "Expand Legal Metrology guide",
                    tint = TealBright,
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    commonLegalMetrologyNonCompliantReasons.forEach { reason ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = NavyDeep,
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Gavel,
                                        contentDescription = null,
                                        tint = StatusReview,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = reason.ruleReference,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TealBright
                                    )
                                }
                                Text(
                                    text = reason.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CrispWhite
                                )
                                Text(
                                    text = reason.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
