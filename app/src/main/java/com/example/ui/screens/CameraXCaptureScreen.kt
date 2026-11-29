package com.example.ui.screens

import android.net.Uri
import android.util.Log
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.PackagingSlot
import com.example.ui.components.CoachMarkTargetKey
import com.example.ui.components.HowToScanOverlay
import com.example.ui.components.OcrCoachMarkOverlay
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusFail
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealOnPrimary
import com.example.ui.theme.TealPrimary
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

import kotlinx.coroutines.delay

private const val TAG = "CameraXCaptureView"

@Composable
fun CameraXCaptureView(
    initialSlot: PackagingSlot,
    onImageCaptured: (PackagingSlot, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    sequenceMode: Boolean = false,
    sequenceCount: Int = 0,
    onDoneSequence: () -> Unit = {},
    showCoachMarks: Boolean = false,
    onMaybeAutoShowCoachMarks: () -> Unit = {},
    onOpenCoachMarks: () -> Unit = {},
    onDismissCoachMarks: () -> Unit = {}
) {
    BackHandler(
        onBack = {
            when {
                showCoachMarks -> onDismissCoachMarks()
                sequenceMode && sequenceCount > 0 -> onDoneSequence()
                else -> onClose()
            }
        }
    )

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activeSlot by remember { mutableStateOf(initialSlot) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var showGuideOverlay by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var sequenceToast by remember { mutableStateOf<String?>(null) }
    var sequencePulseId by remember { mutableIntStateOf(0) }

    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var rawTargetBoundsInRoot by remember { mutableStateOf<Map<CoachMarkTargetKey, Rect>>(emptyMap()) }
    val coachTargetBounds = remember(rawTargetBoundsInRoot, rootOriginInRoot) {
        rawTargetBoundsInRoot.mapValues { (_, rect) ->
            rect.translate(-rootOriginInRoot.x, -rootOriginInRoot.y)
        }
    }

    LaunchedEffect(cameraError) {
        if (cameraError == null) {
            onMaybeAutoShowCoachMarks()
        }
    }

    LaunchedEffect(sequencePulseId) {
        if (sequencePulseId > 0) {
            delay(2_200L)
            sequenceToast = null
        }
    }

    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProvider?.unbindAll() }
            captureExecutor.shutdown()
        }
    }

    LaunchedEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    cameraProvider = future.get()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to get ProcessCameraProvider", e)
                    cameraError = e.localizedMessage ?: "Camera initialization failed on this device."
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    LaunchedEffect(cameraProvider, lensFacing, lifecycleOwner) {
        val provider = cameraProvider ?: return@LaunchedEffect
        try {
            provider.unbindAll()

            val backSelector = CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build()
            val frontSelector = CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                .build()

            val targetSelector = when {
                lensFacing == CameraSelector.LENS_FACING_BACK && provider.hasCamera(backSelector) -> backSelector
                lensFacing == CameraSelector.LENS_FACING_FRONT && provider.hasCamera(frontSelector) -> frontSelector
                provider.hasCamera(backSelector) -> backSelector
                provider.hasCamera(frontSelector) -> frontSelector
                else -> {
                    cameraError = "No camera hardware was detected on this device. Please use Gallery upload or Sample Biscuit Demo."
                    return@LaunchedEffect
                }
            }

            val preview = Preview.Builder().build().apply {
                surfaceProvider = previewView.surfaceProvider
            }

            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .apply {
                    previewView.display?.rotation?.let { setTargetRotation(it) }
                }
                .build()

            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                targetSelector,
                preview,
                capture
            )

            boundCamera = camera
            imageCapture = capture
            hasFlashUnit = camera.cameraInfo.hasFlashUnit()
            torchEnabled = false
            cameraError = null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind CameraX use cases", e)
            cameraError = e.localizedMessage ?: "Could not start camera preview."
        }
    }

    LaunchedEffect(boundCamera, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(torchEnabled)
        }
    }

    fun capturePhoto() {
        val captureUseCase = imageCapture ?: return
        if (isCapturing) return

        isCapturing = true
        val outputFile = File.createTempFile(
            "camerax_${activeSlot.name.lowercase()}_",
            ".jpg",
            context.cacheDir
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

        captureUseCase.takePicture(
            outputOptions,
            captureExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val savedUri = outputFileResults.savedUri?.toString()
                        ?: Uri.fromFile(outputFile).toString()
                    ContextCompat.getMainExecutor(context).execute {
                        isCapturing = false
                        if (sequenceMode) {
                            sequenceToast = "Queued item #${sequenceCount + 1} (${activeSlot.label})"
                            sequencePulseId += 1
                        }
                        onImageCaptured(activeSlot, savedUri)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "CameraX photo capture failed", exception)
                    ContextCompat.getMainExecutor(context).execute {
                        isCapturing = false
                        cameraError = "Capture failed: ${exception.localizedMessage ?: "Try again"}"
                    }
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
            }
    ) {
        if (cameraError == null) {
            AndroidView(
                factory = {
                    previewView.apply {
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                v.performClick()
                                val cam = boundCamera
                                if (cam != null) {
                                    val point = meteringPointFactory.createPoint(event.x, event.y)
                                    val action = FocusMeteringAction.Builder(point)
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    cam.cameraControl.startFocusAndMetering(action)
                                }
                            }
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Viewfinder Framing Guide Reticle
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        val frameW = b.width * 0.80f
                        val frameH = b.height * 0.48f
                        val left = b.left + (b.width - frameW) / 2f
                        val top = b.top + (b.height - frameH) / 2f
                        rawTargetBoundsInRoot = rawTargetBoundsInRoot + (
                            CoachMarkTargetKey.RETICLE_ALIGNMENT to Rect(
                                left = left,
                                top = top,
                                right = left + frameW,
                                bottom = top + frameH
                            )
                        )
                    }
            ) {
                val frameW = size.width * 0.80f
                val frameH = size.height * 0.48f
                val left = (size.width - frameW) / 2f
                val top = (size.height - frameH) / 2f
                val right = left + frameW
                val bottom = top + frameH
                val cornerLen = 44f
                val stroke = 7f
                val guideColor = TealBright

                // Top-left
                drawLine(guideColor, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(left, top), Offset(left, top + cornerLen), stroke, StrokeCap.Round)
                // Top-right
                drawLine(guideColor, Offset(right - cornerLen, top), Offset(right, top), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(guideColor, Offset(left, bottom - cornerLen), Offset(left, bottom), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(guideColor, Offset(right - cornerLen, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(right, bottom - cornerLen), Offset(right, bottom), stroke, StrokeCap.Round)
            }
        } else {
            // Hardware unavailable or CameraX error fallback
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NavyDeep)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Camera error",
                            tint = StatusFail,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "CameraX Unavailable",
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispWhite
                        )
                        Text(
                            text = cameraError ?: "Could not open camera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Button(
                            onClick = onClose,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealPrimary,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Text("Back to Scanner")
                        }
                    }
                }
            }
        }

        // Top HUD Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(NavyDeep.copy(alpha = 0.72f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NavySurface.copy(alpha = 0.85f))
                        .testTag("camerax_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close camera",
                        tint = CrispWhite
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (sequenceMode) "Sequence Capture" else "Live Label Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = if (sequenceMode) {
                            "$sequenceCount queued • ${activeSlot.label}"
                        } else {
                            "Tap preview to focus • ${activeSlot.label}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TealBright
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        rawTargetBoundsInRoot = rawTargetBoundsInRoot + (
                            CoachMarkTargetKey.LIGHTING_AND_FOCUS to coords.boundsInRoot()
                        )
                    }
                ) {
                    IconButton(
                        onClick = { showGuideOverlay = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NavySurface.copy(alpha = 0.85f))
                            .testTag("camerax_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "How to Scan Tips",
                            tint = TealBright
                        )
                    }

                    if (hasFlashUnit) {
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (torchEnabled) TealContainer else NavySurface.copy(alpha = 0.85f)
                                )
                                .testTag("camerax_torch_button")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash",
                                tint = if (torchEnabled) TealBright else CrispWhite
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NavySurface.copy(alpha = 0.85f))
                            .testTag("camerax_switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cameraswitch,
                            contentDescription = "Switch camera lens",
                            tint = CrispWhite
                        )
                    }
                }
            }

            // Slot Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        rawTargetBoundsInRoot = rawTargetBoundsInRoot + (
                            CoachMarkTargetKey.SLOT_SELECTOR to coords.boundsInRoot()
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PackagingSlot.entries.forEach { slot ->
                    val isSelected = slot == activeSlot
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeSlot = slot },
                        color = if (isSelected) TealContainer else NavySurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) TealBright else NavyBorder
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) TealBright else CrispWhite
                            )
                        }
                    }
                }
            }
        }

        // Bottom Capture Bar
        if (cameraError == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(NavyDeep.copy(alpha = 0.80f))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(visible = sequenceMode && sequenceToast != null) {
                    Surface(
                        color = TealContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = sequenceToast.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhite
                            )
                        }
                    }
                }

                Text(
                    text = if (sequenceMode) {
                        "Snap a product label, then snap the next. Tap Done when finished."
                    } else {
                        activeSlot.hint
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onOpenCoachMarks,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .height(48.dp)
                            .testTag("camerax_coach_mark_button"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = NavySurface.copy(alpha = 0.85f),
                            contentColor = TealBright
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CenterFocusStrong,
                            contentDescription = stringResource(R.string.cd_ocr_coach_marks),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OCR Tips",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .onGloballyPositioned { coords ->
                                rawTargetBoundsInRoot = rawTargetBoundsInRoot + (
                                    CoachMarkTargetKey.CAPTURE_SHUTTER to coords.boundsInRoot()
                                )
                            }
                            .clip(CircleShape)
                            .border(3.dp, TealBright, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (isCapturing) TealContainer else EmeraldAccent)
                            .clickable(enabled = !isCapturing) { capturePhoto() }
                            .testTag("camerax_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = TealBright,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Capture ${activeSlot.label}",
                                tint = TealOnPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    if (sequenceMode && sequenceCount > 0) {
                        Button(
                            onClick = onDoneSequence,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .height(48.dp)
                                .testTag("camerax_sequence_done_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = TealOnPrimary
                            )
                        ) {
                            Text(
                                text = "Done ($sequenceCount)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showGuideOverlay) {
            HowToScanOverlay(
                showDontShowAgainOption = false,
                onDismiss = { showGuideOverlay = false },
                onStartLiveCamera = { showGuideOverlay = false }
            )
        }

        AnimatedVisibility(visible = showCoachMarks) {
            OcrCoachMarkOverlay(
                targetBounds = coachTargetBounds,
                onDismiss = onDismissCoachMarks
            )
        }
    }
}
