/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.vansyc.LocalVansycDarkSurface
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.vansycFilterChipBorder
import com.metrolist.android.ui.vansyc.vansycFilterChipColors
import com.metrolist.android.ui.vansyc.vansycTextFieldColors
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.roundToInt

private val LIVE_CLIP_DURATIONS_SEC = listOf(5, 8, 10, 12, 15)

@Composable
fun PosterrLiveInspectorPanel(
    liveConfig: PosterrLiveConfig,
    accent: Color,
    softAccent: Color,
    isAudioPreviewPlaying: Boolean,
    canImportPlayingLyrics: Boolean,
    onUpdateLiveConfig: (PosterrLiveConfig) -> Unit,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit,
    onToggleAudioPreview: () -> Unit,
    onImportPlayingLyrics: () -> Unit,
) {
    var showLyricEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Motion Toggle + Floating Presets
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = liveConfig.enabled,
                onClick = { onUpdateLiveConfig(liveConfig.copy(enabled = !liveConfig.enabled)) },
                label = { Text(if (liveConfig.enabled) "Live ON" else "Live OFF") },
                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                border = vansycFilterChipBorder(selected = liveConfig.enabled, softAccent = softAccent),
                shape = CircleShape,
                modifier = Modifier.testTag("posterr_live_toggle"),
            )
            PosterrMotionPreset.entries.forEach { preset ->
                val isSelected = liveConfig.enabled && liveConfig.motionPreset == preset
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                enabled = true,
                                motionPreset = preset,
                            ),
                        )
                    },
                    label = { Text(preset.label) },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = isSelected, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_motion_${preset.name.lowercase()}"),
                )
            }
        }

        // Clip Duration Selector (5s - 15s)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CLIP",
                style = MaterialTheme.typography.labelSmall,
                color = softAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(end = 2.dp),
            )
            LIVE_CLIP_DURATIONS_SEC.forEach { sec ->
                val isSelected = liveConfig.durationSec == sec
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val maxStart = (liveConfig.audioDurationMs - sec * 1000L).coerceAtLeast(0L)
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                enabled = true,
                                durationSec = sec,
                                audioStartMs = liveConfig.audioStartMs.coerceIn(0L, maxStart),
                            ),
                        )
                    },
                    label = { Text("${sec}s") },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = isSelected, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_live_duration_${sec}s"),
                )
            }
        }

        // Float Intensity Slider
        LiveSliderRow(
            label = "Float",
            value = liveConfig.motionIntensity,
            range = 0.25f..1.40f,
            valueLabel = "${(liveConfig.motionIntensity * 100).roundToInt()}%",
            accent = accent,
            softAccent = softAccent,
            onValueChange = { intensity ->
                onUpdateLiveConfig(liveConfig.copy(enabled = true, motionIntensity = intensity))
            },
        )

        // Custom Audio Clip Picker & Start Trim
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = liveConfig.audioUri != null,
                onClick = onPickAudio,
                leadingIcon = {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = if (liveConfig.audioUri != null) liveConfig.audioLabel.ifBlank { "Custom Audio" } else "Pick Audio",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                border = vansycFilterChipBorder(selected = liveConfig.audioUri != null, softAccent = softAccent),
                shape = CircleShape,
                modifier = Modifier.testTag("posterr_live_pick_audio"),
            )
            if (liveConfig.audioUri != null) {
                FilterChip(
                    selected = isAudioPreviewPlaying,
                    onClick = onToggleAudioPreview,
                    leadingIcon = {
                        Icon(
                            imageVector = if (isAudioPreviewPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (isAudioPreviewPlaying) "Stop" else "Hear Clip") },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = isAudioPreviewPlaying, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_live_preview_audio"),
                )
                FilterChip(
                    selected = false,
                    onClick = onClearAudio,
                    label = { Text("Remove") },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_live_clear_audio"),
                )
            }
        }

        if (liveConfig.audioUri != null) {
            val clipDurationMs = liveConfig.durationSec * 1000L
            val maxStartMs = (liveConfig.audioDurationMs - clipDurationMs).coerceAtLeast(0L)
            if (maxStartMs > 0L) {
                val endMs = (liveConfig.audioStartMs + clipDurationMs).coerceAtMost(liveConfig.audioDurationMs)
                LiveSliderRow(
                    label = "Start",
                    value = liveConfig.audioStartMs.coerceIn(0L, maxStartMs).toFloat(),
                    range = 0f..maxStartMs.toFloat(),
                    valueLabel = "${formatMillisShort(liveConfig.audioStartMs)}-${formatMillisShort(endMs)}",
                    accent = accent,
                    softAccent = softAccent,
                    valueLabelWidthDp = 76,
                    onValueChange = { startFloat ->
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                enabled = true,
                                audioStartMs = startFloat.toLong().coerceIn(0L, maxStartMs),
                            ),
                        )
                    },
                )
            }
        }

        // Liquid Glass Lyric Player Controls
        val lyricCfg = liveConfig.lyricConfig
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = lyricCfg.enabled,
                onClick = {
                    if (!lyricCfg.enabled && lyricCfg.lines.isEmpty()) {
                        showLyricEditor = true
                    } else {
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                enabled = true,
                                lyricConfig = lyricCfg.copy(enabled = !lyricCfg.enabled),
                            ),
                        )
                    }
                },
                label = { Text("Lyric Player") },
                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                border = vansycFilterChipBorder(selected = lyricCfg.enabled, softAccent = softAccent),
                shape = CircleShape,
                modifier = Modifier.testTag("posterr_live_lyric_toggle"),
            )
            if (canImportPlayingLyrics) {
                FilterChip(
                    selected = false,
                    onClick = onImportPlayingLyrics,
                    label = { Text("Use Song Lyrics") },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_live_import_lyrics"),
                )
            }
            FilterChip(
                selected = false,
                onClick = { showLyricEditor = true },
                leadingIcon = {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                },
                label = { Text("Edit Lyrics") },
                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                shape = CircleShape,
                modifier = Modifier.testTag("posterr_live_edit_lyrics"),
            )
            if (lyricCfg.enabled) {
                FilterChip(
                    selected = lyricCfg.behindSubject,
                    onClick = {
                        onUpdateLiveConfig(
                            liveConfig.copy(
                                lyricConfig = lyricCfg.copy(behindSubject = !lyricCfg.behindSubject),
                            ),
                        )
                    },
                    label = { Text(if (lyricCfg.behindSubject) "Behind Subject" else "Front Glass") },
                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                    border = vansycFilterChipBorder(selected = lyricCfg.behindSubject, softAccent = softAccent),
                    shape = CircleShape,
                    modifier = Modifier.testTag("posterr_live_lyric_layer"),
                )
            }
        }

        if (lyricCfg.enabled && lyricCfg.lines.isNotEmpty()) {
            LiveSliderRow(
                label = "Lyric Y",
                value = lyricCfg.normalizedY,
                range = 0.16f..0.88f,
                valueLabel = "${(lyricCfg.normalizedY * 100).roundToInt()}%",
                accent = accent,
                softAccent = softAccent,
                onValueChange = { y ->
                    onUpdateLiveConfig(
                        liveConfig.copy(
                            lyricConfig = lyricCfg.copy(normalizedY = y.coerceIn(0.16f, 0.88f)),
                        ),
                    )
                },
            )
        }
    }

    if (showLyricEditor) {
        PosterrLiveLyricEditorDialog(
            initialLines = liveConfig.lyricConfig.lines,
            accent = accent,
            onDismiss = { showLyricEditor = false },
            onSave = { parsedLines ->
                onUpdateLiveConfig(
                    liveConfig.copy(
                        enabled = true,
                        lyricConfig =
                            liveConfig.lyricConfig.copy(
                                enabled = parsedLines.isNotEmpty(),
                                lines = parsedLines,
                            ),
                    ),
                )
                showLyricEditor = false
            },
        )
    }
}

