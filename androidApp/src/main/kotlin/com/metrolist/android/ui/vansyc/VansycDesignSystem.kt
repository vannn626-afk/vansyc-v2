/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
    val PureWhite = Color(0xFFFFFFFF)
    val SilverMist = Color(0xFFBFC5D1)
    val MutedSilver = Color(0xFF8C94A6)
    val ElectricBlue = Color(0xFF3B82F6)
    val SoftBlue = Color(0xFF60A5FA)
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
 * Reusable Liquid Glass surface modifier honoring user glass intensity,
 * accent glow, specular edge highlights, and low-end device fallback.
 */
fun Modifier.vansycSurfaceGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
): Modifier =
    composed {
        val studio = rememberVansycStudioConfig()
        val motion = LocalVansycMotion.current
        val intensity = studio.glassIntensity.coerceIn(0.30f, 1.0f)
        val accent = studio.accentPreset.primaryColor
        val softAccent = studio.accentPreset.softColor

        val topAlpha =
            if (motion.lowEndFallback) {
                (if (elevated) 0.94f else 0.88f)
            } else {
                (if (elevated) 0.86f else 0.74f) * (0.72f + 0.28f * intensity)
            }.coerceIn(0.42f, 0.96f)
        val bottomAlpha = (topAlpha - 0.14f).coerceAtLeast(0.36f)

        val surfaceBrush =
            Brush.linearGradient(
                colors =
                    listOf(
                        VansycColors.ElevatedGraphite.copy(alpha = topAlpha),
                        VansycColors.DeepGraphite.copy(alpha = bottomAlpha),
                        if (accentGlow) {
                            accent.copy(alpha = 0.14f * intensity)
                        } else {
                            VansycColors.ObsidianBlack.copy(alpha = topAlpha)
                        },
                    ),
            )

        val borderBrush =
            Brush.linearGradient(
                colors =
                    listOf(
                        VansycColors.PureWhite.copy(alpha = 0.24f * intensity),
                        if (accentGlow) {
                            softAccent.copy(alpha = 0.56f * intensity)
                        } else {
                            VansycColors.SilverMist.copy(alpha = 0.16f * intensity)
                        },
                        VansycColors.PureWhite.copy(alpha = 0.05f * intensity),
                    ),
            )

        this
            .clip(shape)
            .background(surfaceBrush, shape)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
    }

@Composable
fun VansycGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentGlow: Boolean = false,
    elevated: Boolean = false,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .vansycSurfaceGlass(shape = shape, accentGlow = accentGlow, elevated = elevated)
                .padding(contentPadding),
        content = content,
    )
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
        targetValue = if (pressed && !motion.reducedMotion) 0.95f else 1f,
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
                .vansycSurfaceGlass(shape = CircleShape, accentGlow = highlighted)
                .clickable(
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

    LaunchedEffect(isPlaying, motion.reducedMotion, motion.lowEndFallback, barCount) {
        if (!isPlaying || motion.reducedMotion) {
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
                                VansycColors.PureWhite.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                    ),
                ),
    )
}
