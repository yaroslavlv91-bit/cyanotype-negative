package com.example.cyanotypenegative.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyanotypenegative.model.AppTab
import com.example.cyanotypenegative.model.CropAspectPreset
import com.example.cyanotypenegative.model.EditTool
import com.example.cyanotypenegative.model.InkMode
import com.example.cyanotypenegative.model.MAX_PHOTO_SLOTS
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PhotoPreset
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
import java.util.Locale
import kotlin.math.abs

data class LoadedSlot(
    val id: Int,
    val cacheFile: File,
    val previewBitmap: Bitmap,
    val originalWidth: Int,
    val originalHeight: Int,
    val placement: SheetPhotoPlacement,
    val preset: PhotoPreset
)

data class SlotSummary(
    val slotIndex: Int,
    val thumbnail: Bitmap,
    val preset: PhotoPreset,
    val widthMm: Float,
    val heightMm: Float
)

data class SlotOverlayRect(
    val slotIndex: Int,
    val leftFrac: Float,
    val topFrac: Float,
    val rightFrac: Float,
    val bottomFrac: Float,
    val widthMm: Float,
    val heightMm: Float,
    val preset: PhotoPreset
)

data class CyanotypeUiState(
    val activeTab: AppTab = AppTab.SHEET,
    val slotSummaries: List<SlotSummary> = emptyList(),
    val selectedSlotIndex: Int = 0,
    val selectedPlacement: SheetPhotoPlacement = SheetPhotoPlacement.singleCentered(),
    val selectedPreset: PhotoPreset = PhotoPreset.ORIGINAL,
    val selectedSizeMm: Pair<Float, Float>? = null,
    val slotOverlays: List<SlotOverlayRect> = emptyList(),
    val sheetOrientation: SheetOrientation = SheetOrientation.PORTRAIT,
    val editTool: EditTool = EditTool.POSITION,
    val isA4EditorOpen: Boolean = false,
    val snapGuideX: Boolean = false,
    val snapGuideY: Boolean = false,
    val previewBitmap: Bitmap? = null,
    val exportWidthPx: Int = 4961,
    val exportHeightPx: Int = 7016,
    val effectiveDpi: Int = PrintDpi.DPI_600.value,
    val wasCappedForMemory: Boolean = false,
    val settings: NegativeSettings = NegativeSettings(),
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false,
    val isPrinting: Boolean = false,
    val tuningExpanded: Boolean = true
) {
    val photoCount: Int get() = slotSummaries.size
    val hasAnyImage: Boolean get() = slotSummaries.isNotEmpty()
    val canAddMore: Boolean get() = slotSummaries.size < MAX_PHOTO_SLOTS
}

class CyanotypeViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CyanotypeUiState())
    val uiState: StateFlow<CyanotypeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val loadedSlots = ArrayList<LoadedSlot>(MAX_PHOTO_SLOTS)
    private val previewSlotCache = LinkedHashMap<String, Bitmap>()
    private val cacheMutex = Mutex()
    private var nextSlotId = 1
    private var previewJob: Job? = null

    fun setActiveTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun nextFreeSlotIndex(): Int =
        if (loadedSlots.size < MAX_PHOTO_SLOTS) loadedSlots.size else _uiState.value.selectedSlotIndex

    /**
     * Immediately copies the chosen URI into cacheDir while temporary grant is active,
     * decodes strictly from the local file, and inserts or replaces a slot (1..4) on A4.
     */
    fun onPhotoSelected(slotIndex: Int, uri: Uri) {
        val appContext = getApplication<Application>()
        val isReplacing = slotIndex in 0 until loadedSlots.size
        val previousFile = if (isReplacing) loadedSlots[slotIndex].cacheFile else null

        if (!isReplacing && loadedSlots.size >= MAX_PHOTO_SLOTS) {
            _messages.tryEmit("Можно разместить максимум $MAX_PHOTO_SLOTS фото на листе A4")
            return
        }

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

                val orientation = _uiState.value.sheetOrientation
                val targetIndex: Int

                if (isReplacing) {
                    val existing = loadedSlots[slotIndex]
                    loadedSlots[slotIndex] = existing.copy(
                        id = nextSlotId++,
                        cacheFile = copiedFile,
                        previewBitmap = decoded.bitmap,
                        originalWidth = decoded.originalWidth,
                        originalHeight = decoded.originalHeight,
                        placement = existing.placement.copy(
                            cropZoom = 1f,
                            cropPanX = 0f,
                            cropPanY = 0f,
                            rotationDegrees = 0
                        )
                    )
                    targetIndex = slotIndex
                } else {
                    // No automatic processing on upload: keep ready negatives untouched by default
                    val newPreset = PhotoPreset.ORIGINAL
                    val newCount = loadedSlots.size + 1
                    val autoPlacements = SheetPhotoPlacement.autoGrid(newCount, orientation)

                    // Smoothly reposition existing slots to the new balanced layout
                    for (i in loadedSlots.indices) {
                        val s = loadedSlots[i]
                        val p = autoPlacements[i]
                        loadedSlots[i] = s.copy(
                            placement = s.placement.copy(
                                centerX = p.centerX,
                                centerY = p.centerY,
                                frameWidthFraction = p.frameWidthFraction
                            )
                        )
                    }

                    loadedSlots.add(
                        LoadedSlot(
                            id = nextSlotId++,
                            cacheFile = copiedFile,
                            previewBitmap = decoded.bitmap,
                            originalWidth = decoded.originalWidth,
                            originalHeight = decoded.originalHeight,
                            placement = autoPlacements[newCount - 1],
                            preset = newPreset
                        )
                    )
                    targetIndex = loadedSlots.lastIndex
                }

                syncUiSlotMetadata(selectedIndex = targetIndex)
                schedulePreview(debounceMs = 0L)
            } catch (e: Exception) {
                if (copiedFile != null && loadedSlots.none { it.cacheFile == copiedFile } && copiedFile.exists()) {
                    copiedFile.delete()
                }
                _uiState.update { it.copy(isProcessing = false) }
                val details = "${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                _messages.tryEmit("Ошибка загрузки фото — $details")
            }
        }
    }

    fun removeSlot(slotIndex: Int) {
        if (slotIndex !in loadedSlots.indices) return
        val removed = loadedSlots.removeAt(slotIndex)
        if (removed.cacheFile.exists()) {
            removed.cacheFile.delete()
        }

        if (loadedSlots.isEmpty()) {
            _uiState.update {
                it.copy(
                    slotSummaries = emptyList(),
                    selectedSlotIndex = 0,
                    selectedSizeMm = null,
                    slotOverlays = emptyList(),
                    previewBitmap = null,
                    isA4EditorOpen = false,
                    isProcessing = false
                )
            }
            viewModelScope.launch {
                cacheMutex.withLock { previewSlotCache.clear() }
            }
            return
        }

        val nextSelected = slotIndex.coerceAtMost(loadedSlots.lastIndex)
        syncUiSlotMetadata(selectedIndex = nextSelected)
        schedulePreview(debounceMs = 0L)
    }

    fun selectSlot(slotIndex: Int) {
        if (slotIndex !in loadedSlots.indices) return
        syncUiSlotMetadata(selectedIndex = slotIndex)
    }

    fun openA4Editor() {
        if (loadedSlots.isEmpty()) return
        _uiState.update { it.copy(isA4EditorOpen = true, snapGuideX = false, snapGuideY = false) }
    }

    fun closeA4Editor() {
        _uiState.update { it.copy(isA4EditorOpen = false, snapGuideX = false, snapGuideY = false) }
    }

    fun setEditTool(tool: EditTool) {
        _uiState.update { it.copy(editTool = tool) }
    }

    fun setSheetOrientation(orientation: SheetOrientation) {
        if (_uiState.value.sheetOrientation == orientation) return
        _uiState.update { it.copy(sheetOrientation = orientation) }
        if (loadedSlots.isNotEmpty()) {
            applyLayoutPlacements(SheetPhotoPlacement.autoGrid(loadedSlots.size, orientation))
        }
    }

    fun arrangeTopBottom() {
        if (loadedSlots.size < 2) return
        applyLayoutPlacements(SheetPhotoPlacement.twoTopBottom())
    }

    fun arrangeSideBySide() {
        if (loadedSlots.size < 2) return
        applyLayoutPlacements(SheetPhotoPlacement.twoSideBySide())
    }

    fun arrangeThreeBalanced() {
        if (loadedSlots.size < 3) return
        applyLayoutPlacements(SheetPhotoPlacement.threeBalanced(_uiState.value.sheetOrientation))
    }

    fun arrangeGrid2x2() {
        if (loadedSlots.size < 3) return
        applyLayoutPlacements(SheetPhotoPlacement.grid2x2(_uiState.value.sheetOrientation))
    }

    private fun applyLayoutPlacements(placements: List<SheetPhotoPlacement>) {
        val count = minOf(loadedSlots.size, placements.size)
        for (i in 0 until count) {
            val s = loadedSlots[i]
            val p = placements[i]
            loadedSlots[i] = s.copy(
                placement = s.placement.copy(
                    centerX = p.centerX,
                    centerY = p.centerY,
                    frameWidthFraction = p.frameWidthFraction
                )
            )
        }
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
            it.copy(frameWidthFraction = fraction.coerceIn(0.08f, 1.0f))
        }
    }

    fun applySelectedWidthMm(widthMm: Float) {
        val idx = _uiState.value.selectedSlotIndex
        val slot = loadedSlots.getOrNull(idx) ?: return
        val state = _uiState.value
        val (rotW, rotH) = slot.placement.rotatedSourceSize(slot.originalWidth, slot.originalHeight)
        val (updated, wasClamped) = slot.placement.withWidthMm(
            targetWidthMm = widthMm,
            orientation = state.sheetOrientation,
            effectiveBorderMm = state.settings.effectiveBorderMm,
            srcW = rotW,
            srcH = rotH
        )
        loadedSlots[idx] = slot.copy(placement = updated)
        syncUiSlotMetadata(idx)
        schedulePreview(debounceMs = 0L)
        if (wasClamped) {
            val size = _uiState.value.selectedSizeMm
            if (size != null) {
                _messages.tryEmit(
                    String.format(
                        Locale.US,
                        "Ограничено областью печати A4: %.0f×%.0f мм",
                        size.first,
                        size.second
                    )
                )
            }
        }
    }

    fun applySelectedHeightMm(heightMm: Float) {
        val idx = _uiState.value.selectedSlotIndex
        val slot = loadedSlots.getOrNull(idx) ?: return
        val state = _uiState.value
        val (rotW, rotH) = slot.placement.rotatedSourceSize(slot.originalWidth, slot.originalHeight)
        val (updated, wasClamped) = slot.placement.withHeightMm(
            targetHeightMm = heightMm,
            orientation = state.sheetOrientation,
            effectiveBorderMm = state.settings.effectiveBorderMm,
            srcW = rotW,
            srcH = rotH
        )
        loadedSlots[idx] = slot.copy(placement = updated)
        syncUiSlotMetadata(idx)
        schedulePreview(debounceMs = 0L)
        if (wasClamped) {
            val size = _uiState.value.selectedSizeMm
            if (size != null) {
                _messages.tryEmit(
                    String.format(
                        Locale.US,
                        "Ограничено областью печати A4: %.0f×%.0f мм",
                        size.first,
                        size.second
                    )
                )
            }
        }
    }

    fun setSelectedPreset(preset: PhotoPreset) {
        val idx = _uiState.value.selectedSlotIndex
        val slot = loadedSlots.getOrNull(idx) ?: return
        loadedSlots[idx] = slot.copy(preset = preset)
        // Keep tuning ink chip aligned when user selects a UV negative preset
        val updatedSettings = preset.inkMode?.let {
            _uiState.value.settings.copy(inkMode = it, viewMode = ViewMode.NEGATIVE)
        } ?: _uiState.value.settings.copy(viewMode = ViewMode.NEGATIVE)
        _uiState.update { it.copy(settings = updatedSettings) }
        syncUiSlotMetadata(idx)
        schedulePreview(debounceMs = 0L)
    }

    fun applyPresetToAll(preset: PhotoPreset) {
        if (loadedSlots.isEmpty()) return
        for (i in loadedSlots.indices) {
            loadedSlots[i] = loadedSlots[i].copy(preset = preset)
        }
        val updatedSettings = preset.inkMode?.let {
            _uiState.value.settings.copy(inkMode = it, viewMode = ViewMode.NEGATIVE)
        } ?: _uiState.value.settings.copy(viewMode = ViewMode.NEGATIVE)
        _uiState.update { it.copy(settings = updatedSettings) }
        syncUiSlotMetadata(_uiState.value.selectedSlotIndex)
        schedulePreview(debounceMs = 0L)
        _messages.tryEmit("Пресет «${preset.shortLabel}» применён ко всем фото")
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
     * Direct touch gesture on the A4 sheet canvas.
     * In POSITION/SIZE mode: moves/resizes the selected photo on A4 with gentle center magnetic snap.
     * In CROP mode: pans/zooms the image inside its crop frame.
     */
    fun onCanvasTransform(dxFrac: Float, dyFrac: Float, zoomChange: Float) {
        val state = _uiState.value
        val idx = state.selectedSlotIndex
        val slot = loadedSlots.getOrNull(idx) ?: return
        val isMirrored = state.settings.viewMode == ViewMode.NEGATIVE && state.settings.mirrorHorizontal
        val visualDx = if (isMirrored) -dxFrac else dxFrac

        if (state.editTool != EditTool.CROP) {
            val orientation = state.sheetOrientation
            val geo = orientation.exportGeometry(state.settings.printDpi)
            val borderPx = borderPixelsAtDpi(state.settings.effectiveBorderMm, geo.effectiveDpi)
            val (rotW, rotH) = slot.placement.rotatedSourceSize(slot.originalWidth, slot.originalHeight)

            val newWidthFrac = (slot.placement.frameWidthFraction * zoomChange).coerceIn(0.08f, 1.0f)
            var rawCx = slot.placement.centerX + visualDx
            var rawCy = slot.placement.centerY + dyFrac

            // Gentle magnetic snap to A4 sheet centerlines (±1.2%)
            var snappedX = false
            var snappedY = false
            if (abs(rawCx - 0.5f) < 0.012f) {
                rawCx = 0.5f
                snappedX = true
            }
            if (abs(rawCy - 0.5f) < 0.012f) {
                rawCy = 0.5f
                snappedY = true
            }

            val candidate = slot.placement.copy(
                centerX = rawCx,
                centerY = rawCy,
                frameWidthFraction = newWidthFrac
            )
            val resolved = candidate.resolveOnSheet(
                sheetW = geo.widthPx,
                sheetH = geo.heightPx,
                borderPx = borderPx,
                srcW = rotW,
                srcH = rotH
            )
            loadedSlots[idx] = slot.copy(
                placement = candidate.copy(
                    centerX = resolved.clampedCenterX,
                    centerY = resolved.clampedCenterY
                )
            )
            _uiState.update { it.copy(snapGuideX = snappedX, snapGuideY = snappedY) }
            syncUiSlotMetadata(idx)
            schedulePreview(debounceMs = 0L)
        } else {
            val p = slot.placement
            val newZoom = (p.cropZoom * zoomChange).coerceIn(1f, 3.5f)
            val panScale = 2.0f / newZoom.coerceAtLeast(1f)
            val newPanX = (p.cropPanX - visualDx * panScale).coerceIn(-1f, 1f)
            val newPanY = (p.cropPanY - dyFrac * panScale).coerceIn(-1f, 1f)
            loadedSlots[idx] = slot.copy(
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

    fun clearSnapGuides() {
        _uiState.update { it.copy(snapGuideX = false, snapGuideY = false) }
    }

    private fun updateSelectedPlacement(
        debounceMs: Long,
        transform: (SheetPhotoPlacement) -> SheetPhotoPlacement
    ) {
        val idx = _uiState.value.selectedSlotIndex
        val slot = loadedSlots.getOrNull(idx) ?: return
        loadedSlots[idx] = slot.copy(placement = transform(slot.placement))
        syncUiSlotMetadata(idx)
        schedulePreview(debounceMs)
    }

    fun reportError(prefix: String, throwable: Throwable) {
        val details = "${throwable.javaClass.simpleName}: ${throwable.message ?: "без описания"}"
        _messages.tryEmit("$prefix — $details")
    }

    fun updateViewMode(mode: ViewMode) = updateSettings(0L) { it.copy(viewMode = mode) }
    fun updatePrintDpi(dpi: PrintDpi) = updateSettings(0L) { it.copy(printDpi = dpi) }

    fun updateInkMode(mode: InkMode) {
        val idx = _uiState.value.selectedSlotIndex
        if (idx in loadedSlots.indices) {
            loadedSlots[idx] = loadedSlots[idx].copy(preset = mode.toPhotoPreset())
        }
        updateSettings(0L) { it.copy(inkMode = mode, viewMode = ViewMode.NEGATIVE) }
    }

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
        _messages.tryEmit("Тон и резкость сброшены на базовые значения")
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
        if (loadedSlots.isNotEmpty()) {
            schedulePreview(debounceMs)
        }
    }

    private fun syncUiSlotMetadata(selectedIndex: Int) {
        val state = _uiState.value
        val validIdx = if (loadedSlots.isEmpty()) 0 else selectedIndex.coerceIn(0, loadedSlots.lastIndex)
        val orientation = state.sheetOrientation
        val geo = orientation.exportGeometry(state.settings.printDpi)
        val borderPx = borderPixelsAtDpi(state.settings.effectiveBorderMm, geo.effectiveDpi)
        val isMirrored = state.settings.viewMode == ViewMode.NEGATIVE && state.settings.mirrorHorizontal

        val summaries = ArrayList<SlotSummary>(loadedSlots.size)
        val overlays = ArrayList<SlotOverlayRect>(loadedSlots.size)

        for (i in loadedSlots.indices) {
            val s = loadedSlots[i]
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
            val (wMm, hMm) = s.placement.physicalSizeMm(
                orientation,
                state.settings.effectiveBorderMm,
                rotW,
                rotH
            )
            summaries.add(
                SlotSummary(
                    slotIndex = i,
                    thumbnail = s.previewBitmap,
                    preset = s.preset,
                    widthMm = wMm,
                    heightMm = hMm
                )
            )
            overlays.add(
                SlotOverlayRect(
                    slotIndex = i,
                    leftFrac = rect.left / geo.widthPx.toFloat(),
                    topFrac = rect.top / geo.heightPx.toFloat(),
                    rightFrac = rect.right / geo.widthPx.toFloat(),
                    bottomFrac = rect.bottom / geo.heightPx.toFloat(),
                    widthMm = wMm,
                    heightMm = hMm,
                    preset = s.preset
                )
            )
        }

        val selSummary = summaries.getOrNull(validIdx)
        val selSlot = loadedSlots.getOrNull(validIdx)

        _uiState.update {
            it.copy(
                slotSummaries = summaries,
                selectedSlotIndex = validIdx,
                selectedPlacement = selSlot?.placement ?: SheetPhotoPlacement.singleCentered(),
                selectedPreset = selSlot?.preset ?: PhotoPreset.ORIGINAL,
                selectedSizeMm = selSummary?.let { s -> s.widthMm to s.heightMm },
                slotOverlays = overlays,
                exportWidthPx = geo.widthPx,
                exportHeightPx = geo.heightPx,
                effectiveDpi = geo.effectiveDpi,
                wasCappedForMemory = geo.wasCappedForMemory
            )
        }
    }

    private fun schedulePreview(debounceMs: Long) {
        val activeSlots = loadedSlots.map { s ->
            PreviewSlotInput(
                id = s.id,
                sourceBitmap = s.previewBitmap,
                origWidth = s.originalWidth,
                origHeight = s.originalHeight,
                placement = s.placement,
                preset = s.preset
            )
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
        val exportSlots = loadedSlots.map { ExportSlotInput(it.cacheFile, it.placement, it.preset) }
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
        val exportSlots = loadedSlots.map { ExportSlotInput(it.cacheFile, it.placement, it.preset) }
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
        for (slot in loadedSlots) {
            if (slot.cacheFile.exists()) {
                slot.cacheFile.delete()
            }
        }
    }
}
