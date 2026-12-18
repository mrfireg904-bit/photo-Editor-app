package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.model.CollageTemplate
import com.example.model.CropState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object BitmapEngine {
    private const val MAX_WORKING_DIM = 1920

    suspend fun decodeFromUri(context: Context, uri: Uri, maxDim: Int = MAX_WORKING_DIM): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val rotation = readExifRotation(context, uri)
                val oriented = if (rotation != 0) rotateBitmap(raw, rotation) else raw
                downscaleIfNeeded(oriented, maxDim)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun decodeFromDrawable(
        context: Context,
        @DrawableRes resId: Int,
        maxDim: Int = MAX_WORKING_DIM
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return@withContext null
            downscaleIfNeeded(raw, maxDim)
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while ((largest / sample) > maxDim * 1.4f) {
            sample *= 2
        }
        return sample
    }

    private fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun downscaleIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(src.width, src.height)
        if (maxSide <= maxDim) return src.copy(Bitmap.Config.ARGB_8888, false)
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val w = (src.width * scale).roundToInt().coerceAtLeast(1)
        val h = (src.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    fun applyCropAndTransform(src: Bitmap, crop: CropState): Bitmap {
        val matrix = Matrix()
        if (crop.rotationDegrees % 360 != 0) {
            matrix.postRotate(crop.rotationDegrees.toFloat())
        }
        val sx = if (crop.flipHorizontal) -1f else 1f
        val sy = if (crop.flipVertical) -1f else 1f
        if (sx != 1f || sy != 1f) {
            matrix.postScale(sx, sy)
        }
        val transformed = if (!matrix.isIdentity) {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        } else {
            src
        }

        val l = (crop.left.coerceIn(0f, 0.98f) * transformed.width).roundToInt()
        val t = (crop.top.coerceIn(0f, 0.98f) * transformed.height).roundToInt()
        val r = (crop.right.coerceIn(crop.left + 0.02f, 1f) * transformed.width).roundToInt()
        val b = (crop.bottom.coerceIn(crop.top + 0.02f, 1f) * transformed.height).roundToInt()
        val cw = (r - l).coerceIn(16, transformed.width - l)
        val ch = (b - t).coerceIn(16, transformed.height - t)
        return Bitmap.createBitmap(transformed, l, t, cw, ch)
    }

    fun applyMaskToBitmap(source: Bitmap, mask: Bitmap): Bitmap {
        val scaledMask = if (mask.width == source.width && mask.height == source.height) {
            mask
        } else {
            Bitmap.createScaledBitmap(mask, source.width, source.height, true)
        }
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(source, 0f, 0f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        canvas.drawBitmap(scaledMask, 0f, 0f, paint)
        paint.xfermode = null
        return output
    }

    fun createSolidWhiteMask(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.WHITE)
        return bmp
    }

    fun paintMaskBrush(
        mask: Bitmap,
        normX: Float,
        normY: Float,
        radiusFraction: Float,
        isErase: Boolean
    ): Bitmap {
        val mutable = if (mask.isMutable) {
            mask.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            mask.copy(Bitmap.Config.ARGB_8888, true)
        }
        val canvas = Canvas(mutable)
        val cx = normX * mutable.width
        val cy = normY * mutable.height
        val radius = (radiusFraction * min(mutable.width, mutable.height)).coerceAtLeast(8f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (isErase) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                color = Color.TRANSPARENT
            } else {
                color = Color.WHITE
            }
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, paint)
        return mutable
    }

    fun createBlurredCopy(src: Bitmap, radiusFactor: Float = 0.65f): Bitmap {
        val factor = (0.06f + (1f - radiusFactor.coerceIn(0f, 1f)) * 0.14f)
        val sw = max(24, (src.width * factor).roundToInt())
        val sh = max(24, (src.height * factor).roundToInt())
        val tiny = Bitmap.createScaledBitmap(src, sw, sh, true)
        val blurredSmall = boxBlur(tiny, passes = 2)
        return Bitmap.createScaledBitmap(blurredSmall, src.width, src.height, true)
    }

    private fun boxBlur(src: Bitmap, passes: Int): Bitmap {
        var cur = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = cur.width
        val h = cur.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        val radius = 2

        repeat(passes) {
            cur.getPixels(pixels, 0, w, 0, 0, w, h)
            // Horizontal pass
            for (y in 0 until h) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                val rowOff = y * w
                for (dx in -radius..radius) {
                    val px = pixels[rowOff + dx.coerceIn(0, w - 1)]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                val div = radius * 2 + 1
                for (x in 0 until w) {
                    out[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outIdx = (x - radius).coerceIn(0, w - 1)
                    val inIdx = (x + radius + 1).coerceIn(0, w - 1)
                    val pOut = pixels[rowOff + outIdx]
                    val pIn = pixels[rowOff + inIdx]
                    rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                    gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dy in -radius..radius) {
                    val px = out[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                val div = radius * 2 + 1
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outIdx = (y - radius).coerceIn(0, h - 1)
                    val inIdx = (y + radius + 1).coerceIn(0, h - 1)
                    val pOut = out[outIdx * w + x]
                    val pIn = out[inIdx * w + x]
                    rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                    gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                    bSum += (pIn and 0xFF) - (pOut and 0xFF)
                }
            }
            cur.setPixels(pixels, 0, w, 0, 0, w, h)
        }
        return cur
    }

    fun collageNormalizedRects(template: CollageTemplate): List<RectF> = when (template) {
        CollageTemplate.TWO_VERTICAL -> listOf(
            RectF(0f, 0f, 0.5f, 1f),
            RectF(0.5f, 0f, 1f, 1f)
        )
        CollageTemplate.TWO_HORIZONTAL -> listOf(
            RectF(0f, 0f, 1f, 0.5f),
            RectF(0f, 0.5f, 1f, 1f)
        )
        CollageTemplate.THREE_LEFT -> listOf(
            RectF(0f, 0f, 0.52f, 1f),
            RectF(0.52f, 0f, 1f, 0.5f),
            RectF(0.52f, 0.5f, 1f, 1f)
        )
        CollageTemplate.THREE_TOP -> listOf(
            RectF(0f, 0f, 1f, 0.52f),
            RectF(0f, 0.52f, 0.5f, 1f),
            RectF(0.5f, 0.52f, 1f, 1f)
        )
        CollageTemplate.FOUR_GRID -> listOf(
            RectF(0f, 0f, 0.5f, 0.5f),
            RectF(0.5f, 0f, 1f, 0.5f),
            RectF(0f, 0.5f, 0.5f, 1f),
            RectF(0.5f, 0.5f, 1f, 1f)
        )
        CollageTemplate.SIX_GRID -> listOf(
            RectF(0f, 0f, 1f / 3f, 0.5f),
            RectF(1f / 3f, 0f, 2f / 3f, 0.5f),
            RectF(2f / 3f, 0f, 1f, 0.5f),
            RectF(0f, 0.5f, 1f / 3f, 1f),
            RectF(1f / 3f, 0.5f, 2f / 3f, 1f),
            RectF(2f / 3f, 0.5f, 1f, 1f)
        )
    }

    fun pickTemplateForCount(count: Int): CollageTemplate = when {
        count <= 2 -> CollageTemplate.TWO_VERTICAL
        count == 3 -> CollageTemplate.THREE_LEFT
        count == 4 -> CollageTemplate.FOUR_GRID
        else -> CollageTemplate.SIX_GRID
    }
}
