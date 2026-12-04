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
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.android.data.HistoryArtistStat
import com.metrolist.android.data.HistorySongStat
import com.metrolist.android.data.PlayHistoryRepository
import com.metrolist.android.posterr.PosterrCompositor
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.graphics.Color as ComposeColor

enum class RecapStoryTheme(
    val label: String,
    val bgTop: ComposeColor,
    val bgBottom: ComposeColor,
    val bgTopArgb: Int,
    val bgBottomArgb: Int,
) {
    OBSIDIAN_GLASS(
        "Obsidian Glass",
        ComposeColor(0xFF0C101A),
        ComposeColor(0xFF08090C),
        Color.rgb(12, 16, 26),
        Color.rgb(8, 9, 12),
    ),
    CRYSTAL_BLUE(
        "Crystal Blue",
        ComposeColor(0xFF0F2552),
        ComposeColor(0xFF070C18),
        Color.rgb(15, 37, 82),
        Color.rgb(7, 12, 24),
    ),
    AURORA_FROST(
        "Aurora Frost",
        ComposeColor(0xFF1D1538),
        ComposeColor(0xFF081420),
        Color.rgb(29, 21, 56),
        Color.rgb(8, 20, 32),
    ),
    PURE_MINIMAL(
        "Pure Minimal",
        ComposeColor(0xFF121318),
        ComposeColor(0xFF060709),
        Color.rgb(18, 19, 24),
        Color.rgb(6, 7, 9),
    ),
}

private val RECAP_ACCENT_SWATCHES =
    listOf(
        ComposeColor(0xFF3B82F6) to Color.rgb(59, 130, 246),
        ComposeColor(0xFF38BDF8) to Color.rgb(56, 189, 248),
        ComposeColor(0xFFA78BFA) to Color.rgb(167, 139, 250),
        ComposeColor(0xFFF43F5E) to Color.rgb(244, 63, 94),
        ComposeColor(0xFFF59E0B) to Color.rgb(245, 158, 11),
        ComposeColor(0xFFFFFFFF) to Color.WHITE,
    )

data class VansycWeeklyDayStat(
    val dayLabel: String,
    val minutes: Int,
)

data class VansycWeeklyRecapData(
    val weekRangeLabel: String,
    val totalListenMs: Long,
    val tracksPlayed: Int,
    val uniqueArtistsCount: Int,
    val topSong: HistorySongStat?,
    val topArtist: HistoryArtistStat?,
    val topAlbumName: String?,
    val topAlbumPlays: Int,
    val dailyStats: List<VansycWeeklyDayStat>,
    val peakTimeLabel: String,
    val hasRealData: Boolean,
)

object VansycWeeklyRecapCalculator {
    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

