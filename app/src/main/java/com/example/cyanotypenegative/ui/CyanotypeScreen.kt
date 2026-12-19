package com.example.cyanotypenegative.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintFormat
import com.example.cyanotypenegative.model.TARGET_DPI
import com.example.cyanotypenegative.model.UvInkProfile
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.ui.theme.AmberSwatch
import com.example.cyanotypenegative.ui.theme.NeutralInkSwatch
import com.example.cyanotypenegative.ui.theme.OliveSwatch
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyanotypeScreen(
    state: CyanotypeUiState,
    snackbarHostState: SnackbarHostState,
    onPickPhoto: () -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onPrintFormatChange: (PrintFormat) -> Unit,
    onSaveClick: () -> Unit,
    onPrintClick: () -> Unit,
    onToggleTuning: () -> Unit,
    onResetAuto: () -> Unit,
    onUvProfileChange: (UvInkProfile) -> Unit,
    onAutoLevelsChange: (Boolean) -> Unit,
    onSharpenToggle: (Boolean) -> Unit,
    onSharpenAmountChange: (Float) -> Unit,
    onGammaChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onShadowLiftChange: (Float) -> Unit,
    onInvertChange: (Boolean) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit,
    onMaxInkDensityChange: (Float) -> Unit
) {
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
                            text = "Цианотипия",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Цифровой негатив · OHP · $TARGET_DPI DPI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (state.hasImage) {
                        IconButton(onClick = onPickPhoto) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Выбрать другое фото",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.hasImage) {
                EmptyStateCard(onPickPhoto = onPickPhoto)
            } else {
                PreviewCard(
                    state = state,
                    onPickPhoto = onPickPhoto
                )

                ViewModeSwitcher(
                    selectedMode = state.settings.viewMode,
                    onSelect = onViewModeChange
                )

                PrintFormatSelector(
                    selected = state.settings.printFormat,
                    onSelect = onPrintFormatChange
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
                    onUvProfileChange = onUvProfileChange,
                    onAutoLevelsChange = onAutoLevelsChange,
                    onSharpenToggle = onSharpenToggle,
                    onSharpenAmountChange = onSharpenAmountChange,
                    onGammaChange = onGammaChange,
                    onContrastChange = onContrastChange,
                    onShadowLiftChange = onShadowLiftChange,
                    onInvertChange = onInvertChange,
                    onMirrorChange = onMirrorChange,
                    onWhiteBorderChange = onWhiteBorderChange,
                    onMaxInkDensityChange = onMaxInkDensityChange
                )
            }

            OhpPrintTipsCard()

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EmptyStateCard(onPickPhoto: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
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
                text = "Автоподготовка негатива",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Выберите фото — приложение само учтёт EXIF-поворот, переведёт в Ч/Б (BT.709), выровняет уровни, добавит резкость 3×3, применит кривую цианотипии, инверсию, зеркало и профиль UV Оливковый.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Выбрать фото",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PreviewCard(
    state: CyanotypeUiState,
    onPickPhoto: () -> Unit
) {
    val bitmap = state.previewBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        if (bitmap != null && bitmap.height > 0) {
                            (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.68f, 1.65f)
                        } else {
                            1.1f
                        }
                    )
                    .background(Color(0xFFE7ECF1))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = state.settings.viewMode.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }

                if (state.isProcessing) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.88f),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Обработка...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val (wCm, hCm) = state.settings.printFormat.physicalSizeCm(
                    state.exportWidthPx,
                    state.exportHeightPx
                )
                val infoText = if (state.exportWidthPx > 0 && state.exportHeightPx > 0) {
                    String.format(
                        Locale.US,
                        "%d×%d px · %.1f×%.1f см · %d DPI",
                        state.exportWidthPx,
                        state.exportHeightPx,
                        wCm,
                        hCm,
                        TARGET_DPI
                    )
                } else {
                    "Подготовка превью..."
                }
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onPickPhoto) {
                    Text("Другое фото")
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
private fun PrintFormatSelector(
    selected: PrintFormat,
    onSelect: (PrintFormat) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Формат печати ($TARGET_DPI DPI)",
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
            PrintFormat.entries.forEach { format ->
                FilterChip(
                    selected = selected == format,
                    onClick = { onSelect(format) },
                    label = { Text(format.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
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
                text = if (isSaving) "Сохранение..." else "Сохранить PNG",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FilledTonalButton(
            onClick = onPrintClick,
            enabled = !isSaving && !isPrinting,
            modifier = Modifier
                .weight(0.85f)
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
    onUvProfileChange: (UvInkProfile) -> Unit,
    onAutoLevelsChange: (Boolean) -> Unit,
    onSharpenToggle: (Boolean) -> Unit,
    onSharpenAmountChange: (Float) -> Unit,
    onGammaChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onShadowLiftChange: (Float) -> Unit,
    onInvertChange: (Boolean) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onWhiteBorderChange: (Boolean) -> Unit,
    onMaxInkDensityChange: (Float) -> Unit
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
                        UvInkProfile.entries.forEach { profile ->
                            val swatchColor = when (profile) {
                                UvInkProfile.BW -> NeutralInkSwatch
                                UvInkProfile.UV_OLIVE -> OliveSwatch
                                UvInkProfile.UV_AMBER -> AmberSwatch
                            }
                            FilterChip(
                                selected = settings.uvProfile == profile,
                                onClick = { onUvProfileChange(profile) },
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
                        text = settings.uvProfile.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ToggleRow(
                        title = "Авто-уровни (0,5%)",
                        subtitle = "Мягкое отсечение крайних светов и теней",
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
                        valueText = "${(settings.maxInkDensity * 100f).roundToInt()}%",
                        value = settings.maxInkDensity,
                        range = 0.60f..1.00f,
                        onValueChange = onMaxInkDensityChange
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
                        subtitle = "Эмульсия к бумаге для максимальной резкости",
                        checked = settings.mirrorHorizontal,
                        onCheckedChange = onMirrorChange
                    )

                    ToggleRow(
                        title = "Белая рамка (~5 мм)",
                        subtitle = "Свободное поле 59 px при 300 DPI",
                        checked = settings.whiteBorder,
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
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
                    text = "Памятка по печати на OHP-плёнке",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TipLine("Сторона печати: печатайте на слегка липкой/матовой стороне с покрытием.")
            TipLine("Настройки принтера: «Глянцевая фотобумага», высокое качество, цветная печать.")
            TipLine("Сушка: дайте чернилам высохнуть 10–15 мин перед контактом с бумагой.")
            TipLine("Экспозиция: кладите негатив стороной с чернилами прямо к эмульсии бумаги.")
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
