package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PackagingSlot
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.StatusFail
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
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HowToScanOverlay(
    showDontShowAgainOption: Boolean,
    onDismiss: (dontShowAgain: Boolean) -> Unit,
    onStartLiveCamera: (dontShowAgain: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    var dontShowAgain by remember { mutableStateOf(true) }

    BackHandler { onDismiss(dontShowAgain) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid.copy(alpha = 0.88f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "HOW TO SCAN • ${pagerState.currentPage + 1}/4",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { onDismiss(dontShowAgain) },
                            modifier = Modifier.testTag("guide_skip_button")
                        ) {
                            Text("Skip", color = SlateMuted)
                        }
                        IconButton(
                            onClick = { onDismiss(dontShowAgain) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("guide_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close How to Scan guide",
                                tint = CrispWhite
                            )
                        }
                    }
                }

                // Interactive Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (page) {
                            0 -> AngleGuidancePage()
                            1 -> LightingGlarePage()
                            2 -> MultiSidePackagingPage()
                            3 -> FocusReadinessPage()
                        }
                    }
                }

                // Page Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val selected = idx == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (selected) 24.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "dotWidth"
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) TealBright else NavyBorder,
                            label = "dotColor"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }

                if (showDontShowAgainOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { dontShowAgain = !dontShowAgain }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = TealPrimary,
                                checkmarkColor = TealOnPrimary,
                                uncheckedColor = SlateMuted
                            )
                        )
                        Text(
                            text = "Don't show automatically next time",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                    }
                }

                // Bottom Navigation Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guide_prev_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NavyBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back")
                        }
                    }

                    if (pagerState.currentPage < 3) {
                        Button(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guide_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealPrimary,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Text("Next Tip", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = { onStartLiveCamera(dontShowAgain) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guide_start_camera_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Scanning", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AngleGuidancePage() {
    var tiltDegrees by remember { mutableFloatStateOf(0f) }
    val animatedTilt by animateFloatAsState(targetValue = tiltDegrees, label = "tiltAngle")
    val isGoodAngle = abs(tiltDegrees) <= 15f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Rotate90DegreesCcw, contentDescription = null, tint = TealBright)
        Text(
            text = "1. Hold Phone Parallel to Label",
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite
        )
    }

    Text(
        text = "Drag the tilt slider to test how camera angle affects label readability. Keep the phone flat and parallel (within ±15°) so MRP and date stamps stay sharp.",
        style = MaterialTheme.typography.bodySmall,
        color = SoftWhite
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavyDeep,
        border = BorderStroke(1.dp, if (isGoodAngle) StatusPassBorder else StatusReviewBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Flat food label card below
                    drawRoundRect(
                        color = Color(0xFF1A3152),
                        topLeft = Offset(center.x - 95f, size.height - 46f),
                        size = Size(190f, 24f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Dashed ideal alignment line
                    drawLine(
                        color = TealPrimary.copy(alpha = 0.45f),
                        start = Offset(center.x, 18f),
                        end = Offset(center.x, size.height - 48f),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                    // Phone device rotating with tilt
                    rotate(degrees = animatedTilt, pivot = Offset(center.x, 42f)) {
                        drawRoundRect(
                            color = if (isGoodAngle) StatusPass else StatusReview,
                            topLeft = Offset(center.x - 54f, 30f),
                            size = Size(108f, 22f),
                            cornerRadius = CornerRadius(8f, 8f),
                            style = Stroke(width = 5f)
                        )
                        drawCircle(
                            color = TealBright,
                            radius = 5f,
                            center = Offset(center.x, 41f)
                        )
                    }
                }
            }

            Slider(
                value = tiltDegrees,
                onValueChange = { tiltDegrees = it },
                valueRange = -45f..45f,
                colors = SliderDefaults.colors(
                    thumbColor = if (isGoodAngle) StatusPass else StatusReview,
                    activeTrackColor = if (isGoodAngle) StatusPass else StatusReview,
                    inactiveTrackColor = NavySurfaceElevated
                )
            )

            Surface(
                color = if (isGoodAngle) StatusPassBg else StatusReviewBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isGoodAngle) StatusPassBorder else StatusReviewBorder)
            ) {
                Text(
                    text = if (isGoodAngle) {
                        "Tilt ${tiltDegrees.toInt()}° — Optimal Parallel Alignment! All characters stay crisp."
                    } else {
                        "Tilt ${tiltDegrees.toInt()}° — Skewed Perspective! Small dates & INS codes may blur."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGoodAngle) StatusPass else StatusReview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                )
            }
        }
    }
}

private enum class LightingPreset(
    val label: String,
    val badge: String,
    val isRecommended: Boolean,
    val guidance: String
) {
    DAYLIGHT("Indirect Daylight", "BEST", true, "Soft natural or overhead light eliminates harsh shadows across wrinkled pouches."),
    FOIL_GLARE("Glossy Foil Glare", "AVOID", false, "Direct overhead bulbs create white hotspots over MRP and ingredients. Tilt slightly ~10° off the reflection."),
    DIM_TORCH("Dim Shelf + Torch", "TIP", true, "In low light, tap the Flash/Torch icon in Live Cam and hold steady for 1 second.")
}

