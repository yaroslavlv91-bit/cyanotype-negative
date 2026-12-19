package com.example.cyanotypenegative.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.cyanotypenegative.model.CropAspectPreset
import com.example.cyanotypenegative.model.EditTool
import com.example.cyanotypenegative.model.InkMode
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintDpi
import com.example.cyanotypenegative.model.SheetOrientation
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.ui.theme.AmberSwatch
import com.example.cyanotypenegative.ui.theme.DyeBoostSwatch
import com.example.cyanotypenegative.ui.theme.NeutralInkSwatch
import com.example.cyanotypenegative.ui.theme.OliveSwatch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyanotypeScreen(
    state: CyanotypeUiState,
    snackbarHostState: SnackbarHostState,
    onPickPhotoForSlot: (Int) -> Unit,
    onPickPhotoFallbackForSlot: (Int) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onEditToolChange: (EditTool) -> Unit,
    onCanvasTransform: (dxFrac: Float, dyFrac: Float, zoomChange: Float) -> Unit,
    onArrangeTopBottom: () -> Unit,
    onArrangeSideBySide: () -> Unit,
    onCenterSelected: () -> Unit,
    onRotateSelected90: () -> Unit,
    onFrameWidthChange: (Float) -> Unit,
    onCropAspectChange: (CropAspectPreset) -> Unit,
    onCropZoomChange: (Float) -> Unit,
    onResetSelectedCrop: () -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onPrintDpiChange: (PrintDpi) -> Unit,
    onSaveClick: () -> Unit,
    onPrintClick: () -> Unit,
    onToggleTuning: () -> Unit,
    onResetAuto: () -> Unit,
    onInkModeChange: (InkMode) -> Unit,
    onAutoLevelsChange: (Boolean) -> Unit,
    onSharpenToggle: (Boolean) -> Unit,
    onSharpenAmountChange: (Float) -> Unit,
    onGammaChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onShadowLiftChange: (Float) -> Unit,
    onInvertChange: (Boolean) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit,
    onRegistrationMarksChange: (Boolean) -> Unit,
    onMaxDensityChange: (Float) -> Unit
) {
    val activeDpi = state.settings.printDpi.value

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                ),
                title = {
                    Column {
                        Text(
                            text = "Цианотипия · Лист A4",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.sheetOrientation.widthMm.roundToInt()}×${state.sheetOrientation.heightMm.roundToInt()} мм · OHP · $activeDpi DPI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (state.hasAnyImage) {
                        val nextEmptySlot = if (!state.hasPhoto2) 1 else state.selectedSlotIndex
                        IconButton(onClick = { onPickPhotoForSlot(nextEmptySlot) }) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = if (!state.hasPhoto2) "Добавить фото 2" else "Заменить фото",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.hasAnyImage) {
                EmptyStateCard(
                    defaultDpi = activeDpi,
                    onPickPhoto = { onPickPhotoForSlot(0) },
                    onPickPhotoFallback = { onPickPhotoFallbackForSlot(0) }
                )
            } else {
                InteractiveA4SheetCard(
                    state = state,
                    onSelectSlot = onSelectSlot,
                    onCanvasTransform = onCanvasTransform
                )

                SheetSlotsAndLayoutBar(
                    state = state,
                    onSelectSlot = onSelectSlot,
                    onPickPhotoForSlot = onPickPhotoForSlot,
                    onSheetOrientationChange = onSheetOrientationChange,
                    onArrangeTopBottom = onArrangeTopBottom,
                    onArrangeSideBySide = onArrangeSideBySide
                )

                SelectedPhotoEditorCard(
                    state = state,
                    onEditToolChange = onEditToolChange,
                    onFrameWidthChange = onFrameWidthChange,
                    onCenterSelected = onCenterSelected,
                    onRotateSelected90 = onRotateSelected90,
                    onReplaceSelected = { onPickPhotoForSlot(state.selectedSlotIndex) },
                    onRemoveSelected = { onRemoveSlot(state.selectedSlotIndex) },
                    onCropAspectChange = onCropAspectChange,
                    onCropZoomChange = onCropZoomChange,
                    onResetSelectedCrop = onResetSelectedCrop
                )

                ViewModeSwitcher(
                    selectedMode = state.settings.viewMode,
                    onSelect = onViewModeChange
                )

                PrintDpiSelector(
                    selectedDpi = state.settings.printDpi,
                    orientation = state.sheetOrientation,
                    effectiveDpi = state.effectiveDpi,
                    wasCappedForMemory = state.wasCappedForMemory,
                    onSelectDpi = onPrintDpiChange
                )

                ActionButtonsRow(
                    isSaving = state.isSaving,
                    isPrinting = state.isPrinting,
                    onSaveClick = onSaveClick,
                    onPrintClick = onPrintClick
                )

                TuningPanel(
                    expanded = state.tuningExpanded,
                    settings = state.settings,
                    onToggleExpanded = onToggleTuning,
                    onResetAuto = onResetAuto,
                    onInkModeChange = onInkModeChange,
                    onAutoLevelsChange = onAutoLevelsChange,
                    onSharpenToggle = onSharpenToggle,
                    onSharpenAmountChange = onSharpenAmountChange,
                    onGammaChange = onGammaChange,
                    onContrastChange = onContrastChange,
                    onShadowLiftChange = onShadowLiftChange,
                    onInvertChange = onInvertChange,
                    onMirrorChange = onMirrorChange,
                    onWhiteBorderChange = onWhiteBorderChange,
                    onRegistrationMarksChange = onRegistrationMarksChange,
                    onMaxDensityChange = onMaxDensityChange
                )
            }

            OhpPrintTipsCard()

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EmptyStateCard(
    defaultDpi: Int,
    onPickPhoto: () -> Unit,
    onPickPhotoFallback: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Text(
                text = "Компоновка на плёнке A4",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Загрузите 1 или 2 фотографии на один лист A4. Перемещайте и кадрируйте их пальцами прямо на поле листа, а приложение автоматически подготовит негатив (UV Dye Boost 100%, метки совмещения, $defaultDpi DPI).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Выбрать фото 1",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onPickPhotoFallback,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Открыть через Файлы (резервный)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun InteractiveA4SheetCard(
    state: CyanotypeUiState,
    onSelectSlot: (Int) -> Unit,
    onCanvasTransform: (Float, Float, Float) -> Unit
) {
    val bitmap = state.previewBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val latestOverlays by rememberUpdatedState(state.slotOverlays)
    val latestOnSelect by rememberUpdatedState(onSelectSlot)
    val latestOnTransform by rememberUpdatedState(onCanvasTransform)
    val density = LocalDensity.current
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFDDE4EB))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                // Exact A4 aspect ratio container — touch coords map 1:1 to sheet coordinates!
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (state.sheetOrientation == SheetOrientation.PORTRAIT) 0.84f else 1f)
                        .aspectRatio(state.sheetOrientation.aspectRatio)
                        .background(Color.White)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                val fx = offset.x / w
                                val fy = offset.y / h
                                val hit = latestOverlays.lastOrNull { r ->
                                    fx in r.leftFrac..r.rightFrac && fy in r.topFrac..r.bottomFrac
                                }
                                if (hit != null) {
                                    latestOnSelect(hit.slotIndex)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                                val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                                latestOnTransform(pan.x / w, pan.y / h, zoom)
                            }
                        }
                ) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Лист A4 (${state.settings.viewMode.label})",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Selection boxes & crop grid overlay (UI only, never exported)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                        for (overlay in state.slotOverlays) {
                            val left = overlay.leftFrac * w
                            val top = overlay.topFrac * h
                            val rectW = (overlay.rightFrac - overlay.leftFrac) * w
                            val rectH = (overlay.bottomFrac - overlay.topFrac) * h
                            val isSelected = overlay.slotIndex == state.selectedSlotIndex

                            if (isSelected) {
                                // White halo + crisp cyanotype blue border
                                drawRect(
                                    color = Color.White.copy(alpha = 0.85f),
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 4.5f)
                                )
                                drawRect(
                                    color = Color(0xFF0D6EFD),
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 2.4f)
                                )
                                // Rule-of-thirds grid in Crop mode
                                if (state.editTool == EditTool.CROP) {
                                    val gridColor = Color.White.copy(alpha = 0.72f)
                                    val thirdW = rectW / 3f
                                    val thirdH = rectH / 3f
                                    drawLine(gridColor, Offset(left + thirdW, top), Offset(left + thirdW, top + rectH), strokeWidth = 1.4f)
                                    drawLine(gridColor, Offset(left + thirdW * 2, top), Offset(left + thirdW * 2, top + rectH), strokeWidth = 1.4f)
                                    drawLine(gridColor, Offset(left, top + thirdH), Offset(left + rectW, top + thirdH), strokeWidth = 1.4f)
                                    drawLine(gridColor, Offset(left, top + thirdH * 2), Offset(left + rectW, top + thirdH * 2), strokeWidth = 1.4f)
                                }
                            } else {
                                drawRect(
                                    color = Color(0xFF1E5F8A).copy(alpha = 0.55f),
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 1.6f, pathEffect = dash)
                                )
                            }
                        }
                    }

                    // Small badge labels 1 / 2 when both photos are on the sheet
                    if (state.photoCount == 2) {
                        for (overlay in state.slotOverlays) {
                            val isSelected = overlay.slotIndex == state.selectedSlotIndex
                            Box(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Position using simple alignment/padding fraction approximation
                                val xDp = ((overlay.leftFrac * canvasSize.width) / density.density).dp + 4.dp
                                val yDp = ((overlay.topFrac * canvasSize.height) / density.density).dp + 4.dp
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) Color(0xFF0D6EFD) else Color(0xAA133B5C),
                                    modifier = Modifier
                                        .padding(start = xDp.coerceAtLeast(2.dp), top = yDp.coerceAtLeast(2.dp))
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${overlay.slotIndex + 1}",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isProcessing) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text("Обновление...", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Export summary line
            val wCm = state.sheetOrientation.widthMm / 10f
            val hCm = state.sheetOrientation.heightMm / 10f
            Text(
                text = String.format(
                    Locale.US,
                    "A4 %.1f×%.1f см · %d×%d px · %d DPI · %d фото",
                    wCm,
                    hCm,
                    state.exportWidthPx,
                    state.exportHeightPx,
                    state.effectiveDpi,
                    state.photoCount
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SheetSlotsAndLayoutBar(
    state: CyanotypeUiState,
    onSelectSlot: (Int) -> Unit,
    onPickPhotoForSlot: (Int) -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onArrangeTopBottom: () -> Unit,
    onArrangeSideBySide: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.hasPhoto1 && state.selectedSlotIndex == 0,
                onClick = { if (state.hasPhoto1) onSelectSlot(0) else onPickPhotoForSlot(0) },
                label = { Text(if (state.hasPhoto1) "Фото 1" else "+ Фото 1") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )

            FilterChip(
                selected = state.hasPhoto2 && state.selectedSlotIndex == 1,
                onClick = { if (state.hasPhoto2) onSelectSlot(1) else onPickPhotoForSlot(1) },
                leadingIcon = if (!state.hasPhoto2) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                label = { Text(if (state.hasPhoto2) "Фото 2" else "Добавить фото 2") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )

            FilterChip(
                selected = false,
                onClick = {
                    val next = if (state.sheetOrientation == SheetOrientation.PORTRAIT) {
                        SheetOrientation.LANDSCAPE
                    } else {
                        SheetOrientation.PORTRAIT
                    }
                    onSheetOrientationChange(next)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(state.sheetOrientation.shortLabel) }
            )
        }

        if (state.photoCount == 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = onArrangeTopBottom,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Верх / Низ") }
                )
                FilterChip(
                    selected = false,
                    onClick = onArrangeSideBySide,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ViewColumn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Слева / Справа") }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectedPhotoEditorCard(
    state: CyanotypeUiState,
    onEditToolChange: (EditTool) -> Unit,
    onFrameWidthChange: (Float) -> Unit,
    onCenterSelected: () -> Unit,
    onRotateSelected90: () -> Unit,
    onReplaceSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onCropAspectChange: (CropAspectPreset) -> Unit,
    onCropZoomChange: (Float) -> Unit,
    onResetSelectedCrop: () -> Unit
) {
    val placement = state.selectedPlacement
    val physSize = state.selectedPhysicalSizeCm
    val slotNum = state.selectedSlotIndex + 1

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Фото $slotNum на листе A4",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (physSize != null) {
                    Text(
                        text = String.format(Locale.US, "%.1f × %.1f см", physSize.first, physSize.second),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EditTool.entries.forEachIndexed { index, tool ->
                    SegmentedButton(
                        selected = state.editTool == tool,
                        onClick = { onEditToolChange(tool) },
                        icon = {
                            Icon(
                                imageVector = if (tool == EditTool.POSITION) Icons.Rounded.OpenWith else Icons.Rounded.Crop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = EditTool.entries.size
                        )
                    ) {
                        Text(tool.label, maxLines = 1)
                    }
                }
            }

            if (state.editTool == EditTool.POSITION) {
                Text(
                    text = "Перетаскивайте фото по полю A4 пальцем, щипком меняйте масштаб.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LabeledSlider(
                    label = "Размер на листе A4",
                    valueText = "${(placement.frameWidthFraction * 100f).roundToInt()}%",
                    value = placement.frameWidthFraction,
                    range = 0.18f..1.00f,
                    onValueChange = onFrameWidthChange
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCenterSelected,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("По центру")
                    }
                    OutlinedButton(
                        onClick = onRotateSelected90,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("90°")
                    }
                    OutlinedButton(
                        onClick = onReplaceSelected,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Заменить")
                    }
                    OutlinedButton(
                        onClick = onRemoveSelected,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Убрать")
                    }
                }
            } else {
                Text(
                    text = "Двигайте снимок внутри рамки, щипком или ползунком приближайте.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CropAspectPreset.entries.forEach { preset ->
                        val selected = (preset.ratio == null && placement.cropAspectRatio == null) ||
                            (preset.ratio != null && placement.cropAspectRatio != null &&
                                abs(preset.ratio - placement.cropAspectRatio) < 0.01f)
                        FilterChip(
                            selected = selected,
                            onClick = { onCropAspectChange(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                LabeledSlider(
                    label = "Зум внутри кадра",
                    valueText = String.format(Locale.US, "%.2f×", placement.cropZoom),
                    value = placement.cropZoom,
                    range = 1.0f..3.5f,
                    onValueChange = onCropZoomChange
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRotateSelected90,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Повернуть 90°")
                    }
                    FilledTonalButton(
                        onClick = onResetSelectedCrop,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сброс кадра")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewModeSwitcher(
    selectedMode: ViewMode,
    onSelect: (ViewMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ViewMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = selectedMode == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = ViewMode.entries.size
                )
            ) {
                Text(
                    text = mode.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrintDpiSelector(
    selectedDpi: PrintDpi,
    orientation: SheetOrientation,
    effectiveDpi: Int,
    wasCappedForMemory: Boolean,
    onSelectDpi: (PrintDpi) -> Unit
) {
    val showWarning = orientation.willExceedMemoryLimit(selectedDpi) || wasCappedForMemory

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Разрешение печати листа A4 (pHYs)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrintDpi.entries.forEach { dpi ->
                FilterChip(
                    selected = selectedDpi == dpi,
                    onClick = { onSelectDpi(dpi) },
                    label = { Text(dpi.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
        Text(
            text = "${selectedDpi.description} · ${selectedDpi.pixelsPerMeter} px/м",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp)
        )
        if (showWarning) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFF4E5),
                border = BorderStroke(1.dp, Color(0xFFF0C98D)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFF9A5B00),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Лист A4 при ${selectedDpi.value} DPI превышает безопасный лимит ОЗУ — экспорт автоматически ограничится до ~$effectiveDpi DPI, чтобы избежать сбоя.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6B3E00)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButtonsRow(
    isSaving: Boolean,
    isPrinting: Boolean,
    onSaveClick: () -> Unit,
    onPrintClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onSaveClick,
            enabled = !isSaving && !isPrinting,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSaving) "Сохранение..." else "Сохранить A4 PNG",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FilledTonalButton(
            onClick = onPrintClick,
            enabled = !isSaving && !isPrinting,
            modifier = Modifier
                .weight(0.75f)
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isPrinting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Print,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPrinting) "Подготовка..." else "Печать",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TuningPanel(
    expanded: Boolean,
    settings: NegativeSettings,
    onToggleExpanded: () -> Unit,
    onResetAuto: () -> Unit,
    onInkModeChange: (InkMode) -> Unit,
    onAutoLevelsChange: (Boolean) -> Unit,
    onSharpenToggle: (Boolean) -> Unit,
    onSharpenAmountChange: (Float) -> Unit,
    onGammaChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onShadowLiftChange: (Float) -> Unit,
    onInvertChange: (Boolean) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit,
    onRegistrationMarksChange: (Boolean) -> Unit,
    onMaxDensityChange: (Float) -> Unit
) {
    val activeDpi = settings.printDpi.value
    val borderMm = settings.effectiveBorderMm.roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Тонкая настройка",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onResetAuto,
                    enabled = !settings.isDefaultTuning
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Авто")
                }
                IconButton(onClick = onToggleExpanded) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Свернуть" else "Развернуть"
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Профиль чернил (блокировка УФ)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InkMode.entries.forEach { profile ->
                            val swatchColor = when (profile) {
                                InkMode.DYE_BOOST -> DyeBoostSwatch
                                InkMode.BW -> NeutralInkSwatch
                                InkMode.UV_OLIVE -> OliveSwatch
                                InkMode.UV_AMBER -> AmberSwatch
                            }
                            FilterChip(
                                selected = settings.inkMode == profile,
                                onClick = { onInkModeChange(profile) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                    )
                                },
                                label = { Text(profile.label) }
                            )
                        }
                    }

                    Text(
                        text = settings.inkMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ToggleRow(
                        title = "Авто-уровни (0,5%)",
                        subtitle = "Применяются отдельно к каждому фото",
                        checked = settings.autoLevels,
                        onCheckedChange = onAutoLevelsChange
                    )

                    ToggleRow(
                        title = "Резкость 3×3",
                        subtitle = "Чёткие контуры при печати на плёнке",
                        checked = settings.sharpenEnabled,
                        onCheckedChange = onSharpenToggle
                    )

                    LabeledSlider(
                        label = "Сила резкости",
                        valueText = "${(settings.sharpenAmount * 100f).roundToInt()}%",
                        value = settings.sharpenAmount,
                        range = 0f..1f,
                        enabled = settings.sharpenEnabled,
                        onValueChange = onSharpenAmountChange
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    LabeledSlider(
                        label = "Гамма цианотипии",
                        valueText = String.format(Locale.US, "%.2f", settings.gamma),
                        value = settings.gamma,
                        range = 0.40f..1.60f,
                        onValueChange = onGammaChange
                    )

                    LabeledSlider(
                        label = "Контраст",
                        valueText = String.format(Locale.US, "%.2f", settings.contrast),
                        value = settings.contrast,
                        range = 0.70f..1.80f,
                        onValueChange = onContrastChange
                    )

                    LabeledSlider(
                        label = "Подъём глубоких теней",
                        valueText = "${(settings.shadowLift * 100f).roundToInt()}%",
                        value = settings.shadowLift,
                        range = 0f..0.25f,
                        onValueChange = onShadowLiftChange
                    )

                    LabeledSlider(
                        label = "Макс. плотность чернил",
                        valueText = "${(settings.maxDensity * 100f).roundToInt()}%",
                        value = settings.maxDensity,
                        range = 0.70f..1.00f,
                        onValueChange = onMaxDensityChange
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ToggleRow(
                        title = "Инверсия в негатив",
                        subtitle = "Обязательна для контактной печати",
                        checked = settings.invert,
                        onCheckedChange = onInvertChange
                    )

                    ToggleRow(
                        title = "Зеркально по горизонтали",
                        subtitle = "Зеркалится весь лист A4 (эмульсия к бумаге)",
                        checked = settings.mirrorHorizontal,
                        onCheckedChange = onMirrorChange
                    )

                    ToggleRow(
                        title = "Метки совмещения (сэндвич)",
                        subtitle = "Крестики по 4 углам A4 (рамка мин. 6 мм при $activeDpi DPI)",
                        checked = settings.addRegistrationMarks,
                        onCheckedChange = onRegistrationMarksChange
                    )

                    ToggleRow(
                        title = "Белая рамка (~5 мм)",
                        subtitle = if (settings.addRegistrationMarks) {
                            "Активна рамка $borderMm мм для меток совмещения ($activeDpi DPI)"
                        } else {
                            "Свободное поле 5 мм при $activeDpi DPI"
                        },
                        checked = settings.whiteBorder || settings.addRegistrationMarks,
                        enabled = !settings.addRegistrationMarks,
                        onCheckedChange = onWhiteBorderChange
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled
        )
    }
}

@Composable
private fun OhpPrintTipsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Памятка по печати (водные чернила / OHP A4)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TipLine("Цветная печать (не Ч/Б!) — профиль UV Dye Boost блокирует УФ жёлтым/оранжевым.")
            TipLine("Тип бумаги: Глянцевая фотобумага (не Плёнка!).")
            TipLine("Высокое качество, выкл. быструю двунаправленную печать.")
            TipLine("Для макс. плотности можно распечатать 2 копии и совместить по угловым крестикам.")
            TipLine("Сушка 20–30 мин перед контактом с бумагой (эмульсия к эмульсии).")
        }
    }
}

@Composable
private fun TipLine(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
