/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.shared.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

object VansycPalette {
    val ObsidianBlack = Color(0xFF08090C)
    val DeepGraphite = Color(0xFF17191F)
    val ElevatedGraphite = Color(0xFF1F232D)
    val LightFrost = Color(0xFFF4F7FC)
    val PureWhite = Color(0xFFFFFFFF)
    val SilverMist = Color(0xFFBFC5D1)
    val ElectricBlue = Color(0xFF3B82F6)
    val SoftBlue = Color(0xFF60A5FA)
}

@Immutable
data class VansycMotionConfig(
    val reducedMotion: Boolean = false,
    val lowEndFallback: Boolean = false,
) {
    fun fluidSpring(): FiniteAnimationSpec<IntSize> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        }
}

val LocalVansycMotion = compositionLocalOf { VansycMotionConfig() }

fun ColorScheme.withVansycLiquidGlass(isDark: Boolean): ColorScheme =
    if (isDark) {
        copy(
            background = VansycPalette.ObsidianBlack,
            surface = VansycPalette.ObsidianBlack,
            surfaceDim = VansycPalette.ObsidianBlack,
            surfaceContainerLowest = VansycPalette.ObsidianBlack,
            surfaceContainerLow = Color(0xFF0E1016),
            surfaceContainer = VansycPalette.DeepGraphite,
            surfaceContainerHigh = Color(0xFF1E222C),
            surfaceContainerHighest = Color(0xFF262B38),
            onBackground = VansycPalette.PureWhite,
            onSurface = VansycPalette.PureWhite,
            onSurfaceVariant = VansycPalette.SilverMist,
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFF182B4D),
            onPrimaryContainer = VansycPalette.SoftBlue,
            secondary = VansycPalette.SoftBlue,
            onSecondary = VansycPalette.ObsidianBlack,
            outline = Color(0x38FFFFFF),
            outlineVariant = Color(0x22FFFFFF),
        )
    } else {
        copy(
            background = VansycPalette.LightFrost,
            surface = VansycPalette.LightFrost,
            surfaceContainerLow = Color(0xFFEDF2FA),
            surfaceContainer = Color(0xFFE7EEF8),
            surfaceContainerHigh = Color(0xFFDDE6F4),
            surfaceContainerHighest = VansycPalette.PureWhite,
            onBackground = VansycPalette.ObsidianBlack,
            onSurface = VansycPalette.ObsidianBlack,
            onSurfaceVariant = Color(0xFF475569),
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF0F2958),
            secondary = VansycPalette.SoftBlue,
            outline = Color(0x3008090C),
            outlineVariant = Color(0x1808090C),
        )
    }

fun Modifier.vansycLiquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
): Modifier =
    composed {
        val motion = LocalVansycMotion.current
        val isLight = MaterialTheme.colorScheme.background.luminance() > 0.55f
        val topAlpha = if (motion.lowEndFallback) 0.94f else 0.78f
        val bottomAlpha = if (motion.lowEndFallback) 0.96f else 0.88f

        val borderBrush =
            Brush.linearGradient(
                colors =
                    if (isLight) {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.92f),
                            if (accentGlow) VansycPalette.ElectricBlue.copy(alpha = 0.42f) else Color(0xFFCBD5E1),
                            VansycPalette.PureWhite.copy(alpha = 0.45f),
                        )
                    } else if (accentGlow) {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.34f),
                            VansycPalette.SoftBlue.copy(alpha = 0.56f),
                            VansycPalette.ElectricBlue.copy(alpha = 0.24f),
                        )
                    } else {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.28f),
                            VansycPalette.SilverMist.copy(alpha = 0.14f),
                            VansycPalette.PureWhite.copy(alpha = 0.05f),
                        )
                    },
            )
        this
            .clip(shape)
            .drawWithCache {
                val fillBrush =
                    Brush.linearGradient(
                        colors =
                            if (isLight) {
                                listOf(
                                    VansycPalette.PureWhite.copy(alpha = topAlpha),
                                    VansycPalette.LightFrost.copy(alpha = bottomAlpha),
                                )
                            } else {
                                listOf(
                                    VansycPalette.ElevatedGraphite.copy(alpha = topAlpha),
                                    VansycPalette.DeepGraphite.copy(alpha = bottomAlpha),
                                    if (accentGlow) {
                                        VansycPalette.ElectricBlue.copy(alpha = 0.14f)
                                    } else {
                                        VansycPalette.ObsidianBlack.copy(alpha = bottomAlpha)
                                    },
                                )
                            },
                        start = Offset.Zero,
                        end = Offset(size.width * 0.85f, size.height),
                    )
                val topSheen =
                    if (!motion.lowEndFallback) {
                        Brush.verticalGradient(
                            colors = listOf(VansycPalette.PureWhite.copy(alpha = if (isLight) 0.45f else 0.11f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.48f,
                        )
                    } else {
                        null
                    }
                onDrawBehind {
                    drawRect(brush = fillBrush)
                    topSheen?.let { drawRect(brush = it) }
                }
            }.border(width = 1.dp, brush = borderBrush, shape = shape)
    }
