/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.equalizer.AudioSpectrumMeter
import com.metrolist.shared.ui.theme.LocalVansycMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object VansycColors {
    val ObsidianBlack = Color(0xFF08090C)
    val DeepGraphite = Color(0xFF17191F)
    val ElevatedGraphite = Color(0xFF1F232D)
    val LightFrostCanvas = Color(0xFFF4F7FC)
    val LightFrostSurface = Color(0xFFFFFFFF)
    val PureWhite = Color(0xFFFFFFFF)
    val SilverMist = Color(0xFFBFC5D1)
    val MutedSilver = Color(0xFF8C94A6)
    val ElectricBlue = Color(0xFF3B82F6)
    val SoftBlue = Color(0xFF60A5FA)
    val DeepCobalt = Color(0xFF1D4ED8)
    val AuroraCyan = Color(0xFF38BDF8)
    val AmberFlame = Color(0xFFF59E0B)
    val EmberOrange = Color(0xFFF97316)

    const val LOGO_V_NOTE_PATH =
        "M23.03,34.70L40.69,34.72L41.44,34.78L42.77,35.07L43.66,35.37L44.78,35.91L45.81,36.58" +
            "L46.97,37.55L47.76,38.37L48.73,39.63L56.93,54.25L57.02,54.28L66.95,38.07L67.86,37.01" +
            "L68.97,36.11L69.86,35.59L70.90,35.16L71.72,34.92L72.83,34.75L85.00,34.73L63.49,70.65" +
            "L63.06,71.32L62.66,71.68L62.07,71.94L61.55,71.87L61.03,71.55L60.65,71.10L49.54,50.61" +
            "L49.08,49.96L48.64,49.55L48.19,49.32L47.67,49.17L47.56,49.28L47.55,50.17L47.53,64.49" +
            "L47.39,65.53L47.09,66.64L46.66,67.68L45.97,68.87L45.08,69.98L44.40,70.65L42.85,71.79" +
            "L41.88,72.31L40.99,72.68L38.99,73.20L36.98,73.30L36.02,73.21L34.98,72.99L33.87,72.60" +
            "L33.12,72.23L32.31,71.71L31.66,71.17L30.80,70.21L29.95,68.72L29.66,67.91L29.48,67.09" +
            "L29.40,65.68L29.57,64.34L29.88,63.30L30.21,62.56L31.10,61.08L32.26,59.82L33.64,58.77" +
            "L35.28,57.95L37.06,57.42L38.76,57.22L40.32,57.27L41.81,57.59L43.29,58.17L44.92,59.10" +
            "L44.98,59.00L44.74,58.41L44.05,57.22L42.51,55.21L24.89,36.80L23.00,34.81Z"
}

/**
 * Five-tier Liquid Glass 2.0 optical material hierarchy.
 * Each level defines distinct translucency, specular sheen, refraction tint, and edge catchlight.
 */
enum class VansycGlassLevel {
    /** Ultra-light transparent glass for floating chips, badges, and subtle overlays. */
    CLEAR,

    /** Balanced translucent frosted glass for standard cards and section containers. */
    FROSTED,

    /** High-contrast dense smoked glass for readable media panels and data sheets. */
    DEEP,

    /** Elevated floating glass with crisp top dome sheen for docks, headers, and modals. */
    FLOATING,

    /** Accent-refracted luminous glass for active now-playing, primary hero, and highlight states. */
    HIGHLIGHTED,
}

@Composable
fun rememberVansycStudioConfig(): VansycStudioConfig {
    val context = LocalContext.current
    LaunchedEffect(context) {
        VansycStudioPreferences.load(context)
    }
    val config by VansycStudioPreferences.config.collectAsState()
    return config
}

/**
 * Hardware-accelerated RenderEffect backdrop blur on Android 12+ (API 31+)
 * with automatic no-op fallback on Android 10–11 or low-end / reduced-motion devices.
 */
