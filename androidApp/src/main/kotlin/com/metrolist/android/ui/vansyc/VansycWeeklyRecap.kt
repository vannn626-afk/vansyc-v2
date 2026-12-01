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
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color as ComposeColor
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
import kotlin.math.roundToInt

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

            // Fallback total time from song stats if recent events lack explicit playTimeMs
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

            val hasReal = recent.isNotEmpty() || topSongs.isNotEmpty()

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
                hasRealData = hasReal,
            )
        }
}

object VansycRecapStoryCardRenderer {
    suspend fun renderStoryBitmap(
        context: Context,
        recap: VansycWeeklyRecapData,
        accentArgb: Int,
        softAccentArgb: Int,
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

            // Obsidian deep base
            val bgPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            w.toFloat(),
                            h.toFloat(),
                            intArrayOf(Color.rgb(12, 16, 26), Color.rgb(8, 9, 12), Color.rgb(10, 18, 34)),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // Ambient liquid glow orbs
            val orb1 =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.18f,
                            h * 0.16f,
                            w * 0.65f,
                            (accentArgb and 0x00FFFFFF) or (95 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb1)

            val orb2 =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.86f,
                            h * 0.78f,
                            w * 0.60f,
                            (softAccentArgb and 0x00FFFFFF) or (75 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb2)

            // Load artwork bitmap if available
            val artUrl = recap.topSong?.thumbnailUrl ?: recap.topArtist?.thumbnailUrl
            val artBitmap =
                if (!artUrl.isNullOrBlank()) {
                    runCatching {
                        val req =
                            ImageRequest
                                .Builder(context)
                                .data(artUrl)
                                .size(480, 480)
                                .allowHardware(false)
                                .build()
                        val res = SingletonImageLoader.get(context).execute(req)
                        (res as? SuccessResult)?.image?.toBitmap()
                    }.getOrNull()
                } else {
                    null
                }

            // Header
            val labelPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softAccentArgb
                    textSize = 30f
                    letterSpacing = 0.24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            canvas.drawText("VANSYC WEEKLY RECAP", 84f, 176f, labelPaint)

            val titlePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 78f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            canvas.drawText("Your Week in Sound", 84f, 266f, titlePaint)

            val subPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 34f
                }
            canvas.drawText(recap.weekRangeLabel, 84f, 322f, subPaint)

            // Main Liquid Glass Panel
            val cardRect = RectF(72f, 390f, w - 72f, 1650f)
            val cardPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            Color.argb(215, 31, 35, 45),
                            Color.argb(225, 13, 15, 22),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

            val borderPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            intArrayOf(
                                Color.argb(120, 255, 255, 255),
                                (softAccentArgb and 0x00FFFFFF) or (150 shl 24),
                                Color.argb(40, 255, 255, 255),
                            ),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

            var cursorY = 470f
            val innerLeft = 128f
            val innerRight = w - 128f

