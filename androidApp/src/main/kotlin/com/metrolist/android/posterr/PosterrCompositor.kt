/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

enum class PosterrCardStyle(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    DARK_OBSIDIAN("Obsidian"),
    LIGHT_FROST("Light Frost"),
    MINIMAL("Minimal"),
    CLASSIC_PLAYER("Classic"),
}

enum class PosterrAspectRatio(
    val label: String,
    val ratio: Float?,
) {
    ORIGINAL("Original", null),
    STORY_9_16("9:16 Story", 9f / 16f),
    PORTRAIT_4_5("4:5 Poster", 4f / 5f),
    SQUARE_1_1("1:1 Square", 1f),
}

data class PosterrCardModel(
    val id: String,
    val title: String,
    val artist: String,
    val albumName: String = "",
    val durationLabel: String = "3:28",
    val elapsedLabel: String = "2:14",
    val progress: Float = 0.62f,
    val isFavorite: Boolean = true,
    val artwork: Bitmap? = null,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.35f,
    val scale: Float = 1f,
    val rotationZDeg: Float = -6f,
    val perspectiveXDeg: Float = 0f,
    val perspectiveYDeg: Float = 8f,
    val opacity: Float = 0.92f,
    val shadowRadius: Float = 26f,
    val style: PosterrCardStyle = PosterrCardStyle.LIQUID_GLASS,
    val blueAccent: Boolean = true,
    val sparkleHighlight: Boolean = true,
    val fontScale: Float = 1f,
    val customAccentArgb: Int? = null,
)

data class PosterrBackgroundTuning(
    val dimAlpha: Float = 0.14f,
    val vignetteStrength: Float = 0.25f,
    val showWatermark: Boolean = true,
    val aspectRatio: PosterrAspectRatio = PosterrAspectRatio.ORIGINAL,
    val showMaskOverlay: Boolean = false,
    val bgScale: Float = 1f,
    val bgOffsetX: Float = 0f,
    val bgOffsetY: Float = 0f,
)

object PosterrCompositor {
    fun resolveOutputDimensions(
        photoWidth: Int,
        photoHeight: Int,
        aspectRatio: PosterrAspectRatio,
        maxEdge: Int? = null,
    ): Pair<Int, Int> {
        val safeW = photoWidth.coerceAtLeast(1)
        val safeH = photoHeight.coerceAtLeast(1)
        val targetRatio = aspectRatio.ratio ?: (safeW.toFloat() / safeH.toFloat())
        var outW: Int
        var outH: Int
        if (safeW.toFloat() / safeH.toFloat() > targetRatio) {
            outH = safeH
            outW = (safeH * targetRatio).roundToInt().coerceAtLeast(1)
        } else {
            outW = safeW
            outH = (safeW / targetRatio).roundToInt().coerceAtLeast(1)
        }
        if (maxEdge != null && maxOf(outW, outH) > maxEdge) {
            val scale = maxEdge.toFloat() / maxOf(outW, outH).toFloat()
            outW = (outW * scale).roundToInt().coerceAtLeast(1)
            outH = (outH * scale).roundToInt().coerceAtLeast(1)
        }
        return outW to outH
    }

