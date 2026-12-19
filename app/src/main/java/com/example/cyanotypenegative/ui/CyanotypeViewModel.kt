package com.example.cyanotypenegative.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyanotypenegative.model.InkMode
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintDpi
import com.example.cyanotypenegative.model.PrintFormat
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.print.NegativePrinter
import com.example.cyanotypenegative.processing.ImageProcessor
import com.example.cyanotypenegative.processing.MediaStoreSaver
import kotlinx.coroutines.CancellationException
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
import java.io.File
import kotlin.math.max

data class CyanotypeUiState(
    val hasImage: Boolean = false,
    val previewBitmap: android.graphics.Bitmap? = null,
    val exportWidthPx: Int = 0,
    val exportHeightPx: Int = 0,
    val effectiveDpi: Int = PrintDpi.DPI_600.value,
    val wasCappedForMemory: Boolean = false,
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

    private var sourceCacheFile: File? = null
    private var sourcePreviewBitmap: android.graphics.Bitmap? = null
    private var originalWidth: Int = 0
    private var originalHeight: Int = 0
    private var previewJob: Job? = null

    /**
     * Must be invoked immediately inside the photo picker callback while the
     * temporary URI permission is active. Copies bytes to cacheDir first, then
     * decodes strictly from the local file.
     */
    fun onPhotoSelected(uri: Uri) {
        val appContext = getApplication<Application>()
        val previousFile = sourceCacheFile

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            var copiedFile: File? = null
            try {
                // Copy synchronously on IO right away while URI permission grant is valid
                copiedFile = withContext(Dispatchers.IO) {
                    ImageProcessor.copyUriToCacheFile(appContext, uri, previousFile)
                }
                sourceCacheFile = copiedFile

                val decoded = withContext(Dispatchers.IO) {
                    ImageProcessor.decodeFromFile(copiedFile, MAX_PREVIEW_PX)
                }

                sourcePreviewBitmap = decoded.bitmap
                originalWidth = decoded.originalWidth
                originalHeight = decoded.originalHeight

                val current = _uiState.value.settings
                val autoSettings = NegativeSettings(
                    printFormat = current.printFormat,
                    printDpi = current.printDpi,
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
                if (copiedFile != null && copiedFile != sourceCacheFile && copiedFile.exists()) {
                    copiedFile.delete()
                }
                _uiState.update { it.copy(isProcessing = false) }
                val details = "${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                _messages.tryEmit("Ошибка загрузки фото — $details")
            }
        }
    }

    fun reportError(prefix: String, throwable: Throwable) {
        val details = "${throwable.javaClass.simpleName}: ${throwable.message ?: "без описания"}"
        _messages.tryEmit("$prefix — $details")
    }

    fun updateViewMode(mode: ViewMode) {
        updateSettings(debounceMs = 0L) { it.copy(viewMode = mode) }
    }

    fun updatePrintFormat(format: PrintFormat) {
        updateSettings(debounceMs = 0L) { it.copy(printFormat = format) }
    }

    fun updatePrintDpi(dpi: PrintDpi) {
        updateSettings(debounceMs = 0L) { it.copy(printDpi = dpi) }
    }

    fun updateInkMode(mode: InkMode) {
        updateSettings(debounceMs = 0L) { it.copy(inkMode = mode) }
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

    fun toggleRegistrationMarks(enabled: Boolean) {
        updateSettings(debounceMs = 0L) { it.copy(addRegistrationMarks = enabled) }
    }

    fun updateMaxDensity(value: Float) {
        updateSettings(debounceMs = 60L) { it.copy(maxDensity = value) }
    }

    fun resetToAuto() {
        updateSettings(debounceMs = 0L) { it.resetTuning() }
        _messages.tryEmit("Параметры сброшены на авто-пресет (UV Dye Boost, 100%)")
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
                        origHeight = origH,
                        consumeSource = false
                    )
                }
                _uiState.update {
                    it.copy(
                        previewBitmap = result.bitmap,
                        exportWidthPx = result.exportWidthPx,
                        exportHeightPx = result.exportHeightPx,
                        effectiveDpi = result.effectiveDpi,
                        wasCappedForMemory = result.wasCappedForMemory,
                        isProcessing = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isProcessing = false) }
                val details = "${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                _messages.tryEmit("Ошибка обработки — $details")
            }
        }
    }

    fun saveHighResPng() {
        val file = sourceCacheFile ?: return
        val settings = _uiState.value.settings
        val origW = originalWidth
        val origH = originalHeight
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val saveMessage = withContext(Dispatchers.IO) {
                    val geo = ImageProcessor.calculateExportGeometry(origW, origH, settings)
                    val decodeMax = max(geo.widthPx, geo.heightPx)
                    val decoded = ImageProcessor.decodeFromFile(file, decodeMax)
                    val processed = withContext(Dispatchers.Default) {
                        ImageProcessor.process(
                            source = decoded.bitmap,
                            settings = settings,
                            mode = ViewMode.NEGATIVE,
                            isExport = true,
                            origWidth = decoded.originalWidth,
                            origHeight = decoded.originalHeight,
                            consumeSource = true
                        )
                    }
                    try {
                        MediaStoreSaver.saveNegativePng(
                            context = getApplication(),
                            bitmap = processed.bitmap,
                            effectiveDpi = processed.effectiveDpi,
                            wasCappedForMemory = processed.wasCappedForMemory
                        ).getOrThrow()
                    } finally {
                        processed.bitmap.recycle()
                    }
                }
                _messages.tryEmit(saveMessage)
            } catch (e: OutOfMemoryError) {
                _messages.tryEmit("Недостаточно памяти для выбранного формата/DPI. Выберите 600 DPI или формат поменьше.")
            } catch (e: Exception) {
                val details = "${e.javaClass.simpleName}: ${e.message ?: "ошибка записи"}"
                _messages.tryEmit("Не удалось сохранить PNG — $details")
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun printNegative(activity: Activity) {
        val file = sourceCacheFile ?: return
        val settings = _uiState.value.settings
        val origW = originalWidth
        val origH = originalHeight
        if (_uiState.value.isPrinting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true) }
            try {
                val printBitmap = withContext(Dispatchers.IO) {
                    val geo = ImageProcessor.calculateExportGeometry(origW, origH, settings)
                    val decodeMax = max(geo.widthPx, geo.heightPx)
                    val decoded = ImageProcessor.decodeFromFile(file, decodeMax)
                    withContext(Dispatchers.Default) {
                        ImageProcessor.process(
                            source = decoded.bitmap,
                            settings = settings,
                            mode = ViewMode.NEGATIVE,
                            isExport = true,
                            origWidth = decoded.originalWidth,
                            origHeight = decoded.originalHeight,
                            consumeSource = true
                        ).bitmap
                    }
                }
                NegativePrinter.printBitmap(activity, printBitmap)
            } catch (e: OutOfMemoryError) {
                _messages.tryEmit("Недостаточно памяти для печати в этом DPI. Выберите 600 DPI.")
            } catch (e: Exception) {
                val details = "${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                _messages.tryEmit("Ошибка печати — $details")
            } finally {
                _uiState.update { it.copy(isPrinting = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sourceCacheFile?.let { file ->
            if (file.exists()) {
                file.delete()
            }
        }
    }
}
