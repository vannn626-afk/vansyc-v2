/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.settings.MiniPlayerType
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.roundToInt

/**
 * VANSYC Studio: Unified customization center where every control directly drives
 * real app appearance, Liquid Glass depth, accent, navigation, player, lyrics, visualizer,
 * widgets, and Vansyc Island behavior.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycStudioSheet(
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onOpenIslandSetup: () -> Unit,
    onOpenPosterr: () -> Unit,
) {
    val context = LocalContext.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor

    var themeMode by remember { mutableStateOf(Settings.shared.themeMode) }
    var dynamicTheme by remember { mutableStateOf(Settings.shared.dynamicTheme) }
    var floatingNavBar by remember { mutableStateOf(Settings.shared.floatingNavBar) }
    var floatingTopBar by remember { mutableStateOf(Settings.shared.floatingTopBar) }
    var slimNavBar by remember { mutableStateOf(Settings.shared.slimNavBar) }
    var miniPlayerType by remember { mutableStateOf(Settings.shared.miniPlayerType) }
    var lyricsTranslations by remember { mutableStateOf(Settings.shared.lyricsShowTranslations) }
    var lyricsRomanization by remember { mutableStateOf(Settings.shared.lyricsRomanizationEnabled) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Studio Header + Live Glass Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "VANSYC STUDIO",
                        style = MaterialTheme.typography.labelMedium,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    Text(
                        text = "Liquid Glass & Experience",
                        style = MaterialTheme.typography.titleLarge,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(
                    imageVector = MetrolistIcons.Outlined.Tune,
                    contentDescription = "Vansyc Studio",
                    tint = softAccent,
                    modifier = Modifier.size(26.dp),
                )
            }

            // Live Glass + Visualizer Preview Card
            VansycGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = true,
                elevated = true,
                contentPadding = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Live Surface Preview",
                            style = MaterialTheme.typography.titleSmall,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${studio.accentPreset.displayName} • Glass ${(studio.glassIntensity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = VansycColors.SilverMist,
                        )
                    }
                    Text(
                        text = studio.visualizerStyle.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(12.dp))
                VansycAudioVisualizer(
                    isPlaying = isPlaying,
                    style = studio.visualizerStyle,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                )
            }

            // 1. Theme & Accent Section
            VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                VansycSectionHeader(title = "Theme & Accent", subtitle = "Obsidian dark-first palette with bright blue accents")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ThemeMode.DARK to "Obsidian Dark",
                        ThemeMode.PURE_BLACK to "Pure Black",
                        ThemeMode.AUTO to "System",
                        ThemeMode.LIGHT to "Light",
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = {
                                themeMode = mode
                                Settings.shared.themeMode = mode
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("studio_theme_${mode.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Accent Signature",
                    style = MaterialTheme.typography.labelMedium,
                    color = VansycColors.SilverMist,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VansycAccentPreset.entries.forEach { preset ->
                        val selected = studio.accentPreset == preset
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .testTag("studio_accent_${preset.name.lowercase()}")
                                    .clip(CircleShape)
                                    .background(preset.primaryColor)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) VansycColors.PureWhite else VansycColors.PureWhite.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    ).clickable {
                                        VansycStudioPreferences.update(context) { it.copy(accentPreset = preset) }
                                        Settings.shared.selectedThemeColor = preset.primaryHex
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = MetrolistIcons.Filled.Check,
                                    contentDescription = preset.displayName,
                                    tint = VansycColors.ObsidianBlack,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                StudioToggleRow(
                    title = "Artwork Dynamic Tinting",
                    subtitle = "Blend player palette with current album art",
                    checked = dynamicTheme,
                    testTagName = "studio_toggle_dynamic_theme",
                    onCheckedChange = { checked ->
                        dynamicTheme = checked
                        Settings.shared.dynamicTheme = checked
                    },
                )
            }

            // 2. Liquid Glass & Motion Section
            VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                VansycSectionHeader(title = "Liquid Glass & Motion", subtitle = "Control translucency, specular edges, and frame pacing")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Glass Intensity", style = MaterialTheme.typography.bodyMedium, color = VansycColors.PureWhite)
                    Text("${(studio.glassIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = softAccent)
                }
                Slider(
                    value = studio.glassIntensity,
                    onValueChange = { value ->
                        VansycStudioPreferences.update(context) { it.copy(glassIntensity = value) }
                    },
                    valueRange = 0.30f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
                    modifier = Modifier.fillMaxWidth().testTag("studio_glass_slider"),
                )
                StudioToggleRow(
                    title = "Performance / Reduced Motion",
                    subtitle = "Use lightweight glass & calm animations for older devices",
                    checked = studio.reducedMotionOverride,
                    testTagName = "studio_toggle_reduced_motion",
                    onCheckedChange = { checked ->
                        VansycStudioPreferences.update(context) { it.copy(reducedMotionOverride = checked) }
                    },
                )
            }

            // 3. Player, Visualizer & Lyrics Section
            VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                VansycSectionHeader(title = "Player, Visualizer & Lyrics")
                Spacer(Modifier.height(10.dp))
                Text("Visualizer Style", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VansycVisualizerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = studio.visualizerStyle == style,
                            onClick = {
                                VansycStudioPreferences.update(context) { it.copy(visualizerStyle = style) }
                            },
                            label = { Text(style.displayName) },
                            modifier = Modifier.testTag("studio_visualizer_${style.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Mini Player Style", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        MiniPlayerType.MODERN to "Modern Glass",
                        MiniPlayerType.EXPRESSIVE to "Expressive",
                        MiniPlayerType.VINTAGE to "Classic",
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = miniPlayerType == type,
                            onClick = {
                                miniPlayerType = type
                                Settings.shared.miniPlayerType = type
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("studio_miniplayer_${type.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                StudioToggleRow(
                    title = "Lyrics Translation",
                    subtitle = "Display translated lyrics when available",
                    checked = lyricsTranslations,
                    testTagName = "studio_toggle_lyrics_translation",
                    onCheckedChange = { checked ->
                        lyricsTranslations = checked
                        Settings.shared.lyricsShowTranslations = checked
                    },
                )
                StudioToggleRow(
                    title = "Lyrics Romanization",
                    subtitle = "Display phonetic romanization for supported tracks",
                    checked = lyricsRomanization,
                    testTagName = "studio_toggle_lyrics_romanization",
                    onCheckedChange = { checked ->
                        lyricsRomanization = checked
                        Settings.shared.lyricsRomanizationEnabled = checked
                    },
                )
            }

            // 4. Navigation, Home & Widgets Section
            VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                VansycSectionHeader(title = "Navigation, Home & Widgets")
                Spacer(Modifier.height(6.dp))
                StudioToggleRow(
                    title = "Floating Navigation Bar",
                    subtitle = "Modern floating glass bottom bar",
                    checked = floatingNavBar,
                    testTagName = "studio_toggle_floating_nav",
                    onCheckedChange = { checked ->
                        floatingNavBar = checked
                        Settings.shared.floatingNavBar = checked
                    },
                )
                StudioToggleRow(
                    title = "Floating Top Bar",
                    subtitle = "Glass header pill with circular actions",
                    checked = floatingTopBar,
                    testTagName = "studio_toggle_floating_top_bar",
                    onCheckedChange = { checked ->
                        floatingTopBar = checked
                        Settings.shared.floatingTopBar = checked
                    },
                )
                StudioToggleRow(
                    title = "Compact Navigation Bar",
                    subtitle = "Minimal slim spacing for larger content area",
                    checked = slimNavBar,
                    testTagName = "studio_toggle_slim_nav",
                    onCheckedChange = { checked ->
                        slimNavBar = checked
                        Settings.shared.slimNavBar = checked
                    },
                )
                StudioToggleRow(
                    title = "Personalized Home Greeting",
                    subtitle = "Show Vansyc greeting and now-playing resume card",
                    checked = studio.showHomeGreeting,
                    testTagName = "studio_toggle_home_greeting",
                    onCheckedChange = { checked ->
                        VansycStudioPreferences.update(context) { it.copy(showHomeGreeting = checked) }
                    },
                )
                StudioToggleRow(
                    title = "Home Studio Quick Strip",
                    subtitle = "Quick pills for Vansyc Island, Posterr & Visualizer",
                    checked = studio.showHomeQuickDock,
                    testTagName = "studio_toggle_home_quick_dock",
                    onCheckedChange = { checked ->
                        VansycStudioPreferences.update(context) { it.copy(showHomeQuickDock = checked) }
                    },
                )
                StudioToggleRow(
                    title = "Vansyc Dark Glass Widgets",
                    subtitle = "Apply Obsidian & Electric Blue styling to home widgets",
                    checked = studio.widgetDarkGlass,
                    testTagName = "studio_toggle_widget_glass",
                    onCheckedChange = { checked ->
                        VansycStudioPreferences.update(context) { it.copy(widgetDarkGlass = checked) }
                    },
                )
            }

            // 5. Direct Studio Tool Launchers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenIslandSetup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("studio_open_island"),
                ) {
                    Text("Vansyc Island", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenPosterr()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("studio_open_posterr"),
                ) {
                    Text("Posterr Studio", color = softAccent, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedButton(
                onClick = { VansycStudioPreferences.reset(context) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("studio_reset_defaults"),
            ) {
                Text("Reset Vansyc Studio Defaults", color = VansycColors.SilverMist)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycVisualizerSheet(
    songTitle: String,
    songArtist: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val studio = rememberVansycStudioConfig()
    val softAccent = studio.accentPreset.softColor

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            VansycSectionHeader(
                title = "VANSYC VISUALIZER",
                subtitle = if (songTitle.isNotBlank()) "$songTitle — $songArtist" else "Play any track to drive real-time spectrum",
            )

            VansycGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = isPlaying,
                elevated = true,
                contentPadding = 18.dp,
            ) {
                VansycAudioVisualizer(
                    isPlaying = isPlaying,
                    style = studio.visualizerStyle,
                    barCount = 28,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VansycVisualizerStyle.entries.forEach { style ->
                    FilterChip(
                        selected = studio.visualizerStyle == style,
                        onClick = { VansycStudioPreferences.update(context) { it.copy(visualizerStyle = style) } },
                        label = { Text(style.displayName) },
                        modifier = Modifier.testTag("visualizer_sheet_style_${style.name.lowercase()}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VansycGlassPillButton(
                    label = "Prev",
                    icon = MetrolistIcons.Rounded.SkipPrevious,
                    onClick = onSkipPrevious,
                    testTagName = "visualizer_prev_button",
                )
                VansycGlassPillButton(
                    label = if (isPlaying) "Pause" else "Play",
                    icon = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    highlighted = true,
                    onClick = onTogglePlayPause,
                    testTagName = "visualizer_play_pause_button",
                )
                VansycGlassPillButton(
                    label = "Next",
                    icon = MetrolistIcons.Rounded.SkipNext,
                    onClick = onSkipNext,
                    testTagName = "visualizer_next_button",
                )
            }

            Text(
                text = "Real-time audio spectrum powered by AudioSpectrumMeter • Automatically pauses when idle",
                style = MaterialTheme.typography.bodySmall,
                color = softAccent.copy(alpha = 0.78f),
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTagName: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = VansycColors.PureWhite,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
        )
    }
}
