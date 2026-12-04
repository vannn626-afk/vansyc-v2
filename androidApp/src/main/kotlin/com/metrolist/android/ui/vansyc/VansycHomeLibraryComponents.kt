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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.data.HistoryEntry
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import java.util.Calendar

/**
 * Converts a real local [HistoryEntry] into a playable [SongItem] for Continue Listening playback.
 */
fun HistoryEntry.toPlayableSongItem(): SongItem {
    val durationSec =
        duration?.let { raw ->
            when {
                raw <= 0L -> null
                raw > 10_000L -> (raw / 1000L).toInt().coerceAtLeast(1)
                else -> raw.toInt()
            }
        }
    return SongItem(
        id = songId,
        title = title.ifBlank { "Untitled Track" },
        thumbnail = thumbnailUrl,
        artists =
            artists
                .takeIf { it.isNotBlank() }
                ?.let { listOf(ArtistTiny(id = null, name = it)) }
                .orEmpty(),
        album = album?.takeIf { it.isNotBlank() }?.let { AlbumTiny(id = null, name = it) },
        duration = durationSec,
    )
}

/**
 * VANSYC 3.2 Ultra-Clean Optical Glass Home Hero, Quick Optical Rail, and Continue Listening strip.
 * Consolidates quick creative/audio shortcuts into a clean top rail so bottom content stays unobstructed.
 */
@Composable
fun VansycUltraCleanHomeHero(
    showGreeting: Boolean,
    showQuickDock: Boolean,
    showContinueListening: Boolean,
    currentSong: SongItem?,
    isPlaying: Boolean,
    streakDays: Int,
    recentHistory: List<HistoryEntry>,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onPlayHistoryEntry: (HistoryEntry) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenAppIcons: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenLyricMaker: () -> Unit,
    onOpenPosterr: () -> Unit,
    onOpenIsland: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenRecognition: () -> Unit,
) {
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val greeting =
        remember {
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good Morning"
                in 12..16 -> "Good Afternoon"
                in 17..21 -> "Good Evening"
                else -> "Late Night Session"
            }
        }
    val accountName = Settings.shared.accountName.trim()

    CompositionLocalProvider(LocalVansycDarkSurface provides true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showGreeting) {
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    level = if (isPlaying) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FLOATING,
                    contentPadding = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(38.dp)
                                        .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                VansycLogoMark(modifier = Modifier.size(22.dp), tint = softAccent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VANSYC • LEOVAN STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = softAccent,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = if (accountName.isNotBlank()) "$greeting, $accountName" else greeting,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = VansycColors.PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .testTag("home_hero_streak_pill")
                                        .vansycSurfaceGlass(shape = CircleShape, level = VansycGlassLevel.CLEAR)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenStreak)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                VansycStreakFlame(streakDays = streakDays, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${streakDays}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VansycColors.PureWhite,
                                )
                            }

                            Box(
                                modifier =
                                    Modifier
                                        .size(38.dp)
                                        .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenStudio)
                                        .testTag("home_hero_studio_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Tune,
                                    contentDescription = "Open Vansyc Studio",
                                    tint = softAccent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    if (currentSong != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .vansycSurfaceGlass(
                                        level = VansycGlassLevel.DEEP,
                                        shape = RoundedCornerShape(18.dp),
                                    ).padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AsyncImage(
                                url = currentSong.thumbnail,
                                contentDescription = currentSong.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentSong.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VansycColors.PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = currentSong.artists.joinToString(", ") { it.name }.ifBlank { "Now Playing" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VansycColors.SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = onOpenPosterr,
                                modifier = Modifier.size(36.dp).testTag("home_hero_posterize_button"),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Image,
                                    contentDescription = "Posterize Now Playing",
                                    tint = VansycColors.SilverMist,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Box(
                                modifier =
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.24f))
                                        .border(0.9.dp, softAccent.copy(alpha = 0.55f), CircleShape)
                                        .clickable(onClick = onTogglePlayPause)
                                        .testTag("home_resume_play_pause"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = VansycColors.PureWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onSkipNext,
                                modifier = Modifier.size(36.dp).testTag("home_resume_next"),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Rounded.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = VansycColors.PureWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (showQuickDock) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VansycGlassPillButton(
                        label = "Posterr",
                        icon = MetrolistIcons.Outlined.Image,
                        highlighted = true,
                        testTagName = "home_dock_posterr",
                        onClick = onOpenPosterr,
                    )
                    VansycGlassPillButton(
                        label = "Lyric Maker",
                        icon = MetrolistIcons.Outlined.Edit,
                        testTagName = "home_dock_lyric_maker",
                        onClick = onOpenLyricMaker,
                    )
                    VansycGlassPillButton(
                        label = "Recap",
                        icon = MetrolistIcons.Outlined.SsidChart,
                        testTagName = "home_dock_recap",
                        onClick = onOpenRecap,
                    )
                    VansycGlassPillButton(
                        label = "Recognize",
                        icon = MetrolistIcons.Outlined.AudioCapture,
                        testTagName = "home_dock_recognize",
                        onClick = onOpenRecognition,
                    )
                    VansycGlassPillButton(
                        label = "Island",
                        icon = MetrolistIcons.Outlined.Equalizer,
                        testTagName = "home_dock_island",
                        onClick = onOpenIsland,
                    )
                    VansycGlassPillButton(
                        label = "Studio",
                        icon = MetrolistIcons.Outlined.Tune,
                        testTagName = "home_dock_studio",
                        onClick = onOpenStudio,
                    )
                    VansycGlassPillButton(
                        label = "Streak",
                        icon = MetrolistIcons.Filled.NewReleases,
                        testTagName = "home_dock_streak",
                        onClick = onOpenStreak,
                    )
                    VansycGlassPillButton(
                        label = "Journal",
                        icon = MetrolistIcons.Outlined.Edit,
                        testTagName = "home_dock_journal",
                        onClick = onOpenJournal,
                    )
                    VansycGlassPillButton(
                        label = "Visualizer",
                        icon = MetrolistIcons.Filled.SsidChart,
                        testTagName = "home_dock_visualizer",
                        onClick = onOpenVisualizer,
                    )
                    VansycGlassPillButton(
                        label = "App Icons",
                        icon = MetrolistIcons.Outlined.LibraryMusic,
                        testTagName = "home_dock_icons",
                        onClick = onOpenAppIcons,
                    )
                }
            }

            if (showContinueListening && recentHistory.isNotEmpty()) {
                VansycContinueListeningStrip(
                    entries = recentHistory,
                    currentSongId = currentSong?.id,
                    isPlaying = isPlaying,
                    accent = accent,
                    softAccent = softAccent,
                    onPlayEntry = onPlayHistoryEntry,
                )
            }
        }
    }
}

