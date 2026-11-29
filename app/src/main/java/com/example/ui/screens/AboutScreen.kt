package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.IngredientAnalyzer
import com.example.ui.components.AcademicDisclaimerBanner
import com.example.ui.components.LabelGuardBrandLogo
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusReview
import com.example.ui.theme.StatusReviewBg
import com.example.ui.theme.StatusReviewBorder
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier
) {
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
            // Project Header Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LabelGuardBrandLogo(size = 52.dp)
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "Final-Year Capstone Project",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TealBright
                                )
                            }
                        }
                        Text(
                            text = "LabelGuard AI is a mobile-first Legal Metrology and Food Label Compliance Scanner built to assist students, researchers, quality auditors, and consumers in inspecting mandatory packaged food declarations and cross-checking food additives.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftWhite
                        )
                    }
                }
            }

            // How It Works Section
            item {
                Text(
                    text = "How the Application Works",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorkflowStepCard(
                        stepNumber = "01",
                        title = "Multi-Angle Label Capture",
                        description = "Capture Front, Back, and Side packaging photos using your camera or upload from the gallery via the zero-permission Android Photo Picker.",
                        icon = Icons.Filled.CameraAlt
                    )
                    WorkflowStepCard(
                        stepNumber = "02",
                        title = "ML Kit OCR & Groq Structuring",
                        description = "On-device Google ML Kit OCR reads label text and Groq (openai/gpt-oss-20b) structures 10 label fields into strict JSON—never inventing missing values or making legal verdicts.",
                        icon = Icons.Filled.AutoAwesome
                    )
                    WorkflowStepCard(
                        stepNumber = "03",
                        title = "Human Verification & Editing",
                        description = "Inspect extracted values, review low-confidence or missing declarations, and edit any field before running the rule engine.",
                        icon = Icons.Filled.EditNote
                    )
                    WorkflowStepCard(
                        stepNumber = "04",
                        title = "Deterministic Compliance & Additives",
                        description = "A transparent rule-based Legal Metrology engine outputs PASS, FAIL, or NEEDS REVIEW per rule, while the Ingredient Analyser checks additives against India, EU, and US demo data.",
                        icon = Icons.AutoMirrored.Filled.FactCheck
                    )
                }
            }

            // Sample Additive Reference Notice
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Ingredient & Additive Dataset Scope",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                        }
                        Text(
                            text = IngredientAnalyzer.SAMPLE_DATASET_NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                        val context = LocalContext.current
                        val additiveCount = IngredientAnalyzer.getDatabase(context).size
                        Text(
                            text = "Includes $additiveCount common food additives stored in a local JSON database (including Potassium bromate INS 924 and Titanium dioxide INS 171 / E171) with health concern flags, source notes, and last-verified dates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            }

            // Legal & Academic Disclaimer
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = StatusReviewBg,
                    border = BorderStroke(1.dp, StatusReviewBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = StatusReview,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Academic Prototype Disclaimer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusReview
                            )
                        }
                        Text(
                            text = stringResource(R.string.disclaimer_full),
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite
                        )
                    }
                }
            }

            item {
                AcademicDisclaimerBanner(
                    text = "Local Storage: All scan history and packaging snapshots are stored privately on your device using Room SQLite."
                )
            }
        }
    }
}

@Composable
private fun WorkflowStepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = TealContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = TealBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = NavySurfaceElevated,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "STEP $stepNumber",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealBright,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispWhite
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }
    }
}