    suspend fun compute(repository: PlayHistoryRepository): VansycWeeklyRecapData =
        withContext(Dispatchers.Default) {
            val nowMs = System.currentTimeMillis()
            val sinceMs = nowMs - SEVEN_DAYS_MS
            val tz = TimeZone.getDefault()
            val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault()).apply { timeZone = tz }
            val dayFmt = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = tz }
            val rangeLabel = "${dateFmt.format(Date(sinceMs))} – ${dateFmt.format(Date(nowMs))}"

            val recent =
                runCatching { repository.getRecentHistory(limit = 800) }
                    .getOrDefault(emptyList())
                    .filter { it.playedAt in sinceMs..nowMs }

            val topSongs =
                runCatching { repository.getMostPlayed(limit = 5, sinceMs = sinceMs, untilMs = nowMs) }
                    .getOrDefault(emptyList())

            val topArtists =
                runCatching { repository.getArtistStats(limit = 10, sinceMs = sinceMs, untilMs = nowMs) }
                    .getOrDefault(emptyList())

            var totalMs = 0L
            val dayBuckets = LinkedHashMap<String, Long>()
            val dayLabels = LinkedHashMap<String, String>()
            val cal = Calendar.getInstance(tz)
            for (offset in 6 downTo 0) {
                cal.timeInMillis = nowMs
                cal.add(Calendar.DAY_OF_YEAR, -offset)
                val key = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                dayBuckets[key] = 0L
                dayLabels[key] = dayFmt.format(cal.time)
            }

            var morningCount = 0
            var afternoonCount = 0
            var eveningCount = 0
            var nightCount = 0
            val albumCounts = HashMap<String, Int>()
            val uniqueArtists = HashSet<String>()

            recent.forEach { entry ->
                val rawMs = entry.playTimeMs ?: ((entry.duration ?: 0L) * 1000L).coerceAtMost(240_000L)
                val safeMs = rawMs.coerceIn(0L, 1_800_000L)
                totalMs += safeMs

                cal.timeInMillis = entry.playedAt
                val key = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                if (dayBuckets.containsKey(key)) {
                    dayBuckets[key] = (dayBuckets[key] ?: 0L) + safeMs
                }

                when (cal.get(Calendar.HOUR_OF_DAY)) {
                    in 5..11 -> morningCount++
                    in 12..16 -> afternoonCount++
                    in 17..21 -> eveningCount++
                    else -> nightCount++
                }

                entry.album?.trim()?.takeIf { it.isNotBlank() }?.let { album ->
                    albumCounts[album] = (albumCounts[album] ?: 0) + 1
                }
                entry.artists
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { uniqueArtists.add(it) }
            }

            if (totalMs == 0L && topSongs.isNotEmpty()) {
                totalMs = topSongs.sumOf { it.totalPlayTimeMs }
            }

            val topAlbumEntry = albumCounts.maxByOrNull { it.value }
            val peakLabel =
                when (maxOf(morningCount, afternoonCount, eveningCount, nightCount)) {
                    0 -> "No pattern yet"
                    nightCount -> "Late Night Explorer"
                    eveningCount -> "Evening Flow"
                    afternoonCount -> "Afternoon Groove"
                    else -> "Morning Listener"
                }

            val dailyList =
                dayBuckets.entries.map { (k, ms) ->
                    VansycWeeklyDayStat(
                        dayLabel = dayLabels[k] ?: "",
                        minutes = (ms / 60_000L).toInt(),
                    )
                }

            VansycWeeklyRecapData(
                weekRangeLabel = rangeLabel,
                totalListenMs = totalMs,
                tracksPlayed = recent.size.coerceAtLeast(topSongs.sumOf { it.playCount }),
                uniqueArtistsCount = uniqueArtists.size.coerceAtLeast(topArtists.size),
                topSong = topSongs.firstOrNull(),
                topArtist = topArtists.firstOrNull(),
                topAlbumName = topAlbumEntry?.key ?: topSongs.firstOrNull()?.album,
                topAlbumPlays = topAlbumEntry?.value ?: (topSongs.firstOrNull()?.playCount ?: 0),
                dailyStats = dailyList,
                peakTimeLabel = peakLabel,
                hasRealData = recent.isNotEmpty() || topSongs.isNotEmpty(),
            )
        }
}

object VansycRecapStoryCardRenderer {
    suspend fun renderStoryBitmap(
        context: Context,
        recap: VansycWeeklyRecapData,
        theme: RecapStoryTheme,
        accentArgb: Int,
        showTime: Boolean,
        showTopSong: Boolean,
        showTopArtist: Boolean,
        showRhythm: Boolean,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            w.toFloat(),
                            h.toFloat(),
                            intArrayOf(theme.bgTopArgb, theme.bgBottomArgb),
                            floatArrayOf(0f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            val bloom =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.25f,
                            h * 0.2f,
                            w * 0.7f,
                            (accentArgb and 0x00FFFFFF) or (95 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bloom)

            val headerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentArgb
                    textSize = 36f
                    letterSpacing = 0.22f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC WEEKLY RECAP", w * 0.5f, 165f, headerPaint)

            val subPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 34f
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText(recap.weekRangeLabel, w * 0.5f, 222f, subPaint)

            var cursorY = 310f
            val cardLeft = 84f
            val cardRight = w - 84f

            fun drawGlassSection(
                top: Float,
                height: Float,
            ): RectF {
                val r = RectF(cardLeft, top, cardRight, top + height)
                val p =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader =
                            LinearGradient(
                                r.left,
                                r.top,
                                r.right,
                                r.bottom,
                                Color.argb(190, 30, 34, 46),
                                Color.argb(215, 11, 13, 20),
                                Shader.TileMode.CLAMP,
                            )
                    }
                val b =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        color = Color.argb(95, 255, 255, 255)
                    }
                canvas.drawRoundRect(r, 42f, 42f, p)
                canvas.drawRoundRect(r, 42f, 42f, b)
                return r
            }

