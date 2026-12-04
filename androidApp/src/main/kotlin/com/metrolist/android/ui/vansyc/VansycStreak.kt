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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color as ComposeColor

data class VansycStreakLevel(
    val level: Int,
    val name: String,
    val minDays: Int,
    val subtitle: String,
    val outerColor: ComposeColor,
    val midColor: ComposeColor,
    val coreColor: ComposeColor,
    val particleCount: Int,
)

val VANSYC_STREAK_LEVELS =
    listOf(
        VansycStreakLevel(
            level = 1,
            name = "Spark",
            minDays = 0,
            subtitle = "0–2 days • Initial ignition",
            outerColor = ComposeColor(0xFF3B82F6),
            midColor = ComposeColor(0xFF60A5FA),
            coreColor = ComposeColor(0xFFFFFFFF),
            particleCount = 4,
        ),
        VansycStreakLevel(
            level = 2,
            name = "Ember",
            minDays = 3,
            subtitle = "3–6 days • Building cadence",
            outerColor = ComposeColor(0xFF0EA5E9),
            midColor = ComposeColor(0xFF38BDF8),
            coreColor = ComposeColor(0xFFE0F2FE),
            particleCount = 6,
        ),
        VansycStreakLevel(
            level = 3,
            name = "Flame",
            minDays = 7,
            subtitle = "7–13 days • Weekly rhythm",
            outerColor = ComposeColor(0xFF2563EB),
            midColor = ComposeColor(0xFF60A5FA),
            coreColor = ComposeColor(0xFFFEF08A),
            particleCount = 8,
        ),
        VansycStreakLevel(
            level = 4,
            name = "Blaze",
            minDays = 14,
            subtitle = "14–29 days • Sonic momentum",
            outerColor = ComposeColor(0xFFF97316),
            midColor = ComposeColor(0xFFF59E0B),
            coreColor = ComposeColor(0xFFFEF3C7),
            particleCount = 10,
        ),
        VansycStreakLevel(
            level = 5,
            name = "Inferno",
            minDays = 30,
            subtitle = "30–59 days • Monthly mastery",
            outerColor = ComposeColor(0xFFEC4899),
            midColor = ComposeColor(0xFFF97316),
            coreColor = ComposeColor(0xFFFDE68A),
            particleCount = 12,
        ),
        VansycStreakLevel(
            level = 6,
            name = "Eternal Flame",
            minDays = 60,
            subtitle = "60+ days • Astral legend",
            outerColor = ComposeColor(0xFF6366F1),
            midColor = ComposeColor(0xFF38BDF8),
            coreColor = ComposeColor(0xFFFFFFFF),
            particleCount = 15,
        ),
    )

fun resolveStreakLevel(streakDays: Int): VansycStreakLevel =
    VANSYC_STREAK_LEVELS.lastOrNull { streakDays >= it.minDays } ?: VANSYC_STREAK_LEVELS.first()

data class VansycStreakDayCell(
    val dayNumber: Int,
    val dayLabel: String,
    val dateLabel: String,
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
    val currentLevel: VansycStreakLevel,
    val nextLevel: VansycStreakLevel?,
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
            val dayFmt = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = tz }
            val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault()).apply { timeZone = tz }
            val history =
                runCatching { repository.getRecentHistory(limit = 1200) }
                    .getOrDefault(emptyList())
                    .sortedBy { it.playedAt }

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

            var currentStreak = 0
            var probeDay = if (todayGoalReached) todayIndex else todayIndex - 1
            while ((dayMsMap[probeDay] ?: 0L) >= goalMs) {
                currentStreak++
                probeDay--
            }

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

            val cells = ArrayList<VansycStreakDayCell>(30)
            var activeIn30 = 0
            for (offset in 29 downTo 0) {
                cal.timeInMillis = System.currentTimeMillis()
                cal.add(Calendar.DAY_OF_YEAR, -offset)
                val ts = cal.timeInMillis
                val dayIdx = toLocalDayIndex(ts, tz, Calendar.getInstance(tz))
                val ms = dayMsMap[dayIdx] ?: 0L
                val reached = ms >= goalMs
                if (reached) activeIn30++
                cells.add(
                    VansycStreakDayCell(
                        dayNumber = cal.get(Calendar.DAY_OF_MONTH),
                        dayLabel = dayFmt.format(Date(ts)),
                        dateLabel = dateFmt.format(Date(ts)),
                        minutes = (ms / 60_000L).toInt(),
                        goalReached = reached,
                        isToday = offset == 0,
                    ),
                )
            }

            val currentLevel = resolveStreakLevel(currentStreak)
            val nextLevel = VANSYC_STREAK_LEVELS.firstOrNull { it.minDays > currentStreak }

            VansycStreakSummary(
                currentStreakDays = currentStreak,
                longestStreakDays = longest,
                todayMinutes = todayMinutes,
                dailyGoalMinutes = goalMinutes,
                todayGoalReached = todayGoalReached,
                activeDaysLast30 = activeIn30,
                calendarCells = cells,
                currentLevel = currentLevel,
                nextLevel = nextLevel,
            )
        }

    private fun toLocalDayIndex(
        epochMs: Long,
        tz: TimeZone,
        cal: Calendar,
    ): Long {
        cal.timeInMillis = epochMs
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return year * 400L + dayOfYear
    }
}