            if (artBitmap != null) {
                val artSize = 310f
                val artLeft = (w - artSize) * 0.5f
                val artRect = RectF(artLeft, cursorY, artLeft + artSize, cursorY + artSize)
                val clipPath = Path().apply { addRoundRect(artRect, 40f, 40f, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(artBitmap, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
                cursorY += artSize + 62f
            } else {
                cursorY += 36f
            }

            if (showTime) {
                drawStatBlock(
                    canvas = canvas,
                    left = innerLeft,
                    right = innerRight,
                    top = cursorY,
                    label = "TOTAL LISTENING TIME",
                    value = formatRecapDuration(recap.totalListenMs),
                    detail = "${recap.tracksPlayed} tracks • ${recap.uniqueArtistsCount} artists",
                    accentArgb = softAccentArgb,
                )
                cursorY += 196f
            }

            if (showTopSong && recap.topSong != null) {
                drawStatBlock(
                    canvas = canvas,
                    left = innerLeft,
                    right = innerRight,
                    top = cursorY,
                    label = "TOP SONG",
                    value = recap.topSong.title,
                    detail = "${recap.topSong.artists} • ${recap.topSong.playCount} plays",
                    accentArgb = softAccentArgb,
                )
                cursorY += 196f
            }

            if (showTopArtist && recap.topArtist != null) {
                drawStatBlock(
                    canvas = canvas,
                    left = innerLeft,
                    right = innerRight,
                    top = cursorY,
                    label = "TOP ARTIST",
                    value = recap.topArtist.name,
                    detail = "${recap.topArtist.playCount} plays this week",
                    accentArgb = softAccentArgb,
                )
                cursorY += 196f
            }

            if (showRhythm) {
                drawStatBlock(
                    canvas = canvas,
                    left = innerLeft,
                    right = innerRight,
                    top = cursorY,
                    label = "LISTENING RHYTHM",
                    value = recap.peakTimeLabel,
                    detail = recap.topAlbumName?.let { "Top Album: $it" } ?: "Real local listening history",
                    accentArgb = softAccentArgb,
                )
            }

            // Footer branding
            val footerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 36f
                    letterSpacing = 0.28f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            canvas.drawText("VANSYC", w * 0.5f, 1780f, footerPaint)

            val studioPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 26f
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("Leovan Studio • Liquid Glass Music", w * 0.5f, 1826f, studioPaint)

            bmp
        }

    private fun drawStatBlock(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        label: String,
        value: String,
        detail: String,
        accentArgb: Int,
    ) {
        val box = RectF(left, top, right, top + 168f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(28, 255, 255, 255) }
        canvas.drawRoundRect(box, 28f, 28f, fill)

        val lPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentArgb
                textSize = 24f
                letterSpacing = 0.16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        canvas.drawText(label, left + 30f, top + 46f, lPaint)

        val maxW = (right - left) - 60f
        val vPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 44f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val ellipsizedVal = TextUtils.ellipsize(value, vPaint, maxW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedVal, left + 30f, top + 104f, vPaint)

        val dPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(191, 197, 209)
                textSize = 26f
            }
        val ellipsizedDetail = TextUtils.ellipsize(detail, dPaint, maxW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedDetail, left + 30f, top + 144f, dPaint)
    }
}

@Composable
fun VansycWeeklyRecapDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database: MusicDatabase = koinInject()
    val repository = remember(database) { PlayHistoryRepository(database, database.dao()) }
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val scope = rememberCoroutineScope()

