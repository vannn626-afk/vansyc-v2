/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PosterrCardStyle(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    MINIMAL_PLAYER("Minimal Vinyl"),
    ALBUM_ARTWORK("Album Artwork"),
    COMPACT_NOW_PLAYING("Compact Player"),
    FLOATING_WIDGET("Premium White"),
    PREMIUM_DARK("Minimal Obsidian"),
    CRYSTAL_BLUE("Crystal Blue"),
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
    val showProgress: Boolean = true,
    val showWaveform: Boolean = false,
    val fontScale: Float = 1f,
    val customAccentArgb: Int? = null,
    val behindSubject: Boolean = true,
)

data class PosterrTextOverlay(
    val id: String,
    val text: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.14f,
    val fontScale: Float = 1f,
    val colorArgb: Int = Color.WHITE,
    val withGlassPill: Boolean = true,
    val behindSubject: Boolean = true,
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

enum class PosterrMotionPreset(val label: String) {
    GENTLE_FLOAT("Soft Float"),
    PARALLAX_ORBIT("Orbit Drift"),
    VINYL_DRIFT("Vinyl Breeze"),
}

data class PosterrLiveLyricConfig(
    val enabled: Boolean = false,
    val lines: List<String> = emptyList(),
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.80f,
    val behindSubject: Boolean = false,
    val accentArgb: Int? = null,
)

data class PosterrLiveConfig(
    val enabled: Boolean = false,
    val motionPreset: PosterrMotionPreset = PosterrMotionPreset.GENTLE_FLOAT,
    val motionIntensity: Float = 0.72f,
    val durationSec: Int = 8,
    val audioUri: Uri? = null,
    val audioLabel: String = "",
    val audioDurationMs: Long = 0L,
    val audioStartMs: Long = 0L,
    val lyricConfig: PosterrLiveLyricConfig = PosterrLiveLyricConfig(),
)

data class SavedPosterrEntry(
    val file: File,
    val createdAtMs: Long,
    val label: String,
)

/**
 * Local storage for real saved Posterr exports so users can browse, re-share, or delete
 * their recent posters from the Posterr 3.0 landing screen.
 */
object PosterrProjectStore {
    private const val DIR_NAME = "posterr_projects"
    private const val MAX_RECENT = 18

    private fun projectDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    suspend fun archivePoster(
        context: Context,
        bitmap: Bitmap,
        label: String,
    ): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = projectDir(context)
                val safeName = label.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "Poster" }
                val file = File(dir, "VANSYC_${System.currentTimeMillis()}_$safeName.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                val existing = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
                existing.drop(MAX_RECENT).forEach { runCatching { it.delete() } }
                file
            }.getOrNull()
        }

    suspend fun loadRecent(context: Context): List<SavedPosterrEntry> =
        withContext(Dispatchers.IO) {
            val dir = projectDir(context)
            dir
                .listFiles { f -> f.isFile && f.name.endsWith(".png", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map { file ->
                    val cleaned =
                        file.nameWithoutExtension
                            .removePrefix("VANSYC_")
                            .substringAfter("_", "Posterr")
                            .replace("_", " ")
                            .ifBlank { "Posterr" }
                    SavedPosterrEntry(
                        file = file,
                        createdAtMs = file.lastModified(),
                        label = cleaned,
                    )
                }.orEmpty()
        }

    suspend fun decodeThumbnail(
        file: File,
        maxEdge: Int = 420,
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxEdge) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
        }

    suspend fun delete(file: File) {
        withContext(Dispatchers.IO) {
            runCatching { file.delete() }
        }
    }
}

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
     * Layer 2: Stylized floating music cards (7 distinct designs) + depth typography behind subject.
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
        textOverlays: List<PosterrTextOverlay> = emptyList(),
        animationTimeSec: Float? = null,
        liveConfig: PosterrLiveConfig? = null,
    ): Bitmap {
        val (resolvedW, resolvedH) =
            if (outputWidth != null && outputHeight != null) {
                outputWidth.coerceAtLeast(1) to outputHeight.coerceAtLeast(1)
            } else {
                resolveOutputDimensions(originalPhoto.width, originalPhoto.height, tuning.aspectRatio)
            }

        val output = Bitmap.createBitmap(resolvedW, resolvedH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        renderCompositeIntoCanvas(
            canvas = canvas,
            resolvedW = resolvedW,
            resolvedH = resolvedH,
            originalPhoto = originalPhoto,
            foregroundCutout = foregroundCutout,
            cards = cards,
            tuning = tuning,
            alphaMaskForOverlay = alphaMaskForOverlay,
            textOverlays = textOverlays,
            animationTimeSec = animationTimeSec,
            liveConfig = liveConfig,
        )
        return output
    }

    fun renderCompositeIntoCanvas(
        canvas: Canvas,
        resolvedW: Int,
        resolvedH: Int,
        originalPhoto: Bitmap,
        foregroundCutout: Bitmap?,
        cards: List<PosterrCardModel>,
        tuning: PosterrBackgroundTuning = PosterrBackgroundTuning(),
        alphaMaskForOverlay: Bitmap? = null,
        textOverlays: List<PosterrTextOverlay> = emptyList(),
        animationTimeSec: Float? = null,
        liveConfig: PosterrLiveConfig? = null,
    ) {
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

        val activeLive = liveConfig?.takeIf { it.enabled }
        val animatedCards =
            if (activeLive != null && animationTimeSec != null) {
                cards.mapIndexed { idx, card -> applyFloatingMotion(card, idx, animationTimeSec, activeLive) }
            } else {
                cards
            }
        val lyricCfg = activeLive?.lyricConfig?.takeIf { it.enabled && it.lines.isNotEmpty() }
        val lyricT = animationTimeSec ?: 0f

        // Layer 2a: Depth typography behind foreground subject
        textOverlays.filter { it.behindSubject }.forEach { overlay ->
            drawTextOverlay(canvas, overlay, resolvedW, resolvedH)
        }

        // Layer 2b: Music cards positioned behind the foreground subject (respecting list Z-order)
        drawCardList(canvas, animatedCards.filter { it.behindSubject }, resolvedW, resolvedH, animationTimeSec, activeLive)

        // Optional behind-subject Liquid Glass Lyric Player card
        if (lyricCfg != null && lyricCfg.behindSubject) {
            drawLiquidGlassLyricPlayer(canvas, lyricCfg, resolvedW, resolvedH, lyricT, activeLive)
        }

        // Layer 3: Extracted foreground subject overlapping & occluding behind-subject cards
        if (foregroundCutout != null) {
            drawTransformedLayer(canvas, foregroundCutout, resolvedW, resolvedH, tuning, bitmapPaint)
        }

        // Layer 3b: Optional music cards elevated in front of the foreground subject
        drawCardList(canvas, animatedCards.filterNot { it.behindSubject }, resolvedW, resolvedH, animationTimeSec, activeLive)

        // Optional foreground Liquid Glass Lyric Player card
        if (lyricCfg != null && !lyricCfg.behindSubject) {
            drawLiquidGlassLyricPlayer(canvas, lyricCfg, resolvedW, resolvedH, lyricT, activeLive)
        }

        // Optional foreground text overlays
        textOverlays.filterNot { it.behindSubject }.forEach { overlay ->
            drawTextOverlay(canvas, overlay, resolvedW, resolvedH)
        }

        // Optional Mask Inspection Tint (only during interactive Mask Edit preview)
        if (tuning.showMaskOverlay && alphaMaskForOverlay != null) {
            val overlayPaint =
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 115
                    colorFilter = PorterDuffColorFilter(Color.rgb(57, 133, 255), PorterDuff.Mode.SRC_IN)
                }
            drawTransformedLayer(canvas, alphaMaskForOverlay, resolvedW, resolvedH, tuning, overlayPaint)
        }

        if (tuning.showWatermark) {
            val wmPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(205, 255, 255, 255)
                    textSize = resolvedW * 0.024f
                    letterSpacing = 0.24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(10f, 0f, 2f, Color.argb(165, 0, 0, 0))
                }
            canvas.drawText("VANSYC", resolvedW * 0.5f, resolvedH * 0.966f, wmPaint)
        }
    }

    private fun applyFloatingMotion(
        card: PosterrCardModel,
        index: Int,
        timeSec: Float,
        liveConfig: PosterrLiveConfig,
    ): PosterrCardModel {
        val duration = liveConfig.durationSec.coerceAtLeast(3).toFloat()
        val cycles = if (duration >= 10f) 2f else 1f
        val omega = (2.0 * PI * cycles / duration).toFloat()
        val phase = index * 1.45f
        val intensity = liveConfig.motionIntensity.coerceIn(0.15f, 1.5f)
        val angle = timeSec * omega + phase

        val (dx, dy, dRotZ, dTiltX, dTiltY, dScale) =
            when (liveConfig.motionPreset) {
                PosterrMotionPreset.GENTLE_FLOAT ->
                    FloatTuple6(
                        dx = cos(angle * 0.5f) * 0.0055f * intensity,
                        dy = sin(angle) * 0.0155f * intensity,
                        dRotZ = sin(angle + 0.5f) * 1.55f * intensity,
                        dTiltX = sin(angle * 0.5f) * 2.1f * intensity,
                        dTiltY = cos(angle) * 3.4f * intensity,
                        dScale = sin(angle) * 0.014f * intensity,
                    )

                PosterrMotionPreset.PARALLAX_ORBIT ->
                    FloatTuple6(
                        dx = sin(angle) * 0.0115f * intensity,
                        dy = sin(angle * 2f) * 0.0125f * intensity,
                        dRotZ = cos(angle) * 2.2f * intensity,
                        dTiltX = sin(angle) * 3.8f * intensity,
                        dTiltY = cos(angle) * 6.2f * intensity,
                        dScale = cos(angle) * 0.018f * intensity,
                    )

                PosterrMotionPreset.VINYL_DRIFT ->
                    FloatTuple6(
                        dx = sin(angle * 0.5f) * 0.004f * intensity,
                        dy = sin(angle) * 0.012f * intensity,
                        dRotZ = sin(angle) * 1.1f * intensity,
                        dTiltX = cos(angle) * 1.8f * intensity,
                        dTiltY = sin(angle) * 2.8f * intensity,
                        dScale = sin(angle * 2f) * 0.010f * intensity,
                    )
            }

        val animatedProgress = ((card.progress + (timeSec / duration) * 0.24f) % 1f).coerceIn(0.05f, 0.98f)
        return card.copy(
            normalizedX = (card.normalizedX + dx).coerceIn(0.06f, 0.94f),
            normalizedY = (card.normalizedY + dy).coerceIn(0.06f, 0.94f),
            scale = (card.scale * (1f + dScale)).coerceIn(0.45f, 2.1f),
            rotationZDeg = card.rotationZDeg + dRotZ,
            perspectiveXDeg = card.perspectiveXDeg + dTiltX,
            perspectiveYDeg = card.perspectiveYDeg + dTiltY,
            progress = animatedProgress,
        )
    }

    private data class FloatTuple6(
        val dx: Float,
        val dy: Float,
        val dRotZ: Float,
        val dTiltX: Float,
        val dTiltY: Float,
        val dScale: Float,
    )

    private fun drawCardList(
        canvas: Canvas,
        cards: List<PosterrCardModel>,
        resolvedW: Int,
        resolvedH: Int,
        animationTimeSec: Float?,
        liveConfig: PosterrLiveConfig?,
    ) {
        if (cards.isEmpty()) return
        val baseCardWidth = resolvedW * 0.37f
        cards.forEach { card ->
            val (w, h) =
                when (card.style) {
                    PosterrCardStyle.COMPACT_NOW_PLAYING -> (baseCardWidth * 1.42f * card.scale) to (baseCardWidth * 0.44f * card.scale)
                    PosterrCardStyle.ALBUM_ARTWORK -> (baseCardWidth * 1.05f * card.scale) to (baseCardWidth * 1.24f * card.scale)
                    else -> (baseCardWidth * card.scale) to (baseCardWidth * 1.42f * card.scale)
                }
            drawMusicCard(
                canvas = canvas,
                card = card,
                centerX = card.normalizedX * resolvedW,
                centerY = card.normalizedY * resolvedH,
                cardWidth = w,
                cardHeight = h,
                animationTimeSec = animationTimeSec,
                liveConfig = liveConfig,
            )
        }
    }

    private fun drawLiquidGlassLyricPlayer(
        canvas: Canvas,
        lyricConfig: PosterrLiveLyricConfig,
        resolvedW: Int,
        resolvedH: Int,
        timeSec: Float,
        liveConfig: PosterrLiveConfig,
    ) {
        val lines = lyricConfig.lines.filter { it.isNotBlank() }
        if (lines.isEmpty()) return

        val duration = liveConfig.durationSec.coerceAtLeast(3).toFloat()
        val progressFraction = ((timeSec % duration) / duration).coerceIn(0f, 0.9999f)
        val exactLineFloat = progressFraction * lines.size
        val activeIdx = exactLineFloat.toInt().coerceIn(0, lines.lastIndex)
        val lineSubProgress = (exactLineFloat - activeIdx).coerceIn(0f, 1f)

        val floatBobPx =
            sin(timeSec * (2.0 * PI / duration).toFloat() + 0.9f) *
                resolvedH *
                0.008f *
                liveConfig.motionIntensity.coerceIn(0.15f, 1.5f)
        val cardW = resolvedW * 0.80f
        val cardH = resolvedW * 0.285f
        val cx = lyricConfig.normalizedX * resolvedW
        val cy = lyricConfig.normalizedY * resolvedH + floatBobPx
        val rect = RectF(cx - cardW / 2f, cy - cardH / 2f, cx + cardW / 2f, cy + cardH / 2f)
        val radius = cardH * 0.24f
        val accentArgb = lyricConfig.accentArgb ?: Color.rgb(57, 133, 255)
        val softAccentArgb = Color.rgb(114, 172, 255)

        // Smoked Obsidian Liquid Glass Panel
        val bgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        rect.left,
                        rect.top,
                        rect.right,
                        rect.bottom,
                        Color.argb(198, 22, 27, 38),
                        Color.argb(214, 8, 9, 12),
                        Shader.TileMode.CLAMP,
                    )
                setShadowLayer(26f, 0f, 10f, Color.argb(150, 0, 0, 0))
            }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Optical top specular glass sheen
        val sheenSweep = ((timeSec / duration) % 1f)
        val sheenPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        rect.left + cardW * (sheenSweep - 0.35f),
                        rect.top,
                        rect.left + cardW * (sheenSweep + 0.35f),
                        rect.bottom,
                        intArrayOf(Color.TRANSPARENT, Color.argb(46, 255, 255, 255), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(rect, radius, radius, sheenPaint)

        // Luminous glass rim
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (resolvedW * 0.0022f).coerceAtLeast(1.8f)
                shader =
                    LinearGradient(
                        rect.left,
                        rect.top,
                        rect.right,
                        rect.bottom,
                        intArrayOf(
                            Color.argb(155, 255, 255, 255),
                            (accentArgb and 0x00FFFFFF) or (165 shl 24),
                            Color.argb(55, 255, 255, 255),
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val padH = cardW * 0.065f
        val maxTextW = (cardW - padH * 2f).coerceAtLeast(20f)

        // Header micro-pill: live dot + "LIVE LYRICS"
        val dotRadius = cardH * 0.028f
        val headerY = rect.top + cardH * 0.19f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softAccentArgb }
        canvas.drawCircle(rect.left + padH + dotRadius, headerY - dotRadius * 0.7f, dotRadius, dotPaint)

        val badgePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = softAccentArgb
                textSize = cardH * 0.095f
                letterSpacing = 0.18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        canvas.drawText("LIVE LYRICS", rect.left + padH + dotRadius * 3.2f, headerY, badgePaint)

        // Previous, Active (luminous), and Next Lyric lines with subtle vertical glide
        val slideOffset = (1f - lineSubProgress.coerceIn(0f, 0.22f) / 0.22f) * (cardH * 0.055f)
        val prevLine = lines.getOrNull(activeIdx - 1)
        val activeLine = lines[activeIdx]
        val nextLine = lines.getOrNull(activeIdx + 1)

        val mutedPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(128, 191, 199, 213)
                textSize = cardH * 0.125f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        val activePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = cardH * 0.168f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(12f, 0f, 0f, (accentArgb and 0x00FFFFFF) or (145 shl 24))
            }

        if (!prevLine.isNullOrBlank()) {
            val prevEllip = TextUtils.ellipsize(prevLine, mutedPaint, maxTextW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(prevEllip, rect.left + padH, rect.top + cardH * 0.39f + slideOffset * 0.5f, mutedPaint)
        }

        val activeEllip = TextUtils.ellipsize(activeLine, activePaint, maxTextW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(activeEllip, rect.left + padH, rect.top + cardH * 0.60f + slideOffset, activePaint)

        if (!nextLine.isNullOrBlank()) {
            val nextEllip = TextUtils.ellipsize(nextLine, mutedPaint, maxTextW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(nextEllip, rect.left + padH, rect.top + cardH * 0.78f + slideOffset * 0.5f, mutedPaint)
        }

        // Sleek bottom live lyric progress bar
        val barTop = rect.bottom - cardH * 0.11f
        val barH = (cardH * 0.026f).coerceAtLeast(3f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(58, 255, 255, 255) }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        canvas.drawRoundRect(RectF(rect.left + padH, barTop, rect.right - padH, barTop + barH), barH, barH, trackPaint)
        canvas.drawRoundRect(
            RectF(rect.left + padH, barTop, rect.left + padH + maxTextW * progressFraction.coerceIn(0.03f, 1f), barTop + barH),
            barH,
            barH,
            fillPaint,
        )
    }

    private fun drawTextOverlay(
        canvas: Canvas,
        overlay: PosterrTextOverlay,
        resolvedW: Int,
        resolvedH: Int,
    ) {
        if (overlay.text.isBlank()) return
        val cx = overlay.normalizedX * resolvedW
        val cy = overlay.normalizedY * resolvedH
        val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = overlay.colorArgb
                textSize = resolvedW * 0.056f * overlay.fontScale.coerceIn(0.6f, 2.2f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
                setShadowLayer(12f, 0f, 4f, Color.argb(140, 0, 0, 0))
            }
        val textWidth = textPaint.measureText(overlay.text)
        val fm = textPaint.fontMetrics
        val textH = fm.descent - fm.ascent

        if (overlay.withGlassPill) {
            val padH = resolvedW * 0.04f
            val padV = resolvedW * 0.018f
            val pillRect =
                RectF(
                    cx - textWidth / 2f - padH,
                    cy - textH / 2f - padV,
                    cx + textWidth / 2f + padH,
                    cy + textH / 2f + padV,
                )
            val pillPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            pillRect.left,
                            pillRect.top,
                            pillRect.right,
                            pillRect.bottom,
                            Color.argb(158, 25, 30, 40),
                            Color.argb(138, 8, 9, 12),
                            Shader.TileMode.CLAMP,
                        )
                }
            val rimPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = Color.argb(110, 255, 255, 255)
                }
            canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillPaint)
            canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, rimPaint)
        }
        canvas.drawText(overlay.text, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawMusicCard(
        canvas: Canvas,
        card: PosterrCardModel,
        centerX: Float,
        centerY: Float,
        cardWidth: Float,
        cardHeight: Float,
        animationTimeSec: Float? = null,
        liveConfig: PosterrLiveConfig? = null,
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

        if (card.style == PosterrCardStyle.COMPACT_NOW_PLAYING) {
            drawCompactPillCard(canvas, card, cardWidth, cardHeight)
            canvas.restoreToCount(saveCount)
            return
        }

        val rect = RectF(0f, 0f, cardWidth, cardHeight)
        val radius = cardWidth * 0.10f
        val alphaInt = (card.opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val isLight = card.style == PosterrCardStyle.FLOATING_WIDGET
        val resolvedAccentArgb =
            card.customAccentArgb ?: if (card.blueAccent) Color.rgb(57, 133, 255) else Color.WHITE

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
                                Color.argb((alphaInt * 0.72f).toInt(), 28, 34, 46),
                                Color.argb((alphaInt * 0.58f).toInt(), 10, 13, 20),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.MINIMAL_PLAYER ->
                            // Floating Vinyl: dark obsidian smoked glass letting vinyl & cover pop
                            LinearGradient(
                                0f,
                                0f,
                                cardWidth,
                                cardHeight,
                                Color.argb((alphaInt * 0.76f).toInt(), 22, 26, 36),
                                Color.argb((alphaInt * 0.68f).toInt(), 8, 9, 12),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.ALBUM_ARTWORK ->
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb((alphaInt * 0.92f).toInt(), 17, 20, 27),
                                Color.argb((alphaInt * 0.96f).toInt(), 8, 9, 12),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.FLOATING_WIDGET ->
                            // Premium White optical frost card
                            LinearGradient(
                                0f,
                                0f,
                                cardWidth,
                                cardHeight,
                                Color.argb((alphaInt * 0.94f).toInt(), 248, 250, 254),
                                Color.argb((alphaInt * 0.88f).toInt(), 222, 231, 246),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.PREMIUM_DARK ->
                            // Minimal Obsidian
                            LinearGradient(
                                0f,
                                0f,
                                0f,
                                cardHeight,
                                Color.argb(alphaInt, 17, 20, 27),
                                Color.argb(alphaInt, 8, 9, 12),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.CRYSTAL_BLUE ->
                            LinearGradient(
                                0f,
                                0f,
                                cardWidth,
                                cardHeight,
                                Color.argb((alphaInt * 0.82f).toInt(), 26, 66, 146),
                                Color.argb((alphaInt * 0.74f).toInt(), 10, 21, 50),
                                Shader.TileMode.CLAMP,
                            )

                        PosterrCardStyle.COMPACT_NOW_PLAYING ->
                            LinearGradient(
                                0f,
                                0f,
                                cardWidth,
                                cardHeight,
                                Color.argb(alphaInt, 25, 30, 40),
                                Color.argb(alphaInt, 11, 14, 21),
                                Shader.TileMode.CLAMP,
                            )
                    }
                if (card.shadowRadius > 0f) {
                    setShadowLayer(card.shadowRadius, 0f, card.shadowRadius * 0.35f, Color.argb(155, 0, 0, 0))
                }
            }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Optical top specular glass reflection band (plus animated gliding sheen in Live Mode)
        if (card.style == PosterrCardStyle.LIQUID_GLASS || card.style == PosterrCardStyle.CRYSTAL_BLUE || card.style == PosterrCardStyle.MINIMAL_PLAYER) {
            val sheenPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            0f,
                            cardHeight * 0.42f,
                            Color.argb(38, 255, 255, 255),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(rect, radius, radius, sheenPaint)
            if (animationTimeSec != null && liveConfig?.enabled == true) {
                val loopDur = liveConfig.durationSec.coerceAtLeast(3).toFloat()
                val sweep = ((animationTimeSec / loopDur) % 1f)
                val glintX = cardWidth * (-0.3f + sweep * 1.6f)
                val glintPaint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader =
                            LinearGradient(
                                glintX - cardWidth * 0.28f,
                                0f,
                                glintX + cardWidth * 0.28f,
                                cardHeight * 0.7f,
                                intArrayOf(Color.TRANSPARENT, Color.argb(42, 255, 255, 255), Color.TRANSPARENT),
                                floatArrayOf(0f, 0.5f, 1f),
                                Shader.TileMode.CLAMP,
                            )
                    }
                canvas.drawRoundRect(rect, radius, radius, glintPaint)
            }
        }

        val accentWithBorderAlpha = (resolvedAccentArgb and 0x00FFFFFF) or (175 shl 24)
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (cardWidth * 0.009f).coerceAtLeast(1.5f)
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        cardWidth,
                        cardHeight,
                        intArrayOf(
                            Color.argb(if (isLight) 210 else 155, 255, 255, 255),
                            if (card.blueAccent || card.customAccentArgb != null || card.style == PosterrCardStyle.CRYSTAL_BLUE) {
                                accentWithBorderAlpha
                            } else {
                                Color.argb(72, 255, 255, 255)
                            },
                            Color.argb(40, 255, 255, 255),
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val pad = if (card.style == PosterrCardStyle.ALBUM_ARTWORK) cardWidth * 0.055f else cardWidth * 0.075f
        val fullArtSize = cardWidth - pad * 2f
        val artRect =
            if (card.style == PosterrCardStyle.MINIMAL_PLAYER) {
                // Floating Vinyl: sleeve sits slightly left while dark vinyl record emerges to the right
                val sleeveSize = fullArtSize * 0.78f
                val discCenterX = pad + sleeveSize * 0.94f
                val discCenterY = pad + sleeveSize * 0.50f
                val discRadius = sleeveSize * 0.44f
                if (animationTimeSec != null && liveConfig?.enabled == true) {
                    canvas.save()
                    canvas.rotate(animationTimeSec * 48f, discCenterX, discCenterY)
                    drawVinylDisc(canvas, discCenterX, discCenterY, discRadius, resolvedAccentArgb)
                    canvas.restore()
                } else {
                    drawVinylDisc(canvas, discCenterX, discCenterY, discRadius, resolvedAccentArgb)
                }
                RectF(pad, pad, pad + sleeveSize, pad + sleeveSize)
            } else {
                RectF(pad, pad, pad + fullArtSize, pad + fullArtSize)
            }
        val artSize = fullArtSize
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
                            Color.rgb(17, 20, 27),
                            resolvedAccentArgb,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(artRect, fallback)
        }
        canvas.restore()

        val clampedFont = card.fontScale.coerceIn(0.80f, 1.30f)
        val primaryText = if (isLight) Color.rgb(8, 9, 12) else Color.WHITE
        val secondaryText = if (isLight) Color.rgb(74, 84, 102) else Color.rgb(191, 199, 213)
        val textTop = (if (card.style == PosterrCardStyle.MINIMAL_PLAYER) pad + fullArtSize * 0.82f else artRect.bottom) + cardHeight * 0.054f

        val titlePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryText
                textSize = cardWidth * 0.076f * clampedFont
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val ellipsizedTitle = TextUtils.ellipsize(card.title, titlePaint, artSize * 0.96f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, pad, textTop, titlePaint)

        val subtitleText =
            if (card.albumName.isNotBlank() && card.style == PosterrCardStyle.PREMIUM_DARK) {
                "${card.artist} • ${card.albumName}"
            } else {
                card.artist
            }
        val artistPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryText
                textSize = cardWidth * 0.054f * clampedFont
            }
        val ellipsizedArtist = TextUtils.ellipsize(subtitleText, artistPaint, artSize * 0.96f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedArtist, pad, textTop + cardWidth * 0.074f * clampedFont, artistPaint)

        // Album Artwork style stays clean & editorial unless waveform is explicitly enabled
        if (card.style != PosterrCardStyle.ALBUM_ARTWORK) {
            val barY = textTop + cardWidth * 0.138f
            if (card.showWaveform) {
                drawStylizedWaveform(
                    canvas = canvas,
                    left = pad,
                    centerY = barY + cardWidth * 0.020f,
                    width = artSize,
                    maxHeight = cardWidth * 0.068f,
                    progress = card.progress,
                    seed = card.title.hashCode(),
                    activeColor = resolvedAccentArgb,
                    inactiveColor = if (isLight) Color.argb(55, 8, 9, 12) else Color.argb(72, 255, 255, 255),
                )
            } else if (card.showProgress) {
                val barH = cardWidth * 0.018f
                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isLight) Color.argb(45, 0, 0, 0) else Color.argb(65, 255, 255, 255) }
                val fillPaint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (card.blueAccent || card.customAccentArgb != null) resolvedAccentArgb else primaryText
                    }
                canvas.drawRoundRect(RectF(pad, barY, pad + artSize, barY + barH), barH, barH, trackPaint)
                canvas.drawRoundRect(RectF(pad, barY, pad + artSize * card.progress.coerceIn(0f, 1f), barY + barH), barH, barH, fillPaint)
            }

            if (card.showProgress || card.showWaveform) {
                val timePaint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = secondaryText
                        textSize = cardWidth * 0.042f
                    }
                val timeY = barY + cardWidth * (if (card.showWaveform) 0.082f else 0.060f)
                canvas.drawText(card.elapsedLabel, pad, timeY, timePaint)
                timePaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(card.durationLabel, pad + artSize, timeY, timePaint)
            }

            if (card.style != PosterrCardStyle.MINIMAL_PLAYER) {
                val ctrlY = cardHeight - pad * 1.12f
                val cx = cardWidth * 0.5f
                val iconSize = cardWidth * 0.062f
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
        }

        if (card.sparkleHighlight && (card.style == PosterrCardStyle.LIQUID_GLASS || card.style == PosterrCardStyle.CRYSTAL_BLUE)) {
            val sparklePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            cardWidth * 0.88f,
                            cardHeight * 0.08f,
                            cardWidth * 0.17f,
                            Color.argb(165, 255, 255, 255),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawCircle(cardWidth * 0.88f, cardHeight * 0.08f, cardWidth * 0.17f, sparklePaint)
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawVinylDisc(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        accentArgb: Int,
    ) {
        val discPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    RadialGradient(
                        cx,
                        cy,
                        radius,
                        intArrayOf(Color.rgb(34, 38, 48), Color.rgb(12, 14, 18), Color.rgb(24, 28, 36)),
                        floatArrayOf(0.2f, 0.72f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawCircle(cx, cy, radius, discPaint)

        val groovePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (radius * 0.018f).coerceAtLeast(1f)
                color = Color.argb(55, 255, 255, 255)
            }
        listOf(0.86f, 0.70f, 0.54f).forEach { factor ->
            canvas.drawCircle(cx, cy, radius * factor, groovePaint)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        canvas.drawCircle(cx, cy, radius * 0.30f, labelPaint)
        val spindlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(8, 9, 12) }
        canvas.drawCircle(cx, cy, radius * 0.08f, spindlePaint)
    }

    private fun drawStylizedWaveform(
        canvas: Canvas,
        left: Float,
        centerY: Float,
        width: Float,
        maxHeight: Float,
        progress: Float,
        seed: Int,
        activeColor: Int,
        inactiveColor: Int,
    ) {
        val barCount = 26
        val slot = width / barCount
        val barW = (slot * 0.54f).coerceAtLeast(2f)
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = activeColor }
        val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inactiveColor }
        val splitIndex = (barCount * progress.coerceIn(0f, 1f)).toInt()
        for (i in 0 until barCount) {
            val hash = ((seed * 31 + i * 73) xor (i * 19)) and 0xFF
            val amp = 0.24f + (hash / 255f) * 0.76f
            val h = maxHeight * amp
            val x = left + i * slot + (slot - barW) * 0.5f
            canvas.drawRoundRect(
                RectF(x, centerY - h * 0.5f, x + barW, centerY + h * 0.5f),
                barW * 0.5f,
                barW * 0.5f,
                if (i <= splitIndex) activePaint else inactivePaint,
            )
        }
    }

    private fun drawCompactPillCard(
        canvas: Canvas,
        card: PosterrCardModel,
        cardWidth: Float,
        cardHeight: Float,
    ) {
        val rect = RectF(0f, 0f, cardWidth, cardHeight)
        val radius = cardHeight * 0.32f
        val alphaInt = (card.opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val resolvedAccentArgb =
            card.customAccentArgb ?: if (card.blueAccent) Color.rgb(57, 133, 255) else Color.WHITE

        val bgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        cardWidth,
                        cardHeight,
                        Color.argb((alphaInt * 0.80f).toInt(), 25, 30, 42),
                        Color.argb((alphaInt * 0.68f).toInt(), 10, 12, 18),
                        Shader.TileMode.CLAMP,
                    )
                if (card.shadowRadius > 0f) {
                    setShadowLayer(card.shadowRadius, 0f, card.shadowRadius * 0.3f, Color.argb(150, 0, 0, 0))
                }
            }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.argb(120, 255, 255, 255)
            }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val pad = cardHeight * 0.14f
        val artSize = cardHeight - pad * 2f
        val artRect = RectF(pad, pad, pad + artSize, pad + artSize)
        val artPath = Path().apply { addRoundRect(artRect, radius * 0.55f, radius * 0.55f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(artPath)
        if (card.artwork != null) {
            canvas.drawBitmap(card.artwork, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawColor(resolvedAccentArgb)
        }
        canvas.restore()

        val textLeft = artRect.right + pad * 0.95f
        val maxTextW = (cardWidth - textLeft - pad * 1.1f).coerceAtLeast(10f)
        val titlePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = cardHeight * 0.24f * card.fontScale.coerceIn(0.8f, 1.25f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val artistPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(191, 199, 213)
                textSize = cardHeight * 0.17f * card.fontScale.coerceIn(0.8f, 1.25f)
            }
        canvas.drawText(
            TextUtils.ellipsize(card.title, titlePaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            textLeft,
            cardHeight * 0.43f,
            titlePaint,
        )
        canvas.drawText(
            TextUtils.ellipsize(card.artist, artistPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            textLeft,
            cardHeight * 0.67f,
            artistPaint,
        )
        if (card.showWaveform) {
            drawStylizedWaveform(
                canvas = canvas,
                left = textLeft,
                centerY = cardHeight * 0.82f,
                width = maxTextW,
                maxHeight = cardHeight * 0.15f,
                progress = card.progress,
                seed = card.title.hashCode(),
                activeColor = resolvedAccentArgb,
                inactiveColor = Color.argb(72, 255, 255, 255),
            )
        } else if (card.showProgress) {
            val barY = cardHeight * 0.80f
            val barH = cardHeight * 0.045f
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = resolvedAccentArgb }
            canvas.drawRoundRect(RectF(textLeft, barY, textLeft + maxTextW, barY + barH), barH, barH, trackPaint)
            canvas.drawRoundRect(RectF(textLeft, barY, textLeft + maxTextW * card.progress.coerceIn(0f, 1f), barY + barH), barH, barH, fillPaint)
        }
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
