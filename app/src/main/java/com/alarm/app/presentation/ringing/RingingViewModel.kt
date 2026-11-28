package com.alarm.app.presentation.ringing

import androidx.camera.core.ImageAnalysis
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alarm.app.core.constants.AlarmConstants
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.repository.SettingsRepository
import com.alarm.app.domain.usecase.alarm.GetAlarmByIdUseCase
import com.alarm.app.domain.usecase.alarm.ToggleAlarmUseCase
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject

enum class ScanState {
    IDLE,
    WAITING_FOR_QR,
    HOLDING,
    GRACE,
    MISMATCH_FLASH,
    DISMISSED
}

/**
 * ViewModel managing the active ringing alarm (or safe preview mode) and QR hold verification.
 */
@HiltViewModel
class RingingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getAlarmByIdUseCase: GetAlarmByIdUseCase,
    private val toggleAlarmUseCase: ToggleAlarmUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val alarmId: Int = savedStateHandle.get<Int>(AlarmConstants.EXTRA_ALARM_ID) ?: -1
    val isPreview: Boolean = savedStateHandle.get<Boolean>(AlarmConstants.EXTRA_IS_PREVIEW) ?: false

    val settings: StateFlow<AppSettings> = settingsRepository.observeSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    private val _expectedQrValue = MutableStateFlow<String?>(null)
    val expectedQrValue: StateFlow<String?> = _expectedQrValue.asStateFlow()

    private val _alarmLabel = MutableStateFlow(if (isPreview) "MORNING ALARM" else "ALARM")
    val alarmLabel: StateFlow<String> = _alarmLabel.asStateFlow()

    private val _dismissed = MutableStateFlow(false)
    val dismissed: StateFlow<Boolean> = _dismissed.asStateFlow()

    private val _scanState = MutableStateFlow(ScanState.IDLE)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scanStatusText = MutableStateFlow("")
    val scanStatusText: StateFlow<String> = _scanStatusText.asStateFlow()

    private var accumulatedMs = 0L
    private var lastQrSeenTimestamp = 0L
    private var progressJob: Job? = null

    val analyzerExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    companion object {
        const val GRACE_PERIOD_MS = 1500L
        const val DROP_THRESHOLD_MS = 650L
        const val MIN_QR_AREA_PERCENT = 12f
        const val SCAN_TICK_INTERVAL_MS = 22L
    }

    init {
        if (!isPreview && alarmId != -1) {
            viewModelScope.launch {
                val alarm = getAlarmByIdUseCase(alarmId)
                if (alarm != null) {
                    _expectedQrValue.value = alarm.qrCodeValue
                    _alarmLabel.value = if (alarm.label.isNotBlank()) alarm.label.uppercase() else "ALARM"

                    val now = System.currentTimeMillis()
                    val scheduledCal = Calendar.getInstance().apply {
                        timeInMillis = now
                        set(Calendar.HOUR_OF_DAY, alarm.hour)
                        set(Calendar.MINUTE, alarm.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (scheduledCal.timeInMillis > now + 60_000L) {
                        scheduledCal.add(Calendar.DAY_OF_YEAR, -1)
                    }
                    settingsRepository.setLastTriggeredAlarmScheduledAt(scheduledCal.timeInMillis)

                    // If one-time alarm, disable it
                    if (alarm.repeatDays == 0) {
                        toggleAlarmUseCase(alarmId, false)
                    }
                }
            }
        }
    }

    fun startCamera() {
        if (_scanState.value == ScanState.IDLE) {
            updateScanState(ScanState.WAITING_FOR_QR)
        }
    }

    private fun updateScanState(newState: ScanState) {
        _scanState.value = newState
        _scanStatusText.value = when (newState) {
            ScanState.IDLE -> ""
            ScanState.WAITING_FOR_QR -> if (isPreview) "Preview camera active" else "Point camera at your QR code"
            ScanState.HOLDING -> "Hold steady..."
            ScanState.GRACE -> "Hold steady..."
            ScanState.MISMATCH_FLASH -> "Wrong QR code"
            ScanState.DISMISSED -> "Alarm dismissed"
        }
    }

    fun onFrameAnalyzed(value: String?, areaPercent: Float) {
        if (isPreview) return
        if (_expectedQrValue.value == null || _scanState.value == ScanState.DISMISSED) return
        if (value == null || areaPercent < MIN_QR_AREA_PERCENT) return

        if (value == _expectedQrValue.value) {
            lastQrSeenTimestamp = System.currentTimeMillis()
            if (_scanState.value == ScanState.WAITING_FOR_QR ||
                _scanState.value == ScanState.GRACE ||
                _scanState.value == ScanState.MISMATCH_FLASH
            ) {
                updateScanState(ScanState.HOLDING)
                startProgressTicker()
            }
        } else if (_scanState.value == ScanState.WAITING_FOR_QR) {
            updateScanState(ScanState.MISMATCH_FLASH)
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (_scanState.value == ScanState.HOLDING || _scanState.value == ScanState.GRACE) {
                delay(SCAN_TICK_INTERVAL_MS)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val timeSinceLastQr = now - lastQrSeenTimestamp
                val holdDurationMs = settings.value.qrHoldDurationMs

                if (timeSinceLastQr > DROP_THRESHOLD_MS) {
                    if (_scanState.value == ScanState.HOLDING) {
                        updateScanState(ScanState.GRACE)
                    } else if (_scanState.value == ScanState.GRACE &&
                        timeSinceLastQr > (DROP_THRESHOLD_MS + GRACE_PERIOD_MS)
                    ) {
                        accumulatedMs = 0L
                        _scanProgress.value = 0f
                        updateScanState(ScanState.WAITING_FOR_QR)
                        break
                    }
                } else {
                    if (_scanState.value == ScanState.GRACE) {
                        updateScanState(ScanState.HOLDING)
                    }
                    accumulatedMs += delta
                    _scanProgress.value = (accumulatedMs.toFloat() / holdDurationMs).coerceIn(0f, 1f)
                    if (accumulatedMs >= holdDurationMs) {
                        updateScanState(ScanState.DISMISSED)
                        _dismissed.value = true
                        break
                    }
                }
            }
        }
    }

    fun clearMismatch() {
        if (_scanState.value == ScanState.MISMATCH_FLASH) {
            updateScanState(ScanState.WAITING_FOR_QR)
        }
    }

    fun forceDismiss() {
        _dismissed.value = true
    }

    fun getBarcodeAnalyzer(): ImageAnalysis.Analyzer {
        val barcodeScanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
        return ImageAnalysis.Analyzer { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                val rotation = imageProxy.imageInfo.rotationDegrees
                val frameWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
                val frameHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
                val frameArea = (frameWidth * frameHeight).toFloat()

                barcodeScanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val barcode = barcodes.firstOrNull()
                        val value = barcode?.rawValue
                        var areaPercent = 0f

                        val boundingBox = barcode?.boundingBox
                        if (boundingBox != null && frameArea > 0f) {
                            val barcodeArea = boundingBox.width().toFloat() * boundingBox.height().toFloat()
                            areaPercent = (barcodeArea / frameArea) * 100f
                        }

                        onFrameAnalyzed(value, areaPercent)
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            } else {
                imageProxy.close()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()
        analyzerExecutor.shutdown()
    }
}
