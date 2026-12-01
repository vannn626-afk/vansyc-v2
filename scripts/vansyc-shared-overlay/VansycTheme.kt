/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.shared.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

object VansycPalette {
    val ObsidianBlack = Color(0xFF08090C)
    val DeepGraphite = Color(0xFF17191F)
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
            surfaceContainerHigh = Color(0xFF1D2028),
            surfaceContainerHighest = Color(0xFF252934),
            onBackground = VansycPalette.PureWhite,
            onSurface = VansycPalette.PureWhite,
            onSurfaceVariant = VansycPalette.SilverMist,
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFF182B4D),
            onPrimaryContainer = VansycPalette.SoftBlue,
            secondary = VansycPalette.SoftBlue,
            onSecondary = VansycPalette.ObsidianBlack,
            outline = Color(0x33FFFFFF),
            outlineVariant = Color(0x1FFFFFFF),
        )
    } else {
        copy(
            background = Color(0xFFF4F6FA),
            surface = Color(0xFFF4F6FA),
            surfaceContainerLow = Color(0xFFECEFF6),
            surfaceContainer = Color(0xFFE6EBF4),
            surfaceContainerHigh = Color(0xFFDDE4F0),
            onBackground = VansycPalette.ObsidianBlack,
            onSurface = VansycPalette.ObsidianBlack,
            onSurfaceVariant = Color(0xFF4B5565),
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF0F2958),
            secondary = VansycPalette.SoftBlue,
        )
    }

fun Modifier.vansycLiquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
): Modifier =
    composed {
        val motion = LocalVansycMotion.current
        val topAlpha = if (motion.lowEndFallback) 0.94f else 0.86f
        val bottomAlpha = if (motion.lowEndFallback) 0.96f else 0.90f
        val fillBrush =
            Brush.verticalGradient(
                colors =
                    listOf(
                        VansycPalette.DeepGraphite.copy(alpha = topAlpha),
                        VansycPalette.ObsidianBlack.copy(alpha = bottomAlpha),
                    ),
            )
        val borderBrush =
            Brush.verticalGradient(
                colors =
                    if (accentGlow) {
                        listOf(
                            VansycPalette.SoftBlue.copy(alpha = 0.55f),
                            VansycPalette.ElectricBlue.copy(alpha = 0.28f),
                        )
                    } else {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.24f),
                            VansycPalette.PureWhite.copy(alpha = 0.06f),
                        )
                    },
            )
        this
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    }
