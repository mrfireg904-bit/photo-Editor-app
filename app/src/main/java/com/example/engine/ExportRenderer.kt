package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.model.BackgroundConfig
import com.example.model.CollageState
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.OverlayLayer
import com.example.model.TextAlignOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ExportRenderer {

    fun renderPhotoComposition(
        context: Context,
        baseBitmap: Bitmap,
        maskBitmap: Bitmap?,
        blurredBitmap: Bitmap?,
        backgroundConfig: BackgroundConfig,
        layers: List<OverlayLayer>
    ): Bitmap {
        val w = baseBitmap.width
        val h = baseBitmap.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 1. Draw Background
        when (backgroundConfig) {
            BackgroundConfig.Original -> {
                canvas.drawBitmap(baseBitmap, 0f, 0f, paint)
            }
            BackgroundConfig.Transparent -> {
                // Keep transparent canvas
            }
            is BackgroundConfig.SolidColor -> {
                canvas.drawColor(backgroundConfig.colorArgb)
            }
            is BackgroundConfig.LinearGradientBg -> {
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        backgroundConfig.startArgb,
                        backgroundConfig.endArgb,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gradPaint)
            }
            is BackgroundConfig.BlurOriginal -> {
                val bg = blurredBitmap ?: BitmapEngine.createBlurredCopy(baseBitmap, backgroundConfig.blurStrength)
                drawCenterCrop(canvas, bg, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            }
            is BackgroundConfig.CustomImage -> {
                drawCenterCrop(canvas, backgroundConfig.bitmap, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
            }
        }

        // 2. Draw Foreground Subject (masked if background replaced)
        if (backgroundConfig != BackgroundConfig.Original && maskBitmap != null) {
            val cutout = BitmapEngine.applyMaskToBitmap(baseBitmap, maskBitmap)
            canvas.drawBitmap(cutout, 0f, 0f, paint)
        } else if (backgroundConfig == BackgroundConfig.Original) {
            // Already drawn
        } else {
            canvas.drawBitmap(baseBitmap, 0f, 0f, paint)
        }

        // 3. Draw Overlay Layers (Text & Picture)
        drawOverlayLayers(context, canvas, w.toFloat(), h.toFloat(), layers)

        return output
    }

    fun renderCollageComposition(
        context: Context,
        collage: CollageState,
        layers: List<OverlayLayer>
    ): Bitmap {
        val outputWidth = 1440
        val outputHeight = (outputWidth / collage.aspectRatio.ratio).roundToInt().coerceIn(720, 2560)
        val output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(collage.borderColorArgb)

        val scaleFactor = outputWidth / 360f
        val gap = collage.spacingDp * scaleFactor
        val radius = collage.cornerRadiusDp * scaleFactor
        val rects = BitmapEngine.collageNormalizedRects(collage.template)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        rects.forEachIndexed { index, normRect ->
            val cell = collage.cells.getOrNull(index) ?: return@forEachIndexed
            val left = normRect.left * outputWidth + gap * 0.5f
            val top = normRect.top * outputHeight + gap * 0.5f
            val right = normRect.right * outputWidth - gap * 0.5f
            val bottom = normRect.bottom * outputHeight - gap * 0.5f
            val dest = RectF(left, top, right, bottom)

            val clipPath = Path().apply {
                addRoundRect(dest, radius, radius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            drawCenterCropWithPanZoom(
                canvas = canvas,
                bitmap = cell.bitmap,
                dest = dest,
                zoom = cell.zoom,
                panX = cell.panX,
                panY = cell.panY,
                paint = paint
            )
            canvas.restore()
        }

        drawOverlayLayers(context, canvas, outputWidth.toFloat(), outputHeight.toFloat(), layers)
        return output
    }

    private fun drawOverlayLayers(
        context: Context,
        canvas: Canvas,
        canvasW: Float,
        canvasH: Float,
        layers: List<OverlayLayer>
    ) {
        val minDim = min(canvasW, canvasH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        layers.forEach { layer ->
            val cx = layer.normX * canvasW
            val cy = layer.normY * canvasH
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotation)

            when (layer) {
                is OverlayLayer.ImageLayer -> {
                    val baseTarget = minDim * layer.scale.coerceIn(0.08f, 2.5f)
                    val aspect = layer.bitmap.width.toFloat() / layer.bitmap.height.coerceAtLeast(1).toFloat()
                    val drawW = if (aspect >= 1f) baseTarget else baseTarget * aspect
                    val drawH = if (aspect >= 1f) baseTarget / aspect else baseTarget
                    val dest = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

                    if (layer.flipHorizontal) {
                        canvas.scale(-1f, 1f)
                    }
                    val radius = min(drawW, drawH) * layer.cornerRadiusFraction.coerceIn(0f, 0.5f)
                    val clip = Path().apply { addRoundRect(dest, radius, radius, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(clip)
                    paint.alpha = (layer.opacity.coerceIn(0.05f, 1f) * 255f).roundToInt()
                    canvas.drawBitmap(layer.bitmap, null, dest, paint)
                    paint.alpha = 255
                    canvas.restore()
                }
                is OverlayLayer.TextLayer -> {
                    val fontSizePx = (minDim * 0.082f * layer.scale.coerceIn(0.3f, 3.5f)).coerceAtLeast(18f)
                    val baseTypeface = ResourcesCompat.getFont(context, layer.fontChoice.fontRes) ?: Typeface.DEFAULT
                    val style = when {
                        layer.bold && layer.italic -> Typeface.BOLD_ITALIC
                        layer.bold -> Typeface.BOLD
                        layer.italic -> Typeface.ITALIC
                        else -> Typeface.NORMAL
                    }
                    val typeface = Typeface.create(baseTypeface, style)

                    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = fontSizePx
                        color = layer.colorArgb
                        this.typeface = typeface
                    }
                    val maxWidth = (canvasW * 0.85f).roundToInt().coerceAtLeast(100)
                    val desiredWidth = layer.text.lines().maxOfOrNull { line ->
                        textPaint.measureText(line).toInt()
                    } ?: 100
                    val layoutWidth = desiredWidth.coerceIn(1, maxWidth)

                    val align = when (layer.align) {
                        TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
                        TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
                        TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                    }

                    val layout = StaticLayout.Builder
                        .obtain(layer.text, 0, layer.text.length, textPaint, layoutWidth)
                        .setAlignment(align)
                        .setLineSpacing(0f, 1.15f)
                        .build()

                    val padX = fontSizePx * 0.42f
                    val padY = fontSizePx * 0.24f
                    val boxW = layout.width + padX * 2f
                    val boxH = layout.height + padY * 2f

                    if (layer.bgPillAlpha > 0.02f) {
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            val rgb = layer.bgPillColorArgb and 0x00FFFFFF
                            color = ((layer.bgPillAlpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24) or rgb
                        }
                        canvas.drawRoundRect(
                            RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f),
                            fontSizePx * 0.35f,
                            fontSizePx * 0.35f,
                            bgPaint
                        )
                    }

                    canvas.save()
                    canvas.translate(-layout.width / 2f, -layout.height / 2f)
                    if (layer.strokeEnabled) {
                        val strokePaint = TextPaint(textPaint).apply {
                            this.style = Paint.Style.STROKE
                            strokeWidth = (fontSizePx * 0.085f).coerceAtLeast(2f)
                            strokeJoin = Paint.Join.ROUND
                            color = if (isColorDark(layer.colorArgb)) Color.WHITE else Color.BLACK
                        }
                        val strokeLayout = StaticLayout.Builder
                            .obtain(layer.text, 0, layer.text.length, strokePaint, layoutWidth)
                            .setAlignment(align)
                            .setLineSpacing(0f, 1.15f)
                            .build()
                        strokeLayout.draw(canvas)
                    }
                    layout.draw(canvas)
                    canvas.restore()
                }
            }
            canvas.restore()
        }
    }

    private fun isColorDark(argb: Int): Boolean {
        val lum = (0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)) / 255.0
        return lum < 0.45
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, dest: RectF, paint: Paint) {
        drawCenterCropWithPanZoom(canvas, bitmap, dest, 1f, 0f, 0f, paint)
    }

    private fun drawCenterCropWithPanZoom(
        canvas: Canvas,
        bitmap: Bitmap,
        dest: RectF,
        zoom: Float,
        panX: Float,
        panY: Float,
        paint: Paint
    ) {
        val scale = max(dest.width() / bitmap.width, dest.height() / bitmap.height) * zoom.coerceIn(1f, 3.5f)
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val extraW = (drawW - dest.width()).coerceAtLeast(0f)
        val extraH = (drawH - dest.height()).coerceAtLeast(0f)
        val left = dest.centerX() - drawW / 2f + (panX.coerceIn(-1f, 1f) * extraW * 0.5f)
        val top = dest.centerY() - drawH / 2f + (panY.coerceIn(-1f, 1f) * extraH * 0.5f)
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), RectF(left, top, left + drawW, top + drawH), paint)
    }

    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        quality: ExportQuality
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = "LuminaCut_${System.currentTimeMillis()}.${format.extension}"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LuminaCut")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null

        try {
            resolver.openOutputStream(uri)?.use { stream ->
                val compressFormat = if (format == ExportFormat.PNG) {
                    Bitmap.CompressFormat.PNG
                } else {
                    Bitmap.CompressFormat.JPEG
                }
                val q = if (format == ExportFormat.PNG) 100 else quality.jpegQuality
                bitmap.compress(compressFormat, q, stream)
            } ?: throw IllegalStateException("Failed to open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completeValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, completeValues, null, null)
            }
            uri
        } catch (_: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
            }
            null
        }
    }

    suspend fun createShareCacheUri(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        quality: ExportQuality
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "luminacut_share_${System.currentTimeMillis()}.${format.extension}")
            FileOutputStream(file).use { out ->
                val compressFormat = if (format == ExportFormat.PNG) {
                    Bitmap.CompressFormat.PNG
                } else {
                    Bitmap.CompressFormat.JPEG
                }
                val q = if (format == ExportFormat.PNG) 100 else quality.jpegQuality
                bitmap.compress(compressFormat, q, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }
}
