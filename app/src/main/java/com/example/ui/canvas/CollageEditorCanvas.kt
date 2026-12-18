package com.example.ui.canvas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.engine.BitmapEngine
import com.example.model.CollageState
import com.example.model.OverlayLayer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioMuted
import kotlin.math.roundToInt

@Composable
fun CollageEditorCanvas(
    collageState: CollageState,
    layers: List<OverlayLayer>,
    selectedLayerId: String?,
    onCellTap: (Int) -> Unit,
    onSelectLayer: (String?) -> Unit,
    onTransformLayer: (String, Float, Float, Float, Float) -> Unit,
    onDeleteSelectedLayer: () -> Unit,
    onEditTextLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rects = BitmapEngine.collageNormalizedRects(collageState.template)
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(collageState.aspectRatio.ratio)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(collageState.borderColorArgb))
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val gapPx = with(density) { collageState.spacingDp.dp.toPx() }
            val cornerDp = collageState.cornerRadiusDp.dp

            rects.forEachIndexed { idx, rect ->
                val cell = collageState.cells.getOrNull(idx)
                val isSelected = idx == collageState.selectedCellIndex

                val leftPx = (rect.left * canvasWidthPx + gapPx * 0.5f).roundToInt()
                val topPx = (rect.top * canvasHeightPx + gapPx * 0.5f).roundToInt()
                val wPx = ((rect.width() * canvasWidthPx) - gapPx).roundToInt().coerceAtLeast(12)
                val hPx = ((rect.height() * canvasHeightPx) - gapPx).roundToInt().coerceAtLeast(12)
                val wDp = with(density) { wPx.toDp() }
                val hDp = with(density) { hPx.toDp() }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .size(width = wDp, height = hDp)
                        .clip(RoundedCornerShape(cornerDp))
                        .background(StudioCard)
                        .then(
                            if (isSelected) {
                                Modifier.border(3.dp, ElectricCyan, RoundedCornerShape(cornerDp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onCellTap(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    if (cell != null) {
                        Image(
                            bitmap = cell.bitmap.asImageBitmap(),
                            contentDescription = "Collage cell ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Add photo to cell ${idx + 1}",
                            tint = StudioMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Support Text & Add Photo layers right on top of the collage!
            OverlayLayersStack(
                layers = layers,
                selectedLayerId = selectedLayerId,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                enabled = true,
                onSelectLayer = onSelectLayer,
                onTransformLayer = onTransformLayer,
                onDeleteSelectedLayer = onDeleteSelectedLayer,
                onEditTextLayer = onEditTextLayer
            )
        }
    }
}
