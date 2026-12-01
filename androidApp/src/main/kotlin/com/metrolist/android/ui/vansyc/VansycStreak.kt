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
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.data.PlayHistoryRepository
import com.metrolist.android.posterr.PosterrCompositor
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.ui.theme.LocalVansycMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color as ComposeColor

data class VansycStreakMilestone(
    val days: Int,
    val title: String,
    val subtitle: String,
    val outerColor: ComposeColor,
    val coreColor: ComposeColor,
)

val VANSYC_STREAK_MILESTONES =
    listOf(
        VansycStreakMilestone(1, "First Spark", "Day 1 Ignition", ComposeColor(0xFF60A5FA), ComposeColor(0xFFFFFFFF)),
        VansycStreakMilestone(3, "Steady Rhythm", "3-Day Flow", ComposeColor(0xFF3B82F6), ComposeColor(0xFF93C5FD)),
        VansycStreakMilestone(7, "Weekly Flame", "7-Day Dedication", ComposeColor(0xFF38BDF8), ComposeColor(0xFFE0F2FE)),
        VansycStreakMilestone(14, "Sonic Pulse", "14-Day Momentum", ComposeColor(0xFFF59E0B), ComposeColor(0xFFFEF3C7)),
        VansycStreakMilestone(30, "Monthly Blaze", "30-Day Mastery", ComposeColor(0xFFF97316), ComposeColor(0xFFFDE68A)),
        VansycStreakMilestone(60, "Supernova", "60-Day Aura", ComposeColor(0xFFEC4899), ComposeColor(0xFFFBCFE8)),
        VansycStreakMilestone(100, "Obsidian Legend", "100-Day Icon", ComposeColor(0xFF818CF8), ComposeColor(0xFFFFFFFF)),
    )

data class VansycStreakDayCell(
    val dayNumber: Int,
    val minutes: Int,
    val goalReached: Boolean,
    val isToday: Boolean,
)

data class VansycStreakSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val todayMinutes: Int,
    val dailyGoalMinutes: Int,
    val todayGoalReached: Boolean,
    val activeDaysLast30: Int,
    val calendarCells: List<VansycStreakDayCell>,
    val currentMilestone: VansycStreakMilestone?,
    val nextMilestone: VansycStreakMilestone?,
)

object VansycStreakPreferences {
    private const val PREFS_NAME = "vansyc_streak_prefs"
    private const val KEY_GOAL_MINUTES = "streak_daily_goal_minutes"
    private const val KEY_BEST_STREAK = "streak_best_days"
    private const val KEY_LAST_CURRENT = "streak_last_current_days"

    fun getDailyGoalMinutes(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_GOAL_MINUTES, 20)
            .coerceIn(5, 120)

    fun setDailyGoalMinutes(
        context: Context,
        minutes: Int,
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_GOAL_MINUTES, minutes.coerceIn(5, 120))
            .apply()
    }

    fun getPersistedBestStreak(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_BEST_STREAK, 0)

    fun persistSnapshot(
        context: Context,
        current: Int,
        best: Int,
    ) {
        val prevBest = getPersistedBestStreak(context)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_CURRENT, current)
            .putInt(KEY_BEST_STREAK, maxOf(prevBest, best))
            .apply()
    }
}

/**
 * Computes genuine listening streaks from real [PlayHistoryRepository] events using the device's
 * local timezone with anti-cheat filtering (<20s skips ignored, duplicate bursts deduplicated).
 */
object VansycStreakEngine {
    private const val MIN_VALID_PLAY_MS = 20_000L
    private const val DEDUPE_WINDOW_MS = 10_000L
    private const val MAX_EVENT_CAP_MS = 1_800_000L