    fun computeCenterCropRect(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
    ): Rect {
        val srcRatio = srcWidth.toFloat() / srcHeight.coerceAtLeast(1).toFloat()
        val dstRatio = dstWidth.toFloat() / dstHeight.coerceAtLeast(1).toFloat()
        return if (srcRatio > dstRatio) {
            val cropW = (srcHeight * dstRatio).roundToInt().coerceIn(1, srcWidth)
            val left = ((srcWidth - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, srcHeight)
        } else {
            val cropH = (srcWidth / dstRatio).roundToInt().coerceIn(1, srcHeight)
            val top = ((srcHeight - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, srcWidth, top + cropH)
        }
    }

    private fun drawTransformedLayer(
        canvas: Canvas,
        bitmap: Bitmap,
        resolvedW: Int,
        resolvedH: Int,
        tuning: PosterrBackgroundTuning,
        paint: Paint,
    ) {
        val srcCrop = computeCenterCropRect(bitmap.width, bitmap.height, resolvedW, resolvedH)
        val dstRect = RectF(0f, 0f, resolvedW.toFloat(), resolvedH.toFloat())
        val scale = tuning.bgScale.coerceIn(1f, 2.2f)
        val tx = tuning.bgOffsetX.coerceIn(-0.45f, 0.45f) * resolvedW
        val ty = tuning.bgOffsetY.coerceIn(-0.45f, 0.45f) * resolvedH
        if (scale <= 1.001f && tx == 0f && ty == 0f) {
            canvas.drawBitmap(bitmap, srcCrop, dstRect, paint)
        } else {
            canvas.save()
            canvas.translate(resolvedW * 0.5f + tx, resolvedH * 0.5f + ty)
            canvas.scale(scale, scale)
            canvas.translate(-resolvedW * 0.5f, -resolvedH * 0.5f)
            canvas.drawBitmap(bitmap, srcCrop, dstRect, paint)
            canvas.restore()
        }
    }

    /**
     * Genuine 3-layer compositing pipeline:
     * Layer 1: Original full background photo (center-cropped & transformed).
     * Layer 2: Stylized music cards, typography, and depth shadows.
     * Layer 3: Extracted foreground subject cutout using the exact same framing transform.
     */
    fun renderComposite(
        originalPhoto: Bitmap,
        foregroundCutout: Bitmap?,
        cards: List<PosterrCardModel>,
        tuning: PosterrBackgroundTuning = PosterrBackgroundTuning(),
        outputWidth: Int? = null,
        outputHeight: Int? = null,
        alphaMaskForOverlay: Bitmap? = null,
    ): Bitmap {
        val (resolvedW, resolvedH) =
            if (outputWidth != null && outputHeight != null) {
                outputWidth.coerceAtLeast(1) to outputHeight.coerceAtLeast(1)
            } else {
                resolveOutputDimensions(originalPhoto.width, originalPhoto.height, tuning.aspectRatio)
            }

        val output = Bitmap.createBitmap(resolvedW, resolvedH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val dstRect = RectF(0f, 0f, resolvedW.toFloat(), resolvedH.toFloat())
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawColor(Color.rgb(8, 9, 12))

        // Layer 1: Original background photograph
        drawTransformedLayer(canvas, originalPhoto, resolvedW, resolvedH, tuning, bitmapPaint)

        if (tuning.dimAlpha > 0.005f) {
            canvas.drawColor(Color.argb((tuning.dimAlpha.coerceIn(0f, 0.7f) * 255).toInt(), 8, 9, 12))
        }
        if (tuning.vignetteStrength > 0.01f) {
            val vignettePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            resolvedW * 0.5f,
                            resolvedH * 0.5f,
                            maxOf(resolvedW, resolvedH) * 0.75f,
                            intArrayOf(Color.TRANSPARENT, Color.argb((tuning.vignetteStrength * 180).toInt(), 8, 9, 12)),
                            floatArrayOf(0.55f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(dstRect, vignettePaint)
        }

        // Layer 2: Music cards positioned behind the foreground subject
        val baseCardWidth = resolvedW * 0.36f
        val baseCardHeight = baseCardWidth * 1.42f
        cards.forEach { card ->
            drawMusicCard(
                canvas = canvas,
                card = card,
                centerX = card.normalizedX * resolvedW,
                centerY = card.normalizedY * resolvedH,
                cardWidth = baseCardWidth * card.scale,
                cardHeight = baseCardHeight * card.scale,
            )
        }

        // Layer 3: Extracted foreground subject overlapping & occluding the music cards
        if (foregroundCutout != null) {
            drawTransformedLayer(canvas, foregroundCutout, resolvedW, resolvedH, tuning, bitmapPaint)
        }

        // Optional Mask Inspection Tint (only during interactive Mask Edit preview)
        if (tuning.showMaskOverlay && alphaMaskForOverlay != null) {
            val overlayPaint =
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 115
                    colorFilter = PorterDuffColorFilter(Color.rgb(59, 130, 246), PorterDuff.Mode.SRC_IN)
                }
            drawTransformedLayer(canvas, alphaMaskForOverlay, resolvedW, resolvedH, tuning, overlayPaint)
        }

        if (tuning.showWatermark) {
            val wmPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(205, 255, 255, 255)
                    textSize = resolvedW * 0.025f
                    letterSpacing = 0.22f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(10f, 0f, 2f, Color.argb(165, 0, 0, 0))
                }
            canvas.drawText("VANSYC", resolvedW * 0.5f, resolvedH * 0.965f, wmPaint)
        }

        return output
    }

    private fun drawMusicCard(
        canvas: Canvas,
        card: PosterrCardModel,
        centerX: Float,
        centerY: Float,
        cardWidth: Float,
        cardHeight: Float,
    ) {
        val saveCount = canvas.save()

        val camera = Camera()
        val matrix = Matrix()
        camera.save()
        camera.rotateX(card.perspectiveXDeg)
        camera.rotateY(card.perspectiveYDeg)
        camera.rotateZ(-card.rotationZDeg)
        camera.getMatrix(matrix)
        camera.restore()
        matrix.preTranslate(-cardWidth / 2f, -cardHeight / 2f)
        matrix.postTranslate(centerX, centerY)
        canvas.concat(matrix)

        val rect = RectF(0f, 0f, cardWidth, cardHeight)
        val radius = cardWidth * 0.10f
        val alphaInt = (card.opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val isLight = card.style == PosterrCardStyle.LIGHT_FROST

        val bgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    when (card.style) {
                        PosterrCardStyle.LIQUID_GLASS ->
                            LinearGradient(
                                0f,
                                0f,
                                cardWidth,
                                cardHeight,
                                Color.argb((alphaInt * 0.88f).toInt(), 30, 35, 46),
                                Color.argb((alphaInt * 0.74f).toInt(), 12, 14, 20),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.DARK_OBSIDIAN ->
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb(alphaInt, 23, 25, 31),
                                Color.argb(alphaInt, 8, 9, 12),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.LIGHT_FROST ->
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb(alphaInt, 245, 247, 252),
                                Color.argb((alphaInt * 0.88f).toInt(), 215, 222, 234),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.MINIMAL ->
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb((alphaInt * 0.62f).toInt(), 20, 22, 28),
                                Color.argb((alphaInt * 0.62f).toInt(), 8, 9, 12),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.CLASSIC_PLAYER ->
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb(alphaInt, 28, 30, 38),
                                Color.argb(alphaInt, 14, 15, 20),
                                Shader.TileMode.CLAMP,
                            )
                    }
                if (card.shadowRadius > 0f) {
                    setShadowLayer(card.shadowRadius, 0f, card.shadowRadius * 0.35f, Color.argb(150, 0, 0, 0))
                }
            }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val resolvedAccentArgb =
            card.customAccentArgb ?: if (card.blueAccent) Color.rgb(59, 130, 246) else Color.WHITE
        val accentWithBorderAlpha = (resolvedAccentArgb and 0x00FFFFFF) or (170 shl 24)
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (cardWidth * 0.008f).coerceAtLeast(1.5f)
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        cardWidth,
                        cardHeight,
                        intArrayOf(
                            Color.argb(155, 255, 255, 255),
                            if (card.blueAccent || card.customAccentArgb != null) accentWithBorderAlpha else Color.argb(70, 255, 255, 255),
                            Color.argb(40, 255, 255, 255),
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val pad = cardWidth * 0.075f
        val artSize = cardWidth - pad * 2f
        val artRect = RectF(pad, pad, pad + artSize, pad + artSize)
        val artRadius = radius * 0.65f
        val artPath = Path().apply { addRoundRect(artRect, artRadius, artRadius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(artPath)
        if (card.artwork != null) {
            canvas.drawBitmap(card.artwork, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val fallback =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            artRect.left,
                            artRect.top,
                            artRect.right,
                            artRect.bottom,
                            Color.rgb(23, 25, 31),
                            resolvedAccentArgb,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(artRect, fallback)
        }
        canvas.restore()

        val clampedFont = card.fontScale.coerceIn(0.80f, 1.30f)
        val primaryText = if (isLight) Color.rgb(12, 14, 18) else Color.WHITE
        val secondaryText = if (isLight) Color.rgb(80, 88, 102) else Color.rgb(191, 197, 209)
        val textTop = artRect.bottom + cardHeight * 0.052f

        val titlePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryText
                textSize = cardWidth * 0.076f * clampedFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val ellipsizedTitle = TextUtils.ellipsize(card.title, titlePaint, artSize * 0.94f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, pad, textTop, titlePaint)

        val subtitleText =
            if (card.albumName.isNotBlank() && card.style == PosterrCardStyle.CLASSIC_PLAYER) {
                "${card.artist} • ${card.albumName}"
            } else {
                card.artist
            }
        val artistPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryText
                textSize = cardWidth * 0.054f * clampedFont
            }
        val ellipsizedArtist = TextUtils.ellipsize(subtitleText, artistPaint, artSize * 0.94f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedArtist, pad, textTop + cardWidth * 0.074f * clampedFont, artistPaint)

        val barY = textTop + cardWidth * 0.140f
        val barH = cardWidth * 0.018f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isLight) Color.argb(45, 0, 0, 0) else Color.argb(65, 255, 255, 255) }
        val fillPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (card.blueAccent || card.customAccentArgb != null) resolvedAccentArgb else primaryText
            }
        canvas.drawRoundRect(RectF(pad, barY, pad + artSize, barY + barH), barH, barH, trackPaint)
        canvas.drawRoundRect(RectF(pad, barY, pad + artSize * card.progress.coerceIn(0f, 1f), barY + barH), barH, barH, fillPaint)

        val timePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryText
                textSize = cardWidth * 0.043f
            }
        canvas.drawText(card.elapsedLabel, pad, barY + cardWidth * 0.060f, timePaint)
        timePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(card.durationLabel, pad + artSize, barY + cardWidth * 0.060f, timePaint)

        if (card.style != PosterrCardStyle.MINIMAL) {
            val ctrlY = cardHeight - pad * 1.15f
            val cx = cardWidth * 0.5f
            val iconSize = cardWidth * 0.064f
            val ctrlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryText }
            val barW = iconSize * 0.34f
            canvas.drawRoundRect(
                RectF(cx - iconSize * 0.45f, ctrlY - iconSize * 0.55f, cx - iconSize * 0.45f + barW, ctrlY + iconSize * 0.55f),
                4f,
                4f,
                ctrlPaint,
            )
            canvas.drawRoundRect(
                RectF(cx + iconSize * 0.11f, ctrlY - iconSize * 0.55f, cx + iconSize * 0.11f + barW, ctrlY + iconSize * 0.55f),
                4f,
                4f,
                ctrlPaint,
            )
            drawTriangle(canvas, cx - cardWidth * 0.18f, ctrlY, iconSize * 0.7f, pointRight = false, paint = ctrlPaint)
            drawTriangle(canvas, cx + cardWidth * 0.18f, ctrlY, iconSize * 0.7f, pointRight = true, paint = ctrlPaint)
        }

        if (card.sparkleHighlight && card.style == PosterrCardStyle.LIQUID_GLASS) {
            val sparklePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            cardWidth * 0.88f,
                            cardHeight * 0.08f,
                            cardWidth * 0.16f,
                            Color.argb(190, 255, 255, 255),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawCircle(cardWidth * 0.88f, cardHeight * 0.08f, cardWidth * 0.16f, sparklePaint)
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawTriangle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        pointRight: Boolean,
        paint: Paint,
    ) {
        val dir = if (pointRight) 1f else -1f
        val path =
            Path().apply {
                moveTo(cx + dir * size * 0.5f, cy)
                lineTo(cx - dir * size * 0.45f, cy - size * 0.52f)
                lineTo(cx - dir * size * 0.45f, cy + size * 0.52f)
                close()
            }
        canvas.drawPath(path, paint)
    }

    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        filename: String = "VANSYC_Posterr_${System.currentTimeMillis()}.png",
    ): Uri? =
        withContext(Dispatchers.IO) {
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VANSYC")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }

    suspend fun sharePoster(
        context: Context,
        bitmap: Bitmap,
    ) {
        val shareUri =
            withContext(Dispatchers.IO) {
                val outDir = File(context.cacheDir, "images").apply { mkdirs() }
                val file = File(outDir, "VANSYC_Posterr_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, "Share VANSYC Posterr"))
    }
}
