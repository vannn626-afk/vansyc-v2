/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.android.data.HistoryEntry
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified track candidate for Posterr 3.1 so cards can be created seamlessly from:
 * - Active player / current queue ([SongItem])
 * - Local VANSYC library, liked, playlists, downloads & cache ([Song])
 * - Real listening history ([HistoryEntry], even when not saved to library)
 * - Live YouTube Music search results ([SongItem])
 * - Local device audio files via MediaStore (Android 13+ `READ_MEDIA_AUDIO`) or SAF (`OpenDocument`)
 */
data class PosterrTrackCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Int = 208,
    val artworkUrl: String? = null,
    val contentUri: Uri? = null,
    val sourceBadge: String = "",
)

fun Song.toPosterrTrack(sourceBadge: String = "Library"): PosterrTrackCandidate =
    PosterrTrackCandidate(
        id = id,
        title = title.ifBlank { "Untitled Track" },
        artist = artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
        album = (album?.title ?: song.albumName).orEmpty(),
        durationSec = song.duration.takeIf { it > 0 } ?: 208,
        artworkUrl = thumbnailUrl,
        sourceBadge = sourceBadge,
    )

fun SongItem.toPosterrTrack(sourceBadge: String = "Online"): PosterrTrackCandidate =
    PosterrTrackCandidate(
        id = id,
        title = title.ifBlank { "Untitled Track" },
        artist = artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
        album = album?.name.orEmpty(),
        durationSec =
            duration?.takeIf { it > 0L }?.let { raw ->
                if (raw > 10_000L) (raw / 1000L).toInt().coerceAtLeast(1) else raw.toInt()
            } ?: 208,
        artworkUrl = thumbnail?.takeIf { it.isNotBlank() },
        sourceBadge = sourceBadge,
    )

fun HistoryEntry.toPosterrTrack(sourceBadge: String = "Recent"): PosterrTrackCandidate {
    val rawDuration = duration ?: 0L
    val normalizedSec =
        when {
            rawDuration <= 0L -> 208
            rawDuration > 10_000L -> (rawDuration / 1000L).toInt().coerceAtLeast(1)
            else -> rawDuration.toInt()
        }
    return PosterrTrackCandidate(
        id = songId,
        title = title.ifBlank { "Untitled Track" },
        artist = artists.ifBlank { "Unknown Artist" },
        album = album.orEmpty(),
        durationSec = normalizedSec,
        artworkUrl = thumbnailUrl?.takeIf { it.isNotBlank() },
        sourceBadge = sourceBadge,
    )
}

object PosterrLocalAudioLoader {
    private val ALBUM_ART_BASE_URI: Uri = Uri.parse("content://media/external/audio/albumart")

    fun supportsDirectMediaStoreScan(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun hasDeviceAudioPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            false
        }

    suspend fun scanMediaStoreAudio(
        context: Context,
        limit: Int = 240,
    ): Result<List<PosterrTrackCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!hasDeviceAudioPermission(context)) {
                    return@runCatching emptyList()
                }
                val projection =
                    arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM,
                        MediaStore.Audio.Media.ALBUM_ID,
                        MediaStore.Audio.Media.DURATION,
                    )
                val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
                val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
                val tracks = ArrayList<PosterrTrackCandidate>()
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                    while (cursor.moveToNext() && tracks.size < limit) {
                        val mediaId = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol).orEmpty().trim()
                        if (title.isBlank()) continue
                        val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                        val artist =
                            if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                                "Unknown Artist"
                            } else {
                                rawArtist
                            }
                        val rawAlbum = cursor.getString(albumCol).orEmpty().trim()
                        val album = if (rawAlbum.equals("<unknown>", ignoreCase = true)) "" else rawAlbum
                        val albumId = cursor.getLong(albumIdCol)
                        val durationMs = cursor.getLong(durationCol)
                        val contentUri =
                            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                        val albumArtUri =
                            if (albumId > 0L) {
                                ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId).toString()
                            } else {
                                null
                            }
                        tracks.add(
                            PosterrTrackCandidate(
                                id = "local_$mediaId",
                                title = title,
                                artist = artist,
                                album = album,
                                durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
                                artworkUrl = albumArtUri,
                                contentUri = contentUri,
                                sourceBadge = "Device",
                            ),
                        )
                    }
                }
                tracks
            }
        }

    suspend fun extractFromDocumentUri(
        context: Context,
        uri: Uri,
    ): PosterrTrackCandidate? =
        withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
                    val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
                    val metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()
                    val durationMs =
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 208_000L
                    val fallbackName = queryDisplayName(context, uri)?.substringBeforeLast('.') ?: "Audio Track"
                    PosterrTrackCandidate(
                        id = "saf_${uri.toString().hashCode()}_${System.currentTimeMillis()}",
                        title = metaTitle?.takeIf { it.isNotBlank() } ?: fallbackName,
                        artist = metaArtist?.takeIf { it.isNotBlank() } ?: "Local Audio",
                        album = metaAlbum.orEmpty(),
                        durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
                        artworkUrl = null,
                        contentUri = uri,
                        sourceBadge = "File",
                    )
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        }

    private fun queryDisplayName(
        context: Context,
        uri: Uri,
    ): String? =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()

    suspend fun loadArtworkBitmap(
        context: Context,
        track: PosterrTrackCandidate,
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            val url = track.artworkUrl
            if (!url.isNullOrBlank()) {
                val fromCoil =
                    runCatching {
                        val request =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .allowHardware(false)
                                .build()
                        val result = SingletonImageLoader.get(context).execute(request)
                        (result as? SuccessResult)?.image?.toBitmap()
                    }.getOrNull()
                if (fromCoil != null) return@withContext fromCoil
            }

            val uri = track.contentUri ?: return@withContext null
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val bytes = retriever.embeddedPicture ?: return@runCatching null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        }
}