/**
 * Kinetic multi-tongue animated flame badge supporting all 6 VANSYC 3.0 evolution levels
 * (`Spark -> Ember -> Flame -> Blaze -> Inferno -> Eternal Flame`) with tap-burst energy.
 */
@Composable
fun VansycStreakFlame(
    streakDays: Int,
    modifier: Modifier = Modifier,
    overrideLevel: VansycStreakLevel? = null,
    burstProgress: Float = 0f,
    ringProgress: Float? = null,
) {
    val reducedMotion = LocalVansycMotion.current.reducedMotion
    val level = overrideLevel ?: resolveStreakLevel(streakDays)
    val transition = rememberInfiniteTransition(label = "vansycStreakFlame3")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(if (reducedMotion) 4800 else 1750, easing = LinearEasing), RepeatMode.Restart),
        label = "flamePhase",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(if (reducedMotion) 3200 else 1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "flamePulse",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val baseY = h * 0.84f
        val sway = if (reducedMotion) 0f else sin(phase.toDouble()).toFloat() * w * (0.03f + level.level * 0.008f)
        val sway2 = if (reducedMotion) 0f else cos((phase * 1.4f).toDouble()).toFloat() * w * 0.045f

        // Optional circular goal progress ring
        if (ringProgress != null) {
            val strokeW = (w * 0.035f).coerceAtLeast(3f)
            val pad = strokeW * 1.6f
            val arcSize = Size(w - pad * 2f, h - pad * 2f)
            drawArc(
                color = ComposeColor.White.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(level.outerColor, level.midColor, level.coreColor, level.outerColor)),
                startAngle = -90f,
                sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }

        // Ambient breathing halo
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(level.outerColor.copy(alpha = 0.42f + burstProgress * 0.25f), ComposeColor.Transparent),
                    center = Offset(cx, h * 0.54f),
                    radius = w * (0.42f + level.level * 0.025f) * pulse,
                ),
            radius = w * 0.48f,
            center = Offset(cx, h * 0.54f),
        )

        // Tap burst expanding shockwave ring
        if (burstProgress > 0.01f && burstProgress < 0.99f) {
            drawCircle(
                color = level.coreColor.copy(alpha = (1f - burstProgress) * 0.72f),
                radius = w * (0.16f + burstProgress * 0.34f),
                center = Offset(cx, h * 0.56f),
                style = Stroke(width = (1f - burstProgress) * 5f + 1f),
            )
        }

        // Flame scale grows with evolution level
        val flameScale = 0.64f + level.level * 0.06f
        val topY = baseY - h * 0.56f * flameScale * pulse
        val halfSpread = w * 0.26f * flameScale

        // Outer kinetic flame body
        val outerPath =
            Path().apply {
                moveTo(cx, baseY)
                cubicTo(
                    cx - halfSpread * 1.15f,
                    baseY - h * 0.14f,
                    cx - halfSpread * 0.85f + sway,
                    topY + h * 0.18f,
                    cx + sway * 1.2f,
                    topY,
                )
                cubicTo(
                    cx + halfSpread * 0.85f + sway2,
                    topY + h * 0.18f,
                    cx + halfSpread * 1.15f,
                    baseY - h * 0.14f,
                    cx,
                    baseY,
                )
                close()
            }
        drawPath(
            path = outerPath,
            brush = Brush.verticalGradient(listOf(level.midColor, level.outerColor), startY = topY, endY = baseY),
        )

        // Secondary twin lick for Level 3+
        if (level.level >= 3) {
            val sidePath =
                Path().apply {
                    moveTo(cx - halfSpread * 0.2f, baseY - h * 0.04f)
                    cubicTo(
                        cx - halfSpread * 1.1f,
                        baseY - h * 0.22f,
                        cx - halfSpread * 0.6f + sway2,
                        topY + h * 0.10f,
                        cx - halfSpread * 0.35f + sway,
                        topY + h * 0.06f,
                    )
                    cubicTo(
                        cx - halfSpread * 0.1f,
                        topY + h * 0.25f,
                        cx + halfSpread * 0.2f,
                        baseY - h * 0.12f,
                        cx - halfSpread * 0.2f,
                        baseY - h * 0.04f,
                    )
                    close()
                }
            drawPath(path = sidePath, color = level.midColor.copy(alpha = 0.72f))
        }

        // Luminous inner core
        val innerTop = baseY - (baseY - topY) * 0.58f
        val innerSpread = halfSpread * 0.54f
        val innerPath =
            Path().apply {
                moveTo(cx, baseY - h * 0.03f)
                cubicTo(
                    cx - innerSpread,
                    baseY - h * 0.12f,
                    cx - innerSpread * 0.5f - sway * 0.5f,
                    innerTop + h * 0.10f,
                    cx - sway * 0.4f,
                    innerTop,
                )
                cubicTo(
                    cx + innerSpread * 0.5f - sway * 0.5f,
                    innerTop + h * 0.10f,
                    cx + innerSpread,
                    baseY - h * 0.12f,
                    cx,
                    baseY - h * 0.03f,
                )
                close()
            }
        drawPath(
            path = innerPath,
            brush = Brush.verticalGradient(listOf(level.coreColor, level.midColor.copy(alpha = 0.85f)), startY = innerTop, endY = baseY),
        )

        // Rising orbiting sparks & tap burst particles
        if (!reducedMotion) {
            val count = level.particleCount
            for (i in 0 until count) {
                val p = ((phase / (2.0 * PI)).toFloat() + i.toFloat() / count) % 1f
                val angle = (i * 1.7f + phase)
                val spreadX = sin(angle.toDouble()).toFloat() * w * (0.14f + p * 0.18f + burstProgress * 0.14f)
                val py = baseY - h * 0.18f - p * h * 0.62f
                val px = cx + spreadX
                val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f
                val radius = (2.2f + (i % 3) * 1.1f) * (1f - p * 0.4f)
                drawCircle(
                    color = if (i % 2 == 0) level.coreColor.copy(alpha = alpha) else level.midColor.copy(alpha = alpha),
                    radius = radius.coerceAtLeast(1.2f),
                    center = Offset(px, py),
                )
            }
        }
    }
}

