package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BackgroundConfig
import com.example.model.BgMode
import com.example.model.BrushMode
import com.example.model.CollageAspectRatio
import com.example.model.CollageState
import com.example.model.CollageTemplate
import com.example.model.CropAspectRatio
import com.example.model.CropState
import com.example.model.EditorFontChoice
import com.example.model.EditorPresets
import com.example.model.OverlayLayer
import com.example.model.TextAlignOption
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SoftIndigo
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioDivider
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOffWhite
import com.example.ui.theme.StudioSlate

@Composable
fun CropToolTray(
    cropState: CropState,
    onSelectRatio: (CropAspectRatio) -> Unit,
    onRotate: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    TrayContainer {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CropAspectRatio.entries.forEach { ratio ->
                val selected = cropState.aspectRatio == ratio
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRatio(ratio) },
                    label = { Text(ratio.label, style = MaterialTheme.typography.labelLarge) },
                    colors = chipColors(),
                    modifier = Modifier.testTag("crop_ratio_${ratio.name.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel), tint = StudioMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onRotate) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = stringResource(R.string.cd_rotate), tint = StudioOffWhite)
                }
                IconButton(onClick = onFlipH) {
                    Icon(Icons.Rounded.Flip, contentDescription = stringResource(R.string.cd_flip_h), tint = StudioOffWhite)
                }
                IconButton(onClick = onFlipV) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = stringResource(R.string.cd_flip_v), tint = StudioOffWhite)
                }
            }
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag("crop_apply_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_apply))
            }
        }
    }
}

@Composable
fun TextToolTray(
    selectedTextLayer: OverlayLayer.TextLayer?,
    onAddNewText: () -> Unit,
    onEditText: (String) -> Unit,
    onUpdateStyle: ((OverlayLayer.TextLayer) -> OverlayLayer.TextLayer) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDelete: () -> Unit
) {
    TrayContainer {
        if (selectedTextLayer == null) {
            Button(
                onClick = onAddNewText,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_text_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add New Text")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onAddNewText) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add text", tint = ElectricCyan)
                    }
                    IconButton(onClick = { onEditText(selectedTextLayer.id) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit text", tint = StudioOffWhite)
                    }
                    IconButton(onClick = { onUpdateStyle { it.copy(bold = !it.bold) } }) {
                        Icon(
                            Icons.Rounded.FormatBold,
                            contentDescription = "Bold",
                            tint = if (selectedTextLayer.bold) ElectricCyan else StudioMuted
                        )
                    }
                    IconButton(onClick = { onUpdateStyle { it.copy(italic = !it.italic) } }) {
                        Icon(
                            Icons.Rounded.FormatItalic,
                            contentDescription = "Italic",
                            tint = if (selectedTextLayer.italic) ElectricCyan else StudioMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdateStyle {
                                val next = when (it.align) {
                                    TextAlignOption.LEFT -> TextAlignOption.CENTER
                                    TextAlignOption.CENTER -> TextAlignOption.RIGHT
                                    TextAlignOption.RIGHT -> TextAlignOption.LEFT
                                }
                                it.copy(align = next)
                            }
                        }
                    ) {
                        val icon = when (selectedTextLayer.align) {
                            TextAlignOption.LEFT -> Icons.Rounded.FormatAlignLeft
                            TextAlignOption.CENTER -> Icons.Rounded.FormatAlignCenter
                            TextAlignOption.RIGHT -> Icons.Rounded.FormatAlignRight
                        }
                        Icon(icon, contentDescription = "Text align", tint = StudioOffWhite)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onSendBackward) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", tint = StudioOffWhite)
                    }
                    IconButton(onClick = onBringForward) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", tint = StudioOffWhite)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete text", tint = StudioCoral)
                    }
                }
            }

            // Font Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorFontChoice.entries.forEach { font ->
                    FilterChip(
                        selected = selectedTextLayer.fontChoice == font,
                        onClick = { onUpdateStyle { it.copy(fontChoice = font) } },
                        label = { Text(font.displayName, style = MaterialTheme.typography.labelLarge) },
                        colors = chipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Color & Stroke / Pill toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorPresets.swatches.textColors.forEach { color ->
                    ColorSwatchCircle(
                        color = color,
                        selected = selectedTextLayer.colorArgb == color.toArgb(),
                        onClick = { onUpdateStyle { it.copy(colorArgb = color.toArgb()) } }
                    )
                }
                FilterChip(
                    selected = selectedTextLayer.strokeEnabled,
                    onClick = { onUpdateStyle { it.copy(strokeEnabled = !it.strokeEnabled) } },
                    label = { Text("Stroke") },
                    colors = chipColors()
                )
                FilterChip(
                    selected = selectedTextLayer.bgPillAlpha > 0.1f,
                    onClick = {
                        onUpdateStyle {
                            it.copy(bgPillAlpha = if (it.bgPillAlpha > 0.1f) 0f else 0.72f)
                        }
                    },
                    label = { Text("Pill BG") },
                    colors = chipColors()
                )
            }
        }
    }
}