    suspend fun compute(
        context: Context,
        repository: PlayHistoryRepository,
    ): VansycStreakSummary =
        withContext(Dispatchers.Default) {
            val goalMinutes = VansycStreakPreferences.getDailyGoalMinutes(context)
            val goalMs = goalMinutes * 60_000L
            val tz = TimeZone.getDefault()
            val history =
                runCatching { repository.getRecentHistory(limit = 1200) }
                    .getOrDefault(emptyList())
                    .sortedBy { it.playedAt }

            // Anti-cheat deduplication + minimum 20s listening validation
            val dayMsMap = HashMap<Long, Long>()
            val lastSeenBySong = HashMap<String, Long>()
            val cal = Calendar.getInstance(tz)

            history.forEach { entry ->
                val rawMs = entry.playTimeMs ?: ((entry.duration ?: 0L) * 1000L).coerceAtMost(240_000L)
                if (rawMs < MIN_VALID_PLAY_MS) return@forEach
                val prevAt = lastSeenBySong[entry.songId]
                if (prevAt != null && (entry.playedAt - prevAt) < DEDUPE_WINDOW_MS) return@forEach
                lastSeenBySong[entry.songId] = entry.playedAt

                val maxReasonable = maxOf((entry.duration ?: 0L) * 1000L, 300_000L).coerceAtMost(MAX_EVENT_CAP_MS)
                val safeMs = rawMs.coerceAtMost(maxReasonable)

                val dayIndex = toLocalDayIndex(entry.playedAt, tz, cal)
                dayMsMap[dayIndex] = (dayMsMap[dayIndex] ?: 0L) + safeMs
            }

            val todayIndex = toLocalDayIndex(System.currentTimeMillis(), tz, cal)
            val todayMs = dayMsMap[todayIndex] ?: 0L
            val todayMinutes = (todayMs / 60_000L).toInt()
            val todayGoalReached = todayMs >= goalMs

            // Current consecutive streak: starts from today if reached, else yesterday (grace window while today is still in progress)
            var currentStreak = 0
            var probeDay = if (todayGoalReached) todayIndex else todayIndex - 1
            while ((dayMsMap[probeDay] ?: 0L) >= goalMs) {
                currentStreak++
                probeDay--
            }

            // Compute longest streak across loaded history
            val qualifiedDays = dayMsMap.filterValues { it >= goalMs }.keys.sorted()
            var maxObserved = 0
            var run = 0
            var prevDay: Long? = null
            qualifiedDays.forEach { day ->
                if (prevDay != null && day == prevDay!! + 1L) {
                    run++
                } else {
                    run = 1
                }
                if (run > maxObserved) maxObserved = run
                prevDay = day
            }

            val persistedBest = VansycStreakPreferences.getPersistedBestStreak(context)
            val longest = maxOf(currentStreak, maxObserved, persistedBest)
            VansycStreakPreferences.persistSnapshot(context, currentStreak, longest)

            // 30-day calendar heatmap
            val cells = ArrayList<VansycStreakDayCell>(30)
            var activeIn30 = 0
            for (offset in 29 downTo 0) {
                cal.timeInMillis = System.currentTimeMillis()
                cal.add(Calendar.DAY_OF_YEAR, -offset)
                val dayIdx = toLocalDayIndex(cal.timeInMillis, tz, Calendar.getInstance(tz))
                val ms = dayMsMap[dayIdx] ?: 0L
                val reached = ms >= goalMs
                if (reached) activeIn30++
                cells.add(
                    VansycStreakDayCell(
                        dayNumber = cal.get(Calendar.DAY_OF_MONTH),
                        minutes = (ms / 60_000L).toInt(),
                        goalReached = reached,
                        isToday = offset == 0,
                    ),
                )
            }

            val currentMilestone = VANSYC_STREAK_MILESTONES.lastOrNull { currentStreak >= it.days }
            val nextMilestone = VANSYC_STREAK_MILESTONES.firstOrNull { currentStreak < it.days }

            VansycStreakSummary(
                currentStreakDays = currentStreak,
                longestStreakDays = longest,
                todayMinutes = todayMinutes,
                dailyGoalMinutes = goalMinutes,
                todayGoalReached = todayGoalReached,
                activeDaysLast30 = activeIn30,
                calendarCells = cells,
                currentMilestone = currentMilestone,
                nextMilestone = nextMilestone,
            )
        }