    var recap by remember { mutableStateOf<VansycWeeklyRecapData?>(null) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var isExporting by remember { mutableStateOf(false) }

    // Customizable stats toggles for Story Card export
    var includeTime by remember { mutableStateOf(true) }
    var includeTopSong by remember { mutableStateOf(true) }
    var includeTopArtist by remember { mutableStateOf(true) }
    var includeRhythm by remember { mutableStateOf(true) }

    LaunchedEffect(repository) {
        recap = VansycWeeklyRecapCalculator.compute(repository)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        VansycAmbientBackdrop(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            accent = accent,
        ) {
            val data = recap
            if (data == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = softAccent)
                }
            } else if (!data.hasRealData) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "VANSYC WEEKLY RECAP",
                            style = MaterialTheme.typography.labelMedium,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("recap_close_empty")) {
                            Icon(MetrolistIcons.Outlined.Close, contentDescription = "Close", tint = VansycColors.PureWhite)
                        }
                    }

                    VansycGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        level = VansycGlassLevel.FLOATING,
                        contentPadding = 24.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.SsidChart,
                                contentDescription = "No Recap Data Yet",
                                tint = softAccent,
                                modifier = Modifier.size(52.dp),
                            )
                            Text(
                                text = "Not Enough Listening Data Yet",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = VansycColors.PureWhite,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Listen to songs across the week and Vansyc will automatically craft your real 7-day music story and shareable 9:16 recap card. No fake stats are ever generated.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VansycColors.SilverMist,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text("Back to Listening", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                val totalSlides = 5
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Story Progress Bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(totalSlides) { idx ->
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx <= slideIndex) softAccent else VansycColors.PureWhite.copy(alpha = 0.22f),
                                        ),
                            )
                        }
                    }

                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "VANSYC WEEKLY RECAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = softAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                            )
                            Text(
                                text = data.weekRangeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = VansycColors.SilverMist,
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("recap_close_button")) {
                            Icon(MetrolistIcons.Outlined.Close, contentDescription = "Close Recap", tint = VansycColors.PureWhite)
                        }
                    }

                    // Slide Body
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(targetState = slideIndex, label = "recap_slide") { current ->
                            when (current) {
                                0 -> RecapOverviewSlide(data, softAccent)
                                1 -> RecapTopSongSlide(data, softAccent)
                                2 -> RecapTopArtistAlbumSlide(data, softAccent)
                                3 -> RecapDailyRhythmSlide(data, accent, softAccent)
                                else ->
                                    RecapShareBuilderSlide(
                                        data = data,
                                        accent = accent,
                                        softAccent = softAccent,
                                        includeTime = includeTime,
                                        includeTopSong = includeTopSong,
                                        includeTopArtist = includeTopArtist,
                                        includeRhythm = includeRhythm,
                                        isExporting = isExporting,
                                        onToggleTime = { includeTime = !includeTime },
                                        onToggleTopSong = { includeTopSong = !includeTopSong },
                                        onToggleTopArtist = { includeTopArtist = !includeTopArtist },
                                        onToggleRhythm = { includeRhythm = !includeRhythm },
                                        onSavePng = {
                                            scope.launch {
                                                isExporting = true
                                                val savedUri =
                                                    runCatching {
                                                        val bmp =
                                                            VansycRecapStoryCardRenderer.renderStoryBitmap(
                                                                context = context,
                                                                recap = data,
                                                                accentArgb = studio.accentPreset.primaryArgb,
                                                                softAccentArgb = studio.accentPreset.softArgb,
                                                                showTime = includeTime,
                                                                showTopSong = includeTopSong,
                                                                showTopArtist = includeTopArtist,
                                                                showRhythm = includeRhythm,
                                                            )
                                                        PosterrCompositor.saveToGallery(
                                                            context = context,
                                                            bitmap = bmp,
                                                            filename = "VANSYC_WeeklyRecap_${System.currentTimeMillis()}.png",
                                                        )
                                                    }.getOrNull()
                                                isExporting = false
                                                Toast.makeText(
                                                    context,
                                                    if (savedUri != null) "Saved 9:16 Weekly Recap to Pictures/VANSYC" else "Could not save recap card",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                        onSharePng = {
                                            scope.launch {
                                                isExporting = true
                                                runCatching {
                                                    val bmp =
                                                        VansycRecapStoryCardRenderer.renderStoryBitmap(
                                                            context = context,
                                                            recap = data,
                                                            accentArgb = studio.accentPreset.primaryArgb,
                                                            softAccentArgb = studio.accentPreset.softArgb,
                                                            showTime = includeTime,
                                                            showTopSong = includeTopSong,
                                                            showTopArtist = includeTopArtist,
                                                            showRhythm = includeRhythm,
                                                        )
                                                    PosterrCompositor.sharePoster(context, bmp)
                                                }
                                                isExporting = false
                                            }
                                        },
                                    )
                            }
                        }
                    }

                    // Bottom Story Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (slideIndex > 0) slideIndex-- else onDismiss() },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_prev_slide"),
                        ) {
                            Text(if (slideIndex == 0) "Close" else "Previous", color = VansycColors.SilverMist)
                        }
                        Button(
                            onClick = { if (slideIndex < totalSlides - 1) slideIndex++ else onDismiss() },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_next_slide"),
                        ) {
                            Text(
                                text = if (slideIndex < totalSlides - 1) "Next" else "Done",
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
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
    softAccent: ComposeColor,
) {
    VansycGlassCard(
        modifier = Modifier.fillMaxWidth(),
        level = VansycGlassLevel.HIGHLIGHTED,
        contentPadding = 24.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            VansycLogoMark(modifier = Modifier.size(44.dp), tint = softAccent)
            Text(
                text = "Your Listening Total",
                style = MaterialTheme.typography.titleMedium,
                color = VansycColors.SilverMist,
            )
            Text(
                text = formatRecapDuration(data.totalListenMs),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = VansycColors.PureWhite,
            )
            VansycAmbientDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RecapMetricPill("Tracks Played", data.tracksPlayed.toString(), softAccent)
                RecapMetricPill("Artists", data.uniqueArtistsCount.toString(), softAccent)
                RecapMetricPill("Peak Vibe", data.peakTimeLabel.substringBefore(" "), softAccent)
            }
        }
    }
}

@Composable
private fun RecapTopSongSlide(
    data: VansycWeeklyRecapData,
    softAccent: ComposeColor,
) {
    val song = data.topSong
    VansycGlassCard(
        modifier = Modifier.fillMaxWidth(),
        level = VansycGlassLevel.FLOATING,
        contentPadding = 24.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "MOST PLAYED TRACK",
                style = MaterialTheme.typography.labelMedium,
                color = softAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
            if (song != null) {
                AsyncImage(
                    url = song.thumbnailUrl,
                    contentDescription = song.title,
                    modifier = Modifier.size(164.dp).clip(RoundedCornerShape(26.dp)),
                )
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artists,
                    style = MaterialTheme.typography.bodyLarge,
                    color = VansycColors.SilverMist,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${song.playCount} plays • ${formatRecapDuration(song.totalPlayTimeMs)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = softAccent,
                )
            } else {
                Text("Play a few full tracks to highlight your #1 song.", color = VansycColors.SilverMist)
            }
        }
    }
}

