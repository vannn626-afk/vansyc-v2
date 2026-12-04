/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.metrolist.android.data.PlayHistoryRepository
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.ui.vansyc.LocalVansycDarkSurface
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycFilterChipBorder
import com.metrolist.android.ui.vansyc.vansycFilterChipColors
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.android.ui.vansyc.vansycTextFieldColors
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.KIND_CACHE
import com.metrolist.shared.db.entities.KIND_DOWNLOAD
import com.metrolist.shared.model.SearchFilter
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.withVansycLiquidGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class PosterrMusicTab(val label: String) {
    SEARCH("Search"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    DEVICE("Device"),
}

private enum class DeviceAudioPermissionState {
    NOT_REQUESTED,
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
    SAF_ONLY,
}

/**
 * Posterr 3.1 Music Picker connected to ALL real VANSYC audio sources:
 * 1. Currently playing track & active playback queue ([LocalPlayerConnection])
 * 2. Library, Favorites, Playlists, Downloads & Cached audio ([MusicDatabase])
 * 3. Direct listening history ([PlayHistoryRepository] — never drops non-library songs)
 * 4. Live YouTube Music song search ([GlobalYouTubeRepository.instance.searchFiltered])
 * 5. Local device audio files via Android 13+ MediaStore (`READ_MEDIA_AUDIO`) and SAF (`OpenDocument`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterrMusicPickerSheet(
    database: MusicDatabase,
    isReplacingCard: Boolean = false,
    onSelectTrack: (PosterrTrackCandidate) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val playerConnection = LocalPlayerConnection.current
    val playHistoryRepository = remember(database) { PlayHistoryRepository(database, database.dao()) }

    // 1. Live Player & Queue (immediately includes whatever is playing right now!)
    val currentPlayingSong: SongItem? = playerConnection?.currentSong?.collectAsState()?.value
    val queueSongs: List<SongItem> = playerConnection?.queueSongs?.collectAsState()?.value.orEmpty()

    // 2. Real MusicDatabase flows
    val librarySongs by remember(database) { database.dao().songsByCreateDateAsc() }.collectAsState(initial = emptyList())
    val likedSongs by remember(database) { database.dao().likedSongsByCreateDateAsc() }.collectAsState(initial = emptyList())
    val playlists by remember(database) { database.dao().playlistsByNameAsc() }.collectAsState(initial = emptyList())
    val downloadEntries by remember(database) { database.dao().cachedAudioByKind(KIND_DOWNLOAD) }.collectAsState(initial = emptyList())
    val cacheEntries by remember(database) { database.dao().cachedAudioByKind(KIND_CACHE) }.collectAsState(initial = emptyList())

    // 3. Cached / Downloaded & Direct Play History tracks
    var cachedAndDownloadedTracks by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }
    var recentTracks by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }

    LaunchedEffect(downloadEntries, cacheEntries) {
        val ids = (downloadEntries.map { it.songId } + cacheEntries.map { it.songId }).distinct().take(120)
        cachedAndDownloadedTracks =
            if (ids.isEmpty()) {
                emptyList()
            } else {
                runCatching {
                    val downloadSet = downloadEntries.map { it.songId }.toSet()
                    database.dao().getSongsByIds(ids).map { song ->
                        song.toPosterrTrack(if (song.id in downloadSet) "Downloaded" else "Cached")
                    }
                }.getOrDefault(emptyList())
            }
    }

    LaunchedEffect(currentPlayingSong, queueSongs, librarySongs) {
        val history = runCatching { playHistoryRepository.getRecentHistory(limit = 120) }.getOrDefault(emptyList())
        val fromHistory = history.map { it.toPosterrTrack("Recent") }
        val combinedRecent =
            buildList {
                currentPlayingSong?.let { add(it.toPosterrTrack("Now Playing")) }
                queueSongs.forEach { add(it.toPosterrTrack("Queue")) }
                addAll(fromHistory)
            }.distinctBy { it.id }
        recentTracks = combinedRecent
    }

    // Unified catalog of every real track known locally in VANSYC (for browsing, Albums, Artists, and instant search)
    val allKnownTracks =
        remember(currentPlayingSong, queueSongs, librarySongs, likedSongs, cachedAndDownloadedTracks, recentTracks) {
            buildList {
                currentPlayingSong?.let { add(it.toPosterrTrack("Now Playing")) }
                queueSongs.forEach { add(it.toPosterrTrack("Queue")) }
                addAll(recentTracks)
                addAll(likedSongs.map { it.toPosterrTrack("Favorite") })
                addAll(librarySongs.map { it.toPosterrTrack("Library") })
                addAll(cachedAndDownloadedTracks)
            }.distinctBy { it.id }
        }

    val favoriteTracks = remember(likedSongs) { likedSongs.map { it.toPosterrTrack("Favorite") } }

    var activeTab by remember { mutableStateOf(PosterrMusicTab.SEARCH) }
    var query by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistTracks by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }
    var selectedAlbumName by remember { mutableStateOf<String?>(null) }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }

    // 4. Live YouTube Music Online Search + Local DB FTS
    var onlineSearchResults by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }
    var localDbSearchResults by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineSearchError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query, activeTab) {
        val q = query.trim()
        if (activeTab != PosterrMusicTab.SEARCH || q.length < 2) {
            onlineSearchResults = emptyList()
            localDbSearchResults = emptyList()
            isSearchingOnline = false
            onlineSearchError = null
            return@LaunchedEffect
        }
        isSearchingOnline = true
        onlineSearchError = null
        delay(300L)

        // Search Room DB directly (finds songs even when not marked inLibrary)
        localDbSearchResults =
            runCatching {
                database.dao().searchSongs(q, 40).first().map { it.toPosterrTrack("Local DB") }
            }.getOrDefault(emptyList())

        // Live online YouTube Music search
        val remoteResult =
            runCatching {
                GlobalYouTubeRepository.instance.searchFiltered(q, SearchFilter.SONG)
            }
        remoteResult
            .onSuccess { page ->
                val items =
                    page.items
                        .filterIsInstance<SongItem>()
                        .map { it.toPosterrTrack("YouTube Music") }
                onlineSearchResults = items
                if (page.onlineSearchFailed && items.isEmpty()) {
                    onlineSearchError = "Offline — showing your local & cached tracks."
                }
            }.onFailure {
                onlineSearchResults = emptyList()
                onlineSearchError = "Could not reach online search — showing local tracks."
            }
        isSearchingOnline = false
    }

    LaunchedEffect(selectedPlaylistId) {
        val id = selectedPlaylistId
        selectedPlaylistTracks =
            if (id != null) {
                runCatching {
                    database.dao().playlistSongs(id).first().map { it.song.toPosterrTrack("Playlist") }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
    }

    // 5. Device Audio State Machine (MediaStore on Android 13+ + SAF OpenDocument everywhere)
    var devicePermissionState by remember {
        mutableStateOf(
            when {
                !PosterrLocalAudioLoader.supportsDirectMediaStoreScan() -> DeviceAudioPermissionState.SAF_ONLY
                PosterrLocalAudioLoader.hasDeviceAudioPermission(context) -> DeviceAudioPermissionState.GRANTED
                else -> DeviceAudioPermissionState.NOT_REQUESTED
            },
        )
    }
    var deviceTracks by remember { mutableStateOf<List<PosterrTrackCandidate>>(emptyList()) }
    var isLoadingDeviceAudio by remember { mutableStateOf(false) }
    var deviceAudioError by remember { mutableStateOf<String?>(null) }
    var deviceReloadTick by remember { mutableIntStateOf(0) }

    val audioPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                devicePermissionState = DeviceAudioPermissionState.GRANTED
                deviceReloadTick++
            } else {
                val activity = context.findActivity()
                val canAskAgain =
                    activity != null &&
                        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_MEDIA_AUDIO)
                devicePermissionState =
                    if (canAskAgain) DeviceAudioPermissionState.DENIED else DeviceAudioPermissionState.PERMANENTLY_DENIED
            }
        }

    val safAudioPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val track = PosterrLocalAudioLoader.extractFromDocumentUri(context, uri)
                if (track != null) {
                    onSelectTrack(track)
                } else {
                    deviceAudioError = "Unable to read metadata from the selected audio file."
                }
            }
        }

    LaunchedEffect(activeTab, devicePermissionState, deviceReloadTick) {
        if (activeTab == PosterrMusicTab.DEVICE && devicePermissionState == DeviceAudioPermissionState.GRANTED) {
            isLoadingDeviceAudio = true
            deviceAudioError = null
            PosterrLocalAudioLoader
                .scanMediaStoreAudio(context)
                .onSuccess { deviceTracks = it }
                .onFailure { deviceAudioError = "Could not scan device audio library." }
            isLoadingDeviceAudio = false
        }
    }

    val groupedAlbums =
        remember(allKnownTracks) {
            allKnownTracks
                .groupBy { it.album.trim() }
                .filterKeys { it.isNotBlank() }
                .entries
                .sortedBy { it.key.lowercase() }
        }

    val groupedArtists =
        remember(allKnownTracks) {
            allKnownTracks
                .flatMap { track ->
                    track.artist
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
                        .map { artist -> artist to track }
                }.groupBy({ it.first }, { it.second })
                .entries
                .sortedByDescending { it.value.size }
        }

    val darkScheme =
        MaterialTheme.colorScheme
            .withVansycLiquidGlass(isDark = true)
            .copy(
                primary = accent,
                secondary = softAccent,
                secondaryContainer = accent.copy(alpha = 0.22f),
                onSecondaryContainer = VansycColors.PureWhite,
            )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
        dragHandle = {
            Box(
                modifier =
                    Modifier
                        .padding(vertical = 12.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(VansycColors.PureWhite.copy(alpha = 0.26f)),
            )
        },
    ) {
        MaterialTheme(colorScheme = darkScheme) {
            CompositionLocalProvider(LocalVansycDarkSurface provides true) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VansycSectionHeader(
                        title = if (isReplacingCard) "REPLACE MUSIC CARD" else "ADD MUSIC TO POSTER",
                        subtitle = "Search online, pick playing/recent tracks, or browse your library & device",
                    )

                    // Unified VANSYC Electric Blue Tab Strip (zero brown/Material You chips!)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PosterrMusicTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    activeTab = tab
                                    selectedPlaylistId = null
                                    selectedAlbumName = null
                                    selectedArtistName = null
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                },
                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                border = vansycFilterChipBorder(selected = selected, softAccent = softAccent),
                                shape = CircleShape,
                                modifier = Modifier.testTag("posterr_picker_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }

                    if (activeTab == PosterrMusicTab.SEARCH) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search any song, artist, or album...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = vansycTextFieldColors(accent = accent),
                            leadingIcon = {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Search,
                                    contentDescription = null,
                                    tint = softAccent,
                                )
                            },
                            trailingIcon = {
                                if (isSearchingOnline) {
                                    CircularProgressIndicator(
                                        color = softAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = MetrolistIcons.Outlined.Close,
                                            contentDescription = "Clear search",
                                            tint = VansycColors.SilverMist,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("posterr_picker_search_input"),
                        )
                    }

                    // Tab Content
                    when (activeTab) {
                        PosterrMusicTab.SEARCH -> {
                            val q = query.trim().lowercase()
                            val combinedSearchTracks =
                                remember(allKnownTracks, localDbSearchResults, onlineSearchResults, q) {
                                    if (q.isEmpty()) {
                                        allKnownTracks.take(80)
                                    } else {
                                        val localMatches =
                                            allKnownTracks.filter { track ->
                                                track.title.lowercase().contains(q) ||
                                                    track.artist.lowercase().contains(q) ||
                                                    track.album.lowercase().contains(q)
                                            }
                                        (localMatches + localDbSearchResults + onlineSearchResults).distinctBy { it.id }
                                    }
                                }
                            if (onlineSearchError != null && q.length >= 2) {
                                Text(
                                    text = onlineSearchError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VansycColors.MutedSilver,
                                )
                            }
                            if (isSearchingOnline && combinedSearchTracks.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = softAccent,
                                            strokeWidth = 2.2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Searching songs...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VansycColors.SilverMist,
                                        )
                                    }
                                }
                            } else {
                                TrackPickerList(
                                    tracks = combinedSearchTracks,
                                    accent = accent,
                                    softAccent = softAccent,
                                    emptyText =
                                        if (q.isEmpty()) {
                                            "Type any song or artist above to search YouTube Music, or switch to Device to import local audio."
                                        } else {
                                            "No tracks found for \"$query\". Try another song title or artist."
                                        },
                                    onPick = onSelectTrack,
                                )
                            }
                        }

                        PosterrMusicTab.RECENT -> {
                            TrackPickerList(
                                tracks = recentTracks,
                                accent = accent,
                                softAccent = softAccent,
                                emptyText = "No recent tracks yet. Start playing a song or use Search above.",
                                onPick = onSelectTrack,
                            )
                        }

                        PosterrMusicTab.FAVORITES -> {
                            TrackPickerList(
                                tracks = favoriteTracks,
                                accent = accent,
                                softAccent = softAccent,
                                emptyText = "No favorite songs yet. Tap the heart on any track in VANSYC.",
                                onPick = onSelectTrack,
                            )
                        }

                        PosterrMusicTab.PLAYLISTS -> {
                            if (selectedPlaylistId != null) {
                                PickerDrillBackRow(
                                    label = "Back to Playlists",
                                    softAccent = softAccent,
                                    onClick = { selectedPlaylistId = null },
                                )
                                TrackPickerList(
                                    tracks = selectedPlaylistTracks,
                                    accent = accent,
                                    softAccent = softAccent,
                                    emptyText = "This playlist has no cached local songs yet.",
                                    onPick = onSelectTrack,
                                )
                            } else if (playlists.isEmpty()) {
                                PickerEmptyState("No saved playlists found in your library.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    items(playlists, key = { it.id }) { pl ->
                                        GroupPickerRow(
                                            title = pl.title,
                                            subtitle = "Playlist",
                                            thumbnailUrl = pl.thumbnailUrl,
                                            onClick = { selectedPlaylistId = pl.id },
                                        )
                                    }
                                }
                            }
                        }

                        PosterrMusicTab.ALBUMS -> {
                            val activeAlbum = selectedAlbumName
                            if (activeAlbum != null) {
                                PickerDrillBackRow(
                                    label = activeAlbum,
                                    softAccent = softAccent,
                                    onClick = { selectedAlbumName = null },
                                )
                                val albumTracks = groupedAlbums.firstOrNull { it.key == activeAlbum }?.value.orEmpty()
                                TrackPickerList(
                                    tracks = albumTracks,
                                    accent = accent,
                                    softAccent = softAccent,
                                    emptyText = "No tracks in album.",
                                    onPick = onSelectTrack,
                                )
                            } else if (groupedAlbums.isEmpty()) {
                                PickerEmptyState("No albums found yet. Play tracks or search above.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    items(groupedAlbums, key = { it.key }) { (albumTitle, tracks) ->
                                        GroupPickerRow(
                                            title = albumTitle,
                                            subtitle = "${tracks.size} tracks",
                                            thumbnailUrl = tracks.firstOrNull()?.artworkUrl,
                                            onClick = { selectedAlbumName = albumTitle },
                                        )
                                    }
                                }
                            }
                        }

                        PosterrMusicTab.ARTISTS -> {
                            val activeArtist = selectedArtistName
                            if (activeArtist != null) {
                                PickerDrillBackRow(
                                    label = activeArtist,
                                    softAccent = softAccent,
                                    onClick = { selectedArtistName = null },
                                )
                                val artistTracks = groupedArtists.firstOrNull { it.key == activeArtist }?.value.orEmpty()
                                TrackPickerList(
                                    tracks = artistTracks,
                                    accent = accent,
                                    softAccent = softAccent,
                                    emptyText = "No tracks for artist.",
                                    onPick = onSelectTrack,
                                )
                            } else if (groupedArtists.isEmpty()) {
                                PickerEmptyState("No artists found yet. Play tracks or search above.")
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    items(groupedArtists, key = { it.key }) { (artistName, tracks) ->
                                        GroupPickerRow(
                                            title = artistName,
                                            subtitle = "${tracks.size} tracks",
                                            thumbnailUrl = tracks.firstOrNull()?.artworkUrl,
                                            onClick = { selectedArtistName = artistName },
                                        )
                                    }
                                }
                            }
                        }

                        PosterrMusicTab.DEVICE -> {
                            DeviceAudioPickerPane(
                                permissionState = devicePermissionState,
                                tracks = deviceTracks,
                                isLoading = isLoadingDeviceAudio,
                                errorMessage = deviceAudioError,
                                accent = accent,
                                softAccent = softAccent,
                                onRequestPermission = {
                                    audioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                                },
                                onOpenSettings = {
                                    val intent =
                                        Intent(
                                            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null),
                                        )
                                    context.startActivity(intent)
                                },
                                onImportSafAudio = {
                                    safAudioPickerLauncher.launch(arrayOf("audio/*"))
                                },
                                onPickTrack = onSelectTrack,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun DeviceAudioPickerPane(
    permissionState: DeviceAudioPermissionState,
    tracks: List<PosterrTrackCandidate>,
    isLoading: Boolean,
    errorMessage: String?,
    accent: Color,
    softAccent: Color,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onImportSafAudio: () -> Unit,
    onPickTrack: (PosterrTrackCandidate) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Zero-permission SAF audio file picker works on ALL Android 10+ devices
        OutlinedButton(
            onClick = onImportSafAudio,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("posterr_picker_import_audio"),
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.MusicNote,
                contentDescription = null,
                tint = softAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Import Local Audio File",
                color = VansycColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
            )
        }

        errorMessage?.let { msg ->
            Text(text = msg, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF8A95))
        }

        when (permissionState) {
            DeviceAudioPermissionState.GRANTED -> {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = softAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                    }
                } else {
                    TrackPickerList(
                        tracks = tracks,
                        accent = accent,
                        softAccent = softAccent,
                        emptyText = "No music files detected in device storage. Use Import Local Audio File above.",
                        onPick = onPickTrack,
                    )
                }
            }

            DeviceAudioPermissionState.NOT_REQUESTED,
            DeviceAudioPermissionState.DENIED,
            -> {
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = VansycGlassLevel.FROSTED,
                    contentPadding = 16.dp,
                ) {
                    Text(
                        text = "Browse Device Music",
                        style = MaterialTheme.typography.titleSmall,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text =
                            if (permissionState == DeviceAudioPermissionState.DENIED) {
                                "Audio permission was declined. Grant Music & Audio access to list local songs, or import a file above."
                            } else {
                                "Allow Music & Audio permission to list MP3, FLAC, and M4A tracks stored on this device."
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("posterr_picker_grant_audio"),
                    ) {
                        Text("Allow Device Audio Access", color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            DeviceAudioPermissionState.PERMANENTLY_DENIED -> {
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = VansycGlassLevel.FROSTED,
                    contentPadding = 16.dp,
                ) {
                    Text(
                        text = "Audio Permission Disabled",
                        style = MaterialTheme.typography.titleSmall,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Enable Music & Audio permission in Android Settings to browse device tracks, or use Import Local Audio File above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("posterr_picker_open_settings"),
                    ) {
                        Text("Open App Settings", color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            DeviceAudioPermissionState.SAF_ONLY -> {
                PickerEmptyState("Tap \"Import Local Audio File\" above to select any local MP3, FLAC, or M4A track from your device.")
            }
        }
    }
}

@Composable
private fun PickerDrillBackRow(
    label: String,
    softAccent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
            contentDescription = label,
            tint = softAccent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = softAccent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrackPickerList(
    tracks: List<PosterrTrackCandidate>,
    accent: Color,
    softAccent: Color,
    emptyText: String,
    onPick: (PosterrTrackCandidate) -> Unit,
) {
    if (tracks.isEmpty()) {
        PickerEmptyState(emptyText)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        items(tracks, key = { it.id }) { track ->
            val isNowPlaying = track.sourceBadge == "Now Playing"
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .vansycSurfaceGlass(
                            level = if (isNowPlaying) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.CLEAR,
                            shape = RoundedCornerShape(16.dp),
                            ambientTint = if (isNowPlaying) accent else null,
                        ).clip(RoundedCornerShape(16.dp))
                        .clickable { onPick(track) }
                        .padding(10.dp)
                        .testTag("posterr_pick_song_${track.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(VansycColors.ElevatedGraphite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = softAccent.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp),
                    )
                    if (!track.artworkUrl.isNullOrBlank()) {
                        AsyncImage(
                            url = track.artworkUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(11.dp)),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (track.sourceBadge.isNotBlank()) {
                            Box(
                                modifier =
                                    Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (isNowPlaying) {
                                                accent.copy(alpha = 0.28f)
                                            } else {
                                                VansycColors.PureWhite.copy(alpha = 0.08f)
                                            },
                                        ).border(
                                            width = 0.7.dp,
                                            color =
                                                if (isNowPlaying) {
                                                    softAccent.copy(alpha = 0.65f)
                                                } else {
                                                    VansycColors.PureWhite.copy(alpha = 0.12f)
                                                },
                                            shape = CircleShape,
                                        ).padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = track.sourceBadge.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (isNowPlaying) softAccent else VansycColors.SilverMist,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Text(
                        text =
                            if (track.album.isNotBlank()) {
                                "${track.artist} • ${track.album}"
                            } else {
                                track.artist
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                            .border(0.8.dp, softAccent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Default.Add,
                        contentDescription = "Add to poster",
                        tint = softAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupPickerRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .vansycSurfaceGlass(level = VansycGlassLevel.CLEAR, shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VansycColors.ElevatedGraphite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.MusicNote,
                contentDescription = null,
                tint = VansycColors.SilverMist,
                modifier = Modifier.size(20.dp),
            )
            if (!thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    url = thumbnailUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                )
            }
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
            )
        }
        Icon(
            imageVector = MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = VansycColors.SilverMist,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PickerEmptyState(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = VansycColors.SilverMist,
        )
    }
}