@Composable
fun AddPhotoToolTray(
    selectedImageLayer: OverlayLayer.ImageLayer?,
    onPickOverlayPhoto: () -> Unit,
    onUpdateStyle: ((OverlayLayer.ImageLayer) -> OverlayLayer.ImageLayer) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDelete: () -> Unit
) {
    TrayContainer {
        if (selectedImageLayer == null) {
            Button(
                onClick = onPickOverlayPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_picture_overlay_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Picture Overlay")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPickOverlayPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCard, contentColor = ElectricCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
                Row {
                    IconButton(onClick = { onUpdateStyle { it.copy(flipHorizontal = !it.flipHorizontal) } }) {
                        Icon(Icons.Rounded.Flip, contentDescription = "Flip image", tint = StudioOffWhite)
                    }
                    IconButton(onClick = onSendBackward) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", tint = StudioOffWhite)
                    }
                    IconButton(onClick = onBringForward) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", tint = StudioOffWhite)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete overlay", tint = StudioCoral)
                    }
                }
            }
            LabeledSlider(
                label = "Opacity",
                value = selectedImageLayer.opacity,
                onValueChange = { v -> onUpdateStyle { it.copy(opacity = v) } },
                range = 0.1f..1f
            )
            LabeledSlider(
                label = "Corners",
                value = selectedImageLayer.cornerRadiusFraction,
                onValueChange = { v -> onUpdateStyle { it.copy(cornerRadiusFraction = v) } },
                range = 0f..0.5f
            )
        }
    }
}