            val labelP =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentArgb
                    textSize = 28f
                    letterSpacing = 0.16f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            val titleP =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 54f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            val bodyP =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 34f
                }

            if (showTime) {
                val r = drawGlassSection(cursorY, 270f)
                val mins = (recap.totalListenMs / 60_000L).toInt()
                val timeLabel = if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
                canvas.drawText("TOTAL LISTENING", r.left + 44f, r.top + 74f, labelP)
                canvas.drawText(timeLabel, r.left + 44f, r.top + 162f, titleP)
                canvas.drawText("${recap.tracksPlayed} tracks • ${recap.uniqueArtistsCount} artists", r.left + 44f, r.top + 220f, bodyP)
                cursorY = r.bottom + 36f
            }

            if (showTopSong && recap.topSong != null) {
                val song = recap.topSong
                val r = drawGlassSection(cursorY, 290f)
                val artBmp =
                    song.thumbnailUrl?.let { url ->
                        runCatching {
                            val req = ImageRequest.Builder(context).data(url).size(240, 240).allowHardware(false).build()
                            (SingletonImageLoader.get(context).execute(req) as? SuccessResult)?.image?.toBitmap()
                        }.getOrNull()
                    }
                val textStart =
                    if (artBmp != null) {
                        val artRect = RectF(r.left + 38f, r.top + 52f, r.left + 224f, r.top + 238f)
                        canvas.drawBitmap(artBmp, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                        r.left + 260f
                    } else {
                        r.left + 44f
                    }
                val maxW = r.right - textStart - 36f
                canvas.drawText("TOP TRACK", textStart, r.top + 88f, labelP)
                canvas.drawText(TextUtils.ellipsize(song.title, titleP, maxW, TextUtils.TruncateAt.END).toString(), textStart, r.top + 162f, titleP)
                canvas.drawText(
                    TextUtils.ellipsize("${song.artists} • ${song.playCount} plays", bodyP, maxW, TextUtils.TruncateAt.END).toString(),
                    textStart,
                    r.top + 218f,
                    bodyP,
                )
                cursorY = r.bottom + 36f
            }

            if (showTopArtist && recap.topArtist != null) {
                val artist = recap.topArtist
                val r = drawGlassSection(cursorY, 240f)
                canvas.drawText("TOP ARTIST", r.left + 44f, r.top + 74f, labelP)
                canvas.drawText(
                    TextUtils.ellipsize(artist.name, titleP, r.width() - 88f, TextUtils.TruncateAt.END).toString(),
                    r.left + 44f,
                    r.top + 150f,
                    titleP,
                )
                canvas.drawText("${artist.playCount} plays this week", r.left + 44f, r.top + 204f, bodyP)
                cursorY = r.bottom + 36f
            }

            if (showRhythm) {
                val r = drawGlassSection(cursorY, 230f)
                canvas.drawText("LISTENING RHYTHM", r.left + 44f, r.top + 74f, labelP)
                canvas.drawText(recap.peakTimeLabel, r.left + 44f, r.top + 150f, titleP)
                canvas.drawText(recap.topAlbumName?.let { "Top Album: $it" } ?: "Real local play history", r.left + 44f, r.top + 202f, bodyP)
            }

            val footerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 255, 255, 255)
                    textSize = 32f
                    letterSpacing = 0.22f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC • LEOVAN STUDIO", w * 0.5f, h - 108f, footerPaint)
            bmp
        }
}