@Composable
private fun VansycContinueListeningStrip(
    entries: List<HistoryEntry>,
    currentSongId: String?,
    isPlaying: Boolean,
    accent: Color,
    softAccent: Color,
    onPlayEntry: (HistoryEntry) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CONTINUE LISTENING",
                style = MaterialTheme.typography.labelSmall,
                color = softAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = "${entries.size} recent",
                style = MaterialTheme.typography.labelSmall,
                color = VansycColors.MutedSilver,
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("home_continue_listening_row"),
        ) {
            items(entries, key = { it.songId }) { entry ->
                val isCurrent = entry.songId == currentSongId
                Column(
                    modifier =
                        Modifier
                            .width(136.dp)
                            .vansycSurfaceGlass(
                                level = if (isCurrent) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FROSTED,
                                shape = RoundedCornerShape(18.dp),
                            ).clip(RoundedCornerShape(18.dp))
                            .clickable { onPlayEntry(entry) }
                            .padding(8.dp)
                            .testTag("home_continue_card_${entry.songId}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(VansycColors.DeepGraphite),
                    ) {
                        if (!entry.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                url = entry.thumbnailUrl,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = softAccent,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }

                        // Play badge overlay
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) {
                                            accent.copy(alpha = 0.92f)
                                        } else {
                                            VansycColors.ObsidianBlack.copy(alpha = 0.72f)
                                        },
                                    ).border(
                                        0.8.dp,
                                        if (isCurrent) VansycColors.PureWhite.copy(alpha = 0.6f) else VansycColors.PureWhite.copy(alpha = 0.25f),
                                        CircleShape,
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector =
                                    if (isCurrent && isPlaying) {
                                        MetrolistIcons.Outlined.Equalizer
                                    } else {
                                        MetrolistIcons.Rounded.PlayArrow
                                    },
                                contentDescription = "Play ${entry.title}",
                                tint = VansycColors.PureWhite,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = entry.title.ifBlank { "Untitled Track" },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCurrent) softAccent else VansycColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.artists.ifBlank { "Unknown Artist" },
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * VANSYC 3.2 Ultra-Clean Optical Glass Library Command Header.
 * Surfaces real collection stats and 4 one-tap smart shortcuts (Liked, Top Played, Offline, Import).
 */
@Composable
fun VansycLibraryCommandHeader(
    totalTracks: Int,
    likedCount: Int,
    playlistCount: Int,
    offlineCount: Int,
    onOpenLiked: () -> Unit,
    onOpenTopPlayed: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor

    CompositionLocalProvider(LocalVansycDarkSurface provides true) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("vansyc_library_command_header"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact Optical Stats Summary Strip
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(
                            level = VansycGlassLevel.FROSTED,
                            shape = RoundedCornerShape(20.dp),
                        ).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LibraryStatBadge(value = totalTracks.toString(), label = "Tracks", accent = VansycColors.PureWhite)
                LibraryStatDivider()
                LibraryStatBadge(value = likedCount.toString(), label = "Liked", accent = softAccent)
                LibraryStatDivider()
                LibraryStatBadge(value = playlistCount.toString(), label = "Playlists", accent = VansycColors.PureWhite)
                LibraryStatDivider()
                LibraryStatBadge(value = offlineCount.toString(), label = "Offline", accent = softAccent)
            }

            // 4 Balanced One-Tap Smart Shortcut Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryShortcutTile(
                    label = "Liked",
                    icon = MetrolistIcons.Filled.Favorite,
                    highlighted = true,
                    accent = accent,
                    softAccent = softAccent,
                    testTagName = "library_shortcut_liked",
                    onClick = onOpenLiked,
                    modifier = Modifier.weight(1f),
                )
                LibraryShortcutTile(
                    label = "Top Played",
                    icon = MetrolistIcons.Outlined.MusicHistory,
                    highlighted = false,
                    accent = accent,
                    softAccent = softAccent,
                    testTagName = "library_shortcut_top",
                    onClick = onOpenTopPlayed,
                    modifier = Modifier.weight(1f),
                )
                LibraryShortcutTile(
                    label = "Offline",
                    icon = MetrolistIcons.Outlined.OfflinePin,
                    highlighted = false,
                    accent = accent,
                    softAccent = softAccent,
                    testTagName = "library_shortcut_offline",
                    onClick = onOpenOffline,
                    modifier = Modifier.weight(1f),
                )
                LibraryShortcutTile(
                    label = "Import",
                    icon = MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
                    highlighted = false,
                    accent = accent,
                    softAccent = softAccent,
                    testTagName = "library_shortcut_import",
                    onClick = onOpenImport,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LibraryStatBadge(
    value: String,
    label: String,
    accent: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.MutedSilver,
        )
    }
}

@Composable
private fun LibraryStatDivider() {
    Box(
        modifier =
            Modifier
                .width(1.dp)
                .height(22.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            VansycColors.PureWhite.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                    ),
                ),
    )
}

@Composable
private fun LibraryShortcutTile(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    accent: Color,
    softAccent: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .defaultMinSize(minHeight = 60.dp)
                .vansycSurfaceGlass(
                    level = if (highlighted) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.CLEAR,
                    shape = RoundedCornerShape(16.dp),
                ).clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 10.dp)
                .testTag(testTagName),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) softAccent else VansycColors.PureWhite.copy(alpha = 0.90f),
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) VansycColors.PureWhite else VansycColors.SilverMist,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
