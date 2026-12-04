/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class VansycJournalEntry(
    val id: Long,
    val songTitle: String,
    val songArtist: String,
    val mood: String,
    val note: String,
    val createdAtMs: Long,
)

object VansycJournalStore {
    private const val PREFS_NAME = "vansyc_journal_prefs"
    private const val KEY_ENTRIES = "journal_entries_json"
    private val json = Json { ignoreUnknownKeys = true }

    private val _entries = MutableStateFlow<List<VansycJournalEntry>>(emptyList())
    val entries: StateFlow<List<VansycJournalEntry>> = _entries.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): List<VansycJournalEntry> {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    val raw =
                        context.applicationContext
                            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .getString(KEY_ENTRIES, null)
                    _entries.value =
                        if (!raw.isNullOrBlank()) {
                            runCatching { json.decodeFromString<List<VansycJournalEntry>>(raw) }
                                .getOrDefault(emptyList())
                        } else {
                            emptyList()
                        }
                    loaded = true
                }
            }
        }
        return _entries.value
    }

    fun addEntry(
        context: Context,
        songTitle: String,
        songArtist: String,
        mood: String,
        note: String,
    ) {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return
        val current = load(context)
        val entry =
            VansycJournalEntry(
                id = System.currentTimeMillis(),
                songTitle = songTitle.ifBlank { "Personal Note" },
                songArtist = songArtist.ifBlank { "VANSYC Journal" },
                mood = mood,
                note = trimmed,
                createdAtMs = System.currentTimeMillis(),
            )
        persist(context, listOf(entry) + current.take(149))
    }

    fun deleteEntry(
        context: Context,
        id: Long,
    ) {
        val updated = load(context).filterNot { it.id == id }
        persist(context, updated)
    }

    private fun persist(
        context: Context,
        list: List<VansycJournalEntry>,
    ) {
        _entries.value = list
        val encoded = runCatching { json.encodeToString(list) }.getOrNull() ?: return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES, encoded)
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycMusicJournalSheet(
    currentSongTitle: String,
    currentSongArtist: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    LaunchedEffect(context) { VansycJournalStore.load(context) }
    val entries by VansycJournalStore.entries.collectAsState()

    val moods = remember { listOf("Chill", "Focus", "Energy", "Nostalgic", "Late Night") }
    var selectedMood by remember { mutableStateOf(moods.first()) }
    var draftNote by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        CompositionLocalProvider(LocalVansycDarkSurface provides true) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "VANSYC MUSIC JOURNAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = softAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = "Listening Notes & Memories",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
            }

            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FLOATING) {
                Text(
                    text =
                        if (currentSongTitle.isNotBlank()) {
                            "Attached to: $currentSongTitle — $currentSongArtist"
                        } else {
                            "Standalone Listening Note"
                        },
                    style = MaterialTheme.typography.labelMedium,
                    color = softAccent,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    moods.forEach { mood ->
                        val isSelected = selectedMood == mood
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) },
                            shape = CircleShape,
                            colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                            border = vansycFilterChipBorder(selected = isSelected, softAccent = softAccent),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    placeholder = { Text("Write a lyric line, memory, or vibe...", color = VansycColors.MutedSilver) },
                    shape = RoundedCornerShape(16.dp),
                    colors = vansycTextFieldColors(accent = accent),
                    modifier = Modifier.fillMaxWidth().testTag("journal_note_input"),
                    maxLines = 4,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = draftNote.isNotBlank(),
                    onClick = {
                        VansycJournalStore.addEntry(
                            context = context,
                            songTitle = currentSongTitle,
                            songArtist = currentSongArtist,
                            mood = selectedMood,
                            note = draftNote,
                        )
                        draftNote = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("journal_save_button"),
                ) {
                    Text("Save Listening Note", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                }
            }

            if (entries.isEmpty()) {
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.CLEAR) {
                    Text(
                        text = "Your saved song notes live privately on this device. Capture thoughts tied to any track you love.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                }
            } else {
                entries.forEach { item ->
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.mood} • ${dateFmt.format(Date(item.createdAtMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = softAccent,
                                )
                                Text(
                                    text = item.songTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VansycColors.PureWhite,
                                )
                                Text(
                                    text = item.songArtist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VansycColors.SilverMist,
                                )
                            }
                            IconButton(onClick = { VansycJournalStore.deleteEntry(context, item.id) }) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Delete,
                                    contentDescription = "Delete Note",
                                    tint = VansycColors.MutedSilver,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VansycColors.PureWhite,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        }
    }
}

/**
 * Generates a high-resolution 1080×1920 (9:16) Liquid Glass Now-Playing Story Card PNG.
 */
object VansycNowPlayingCardRenderer {
    suspend fun renderTrackStoryCard(
        context: Context,
        title: String,
        artist: String,
        artworkUrl: String?,
        accentArgb: Int,
        softAccentArgb: Int,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bg =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            w.toFloat(),
                            h.toFloat(),
                            Color.rgb(14, 18, 28),
                            Color.rgb(8, 9, 12),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

            val glow =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.5f,
                            h * 0.42f,
                            w * 0.65f,
                            (accentArgb and 0x00FFFFFF) or (115 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)

            val artBmp =
                if (!artworkUrl.isNullOrBlank()) {
                    runCatching {
                        val req =
                            ImageRequest
                                .Builder(context)
                                .data(artworkUrl)
                                .size(760, 760)
                                .allowHardware(false)
                                .build()
                        val res = SingletonImageLoader.get(context).execute(req)
                        (res as? SuccessResult)?.image?.toBitmap()
                    }.getOrNull()
                } else {
                    null
                }

            val card = RectF(96f, 340f, w - 96f, 1520f)
            val cardPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            card.left,
                            card.top,
                            card.right,
                            card.bottom,
                            Color.argb(220, 31, 35, 46),
                            Color.argb(235, 11, 13, 19),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(card, 64f, 64f, cardPaint)

            val border =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = (softAccentArgb and 0x00FFFFFF) or (150 shl 24)
                }
            canvas.drawRoundRect(card, 64f, 64f, border)

            val artRect = RectF(168f, 418f, w - 168f, 418f + (w - 336f))
            val clipPath = Path().apply { addRoundRect(artRect, 48f, 48f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            if (artBmp != null) {
                canvas.drawBitmap(artBmp, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawRect(artRect, Paint().apply { color = accentArgb })
            }
            canvas.restore()

            val maxW = w - 336f
            val titlePaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 54f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            val safeTitle = TextUtils.ellipsize(title, titlePaint, maxW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeTitle, 168f, artRect.bottom + 94f, titlePaint)

            val artistPaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 36f
                }
            val safeArtist = TextUtils.ellipsize(artist, artistPaint, maxW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeArtist, 168f, artRect.bottom + 150f, artistPaint)

            // Stylized progress bar
            val barY = artRect.bottom + 206f
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            canvas.drawRoundRect(RectF(168f, barY, w - 168f, barY + 14f), 7f, 7f, track)
            canvas.drawRoundRect(RectF(168f, barY, 168f + maxW * 0.64f, barY + 14f), 7f, 7f, fill)

            val brandPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 38f
                    letterSpacing = 0.28f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            canvas.drawText("VANSYC", w * 0.5f, 1720f, brandPaint)

            val tagPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softAccentArgb
                    textSize = 26f
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("NOW PLAYING • LEOVAN STUDIO", w * 0.5f, 1768f, tagPaint)

            bmp
        }
}
