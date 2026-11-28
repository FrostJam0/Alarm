package com.alarm.app.presentation.ringing

import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alarm.app.presentation.components.LiquidGlassSurface
import com.alarm.app.presentation.components.formatAlarmTime
import com.alarm.app.presentation.theme.LocalAppVisualConfig
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.sqrt

/**
 * Optimized Liquid Glass ringing screen preserving the 3-box vertical structure:
 * 1) Alarm header label/clock
 * 2) QR code camera scanner with monochrome progress ring
 * 3) Moving emergency tap-to-dismiss button
 */
@Composable
fun RingingScreen(
    viewModel: RingingViewModel,
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val visualConfig = LocalAppVisualConfig.current
    val isPreview = viewModel.isPreview

    BackHandler(enabled = !isPreview) { /* Blocked while ringing */ }

    val isDismissed by viewModel.dismissed.collectAsState()
    val alarmLabel by viewModel.alarmLabel.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val scanProgress by viewModel.scanProgress.collectAsState()
    val scanStatusText by viewModel.scanStatusText.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var currentTimeText by remember { mutableStateOf("") }
    LaunchedEffect(settings.use24HourFormat, settings.showRingingClock) {
        if (!settings.showRingingClock) return@LaunchedEffect
        while (true) {
            val cal = Calendar.getInstance()
            currentTimeText = formatAlarmTime(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                settings.use24HourFormat
            )
            val delayMs = (60 - cal.get(Calendar.SECOND)) * 1000L
            delay(delayMs.coerceAtLeast(1000L))
        }
    }

    LaunchedEffect(isDismissed) {
        if (isDismissed) {
            onDismiss()
        }
    }

    val isMismatch = scanState == ScanState.MISMATCH_FLASH
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(isMismatch) {
        if (isMismatch) {
            if (visualConfig.isEnhancedAnimations) {
                shakeOffset.snapTo(0f)
                listOf(-10f, 10f, -6f, 6f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, tween(45))
                }
            }
            delay(450)
            viewModel.clearMismatch()
        }
    }

    val mismatchGlowBoost by animateFloatAsState(
        targetValue = if (isMismatch) (settings.glassBorderGlow + 0.35f).coerceAtMost(0.95f) else settings.glassBorderGlow,
        animationSpec = tween(180),
        label = "MismatchGlow"
    )

    val idlePulse = rememberInfiniteTransition(label = "IdlePulse")
    val idleAlpha by idlePulse.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "IdleAlpha"
    )

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF14161B).copy(alpha = 0.72f),
            Color.Black.copy(alpha = 0.94f),
            Color.Black
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Region 1 (~10% height): Alarm Label + Optional Clock
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.105f),
            shape = RoundedCornerShape(20.dp),
            glassStyle = settings.glassStyle,
            glassOpacity = settings.glassOpacity,
            borderGlow = settings.glassBorderGlow,
            blurDp = settings.glassBlurDp,
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = alarmLabel,
                        color = Color.White,
                        fontSize = if (settings.showRingingClock) 20.sp else 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.5.sp,
                        textAlign = TextAlign.Center
                    )
                    if (settings.showRingingClock && currentTimeText.isNotEmpty()) {
                        Text(
                            text = currentTimeText,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 1.sp
                        )
                    }
                }

                if (isPreview) {
                    Text(
                        text = "Exit Preview",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.35f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onDismiss() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Region 2 (~55% height): QR Scanner Glass Frame
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.61f)
                .offset(x = shakeOffset.value.dp),
            shape = RoundedCornerShape(24.dp),
            glassStyle = settings.glassStyle,
            glassOpacity = settings.glassOpacity,
            borderGlow = mismatchGlowBoost,
            blurDp = settings.glassBlurDp,
            contentAlignment = Alignment.Center
        ) {
            if (scanState == ScanState.IDLE) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { viewModel.startCamera() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.alpha(
                            if (visualConfig.isEnhancedAnimations) idleAlpha else 0.9f
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .border(
                                    width = 1.5.dp,
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "QR",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isPreview) "Tap to test camera glass" else "Tap to start QR scanner",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                            val resolutionSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(640, 480),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()

                            val imageAnalyzer = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(
                                        viewModel.analyzerExecutor,
                                        viewModel.getBarcodeAnalyzer()
                                    )
                                }

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalyzer
                                )
                            } catch (e: Exception) {
                                Log.e("RingingScreen", "Use case binding failed", e)
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    }
                )

                // Monochrome Liquid Glass progress ring
                if (scanState == ScanState.HOLDING || scanState == ScanState.GRACE) {
                    val ringAlpha = if (scanState == ScanState.GRACE) 0.45f else 0.92f
                    Canvas(modifier = Modifier.size(72.dp)) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.20f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx())
                        )
                        drawArc(
                            color = Color.White.copy(alpha = ringAlpha),
                            startAngle = -90f,
                            sweepAngle = 360f * scanProgress,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Translucent glass status pill
                if (scanStatusText.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.28f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = scanStatusText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Region 3 (~35% height): Moving Emergency Tap-to-Dismiss Container
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            glassStyle = settings.glassStyle,
            glassOpacity = settings.glassOpacity,
            borderGlow = settings.glassBorderGlow,
            blurDp = settings.glassBlurDp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val targetTaps by rememberUpdatedState(settings.emergencyTapCount)
                val activeClickCount by ActiveAlarmState.clickCount.collectAsState()
                val previewClickCountState = remember { mutableIntStateOf(0) }
                val clickCount = if (isPreview) previewClickCountState.intValue else activeClickCount

                val savedPercentX by ActiveAlarmState.buttonPercentX.collectAsState()
                val savedPercentY by ActiveAlarmState.buttonPercentY.collectAsState()

                val buttonSize = 84.dp
                val maxOffsetX = (maxWidth - buttonSize).coerceAtLeast(0.dp)
                val maxOffsetY = (maxHeight - buttonSize).coerceAtLeast(0.dp)

                var offsetX by remember(maxWidth, maxHeight) {
                    mutableStateOf(maxOffsetX * savedPercentX)
                }
                var offsetY by remember(maxWidth, maxHeight) {
                    mutableStateOf(maxOffsetY * savedPercentY)
                }

                var tapPulseToggle by remember { mutableStateOf(false) }
                val buttonScale by animateFloatAsState(
                    targetValue = if (tapPulseToggle) 0.94f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    finishedListener = { tapPulseToggle = false },
                    label = "TapScale"
                )

                LiquidGlassSurface(
                    modifier = Modifier
                        .offset(x = offsetX, y = offsetY)
                        .size(buttonSize)
                        .scale(if (visualConfig.isEnhancedAnimations) buttonScale else 1f)
                        .pointerInput(isPreview, maxWidth, maxHeight) {
                            detectTapGestures(
                                onTap = {
                                    tapPulseToggle = true
                                    val currentCount = if (isPreview) {
                                        previewClickCountState.intValue
                                    } else {
                                        ActiveAlarmState.clickCount.value
                                    }
                                    val nextCount = currentCount + 1
                                    if (isPreview) {
                                        previewClickCountState.intValue = nextCount
                                    } else {
                                        ActiveAlarmState.clickCount.value = nextCount
                                    }

                                    if (nextCount >= targetTaps) {
                                        viewModel.forceDismiss()
                                    } else {
                                        val maxOffsetXVal = maxOffsetX.value
                                        val maxOffsetYVal = maxOffsetY.value
                                        val minDistance = 0.35f * sqrt(
                                            maxWidth.value * maxWidth.value +
                                                maxHeight.value * maxHeight.value
                                        )
                                        val currentXVal = offsetX.value
                                        val currentYVal = offsetY.value

                                        var newX = currentXVal
                                        var newY = currentYVal

                                        if (nextCount == 1) {
                                            newX = if (maxOffsetXVal > 0) (Math.random() * maxOffsetXVal).toFloat() else 0f
                                            newY = if (maxOffsetYVal > 0) (Math.random() * maxOffsetYVal).toFloat() else 0f
                                        } else {
                                            var found = false
                                            for (i in 0 until 50) {
                                                val testX = if (maxOffsetXVal > 0) (Math.random() * maxOffsetXVal).toFloat() else 0f
                                                val testY = if (maxOffsetYVal > 0) (Math.random() * maxOffsetYVal).toFloat() else 0f
                                                val dx = testX - currentXVal
                                                val dy = testY - currentYVal
                                                if (sqrt(dx * dx + dy * dy) >= minDistance) {
                                                    newX = testX
                                                    newY = testY
                                                    found = true
                                                    break
                                                }
                                            }
                                            if (!found) {
                                                newX = if (maxOffsetXVal > 0) (Math.random() * maxOffsetXVal).toFloat() else 0f
                                                newY = if (maxOffsetYVal > 0) (Math.random() * maxOffsetYVal).toFloat() else 0f
                                            }
                                        }

                                        offsetX = newX.dp
                                        offsetY = newY.dp

                                        if (!isPreview) {
                                            ActiveAlarmState.buttonPercentX.value =
                                                if (maxOffsetXVal > 0) newX / maxOffsetXVal else 0.5f
                                            ActiveAlarmState.buttonPercentY.value =
                                                if (maxOffsetYVal > 0) newY / maxOffsetYVal else 0.5f
                                        }
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(22.dp),
                    glassStyle = settings.glassStyle,
                    glassOpacity = (settings.glassOpacity + 0.08f).coerceAtMost(0.45f),
                    borderGlow = (settings.glassBorderGlow + 0.15f).coerceAtMost(0.85f),
                    blurDp = settings.glassBlurDp,
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap to\nDismiss\n($clickCount/$targetTaps)",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