fun Modifier.vansycBackdropBlur(radiusDp: Dp = 18.dp): Modifier =
    composed {
        val motion = LocalVansycMotion.current
        val studio = rememberVansycStudioConfig()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            motion.lowEndFallback ||
            motion.reducedMotion ||
            studio.reducedMotionOverride
        ) {
            this
        } else {
            val radiusPx = with(LocalDensity.current) { radiusDp.toPx() }.coerceAtLeast(1f)
            val effect =
                remember(radiusPx) {
                    RenderEffect
                        .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            this.graphicsLayer {
                renderEffect = effect
                clip = true
            }
        }
    }

/**
 * Liquid Glass 2.0 optical surface modifier featuring:
 * - 5 distinct material hierarchy levels ([VansycGlassLevel])
 * - Multi-pass specular top-dome sheen, internal refraction corner wash, and bottom rim bounce
 * - Directional Fresnel highlight border stroke
 * - Context-aware Obsidian dark and refined Light Frost palettes
 * - Automatic GPU-friendly fallback for Android 10–11 and low-RAM devices
 */
fun Modifier.vansycSurfaceGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    level: VansycGlassLevel? = null,
    ambientTint: Color? = null,
    lightMode: Boolean? = null,
): Modifier =
    composed {
        val studio = rememberVansycStudioConfig()
        val motion = LocalVansycMotion.current
        val isLight = lightMode ?: (MaterialTheme.colorScheme.background.luminance() > 0.55f)
        val resolvedLevel =
            level ?: when {
                accentGlow -> VansycGlassLevel.HIGHLIGHTED
                elevated -> VansycGlassLevel.FLOATING
                else -> VansycGlassLevel.FROSTED
            }
        val intensity = studio.glassIntensity.coerceIn(0.30f, 1.0f)
        val primaryAccent = ambientTint ?: studio.accentPreset.primaryColor
        val softAccent = ambientTint ?: studio.accentPreset.softColor
        val lowEnd = motion.lowEndFallback || studio.reducedMotionOverride

        val baseAlpha =
            when (resolvedLevel) {
                VansycGlassLevel.CLEAR -> if (lowEnd) 0.72f else 0.44f
                VansycGlassLevel.FROSTED -> if (lowEnd) 0.88f else 0.68f
                VansycGlassLevel.DEEP -> if (lowEnd) 0.96f else 0.86f
                VansycGlassLevel.FLOATING -> if (lowEnd) 0.92f else 0.76f
                VansycGlassLevel.HIGHLIGHTED -> if (lowEnd) 0.90f else 0.72f
            }
        val effectiveAlpha = (baseAlpha * (0.76f + 0.24f * intensity)).coerceIn(0.34f, 0.97f)
        val lowerAlpha = (effectiveAlpha - 0.10f).coerceAtLeast(0.28f)

        val topBaseColor =
            if (isLight) {
                VansycColors.LightFrostSurface.copy(alpha = (effectiveAlpha + 0.08f).coerceAtMost(0.95f))
            } else {
                when (resolvedLevel) {
                    VansycGlassLevel.DEEP -> VansycColors.DeepGraphite.copy(alpha = effectiveAlpha)
                    VansycGlassLevel.CLEAR -> VansycColors.ElevatedGraphite.copy(alpha = effectiveAlpha)
                    else -> VansycColors.ElevatedGraphite.copy(alpha = effectiveAlpha)
                }
            }

        val midBaseColor =
            if (isLight) {
                VansycColors.LightFrostCanvas.copy(alpha = effectiveAlpha)
            } else {
                VansycColors.DeepGraphite.copy(alpha = lowerAlpha)
            }

        val bottomBaseColor =
            if (isLight) {
                if (resolvedLevel == VansycGlassLevel.HIGHLIGHTED || accentGlow) {
                    softAccent.copy(alpha = 0.14f * intensity)
                } else {
                    Color(0xFFE7EEF9).copy(alpha = effectiveAlpha)
                }
            } else {
                if (resolvedLevel == VansycGlassLevel.HIGHLIGHTED || accentGlow) {
                    primaryAccent.copy(alpha = 0.16f * intensity)
                } else {
                    VansycColors.ObsidianBlack.copy(alpha = (effectiveAlpha + 0.06f).coerceAtMost(0.96f))
                }
            }

        val borderTopAlpha =
            when (resolvedLevel) {
                VansycGlassLevel.CLEAR -> 0.26f
                VansycGlassLevel.FLOATING -> 0.36f
                VansycGlassLevel.HIGHLIGHTED -> 0.44f
                VansycGlassLevel.DEEP -> 0.18f
                VansycGlassLevel.FROSTED -> 0.26f
            } * intensity

        val borderBrush =
            Brush.linearGradient(
                colors =
                    if (isLight) {
                        listOf(
                            VansycColors.PureWhite.copy(alpha = 0.92f),
                            if (resolvedLevel == VansycGlassLevel.HIGHLIGHTED || accentGlow) {
                                primaryAccent.copy(alpha = 0.42f * intensity)
                            } else {
                                Color(0xFFCBD5E1).copy(alpha = 0.55f)
                            },
                            VansycColors.PureWhite.copy(alpha = 0.45f),
                        )
                    } else {
                        listOf(
                            VansycColors.PureWhite.copy(alpha = borderTopAlpha.coerceIn(0.08f, 0.52f)),
                            if (resolvedLevel == VansycGlassLevel.HIGHLIGHTED || accentGlow) {
                                softAccent.copy(alpha = (0.58f * intensity).coerceIn(0.22f, 0.72f))
                            } else {
                                VansycColors.SilverMist.copy(alpha = (0.18f * intensity).coerceIn(0.06f, 0.28f))
                            },
                            VansycColors.PureWhite.copy(alpha = (0.06f * intensity).coerceIn(0.03f, 0.14f)),
                        )
                    },
            )

        val sheenPeakAlpha =
            if (lowEnd) {
                0f
            } else {
                when (resolvedLevel) {
                    VansycGlassLevel.FLOATING -> if (isLight) 0.55f else 0.14f
                    VansycGlassLevel.HIGHLIGHTED -> if (isLight) 0.50f else 0.16f
                    VansycGlassLevel.CLEAR -> if (isLight) 0.40f else 0.11f
                    VansycGlassLevel.FROSTED -> if (isLight) 0.38f else 0.09f
                    VansycGlassLevel.DEEP -> if (isLight) 0.24f else 0.06f
                } * intensity
            }

        val refractionGlowAlpha =
            if (lowEnd) {
                0f
            } else if (resolvedLevel == VansycGlassLevel.HIGHLIGHTED || accentGlow || ambientTint != null) {
                (0.22f * intensity).coerceIn(0.06f, 0.28f)
            } else if (resolvedLevel == VansycGlassLevel.FLOATING) {
                (0.09f * intensity).coerceIn(0.03f, 0.14f)
            } else {
                0f
            }

        this
            .clip(shape)
            .drawWithCache {
                val baseFill =
                    Brush.linearGradient(
                        colors = listOf(topBaseColor, midBaseColor, bottomBaseColor),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.85f, size.height),
                    )
                val topSheen =
                    if (sheenPeakAlpha > 0.005f) {
                        Brush.verticalGradient(
                            colorStops =
                                arrayOf(
                                    0.0f to VansycColors.PureWhite.copy(alpha = sheenPeakAlpha),
                                    0.32f to VansycColors.PureWhite.copy(alpha = sheenPeakAlpha * 0.28f),
                                    0.62f to Color.Transparent,
                                ),
                            startY = 0f,
                            endY = size.height * 0.65f,
                        )
                    } else {
                        null
                    }
                val bottomBounce =
                    if (!lowEnd && !isLight && (resolvedLevel == VansycGlassLevel.FLOATING || resolvedLevel == VansycGlassLevel.HIGHLIGHTED)) {
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, softAccent.copy(alpha = 0.09f * intensity)),
                            startY = size.height * 0.72f,
                            endY = size.height,
                        )
                    } else {
                        null
                    }
                val cornerRefraction =
                    if (refractionGlowAlpha > 0.005f) {
                        Brush.radialGradient(
                            colors = listOf(softAccent.copy(alpha = refractionGlowAlpha), Color.Transparent),
                            center = Offset(size.width * 0.86f, size.height * 0.14f),
                            radius = maxOf(size.width, size.height) * 0.72f,
                        )
                    } else {
                        null
                    }
                onDrawBehind {
                    drawRect(brush = baseFill)
                    cornerRefraction?.let { drawRect(brush = it) }
                    topSheen?.let { drawRect(brush = it) }
                    bottomBounce?.let { drawRect(brush = it) }
                }
            }.border(width = borderWidth, brush = borderBrush, shape = shape)
    }

