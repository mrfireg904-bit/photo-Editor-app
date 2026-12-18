package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs

object BackgroundSegmenter {

    /**
     * Runs bundled on-device ML Kit Selfie Segmentation (100% offline, instant first run)
     * and returns an ARGB_8888 alpha mask bitmap matching the dimensions of [source].
     */
    suspend fun generateSubjectMask(
        source: Bitmap,
        edgeFeather: Float = 0.25f
    ): Bitmap = withContext(Dispatchers.Default) {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        val segmenter = Segmentation.getClient(options)

        try {
            val mask = suspendCancellableCoroutine<Bitmap?> { continuation ->
                val image = InputImage.fromBitmap(source, 0)
                segmenter.process(image)
                    .addOnSuccessListener { result ->
                        try {
                            val maskBuffer = result.buffer
                            val mw = result.width
                            val mh = result.height
                            maskBuffer.rewind()

                            val pixels = IntArray(mw * mh)
                            val thresholdLow = (0.28f - edgeFeather * 0.16f).coerceIn(0.05f, 0.45f)
                            val thresholdHigh = (0.62f + edgeFeather * 0.24f).coerceIn(0.55f, 0.96f)
                            val range = (thresholdHigh - thresholdLow).coerceAtLeast(0.05f)

                            for (i in 0 until mw * mh) {
                                val conf = maskBuffer.float
                                val alphaNorm = ((conf - thresholdLow) / range).coerceIn(0f, 1f)
                                val a = (alphaNorm * 255f).toInt().coerceIn(0, 255)
                                pixels[i] = Color.argb(a, 255, 255, 255)
                            }
                            val rawMask = Bitmap.createBitmap(pixels, mw, mh, Bitmap.Config.ARGB_8888)
                            val scaled = if (mw == source.width && mh == source.height) {
                                rawMask
                            } else {
                                Bitmap.createScaledBitmap(rawMask, source.width, source.height, true)
                            }
                            if (continuation.isActive) {
                                continuation.resume(scaled)
                            }
                        } catch (_: Exception) {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) continuation.resume(null)
                    }
            }
            mask ?: buildCornerColorFallbackMask(source)
        } catch (_: Exception) {
            buildCornerColorFallbackMask(source)
        } finally {
            try {
                segmenter.close()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Soft studio fallback if ML Kit encounters a non-portrait object or error.
     * Samples the four corner pixels to estimate a uniform backdrop color and masks similar pixels.
     */
    private fun buildCornerColorFallbackMask(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val samples = listOf(
            source.getPixel(2.coerceAtMost(w - 1), 2.coerceAtMost(h - 1)),
            source.getPixel((w - 3).coerceAtLeast(0), 2.coerceAtMost(h - 1)),
            source.getPixel(2.coerceAtMost(w - 1), (h - 3).coerceAtLeast(0)),
            source.getPixel((w - 3).coerceAtLeast(0), (h - 3).coerceAtLeast(0))
        )
        val avgR = samples.sumOf { Color.red(it) } / samples.size
        val avgG = samples.sumOf { Color.green(it) } / samples.size
        val avgB = samples.sumOf { Color.blue(it) } / samples.size

        val srcPixels = IntArray(w * h)
        val maskPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        for (i in srcPixels.indices) {
            val px = srcPixels[i]
            val dr = abs(Color.red(px) - avgR)
            val dg = abs(Color.green(px) - avgG)
            val db = abs(Color.blue(px) - avgB)
            val dist = (dr + dg + db) / 3f
            val alpha = ((dist - 22f) / 30f).coerceIn(0f, 1f)
            val a = (alpha * 255f).toInt()
            maskPixels[i] = Color.argb(a, 255, 255, 255)
        }
        return Bitmap.createBitmap(maskPixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
