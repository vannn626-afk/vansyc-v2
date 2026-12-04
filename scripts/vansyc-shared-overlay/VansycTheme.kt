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
    val DeepGraphite = Color(0xFF11141B)
    val ElevatedGraphite = Color(0xFF191E28)
    val LightFrost = Color(0xFFF4F6FA)
    val PureWhite = Color(0xFFFFFFFF)
    val SoftWhite = Color(0xFFF4F6FA)
    val SilverMist = Color(0xFFBFC7D5)
    val MutedSilver = Color(0xFF8993A4)
    val ElectricBlue = Color(0xFF3985FF)
    val SoftBlue = Color(0xFF72ACFF)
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

/**
 * Applies the unified VANSYC 3.1 Obsidian / Graphite / Electric Blue / Silver palette across
 * EVERY Material 3 color token so no dynamic wallpaper brown, purple, or green leaks into
 * FilterChips, Switches, Navigation indicators, or dialogs.
 */
fun ColorScheme.withVansycLiquidGlass(isDark: Boolean): ColorScheme =
    if (isDark) {
        copy(
            background = VansycPalette.ObsidianBlack,
            surface = VansycPalette.ObsidianBlack,
            surfaceDim = VansycPalette.ObsidianBlack,
            surfaceBright = VansycPalette.ElevatedGraphite,
            surfaceVariant = VansycPalette.ElevatedGraphite,
            surfaceTint = VansycPalette.ElectricBlue,
            surfaceContainerLowest = VansycPalette.ObsidianBlack,
            surfaceContainerLow = Color(0xFF0C0F14),
            surfaceContainer = VansycPalette.DeepGraphite,
            surfaceContainerHigh = VansycPalette.ElevatedGraphite,
            surfaceContainerHighest = Color(0xFF222836),
            onBackground = VansycPalette.PureWhite,
            onSurface = VansycPalette.PureWhite,
            onSurfaceVariant = VansycPalette.SilverMist,
            inverseSurface = VansycPalette.SoftWhite,
            inverseOnSurface = VansycPalette.ObsidianBlack,
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFF132645),
            onPrimaryContainer = VansycPalette.SoftBlue,
            inversePrimary = VansycPalette.SoftBlue,
            secondary = VansycPalette.SoftBlue,
            onSecondary = VansycPalette.ObsidianBlack,
            secondaryContainer = Color(0xFF182A48),
            onSecondaryContainer = VansycPalette.SoftWhite,
            tertiary = VansycPalette.SilverMist,
            onTertiary = VansycPalette.ObsidianBlack,
            tertiaryContainer = VansycPalette.ElevatedGraphite,
            onTertiaryContainer = VansycPalette.SoftWhite,
            outline = Color(0x38BFC7D5),
            outlineVariant = Color(0x1FBFC7D5),
            scrim = Color(0xCC040507),
        )
    } else {
        copy(
            background = VansycPalette.LightFrost,
            surface = VansycPalette.LightFrost,
            surfaceDim = Color(0xFFE6ECF5),
            surfaceBright = VansycPalette.PureWhite,
            surfaceVariant = Color(0xFFE7EDF7),
            surfaceTint = VansycPalette.ElectricBlue,
            surfaceContainerLowest = VansycPalette.PureWhite,
            surfaceContainerLow = Color(0xFFEDF1F8),
            surfaceContainer = Color(0xFFE5ECF6),
            surfaceContainerHigh = Color(0xFFDCE5F3),
            surfaceContainerHighest = Color(0xFFD3DFEE),
            onBackground = VansycPalette.ObsidianBlack,
            onSurface = VansycPalette.ObsidianBlack,
            onSurfaceVariant = Color(0xFF4C566A),
            inverseSurface = VansycPalette.DeepGraphite,
            inverseOnSurface = VansycPalette.SoftWhite,
            primary = VansycPalette.ElectricBlue,
            onPrimary = VansycPalette.PureWhite,
            primaryContainer = Color(0xFFDCEBFF),
            onPrimaryContainer = Color(0xFF0B2552),
            inversePrimary = VansycPalette.SoftBlue,
            secondary = Color(0xFF2B6CE0),
            onSecondary = VansycPalette.PureWhite,
            secondaryContainer = Color(0xFFDCEBFF),
            onSecondaryContainer = Color(0xFF0E2A5C),
            tertiary = Color(0xFF5A657A),
            onTertiary = VansycPalette.PureWhite,
            tertiaryContainer = Color(0xFFE3EAF4),
            onTertiaryContainer = VansycPalette.ObsidianBlack,
            outline = Color(0x3611141B),
            outlineVariant = Color(0x1C11141B),
            scrim = Color(0x9908090C),
        )
    }

fun Modifier.vansycLiquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
): Modifier =
    composed {
        val motion = LocalVansycMotion.current
        val isLight = MaterialTheme.colorScheme.background.luminance() > 0.55f
        val topAlpha = if (motion.lowEndFallback) 0.80f else 0.54f
        val bottomAlpha = if (motion.lowEndFallback) 0.88f else 0.66f

        val borderBrush =
            Brush.linearGradient(
                colors =
                    if (isLight) {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.88f),
                            if (accentGlow) VansycPalette.ElectricBlue.copy(alpha = 0.45f) else Color(0xFFB8C4D8).copy(alpha = 0.60f),
                            VansycPalette.PureWhite.copy(alpha = 0.40f),
                        )
                    } else if (accentGlow) {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.34f),
                            VansycPalette.SoftBlue.copy(alpha = 0.54f),
                            VansycPalette.ElectricBlue.copy(alpha = 0.24f),
                        )
                    } else {
                        listOf(
                            VansycPalette.PureWhite.copy(alpha = 0.24f),
                            VansycPalette.SilverMist.copy(alpha = 0.12f),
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
                                        VansycPalette.ElectricBlue.copy(alpha = 0.16f)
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
                            colors = listOf(VansycPalette.PureWhite.copy(alpha = if (isLight) 0.38f else 0.10f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.45f,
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