@Composable
fun VansycGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentGlow: Boolean = false,
    elevated: Boolean = false,
    level: VansycGlassLevel? = null,
    ambientTint: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .vansycSurfaceGlass(
                    shape = shape,
                    accentGlow = accentGlow,
                    elevated = elevated,
                    level = level,
                    ambientTint = ambientTint,
                ).padding(contentPadding),
        content = content,
    )
}

@Composable
fun VansycFloatingDock(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    ambientTint: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .vansycSurfaceGlass(
                    shape = shape,
                    level = VansycGlassLevel.FLOATING,
                    ambientTint = ambientTint,
                ).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun VansycAmbientBackdrop(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val studio = rememberVansycStudioConfig()
    val tint = accent ?: studio.accentPreset.primaryColor
    val softTint = accent ?: studio.accentPreset.softColor
    Box(
        modifier =
            modifier.drawWithCache {
                val topGlow =
                    Brush.radialGradient(
                        colors = listOf(tint.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.08f),
                        radius = maxOf(size.width, size.height) * 0.65f,
                    )
                val sideGlow =
                    Brush.radialGradient(
                        colors = listOf(softTint.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.34f),
                        radius = maxOf(size.width, size.height) * 0.55f,
                    )
                onDrawBehind {
                    drawRect(color = VansycColors.ObsidianBlack)
                    drawRect(brush = topGlow)
                    drawRect(brush = sideGlow)
                }
            },
        content = content,
    )
}

/**
 * Renders the official geometric VANSYC V-Music-Note emblem vector crisply at any size.
 */
@Composable
fun VansycLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = VansycColors.PureWhite,
) {
    val logoPath =
        remember {
            PathParser().parsePathString(VansycColors.LOGO_V_NOTE_PATH).toPath()
        }
    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f
        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            drawPath(path = logoPath, color = tint)
        }
    }
}

