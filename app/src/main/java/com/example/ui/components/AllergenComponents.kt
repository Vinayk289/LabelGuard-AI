package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AllergenMatch
import com.example.domain.AllergenScreener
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

@Composable
fun AllergenWarningBanner(
    matches: List<AllergenMatch>,
    onManageAllergens: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (matches.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("allergen_warning_banner"),
        shape = RoundedCornerShape(18.dp),
        color = StatusFailBg,
        border = BorderStroke(2.dp, StatusFail)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = StatusFail.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusFailBorder)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "Allergen warning",
                        tint = StatusFail,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALLERGEN WARNING (${matches.size} MATCHED)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusFail
                    )
                    Text(
                        text = "Identified from your personal allergen watchlist during ingredient screening.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispWhite
                    )
                }
            }

            matches.forEach { match ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, StatusFailBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = StatusFail,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = match.userAllergen.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrispWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Detected in ingredient list",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusReview
                            )
                        }
                        Text(
                            text = "Matched text: ${match.matchedTokens.joinToString(", ") { "\"$it\"" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                    }
                }
            }

            if (onManageAllergens != null) {
                OutlinedButton(
                    onClick = onManageAllergens,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("allergen_warning_manage_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusFailBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_manage_allergens),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllergenWatchlistSummaryCard(
    userAllergens: List<String>,
    onManageClick: () -> Unit,
    modifier: Modifier = Modifier,
    matchedAllergens: List<AllergenMatch>? = null,
    hasIngredientText: Boolean = true
) {
    val hasMatches = !matchedAllergens.isNullOrEmpty()
    val cardBorder = when {
        hasMatches -> StatusFailBorder
        matchedAllergens != null && hasIngredientText && userAllergens.isNotEmpty() -> StatusPassBorder
        else -> NavyBorder
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("allergen_watchlist_summary_card"),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (hasMatches) StatusFailBg else TealContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasMatches) StatusFailBorder else TealPrimary.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(
                            imageVector = if (hasMatches) Icons.Filled.WarningAmber else Icons.Filled.HealthAndSafety,
                            contentDescription = null,
                            tint = if (hasMatches) StatusFail else TealBright,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.allergen_watchlist_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CrispWhite
                        )
                        Text(
                            text = when {
                                userAllergens.isEmpty() -> "No allergens configured — tap Customize to add"
                                matchedAllergens == null -> "${userAllergens.size} active filter(s) screened on scan"
                                !hasIngredientText -> "No ingredients extracted to screen against watchlist"
                                hasMatches -> "${matchedAllergens.size} watched allergen(s) detected!"
                                else -> "Clear — none of your ${userAllergens.size} watched allergen(s) detected"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                hasMatches -> StatusFail
                                matchedAllergens != null && hasIngredientText && userAllergens.isNotEmpty() -> StatusPass
                                else -> SlateMuted
                            }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onManageClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("manage_allergens_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealBright)
                ) {
                    Text(
                        text = if (userAllergens.isEmpty()) "Add" else "Customize",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (userAllergens.isNotEmpty()) {
                val matchedLowerSet = matchedAllergens?.map { it.userAllergen.lowercase() }?.toSet().orEmpty()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    userAllergens.forEach { allergen ->
                        val isTriggered = allergen.lowercase() in matchedLowerSet
                        Surface(
                            color = if (isTriggered) StatusFailBg else NavyDeep,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (isTriggered) StatusFail else NavyBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTriggered) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isTriggered) StatusFail else TealBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = allergen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isTriggered) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isTriggered) StatusFail else SoftWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageAllergensDialog(
    userAllergens: List<String>,
    onAddAllergen: (String) -> Unit,
    onRemoveAllergen: (String) -> Unit,
    onToggleAllergen: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    var customInput by remember { mutableStateOf("") }
    val activeLowerSet = remember(userAllergens) {
        userAllergens.map { it.lowercase() }.toSet()
    }

    fun submitCustomAllergen() {
        val cleaned = AllergenScreener.normalizeAllergenName(customInput)
        if (cleaned.isNotEmpty()) {
            onAddAllergen(cleaned)
            customInput = ""
        }
    }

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
                    imageVector = Icons.Filled.HealthAndSafety,
                    contentDescription = null,
                    tint = TealBright,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.allergen_watchlist_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add allergens or sensitivities (e.g., Peanuts, Dairy, Soy, Mustard). Any match triggers a highlighted alert during ingredient screening, including common derivatives like Butter or Whey for Dairy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("allergen_custom_input"),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.allergen_input_placeholder),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitCustomAllergen() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = NavyBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            cursorColor = TealBright,
                            focusedContainerColor = NavySurfaceElevated,
                            unfocusedContainerColor = NavyDeep
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = { submitCustomAllergen() },
                        enabled = customInput.isNotBlank(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("allergen_add_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealPrimary,
                            contentColor = TealOnPrimary,
                            disabledContainerColor = NavySurfaceElevated,
                            disabledContentColor = SlateDim
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add allergen", modifier = Modifier.size(18.dp))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "YOUR ACTIVE WATCHLIST (${userAllergens.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TealBright
                    )

                    if (userAllergens.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = NavyDeep,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text(
                                text = "No allergens selected. Tap a preset below or enter a custom allergen above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            userAllergens.forEach { allergen ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onRemoveAllergen(allergen) }
                                        .testTag("active_allergen_chip_${allergen.lowercase().replace(' ', '_')}"),
                                    color = StatusReviewBg,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, StatusReviewBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = allergen,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CrispWhite
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $allergen",
                                            tint = StatusReview,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "COMMON ALLERGEN PRESETS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlateMuted
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AllergenScreener.commonAllergenPresets.forEach { preset ->
                            val selected = preset.lowercase() in activeLowerSet
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleAllergen(preset) },
                                modifier = Modifier.testTag(
                                    "preset_allergen_chip_${preset.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                ),
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealContainer,
                                    selectedLabelColor = TealBright,
                                    selectedLeadingIconColor = TealBright,
                                    containerColor = NavyDeep,
                                    labelColor = SoftWhite
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = TealPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("allergen_dialog_done_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealPrimary,
                    contentColor = TealOnPrimary
                )
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onResetDefaults,
                modifier = Modifier.testTag("allergen_reset_defaults_button")
            ) {
                Text("Reset Defaults", color = SlateMuted)
            }
        }
    )
}