@Composable
private fun LightingGlarePage() {
    var selectedPreset by remember { mutableStateOf(LightingPreset.DAYLIGHT) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.LightMode, contentDescription = null, tint = TealBright)
        Text(
            text = "2. Control Lighting & Foil Glare",
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite
        )
    }

    Text(
        text = "Tap each lighting scenario below to see how glossy wrappers react and how to keep label text readable.",
        style = MaterialTheme.typography.bodySmall,
        color = SoftWhite
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LightingPreset.entries.forEach { preset ->
            val selected = preset == selectedPreset
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { selectedPreset = preset },
                color = if (selected) TealContainer else NavyDeep,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) TealBright else NavyBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when (preset) {
                            LightingPreset.DAYLIGHT -> Icons.Filled.WbSunny
                            LightingPreset.FOIL_GLARE -> Icons.Filled.LightMode
                            LightingPreset.DIM_TORCH -> Icons.Filled.FlashOn
                        },
                        contentDescription = preset.label,
                        tint = if (selected) TealBright else SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) CrispWhite else SlateMuted
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavyDeep,
        border = BorderStroke(1.dp, if (selectedPreset.isRecommended) StatusPassBorder else StatusFail)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (selectedPreset) {
                            LightingPreset.DAYLIGHT -> Brush.linearGradient(
                                listOf(Color(0xFF132A46), Color(0xFF1A3A5C))
                            )
                            LightingPreset.FOIL_GLARE -> Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.85f), Color(0xFF152942)),
                                center = Offset(240f, 90f),
                                radius = 190f
                            )
                            LightingPreset.DIM_TORCH -> Brush.radialGradient(
                                colors = listOf(TealPrimary.copy(alpha = 0.35f), Color(0xFF070F1B)),
                                center = Offset(260f, 110f),
                                radius = 240f
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MRP ₹30.00 • NET WT 150 g",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedPreset == LightingPreset.FOIL_GLARE) Color.White.copy(alpha = 0.28f) else CrispWhite
                    )
                    Text(
                        text = "Ingredients: Wheat flour, Butter, INS 322",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedPreset == LightingPreset.FOIL_GLARE) Color.White.copy(alpha = 0.25f) else SoftWhite
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (selectedPreset.isRecommended) StatusPassBg else StatusReviewBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = selectedPreset.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedPreset.isRecommended) StatusPass else StatusReview,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = selectedPreset.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite
                )
            }
        }
    }
}

@Composable
private fun MultiSidePackagingPage() {
    var selectedSlot by remember { mutableStateOf(PackagingSlot.FRONT) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.ViewInAr, contentDescription = null, tint = TealBright)
        Text(
            text = "3. Capture Front, Back & Side",
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite
        )
    }

    Text(
        text = "Legal Metrology declarations are spread across multiple faces of a package. Tap each face to preview what OCR & Groq extract:",
        style = MaterialTheme.typography.bodySmall,
        color = SoftWhite
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PackagingSlot.entries.forEach { slot ->
            val selected = slot == selectedSlot
            val targets = when (slot) {
                PackagingSlot.FRONT -> "Brand identity, Generic Product Name (e.g. Butter Biscuits), and Net Quantity (e.g. 150 g)."
                PackagingSlot.BACK -> "Full Ingredients List (INS/E numbers), Manufacturer Name & Registered Address, Country of Origin."
                PackagingSlot.SIDE -> "Inkjet-printed MRP (incl. of all taxes), Manufacturing / Packing Date, Best Before date, Consumer Care details."
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { selectedSlot = slot },
                color = if (selected) TealContainer else NavyDeep,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (selected) TealBright else NavyBorder)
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
                        Text(
                            text = slot.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) TealBright else CrispWhite
                        )
                        Text(
                            text = if (selected) "SELECTED" else "TAP TO INSPECT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) EmeraldAccent else SlateMuted
                        )
                    }
                    Text(
                        text = targets,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) CrispWhite else SlateMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusReadinessPage() {
    val checklistItems = remember {
        listOf(
            "Flatten crinkled pouches so text is not folded or hidden",
            "Tap the live CameraX preview to lock focus on fine print",
            "Keep all 4 label corners inside the teal framing reticle",
            "Capture a separate close-up if MRP or date ink is faint"
        )
    }
    val checkedStates = remember { mutableStateListOf(true, false, false, false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldAccent)
        Text(
            text = "4. Pre-Capture Focus Checklist",
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite
        )
    }

    Text(
        text = "Tap items below as a quick pre-scan check. Sharp photos prevent false FAIL or NEEDS REVIEW flags.",
        style = MaterialTheme.typography.bodySmall,
        color = SoftWhite
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        checklistItems.forEachIndexed { index, itemText ->
            val checked = checkedStates[index]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { checkedStates[index] = !checked },
                color = if (checked) StatusPassBg else NavyDeep,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (checked) StatusPassBorder else NavyBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (checked) "Checked" else "Unchecked",
                        tint = if (checked) StatusPass else SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = itemText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (checked) CrispWhite else SoftWhite
                    )
                }
            }
        }
    }
}
