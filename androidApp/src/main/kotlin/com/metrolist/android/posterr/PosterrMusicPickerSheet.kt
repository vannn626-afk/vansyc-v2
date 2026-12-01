/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.android.data.PlayHistoryRepository
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

private enum class PosterrMusicTab(val label: String) {
    SEARCH("Search"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
}

/**
 * Posterr 3.0 real library Music Picker with Search, Recent, Favorites, Playlists, Albums, and Artists tabs.
 * Connected directly to [MusicDatabase] and [PlayHistoryRepository] — zero synthetic or placeholder tracks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterrMusicPickerSheet(
    database: MusicDatabase,
    onSelectSong: (Song) -> Unit,
    onDismiss: () -> Unit,
) {
    val studio = rememberVansycStudioConfig()
    val softAccent = studio.accentPreset.softColor
    val playHistoryRepository = remember(database) { PlayHistoryRepository(database, database.dao()) }

    val allSongs by remember(database) { database.dao().songsByCreateDateAsc() }.collectAsState(initial = emptyList())
    val likedSongs by remember(database) { database.dao().likedSongsByCreateDateAsc() }.collectAsState(initial = emptyList())
    val playlists by remember(database) { database.dao().playlistsByNameAsc() }.collectAsState(initial = emptyList())

    var recentSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    LaunchedEffect(allSongs) {
        val songMap = allSongs.associateBy { it.id }
        val history = runCatching { playHistoryRepository.getRecentHistory(limit = 80) }.getOrDefault(emptyList())
        recentSongs =
            history
                .mapNotNull { entry -> songMap[entry.songId] }
                .distinctBy { it.id }
    }

    var activeTab by remember { mutableStateOf(PosterrMusicTab.SEARCH) }
    var query by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedPlaylistSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var selectedAlbumName by remember { mutableStateOf<String?>(null) }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedPlaylistId) {
        val id = selectedPlaylistId
        selectedPlaylistSongs =
            if (id != null) {
                runCatching { database.dao().playlistSongs(id).first().map { it.song } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
    }

    val groupedAlbums =
        remember(allSongs) {
            allSongs
                .groupBy { (it.album?.title ?: it.song.albumName).orEmpty().trim() }
                .filterKeys { it.isNotBlank() }
                .entries
                .sortedBy { it.key.lowercase() }
        }

    val groupedArtists =
        remember(allSongs) {
            allSongs
                .flatMap { song ->
                    song.artists
                        .map { it.name.trim() }
                        .filter { it.isNotBlank() }
                        .map { artist -> artist to song }
                }.groupBy({ it.first }, { it.second })
                .entries
                .sortedByDescending { it.value.size }
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VansycSectionHeader(
                title = "ADD MUSIC TO POSTER",
                subtitle = "Select any song from your real VANSYC library to float as a depth card",
            )

            // Tab Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PosterrMusicTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            selectedPlaylistId = null
                            selectedAlbumName = null
                            selectedArtistName = null
                        },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("posterr_picker_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            if (activeTab == PosterrMusicTab.SEARCH) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search songs, artists, albums...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Search,
                            contentDescription = null,
                            tint = softAccent,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("posterr_picker_search_input"),
                )
            }

            // Tab Content
            when (activeTab) {
                PosterrMusicTab.SEARCH -> {
                    val filtered =
                        remember(allSongs, query) {
                            val q = query.trim().lowercase()
                            if (q.isEmpty()) {
                                allSongs.take(80)
                            } else {
                                allSongs.filter { song ->
                                    song.title.lowercase().contains(q) ||
                                        song.artists.any { it.name.lowercase().contains(q) } ||
                                        (song.album?.title ?: song.song.albumName).orEmpty().lowercase().contains(q)
                                }
                            }
                        }
                    SongPickerList(
                        songs = filtered,
                        emptyText = "No songs in your library yet. Play or save tracks in VANSYC first.",
                        onPick = onSelectSong,
                    )
                }

                PosterrMusicTab.RECENT -> {
                    SongPickerList(
                        songs = recentSongs,
                        emptyText = "No recent listening history recorded yet. Play tracks to populate Recent.",
                        onPick = onSelectSong,
                    )
                }

                PosterrMusicTab.FAVORITES -> {
                    SongPickerList(
                        songs = likedSongs,
                        emptyText = "No favorite songs yet. Tap the heart on any track in VANSYC.",
                        onPick = onSelectSong,
                    )
                }

                PosterrMusicTab.PLAYLISTS -> {
                    if (selectedPlaylistId != null) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlaylistId = null }
                                    .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to playlists",
                                tint = softAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Back to Playlists",
                                style = MaterialTheme.typography.labelLarge,
                                color = softAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        SongPickerList(
                            songs = selectedPlaylistSongs,
                            emptyText = "This playlist has no cached local songs yet.",
                            onPick = onSelectSong,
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
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAlbumName = null }
                                    .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to albums",
                                tint = softAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = activeAlbum,
                                style = MaterialTheme.typography.labelLarge,
                                color = softAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        val albumSongs = groupedAlbums.firstOrNull { it.key == activeAlbum }?.value.orEmpty()
                        SongPickerList(songs = albumSongs, emptyText = "No tracks in album.", onPick = onSelectSong)
                    } else if (groupedAlbums.isEmpty()) {
                        PickerEmptyState("No albums found in your library yet.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            items(groupedAlbums, key = { it.key }) { (albumTitle, songs) ->
                                GroupPickerRow(
                                    title = albumTitle,
                                    subtitle = "${songs.size} tracks",
                                    thumbnailUrl = songs.firstOrNull()?.thumbnailUrl,
                                    onClick = { selectedAlbumName = albumTitle },
                                )
                            }
                        }
                    }
                }

                PosterrMusicTab.ARTISTS -> {
                    val activeArtist = selectedArtistName
                    if (activeArtist != null) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedArtistName = null }
                                    .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to artists",
                                tint = softAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = activeArtist,
                                style = MaterialTheme.typography.labelLarge,
                                color = softAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        val artistSongs = groupedArtists.firstOrNull { it.key == activeArtist }?.value.orEmpty()
                        SongPickerList(songs = artistSongs, emptyText = "No tracks for artist.", onPick = onSelectSong)
                    } else if (groupedArtists.isEmpty()) {
                        PickerEmptyState("No artists found in your library yet.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            items(groupedArtists, key = { it.key }) { (artistName, songs) ->
                                GroupPickerRow(
                                    title = artistName,
                                    subtitle = "${songs.size} tracks",
                                    thumbnailUrl = songs.firstOrNull()?.thumbnailUrl,
                                    onClick = { selectedArtistName = artistName },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SongPickerList(
    songs: List<Song>,
    emptyText: String,
    onPick: (Song) -> Unit,
) {
    if (songs.isEmpty()) {
        PickerEmptyState(emptyText)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        items(songs, key = { it.id }) { song ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(level = VansycGlassLevel.SUBTLE, shape = RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPick(song) }
                        .padding(10.dp)
                        .testTag("posterr_pick_song_${song.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = MetrolistIcons.Default.Add,
                    contentDescription = "Add to poster",
                    tint = VansycColors.ElectricBlueSoft,
                    modifier = Modifier.size(22.dp),
                )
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
                .vansycSurfaceGlass(level = VansycGlassLevel.SUBTLE, shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            url = thumbnailUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
        )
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