object VansycStreakCardRenderer {
    suspend fun renderShareCard(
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
                            intArrayOf(Color.rgb(12, 16, 26), Color.rgb(8, 9, 12), Color.rgb(10, 18, 34)),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

            val glow =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.5f,
                            h * 0.36f,
                            w * 0.55f,
                            (accentArgb and 0x00FFFFFF) or (95 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)

            val labelPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = softAccentArgb
                    textSize = 36f
                    letterSpacing = 0.24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC MUSIC STREAK", w * 0.5f, 175f, labelPaint)

            val levelBadgePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 46f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("LEVEL ${summary.currentLevel.level} • ${summary.currentLevel.name.uppercase()}", w * 0.5f, 245f, levelBadgePaint)

            val bigNumPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 270f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("${summary.currentStreakDays}", w * 0.5f, 760f, bigNumPaint)

            val daysPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 48f
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText(
                if (summary.currentStreakDays == 1) "CONSECUTIVE DAY" else "CONSECUTIVE DAYS",
                w * 0.5f,
                840f,
                daysPaint,
            )

            // Stats glass card
            val cardRect = RectF(96f, 960f, w - 96f, 1340f)
            val cardPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            Color.argb(195, 28, 32, 42),
                            Color.argb(215, 11, 13, 19),
                            Shader.TileMode.CLAMP,
                        )
                }
            val borderPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb(95, 255, 255, 255)
                }
            canvas.drawRoundRect(cardRect, 44f, 44f, cardPaint)
            canvas.drawRoundRect(cardRect, 44f, 44f, borderPaint)

            val statVal =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 68f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            val statLbl =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 30f
                    textAlign = Paint.Align.CENTER
                }
            val cols =
                listOf(
                    "${summary.longestStreakDays}d" to "LONGEST",
                    "${summary.todayMinutes}m" to "TODAY",
                    "${summary.activeDaysLast30}/30" to "ACTIVE DAYS",
                )
            cols.forEachIndexed { idx, (v, l) ->
                val x = cardRect.left + cardRect.width() * ((idx + 0.5f) / 3f)
                canvas.drawText(v, x, cardRect.top + 175f, statVal)
                canvas.drawText(l, x, cardRect.top + 240f, statLbl)
            }

            val footerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(170, 255, 255, 255)
                    textSize = 32f
                    letterSpacing = 0.22f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
            canvas.drawText("VANSYC • LEOVAN STUDIO", w * 0.5f, h - 120f, footerPaint)
            bmp
        }
}

