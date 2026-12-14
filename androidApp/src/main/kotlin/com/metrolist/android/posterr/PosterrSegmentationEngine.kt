/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

data class PosterrSegmentationResult(
    val originalPhoto: Bitmap,
    val alphaMask: Bitmap,
    val confidenceValues: FloatArray?,
    val subjectDetected: Boolean,
)

class PosterrSegmentationEngine(
    private val context: Context,
) {
    @Volatile
    private var segmenter: SubjectSegmenter? = null

    private fun obtainSegmenter(): SubjectSegmenter? {
        segmenter?.let { return it }
        return runCatching {
            SubjectSegmentation.getClient(
                SubjectSegmenterOptions
                    .Builder()
                    .enableForegroundConfidenceMask()
                    .build(),
            )
        }.getOrNull()?.also { segmenter = it }
    }

    suspend fun decodeOrientedBitmap(
        uri: Uri,
        maxDimension: Int = 2048,
    ): Bitmap =
        withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (longest / sampleSize > maxDimension) sampleSize *= 2

            val decodeOpts =
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            val raw =
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: error("Unable to decode selected image")

            val orientation =
                context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

            applyExifRotation(raw, orientation)
        }

    suspend fun segmentForeground(
        original: Bitmap,
        threshold: Float = 0.50f,
        edgeSoftness: Float = 0.25f,
        onProgress: (Float) -> Unit = {},
    ): PosterrSegmentationResult =
        withContext(Dispatchers.Default) {
            onProgress(0.15f)
            val width = original.width
            val height = original.height
            val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val inputImage = InputImage.fromBitmap(original, 0)
            onProgress(0.35f)

            val client =
                obtainSegmenter()
                    ?: return@withContext PosterrSegmentationResult(
                        originalPhoto = original,
                        alphaMask = maskBitmap,
                        confidenceValues = null,
                        subjectDetected = false,
                    )

            val result =
                runCatching { client.process(inputImage).await() }
                    .getOrNull()
                    ?: return@withContext PosterrSegmentationResult(
                        originalPhoto = original,
                        alphaMask = maskBitmap,
                        confidenceValues = null,
                        subjectDetected = false,
                    )

            onProgress(0.70f)
            val confidenceBuffer =
                result.foregroundConfidenceMask
                    ?: return@withContext PosterrSegmentationResult(
                        originalPhoto = original,
                        alphaMask = maskBitmap,
                        confidenceValues = null,
                        subjectDetected = false,
                    )

            confidenceBuffer.rewind()
            val totalPixels = width * height
            val confidence = FloatArray(totalPixels)
            for (i in 0 until totalPixels) {
                confidence[i] = confidenceBuffer.get().coerceIn(0f, 1f)
            }

            val foregroundCount =
                writeRefinedMaskPixels(
                    target = maskBitmap,
                    confidence = confidence,
                    threshold = threshold,
                    edgeSoftness = edgeSoftness,
                )
            onProgress(1f)

            val coverage = foregroundCount.toFloat() / totalPixels.coerceAtLeast(1)
            PosterrSegmentationResult(
                originalPhoto = original,
                alphaMask = maskBitmap,
                confidenceValues = confidence,
                subjectDetected = coverage in 0.01f..0.97f,
            )
        }

    suspend fun refineMaskFromConfidence(
        width: Int,
        height: Int,
        confidence: FloatArray,
        threshold: Float,
        edgeSoftness: Float,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            writeRefinedMaskPixels(maskBitmap, confidence, threshold, edgeSoftness)
            maskBitmap
        }

    private fun writeRefinedMaskPixels(
        target: Bitmap,
        confidence: FloatArray,
        threshold: Float,
        edgeSoftness: Float,
    ): Int {
        val width = target.width
        val height = target.height
        val safeSoftness = edgeSoftness.coerceIn(0.02f, 0.45f)
        val edge0 = (threshold - safeSoftness).coerceIn(0f, 0.96f)
        val edge1 = (threshold + safeSoftness).coerceIn(edge0 + 0.02f, 1f)
        val pixels = IntArray(width * height)
        var foregroundCount = 0
        val limit = minOf(pixels.size, confidence.size)
        for (i in 0 until limit) {
            val softened = smoothstep(edge0, edge1, confidence[i])
            val alpha = (softened * 255f).roundToInt().coerceIn(0, 255)
            if (alpha > 128) foregroundCount++
            pixels[i] = Color.argb(alpha, 255, 255, 255)
        }
        target.setPixels(pixels, 0, width, 0, 0, width, height)
        return foregroundCount
    }

    fun applyBrushStroke(
        mask: Bitmap,
        xPx: Float,
        yPx: Float,
        radiusPx: Float,
        addForeground: Boolean,
        feather: Float = 0.35f,
    ) {
        val canvas = Canvas(mask)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (addForeground) Color.WHITE else Color.TRANSPARENT
                xfermode = PorterDuffXfermode(if (addForeground) PorterDuff.Mode.SRC_OVER else PorterDuff.Mode.CLEAR)
                if (feather > 0.02f) {
                    maskFilter = BlurMaskFilter((radiusPx * feather).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                }
            }
        canvas.drawCircle(xPx, yPx, radiusPx, paint)
    }

    fun invertMask(mask: Bitmap): Bitmap {
        val width = mask.width
        val height = mask.height
        val pixels = IntArray(width * height)
        mask.getPixels(pixels, 0, width, 0, 0, width, height)
        for (i in pixels.indices) {
            val alpha = 255 - Color.alpha(pixels[i])
            pixels[i] = Color.argb(alpha, 255, 255, 255)
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun clearMask(width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)

    fun copyMask(mask: Bitmap): Bitmap = mask.copy(Bitmap.Config.ARGB_8888, true)

    fun buildForegroundCutout(
        original: Bitmap,
        alphaMask: Bitmap,
    ): Bitmap {
        val cutout = Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(cutout)
        canvas.drawBitmap(original, 0f, 0f, null)
        val maskPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
        canvas.drawBitmap(alphaMask, 0f, 0f, maskPaint)
        return cutout
    }

    fun close() {
        runCatching { segmenter?.close() }
        segmenter = null
    }

    private fun smoothstep(
        edge0: Float,
        edge1: Float,
        x: Float,
    ): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun applyExifRotation(
        bitmap: Bitmap,
        orientation: Int,
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }
}
