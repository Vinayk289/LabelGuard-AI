package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary

enum class CoachMarkTargetKey {
    RETICLE_ALIGNMENT,
    SLOT_SELECTOR,
    LIGHTING_AND_FOCUS,
    CAPTURE_SHUTTER
}

data class OcrCoachMarkStep(
    val targetKey: CoachMarkTargetKey,
    val badge: String,
    val title: String,
    val description: String,
    val proTip: String,
    val icon: ImageVector,
    val isCircularSpotlight: Boolean = false
)

internal val ocrCoachMarkSteps = listOf(
    OcrCoachMarkStep(
        targetKey = CoachMarkTargetKey.RETICLE_ALIGNMENT,
        badge = "POSITIONING",
        title = "Fill & Level the Scan Frame",
        description = "Center the food label flat inside the teal brackets so all margins stay visible. Avoid tilting beyond 10° so ML Kit OCR reads every line cleanly.",
        proTip = "Hold 15–25 cm away so tiny MRP and ingredient text stays razor-sharp.",
        icon = Icons.Filled.CropFree
    ),
    OcrCoachMarkStep(
        targetKey = CoachMarkTargetKey.SLOT_SELECTOR,
        badge = "LABEL FACES",
        title = "Tag Front, Back & Side Faces",
        description = "Tap the matching face before snapping: Front (Product Name & Net Weight), Back (Ingredients & Address), and Side (MRP, Mfg/Expiry Dates).",
        proTip = "Multi-face tagging lets Groq map every declaration accurately.",
        icon = Icons.Filled.ViewCarousel
    ),
    OcrCoachMarkStep(
        targetKey = CoachMarkTargetKey.LIGHTING_AND_FOCUS,
        badge = "LIGHTING & FOCUS",
        title = "Eliminate Glare & Lock Focus",
        description = "Tap directly on small print inside the preview to lock macro focus. In dim areas, toggle the flash torch—or tilt slightly off-axis to cut foil glare.",
        proTip = "Even lighting prevents washed-out inkjet batch and expiry stamps.",
        icon = Icons.Filled.FlashOn
    ),
    OcrCoachMarkStep(
        targetKey = CoachMarkTargetKey.CAPTURE_SHUTTER,
        badge = "CAPTURE",
        title = "Hold Steady & Capture",
        description = "Once the text inside the brackets looks sharp and glare-free, tap the green shutter button to run on-device OCR extraction.",
        proTip = "You can replay these Coach Marks anytime from the top bar.",
        icon = Icons.Filled.CenterFocusStrong,
        isCircularSpotlight = true
    )
)

@Composable
fun OcrCoachMarkOverlay(
    targetBounds: Map<CoachMarkTargetKey, Rect>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val currentStep = ocrCoachMarkSteps[stepIndex]

    BackHandler { onDismiss() }

    val infiniteTransition = rememberInfiniteTransition(label = "coachPulse")
    val pulseExpansion by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseExpansion"
    )

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* Intercept background touches while tutorial is open */ }
            .testTag("ocr_coach_mark_overlay")
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val paddingPx = with(density) { 8.dp.toPx() }

        val fallbackRect = remember(containerWidthPx, containerHeightPx) {
            val w = containerWidthPx * 0.78f
            val h = containerHeightPx * 0.34f
            Rect(
                left = (containerWidthPx - w) / 2f,
                top = (containerHeightPx - h) / 2f,
                right = (containerWidthPx + w) / 2f,
                bottom = (containerHeightPx + h) / 2f
            )
        }

        val rawRect = targetBounds[currentStep.targetKey]?.takeIf { !it.isEmpty } ?: fallbackRect
        val paddedTargetRect = Rect(
            left = (rawRect.left - paddingPx).coerceAtLeast(0f),
            top = (rawRect.top - paddingPx).coerceAtLeast(0f),
            right = (rawRect.right + paddingPx).coerceAtMost(containerWidthPx),
            bottom = (rawRect.bottom + paddingPx).coerceAtMost(containerHeightPx)
        )

        val animatedRect by animateRectAsState(
            targetValue = paddedTargetRect,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "spotlightBounds"
        )

        // Dimmed scrim with transparent spotlight hole
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = NavyVoid.copy(alpha = 0.78f))

            val cornerRadiusPx = if (currentStep.isCircularSpotlight) {
                animatedRect.maxDimension / 2f
            } else {
                18.dp.toPx()
            }

            drawRoundRect(
                color = androidx.compose.ui.graphics.Color.Transparent,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                blendMode = BlendMode.Clear
            )

            // Crisp glowing teal ring around spotlight
            drawRoundRect(
                color = TealBright,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                style = Stroke(width = 3.dp.toPx())
            )

            // Subtle pulsing outer halo
            drawRoundRect(
                color = EmeraldAccent.copy(alpha = 0.45f),
                topLeft = Offset(animatedRect.left - pulseExpansion, animatedRect.top - pulseExpansion),
                size = Size(
                    animatedRect.width + pulseExpansion * 2f,
                    animatedRect.height + pulseExpansion * 2f
                ),
                cornerRadius = CornerRadius(cornerRadiusPx + pulseExpansion, cornerRadiusPx + pulseExpansion),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }

        // Place callout card in the opposite vertical half so it never hides the spotlight target
        val targetCenterY = animatedRect.center.y
        val placeCalloutAtBottom = targetCenterY < containerHeightPx * 0.54f
        val calloutAlignment = if (placeCalloutAtBottom) Alignment.BottomCenter else Alignment.TopCenter
        val calloutTopPadding = if (placeCalloutAtBottom) 16.dp else 24.dp
        val calloutBottomPadding = if (placeCalloutAtBottom) 24.dp else 16.dp

        Surface(
            modifier = Modifier
                .align(calloutAlignment)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = calloutTopPadding,
                    bottom = calloutBottomPadding
                )
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NavySurface,
            border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.8f)),
            shadowElevation = 10.dp
        ) {
            AnimatedContent(
                targetState = stepIndex,
                label = "coachMarkContent"
            ) { idx ->
                val step = ocrCoachMarkSteps[idx]
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "OCR COACH MARK ${idx + 1}/${ocrCoachMarkSteps.size} • ${step.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TealBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("coach_mark_skip_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip_tutorial),
                                style = MaterialTheme.typography.labelLarge,
                                color = SlateMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = step.title,
                                    tint = TealBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                    }

                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite
                    )

                    Surface(
                        color = NavyVoid.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Text(
                            text = "Tip: ${step.proTip}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (idx > 0) {
                            OutlinedButton(
                                onClick = { stepIndex = (stepIndex - 1).coerceAtLeast(0) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("coach_mark_back_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NavyBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftWhite)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Back")
                            }
                        }

                        val isLast = idx == ocrCoachMarkSteps.lastIndex
                        Button(
                            onClick = {
                                if (isLast) {
                                    onDismiss()
                                } else {
                                    stepIndex = idx + 1
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("coach_mark_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast) EmeraldAccent else TealPrimary,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Text(
                                text = if (isLast) "Start Scanning" else "Next Tip",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