/**
 * VANSYC Music Streak 3.0 Interactive Sheet:
 * 6 Evolving Levels, Tap-Reactive Flame, Interactive Level Previewer, Circular Progress Ring,
 * 7-Day Weekly Bar Chart, Tappable 30-Day Calendar, Milestones & 9:16 Shareable Export.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycStreakSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val database: MusicDatabase = koinInject()
    val repository = remember(database) { PlayHistoryRepository(database, database.dao()) }

    var summary by remember { mutableStateOf<VansycStreakSummary?>(null) }
    var goalMinutes by remember { mutableIntStateOf(VansycStreakPreferences.getDailyGoalMinutes(context)) }
    var previewLevel by remember { mutableStateOf<VansycStreakLevel?>(null) }
    var selectedCellIndex by remember { mutableIntStateOf(29) }
    var tapCount by remember { mutableIntStateOf(0) }
    var isExporting by remember { mutableStateOf(false) }

    val burstAnim = remember { Animatable(0f) }
    val bounceAnim = remember { Animatable(1f) }

    LaunchedEffect(goalMinutes) {
        summary = VansycStreakEngine.compute(context, repository)
    }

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
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            VansycSectionHeader(
                title = "MUSIC STREAK 3.0",
                subtitle = "Evolving listening ritual • Tap the flame to ignite",
            )

            val data = summary
            if (data == null) {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            } else {
                val activeLevel = previewLevel ?: data.currentLevel
                val todayProgress = (data.todayMinutes.toFloat() / data.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)

                // 1. Hero Interactive Kinetic Flame Stage
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = VansycGlassLevel.HIGHLIGHTED,
                    contentPadding = 18.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "LEVEL ${activeLevel.level} • ${activeLevel.name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeLevel.midColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                            if (previewLevel != null) {
                                Text(
                                    text = "Back to Live",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = softAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier =
                                        Modifier
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.2f))
                                            .clickable { previewLevel = null }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            } else if (data.todayGoalReached) {
                                Text(
                                    text = "DAILY GOAL MET",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ComposeColor(0xFF4ADE80),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Box(
                            modifier =
                                Modifier
                                    .size(164.dp)
                                    .scale(bounceAnim.value)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        tapCount++
                                        scope.launch {
                                            burstAnim.snapTo(0.02f)
                                            launch { burstAnim.animateTo(1f, tween(520)) }
                                            bounceAnim.snapTo(0.90f)
                                            bounceAnim.animateTo(
                                                1f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                            )
                                        }
                                    }.testTag("streak_interactive_flame"),
                            contentAlignment = Alignment.Center,
                        ) {
                            VansycStreakFlame(
                                streakDays = data.currentStreakDays,
                                overrideLevel = activeLevel,
                                burstProgress = burstAnim.value,
                                ringProgress = todayProgress,
                                modifier = Modifier.size(156.dp),
                            )
                        }

                        Text(
                            text = "${data.currentStreakDays} ${if (data.currentStreakDays == 1) "Day" else "Days"}",
                            style = MaterialTheme.typography.displaySmall,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text =
                                if (previewLevel != null) {
                                    "Previewing ${activeLevel.name} (${activeLevel.subtitle})"
                                } else if (data.todayGoalReached) {
                                    "Flame ignited today! ${data.todayMinutes}m listened • Longest ${data.longestStreakDays}d"
                                } else {
                                    "${data.todayMinutes}m / ${data.dailyGoalMinutes}m today • ${(data.dailyGoalMinutes - data.todayMinutes).coerceAtLeast(0)}m to keep flame alive"
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = VansycColors.SilverMist,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 2. Interactive 6-Level Evolution Strip (Tap any level to preview animation!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FLAME EVOLUTION LEVELS (TAP TO PREVIEW)",
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VANSYC_STREAK_LEVELS.forEach { lvl ->
                            val unlocked = data.currentStreakDays >= lvl.minDays
                            val selected = activeLevel.level == lvl.level
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    previewLevel = if (lvl.level == data.currentLevel.level) null else lvl
                                },
                                label = {
                                    Text(
                                        text = "Lv${lvl.level} ${lvl.name}" + if (unlocked) " ✓" else " (${lvl.minDays}d)",
                                    )
                                },
                                shape = CircleShape,
                                colors = vansycFilterChipColors(accent = lvl.outerColor, softAccent = lvl.midColor),
                                border = vansycFilterChipBorder(selected = selected, softAccent = lvl.midColor),
                                modifier = Modifier.testTag("streak_level_chip_${lvl.level}"),
                            )
                        }
                    }
                }

                // 3. 7-Day Weekly Activity Bar Chart
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED, contentPadding = 16.dp) {
                    Text(
                        text = "LAST 7 DAYS ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    val last7 = data.calendarCells.takeLast(7)
                    val maxMins = last7.maxOfOrNull { it.minutes }?.coerceAtLeast(data.dailyGoalMinutes) ?: 20
                    Row(
                        modifier = Modifier.fillMaxWidth().height(92.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        last7.forEach { day ->
                            val fraction = (day.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "${day.minutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (day.goalReached) softAccent else VansycColors.SilverMist,
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier =
                                        Modifier
                                            .size(width = 16.dp, height = (54f * fraction).dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (day.goalReached) {
                                                    Brush.verticalGradient(listOf(activeLevel.midColor, activeLevel.outerColor))
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            ComposeColor.White.copy(alpha = 0.24f),
                                                            ComposeColor.White.copy(alpha = 0.10f),
                                                        ),
                                                    )
                                                },
                                            ),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = day.dayLabel.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (day.isToday) VansycColors.PureWhite else VansycColors.SilverMist,
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }

                // 4. Tappable 30-Day Activity Heatmap Calendar
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED, contentPadding = 16.dp) {
                    val inspected = data.calendarCells.getOrNull(selectedCellIndex) ?: data.calendarCells.lastOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "30-DAY CALENDAR (${data.activeDaysLast30}/30)",
                            style = MaterialTheme.typography.labelSmall,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        )
                        inspected?.let { cell ->
                            Text(
                                text = "${cell.dateLabel}: ${cell.minutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cell.goalReached) activeLevel.midColor else VansycColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val rows = data.calendarCells.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEachIndexed { rIdx, rowCells ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowCells.forEachIndexed { cIdx, cell ->
                                    val globalIdx = rIdx * 6 + cIdx
                                    val isSelected = globalIdx == selectedCellIndex
                                    val bgColor =
                                        when {
                                            cell.goalReached -> activeLevel.outerColor.copy(alpha = 0.72f)
                                            cell.minutes > 0 -> activeLevel.outerColor.copy(alpha = 0.28f)
                                            else -> ComposeColor.White.copy(alpha = 0.06f)
                                        }
                                    Box(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bgColor)
                                                .border(
                                                    width = if (isSelected || cell.isToday) 1.5.dp else 0.5.dp,
                                                    color =
                                                        when {
                                                            isSelected -> VansycColors.PureWhite
                                                            cell.isToday -> softAccent
                                                            else -> ComposeColor.White.copy(alpha = 0.10f)
                                                        },
                                                    shape = RoundedCornerShape(10.dp),
                                                ).clickable { selectedCellIndex = globalIdx },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${cell.dayNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VansycColors.PureWhite,
                                            fontWeight = if (cell.goalReached || cell.isToday) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Daily Listening Goal Picker
                VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.CLEAR, contentPadding = 14.dp) {
                    Text(
                        text = "DAILY GOAL TARGET",
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(10, 15, 20, 30, 45, 60).forEach { mins ->
                            val isSelected = goalMinutes == mins
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    goalMinutes = mins
                                    VansycStreakPreferences.setDailyGoalMinutes(context, mins)
                                },
                                label = { Text("${mins}m/day") },
                                shape = CircleShape,
                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                border = vansycFilterChipBorder(selected = isSelected, softAccent = softAccent),
                            )
                        }
                    }
                }

                // 6. Export 9:16 Streak Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                runCatching {
                                    val bmp =
                                        VansycStreakCardRenderer.renderShareCard(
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
                        Text(if (isExporting) "Rendering..." else "Share 9:16 Card", color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                runCatching {
                                    val bmp =
                                        VansycStreakCardRenderer.renderShareCard(
                                            summary = data,
                                            accentArgb = studio.accentPreset.primaryArgb,
                                            softAccentArgb = studio.accentPreset.softArgb,
                                        )
                                    PosterrCompositor.saveToGallery(context, bmp, "VANSYC_Streak_${System.currentTimeMillis()}.png")
                                    Toast.makeText(context, "Saved Streak Card to Gallery", Toast.LENGTH_SHORT).show()
                                }
                                isExporting = false
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("streak_save_card"),
                    ) {
                        Text("Save PNG", color = softAccent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
        }
    }
}