@Composable
private fun RecapTopArtistAlbumSlide(
    data: VansycWeeklyRecapData,
    softAccent: ComposeColor,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.HIGHLIGHTED,
            contentPadding = 22.dp,
        ) {
            Text("TOP ARTIST", style = MaterialTheme.typography.labelSmall, color = softAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AsyncImage(
                    url = data.topArtist?.thumbnailUrl,
                    contentDescription = data.topArtist?.name,
                    modifier = Modifier.size(64.dp).clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.topArtist?.name ?: "Exploring Artists",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VansycColors.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = data.topArtist?.let { "${it.playCount} plays this week" } ?: "Keep listening to reveal your top artist",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                }
            }
        }

        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.FROSTED,
            contentPadding = 22.dp,
        ) {
            Text("TOP ALBUM", style = MaterialTheme.typography.labelSmall, color = softAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = data.topAlbumName ?: "Singles & Mixes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = VansycColors.PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (data.topAlbumPlays > 0) {
                Text(
                    text = "${data.topAlbumPlays} tracks played",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
            }
        }
    }
}

@Composable
private fun RecapDailyRhythmSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
    softAccent: ComposeColor,
) {
    val maxMin = data.dailyStats.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
    VansycGlassCard(
        modifier = Modifier.fillMaxWidth(),
        level = VansycGlassLevel.FLOATING,
        contentPadding = 22.dp,
    ) {
        Text("DAILY RHYTHM", style = MaterialTheme.typography.labelSmall, color = softAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = data.peakTimeLabel,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = VansycColors.PureWhite,
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            data.dailyStats.forEach { day ->
                val ratio = (day.minutes.toFloat() / maxMin.toFloat()).coerceIn(0.08f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Text(
                        text = if (day.minutes > 0) "${day.minutes}m" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier =
                            Modifier
                                .width(24.dp)
                                .height((104f * ratio).dp.coerceAtLeast(8.dp))
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .background(Brush.verticalGradient(listOf(softAccent, accent))),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.PureWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapShareBuilderSlide(
    data: VansycWeeklyRecapData,
    accent: ComposeColor,
    softAccent: ComposeColor,
    includeTime: Boolean,
    includeTopSong: Boolean,
    includeTopArtist: Boolean,
    includeRhythm: Boolean,
    isExporting: Boolean,
    onToggleTime: () -> Unit,
    onToggleTopSong: () -> Unit,
    onToggleTopArtist: () -> Unit,
    onToggleRhythm: () -> Unit,
    onSavePng: () -> Unit,
    onSharePng: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.HIGHLIGHTED,
            contentPadding = 18.dp,
        ) {
            Text("STORY CARD 9:16 EXPORT", style = MaterialTheme.typography.labelSmall, color = softAccent, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Customize Your Recap Card",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = VansycColors.PureWhite,
            )
            Text(
                text = "Exports crisp 1080×1920 Liquid Glass PNG ready for Instagram, WhatsApp & TikTok Stories.",
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist,
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = includeTime, onClick = onToggleTime, label = { Text("Time") })
                FilterChip(selected = includeTopSong, onClick = onToggleTopSong, label = { Text("Top Song") })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = includeTopArtist, onClick = onToggleTopArtist, label = { Text("Top Artist") })
                FilterChip(selected = includeRhythm, onClick = onToggleRhythm, label = { Text("Rhythm") })
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "${data.weekRangeLabel} • ${formatRecapDuration(data.totalListenMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = softAccent,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                enabled = !isExporting,
                onClick = onSavePng,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_save_png"),
            ) {
                Text(if (isExporting) "Rendering..." else "Save 9:16 PNG", color = VansycColors.PureWhite)
            }
            Button(
                enabled = !isExporting,
                onClick = onSharePng,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("recap_share_png"),
            ) {
                Text("Share Story", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RecapMetricPill(
    label: String,
    value: String,
    softAccent: ComposeColor,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = softAccent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.SilverMist,
        )
    }
}

fun formatRecapDuration(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hrs > 0L -> "${hrs}h ${mins}m"
        totalMin > 0L -> "${totalMin} min"
        else -> "${(ms / 1000L).coerceAtLeast(0L)} sec"
    }
}