@Composable
fun BackgroundRemoveTray(
    bgMode: BgMode,
    backgroundConfig: BackgroundConfig,
    hasMask: Boolean,
    edgeFeather: Float,
    brushMode: BrushMode,
    brushSizeFraction: Float,
    onSelectMode: (BgMode) -> Unit,
    onAutoCutout: () -> Unit,
    onPickSolid: (Int) -> Unit,
    onPickGradient: (Int, Int) -> Unit,
    onPickCustomImage: () -> Unit,
    onBlurStrengthChange: (Float) -> Unit,
    onEdgeFeatherChange: (Float) -> Unit,
    onBrushModeChange: (BrushMode) -> Unit,
    onBrushSizeChange: (Float) -> Unit
) {
    TrayContainer {
        // Primary Mode Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BgMode.entries.forEach { mode ->
                FilterChip(
                    selected = bgMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                    colors = chipColors(),
                    modifier = Modifier.testTag("bg_mode_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (bgMode) {
            BgMode.ORIGINAL, BgMode.TRANSPARENT -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAutoCutout,
                        colors = ButtonDefaults.buttonColors(containerColor = SoftIndigo, contentColor = StudioOffWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("auto_cutout_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasMask) "Re-Run ML Cutout" else stringResource(R.string.action_auto_cutout))
                    }
                }
                LabeledSlider(
                    label = "Edge Softness",
                    value = edgeFeather,
                    onValueChange = onEdgeFeatherChange,
                    range = 0f..1f
                )
            }
            BgMode.SOLID -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorPresets.swatches.solids.forEach { color ->
                        val selected = backgroundConfig is BackgroundConfig.SolidColor &&
                            backgroundConfig.colorArgb == color.toArgb()
                        ColorSwatchCircle(
                            color = color,
                            selected = selected,
                            onClick = { onPickSolid(color.toArgb()) }
                        )
                    }
                }
            }
            BgMode.GRADIENT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorPresets.swatches.gradients.forEach { (start, end) ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(start, end)))
                                .border(1.5.dp, StudioDivider, CircleShape)
                                .clickable { onPickGradient(start.toArgb(), end.toArgb()) }
                        )
                    }
                }
            }
            BgMode.BLUR -> {
                val strength = (backgroundConfig as? BackgroundConfig.BlurOriginal)?.blurStrength ?: 0.65f
                LabeledSlider(
                    label = "Blur Strength",
                    value = strength,
                    onValueChange = onBlurStrengthChange,
                    range = 0.1f..1f
                )
            }
            BgMode.IMAGE -> {
                Button(
                    onClick = onPickCustomImage,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Background Photo")
                }
            }
            BgMode.REFINE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = brushMode == BrushMode.ERASE,
                        onClick = { onBrushModeChange(BrushMode.ERASE) },
                        leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.brush_erase)) },
                        colors = chipColors()
                    )
                    FilterChip(
                        selected = brushMode == BrushMode.RESTORE,
                        onClick = { onBrushModeChange(BrushMode.RESTORE) },
                        leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.brush_restore)) },
                        colors = chipColors()
                    )
                    Text(
                        text = "Drag photo",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioMuted
                    )
                }
                LabeledSlider(
                    label = "Brush Size",
                    value = brushSizeFraction,
                    onValueChange = onBrushSizeChange,
                    range = 0.02f..0.16f
                )
            }
        }
    }
}

@Composable
fun CollageToolTray(
    collageState: CollageState,
    onSelectTemplate: (CollageTemplate) -> Unit,
    onSelectAspectRatio: (CollageAspectRatio) -> Unit,
    onSpacingChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onBorderColorChange: (Int) -> Unit,
    onReplaceSelectedCell: () -> Unit
) {
    TrayContainer {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CollageTemplate.entries.forEach { tpl ->
                FilterChip(
                    selected = collageState.template == tpl,
                    onClick = { onSelectTemplate(tpl) },
                    label = { Text(tpl.label, style = MaterialTheme.typography.labelLarge) },
                    colors = chipColors(),
                    modifier = Modifier.testTag("collage_tpl_${tpl.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CollageAspectRatio.entries.forEach { ratio ->
                FilterChip(
                    selected = collageState.aspectRatio == ratio,
                    onClick = { onSelectAspectRatio(ratio) },
                    label = { Text(ratio.label, style = MaterialTheme.typography.labelLarge) },
                    colors = chipColors()
                )
            }
            if (collageState.selectedCellIndex >= 0) {
                Button(
                    onClick = onReplaceSelectedCell,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Swap Photo")
                }
            }
        }

        LabeledSlider(
            label = "Spacing",
            value = collageState.spacingDp,
            onValueChange = onSpacingChange,
            range = 0f..22f
        )
        LabeledSlider(
            label = "Corners",
            value = collageState.cornerRadiusDp,
            onValueChange = onCornerRadiusChange,
            range = 0f..32f
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Border", style = MaterialTheme.typography.labelSmall, color = StudioMuted)
            EditorPresets.swatches.solids.take(7).forEach { color ->
                ColorSwatchCircle(
                    color = color,
                    selected = collageState.borderColorArgb == color.toArgb(),
                    onClick = { onBorderColorChange(color.toArgb()) }
                )
            }
        }
    }
}

@Composable
private fun TrayContainer(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = StudioSlate,
        border = BorderStroke(1.dp, StudioDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioMuted,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = StudioCard
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) ElectricCyan else StudioDivider,
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = StudioCard,
    labelColor = StudioOffWhite,
    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
    selectedLabelColor = ElectricCyan
)
