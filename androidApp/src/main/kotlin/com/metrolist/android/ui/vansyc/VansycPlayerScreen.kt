/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

private data class VansycLyricLine(
    val timeMs: Long?,
    val text: String,
    val translation: String?,
)

private val LRC_TIMESTAMP_REGEX = Regex("""^\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)$""")

private fun parseSyncedLyricLines(
    rawEditable: String,
    translations: List<String?>,
): List<VansycLyricLine> {
    if (rawEditable.isBlank()) return emptyList()
    val rawLines = rawEditable.lines().filter { it.isNotBlank() }
    return rawLines.mapIndexedNotNull { idx, raw ->
        val trimmed = raw.trim()
        val match = LRC_TIMESTAMP_REGEX.matchEntire(trimmed)
        if (match != null) {
            val mins = match.groupValues[1].toLongOrNull() ?: 0L
            val secs = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val fracMs =
                when (fracStr.length) {
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    3 -> fracStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
            val lyricText = match.groupValues[4].trim()
            if (lyricText.isBlank()) {
                null
            } else {
                VansycLyricLine(
                    timeMs = mins * 60_000L + secs * 1000L + fracMs,
                    text = lyricText,
                    translation = translations.getOrNull(idx)?.takeIf { it.isNotBlank() },
                )
            }
        } else {
            VansycLyricLine(
                timeMs = null,
                text = trimmed,
                translation = translations.getOrNull(idx)?.takeIf { it.isNotBlank() },
            )
        }
    }
}

private fun formatPlayerTime(ms: Long): String {
    val safeSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return "%d:%02d".format(mins, secs)
}

/**
 * VANSYC 3.0 Fullscreen Liquid Glass Music Player with integrated Cinematic Synchronized Lyrics,
 * interactive Queue drawer, Audio Speed & Sleep Timer sheet, Posterr shortcut, and Lyric Maker launcher.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycPlayerScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    onLyricsVisibleChange: (Boolean) -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onOpenPosterrForSong: (String) -> Unit,
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor

    val uiState by viewModel.uiState.collectAsState()
    val connSong = playerConnection?.currentSong?.collectAsState()?.value
    val activeSong: SongItem? = connSong ?: uiState.currentSong
    val isPlaying = playerConnection?.isPlaying?.collectAsState()?.value == true
    val positionMs = playerConnection?.currentPosition?.collectAsState()?.value ?: 0L
    val durationMs = (playerConnection?.duration?.collectAsState()?.value ?: 0L).coerceAtLeast(1L)
    val shuffleEnabled = playerConnection?.shuffleModeEnabled?.collectAsState()?.value == true
    val repeatMode = playerConnection?.repeatMode?.collectAsState()?.value ?: Player.REPEAT_MODE_OFF
    val queueSongs = playerConnection?.queueSongs?.collectAsState()?.value.orEmpty()
    val currentQueueIndex = playerConnection?.currentMediaItemIndex?.collectAsState()?.value ?: -1

    // Observe likes reactively so heart button updates immediately
    val likedSongs by SongLikeState.likedSongsFlow.collectAsState()
    val isLiked =
        remember(activeSong?.id, likedSongs) {
            activeSong?.id?.let { SongLikeState.isLiked(it) } == true
        }

    var showLyricsMode by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showLyricMaker by remember { mutableStateOf(false) }
    var showVisualizerSheet by remember { mutableStateOf(false) }

    var lyricsFontSizeSp by remember { mutableFloatStateOf(22f) }
    var lyricsAirySpacing by remember { mutableStateOf(true) }
    var showTranslations by remember { mutableStateOf(Settings.shared.lyricsShowTranslations) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showLyricsMode) {
        onLyricsVisibleChange(showLyricsMode)
    }

    BackHandler(enabled = showLyricsMode) {
        showLyricsMode = false
    }

    val parsedLyrics by remember(uiState.rawLyrics, uiState.lyrics) {
        derivedStateOf {
            val editable = LyricsUtils.lyricsForEditing(uiState.rawLyrics, uiState.lyrics)
            val translations = uiState.lyrics.map { it.translatedText }
            parseSyncedLyricLines(editable, translations)
        }
    }

    val syncedPositionMs = positionMs + uiState.lyricsOffsetMs
    val activeLyricIndex by remember(parsedLyrics, syncedPositionMs) {
        derivedStateOf {
            if (parsedLyrics.none { it.timeMs != null }) {
                -1
            } else {
                var active = -1
                parsedLyrics.forEachIndexed { idx, line ->
                    val t = line.timeMs
                    if (t != null && syncedPositionMs >= t) {
                        active = idx
                    }
                }
                active
            }
        }
    }

    val artworkUrl = activeSong?.thumbnail
    val artistDisplay =
        activeSong?.artists
            ?.joinToString(", ") { it.name }
            ?.ifBlank { "Unknown Artist" }
            ?: "VANSYC"

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(VansycColors.ObsidianBlack)
                .testTag("vansyc_player_root"),
    ) {
        // 1. Dynamic artwork blurred ambient backdrop
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                url = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(radius = 72.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            },
                        ),
            )
        }

        // Deep Obsidian + Ambient Accent Scrim
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    VansycColors.ObsidianBlack.copy(alpha = 0.62f),
                                    VansycColors.ObsidianBlack.copy(alpha = 0.80f),
                                    VansycColors.ObsidianBlack.copy(alpha = 0.96f),
                                ),
                        ),
                    ),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                            radius = 900f,
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 580.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 2. Floating Crystal Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                            .clip(CircleShape)
                            .clickable(onClick = onClose)
                            .testTag("vansyc_player_collapse"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = VansycColors.PureWhite,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .clickable(enabled = activeSong?.album?.id != null) {
                                activeSong?.album?.id?.let(onNavigateToAlbum)
                            },
                ) {
                    Text(
                        text = if (showLyricsMode) "SYNCHRONIZED LYRICS" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    Text(
                        text = activeSong?.album?.name?.takeIf { it.isNotBlank() } ?: "VANSYC 3.0 Audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = VansycColors.SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .vansycRoleGlass(
                                if (showAudioSheet) VansycGlassRole.ISLAND else VansycGlassRole.CRYSTAL_CONTROL,
                                CircleShape,
                            ).clip(CircleShape)
                            .clickable { showAudioSheet = true }
                            .testTag("vansyc_player_audio_options"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Tune,
                        contentDescription = "Audio & Sleep options",
                        tint = VansycColors.PureWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3. Main Content Area (Player View <-> Cinematic Synced Lyrics View)
            AnimatedContent(
                targetState = showLyricsMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "vansycPlayerBodyMode",
            ) { lyricsOpen ->
                if (!lyricsOpen) {
                    VansycPlayerArtworkDeck(
                        activeSong = activeSong,
                        artistDisplay = artistDisplay,
                        artworkUrl = artworkUrl,
                        isPlaying = isPlaying,
                        isLiked = isLiked,
                        accent = accent,
                        softAccent = softAccent,
                        onToggleLike = { activeSong?.let { SongLikeState.toggleLike(it) } },
                        onOpenArtist = {
                            activeSong?.artists?.firstOrNull()?.id?.let(onNavigateToArtist)
                        },
                        onOpenVisualizer = { showVisualizerSheet = true },
                    )
                } else {
                    VansycCinematicLyricsView(
                        activeSong = activeSong,
                        artistDisplay = artistDisplay,
                        artworkUrl = artworkUrl,
                        lines = parsedLyrics,
                        activeIndex = activeLyricIndex,
                        fontSizeSp = lyricsFontSizeSp,
                        airySpacing = lyricsAirySpacing,
                        showTranslations = showTranslations,
                        accent = accent,
                        softAccent = softAccent,
                        onSeekTo = { ms -> playerConnection?.seekTo(ms) },
                        onFontSizeChange = { lyricsFontSizeSp = it.coerceIn(16f, 32f) },
                        onToggleAiry = { lyricsAirySpacing = !lyricsAirySpacing },
                        onToggleTranslations = {
                            showTranslations = !showTranslations
                            Settings.shared.lyricsShowTranslations = showTranslations
                        },
                        onOpenLyricMaker = { showLyricMaker = true },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4. Stock M3 Seek Bar + Crisp Timestamps
            val displayedPosition = if (isScrubbing) scrubPositionMs.toLong() else positionMs.coerceIn(0L, durationMs)
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = displayedPosition.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { value ->
                        isScrubbing = true
                        scrubPositionMs = value
                    },
                    onValueChangeFinished = {
                        playerConnection?.seekTo(scrubPositionMs.toLong())
                        isScrubbing = false
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    colors =
                        SliderDefaults.colors(
                            thumbColor = VansycColors.PureWhite,
                            activeTrackColor = accent,
                            inactiveTrackColor = VansycColors.PureWhite.copy(alpha = 0.22f),
                        ),
                    modifier = Modifier.fillMaxWidth().testTag("vansyc_player_seek_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatPlayerTime(displayedPosition),
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                    )
                    Text(
                        text = formatPlayerTime(durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 5. Primary Liquid Glass Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { playerConnection?.toggleShuffle() },
                    modifier = Modifier.size(48.dp).testTag("vansyc_player_shuffle"),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) softAccent else VansycColors.SilverMist.copy(alpha = 0.72f),
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .size(54.dp)
                            .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                            .clip(CircleShape)
                            .clickable { playerConnection?.skipToPrevious() }
                            .testTag("vansyc_player_previous"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = VansycColors.PureWhite,
                        modifier = Modifier.size(28.dp),
                    )
                }

                // Luminous Play / Pause Orb
                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed) 0.91f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "vansycPlayOrbScale",
                )
                Box(
                    modifier =
                        Modifier
                            .size(74.dp)
                            .scale(playScale)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(softAccent, accent),
                                ),
                            ).border(1.4.dp, VansycColors.PureWhite.copy(alpha = 0.45f), CircleShape)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                                onClick = { playerConnection?.togglePlayPause() },
                            ).testTag("vansyc_player_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = VansycColors.PureWhite,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .size(54.dp)
                            .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                            .clip(CircleShape)
                            .clickable { playerConnection?.skipToNext() }
                            .testTag("vansyc_player_next"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = VansycColors.PureWhite,
                        modifier = Modifier.size(28.dp),
                    )
                }

                IconButton(
                    onClick = { playerConnection?.cycleRepeatMode() },
                    modifier = Modifier.size(48.dp).testTag("vansyc_player_repeat"),
                ) {
                    Icon(
                        imageVector =
                            if (repeatMode == Player.REPEAT_MODE_ONE) {
                                MetrolistIcons.Rounded.RepeatOne
                            } else {
                                MetrolistIcons.Rounded.Repeat
                            },
                        contentDescription = "Repeat mode",
                        tint =
                            if (repeatMode != Player.REPEAT_MODE_OFF) {
                                softAccent
                            } else {
                                VansycColors.SilverMist.copy(alpha = 0.72f)
                            },
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 6. Floating Liquid Glass Utility Dock (Lyrics, Queue, Lyric Maker, Posterr)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycRoleGlass(VansycGlassRole.DOCK, RoundedCornerShape(26.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerGlassDockAction(
                    label = "Lyrics",
                    icon = MetrolistIcons.Outlined.Translate,
                    active = showLyricsMode,
                    accent = softAccent,
                    tag = "vansyc_player_toggle_lyrics",
                    onClick = { showLyricsMode = !showLyricsMode },
                )
                PlayerGlassDockAction(
                    label = "Queue",
                    icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                    active = showQueueSheet,
                    accent = softAccent,
                    tag = "vansyc_player_open_queue",
                    onClick = { showQueueSheet = true },
                )
                PlayerGlassDockAction(
                    label = "Lyric Card",
                    icon = MetrolistIcons.Outlined.Edit,
                    active = false,
                    accent = softAccent,
                    tag = "vansyc_player_open_lyric_maker",
                    onClick = { showLyricMaker = true },
                )
                PlayerGlassDockAction(
                    label = "Posterr",
                    icon = MetrolistIcons.Outlined.Image,
                    active = false,
                    accent = softAccent,
                    tag = "vansyc_player_open_posterr",
                    onClick = {
                        val id = activeSong?.id
                        if (id != null) {
                            onOpenPosterrForSong(id)
                        } else {
                            Toast.makeText(context, "Play a track to create a Posterr", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        }
    }

    // Queue Modal Sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = VansycColors.ObsidianBlack,
            contentColor = VansycColors.PureWhite,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VansycSectionHeader(
                    title = "UP NEXT QUEUE",
                    subtitle = "${queueSongs.size} tracks in current session",
                )
                if (queueSongs.isEmpty()) {
                    Text(
                        text = "Queue is currently empty.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VansycColors.SilverMist,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        itemsIndexed(queueSongs, key = { index, item -> "${item.id}_$index" }) { index, item ->
                            val isCurrent = index == currentQueueIndex
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .vansycSurfaceGlass(
                                            level = if (isCurrent) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.SUBTLE,
                                            shape = RoundedCornerShape(16.dp),
                                        ).clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            playerConnection?.skipToQueueItem(index)
                                            showQueueSheet = false
                                        }.padding(10.dp)
                                        .testTag("vansyc_queue_item_$index"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    url = item.thumbnail,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isCurrent) softAccent else VansycColors.PureWhite,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VansycColors.SilverMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = MetrolistIcons.Outlined.Equalizer,
                                        contentDescription = "Playing now",
                                        tint = softAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Audio Speed & Sleep Timer Sheet
    if (showAudioSheet) {
        var selectedSpeed by remember { mutableFloatStateOf(Settings.shared.playbackSpeed) }
        var activeSleepMins by remember { mutableIntStateOf(0) }
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            containerColor = VansycColors.ObsidianBlack,
            contentColor = VansycColors.PureWhite,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                VansycSectionHeader(
                    title = "AUDIO & SLEEP CONTROLS",
                    subtitle = "Precision playback tempo and fade-out sleep timer",
                )
                Text("Playback Speed", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f).forEach { speed ->
                        FilterChip(
                            selected = abs(selectedSpeed - speed) < 0.03f,
                            onClick = {
                                selectedSpeed = speed
                                playerConnection?.setPlaybackSpeed(speed)
                            },
                            label = { Text("${speed}x") },
                        )
                    }
                }
                Text("Sleep Timer (Fade-Out)", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                        FilterChip(
                            selected = activeSleepMins == mins,
                            onClick = {
                                activeSleepMins = mins
                                if (mins == 0) {
                                    playerConnection?.cancelSleepTimer()
                                    Toast.makeText(context, "Sleep timer off", Toast.LENGTH_SHORT).show()
                                } else {
                                    playerConnection?.startSleepTimer(mins * 60_000L, fadeOut = true, finishCurrentSong = false)
                                    Toast.makeText(context, "Sleep timer set for $label", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Lyric Maker Dialog pre-loaded with current song + real lyrics
    if (showLyricMaker) {
        VansycLyricMakerDialog(
            initialTitle = activeSong?.title.orEmpty(),
            initialArtist = artistDisplay,
            initialArtworkUrl = artworkUrl,
            initialLyricLines = parsedLyrics.map { it.text },
            onDismiss = { showLyricMaker = false },
        )
    }

    // Visualizer Sheet
    if (showVisualizerSheet) {
        VansycVisualizerSheet(
            songTitle = activeSong?.title.orEmpty(),
            songArtist = artistDisplay,
            isPlaying = isPlaying,
            onTogglePlayPause = { playerConnection?.togglePlayPause() },
            onSkipPrevious = { playerConnection?.skipToPrevious() },
            onSkipNext = { playerConnection?.skipToNext() },
            onDismiss = { showVisualizerSheet = false },
        )
    }
}

@Composable
private fun VansycPlayerArtworkDeck(
    activeSong: SongItem?,
    artistDisplay: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    isLiked: Boolean,
    accent: Color,
    softAccent: Color,
    onToggleLike: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenVisualizer: () -> Unit,
) {
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "vansycArtworkBreath",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(4.dp))

        // Elevated Liquid Glass Artwork Frame
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
                    .scale(artScale)
                    .vansycRoleGlass(VansycGlassRole.ARTWORK_PANEL, RoundedCornerShape(30.dp))
                    .padding(6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(VansycColors.DeepGraphite)
                    .testTag("vansyc_player_artwork"),
            contentAlignment = Alignment.Center,
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = activeSong?.title ?: "Album Artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                VansycLogoMark(modifier = Modifier.size(84.dp), tint = softAccent)
            }

            // Subtle corner visualizer launcher pill
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, CircleShape)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenVisualizer)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("vansyc_player_visualizer_pill"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Equalizer,
                        contentDescription = "Visualizer",
                        tint = softAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Spectrum",
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Song Metadata + Favorite Button
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = activeSong?.title ?: "Nothing Playing",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VansycColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = artistDisplay,
                    style = MaterialTheme.typography.bodyLarge,
                    color = VansycColors.SilverMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenArtist),
                )
            }

            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .vansycRoleGlass(
                            if (isLiked) VansycGlassRole.ISLAND else VansycGlassRole.CRYSTAL_CONTROL,
                            CircleShape,
                        ).clip(CircleShape)
                        .clickable(onClick = onToggleLike)
                        .testTag("vansyc_player_like_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Remove from favorites" else "Add to favorites",
                    tint = if (isLiked) accent else VansycColors.PureWhite,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun VansycCinematicLyricsView(
    activeSong: SongItem?,
    artistDisplay: String,
    artworkUrl: String?,
    lines: List<VansycLyricLine>,
    activeIndex: Int,
    fontSizeSp: Float,
    airySpacing: Boolean,
    showTranslations: Boolean,
    accent: Color,
    softAccent: Color,
    onSeekTo: (Long) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleAiry: () -> Unit,
    onToggleTranslations: () -> Unit,
    onOpenLyricMaker: () -> Unit,
) {
    val listState = rememberLazyListState()
    var autoScrollEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(activeIndex, autoScrollEnabled) {
        if (autoScrollEnabled && activeIndex >= 0 && activeIndex < lines.size) {
            runCatching {
                listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Compact Track Context Pill + Typography Controls
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .vansycRoleGlass(VansycGlassRole.SETTINGS_FROST, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                url = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeSong?.title ?: "No Track",
                    style = MaterialTheme.typography.labelLarge,
                    color = VansycColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artistDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    color = VansycColors.SilverMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "A-",
                style = MaterialTheme.typography.labelMedium,
                color = VansycColors.PureWhite,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable { onFontSizeChange(fontSizeSp - 2f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
            )
            Text(
                text = "A+",
                style = MaterialTheme.typography.labelMedium,
                color = softAccent,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable { onFontSizeChange(fontSizeSp + 2f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        // Quick Lyric Option Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = autoScrollEnabled,
                onClick = { autoScrollEnabled = !autoScrollEnabled },
                label = { Text(if (autoScrollEnabled) "Auto-Scroll On" else "Manual Scroll") },
            )
            FilterChip(
                selected = airySpacing,
                onClick = onToggleAiry,
                label = { Text(if (airySpacing) "Airy Spacing" else "Compact") },
            )
            FilterChip(
                selected = showTranslations,
                onClick = onToggleTranslations,
                label = { Text("Translations") },
            )
            FilterChip(
                selected = false,
                onClick = onOpenLyricMaker,
                label = { Text("Design Lyric Card") },
            )
        }

        // Lyrics Body or Honest Empty State
        if (lines.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .vansycRoleGlass(VansycGlassRole.SETTINGS_FROST, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = softAccent,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "No Synchronized Lyrics Found",
                        style = MaterialTheme.typography.titleMedium,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "This track does not have synced lyrics loaded yet. You can still launch Lyric Maker to craft a custom lyric card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    VansycGlassPillButton(
                        label = "Open Lyric Maker",
                        icon = MetrolistIcons.Outlined.Edit,
                        highlighted = true,
                        onClick = onOpenLyricMaker,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("vansyc_lyrics_list"),
                contentPadding = PaddingValues(vertical = 24.dp, horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (airySpacing) 18.dp else 10.dp),
            ) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { index, line ->
                    val isActive = index == activeIndex
                    val isPast = activeIndex >= 0 && index < activeIndex
                    val targetAlpha =
                        when {
                            activeIndex < 0 -> 0.92f
                            isActive -> 1f
                            isPast -> 0.42f
                            else -> 0.56f
                        }
                    val scale by animateFloatAsState(
                        targetValue = if (isActive) 1.03f else 0.97f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "lyricLineScale_$index",
                    )

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(accent.copy(alpha = 0.14f))
                                            .border(0.9.dp, softAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    } else {
                                        Modifier
                                    },
                                ).clickable(enabled = line.timeMs != null) {
                                    line.timeMs?.let(onSeekTo)
                                }.padding(horizontal = 12.dp, vertical = if (isActive) 10.dp else 4.dp),
                    ) {
                        Text(
                            text = line.text,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.32f).sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = VansycColors.PureWhite.copy(alpha = targetAlpha),
                        )
                        if (showTranslations && !line.translation.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = line.translation,
                                fontSize = (fontSizeSp * 0.68f).sp,
                                lineHeight = (fontSizeSp * 0.95f).sp,
                                color = softAccent.copy(alpha = if (isActive) 0.95f else 0.62f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerGlassDockAction(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (active) accent.copy(alpha = 0.22f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else VansycColors.PureWhite.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else VansycColors.SilverMist,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