@Composable
fun VansycGlassPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    testTagName: String? = null,
) {
    val studio = rememberVansycStudioConfig()
    val motion = LocalVansycMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.reducedMotion && !studio.reducedMotionOverride) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "vansyc_pill_scale",
    )

    val taggedModifier = if (testTagName != null) modifier.testTag(testTagName) else modifier
    Row(
        modifier =
            taggedModifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.defaultMinSize(minHeight = 48.dp)
                .vansycSurfaceGlass(
                    shape = CircleShape,
                    level = if (highlighted) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FLOATING,
                ).clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = studio.accentPreset.softColor),
                    onClick = onClick,
                ).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) studio.accentPreset.softColor else VansycColors.PureWhite,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = VansycColors.PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VansycSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = VansycColors.PureWhite,
            letterSpacing = 0.2.sp,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist,
            )
        }
    }
}

/**
 * Battery-conscious multi-style live audio visualizer driven by [AudioSpectrumMeter].
 * Automatically slows frame pacing on low-end devices and rests cleanly when playback pauses.
 */
@Composable
fun VansycAudioVisualizer(
    isPlaying: Boolean,
    style: VansycVisualizerStyle,
    modifier: Modifier = Modifier,
    barCount: Int = 24,
) {
    val studio = rememberVansycStudioConfig()
    val motion = LocalVansycMotion.current
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    var levels by remember(barCount) { mutableStateOf(FloatArray(barCount) { 0.12f }) }

    DisposableEffect(isPlaying) {
        if (isPlaying) AudioSpectrumMeter.addConsumer()
        onDispose { if (isPlaying) AudioSpectrumMeter.removeConsumer() }
    }

    LaunchedEffect(isPlaying, motion.reducedMotion, motion.lowEndFallback, studio.reducedMotionOverride, barCount) {
        if (!isPlaying || motion.reducedMotion || studio.reducedMotionOverride) {
            levels = FloatArray(barCount) { 0.12f }
            return@LaunchedEffect
        }
        val frameDelayMs = if (motion.lowEndFallback) 50L else 28L
        val smoothed = FloatArray(barCount) { 0.12f }
        while (true) {
            val raw = AudioSpectrumMeter.levels()
            val rawSize = raw.size.coerceAtLeast(1)
            for (i in 0 until barCount) {
                val mappedIdx = ((i.toFloat() / barCount) * rawSize).toInt().coerceIn(0, rawSize - 1)
                val target = raw.getOrElse(mappedIdx) { 0.14f }.coerceIn(0.10f, 1.0f)
                smoothed[i] = smoothed[i] * 0.55f + target * 0.45f
            }
            levels = smoothed.copyOf()
            delay(frameDelayMs)
        }
    }

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        when (style) {
            VansycVisualizerStyle.LIQUID_BARS -> {
                val slotWidth = size.width / levels.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.56f).coerceAtLeast(2.5f)
                val brush =
                    Brush.verticalGradient(
                        colors = listOf(VansycColors.PureWhite, softAccent, accent),
                    )
                levels.forEachIndexed { index, level ->
                    val barHeight = (size.height * level).coerceAtLeast(size.height * 0.10f)
                    val x = index * slotWidth + (slotWidth - barWidth) * 0.5f
                    val y = (size.height - barHeight) * 0.5f
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }

            VansycVisualizerStyle.HORIZON_WAVE -> {
                val midY = size.height * 0.5f
                val stepX = size.width / (levels.size - 1).coerceAtLeast(1)
                val topPath = Path()
                val fillPath = Path()
                levels.forEachIndexed { index, level ->
                    val x = index * stepX
                    val amp = (level * size.height * 0.44f)
                    val y = midY - amp
                    if (index == 0) {
                        topPath.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = (index - 1) * stepX
                        val ctrlX = (prevX + x) * 0.5f
                        val prevY = midY - (levels[index - 1] * size.height * 0.44f)
                        topPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                        fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                    }
                }
                fillPath.lineTo(size.width, midY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.42f), Color.Transparent)),
                )
                drawPath(
                    path = topPath,
                    brush = Brush.horizontalGradient(listOf(softAccent, VansycColors.PureWhite, accent)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            VansycVisualizerStyle.PULSE_ORBS -> {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val minSide = minOf(size.width, size.height)
                val avgEnergy = levels.average().toFloat().coerceIn(0.10f, 1.0f)
                val baseRadius = minSide * 0.24f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.42f * avgEnergy + 0.12f), Color.Transparent),
                            center = center,
                            radius = minSide * 0.5f,
                        ),
                    radius = minSide * 0.5f,
                    center = center,
                )
                val count = levels.size.coerceAtLeast(1)
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (2.0 * PI)
                    val reach = baseRadius + levels[i] * (minSide * 0.22f)
                    val sx = center.x + cos(angle).toFloat() * baseRadius
                    val sy = center.y + sin(angle).toFloat() * baseRadius
                    val ex = center.x + cos(angle).toFloat() * reach
                    val ey = center.y + sin(angle).toFloat() * reach
                    drawLine(
                        color = if (i % 2 == 0) softAccent else VansycColors.PureWhite.copy(alpha = 0.85f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = VansycColors.DeepGraphite,
                    radius = baseRadius * 0.82f,
                    center = center,
                )
                drawCircle(
                    color = softAccent.copy(alpha = 0.7f),
                    radius = baseRadius * 0.82f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            VansycVisualizerStyle.MINIMAL_LINE -> {
                val stepX = size.width / levels.size.coerceAtLeast(1)
                val midY = size.height * 0.5f
                levels.forEachIndexed { index, level ->
                    val x = index * stepX + stepX * 0.5f
                    val radius = (2.2f + level * 5.5f).dp.toPx().coerceAtMost(size.height * 0.36f)
                    drawCircle(
                        color = if (index % 3 == 0) accent else VansycColors.SilverMist.copy(alpha = 0.55f + 0.45f * level),
                        radius = radius,
                        center = Offset(x, midY),
                    )
                }
            }
        }
    }
}