    private fun toLocalDayIndex(
        epochMs: Long,
        tz: TimeZone,
        cal: Calendar,
    ): Long {
        cal.timeZone = tz
        cal.timeInMillis = epochMs
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return (cal.timeInMillis + tz.getOffset(cal.timeInMillis)) / 86_400_000L
    }
}

/**
 * Custom animated Canvas flame that visibly evolves across the 7 Vansyc Streak milestones.
 */
@Composable
fun VansycStreakFlame(
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    val motion = LocalVansycMotion.current
    val studio = rememberVansycStudioConfig()
    val reduced = motion.reducedMotion || studio.reducedMotionOverride
    val milestone = VANSYC_STREAK_MILESTONES.lastOrNull { streakDays >= it.days }
    val outer = milestone?.outerColor ?: VansycColors.MutedSilver
    val core = milestone?.coreColor ?: VansycColors.SilverMist
    val tier = VANSYC_STREAK_MILESTONES.indexOf(milestone).coerceAtLeast(0)

    val phase =
        if (reduced || streakDays <= 0) {
            0.5f
        } else {
            val transition = rememberInfiniteTransition(label = "vansyc_flame")
            val animated by transition.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
                label = "flame_phase",
            )
            animated
        }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val pulse = if (streakDays > 0) 1f + 0.05f * sin(phase) else 0.86f
        val sway = if (streakDays > 0) w * 0.04f * cos(phase) else 0f

        // Halo glow
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(outer.copy(alpha = if (streakDays > 0) 0.42f else 0.14f), ComposeColor.Transparent),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.52f * pulse,
                ),
            radius = minOf(w, h) * 0.52f * pulse,
            center = Offset(cx, cy),
        )

        // Outer flame silhouette
        val outerPath =
            Path().apply {
                moveTo(cx, h * 0.88f)
                cubicTo(
                    w * 0.16f,
                    h * 0.78f,
                    w * 0.18f,
                    h * 0.42f,
                    cx + sway,
                    h * (0.14f - tier * 0.01f),
                )
                cubicTo(
                    w * 0.82f,
                    h * 0.42f,
                    w * 0.84f,
                    h * 0.78f,
                    cx,
                    h * 0.88f,
                )
                close()
            }
        drawPath(
            path = outerPath,
            brush = Brush.verticalGradient(listOf(core, outer, outer.copy(alpha = 0.75f))),
        )

        // Inner bright core
        val innerPath =
            Path().apply {
                moveTo(cx, h * 0.84f)
                cubicTo(
                    w * 0.32f,
                    h * 0.76f,
                    w * 0.34f,
                    h * 0.52f,
                    cx - sway * 0.5f,
                    h * 0.38f,
                )
                cubicTo(
                    w * 0.66f,
                    h * 0.52f,
                    w * 0.68f,
                    h * 0.76f,
                    cx,
                    h * 0.84f,
                )
                close()
            }
        drawPath(
            path = innerPath,
            brush = Brush.verticalGradient(listOf(ComposeColor.White, core)),
        )

        // Orbiting embers for higher milestones (7+ days)
        if (streakDays >= 7) {
            val sparkCount = (2 + tier).coerceAtMost(6)
            for (i in 0 until sparkCount) {
                val angle = phase + (i * (2.0 * PI / sparkCount)).toFloat()
                val sx = cx + cos(angle) * w * 0.34f
                val sy = cy - h * 0.12f + sin(angle * 1.4f) * h * 0.18f
                drawCircle(
                    color = core.copy(alpha = 0.85f),
                    radius = (2.5f + (i % 2) * 1.5f).dp.toPx(),
                    center = Offset(sx, sy),
                )
            }
        }
    }
}

object VansycStreakStoryCardRenderer {
    suspend fun renderMilestoneCard(
        summary: VansycStreakSummary,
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
                            Color.rgb(12, 16, 26),
                            Color.rgb(8, 9, 12),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

            val halo =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.5f,
                            h * 0.36f,
                            w * 0.58f,
                            (accentArgb and 0x00FFFFFF) or (115 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), halo)

