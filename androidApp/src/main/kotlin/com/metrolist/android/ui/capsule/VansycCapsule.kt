/*
 * VANSYC (Leovan studio) - Based on Metrolist Project (GPL-3.0)
 */

package com.metrolist.android.ui.capsule

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.equalizer.AudioSpectrumMeter
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.LocalVansycMotion
import com.metrolist.shared.ui.theme.VansycPalette
import com.metrolist.shared.ui.theme.vansycLiquidGlass
import kotlinx.coroutines.delay

object VansycCapsulePermissions {
    fun canDrawOverlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun createOverlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

@Composable
fun VansycCapsulePill(
    title: String,
    artist: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val motion = LocalVansycMotion.current
    var spectrum by remember { mutableStateOf(FloatArray(5) { 0.2f }) }

    DisposableEffect(isPlaying) {
        if (isPlaying) AudioSpectrumMeter.addConsumer()
        onDispose { if (isPlaying) AudioSpectrumMeter.removeConsumer() }
    }

    LaunchedEffect(isPlaying, motion.reducedMotion) {
        if (!isPlaying || motion.reducedMotion) {
            spectrum = FloatArray(5) { 0.2f }
            return@LaunchedEffect
        }
        val intervalMs = if (motion.lowEndFallback) 50L else 33L
        while (true) {
            val bands = AudioSpectrumMeter.levels()
            spectrum =
                FloatArray(5) { idx ->
                    val start = idx * 3
                    val avg = (0..2).map { bands.getOrElse(start + it) { 0.15f } }.average().toFloat()
                    avg.coerceIn(0.14f, 1f)
                }
            delay(intervalMs)
        }
    }

    val capsuleShape = if (expanded) RoundedCornerShape(28.dp) else CircleShape
    Column(
        modifier =
            modifier
                .animateContentSize(animationSpec = motion.fluidSpring())
                .vansycLiquidGlass(shape = capsuleShape, accentGlow = isPlaying)
                .clickable { expanded = !expanded }
                .padding(horizontal = if (expanded) 16.dp else 10.dp, vertical = if (expanded) 14.dp else 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                url = artworkUrl,
                contentDescription = title,
                modifier =
                    Modifier
                        .size(if (expanded) 48.dp else 28.dp)
                        .clip(if (expanded) RoundedCornerShape(12.dp) else CircleShape)
                        .clickable(onClick = onOpenFullPlayer),
            )
            Column(modifier = Modifier.weight(1f, fill = expanded)) {
                Text(
                    text = title,
                    style = if (expanded) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VansycPalette.PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (expanded) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycPalette.SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CapsuleMiniWaveform(
                levels = spectrum,
                modifier = Modifier.size(width = 24.dp, height = 16.dp),
            )
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                color = VansycPalette.ElectricBlue,
                trackColor = VansycPalette.PureWhite.copy(alpha = 0.14f),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSkipPrevious) {
                    Icon(MetrolistIcons.Rounded.SkipPrevious, contentDescription = null, tint = VansycPalette.PureWhite)
                }
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = VansycPalette.SoftBlue,
                    )
                }
                IconButton(onClick = onSkipNext) {
                    Icon(MetrolistIcons.Rounded.SkipNext, contentDescription = null, tint = VansycPalette.PureWhite)
                }
            }
        }
    }
}

@Composable
private fun CapsuleMiniWaveform(
    levels: FloatArray,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val barWidth = size.width / (levels.size * 1.8f)
        val gap = (size.width - barWidth * levels.size) / (levels.size - 1).coerceAtLeast(1)
        levels.forEachIndexed { i, level ->
            val barHeight = (size.height * level).coerceAtLeast(3f)
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = if (i % 2 == 0) VansycPalette.SoftBlue else VansycPalette.PureWhite.copy(alpha = 0.85f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