@Composable
fun VansycAmbientDivider(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                VansycColors.PureWhite.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                    ),
                ),
    )
}

/**
 * Semantic Liquid Glass 3.0 surface roles giving each UI layer distinct optical properties.
 */
enum class VansycGlassRole {
    DOCK,
    CRYSTAL_CONTROL,
    ISLAND,
    ELEVATED_DIALOG,
    ARTWORK_PANEL,
    SETTINGS_FROST,
}

fun Modifier.vansycRoleGlass(
    role: VansycGlassRole,
    shape: Shape = RoundedCornerShape(24.dp),
    ambientTint: Color? = null,
    active: Boolean = false,
): Modifier =
    when (role) {
        VansycGlassRole.DOCK ->
            vansycSurfaceGlass(
                shape = shape,
                level = if (active) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FLOATING,
                borderWidth = 1.dp,
                ambientTint = ambientTint,
            )

        VansycGlassRole.CRYSTAL_CONTROL ->
            vansycSurfaceGlass(
                shape = shape,
                level = if (active) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.CLEAR,
                borderWidth = 1.dp,
                ambientTint = ambientTint,
            )

        VansycGlassRole.ISLAND ->
            vansycSurfaceGlass(
                shape = shape,
                level = VansycGlassLevel.DEEP,
                borderWidth = 1.2.dp,
                ambientTint = ambientTint,
            )

        VansycGlassRole.ELEVATED_DIALOG ->
            vansycSurfaceGlass(
                shape = shape,
                level = VansycGlassLevel.FLOATING,
                borderWidth = 1.2.dp,
                ambientTint = ambientTint,
            )

        VansycGlassRole.ARTWORK_PANEL ->
            vansycSurfaceGlass(
                shape = shape,
                level = VansycGlassLevel.FROSTED,
                borderWidth = 1.dp,
                ambientTint = ambientTint,
            )

        VansycGlassRole.SETTINGS_FROST ->
            vansycSurfaceGlass(
                shape = shape,
                level = if (active) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FROSTED,
                borderWidth = 0.9.dp,
                ambientTint = ambientTint,
            )
    }

/**
 * Crash-proof Android Drawable renderer for Jetpack Compose.
 * Safely renders VectorDrawable, Gradient/Shape XML, LayerDrawable, AdaptiveIconDrawable,
 * PNG, JPG, and WebP without ever throwing painterResource's "Only VectorDrawables..." error.
 */
@Composable
fun VansycDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    renderSizePx: Int = 192,
) {
    val context = LocalContext.current
    val bitmap =
        remember(context, resId, renderSizePx) {
            runCatching {
                ContextCompat
                    .getDrawable(context, resId)
                    ?.toBitmap(width = renderSizePx, height = renderSizePx)
                    ?.asImageBitmap()
            }.getOrNull()
        }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