/**
 * VANSYC Weekly Recap 3.0:
 * Swipeable full-screen HorizontalPager stories, 4 story themes, custom accent colors,
 * stat visibility toggles, and real 9:16 PNG export & share.
 */
@Composable
fun VansycWeeklyRecapDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val repository = remember(database) { PlayHistoryRepository(database, database.dao()) }

    var recap by remember { mutableStateOf<VansycWeeklyRecapData?>(null) }
    var selectedTheme by remember { mutableStateOf(RecapStoryTheme.OBSIDIAN_GLASS) }
    var selectedAccentIdx by remember { mutableIntStateOf(0) }
    var showTime by remember { mutableStateOf(true) }
    var showTopSong by remember { mutableStateOf(true) }
    var showTopArtist by remember { mutableStateOf(true) }
    var showRhythm by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    val activeAccent = RECAP_ACCENT_SWATCHES[selectedAccentIdx].first
    val activeAccentArgb = RECAP_ACCENT_SWATCHES[selectedAccentIdx].second
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })

    LaunchedEffect(repository) {
        recap = VansycWeeklyRecapCalculator.compute(repository)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(selectedTheme.bgTop, selectedTheme.bgBottom)))
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Top Story Progress Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(5) { idx ->
                        val active = idx <= pagerState.currentPage
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(if (active) activeAccent else ComposeColor.White.copy(alpha = 0.22f))
                                    .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                        )
                    }
                }

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "WEEKLY RECAP 3.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        )
                        Text(
                            text = recap?.weekRangeLabel ?: "Calculating week...",
                            style = MaterialTheme.typography.titleMedium,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("recap_close_button")) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Close,
                            contentDescription = "Close Weekly Recap",
                            tint = VansycColors.PureWhite,
                        )
                    }
                }

                val data = recap
                if (data == null) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = activeAccent)
                    }
                } else {
                    // Swipeable 5-Slide Story Pager
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth().testTag("recap_story_pager"),
                    ) { page ->
                        when (page) {
                            0 -> RecapOverviewSlide(data, activeAccent)
                            1 -> RecapTopSongSlide(data, activeAccent)
                            2 -> RecapTopArtistSlide(data, activeAccent)
                            3 -> RecapRhythmSlide(data, activeAccent)
                            else ->
                                RecapCustomizeExportSlide(
                                    data = data,
                                    selectedTheme = selectedTheme,
                                    selectedAccentIdx = selectedAccentIdx,
                                    showTime = showTime,
                                    showTopSong = showTopSong,
                                    showTopArtist = showTopArtist,
                                    showRhythm = showRhythm,
                                    isExporting = isExporting,
                                    onSelectTheme = { selectedTheme = it },
                                    onSelectAccent = { selectedAccentIdx = it },
                                    onToggleTime = { showTime = !showTime },
                                    onToggleTopSong = { showTopSong = !showTopSong },
                                    onToggleTopArtist = { showTopArtist = !showTopArtist },
                                    onToggleRhythm = { showRhythm = !showRhythm },
                                    onShare = {
                                        scope.launch {
                                            isExporting = true
                                            runCatching {
                                                val bmp =
                                                    VansycRecapStoryCardRenderer.renderStoryBitmap(
                                                        context = context,
                                                        recap = data,
                                                        theme = selectedTheme,
                                                        accentArgb = activeAccentArgb,
                                                        showTime = showTime,
                                                        showTopSong = showTopSong,
                                                        showTopArtist = showTopArtist,
                                                        showRhythm = showRhythm,
                                                    )
                                                PosterrCompositor.sharePoster(context, bmp)
                                            }
                                            isExporting = false
                                        }
                                    },
                                    onSave = {
                                        scope.launch {
                                            isExporting = true
                                            runCatching {
                                                val bmp =
                                                    VansycRecapStoryCardRenderer.renderStoryBitmap(
                                                        context = context,
                                                        recap = data,
                                                        theme = selectedTheme,
                                                        accentArgb = activeAccentArgb,
                                                        showTime = showTime,
                                                        showTopSong = showTopSong,
                                                        showTopArtist = showTopArtist,
                                                        showRhythm = showRhythm,
                                                    )
                                                PosterrCompositor.saveToGallery(context, bmp, "VANSYC_Recap_${System.currentTimeMillis()}.png")
                                                Toast.makeText(context, "Saved 9:16 Weekly Recap to Gallery", Toast.LENGTH_SHORT).show()
                                            }
                                            isExporting = false
                                        }
                                    },
                                )
                        }
                    }

                    // Bottom Pager Navigation Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            enabled = pagerState.currentPage > 0,
                            onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Previous", color = VansycColors.PureWhite)
                        }
                        Text(
                            text = "${pagerState.currentPage + 1} / 5 • Swipe",
                            style = MaterialTheme.typography.labelSmall,
                            color = VansycColors.SilverMist,
                        )
                        Button(
                            onClick = {
                                if (pagerState.currentPage < 4) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                } else {
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = if (pagerState.currentPage < 4) "Next" else "Done",
                                color = if (activeAccent == ComposeColor.White) VansycColors.ObsidianBlack else VansycColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapOverviewSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
) {
    val totalMins = (data.totalListenMs / 60_000L).toInt()
    val formatted = if (totalMins >= 60) "${totalMins / 60}h ${totalMins % 60}m" else "${totalMins}m"
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.HIGHLIGHTED, contentPadding = 24.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("YOUR SOUND THIS WEEK", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(formatted, style = MaterialTheme.typography.displayLarge, color = VansycColors.PureWhite, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = if (data.hasRealData) "${data.tracksPlayed} tracks across ${data.uniqueArtistsCount} artists" else "Listen to music in VANSYC to build your weekly listening recap.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VansycColors.SilverMist,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RecapTopSongSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
) {
    val song = data.topSong
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.HIGHLIGHTED, contentPadding = 24.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("MOST PLAYED TRACK", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                if (song != null) {
                    AsyncImage(
                        url = song.thumbnailUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(180.dp).clip(RoundedCornerShape(24.dp)),
                    )
                    Text(song.title, style = MaterialTheme.typography.headlineSmall, color = VansycColors.PureWhite, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${song.artists} • ${song.playCount} plays", style = MaterialTheme.typography.bodyMedium, color = VansycColors.SilverMist, textAlign = TextAlign.Center)
                } else {
                    Text("No top track recorded yet this week.", style = MaterialTheme.typography.bodyMedium, color = VansycColors.SilverMist, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun RecapTopArtistSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
) {
    val artist = data.topArtist
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.HIGHLIGHTED, contentPadding = 24.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TOP ARTIST OF THE WEEK", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(
                    text = artist?.name ?: "No Artist Yet",
                    style = MaterialTheme.typography.displaySmall,
                    color = VansycColors.PureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (artist != null) "${artist.playCount} plays • Top album: ${data.topAlbumName ?: "Various"}" else "Play your favorite artists to unlock this slide.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VansycColors.SilverMist,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RecapRhythmSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
) {
    val maxMins = data.dailyStats.maxOfOrNull { it.minutes }?.coerceAtLeast(10) ?: 10
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.HIGHLIGHTED, contentPadding = 22.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("LISTENING RHYTHM", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(data.peakTimeLabel, style = MaterialTheme.typography.headlineMedium, color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    data.dailyStats.forEach { day ->
                        val frac = (day.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("${day.minutes}m", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = VansycColors.SilverMist)
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier =
                                    Modifier
                                        .size(width = 18.dp, height = (84f * frac).dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = if (day.minutes > 0) 0.9f else 0.2f)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(day.dayLabel.take(3), style = MaterialTheme.typography.labelSmall, color = VansycColors.PureWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapCustomizeExportSlide(
    data: VansycWeeklyRecapData,
    selectedTheme: RecapStoryTheme,
    selectedAccentIdx: Int,
    showTime: Boolean,
    showTopSong: Boolean,
    showTopArtist: Boolean,
    showRhythm: Boolean,
    isExporting: Boolean,
    onSelectTheme: (RecapStoryTheme) -> Unit,
    onSelectAccent: (Int) -> Unit,
    onToggleTime: () -> Unit,
    onToggleTopSong: () -> Unit,
    onToggleTopArtist: () -> Unit,
    onToggleRhythm: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    val activeAccent = RECAP_ACCENT_SWATCHES[selectedAccentIdx].first
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FLOATING, contentPadding = 16.dp) {
            Text("STORY THEME", style = MaterialTheme.typography.labelSmall, color = activeAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecapStoryTheme.entries.forEach { theme ->
                    val isSelected = selectedTheme == theme
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTheme(theme) },
                        label = { Text(theme.label) },
                        shape = CircleShape,
                        colors = vansycFilterChipColors(accent = activeAccent, softAccent = activeAccent),
                        border = vansycFilterChipBorder(selected = isSelected, softAccent = activeAccent),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("ACCENT COLOR", style = MaterialTheme.typography.labelSmall, color = VansycColors.SilverMist, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RECAP_ACCENT_SWATCHES.forEachIndexed { idx, (col, _) ->
                    Box(
                        modifier =
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (idx == selectedAccentIdx) 2.5.dp else 1.dp,
                                    color = if (idx == selectedAccentIdx) VansycColors.PureWhite else ComposeColor.White.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                ).clickable { onSelectAccent(idx) },
                    )
                }
            }
        }

        VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED, contentPadding = 16.dp) {
            Text("VISIBLE STATS ON EXPORT", style = MaterialTheme.typography.labelSmall, color = activeAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showTime,
                    onClick = onToggleTime,
                    label = { Text("Listen Time") },
                    shape = CircleShape,
                    colors = vansycFilterChipColors(accent = activeAccent, softAccent = activeAccent),
                    border = vansycFilterChipBorder(selected = showTime, softAccent = activeAccent),
                )
                FilterChip(
                    selected = showTopSong,
                    onClick = onToggleTopSong,
                    label = { Text("Top Track") },
                    shape = CircleShape,
                    colors = vansycFilterChipColors(accent = activeAccent, softAccent = activeAccent),
                    border = vansycFilterChipBorder(selected = showTopSong, softAccent = activeAccent),
                )
                FilterChip(
                    selected = showTopArtist,
                    onClick = onToggleTopArtist,
                    label = { Text("Top Artist") },
                    shape = CircleShape,
                    colors = vansycFilterChipColors(accent = activeAccent, softAccent = activeAccent),
                    border = vansycFilterChipBorder(selected = showTopArtist, softAccent = activeAccent),
                )
                FilterChip(
                    selected = showRhythm,
                    onClick = onToggleRhythm,
                    label = { Text("Rhythm") },
                    shape = CircleShape,
                    colors = vansycFilterChipColors(accent = activeAccent, softAccent = activeAccent),
                    border = vansycFilterChipBorder(selected = showRhythm, softAccent = activeAccent),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                enabled = !isExporting,
                onClick = onShare,
                colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_share_story"),
            ) {
                Text(
                    text = if (isExporting) "Rendering..." else "Share 9:16 Story",
                    color = if (activeAccent == ComposeColor.White) VansycColors.ObsidianBlack else VansycColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                enabled = !isExporting,
                onClick = onSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_save_story"),
            ) {
                Text("Save PNG", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            text = "Week: ${data.weekRangeLabel} • Computed strictly from real on-device play history.",
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.SilverMist,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