@Composable
private fun PosterrLiveLyricEditorDialog(
    initialLines: List<String>,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var draft by remember(initialLines) {
        mutableStateOf(
            if (initialLines.isNotEmpty()) {
                initialLines.joinToString("\n")
            } else {
                "Drifting through the midnight glow\nEvery note floats slow and low\nLiquid glass in stereo"
            },
        )
    }

    CompositionLocalProvider(LocalVansycDarkSurface provides true) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = VansycColors.DeepGraphite,
            titleContentColor = VansycColors.PureWhite,
            textContentColor = VansycColors.SilverMist,
            title = {
                Text(
                    text = "Liquid Glass Lyric Snippet",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter 2–8 lines (one lyric line per row). They will animate smoothly inside the Liquid Glass lyric player during your Live Poster clip.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("Line 1\nLine 2\nLine 3") },
                        colors = vansycTextFieldColors(accent = accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("posterr_live_lyric_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned =
                            draft
                                .lines()
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .take(10)
                        onSave(cleaned)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.testTag("posterr_live_lyric_save"),
                ) {
                    Text("Apply Lyrics", color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = VansycColors.SilverMist)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterrLiveExportSheet(
    liveConfig: PosterrLiveConfig,
    accent: Color,
    softAccent: Color,
    isExporting: Boolean,
    exportProgress: Float,
    exportStatus: String,
    onDismiss: () -> Unit,
    onSaveLivePhoto: () -> Unit,
    onShareLivePhoto: () -> Unit,
    onSaveStoryClip: () -> Unit,
    onShareStoryClip: () -> Unit,
    onSaveStaticPng: () -> Unit,
) {
    CompositionLocalProvider(LocalVansycDarkSurface provides true) {
        ModalBottomSheet(
            onDismissRequest = { if (!isExporting) onDismiss() },
            containerColor = VansycColors.ObsidianBlack,
            contentColor = VansycColors.PureWhite,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VansycSectionHeader(
                    title = "EXPORT LIVE POSTER",
                    subtitle = "Save as an Android Live Photo (.jpg Motion Photo) or Story Clip (.mp4)",
                )

                // Active Live Configuration Summary
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = VansycGlassLevel.FROSTED,
                    contentPadding = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryBadge(label = liveConfig.motionPreset.label, accent = softAccent)
                        SummaryBadge(label = "${liveConfig.durationSec}s Loop", accent = softAccent)
                        SummaryBadge(
                            label = if (liveConfig.audioUri != null) "Audio: ${liveConfig.audioLabel.take(16)}" else "No Audio",
                            accent = if (liveConfig.audioUri != null) softAccent else VansycColors.SilverMist,
                        )
                        if (liveConfig.lyricConfig.enabled && liveConfig.lyricConfig.lines.isNotEmpty()) {
                            SummaryBadge(label = "Lyric Player", accent = softAccent)
                        }
                    }
                }

                if (isExporting) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = exportStatus.ifBlank { "Rendering Live Poster..." },
                                style = MaterialTheme.typography.labelMedium,
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${(exportProgress.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = softAccent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { exportProgress.coerceIn(0.03f, 1f) },
                            color = accent,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }

                // Primary: Save Live Photo (.jpg Motion Photo)
                Button(
                    enabled = !isExporting,
                    onClick = onSaveLivePhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp).testTag("posterr_export_live_photo"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Save Live Photo (.jpg)",
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Motion Photo — animates in Google Photos & Android Gallery",
                            color = VansycColors.PureWhite.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }

                // Secondary: Share Live Photo (.jpg)
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = onShareLivePhoto,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("posterr_share_live_photo"),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Share,
                        contentDescription = null,
                        tint = softAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Share Live Photo (.jpg)",
                        color = softAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Social Story Clip (.mp4) Save & Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = !isExporting,
                        onClick = onSaveStoryClip,
                        colors = ButtonDefaults.buttonColors(containerColor = VansycColors.DeepGraphite),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("posterr_export_story_mp4"),
                    ) {
                        Text(
                            text = "Save Story (.mp4)",
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = onShareStoryClip,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("posterr_share_story_mp4"),
                    ) {
                        Text(
                            text = "Share Story (.mp4)",
                            color = softAccent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                TextButton(
                    enabled = !isExporting,
                    onClick = onSaveStaticPng,
                    modifier = Modifier.fillMaxWidth().testTag("posterr_export_static_png"),
                ) {
                    Text(
                        text = "Save as Static Poster (.png) instead",
                        color = VansycColors.SilverMist,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SummaryBadge(
    label: String,
    accent: Color,
) {
    Box(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .border(0.8.dp, accent.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.PureWhite,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LiveSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    accent: Color,
    softAccent: Color,
    valueLabelWidthDp: Int = 44,
    onValueChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = VansycColors.SilverMist,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(52.dp),
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueLabel,
            color = VansycColors.SilverMist,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(valueLabelWidthDp.dp),
        )
    }
}

private fun formatMillisShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
