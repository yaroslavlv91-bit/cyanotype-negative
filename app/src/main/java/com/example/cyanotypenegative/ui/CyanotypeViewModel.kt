package com.example.cyanotypenegative.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyanotypenegative.model.CropAspectPreset
import com.example.cyanotypenegative.model.EditTool
import com.example.cyanotypenegative.model.InkMode
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintDpi
import com.example.cyanotypenegative.model.SheetOrientation
import com.example.cyanotypenegative.model.SheetPhotoPlacement
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.model.borderPixelsAtDpi
import com.example.cyanotypenegative.model.mirroredHorizontally
import com.example.cyanotypenegative.print.NegativePrinter
import com.example.cyanotypenegative.processing.ExportSlotInput
import com.example.cyanotypenegative.processing.ImageProcessor
import com.example.cyanotypenegative.processing.MediaStoreSaver
import com.example.cyanotypenegative.processing.PreviewSlotInput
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class LoadedSlot(
    val id: Int,
    val cacheFile: File,
    val previewBitmap: Bitmap,
    val originalWidth: Int,
    val originalHeight: Int,
    val placement: SheetPhotoPlacement
)

data class SlotOverlayRect(
    val slotIndex: Int,
    val leftFrac: Float,
    val topFrac: Float,
    val rightFrac: Float,
    val bottomFrac: Float
)

data class CyanotypeUiState(
    val hasPhoto1: Boolean = false,
    val hasPhoto2: Boolean = false,
    val selectedSlotIndex: Int = 0,
    val selectedPlacement: SheetPhotoPlacement = SheetPhotoPlacement.singleCentered(),
    val selectedPhysicalSizeCm: Pair<Float, Float>? = null,
    val slotOverlays: List<SlotOverlayRect> = emptyList(),
    val sheetOrientation: SheetOrientation = SheetOrientation.PORTRAIT,
    val editTool: EditTool = EditTool.POSITION,
    val previewBitmap: Bitmap? = null,
    val exportWidthPx: Int = 4961,
    val exportHeightPx: Int = 7016,
    val effectiveDpi: Int = PrintDpi.DPI_600.value,
    val wasCappedForMemory: Boolean = false,
    val settings: NegativeSettings = NegativeSettings(),
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false,
    val isPrinting: Boolean = false,
    val tuningExpanded: Boolean = false
) {
    val hasAnyImage: Boolean get() = hasPhoto1 || hasPhoto2
    val photoCount: Int get() = (if (hasPhoto1) 1 else 0) + (if (hasPhoto2) 1 else 0)
}

class CyanotypeViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CyanotypeUiState())
    val uiState: StateFlow<CyanotypeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val slots = arrayOfNulls<LoadedSlot>(2)
    private val previewSlotCache = LinkedHashMap<String, Bitmap>()
    private val cacheMutex = Mutex()
    private var nextSlotId = 1
    private var previewJob: Job? = null

    /**
     * Copies the selected URI immediately into cacheDir while temporary grant is active,
     * decodes strictly from the local file, and places it into slot 0 or slot 1 on the A4 sheet.
     */
    fun onPhotoSelected(slotIndex: Int, uri: Uri) {
        val safeIndex = slotIndex.coerceIn(0, 1)
        val appContext = getApplication<Application>()
        val previousFile = slots[safeIndex]?.cacheFile

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            var copiedFile: File? = null
            try {
                copiedFile = withContext(Dispatchers.IO) {
                    ImageProcessor.copyUriToCacheFile(appContext, uri, previousFile)
                }

                val decoded = withContext(Dispatchers.IO) {
                    ImageProcessor.decodeFromFile(copiedFile, MAX_PREVIEW_PX)
                }

                val hadOtherPhoto = slots[1 - safeIndex] != null
                val wasEmpty = slots[safeIndex] == null
                val orientation = _uiState.value.sheetOrientation

                val placement: SheetPhotoPlacement
                if (wasEmpty && hadOtherPhoto) {
                    // Auto-arrange cleanly when adding the 2nd photo
                    val (firstP, secondP) = SheetPhotoPlacement.twoStackedPair(orientation)
                    val otherIdx = 1 - safeIndex
                    val otherSlot = slots[otherIdx]
                    if (otherSlot != null) {
                        val keepOther = otherSlot.placement.copy(
                            centerX = if (otherIdx == 0) firstP.centerX else secondP.centerX,
                            centerY = if (otherIdx == 0) firstP.centerY else secondP.centerY,
                            frameWidthFraction = if (otherIdx == 0) firstP.frameWidthFraction else secondP.frameWidthFraction
                        )
                        slots[otherIdx] = otherSlot.copy(placement = keepOther)
                    }
                    placement = if (safeIndex == 0) firstP else secondP
                } else if (!wasEmpty) {
                    // Replacing an existing slot keeps its position on the sheet
                    val oldP = slots[safeIndex]!!.placement
                    placement = oldP.copy(cropZoom = 1f, cropPanX = 0f, cropPanY = 0f, rotationDegrees = 0)
                } else {
                    placement = SheetPhotoPlacement.singleCentered()
                }

                slots[safeIndex] = LoadedSlot(
                    id = nextSlotId++,
                    cacheFile = copiedFile,
                    previewBitmap = decoded.bitmap,
                    originalWidth = decoded.originalWidth,
                    originalHeight = decoded.originalHeight,
                    placement = placement
                )

                syncUiSlotMetadata(selectedIndex = safeIndex)
                schedulePreview(debounceMs = 0L)
            } catch (e: Exception) {
                if (copiedFile != null && copiedFile != slots[safeIndex]?.cacheFile && copiedFile.exists()) {
                    copiedFile.delete()
                }
                _uiState.update { it.copy(isProcessing = false) }
                val details = "${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                _messages.tryEmit("Ошибка загрузки фото — $details")
            }
        }
    }

    fun removeSlot(slotIndex: Int) {
        val safeIndex = slotIndex.coerceIn(0, 1)
        val removed = slots[safeIndex] ?: return
        if (removed.cacheFile.exists()) {
            removed.cacheFile.delete()
        }
        slots[safeIndex] = null

        // If removing slot 0 while slot 1 exists, promote slot 1 to slot 0 cleanly
        if (slots[0] == null && slots[1] != null) {
            slots[0] = slots[1]
            slots[1] = null
        }

        syncUiSlotMetadata(selectedIndex = 0)
        if (_uiState.value.hasAnyImage) {
            schedulePreview(debounceMs = 0L)
        } else {
            _uiState.update {
                it.copy(
                    previewBitmap = null,
                    slotOverlays = emptyList(),
                    isProcessing = false
                )
            }
            viewModelScope.launch {
                cacheMutex.withLock { previewSlotCache.clear() }
            }
        }
    }

    fun selectSlot(slotIndex: Int) {
        val safeIndex = slotIndex.coerceIn(0, 1)
        if (slots[safeIndex] == null) return
        syncUiSlotMetadata(selectedIndex = safeIndex)
    }

    fun setEditTool(tool: EditTool) {
        _uiState.update { it.copy(editTool = tool) }
    }

    fun setSheetOrientation(orientation: SheetOrientation) {
        if (_uiState.value.sheetOrientation == orientation) return
        _uiState.update { it.copy(sheetOrientation = orientation) }
        if (slots[0] != null && slots[1] != null) {
            val (p1, p2) = SheetPhotoPlacement.twoStackedPair(orientation)
            slots[0] = slots[0]?.let { it.copy(placement = it.placement.copy(centerX = p1.centerX, centerY = p1.centerY, frameWidthFraction = p1.frameWidthFraction)) }
            slots[1] = slots[1]?.let { it.copy(placement = it.placement.copy(centerX = p2.centerX, centerY = p2.centerY, frameWidthFraction = p2.frameWidthFraction)) }
        }
        syncUiSlotMetadata(_uiState.value.selectedSlotIndex)
        if (_uiState.value.hasAnyImage) {
            schedulePreview(debounceMs = 0L)
        }
    }

    fun arrangeTopBottom() {
        val s0 = slots[0] ?: return
        val s1 = slots[1] ?: return
        val (p1, p2) = SheetPhotoPlacement.twoTopBottomPair()
        slots[0] = s0.copy(placement = s0.placement.copy(centerX = p1.centerX, centerY = p1.centerY, frameWidthFraction = p1.frameWidthFraction))
        slots[1] = s1.copy(placement = s1.placement.copy(centerX = p2.centerX, centerY = p2.centerY, frameWidthFraction = p2.frameWidthFraction))
        syncUiSlotMetadata(_uiState.value.selectedSlotIndex)
        schedulePreview(debounceMs = 0L)
    }

    fun arrangeSideBySide() {
        val s0 = slots[0] ?: return
        val s1 = slots[1] ?: return
        val (p1, p2) = SheetPhotoPlacement.twoSideBySidePair()
        slots[0] = s0.copy(placement = s0.placement.copy(centerX = p1.centerX, centerY = p1.centerY, frameWidthFraction = p1.frameWidthFraction))
        slots[1] = s1.copy(placement = s1.placement.copy(centerX = p2.centerX, centerY = p2.centerY, frameWidthFraction = p2.frameWidthFraction))
        syncUiSlotMetadata(_uiState.value.selectedSlotIndex)
        schedulePreview(debounceMs = 0L)
    }

    fun centerSelected() {
        updateSelectedPlacement(debounceMs = 0L) {
            it.copy(centerX = 0.5f, centerY = 0.5f)
        }
    }

    fun rotateSelected90() {
        updateSelectedPlacement(debounceMs = 0L) {
            it.copy(rotationDegrees = (it.normalizedRotation() + 90) % 360)
        }
    }

    fun updateSelectedFrameWidth(fraction: Float) {
        updateSelectedPlacement(debounceMs = 16L) {
            it.copy(frameWidthFraction = fraction.coerceIn(0.18f, 1.0f))
        }
    }

    fun updateSelectedCropAspect(preset: CropAspectPreset) {
        updateSelectedPlacement(debounceMs = 0L) {
            it.copy(cropAspectRatio = preset.ratio, cropZoom = 1f, cropPanX = 0f, cropPanY = 0f)
        }
    }

    fun updateSelectedCropZoom(zoom: Float) {
        updateSelectedPlacement(debounceMs = 16L) {
            it.copy(cropZoom = zoom.coerceIn(1f, 3.5f))
        }
    }

    fun resetSelectedCrop() {
        updateSelectedPlacement(debounceMs = 0L) {
            it.copy(cropAspectRatio = null, cropZoom = 1f, cropPanX = 0f, cropPanY = 0f)
        }
    }

    /**
     * Direct touch gesture on the A4 preview canvas.
     * In POSITION mode: moves/resizes the selected photo on A4.
     * In CROP mode: pans/zooms the image inside its crop frame.
     */
    fun onCanvasTransform(dxFrac: Float, dyFrac: Float, zoomChange: Float) {
        val state = _uiState.value
        val idx = state.selectedSlotIndex
        val slot = slots[idx] ?: return
        val isMirrored = state.settings.viewMode == ViewMode.NEGATIVE && state.settings.mirrorHorizontal
        val visualDx = if (isMirrored) -dxFrac else dxFrac

        if (state.editTool == EditTool.POSITION) {
            val orientation = state.sheetOrientation
            val geo = orientation.exportGeometry(state.settings.printDpi)
            val borderPx = borderPixelsAtDpi(state.settings.effectiveBorderMm, geo.effectiveDpi)
            val (rotW, rotH) = slot.placement.rotatedSourceSize(slot.originalWidth, slot.originalHeight)

            val newWidthFrac = (slot.placement.frameWidthFraction * zoomChange).coerceIn(0.18f, 1.0f)
            val candidate = slot.placement.copy(
                centerX = slot.placement.centerX + visualDx,
                centerY = slot.placement.centerY + dyFrac,
                frameWidthFraction = newWidthFrac
            )
            val resolved = candidate.resolveOnSheet(
                sheetW = geo.widthPx,
                sheetH = geo.heightPx,
                borderPx = borderPx,
                srcW = rotW,
                srcH = rotH
            )
            slots[idx] = slot.copy(
                placement = candidate.copy(
                    centerX = resolved.clampedCenterX,
                    centerY = resolved.clampedCenterY
                )
            )
            syncUiSlotMetadata(idx)
            schedulePreview(debounceMs = 0L)
        } else {
            val p = slot.placement
            val newZoom = (p.cropZoom * zoomChange).coerceIn(1f, 3.5f)
            // Dragging right moves image right -> crop window shifts left
            val panScale = 2.0f / newZoom.coerceAtLeast(1f)
            val newPanX = (p.cropPanX - visualDx * panScale).coerceIn(-1f, 1f)
            val newPanY = (p.cropPanY - dyFrac * panScale).coerceIn(-1f, 1f)
            slots[idx] = slot.copy(
                placement = p.copy(
                    cropZoom = newZoom,
                    cropPanX = newPanX,
                    cropPanY = newPanY
                )
            )
            syncUiSlotMetadata(idx)
            schedulePreview(debounceMs = 16L)
        }
    }

    private fun updateSelectedPlacement(
        debounceMs: Long,
        transform: (SheetPhotoPlacement) -> SheetPhotoPlacement
    ) {
        val idx = _uiState.value.selectedSlotIndex
        val slot = slots[idx] ?: return
        slots[idx] = slot.copy(placement = transform(slot.placement))
        syncUiSlotMetadata(idx)
        schedulePreview(debounceMs)
    }

    fun reportError(prefix: String, throwable: Throwable) {
        val details = "${throwable.javaClass.simpleName}: ${throwable.message ?: "без описания"}"
        _messages.tryEmit("$prefix — $details")
    }

    fun updateViewMode(mode: ViewMode) = updateSettings(0L) { it.copy(viewMode = mode) }
    fun updatePrintDpi(dpi: PrintDpi) = updateSettings(0L) { it.copy(printDpi = dpi) }
    fun updateInkMode(mode: InkMode) = updateSettings(0L) { it.copy(inkMode = mode) }
    fun toggleAutoLevels(enabled: Boolean) = updateSettings(0L) { it.copy(autoLevels = enabled) }
    fun toggleSharpen(enabled: Boolean) = updateSettings(0L) { it.copy(sharpenEnabled = enabled) }
    fun updateSharpenAmount(value: Float) = updateSettings(60L) { it.copy(sharpenAmount = value) }
    fun updateGamma(value: Float) = updateSettings(60L) { it.copy(gamma = value) }
    fun updateContrast(value: Float) = updateSettings(60L) { it.copy(contrast = value) }
    fun updateShadowLift(value: Float) = updateSettings(60L) { it.copy(shadowLift = value) }
    fun toggleInvert(enabled: Boolean) = updateSettings(0L) { it.copy(invert = enabled) }
    fun toggleMirror(enabled: Boolean) = updateSettings(0L) { it.copy(mirrorHorizontal = enabled) }
    fun toggleWhiteBorder(enabled: Boolean) = updateSettings(0L) { it.copy(whiteBorder = enabled) }
    fun toggleRegistrationMarks(enabled: Boolean) = updateSettings(0L) { it.copy(addRegistrationMarks = enabled) }
    fun updateMaxDensity(value: Float) = updateSettings(60L) { it.copy(maxDensity = value) }

    fun resetToAuto() {
        updateSettings(0L) { it.resetTuning() }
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
        syncUiSlotMetadata(_uiState.value.selectedSlotIndex)
        if (_uiState.value.hasAnyImage) {
            schedulePreview(debounceMs)
        }
    }

    private fun syncUiSlotMetadata(selectedIndex: Int) {
        val state = _uiState.value
        val validIdx = when {
            slots[selectedIndex] != null -> selectedIndex
            slots[0] != null -> 0
            slots[1] != null -> 1
            else -> 0
        }
        val sel = slots[validIdx]
        val orientation = state.sheetOrientation
        val geo = orientation.exportGeometry(state.settings.printDpi)
        val borderPx = borderPixelsAtDpi(state.settings.effectiveBorderMm, geo.effectiveDpi)
        val isMirrored = state.settings.viewMode == ViewMode.NEGATIVE && state.settings.mirrorHorizontal

        val overlays = ArrayList<SlotOverlayRect>(2)
        for (i in 0..1) {
            val s = slots[i] ?: continue
            val (rotW, rotH) = s.placement.rotatedSourceSize(s.originalWidth, s.originalHeight)
            val resolved = s.placement.resolveOnSheet(
                sheetW = geo.widthPx,
                sheetH = geo.heightPx,
                borderPx = borderPx,
                srcW = rotW,
                srcH = rotH
            )
            val rect = if (isMirrored) {
                resolved.destRect.mirroredHorizontally(geo.widthPx)
            } else {
                resolved.destRect
            }
            overlays.add(
                SlotOverlayRect(
                    slotIndex = i,
                    leftFrac = rect.left / geo.widthPx.toFloat(),
                    topFrac = rect.top / geo.heightPx.toFloat(),
                    rightFrac = rect.right / geo.widthPx.toFloat(),
                    bottomFrac = rect.bottom / geo.heightPx.toFloat()
                )
            )
        }

        val physSize = sel?.let {
            val (rotW, rotH) = it.placement.rotatedSourceSize(it.originalWidth, it.originalHeight)
            it.placement.physicalSizeCm(orientation, state.settings.effectiveBorderMm, rotW, rotH)
        }

        _uiState.update {
            it.copy(
                hasPhoto1 = slots[0] != null,
                hasPhoto2 = slots[1] != null,
                selectedSlotIndex = validIdx,
                selectedPlacement = sel?.placement ?: SheetPhotoPlacement.singleCentered(),
                selectedPhysicalSizeCm = physSize,
                slotOverlays = overlays,
                exportWidthPx = geo.widthPx,
                exportHeightPx = geo.heightPx,
                effectiveDpi = geo.effectiveDpi,
                wasCappedForMemory = geo.wasCappedForMemory
            )
        }
    }

    private fun schedulePreview(debounceMs: Long) {
        val activeSlots = (0..1).mapNotNull { idx ->
            slots[idx]?.let { s ->
                PreviewSlotInput(
                    id = s.id,
                    sourceBitmap = s.previewBitmap,
                    origWidth = s.originalWidth,
                    origHeight = s.originalHeight,
                    placement = s.placement
                )
            }
        }
        if (activeSlots.isEmpty()) return

        val settings = _uiState.value.settings
        val orientation = _uiState.value.sheetOrientation

        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            try {
                val result = cacheMutex.withLock {
                    withContext(Dispatchers.Default) {
                        ImageProcessor.composeA4PreviewSheet(
                            slots = activeSlots,
                            processedSlotCache = previewSlotCache,
                            settings = settings,
                            orientation = orientation,
                            mode = settings.viewMode
                        )
                    }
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
        val exportSlots = (0..1).mapNotNull { idx ->
            slots[idx]?.let { ExportSlotInput(it.cacheFile, it.placement) }
        }
        if (exportSlots.isEmpty() || _uiState.value.isSaving) return

        val settings = _uiState.value.settings
        val orientation = _uiState.value.sheetOrientation

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val saveMessage = withContext(Dispatchers.IO) {
                    val processed = withContext(Dispatchers.Default) {
                        ImageProcessor.exportA4Sheet(
                            slots = exportSlots,
                            settings = settings,
                            orientation = orientation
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
            } catch (_: OutOfMemoryError) {
                _messages.tryEmit("Недостаточно памяти для выбранного DPI. Выберите 600 DPI.")
            } catch (e: Exception) {
                val details = "${e.javaClass.simpleName}: ${e.message ?: "ошибка записи"}"
                _messages.tryEmit("Не удалось сохранить PNG — $details")
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun printNegative(activity: Activity) {
        val exportSlots = (0..1).mapNotNull { idx ->
            slots[idx]?.let { ExportSlotInput(it.cacheFile, it.placement) }
        }
        if (exportSlots.isEmpty() || _uiState.value.isPrinting) return

        val settings = _uiState.value.settings
        val orientation = _uiState.value.sheetOrientation

        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true) }
            try {
                val printBitmap = withContext(Dispatchers.IO) {
                    withContext(Dispatchers.Default) {
                        ImageProcessor.exportA4Sheet(
                            slots = exportSlots,
                            settings = settings,
                            orientation = orientation
                        ).bitmap
                    }
                }
                NegativePrinter.printBitmap(activity, printBitmap)
            } catch (_: OutOfMemoryError) {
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
        for (i in 0..1) {
            slots[i]?.cacheFile?.let { file ->
                if (file.exists()) file.delete()
            }
        }
    }
}
