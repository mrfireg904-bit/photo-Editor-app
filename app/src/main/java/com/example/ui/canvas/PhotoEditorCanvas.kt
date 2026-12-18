package com.example.ui.canvas

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.BitmapEngine
import com.example.model.BackgroundConfig
import com.example.model.BgMode
import com.example.model.CropState
import com.example.model.EditorTool
import com.example.model.OverlayLayer
import com.example.model.TextAlignOption
import com.example.ui.theme.CheckerDark
import com.example.ui.theme.CheckerLight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioObsidian
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PhotoEditorCanvas(
    baseBitmap: Bitmap,
    maskBitmap: Bitmap?,
    blurredBitmap: Bitmap?,
    backgroundConfig: BackgroundConfig,
    activeTool: EditorTool,
    bgMode: BgMode,
    cropState: CropState,
    layers: List<OverlayLayer>,
    selectedLayerId: String?,
    isComparingOriginal: Boolean,
    isProcessingCutout: Boolean,
    onSelectLayer: (String?) -> Unit,
    onTransformLayer: (String, Float, Float, Float, Float) -> Unit,
    onDeleteSelectedLayer: () -> Unit,
    onEditTextLayer: (String) -> Unit,
    onCropChange: (Float, Float, Float, Float) -> Unit,
    onBrushStrokeStart: () -> Unit,
    onBrushPaint: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val imgAspect = (baseBitmap.width.toFloat() / baseBitmap.height.coerceAtLeast(1).toFloat())
        .coerceIn(0.45f, 2.2f)

    val displayForeground = remember(baseBitmap, maskBitmap, backgroundConfig, isComparingOriginal) {
        if (isComparingOriginal || backgroundConfig == BackgroundConfig.Original || maskBitmap == null) {
            baseBitmap
        } else {
            BitmapEngine.applyMaskToBitmap(baseBitmap, maskBitmap)
        }
    }

    val isRefineBrushActive = activeTool == EditorTool.BG_REMOVE && bgMode == BgMode.REFINE && !isComparingOriginal

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(imgAspect)
                .clip(RoundedCornerShape(12.dp))
                .background(StudioObsidian)
                .pointerInput(isRefineBrushActive, activeTool) {
                    if (!isRefineBrushActive && activeTool != EditorTool.CROP) {
                        detectTapGestures { onSelectLayer(null) }
                    }
                }
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // 1. Background Layer
            if (!isComparingOriginal) {
                when (backgroundConfig) {
                    BackgroundConfig.Original -> { /* base drawn below */ }
                    BackgroundConfig.Transparent -> {
                        CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
                    }
                    is BackgroundConfig.SolidColor -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(backgroundConfig.colorArgb))
                        )
                    }
                    is BackgroundConfig.LinearGradientBg -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(backgroundConfig.startArgb),
                                            Color(backgroundConfig.endArgb)
                                        )
                                    )
                                )
                        )
                    }
                    is BackgroundConfig.BlurOriginal -> {
                        val bg = blurredBitmap ?: baseBitmap
                        Image(
                            bitmap = bg.asImageBitmap(),
                            contentDescription = "Blurred background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    is BackgroundConfig.CustomImage -> {
                        Image(
                            bitmap = backgroundConfig.bitmap.asImageBitmap(),
                            contentDescription = "Custom background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 2. Main Foreground Photo (previewing crop rotation/flip live when in Crop tool)
            Image(
                bitmap = displayForeground.asImageBitmap(),
                contentDescription = "Edited photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (activeTool == EditorTool.CROP) {
                            rotationZ = cropState.rotationDegrees.toFloat()
                            scaleX = if (cropState.flipHorizontal) -1f else 1f
                            scaleY = if (cropState.flipVertical) -1f else 1f
                        }
                    }
            )

            // 3. Interactive Overlay Layers (Text & Picture)
            if (!isComparingOriginal && activeTool != EditorTool.CROP) {
                OverlayLayersStack(
                    layers = layers,
                    selectedLayerId = selectedLayerId,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    enabled = !isRefineBrushActive,
                    onSelectLayer = onSelectLayer,
                    onTransformLayer = onTransformLayer,
                    onDeleteSelectedLayer = onDeleteSelectedLayer,
                    onEditTextLayer = onEditTextLayer
                )
            }

            // 4. Refine Brush Touch Layer (Erase / Restore mask strokes)
            if (isRefineBrushActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onBrushStrokeStart()
                                    onBrushPaint(
                                        (offset.x / canvasWidthPx).coerceIn(0f, 1f),
                                        (offset.y / canvasHeightPx).coerceIn(0f, 1f)
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    onBrushPaint(
                                        (change.position.x / canvasWidthPx).coerceIn(0f, 1f),
                                        (change.position.y / canvasHeightPx).coerceIn(0f, 1f)
                                    )
                                }
                            )
                        }
                )
            }

            // 5. Interactive Crop Overlay
            if (activeTool == EditorTool.CROP) {
                CropOverlay(
                    cropState = cropState,
                    onCropChange = onCropChange,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 6. On-Device ML Kit Cutout Processing Shimmer Overlay
            if (isProcessingCutout) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xAA0A0B0F)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xE614161F)
                    ) {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = ElectricCyan, strokeWidth = 3.dp)
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = stringResource(R.string.processing_cutout),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 20.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        for (r in 0..rows) {
            for (c in 0..cols) {
                val color = if ((r + c) % 2 == 0) CheckerDark else CheckerLight
                drawRect(
                    color = color,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}

@Composable
fun OverlayLayersStack(
    layers: List<OverlayLayer>,
    selectedLayerId: String?,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    enabled: Boolean,
    onSelectLayer: (String?) -> Unit,
    onTransformLayer: (String, Float, Float, Float, Float) -> Unit,
    onDeleteSelectedLayer: () -> Unit,
    onEditTextLayer: (String) -> Unit
) {
    val density = LocalDensity.current
    val minDimPx = min(canvasWidthPx, canvasHeightPx)

    layers.forEach { layer ->
        val isSelected = layer.id == selectedLayerId
        val cx = layer.normX * canvasWidthPx
        val cy = layer.normY * canvasHeightPx

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(cx.roundToInt(), cy.roundToInt())
                }
                .graphicsLayer {
                    translationX = -size.width / 2f
                    translationY = -size.height / 2f
                    rotationZ = layer.rotation
                }
                .pointerInput(layer.id, enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onTap = { onSelectLayer(layer.id) },
                        onDoubleTap = {
                            if (layer is OverlayLayer.TextLayer) {
                                onSelectLayer(layer.id)
                                onEditTextLayer(layer.id)
                            }
                        }
                    )
                }
                .pointerInput(layer.id, enabled) {
                    if (!enabled) return@pointerInput
                    detectTransformGestures { _, pan, zoom, rotation ->
                        onSelectLayer(layer.id)
                        onTransformLayer(
                            layer.id,
                            pan.x / canvasWidthPx,
                            pan.y / canvasHeightPx,
                            zoom,
                            rotation
                        )
                    }
                }
        ) {
            Box(
                modifier = if (isSelected) {
                    Modifier
                        .border(1.5.dp, ElectricCyan, RoundedCornerShape(8.dp))
                        .padding(6.dp)
                } else {
                    Modifier.padding(6.dp)
                }
            ) {
                when (layer) {
                    is OverlayLayer.TextLayer -> {
                        val fontSp = with(density) {
                            (minDimPx * 0.082f * layer.scale.coerceIn(0.3f, 3.5f)).toSp()
                        }
                        val family = remember(layer.fontChoice) {
                            FontFamily(Font(layer.fontChoice.fontRes))
                        }
                        val bgAlpha = layer.bgPillAlpha.coerceIn(0f, 1f)
                        val textAlign = when (layer.align) {
                            TextAlignOption.LEFT -> TextAlign.Start
                            TextAlignOption.CENTER -> TextAlign.Center
                            TextAlignOption.RIGHT -> TextAlign.End
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(layer.bgPillColorArgb).copy(alpha = bgAlpha))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (layer.strokeEnabled) {
                                Text(
                                    text = layer.text,
                                    color = if (layer.colorArgb == 0xFF0A0B0F.toInt()) Color.White else Color.Black,
                                    textAlign = textAlign,
                                    style = TextStyle(
                                        fontFamily = family,
                                        fontSize = fontSp,
                                        fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                                        fontStyle = if (layer.italic) FontStyle.Italic else FontStyle.Normal
                                    ),
                                    modifier = Modifier.offset(1.5.dp, 1.5.dp)
                                )
                            }
                            Text(
                                text = layer.text,
                                color = Color(layer.colorArgb),
                                textAlign = textAlign,
                                style = TextStyle(
                                    fontFamily = family,
                                    fontSize = fontSp,
                                    fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (layer.italic) FontStyle.Italic else FontStyle.Normal
                                )
                            )
                        }
                    }
                    is OverlayLayer.ImageLayer -> {
                        val baseSizeDp = with(density) {
                            (minDimPx * layer.scale.coerceIn(0.12f, 1.8f)).toDp()
                        }
                        val aspect = (layer.bitmap.width.toFloat() / layer.bitmap.height.coerceAtLeast(1).toFloat())
                            .coerceIn(0.35f, 3f)
                        val widthDp = if (aspect >= 1f) baseSizeDp else baseSizeDp * aspect
                        val heightDp = if (aspect >= 1f) baseSizeDp / aspect else baseSizeDp
                        val cornerDp = min(widthDp.value, heightDp.value).dp * layer.cornerRadiusFraction.coerceIn(0f, 0.5f)
                        Image(
                            bitmap = layer.bitmap.asImageBitmap(),
                            contentDescription = "Added picture layer",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = widthDp, height = heightDp)
                                .clip(RoundedCornerShape(cornerDp))
                                .alpha(layer.opacity.coerceIn(0.05f, 1f))
                                .graphicsLayer {
                                    scaleX = if (layer.flipHorizontal) -1f else 1f
                                }
                        )
                    }
                }
            }

            if (isSelected && enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 18.dp, y = (-18).dp)
                        .size(48.dp)
                        .clickable { onDeleteSelectedLayer() },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StudioCoral,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_delete_layer),
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }
        }
    }
}
