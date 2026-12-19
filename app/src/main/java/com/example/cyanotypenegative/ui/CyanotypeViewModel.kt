package com.example.cyanotypenegative.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyanotypenegative.model.MAX_EXPORT_PX
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintFormat
import com.example.cyanotypenegative.model.UvInkProfile
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.print.NegativePrinter
import com.example.cyanotypenegative.processing.ImageProcessor
import com.example.cyanotypenegative.processing.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CyanotypeUiState(
    val hasImage: Boolean = false,
    val previewBitmap: Bitmap? = null,
    val exportWidthPx: Int = 0,
    val exportHeightPx: Int = 0,
    val settings: NegativeSettings = NegativeSettings(),
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false,
    val isPrinting: Boolean = false,
    val tuningExpanded: Boolean = false
)

class CyanotypeViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CyanotypeUiState())
    val uiState: StateFlow<CyanotypeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var sourceUri: Uri? = null
    private var sourcePreviewBitmap: Bitmap? = null
    private var originalWidth: Int = 0
    private var originalHeight: Int = 0
    private var previewJob: Job? = null

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val decoded = withContext(Dispatchers.IO) {
                    ImageProcessor.decodeWithExif(
                        context = getApplication(),
                        uri = uri,
                        maxDimension = MAX_PREVIEW_PX
                    )
                }
                sourceUri = uri
                sourcePreviewBitmap = decoded.bitmap
                originalWidth = decoded.originalWidth
                originalHeight = decoded.originalHeight

                val autoSettings = NegativeSettings(
                    printFormat = _uiState.value.settings.printFormat,
                    viewMode = ViewMode.NEGATIVE
                )
                _uiState.update {
                    it.copy(
                        hasImage = true,
                        settings = autoSettings
                    )
                }
                schedulePreview(debounceMs = 0L)
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessing = false) }
                _messages.tryEmit("Ошибка загрузки фото: ${e.message ?: "неизвестная ошибка"}")
            }
        }
    }

    fun updateViewMode(mode: ViewMode) {
        updateSettings(debounceMs = 0L) { it.copy(viewMode = mode) }
    }

    fun updatePrintFormat(format: PrintFormat) {
        updateSettings(debounceMs = 0L) { it.copy(printFormat = format) }
    }

    fun updateUvProfile(profile: UvInkProfile) {
        updateSettings(debounceMs = 0L) { it.copy(uvProfile = profile) }
    }

    fun toggleAutoLevels(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(autoLevels = enabled) }
    }

    fun toggleSharpen(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(sharpenEnabled = enabled) }
    }

    fun updateSharpenAmount(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(sharpenAmount = value) }
    }

    fun updateGamma(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(gamma = value) }
    }

    fun updateContrast(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(contrast = value) }
    }

    fun updateShadowLift(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(shadowLift = value) }
    }

    fun toggleInvert(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(invert = enabled) }
    }

    fun toggleMirror(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(mirrorHorizontal = enabled) }
    }

    fun toggleWhiteBorder(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(whiteBorder = enabled) }
    }

    fun updateMaxInkDensity(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(maxInkDensity = value) }
    }

    fun resetToAuto() {
        updateSettings(debounceMs = 0L) { it.resetTuning() }
        _messages.tryEmit("Параметры сброшены на авто-пресет цианотипии")
    }

    fun toggleTuningExpanded() {
        _uiState.update { it.copy(tuningExpanded = !it.tuningExpanded) }
    }

    private fun updateSettings(
        debounceMs: Long,
        transform: (NegativeSettings) -> NegativeSettings
    ) {
        _uiState.update { it.copy(settings = transform(it.settings)) }
        if (sourcePreviewBitmap != null) {
            schedulePreview(debounceMs)
        }
    }

    private fun schedulePreview(debounceMs: Long) {
        val source = sourcePreviewBitmap ?: return
        val settings = _uiState.value.settings
        val origW = originalWidth
        val origH = originalHeight

        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            try {
                val result = withContext(Dispatchers.Default) {
                    ImageProcessor.process(
                        source = source,
                        settings = settings,
                        mode = settings.viewMode,
                        isExport = false,
                        origWidth = origW,
                        origHeight = origH
                    )
                }
                _uiState.update {
                    it.copy(
                        previewBitmap = result.bitmap,
                        exportWidthPx = result.exportWidthPx,
                        exportHeightPx = result.exportHeightPx,
                        isProcessing = false
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessing = false) }
                _messages.tryEmit("Ошибка обработки: ${e.message ?: "попробуйте другое фото"}")
            }
        }
    }

    fun saveHighResPng() {
        val uri = sourceUri ?: return
        val settings = _uiState.value.settings
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val saveMessage = withContext(Dispatchers.IO) {
                    val decoded = ImageProcessor.decodeWithExif(
                        context = getApplication(),
                        uri = uri,
                        maxDimension = MAX_EXPORT_PX
                    )
                    var processedBitmap: Bitmap? = null
                    try {
                        val processed = withContext(Dispatchers.Default) {
                            ImageProcessor.process(
                                source = decoded.bitmap,
                                settings = settings,
                                mode = ViewMode.NEGATIVE,
                                isExport = true,
                                origWidth = decoded.originalWidth,
                                origHeight = decoded.originalHeight
                            )
                        }
                        processedBitmap = processed.bitmap
                        MediaStoreSaver.saveNegativePng(getApplication(), processed.bitmap)
                            .getOrThrow()
                    } finally {
                        if (processedBitmap != null && processedBitmap !== decoded.bitmap) {
                            processedBitmap.recycle()
                        }
                        decoded.bitmap.recycle()
                    }
                }
                _messages.tryEmit(saveMessage)
            } catch (e: Exception) {
                _messages.tryEmit("Не удалось сохранить PNG: ${e.message ?: "ошибка записи"}")
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun printNegative(activity: Activity) {
        val uri = sourceUri ?: return
        val settings = _uiState.value.settings
        if (_uiState.value.isPrinting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true) }
            try {
                val printBitmap = withContext(Dispatchers.IO) {
                    val decoded = ImageProcessor.decodeWithExif(
                        context = getApplication(),
                        uri = uri,
                        maxDimension = MAX_EXPORT_PX
                    )
                    try {
                        withContext(Dispatchers.Default) {
                            ImageProcessor.process(
                                source = decoded.bitmap,
                                settings = settings,
                                mode = ViewMode.NEGATIVE,
                                isExport = true,
                                origWidth = decoded.originalWidth,
                                origHeight = decoded.originalHeight
                            ).bitmap
                        }
                    } finally {
                        decoded.bitmap.recycle()
                    }
                }
                NegativePrinter.printBitmap(activity, printBitmap)
            } catch (e: Exception) {
                _messages.tryEmit("Ошибка печати: ${e.message ?: "неизвестная ошибка"}")
            } finally {
                _uiState.update { it.copy(isPrinting = false) }
            }
        }
    }
}
