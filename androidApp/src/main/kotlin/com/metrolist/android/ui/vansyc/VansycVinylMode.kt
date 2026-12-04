/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.theme.LocalVansycMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import android.graphics.Color as AndroidColor

/**
 * Crisp custom Canvas vinyl disc micro-icon used inside Player deck toggle pills.
 */
@Composable
fun VansycVinylDiscIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = tint,
            radius = radius * 0.90f,
            center = center,
            style = Stroke(width = radius * 0.16f),
        )
        drawCircle(
            color = tint.copy(alpha = 0.45f),
            radius = radius * 0.56f,
            center = center,
            style = Stroke(width = radius * 0.09f),
        )
        drawCircle(
            color = tint,
            radius = radius * 0.22f,
            center = center,
        )
    }
}

/**
 * Interactive VANSYC 3.2 Optical Vinyl Turntable Deck.
 * Renders a rotating micro-grooved obsidian LP, circular album artwork center label,
 * satin light reflections, and an articulated metallic tonearm that tracks play/pause state
 * while automatically respecting Reduced Motion preferences.
 */
@Composable
fun VansycVinylTurntableDeck(
    artworkUrl: String?,
    title: String?,
    isPlaying: Boolean,
    accent: Color,
    softAccent: Color,
    modifier: Modifier = Modifier,
) {
    val motion = LocalVansycMotion.current
    val studio = rememberVansycStudioConfig()
    val allowSpin = !motion.reducedMotion && !studio.reducedMotionOverride

    var discAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, allowSpin) {
        if (!isPlaying || !allowSpin) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
            lastNanos = now
            discAngle = (discAngle + dtSec * 36f) % 360f
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 23f else 3f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "vansycTonearmSwing",
    )

    val discScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.965f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "vansycVinylBreath",
    )

    Box(
        modifier =
            modifier
                .fillMaxWidth(0.90f)
                .aspectRatio(1f)
                .testTag("vansyc_vinyl_turntable_deck"),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Ambient Optical Halo + Vinyl Disc Grooves + Satin Reflections
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize(0.92f)
                    .graphicsLayer {
                        scaleX = discScale
                        scaleY = discScale
                    },
        ) {
            val cx = size.width * 0.48f
            val cy = size.height * 0.52f
            val outerR = size.minDimension * 0.47f

            // Subtle ambient electric blue aura behind playing vinyl
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                accent.copy(alpha = if (isPlaying) 0.28f else 0.10f),
                                Color.Transparent,
                            ),
                        center = Offset(cx, cy),
                        radius = outerR * 1.18f,
                    ),
                radius = outerR * 1.18f,
                center = Offset(cx, cy),
            )

            // Outer metallic platter rim
            drawCircle(
                brush =
                    Brush.linearGradient(
                        colors =
                            listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.04f),
                                softAccent.copy(alpha = 0.18f),
                            ),
                        start = Offset(cx - outerR, cy - outerR),
                        end = Offset(cx + outerR, cy + outerR),
                    ),
                radius = outerR * 1.015f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )

            // Vinyl obsidian body
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color(0xFF1A1E28),
                                Color(0xFF0E1117),
                                Color(0xFF08090C),
                            ),
                        center = Offset(cx, cy),
                        radius = outerR,
                    ),
                radius = outerR,
                center = Offset(cx, cy),
            )

            // Rotating satin sheen & concentric micro-grooves
            rotate(degrees = discAngle * 0.18f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = outerR,
                        ),
                    startAngle = -54f,
                    sweepAngle = 42f,
                    useCenter = true,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                )
                drawArc(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, softAccent.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = outerR,
                        ),
                    startAngle = 126f,
                    sweepAngle = 42f,
                    useCenter = true,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                )
            }

            // Concentric micro-grooves
            for (i in 0 until 13) {
                val frac = 0.44f + i * 0.041f
                drawCircle(
                    color =
                        if (i % 3 == 0) {
                            Color.White.copy(alpha = 0.085f)
                        } else {
                            Color.White.copy(alpha = 0.038f)
                        },
                    radius = outerR * frac,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.75.dp.toPx()),
                )
            }
        }

        // 2. Rotating Circular Center Label with Real Album Artwork
        Box(
            modifier =
                Modifier
                    .fillMaxSize(0.38f)
                    .graphicsLayer {
                        translationX = -size.width * 0.045f
                        translationY = size.height * 0.045f
                        scaleX = discScale
                        scaleY = discScale
                        rotationZ = discAngle
                    }.clip(CircleShape)
                    .background(VansycColors.DeepGraphite)
                    .border(1.5.dp, softAccent.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = title ?: "Vinyl Label Artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                VansycLogoMark(modifier = Modifier.size(44.dp), tint = softAccent)
            }

            // Center metallic spindle cap
            Box(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(VansycColors.ObsidianBlack)
                        .border(1.8.dp, VansycColors.SilverMist.copy(alpha = 0.85f), CircleShape),
            )
        }

        // 3. Articulated Metallic Tonearm (Top-Right Pivot)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.87f, size.height * 0.14f)
            val armLength = size.minDimension * 0.46f

            // Pivot housing ring
            drawCircle(
                color = Color(0xFF191E28),
                radius = 16.dp.toPx(),
                center = pivot,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = 16.dp.toPx(),
                center = pivot,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = softAccent.copy(alpha = if (isPlaying) 0.90f else 0.45f),
                radius = 5.dp.toPx(),
                center = pivot,
            )

            rotate(degrees = tonearmAngle, pivot = pivot) {
                val bendPoint = Offset(pivot.x - armLength * 0.08f, pivot.y + armLength * 0.72f)
                val tipPoint = Offset(pivot.x - armLength * 0.28f, pivot.y + armLength * 0.96f)

                // Main brushed metallic shaft
                drawLine(
                    brush =
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFE5EAF4), Color(0xFF8993A4)),
                            start = pivot,
                            end = bendPoint,
                        ),
                    start = pivot,
                    end = bendPoint,
                    strokeWidth = 3.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Angled headshell neck
                drawLine(
                    color = Color(0xFFDCE4F2),
                    start = bendPoint,
                    end = tipPoint,
                    strokeWidth = 3.0.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Cartridge / headshell block
                drawLine(
                    color = Color(0xFF191E28),
                    start = Offset(tipPoint.x + 2.dp.toPx(), tipPoint.y - 4.dp.toPx()),
                    end = Offset(tipPoint.x - 5.dp.toPx(), tipPoint.y + 6.dp.toPx()),
                    strokeWidth = 8.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Luminous Electric Blue stylus indicator dot
                drawCircle(
                    color = if (isPlaying) softAccent else VansycColors.MutedSilver,
                    radius = 2.6.dp.toPx(),
                    center = Offset(tipPoint.x - 4.dp.toPx(), tipPoint.y + 5.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Extracts a clean, high-contrast harmonized accent color from any album artwork Bitmap.
 * Clamps saturation and value so the tint always feels luminous on Obsidian optical glass
 * and never produces muddy browns or low-contrast grays.
 */
object VansycArtworkColorExtractor {
    private val DEFAULT_ACCENT_ARGB = AndroidColor.rgb(57, 133, 255)

    fun extractHarmonizedAccent(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return DEFAULT_ACCENT_ARGB
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestHue = 217f
        var bestSat = 0.72f
        var bestVal = 0.92f

        var y = stepY / 2
        while (y < bitmap.height) {
            var x = stepX / 2
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                if (AndroidColor.alpha(pixel) > 180) {
                    AndroidColor.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat >= 0.22f && value >= 0.25f) {
                        val score = sat * 1.4f + value * 0.6f
                        if (score > bestScore) {
                            bestScore = score
                            bestHue = hsv[0]
                            bestSat = sat
                            bestVal = value
                        }
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (bestScore < 0f) return DEFAULT_ACCENT_ARGB
        val harmonized = floatArrayOf(bestHue, bestSat.coerceIn(0.46f, 0.76f), bestVal.coerceIn(0.76f, 0.96f))
        return AndroidColor.HSVToColor(255, harmonized)
    }
}

/**
 * Renders a crisp 9:16 (1080x1920) shareable Vinyl Turntable Edition card Bitmap.
 */
object VansycVinylCardExporter {
    suspend fun renderShareBitmap(
        context: Context,
        title: String,
        artist: String,
        album: String?,
        artworkUrl: String?,
        fallbackAccentArgb: Int,
    ): Bitmap =
        withContext(Dispatchers.IO) {
            val artwork = loadArtwork(context, artworkUrl)
            val accentArgb =
                if (artwork != null) {
                    VansycArtworkColorExtractor.extractHarmonizedAccent(artwork)
                } else {
                    fallbackAccentArgb
                }

            val width = 1080
            val height = 1920
            val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val r = AndroidColor.red(accentArgb)
            val g = AndroidColor.green(accentArgb)
            val b = AndroidColor.blue(accentArgb)

            // 1. Deep Obsidian Atmosphere + Subtle Radial Glow
            canvas.drawColor(AndroidColor.rgb(8, 9, 12))
            val bgGlow =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            width * 0.50f,
                            height * 0.40f,
                            width * 0.78f,
                            intArrayOf(
                                AndroidColor.argb(90, r, g, b),
                                AndroidColor.argb(28, 25, 30, 40),
                                AndroidColor.rgb(8, 9, 12),
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgGlow)

            // 2. Top Edition Header
            val labelPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(235, r, g, b)
                    textSize = 30f
                    letterSpacing = 0.24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC • VINYL EDITION", width * 0.5f, 170f, labelPaint)

            // 3. Center Vinyl Disc + Micro-Grooves + Satin Specular Reflection
            val cx = width * 0.48f
            val cy = height * 0.44f
            val outerR = 390f

            val rimPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    color = AndroidColor.argb(95, 255, 255, 255)
                }
            canvas.drawCircle(cx, cy, outerR + 6f, rimPaint)

            val discPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            cx,
                            cy,
                            outerR,
                            intArrayOf(
                                AndroidColor.rgb(28, 33, 44),
                                AndroidColor.rgb(13, 16, 22),
                                AndroidColor.rgb(8, 9, 12),
                            ),
                            floatArrayOf(0.25f, 0.72f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawCircle(cx, cy, outerR, discPaint)

            // Satin reflection wedges
            val wedgePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(26, 255, 255, 255)
                }
            val discOval = RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
            canvas.drawArc(discOval, -52f, 38f, true, wedgePaint)
            canvas.drawArc(discOval, 128f, 38f, true, wedgePaint)

            // Micro-grooves
            val groovePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
            for (i in 0 until 15) {
                groovePaint.color =
                    if (i % 3 == 0) AndroidColor.argb(32, 255, 255, 255) else AndroidColor.argb(14, 255, 255, 255)
                canvas.drawCircle(cx, cy, outerR * (0.43f + i * 0.036f), groovePaint)
            }

            // Circular album art center label
            val labelR = outerR * 0.39f
            canvas.save()
            val clipPath = Path().apply { addCircle(cx, cy, labelR, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            if (artwork != null) {
                val srcSize = min(artwork.width, artwork.height)
                val sx = (artwork.width - srcSize) / 2
                val sy = (artwork.height - srcSize) / 2
                val dst = RectF(cx - labelR, cy - labelR, cx + labelR, cy + labelR)
                canvas.drawBitmap(artwork, Rect(sx, sy, sx + srcSize, sy + srcSize), dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } else {
                val fallbackFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(25, 30, 40) }
                canvas.drawCircle(cx, cy, labelR, fallbackFill)
            }
            canvas.restore()

            val labelRing =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = AndroidColor.argb(185, r, g, b)
                }
            canvas.drawCircle(cx, cy, labelR, labelRing)

            // Center spindle
            canvas.drawCircle(cx, cy, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(8, 9, 12) })
            canvas.drawCircle(
                cx,
                cy,
                24f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4.5f
                    color = AndroidColor.rgb(191, 199, 213)
                },
            )

            // 4. Stylized Metallic Tonearm on Top-Right
            val pivotX = width * 0.84f
            val pivotY = height * 0.255f
            canvas.drawCircle(pivotX, pivotY, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(25, 30, 40) })
            canvas.drawCircle(pivotX, pivotY, 34f, rimPaint)
            canvas.drawCircle(pivotX, pivotY, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })

            val armAngleRad = Math.toRadians(22.0)
            val armLen = 360f
            val bendX = pivotX - (sin(armAngleRad) * armLen * 0.72).toFloat()
            val bendY = pivotY + (cos(armAngleRad) * armLen * 0.72).toFloat()
            val tipX = bendX - 88f
            val tipY = bendY + 86f
            val armPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.rgb(218, 226, 240)
                    strokeWidth = 9f
                    strokeCap = Paint.Cap.ROUND
                }
            canvas.drawLine(pivotX, pivotY, bendX, bendY, armPaint)
            canvas.drawLine(bendX, bendY, tipX, tipY, armPaint)
            canvas.drawCircle(tipX, tipY, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })

            // 5. Ultra-Clean Optical Glass Metadata Plaque
            val cardRect = RectF(84f, 1340f, width - 84f, 1715f)
            val cardFill =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            AndroidColor.argb(175, 25, 30, 40),
                            AndroidColor.argb(145, 14, 17, 24),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 48f, 48f, cardFill)
            val cardBorder =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.6f
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            AndroidColor.argb(150, 255, 255, 255),
                            AndroidColor.argb(85, r, g, b),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 48f, 48f, cardBorder)

            val maxTextW = cardRect.width() - 96f
            val titlePaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.WHITE
                    textSize = 56f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            val safeTitle = TextUtils.ellipsize(title.ifBlank { "Now Playing" }, titlePaint, maxTextW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeTitle, width * 0.5f, cardRect.top + 118f, titlePaint)

            val artistPaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.rgb(191, 199, 213)
                    textSize = 36f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                }
            val safeArtist = TextUtils.ellipsize(artist.ifBlank { "VANSYC" }, artistPaint, maxTextW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeArtist, width * 0.5f, cardRect.top + 182f, artistPaint)

            if (!album.isNullOrBlank()) {
                val albumPaint =
                    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.argb(225, r, g, b)
                        textSize = 27f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                val safeAlbum = TextUtils.ellipsize(album, albumPaint, maxTextW, TextUtils.TruncateAt.END).toString()
                canvas.drawText(safeAlbum, width * 0.5f, cardRect.top + 242f, albumPaint)
            }

            // Minimal progress accent bar inside plaque
            val barLeft = cardRect.left + 84f
            val barRight = cardRect.right - 84f
            val barY = cardRect.bottom - 68f
            val trackBg =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(48, 255, 255, 255)
                    strokeWidth = 7f
                    strokeCap = Paint.Cap.ROUND
                }
            val trackFg =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentArgb
                    strokeWidth = 7f
                    strokeCap = Paint.Cap.ROUND
                }
            canvas.drawLine(barLeft, barY, barRight, barY, trackBg)
            canvas.drawLine(barLeft, barY, barLeft + (barRight - barLeft) * 0.62f, barY, trackFg)

            // Footer watermark
            val footerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(175, 255, 255, 255)
                    textSize = 26f
                    letterSpacing = 0.28f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC", width * 0.5f, height - 96f, footerPaint)

            output
        }

    private suspend fun loadArtwork(
        context: Context,
        url: String?,
    ): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val loader = SingletonImageLoader.get(context)
            val request =
                ImageRequest.Builder(context)
                    .data(url)
                    .size(512)
                    .allowHardware(false)
                    .build()
            val result = loader.execute(request)
            (result as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }
}
