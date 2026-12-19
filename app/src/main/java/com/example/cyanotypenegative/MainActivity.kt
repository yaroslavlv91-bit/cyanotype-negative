package com.example.cyanotypenegative

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cyanotypenegative.ui.CyanotypeScreen
import com.example.cyanotypenegative.ui.CyanotypeViewModel
import com.example.cyanotypenegative.ui.theme.CyanotypeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CyanotypeTheme {
                val vm: CyanotypeViewModel = viewModel()
                val state by vm.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    vm.messages.collect { message ->
                        snackbarHostState.showSnackbar(message)
                    }
                }

                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        vm.onPhotoSelected(uri)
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
                    onPickPhoto = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onViewModeChange = vm::updateViewMode,
                    onPrintFormatChange = vm::updatePrintFormat,
                    onSaveClick = requestSave,
                    onPrintClick = { vm.printNegative(this@MainActivity) },
                    onToggleTuning = vm::toggleTuningExpanded,
                    onResetAuto = vm::resetToAuto,
                    onUvProfileChange = vm::updateUvProfile,
                    onAutoLevelsChange = vm::toggleAutoLevels,
                    onSharpenToggle = vm::toggleSharpen,
                    onSharpenAmountChange = vm::updateSharpenAmount,
                    onGammaChange = vm::updateGamma,
                    onContrastChange = vm::updateContrast,
                    onShadowLiftChange = vm::updateShadowLift,
                    onInvertChange = vm::toggleInvert,
                    onMirrorChange = vm::toggleMirror,
                    onWhiteBorderChange = vm::toggleWhiteBorder,
                    onMaxInkDensityChange = vm::updateMaxInkDensity
                )
            }
        }
    }
}
