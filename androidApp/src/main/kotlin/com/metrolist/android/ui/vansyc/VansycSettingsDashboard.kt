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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.BuildConfig
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.SettingsPageId
import kotlin.math.roundToInt

/**
 * VANSYC 3.0 Liquid Glass Settings Command Hub.
 * Organizes Appearance, Playback, Lyrics, Posterr & Lyric Maker, Personalization, System, and About VANSYC
 * while routing cleanly into every existing [SettingsPageId] sub-screen.
 */
@Composable
fun VansycSettingsDashboard(
    storageSummary: String,
    updateSummary: String,
    bottomPadding: Dp,
    onNavigateBack: () -> Unit,
    onOpenPage: (SettingsPageId) -> Unit,
    onOpenAllAdvancedSettings: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenAppIconStudio: () -> Unit,
    onOpenPosterr: () -> Unit,
    onOpenLyricMaker: () -> Unit,
    onOpenWeeklyRecap: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenIslandSetup: () -> Unit,
    onOpenSupportedLinks: () -> Unit,
) {
    val context = LocalContext.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    var themeMode by remember { mutableStateOf(Settings.shared.themeMode) }

    VansycAmbientBackdrop(
        modifier = Modifier.fillMaxSize(),
        accent = accent,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .padding(bottom = bottomPadding + 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Command Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(42.dp)
                                .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                                .clip(CircleShape)
                                .clickable(onClick = onNavigateBack)
                                .testTag("vansyc_settings_back"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = VansycColors.PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "VANSYC 3.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                VansycLogoMark(modifier = Modifier.size(34.dp), tint = softAccent)
            }

            // 1. APPEARANCE
            SettingsCategoryCard(title = "APPEARANCE", accent = softAccent) {
                // Theme Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ThemeMode.DARK to "Obsidian",
                        ThemeMode.PURE_BLACK to "Pure Black",
                        ThemeMode.AUTO to "System",
                        ThemeMode.LIGHT to "Light Frost",
                    ).forEach { (mode, label) ->
                        val isSelected = themeMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                themeMode = mode
                                Settings.shared.themeMode = mode
                            },
                            label = { Text(label) },
                            shape = CircleShape,
                            colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                            border = vansycFilterChipBorder(selected = isSelected, softAccent = softAccent),
                        )
                    }
                }

                // Accent Signature Swatches
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VansycAccentPreset.entries.forEach { preset ->
                        val selected = studio.accentPreset == preset
                        Box(
                            modifier =
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(preset.primaryColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) VansycColors.PureWhite else Color.White.copy(alpha = 0.22f),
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
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Live Liquid Glass Intensity Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Liquid Glass Intensity", style = MaterialTheme.typography.bodySmall, color = VansycColors.SilverMist)
                    Text("${(studio.glassIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = softAccent, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = studio.glassIntensity,
                    onValueChange = { v -> VansycStudioPreferences.update(context) { it.copy(glassIntensity = v) } },
                    valueRange = 0.30f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
                )

                SettingsActionRow(
                    title = "App Icon Studio (7 Icons)",
                    subtitle = "Choose Pure White, Deep Blue, Monochrome, Minimal, Dark, Premium or Classic",
                    icon = MetrolistIcons.Outlined.Image,
                    accent = softAccent,
                    tag = "settings_row_app_icons",
                    onClick = onOpenAppIconStudio,
                )
                SettingsActionRow(
                    title = "Typography & Fonts",
                    subtitle = "Download Google Fonts or import custom .ttf/.otf typography",
                    icon = MetrolistIcons.Outlined.Edit,
                    accent = softAccent,
                    tag = "settings_row_fonts",
                    onClick = { onOpenPage(SettingsPageId.FONTS) },
                )
                SettingsActionRow(
                    title = "Player & Mini Player Style",
                    subtitle = "Artwork appearance, mini player capsule and player layout",
                    icon = MetrolistIcons.Outlined.Tune,
                    accent = softAccent,
                    tag = "settings_row_player_style",
                    onClick = { onOpenPage(SettingsPageId.PLAYER_STYLE) },
                )
            }

            // 2. CREATIVE STUDIOS (POSTERR & LYRIC MAKER)
            SettingsCategoryCard(title = "POSTERR & LYRIC MAKER", accent = softAccent) {
                SettingsActionRow(
                    title = "Posterr 3.0 Studio",
                    subtitle = "3-layer depth music posters with ML Kit subject cutout",
                    icon = MetrolistIcons.Outlined.Image,
                    accent = softAccent,
                    tag = "settings_row_posterr",
                    onClick = onOpenPosterr,
                )
                SettingsActionRow(
                    title = "Lyric Maker 3.0",
                    subtitle = "Design 9:16 Story & Wallpaper lyric cards with custom glass themes",
                    icon = MetrolistIcons.Outlined.Edit,
                    accent = softAccent,
                    tag = "settings_row_lyric_maker",
                    onClick = onOpenLyricMaker,
                )
                SettingsActionRow(
                    title = "Weekly Recap & Music Streak",
                    subtitle = "Swipeable 7-day music stories and evolving 6-level flame",
                    icon = MetrolistIcons.Outlined.SsidChart,
                    accent = softAccent,
                    tag = "settings_row_recap",
                    onClick = onOpenWeeklyRecap,
                )
                SettingsActionRow(
                    title = "Music Streak 3.0",
                    subtitle = "Inspect daily goal progress, 30-day calendar and flame evolution",
                    icon = MetrolistIcons.Filled.NewReleases,
                    accent = softAccent,
                    tag = "settings_row_streak",
                    onClick = onOpenStreak,
                )
            }

            // 3. PLAYBACK & LYRICS
            SettingsCategoryCard(title = "PLAYBACK & LYRICS", accent = softAccent) {
                SettingsActionRow(
                    title = "Vansyc Island 2.0",
                    subtitle = "Configure floating capsule themes and overlay behavior",
                    icon = MetrolistIcons.Outlined.Equalizer,
                    accent = softAccent,
                    tag = "settings_row_island",
                    onClick = onOpenIslandSetup,
                )
                SettingsActionRow(
                    title = "Lyrics Sources",
                    subtitle = "Manage synchronized lyric providers and priority",
                    icon = MetrolistIcons.Outlined.MusicNote,
                    accent = softAccent,
                    tag = "settings_row_lyrics_sources",
                    onClick = { onOpenPage(SettingsPageId.LYRICS_SOURCES) },
                )
                SettingsActionRow(
                    title = "Lyrics Translation & Romanization",
                    subtitle = "Configure automatic translation and phonetic lyrics",
                    icon = MetrolistIcons.Outlined.Translate,
                    accent = softAccent,
                    tag = "settings_row_lyrics_translation",
                    onClick = { onOpenPage(SettingsPageId.LYRICS_AI_TRANSLATION) },
                )
                SettingsActionRow(
                    title = "Android Auto",
                    subtitle = "Pinned playlists and car head-unit playback",
                    icon = MetrolistIcons.Outlined.PlayArrow,
                    accent = softAccent,
                    tag = "settings_row_android_auto",
                    onClick = { onOpenPage(SettingsPageId.ANDROID_AUTO) },
                )
            }

            // 4. PERSONALIZATION & SYSTEM
            SettingsCategoryCard(title = "PERSONALIZATION & SYSTEM", accent = softAccent) {
                SettingsActionRow(
                    title = "Vansyc Studio Quick Controls",
                    subtitle = "Visualizer styles, motion pacing, home hero & widgets",
                    icon = MetrolistIcons.Outlined.Tune,
                    accent = softAccent,
                    tag = "settings_row_studio",
                    onClick = onOpenStudio,
                )
                SettingsActionRow(
                    title = "Storage & Cache",
                    subtitle = storageSummary,
                    icon = MetrolistIcons.Outlined.Download,
                    accent = softAccent,
                    tag = "settings_row_storage",
                    onClick = { onOpenPage(SettingsPageId.STORAGE) },
                )
                SettingsActionRow(
                    title = "Backup & Restore",
                    subtitle = "Export or restore your local playlists, history and preferences",
                    icon = MetrolistIcons.Outlined.SettingsBackupRestore,
                    accent = softAccent,
                    tag = "settings_row_backup",
                    onClick = { onOpenPage(SettingsPageId.BACKUP_RESTORE) },
                )
                if (BuildConfig.UPDATER_ENABLED) {
                    SettingsActionRow(
                        title = "App Updates",
                        subtitle = updateSummary,
                        icon = MetrolistIcons.Outlined.Refresh,
                        accent = softAccent,
                        tag = "settings_row_updates",
                        onClick = { onOpenPage(SettingsPageId.UPDATES) },
                    )
                }
                SettingsActionRow(
                    title = "Supported Links",
                    subtitle = "Open YouTube Music links directly in VANSYC",
                    icon = MetrolistIcons.Outlined.Language,
                    accent = softAccent,
                    tag = "settings_row_links",
                    onClick = onOpenSupportedLinks,
                )
                SettingsActionRow(
                    title = "All Advanced Engine Settings",
                    subtitle = "Account, Content Region, Audio Engine, Privacy, Discord & Scrobbling",
                    icon = MetrolistIcons.Outlined.Settings,
                    accent = softAccent,
                    tag = "settings_row_all_advanced",
                    onClick = onOpenAllAdvancedSettings,
                )
            }

            // 5. ABOUT VANSYC
            SettingsCategoryCard(title = "ABOUT VANSYC", accent = softAccent) {
                SettingsActionRow(
                    title = "About VANSYC & Legal Attribution",
                    subtitle = "VANSYC ${BuildConfig.VERSION_NAME} • Leovan Studio • GPL-3.0 Open Source",
                    icon = MetrolistIcons.Outlined.Info,
                    accent = softAccent,
                    tag = "settings_row_about",
                    onClick = { onOpenPage(SettingsPageId.ABOUT) },
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .vansycRoleGlass(VansycGlassRole.SETTINGS_FROST, RoundedCornerShape(24.dp))
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
        content()
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = VansycColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = VansycColors.SilverMist.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}
