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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cyanotypenegative.R
import com.example.cyanotypenegative.model.AppTab
import com.example.cyanotypenegative.model.CropAspectPreset
import com.example.cyanotypenegative.model.EditTool
import com.example.cyanotypenegative.model.InkMode
import com.example.cyanotypenegative.model.MAX_PHOTO_SLOTS
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PhotoPreset
import com.example.cyanotypenegative.model.PrintDpi
import com.example.cyanotypenegative.model.SheetOrientation
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.ui.theme.AmberSwatch
import com.example.cyanotypenegative.ui.theme.CyanotypeBlue
import com.example.cyanotypenegative.ui.theme.DarkroomBackdrop
import com.example.cyanotypenegative.ui.theme.DyeBoostSwatch
import com.example.cyanotypenegative.ui.theme.NeutralInkSwatch
import com.example.cyanotypenegative.ui.theme.PrussianBlue
import com.example.cyanotypenegative.ui.theme.PrussianDeep
import com.example.cyanotypenegative.ui.theme.SelectionBlue
import com.example.cyanotypenegative.ui.theme.SnapGuideColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun presetSwatchColor(preset: PhotoPreset): Color = when (preset) {
    PhotoPreset.ORIGINAL -> Color(0xFF43A047)
    PhotoPreset.BW -> NeutralInkSwatch
    PhotoPreset.DYE_BOOST -> DyeBoostSwatch
    PhotoPreset.UV_AMBER -> AmberSwatch
    PhotoPreset.SIMULATION -> CyanotypeBlue
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyanotypeScreen(
    state: CyanotypeUiState,
    snackbarHostState: SnackbarHostState,
    onTabSelected: (AppTab) -> Unit,
    onPickPhotoForSlot: (Int) -> Unit,
    onPickPhotoFallbackForSlot: (Int) -> Unit,
    onAddPhoto: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onOpenA4Editor: () -> Unit,
    onCloseA4Editor: () -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onEditToolChange: (EditTool) -> Unit,
    onCanvasTransform: (dxFrac: Float, dyFrac: Float, zoomChange: Float) -> Unit,
    onTransformEnded: () -> Unit,
    onArrangeTopBottom: () -> Unit,
    onArrangeSideBySide: () -> Unit,
    onArrangeThreeBalanced: () -> Unit,
    onArrangeGrid2x2: () -> Unit,
    onCenterSelected: () -> Unit,
    onRotateSelected90: () -> Unit,
    onFrameWidthChange: (Float) -> Unit,
    onApplyWidthMm: (Float) -> Unit,
    onApplyHeightMm: (Float) -> Unit,
    onPresetSelected: (PhotoPreset) -> Unit,
    onApplyPresetToAll: (PhotoPreset) -> Unit,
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                        )
                        Column {
                            Text(
                                text = "Цианотипия",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = if (state.activeTab == AppTab.SHEET) {
                                "Лист A4 · $activeDpi DPI · без автообработки"
                            } else {
                                "Обработка · ${state.selectedPreset.shortLabel}"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (state.hasAnyImage) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = "${state.photoCount}/$MAX_PHOTO_SLOTS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onOpenA4Editor,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Открыть лист A4 на весь экран",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 3.dp
            ) {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.SHEET,
                    onClick = { onTabSelected(AppTab.SHEET) },
                    icon = { Icon(Icons.Rounded.ViewQuilt, contentDescription = null) },
                    label = { Text(AppTab.SHEET.label, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.PROCESS,
                    onClick = { onTabSelected(AppTab.PROCESS) },
                    icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                    label = { Text(AppTab.PROCESS.label, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.hasAnyImage) {
                StudioEmptyHeroCard(
                    defaultDpi = activeDpi,
                    onPickPhoto = { onPickPhotoForSlot(0) },
                    onPickPhotoFallback = { onPickPhotoFallbackForSlot(0) }
                )
            } else {
                when (state.activeTab) {
                    AppTab.SHEET -> {
                        SheetTabContent(
                            state = state,
                            onOpenA4Editor = onOpenA4Editor,
                            onAddPhoto = onAddPhoto,
                            onSelectSlot = onSelectSlot,
                            onSheetOrientationChange = onSheetOrientationChange,
                            onMirrorChange = onMirrorChange,
                            onRegistrationMarksChange = onRegistrationMarksChange,
                            onWhiteBorderChange = onWhiteBorderChange,
                            onApplyWidthMm = onApplyWidthMm,
                            onApplyHeightMm = onApplyHeightMm,
                            onRotate90 = onRotateSelected90,
                            onReplace = { onPickPhotoForSlot(state.selectedSlotIndex) },
                            onRemove = { onRemoveSlot(state.selectedSlotIndex) },
                            onSelectDpi = onPrintDpiChange,
                            onSaveClick = onSaveClick,
                            onPrintClick = onPrintClick
                        )
                    }

                    AppTab.PROCESS -> {
                        ProcessTabContent(
                            state = state,
                            onOpenA4Editor = onOpenA4Editor,
                            onAddPhoto = onAddPhoto,
                            onSelectSlot = onSelectSlot,
                            onSheetOrientationChange = onSheetOrientationChange,
                            onPresetSelected = onPresetSelected,
                            onApplyPresetToAll = onApplyPresetToAll,
                            onViewModeChange = onViewModeChange,
                            onToggleTuning = onToggleTuning,
                            onResetAuto = onResetAuto,
                            onInkModeChange = onInkModeChange,
                            onAutoLevelsChange = onAutoLevelsChange,
                            onSharpenToggle = onSharpenToggle,
                            onSharpenAmountChange = onSharpenAmountChange,
                            onGammaChange = onGammaChange,
                            onContrastChange = onContrastChange,
                            onShadowLiftChange = onShadowLiftChange,
                            onInvertChange = onInvertChange,
                            onMaxDensityChange = onMaxDensityChange
                        )
                    }
                }
            }

            if (state.activeTab == AppTab.SHEET) {
                OhpPrintTipsCard()
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (state.isA4EditorOpen && state.hasAnyImage) {
        FullscreenA4EditorDialog(
            state = state,
            onDismiss = onCloseA4Editor,
            onAddPhoto = onAddPhoto,
            onSelectSlot = onSelectSlot,
            onRemoveSlot = onRemoveSlot,
            onReplaceSlot = { onPickPhotoForSlot(state.selectedSlotIndex) },
            onSheetOrientationChange = onSheetOrientationChange,
            onMirrorToggle = { onMirrorChange(!state.settings.mirrorHorizontal) },
            onMarksToggle = { onRegistrationMarksChange(!state.settings.addRegistrationMarks) },
            onEditToolChange = onEditToolChange,
            onCanvasTransform = onCanvasTransform,
            onTransformEnded = onTransformEnded,
            onArrangeTopBottom = onArrangeTopBottom,
            onArrangeSideBySide = onArrangeSideBySide,
            onArrangeThreeBalanced = onArrangeThreeBalanced,
            onArrangeGrid2x2 = onArrangeGrid2x2,
            onCenterSelected = onCenterSelected,
            onRotateSelected90 = onRotateSelected90,
            onFrameWidthChange = onFrameWidthChange,
            onApplyWidthMm = onApplyWidthMm,
            onApplyHeightMm = onApplyHeightMm,
            onCropAspectChange = onCropAspectChange,
            onCropZoomChange = onCropZoomChange,
            onResetSelectedCrop = onResetSelectedCrop
        )
    }
}

@Composable
private fun SheetTabContent(
    state: CyanotypeUiState,
    onOpenA4Editor: () -> Unit,
    onAddPhoto: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onRegistrationMarksChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit,
    onApplyWidthMm: (Float) -> Unit,
    onApplyHeightMm: (Float) -> Unit,
    onRotate90: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onSelectDpi: (PrintDpi) -> Unit,
    onSaveClick: () -> Unit,
    onPrintClick: () -> Unit
) {
    CompactA4PreviewCard(
        state = state,
        onOpenEditor = onOpenA4Editor,
        onToggleOrientation = {
            val next = if (state.sheetOrientation == SheetOrientation.PORTRAIT) {
                SheetOrientation.LANDSCAPE
            } else {
                SheetOrientation.PORTRAIT
            }
            onSheetOrientationChange(next)
        }
    )

    PhotoSlotsStrip(
        summaries = state.slotSummaries,
        selectedIndex = state.selectedSlotIndex,
        canAddMore = state.canAddMore,
        showPresetDots = false,
        onSelectSlot = onSelectSlot,
        onAddPhoto = onAddPhoto
    )

    // Prominent Mirror + Centering Marks controls right on the main A4 page!
    SheetQuickToolsCard(
        settings = state.settings,
        onMirrorChange = onMirrorChange,
        onRegistrationMarksChange = onRegistrationMarksChange,
        onWhiteBorderChange = onWhiteBorderChange
    )

    // Active Photo sizing & layout actions (no processing controls here!)
    ActivePhotoLayoutCard(
        state = state,
        onOpenA4Editor = onOpenA4Editor,
        onApplyWidthMm = onApplyWidthMm,
        onApplyHeightMm = onApplyHeightMm,
        onRotate90 = onRotate90,
        onReplace = onReplace,
        onRemove = onRemove
    )

    ExportStudioCard(
        state = state,
        onSelectDpi = onSelectDpi,
        onSaveClick = onSaveClick,
        onPrintClick = onPrintClick
    )
}

@Composable
private fun ProcessTabContent(
    state: CyanotypeUiState,
    onOpenA4Editor: () -> Unit,
    onAddPhoto: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onPresetSelected: (PhotoPreset) -> Unit,
    onApplyPresetToAll: (PhotoPreset) -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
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
    onMaxDensityChange: (Float) -> Unit
) {
    val slotNum = state.selectedSlotIndex + 1

    CompactA4PreviewCard(
        state = state,
        onOpenEditor = onOpenA4Editor,
        onToggleOrientation = {
            val next = if (state.sheetOrientation == SheetOrientation.PORTRAIT) {
                SheetOrientation.LANDSCAPE
            } else {
                SheetOrientation.PORTRAIT
            }
            onSheetOrientationChange(next)
        }
    )

    PhotoSlotsStrip(
        summaries = state.slotSummaries,
        selectedIndex = state.selectedSlotIndex,
        canAddMore = state.canAddMore,
        showPresetDots = true,
        onSelectSlot = onSelectSlot,
        onAddPhoto = onAddPhoto
    )

    // Per-photo Basic Presets Card (without Olive)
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
                    text = "Пресет для фото $slotNum",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (state.photoCount > 1) {
                    TextButton(
                        onClick = { onApplyPresetToAll(state.selectedPreset) },
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ко всем", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            PresetChipStrip(
                selectedPreset = state.selectedPreset,
                onPresetSelected = onPresetSelected
            )

            Text(
                text = state.selectedPreset.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    ViewModeCard(
        selectedMode = state.settings.viewMode,
        onSelect = onViewModeChange
    )

    TuningPanel(
        expanded = state.tuningExpanded,
        settings = state.settings,
        selectedSlotNum = slotNum,
        isSelectedOriginal = state.selectedPreset == PhotoPreset.ORIGINAL,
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
        onMaxDensityChange = onMaxDensityChange
    )
}

@Composable
private fun SheetQuickToolsCard(
    settings: NegativeSettings,
    onMirrorChange: (Boolean) -> Unit,
    onRegistrationMarksChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit
) {
    val activeDpi = settings.printDpi.value
    val borderMm = settings.effectiveBorderMm.roundToInt()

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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (settings.mirrorHorizontal) {
                    Button(
                        onClick = { onMirrorChange(false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Зеркало: ВКЛ", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onMirrorChange(true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Отзеркалить", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (settings.addRegistrationMarks) {
                    Button(
                        onClick = { onRegistrationMarksChange(false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.FilterCenterFocus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Метки: ВКЛ", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onRegistrationMarksChange(true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.FilterCenterFocus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Метки: ВЫКЛ", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            ToggleRow(
                title = "Белая рамка (~5 мм)",
                subtitle = if (settings.addRegistrationMarks) {
                    "Активно поле $borderMm мм для меток по середине коротких сторон ($activeDpi DPI)"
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

@Composable
private fun StudioEmptyHeroCard(
    defaultDpi: Int,
    onPickPhoto: () -> Unit,
    onPickPhotoFallback: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(PrussianDeep, PrussianBlue, CyanotypeBlue)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = "Иконка монстеры в стиле цианотипии",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(112.dp)
                            .shadow(10.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                    )
                    Text(
                        text = "Лист A4 для цианотипии",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Готовые негативы загружаются без автообработки",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeaturePill("1–4 фото", Modifier.weight(1f))
                    FeaturePill("$defaultDpi+ DPI", Modifier.weight(1f))
                    FeaturePill("Точки + зеркало", Modifier.weight(1f))
                }

                Text(
                    text = "Разместите готовые негативы на плёнке A4, задайте размеры в мм, откадрируйте, поставьте центрирующие точки и отзеркальте лист. Если нужно обработать обычное фото — откройте вкладку «Обработка».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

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
                        text = "Выбрать изображение",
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
}

@Composable
private fun FeaturePill(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun CompactA4PreviewCard(
    state: CyanotypeUiState,
    onOpenEditor: () -> Unit,
    onToggleOrientation: () -> Unit
) {
    val bitmap = state.previewBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFDCE5EE))
                    .clickable(onClick = onOpenEditor)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (state.sheetOrientation == SheetOrientation.PORTRAIT) 0.64f else 0.96f)
                        .aspectRatio(state.sheetOrientation.aspectRatio)
                        .shadow(8.dp, RoundedCornerShape(4.dp))
                        .background(Color.White)
                ) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Превью листа A4",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sel = state.slotOverlays.firstOrNull { it.slotIndex == state.selectedSlotIndex }
                        if (sel != null && state.photoCount > 1) {
                            drawRect(
                                color = SelectionBlue,
                                topLeft = Offset(sel.leftFrac * size.width, sel.topFrac * size.height),
                                size = Size(
                                    (sel.rightFrac - sel.leftFrac) * size.width,
                                    (sel.bottomFrac - sel.topFrac) * size.height
                                ),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }

                    if (state.isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.Center),
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PrussianDeep.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clickable(onClick = onOpenEditor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Открыть A4",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "A4 %.0f×%.0f мм · %d×%d px · %d DPI",
                        state.sheetOrientation.widthMm,
                        state.sheetOrientation.heightMm,
                        state.exportWidthPx,
                        state.exportHeightPx,
                        state.effectiveDpi
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onToggleOrientation) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(state.sheetOrientation.shortLabel)
                }
            }
        }
    }
}

@Composable
private fun PhotoSlotsStrip(
    summaries: List<SlotSummary>,
    selectedIndex: Int,
    canAddMore: Boolean,
    showPresetDots: Boolean,
    onSelectSlot: (Int) -> Unit,
    onAddPhoto: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        summaries.forEach { summary ->
            val isSelected = summary.slotIndex == selectedIndex
            val thumbBitmap = remember(summary.thumbnail) { summary.thumbnail.asImageBitmap() }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = if (isSelected) {
                    BorderStroke(2.2.dp, SelectionBlue)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                },
                shadowElevation = if (isSelected) 3.dp else 0.dp,
                modifier = Modifier
                    .size(72.dp)
                    .clickable { onSelectSlot(summary.slotIndex) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = "Фото ${summary.slotIndex + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        color = if (isSelected) SelectionBlue else PrussianDeep.copy(alpha = 0.80f),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "${summary.slotIndex + 1}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (showPresetDots || summary.preset != PhotoPreset.ORIGINAL) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(presetSwatchColor(summary.preset))
                        )
                    }
                }
            }
        }

        if (canAddMore) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .size(72.dp)
                    .clickable(onClick = onAddPhoto)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Добавить фото",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "${summaries.size}/$MAX_PHOTO_SLOTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivePhotoLayoutCard(
    state: CyanotypeUiState,
    onOpenA4Editor: () -> Unit,
    onApplyWidthMm: (Float) -> Unit,
    onApplyHeightMm: (Float) -> Unit,
    onRotate90: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit
) {
    val slotNum = state.selectedSlotIndex + 1
    val sizeMm = state.selectedSizeMm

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        shape = CircleShape,
                        color = SelectionBlue,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$slotNum",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Размер и положение · Фото $slotNum",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (sizeMm != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.0f × %.0f мм", sizeMm.first, sizeMm.second),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            ManualSizeMmEditor(
                sizeMm = sizeMm,
                onApplyWidthMm = onApplyWidthMm,
                onApplyHeightMm = onApplyHeightMm
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenA4Editor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Расположить на A4")
                }
                OutlinedButton(
                    onClick = onRotate90,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("90°")
                }
                OutlinedButton(
                    onClick = onReplace,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Заменить")
                }
                OutlinedButton(
                    onClick = onRemove,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Убрать")
                }
            }
        }
    }
}

@Composable
private fun PresetChipStrip(
    selectedPreset: PhotoPreset,
    onPresetSelected: (PhotoPreset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PhotoPreset.entries.forEach { preset ->
            val swatch = presetSwatchColor(preset)
            FilterChip(
                selected = selectedPreset == preset,
                onClick = { onPresetSelected(preset) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(swatch)
                    )
                },
                label = { Text(preset.shortLabel, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}

@Composable
private fun ManualSizeMmEditor(
    sizeMm: Pair<Float, Float>?,
    onApplyWidthMm: (Float) -> Unit,
    onApplyHeightMm: (Float) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var widthText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }

    LaunchedEffect(sizeMm) {
        if (sizeMm != null) {
            widthText = String.format(Locale.US, "%.0f", sizeMm.first)
            heightText = String.format(Locale.US, "%.0f", sizeMm.second)
        }
    }

    fun parseMm(text: String): Float? =
        text.trim().replace(',', '.').toFloatOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { if (it.length <= 6) widthText = it },
                label = { Text("Ширина (мм)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        parseMm(widthText)?.let(onApplyWidthMm)
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = "Пропорции сохраняются",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            OutlinedTextField(
                value = heightText,
                onValueChange = { if (it.length <= 6) heightText = it },
                label = { Text("Высота (мм)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        parseMm(heightText)?.let(onApplyHeightMm)
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier.weight(1f)
            )

            FilledTonalIconButton(
                onClick = {
                    val w = parseMm(widthText)
                    val h = parseMm(heightText)
                    val currentW = sizeMm?.first
                    val currentH = sizeMm?.second
                    if (w != null && (currentW == null || abs(w - currentW) >= 0.5f)) {
                        onApplyWidthMm(w)
                    } else if (h != null && (currentH == null || abs(h - currentH) >= 0.5f)) {
                        onApplyHeightMm(h)
                    }
                    focusManager.clearFocus()
                }
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Применить размер")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(70, 90, 100, 130, 150, 180).forEach { mm ->
                FilterChip(
                    selected = sizeMm != null && abs(sizeMm.first - mm) < 1.5f,
                    onClick = { onApplyWidthMm(mm.toFloat()) },
                    label = { Text("$mm мм", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewModeCard(
    selectedMode: ViewMode,
    onSelect: (ViewMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        val caption = when (selectedMode) {
            ViewMode.NEGATIVE -> "Печатный лист: каждое фото выводится со своим выбранным пресетом."
            ViewMode.SIMULATION -> "Предпросмотр отпечатка в берлинской лазури (без зеркала)."
            ViewMode.ORIGINAL -> "Исходные снимки без обработки (для проверки кадра)."
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun ExportStudioCard(
    state: CyanotypeUiState,
    onSelectDpi: (PrintDpi) -> Unit,
    onSaveClick: () -> Unit,
    onPrintClick: () -> Unit
) {
    val selectedDpi = state.settings.printDpi
    val showWarning = state.sheetOrientation.willExceedMemoryLimit(selectedDpi) || state.wasCappedForMemory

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
                    text = "Экспорт и печать A4",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${selectedDpi.pixelsPerMeter} px/м",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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

            if (showWarning) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFF4E5),
                    border = BorderStroke(1.dp, Color(0xFFF0C98D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFF9A5B00),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "A4 при ${selectedDpi.value} DPI ограничен до ~${state.effectiveDpi} DPI для защиты от нехватки ОЗУ.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B3E00)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSaveClick,
                    enabled = !state.isSaving && !state.isPrinting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isSaving) "Сохранение..." else "Сохранить PNG",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onPrintClick,
                    enabled = !state.isSaving && !state.isPrinting,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(50.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    if (state.isPrinting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isPrinting) "Подготовка..." else "Печать",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullscreenA4EditorDialog(
    state: CyanotypeUiState,
    onDismiss: () -> Unit,
    onAddPhoto: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onReplaceSlot: () -> Unit,
    onSheetOrientationChange: (SheetOrientation) -> Unit,
    onMirrorToggle: () -> Unit,
    onMarksToggle: () -> Unit,
    onEditToolChange: (EditTool) -> Unit,
    onCanvasTransform: (Float, Float, Float) -> Unit,
    onTransformEnded: () -> Unit,
    onArrangeTopBottom: () -> Unit,
    onArrangeSideBySide: () -> Unit,
    onArrangeThreeBalanced: () -> Unit,
    onArrangeGrid2x2: () -> Unit,
    onCenterSelected: () -> Unit,
    onRotateSelected90: () -> Unit,
    onFrameWidthChange: (Float) -> Unit,
    onApplyWidthMm: (Float) -> Unit,
    onApplyHeightMm: (Float) -> Unit,
    onCropAspectChange: (CropAspectPreset) -> Unit,
    onCropZoomChange: (Float) -> Unit,
    onResetSelectedCrop: () -> Unit
) {
    val bitmap = state.previewBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val latestOverlays by rememberUpdatedState(state.slotOverlays)
    val latestOnSelect by rememberUpdatedState(onSelectSlot)
    val latestOnTransform by rememberUpdatedState(onCanvasTransform)
    val latestOnTransformEnded by rememberUpdatedState(onTransformEnded)
    val density = LocalDensity.current
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkroomBackdrop)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Darkroom editor header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть редактор", tint = Color.White)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Лист A4",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${state.sheetOrientation.widthMm.roundToInt()}×${state.sheetOrientation.heightMm.roundToInt()} мм · ${state.photoCount}/$MAX_PHOTO_SLOTS фото",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMirrorToggle) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = "Отзеркалить лист по горизонтали",
                            tint = if (state.settings.mirrorHorizontal) Color(0xFF64B5F6) else Color.White.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(onClick = onMarksToggle) {
                        Icon(
                            imageVector = Icons.Rounded.FilterCenterFocus,
                            contentDescription = "Центрирующие точки",
                            tint = if (state.settings.addRegistrationMarks) Color(0xFF64B5F6) else Color.White.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = if (state.sheetOrientation == SheetOrientation.PORTRAIT) {
                                SheetOrientation.LANDSCAPE
                            } else {
                                SheetOrientation.PORTRAIT
                            }
                            onSheetOrientationChange(next)
                        }
                    ) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Повернуть лист A4", tint = Color.White)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = PrussianDeep
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text("Готово", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Huge centered A4 interactive canvas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val ratio = state.sheetOrientation.aspectRatio
                val sheetW = if (maxWidth / maxHeight > ratio) maxHeight * ratio else maxWidth
                val sheetH = sheetW / ratio

                Box(
                    modifier = Modifier
                        .size(sheetW, sheetH)
                        .shadow(16.dp, RoundedCornerShape(3.dp))
                        .background(Color.White)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                                latestOnTransformEnded()
                            }
                        }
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
                            contentDescription = "Лист A4",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                        if (state.snapGuideX) {
                            drawLine(
                                color = SnapGuideColor,
                                start = Offset(w * 0.5f, 0f),
                                end = Offset(w * 0.5f, h),
                                strokeWidth = 2.2f,
                                pathEffect = dash
                            )
                        }
                        if (state.snapGuideY) {
                            drawLine(
                                color = SnapGuideColor,
                                start = Offset(0f, h * 0.5f),
                                end = Offset(w, h * 0.5f),
                                strokeWidth = 2.2f,
                                pathEffect = dash
                            )
                        }

                        for (overlay in state.slotOverlays) {
                            val left = overlay.leftFrac * w
                            val top = overlay.topFrac * h
                            val rectW = (overlay.rightFrac - overlay.leftFrac) * w
                            val rectH = (overlay.bottomFrac - overlay.topFrac) * h
                            val isSelected = overlay.slotIndex == state.selectedSlotIndex

                            if (isSelected) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.85f),
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 5f)
                                )
                                drawRect(
                                    color = SelectionBlue,
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 2.6f)
                                )
                                if (state.editTool == EditTool.CROP) {
                                    val gridColor = Color.White.copy(alpha = 0.78f)
                                    val thirdW = rectW / 3f
                                    val thirdH = rectH / 3f
                                    drawLine(gridColor, Offset(left + thirdW, top), Offset(left + thirdW, top + rectH), strokeWidth = 1.5f)
                                    drawLine(gridColor, Offset(left + thirdW * 2, top), Offset(left + thirdW * 2, top + rectH), strokeWidth = 1.5f)
                                    drawLine(gridColor, Offset(left, top + thirdH), Offset(left + rectW, top + thirdH), strokeWidth = 1.5f)
                                    drawLine(gridColor, Offset(left, top + thirdH * 2), Offset(left + rectW, top + thirdH * 2), strokeWidth = 1.5f)
                                }
                            } else {
                                drawRect(
                                    color = CyanotypeBlue.copy(alpha = 0.65f),
                                    topLeft = Offset(left, top),
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 1.8f, pathEffect = dash)
                                )
                            }
                        }
                    }

                    for (overlay in state.slotOverlays) {
                        val isSelected = overlay.slotIndex == state.selectedSlotIndex
                        val xDp = ((overlay.leftFrac * canvasSize.width) / density.density).dp + 4.dp
                        val yDp = ((overlay.topFrac * canvasSize.height) / density.density).dp + 4.dp

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SelectionBlue else PrussianDeep.copy(alpha = 0.78f),
                            modifier = Modifier.padding(start = xDp.coerceAtLeast(2.dp), top = yDp.coerceAtLeast(2.dp))
                        ) {
                            Text(
                                text = if (isSelected) {
                                    String.format(
                                        Locale.US,
                                        "%d · %.0f×%.0f мм",
                                        overlay.slotIndex + 1,
                                        overlay.widthMm,
                                        overlay.heightMm
                                    )
                                } else {
                                    "${overlay.slotIndex + 1}"
                                },
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Bottom editor controls panel (layout/size/crop only — zero processing!)
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.slotSummaries.forEach { summary ->
                            FilterChip(
                                selected = summary.slotIndex == state.selectedSlotIndex,
                                onClick = { onSelectSlot(summary.slotIndex) },
                                label = { Text("Фото ${summary.slotIndex + 1}") }
                            )
                        }

                        if (state.canAddMore) {
                            FilterChip(
                                selected = false,
                                onClick = onAddPhoto,
                                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                                label = { Text("Добавить") }
                            )
                        }

                        if (state.photoCount == 2) {
                            FilterChip(
                                selected = false,
                                onClick = onArrangeTopBottom,
                                leadingIcon = { Icon(Icons.Rounded.ViewAgenda, null, Modifier.size(15.dp)) },
                                label = { Text("Верх/Низ") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = onArrangeSideBySide,
                                leadingIcon = { Icon(Icons.Rounded.ViewColumn, null, Modifier.size(15.dp)) },
                                label = { Text("Рядом") }
                            )
                        } else if (state.photoCount >= 3) {
                            FilterChip(
                                selected = false,
                                onClick = onArrangeThreeBalanced,
                                leadingIcon = { Icon(Icons.Rounded.ViewQuilt, null, Modifier.size(15.dp)) },
                                label = { Text("1 + 2") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = onArrangeGrid2x2,
                                leadingIcon = { Icon(Icons.Rounded.GridView, null, Modifier.size(15.dp)) },
                                label = { Text("2×2") }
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
                                        imageVector = when (tool) {
                                            EditTool.POSITION -> Icons.Rounded.OpenWith
                                            EditTool.SIZE -> Icons.Rounded.Straighten
                                            EditTool.CROP -> Icons.Rounded.Crop
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = EditTool.entries.size
                                )
                            ) {
                                Text(tool.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    when (state.editTool) {
                        EditTool.POSITION -> {
                            LabeledSlider(
                                label = "Размер фото ${state.selectedSlotIndex + 1}",
                                valueText = state.selectedSizeMm?.let {
                                    String.format(Locale.US, "%.0f × %.0f мм", it.first, it.second)
                                } ?: "${(state.selectedPlacement.frameWidthFraction * 100f).roundToInt()}%",
                                value = state.selectedPlacement.frameWidthFraction,
                                range = 0.12f..1.00f,
                                onValueChange = onFrameWidthChange
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(onClick = onCenterSelected, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Rounded.CenterFocusStrong, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("По центру")
                                }
                                OutlinedButton(onClick = onRotateSelected90, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Rounded.RotateRight, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("90°")
                                }
                                OutlinedButton(onClick = onReplaceSlot, shape = RoundedCornerShape(10.dp)) {
                                    Text("Заменить")
                                }
                                OutlinedButton(
                                    onClick = { onRemoveSlot(state.selectedSlotIndex) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Убрать")
                                }
                            }
                        }

                        EditTool.SIZE -> {
                            ManualSizeMmEditor(
                                sizeMm = state.selectedSizeMm,
                                onApplyWidthMm = onApplyWidthMm,
                                onApplyHeightMm = onApplyHeightMm
                            )
                        }

                        EditTool.CROP -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CropAspectPreset.entries.forEach { preset ->
                                    val selected = (preset.ratio == null && state.selectedPlacement.cropAspectRatio == null) ||
                                        (preset.ratio != null && state.selectedPlacement.cropAspectRatio != null &&
                                            abs(preset.ratio - state.selectedPlacement.cropAspectRatio) < 0.01f)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onCropAspectChange(preset) },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }

                            LabeledSlider(
                                label = "Зум внутри кадра",
                                valueText = String.format(Locale.US, "%.2f×", state.selectedPlacement.cropZoom),
                                value = state.selectedPlacement.cropZoom,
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
                                    Icon(Icons.Rounded.RotateRight, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Повернуть 90°")
                                }
                                FilledTonalButton(
                                    onClick = onResetSelectedCrop,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Сброс кадра")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningPanel(
    expanded: Boolean,
    settings: NegativeSettings,
    selectedSlotNum: Int,
    isSelectedOriginal: Boolean,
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
    onMaxDensityChange: (Float) -> Unit
) {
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
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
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
                    if (isSelectedOriginal) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Для фото $selectedSlotNum сейчас выбран «Оригинал» (без обработки). Выберите выше «Ч/Б», «Dye Boost», «Янтарный» или «Лазурь», чтобы применить ползунки.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Базовый профиль чернил (блокировка УФ)",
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
                                InkMode.BW -> NeutralInkSwatch
                                InkMode.DYE_BOOST -> DyeBoostSwatch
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
                        subtitle = "Применяются отдельно к каждому обработанному фото",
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
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
            TipIconRow(Icons.Rounded.ColorLens, "Цветная печать (не Ч/Б!) для плотного блокирования УФ водными чернилами.")
            TipIconRow(Icons.Rounded.HighQuality, "Бумага: «Глянцевая фотобумага» (не Плёнка!), высокое качество, выкл. быструю двунаправленную печать.")
            TipIconRow(Icons.Rounded.Layers, "Для макс. плотности напечатайте 2 копии и совместите по меткам на коротких сторонах каждого фото.")
            TipIconRow(Icons.Rounded.WbSunny, "Сушка 20–30 мин перед контактом с бумагой (эмульсия к эмульсии).")
        }
    }
}

@Composable
private fun TipIconRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
