package com.example.cyanotypenegative

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cyanotypenegative.ui.CyanotypeScreen
import com.example.cyanotypenegative.ui.CyanotypeViewModel
import com.example.cyanotypenegative.ui.theme.CyanotypeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setContent {
            CyanotypeTheme {
                val vm: CyanotypeViewModel = viewModel()
                val state by vm.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                val context = LocalContext.current
                var pendingSlotIndex by remember { mutableIntStateOf(0) }

                LaunchedEffect(Unit) {
                    vm.messages.collect { message ->
                        snackbarHostState.showSnackbar(message)
                    }
                }

                // Fallback picker via ACTION_GET_CONTENT ("image/*") for EMUI/HarmonyOS without GMS
                val fallbackGetContentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        vm.onPhotoSelected(pendingSlotIndex, uri)
                    }
                }

                val openFallbackPicker: (Int) -> Unit = { slotIndex ->
                    pendingSlotIndex = slotIndex
                    try {
                        fallbackGetContentLauncher.launch("image/*")
                    } catch (e: Exception) {
                        vm.reportError("Не удалось открыть выбор файлов", e)
                    }
                }

                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        vm.onPhotoSelected(pendingSlotIndex, uri)
                    }
                }

                val openPrimaryPicker: (Int) -> Unit = { slotIndex ->
                    pendingSlotIndex = slotIndex
                    try {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    } catch (_: Exception) {
                        openFallbackPicker(slotIndex)
                    }
                }

                val storagePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        vm.saveHighResPng()
                    }
                }

                val requestSave = {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            vm.saveHighResPng()
                        } else {
                            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                    } else {
                        vm.saveHighResPng()
                    }
                }

                CyanotypeScreen(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onTabSelected = vm::setActiveTab,
                    onPickPhotoForSlot = openPrimaryPicker,
                    onPickPhotoFallbackForSlot = openFallbackPicker,
                    onAddPhoto = { openPrimaryPicker(vm.nextFreeSlotIndex()) },
                    onSelectSlot = vm::selectSlot,
                    onRemoveSlot = vm::removeSlot,
                    onOpenA4Editor = vm::openA4Editor,
                    onCloseA4Editor = vm::closeA4Editor,
                    onSheetOrientationChange = vm::setSheetOrientation,
                    onEditToolChange = vm::setEditTool,
                    onCanvasTransform = vm::onCanvasTransform,
                    onTransformEnded = vm::clearSnapGuides,
                    onArrangeTopBottom = vm::arrangeTopBottom,
                    onArrangeSideBySide = vm::arrangeSideBySide,
                    onArrangeThreeBalanced = vm::arrangeThreeBalanced,
                    onArrangeGrid2x2 = vm::arrangeGrid2x2,
                    onCenterSelected = vm::centerSelected,
                    onRotateSelected90 = vm::rotateSelected90,
                    onFrameWidthChange = vm::updateSelectedFrameWidth,
                    onApplyWidthMm = vm::applySelectedWidthMm,
                    onApplyHeightMm = vm::applySelectedHeightMm,
                    onPresetSelected = vm::setSelectedPreset,
                    onApplyPresetToAll = vm::applyPresetToAll,
                    onCropAspectChange = vm::updateSelectedCropAspect,
                    onCropZoomChange = vm::updateSelectedCropZoom,
                    onResetSelectedCrop = vm::resetSelectedCrop,
                    onViewModeChange = vm::updateViewMode,
                    onPrintDpiChange = vm::updatePrintDpi,
                    onSaveClick = requestSave,
                    onPrintClick = { vm.printNegative(this@MainActivity) },
                    onToggleTuning = vm::toggleTuningExpanded,
                    onResetAuto = vm::resetToAuto,
                    onInkModeChange = vm::updateInkMode,
                    onAutoLevelsChange = vm::toggleAutoLevels,
                    onSharpenToggle = vm::toggleSharpen,
                    onSharpenAmountChange = vm::updateSharpenAmount,
                    onGammaChange = vm::updateGamma,
                    onContrastChange = vm::updateContrast,
                    onShadowLiftChange = vm::updateShadowLift,
                    onInvertChange = vm::toggleInvert,
                    onMirrorChange = vm::toggleMirror,
                    onWhiteBorderChange = vm::toggleWhiteBorder,
                    onRegistrationMarksChange = vm::toggleRegistrationMarks,
                    onMaxDensityChange = vm::updateMaxDensity
                )
            }
        }
    }
}