            val card = RectF(84f, 340f, w - 84f, 1580f)
            val cardPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            card.left,
                            card.top,
                            card.right,
                            card.bottom,
                            Color.argb(215, 31, 35, 45),
                            Color.argb(230, 11, 13, 19),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(card, 56f, 56f, cardPaint)

            val stroke =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = (softAccentArgb and 0x00FFFFFF) or (140 shl 24)
                }
            canvas.drawRoundRect(card, 56f, 56f, stroke)

            val centerText =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }

            centerText.color = softAccentArgb
            centerText.textSize = 32f
            centerText.letterSpacing = 0.22f
            canvas.drawText("VANSYC LISTENING STREAK", w * 0.5f, 470f, centerText)

            centerText.color = Color.WHITE
            centerText.textSize = 230f
            centerText.letterSpacing = 0f
            canvas.drawText(summary.currentStreakDays.toString(), w * 0.5f, 790f, centerText)

            centerText.color = Color.rgb(191, 197, 209)
            centerText.textSize = 48f
            val dayWord = if (summary.currentStreakDays == 1) "DAY STREAK" else "DAYS STREAK"
            canvas.drawText(dayWord, w * 0.5f, 880f, centerText)

            centerText.color = softAccentArgb
            centerText.textSize = 42f
            canvas.drawText(
                summary.currentMilestone?.title ?: "Daily Music Ritual",
                w * 0.5f,
                1020f,
                centerText,
            )

            centerText.color = Color.WHITE
            centerText.textSize = 34f
            canvas.drawText(
                "Best: ${summary.longestStreakDays} days  •  Goal: ${summary.dailyGoalMinutes} min/day",
                w * 0.5f,
                1170f,
                centerText,
            )

            centerText.color = Color.rgb(191, 197, 209)
            centerText.textSize = 30f
            canvas.drawText(
                "${summary.activeDaysLast30} active days in the last 30 days",
                w * 0.5f,
                1240f,
                centerText,
            )

            centerText.color = Color.WHITE
            centerText.textSize = 38f
            centerText.letterSpacing = 0.28f
            canvas.drawText("VANSYC", w * 0.5f, 1740f, centerText)

            centerText.color = Color.rgb(191, 197, 209)
            centerText.textSize = 26f
            centerText.letterSpacing = 0.04f
            canvas.drawText("Leovan Studio • Liquid Glass Music", w * 0.5f, 1790f, centerText)

            bmp
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycStreakSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val database: MusicDatabase = koinInject()
    val repository = remember(database) { PlayHistoryRepository(database, database.dao()) }
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val scope = rememberCoroutineScope()

    var goalMinutes by remember { mutableIntStateOf(VansycStreakPreferences.getDailyGoalMinutes(context)) }
    var summary by remember { mutableStateOf<VansycStreakSummary?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(repository, goalMinutes) {
        summary = VansycStreakEngine.compute(context, repository)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        val data = summary
        if (data == null) {
            Box(
                modifier = Modifier.fillMaxWidth().height(260.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = softAccent)
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Animated Flame + Streak Counter
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = VansycGlassLevel.HIGHLIGHTED,
                    contentPadding = 20.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "VANSYC STREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        )
                        VansycStreakFlame(
                            streakDays = data.currentStreakDays,
                            modifier = Modifier.size(96.dp),
                        )
                        Text(
                            text = "${data.currentStreakDays} ${if (data.currentStreakDays == 1) "Day" else "Days"}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = VansycColors.PureWhite,
                        )
                        Text(
                            text = data.currentMilestone?.let { "${it.title} • ${it.subtitle}" }
                                ?: "Listen ${data.dailyGoalMinutes} min today to ignite your streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = softAccent,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        val progress = (data.todayMinutes.toFloat() / data.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Today: ${data.todayMinutes} / ${data.dailyGoalMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = VansycColors.PureWhite,
                            )
                            Text(
                                text = "Best: ${data.longestStreakDays}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = VansycColors.SilverMist,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = if (data.todayGoalReached) softAccent else accent,
                            trackColor = VansycColors.PureWhite.copy(alpha = 0.14f),
                        )
                    }
                }

                // Daily Goal Selector
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                    VansycSectionHeader(
                        title = "Daily Listening Goal",
                        subtitle = "Plays under 20 seconds are filtered automatically for honest tracking",
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(10, 15, 20, 30, 45).forEach { mins ->
                            FilterChip(
                                selected = goalMinutes == mins,
                                onClick = {
                                    goalMinutes = mins
                                    VansycStreakPreferences.setDailyGoalMinutes(context, mins)
                                },
                                label = { Text("${mins}m") },
                                modifier = Modifier.testTag("streak_goal_$mins"),
                            )
                        }
                    }
                }

                // 30-Day Calendar Heatmap
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.DEEP) {
                    VansycSectionHeader(
                        title = "30-Day Activity Heatmap",
                        subtitle = "${data.activeDaysLast30} goal days completed in the past 30 days",
                    )
                    Spacer(Modifier.height(10.dp))
                    val rows = data.calendarCells.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { rowCells ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowCells.forEach { cell ->
                                    val cellColor =
                                        when {
                                            cell.goalReached -> accent
                                            cell.minutes > 0 -> softAccent.copy(alpha = 0.34f)
                                            else -> VansycColors.PureWhite.copy(alpha = 0.08f)
                                        }
                                    Box(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(cellColor)
                                                .border(
                                                    width = if (cell.isToday) 1.5.dp else 0.5.dp,
                                                    color = if (cell.isToday) VansycColors.PureWhite else VansycColors.PureWhite.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(10.dp),
                                                ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = cell.dayNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (cell.isToday || cell.goalReached) FontWeight.Bold else FontWeight.Normal,
                                            color = VansycColors.PureWhite,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7 Milestone Badges
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                    VansycSectionHeader(
                        title = "Flame Evolution Milestones",
                        subtitle = data.nextMilestone?.let { "Next unlock: ${it.title} at ${it.days} days" } ?: "All milestones unlocked!",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VANSYC_STREAK_MILESTONES.forEach { m ->
                            val unlocked = data.longestStreakDays >= m.days
                            Column(
                                modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (unlocked) m.outerColor.copy(alpha = 0.20f) else VansycColors.DeepGraphite)
                                        .border(
                                            width = 1.dp,
                                            color = if (unlocked) m.outerColor else VansycColors.PureWhite.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(16.dp),
                                        ).padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "${m.days}d",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) m.outerColor else VansycColors.MutedSilver,
                                )
                                Text(
                                    text = m.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) VansycColors.PureWhite else VansycColors.MutedSilver,
                                )
                            }
                        }
                    }
                }

                // Export / Share 9:16 Streak Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val uri =
                                    runCatching {
                                        val bmp =
                                            VansycStreakStoryCardRenderer.renderMilestoneCard(
                                                summary = data,
                                                accentArgb = studio.accentPreset.primaryArgb,
                                                softAccentArgb = studio.accentPreset.softArgb,
                                            )
                                        PosterrCompositor.saveToGallery(
                                            context = context,
                                            bitmap = bmp,
                                            filename = "VANSYC_Streak_${data.currentStreakDays}d_${System.currentTimeMillis()}.png",
                                        )
                                    }.getOrNull()
                                isExporting = false
                                Toast.makeText(
                                    context,
                                    if (uri != null) "Saved Streak Card to Pictures/VANSYC" else "Could not save Streak Card",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("streak_save_card"),
                    ) {
                        Text(if (isExporting) "Rendering..." else "Save 9:16 Card", color = VansycColors.PureWhite)
                    }
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                runCatching {
                                    val bmp =
                                        VansycStreakStoryCardRenderer.renderMilestoneCard(
                                            summary = data,
                                            accentArgb = studio.accentPreset.primaryArgb,
                                            softAccentArgb = studio.accentPreset.softArgb,
                                        )
                                    PosterrCompositor.sharePoster(context, bmp)
                                }
                                isExporting = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("streak_share_card"),
                    ) {
                        Text("Share Streak", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
