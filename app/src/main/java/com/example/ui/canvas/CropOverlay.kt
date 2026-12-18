package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.CropState
import com.example.ui.theme.ElectricCyan
import kotlin.math.hypot

private enum class CropHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    INSIDE
}

@Composable
fun CropOverlay(
    cropState: CropState,
    onCropChange: (Float, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCrop by rememberUpdatedState(cropState)
    val latestCallback by rememberUpdatedState(onCropChange)
    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val c = latestCrop
                        val l = c.left * w
                        val t = c.top * h
                        val r = c.right * w
                        val b = c.bottom * h
                        val hitRadius = 48.dp.toPx()

                        activeHandle = when {
                            hypot(start.x - l, start.y - t) <= hitRadius -> CropHandle.TOP_LEFT
                            hypot(start.x - r, start.y - t) <= hitRadius -> CropHandle.TOP_RIGHT
                            hypot(start.x - l, start.y - b) <= hitRadius -> CropHandle.BOTTOM_LEFT
                            hypot(start.x - r, start.y - b) <= hitRadius -> CropHandle.BOTTOM_RIGHT
                            start.x in l..r && start.y in t..b -> CropHandle.INSIDE
                            else -> CropHandle.NONE
                        }
                    },
                    onDragEnd = { activeHandle = CropHandle.NONE },
                    onDragCancel = { activeHandle = CropHandle.NONE },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val dx = dragAmount.x / w
                        val dy = dragAmount.y / h
                        val c = latestCrop

                        when (activeHandle) {
                            CropHandle.TOP_LEFT -> latestCallback(
                                (c.left + dx).coerceIn(0f, c.right - 0.14f),
                                (c.top + dy).coerceIn(0f, c.bottom - 0.14f),
                                c.right,
                                c.bottom
                            )
                            CropHandle.TOP_RIGHT -> latestCallback(
                                c.left,
                                (c.top + dy).coerceIn(0f, c.bottom - 0.14f),
                                (c.right + dx).coerceIn(c.left + 0.14f, 1f),
                                c.bottom
                            )
                            CropHandle.BOTTOM_LEFT -> latestCallback(
                                (c.left + dx).coerceIn(0f, c.right - 0.14f),
                                c.top,
                                c.right,
                                (c.bottom + dy).coerceIn(c.top + 0.14f, 1f)
                            )
                            CropHandle.BOTTOM_RIGHT -> latestCallback(
                                c.left,
                                c.top,
                                (c.right + dx).coerceIn(c.left + 0.14f, 1f),
                                (c.bottom + dy).coerceIn(c.top + 0.14f, 1f)
                            )
                            CropHandle.INSIDE -> {
                                val boxW = c.right - c.left
                                val boxH = c.bottom - c.top
                                val nl = (c.left + dx).coerceIn(0f, 1f - boxW)
                                val nt = (c.top + dy).coerceIn(0f, 1f - boxH)
                                latestCallback(nl, nt, nl + boxW, nt + boxH)
                            }
                            CropHandle.NONE -> Unit
                        }
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val l = cropState.left * w
        val t = cropState.top * h
        val r = cropState.right * w
        val b = cropState.bottom * h
        val rectW = r - l
        val rectH = b - t

        // Dim outer regions
        val dimColor = Color(0x99050608)
        drawRect(dimColor, Offset.Zero, Size(w, t))
        drawRect(dimColor, Offset(0f, b), Size(w, h - b))
        drawRect(dimColor, Offset(0f, t), Size(l, rectH))
        drawRect(dimColor, Offset(r, t), Size(w - r, rectH))

        // Crisp border & Rule-of-thirds grid
        drawRect(
            color = Color.White,
            topLeft = Offset(l, t),
            size = Size(rectW, rectH),
            style = Stroke(width = 2.dp.toPx())
        )
        val gridColor = Color.White.copy(alpha = 0.35f)
        for (i in 1..2) {
            val gx = l + rectW * (i / 3f)
            val gy = t + rectH * (i / 3f)
            drawLine(gridColor, Offset(gx, t), Offset(gx, b), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(l, gy), Offset(r, gy), strokeWidth = 1.dp.toPx())
        }

        // L-shaped Electric Cyan corner handles
        val handleLen = 22.dp.toPx()
        val handleStroke = 4.dp.toPx()
        drawLine(ElectricCyan, Offset(l, t), Offset(l + handleLen, t), handleStroke)
        drawLine(ElectricCyan, Offset(l, t), Offset(l, t + handleLen), handleStroke)

        drawLine(ElectricCyan, Offset(r, t), Offset(r - handleLen, t), handleStroke)
        drawLine(ElectricCyan, Offset(r, t), Offset(r, t + handleLen), handleStroke)

        drawLine(ElectricCyan, Offset(l, b), Offset(l + handleLen, b), handleStroke)
        drawLine(ElectricCyan, Offset(l, b), Offset(l, b - handleLen), handleStroke)

        drawLine(ElectricCyan, Offset(r, b), Offset(r - handleLen, b), handleStroke)
        drawLine(ElectricCyan, Offset(r, b), Offset(r, b - handleLen), handleStroke)
    }
}
