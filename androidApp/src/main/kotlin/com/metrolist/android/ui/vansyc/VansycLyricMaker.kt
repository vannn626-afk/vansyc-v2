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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontFamily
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
import com.metrolist.android.posterr.PosterrCompositor
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

enum class LyricCardFormat(
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
) {
    STORY_9_16("9:16 Story", 1080, 1920),
    WALLPAPER("Wallpaper", 1080, 2280),
}

enum class LyricTypographyPreset(
    val label: String,
    val composeFamily: FontFamily,
) {
    MODERN_SANS("Modern Sans", FontFamily.SansSerif),
    EDITORIAL_SERIF("Editorial Serif", FontFamily.Serif),
    BOLD_DISPLAY("Bold Display", FontFamily.SansSerif),
    MONO_MINIMAL("Mono Minimal", FontFamily.Monospace),
}

enum class LyricTextPosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom"),
}

enum class LyricGlassTheme(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    CRYSTAL_BLUE("Crystal Blue"),
    OBSIDIAN_DEEP("Obsidian"),
    PURE_MINIMAL("Pure Minimal"),
}

private val LYRIC_ACCENT_SWATCHES =
    listOf(
        ComposeColor(0xFF3B82F6) to 0xFF3B82F6.toInt(),
        ComposeColor(0xFF60A5FA) to 0xFF60A5FA.toInt(),
        ComposeColor(0xFF38BDF8) to 0xFF38BDF8.toInt(),
        ComposeColor(0xFFA78BFA) to 0xFFA78BFA.toInt(),
        ComposeColor(0xFFF43F5E) to 0xFFF43F5E.toInt(),
        ComposeColor(0xFFF59E0B) to 0xFFF59E0B.toInt(),
        ComposeColor(0xFFFFFFFF) to 0xFFFFFFFF.toInt(),
    )

object VansycLyricCardRenderer {
    suspend fun renderBitmap(
        context: Context,
        title: String,
        artist: String,
        artworkUrl: String?,
        lyricText: String,
        format: LyricCardFormat,
        typography: LyricTypographyPreset,
        position: LyricTextPosition,
        glassTheme: LyricGlassTheme,
        blurAmount: Float,
        accentArgb: Int,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val w = format.widthPx
            val h = format.heightPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val artBmp =
                if (!artworkUrl.isNullOrBlank()) {
                    runCatching {
                        val req =
                            ImageRequest
                                .Builder(context)
                                .data(artworkUrl)
                                .size(640, 640)
                                .allowHardware(false)
                                .build()
                        val res = SingletonImageLoader.get(context).execute(req)
                        (res as? SuccessResult)?.image?.toBitmap()
                    }.getOrNull()
                } else {
                    null
                }

            // 1. Ambient background (artwork blur simulation via downscale/upscale + obsidian scrim)
            val baseBg =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            w.toFloat(),
                            h.toFloat(),
                            intArrayOf(Color.rgb(14, 18, 28), Color.rgb(8, 9, 12), Color.rgb(10, 14, 24)),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), baseBg)

            if (artBmp != null) {
                val factor = (1f - blurAmount.coerceIn(0f, 1f) * 0.92f).coerceIn(0.06f, 1f)
                val sw = (artBmp.width * factor).roundToInt().coerceAtLeast(18)
                val sh = (artBmp.height * factor).roundToInt().coerceAtLeast(18)
                val softArt = Bitmap.createScaledBitmap(artBmp, sw, sh, true)
                val srcRect = PosterrCompositor.computeCenterCropRect(softArt.width, softArt.height, w, h)
                val bgArtPaint =
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = if (glassTheme == LyricGlassTheme.PURE_MINIMAL) 90 else 165
                    }
                canvas.drawBitmap(softArt, srcRect, RectF(0f, 0f, w.toFloat(), h.toFloat()), bgArtPaint)
                canvas.drawColor(Color.argb(148, 8, 9, 12))
            }

            // Ambient accent bloom
            val bloom =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        RadialGradient(
                            w * 0.25f,
                            h * 0.22f,
                            w * 0.72f,
                            (accentArgb and 0x00FFFFFF) or (88 shl 24),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bloom)

            // 2. Lyric Glass Card placement
            val cardW = w - 128f
            val cardH = (h * 0.54f).coerceAtMost(1120f)
            val cardTop =
                when (position) {
                    LyricTextPosition.TOP -> h * 0.14f
                    LyricTextPosition.CENTER -> (h - cardH) * 0.48f
                    LyricTextPosition.BOTTOM -> h - cardH - h * 0.14f
                }
            val cardRect = RectF(64f, cardTop, 64f + cardW, cardTop + cardH)

            val (topFill, botFill) =
                when (glassTheme) {
                    LyricGlassTheme.LIQUID_GLASS -> Color.argb(198, 31, 35, 45) to Color.argb(220, 11, 13, 19)
                    LyricGlassTheme.CRYSTAL_BLUE -> Color.argb(205, 16, 40, 86) to Color.argb(225, 8, 16, 36)
                    LyricGlassTheme.OBSIDIAN_DEEP -> Color.argb(235, 16, 18, 24) to Color.argb(245, 8, 9, 12)
                    LyricGlassTheme.PURE_MINIMAL -> Color.argb(135, 16, 18, 24) to Color.argb(150, 8, 9, 12)
                }

            val cardPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader =
                        LinearGradient(
                            cardRect.left,
                            cardRect.top,
                            cardRect.right,
                            cardRect.bottom,
                            topFill,
                            botFill,
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 54f, 54f, cardPaint)

            // Specular rim border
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
                                Color.argb(130, 255, 255, 255),
                                (accentArgb and 0x00FFFFFF) or (155 shl 24),
                                Color.argb(38, 255, 255, 255),
                            ),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                }
            canvas.drawRoundRect(cardRect, 54f, 54f, borderPaint)

            // 3. Track header inside card
            val pad = 56f
            val artSize = 112f
            val headerY = cardRect.top + pad
            if (artBmp != null) {
                val artRect = RectF(cardRect.left + pad, headerY, cardRect.left + pad + artSize, headerY + artSize)
                val clipPath = Path().apply { addRoundRect(artRect, 26f, 26f, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(artBmp, Rect(0, 0, artBmp.width, artBmp.height), artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
            }

            val textStartX = cardRect.left + pad + (if (artBmp != null) artSize + 28f else 0f)
            val maxHeaderW = cardRect.right - pad - textStartX
            val titlePaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 38f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            val safeTitle = TextUtils.ellipsize(title.ifBlank { "Selected Track" }, titlePaint, maxHeaderW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeTitle, textStartX, headerY + 46f, titlePaint)

            val artistPaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(191, 197, 209)
                    textSize = 28f
                }
            val safeArtist = TextUtils.ellipsize(artist.ifBlank { "VANSYC" }, artistPaint, maxHeaderW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(safeArtist, textStartX, headerY + 88f, artistPaint)

            // Accent divider bar
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            canvas.drawRoundRect(
                RectF(cardRect.left + pad, headerY + artSize + 34f, cardRect.left + pad + 92f, headerY + artSize + 42f),
                4f,
                4f,
                barPaint,
            )

            // 4. Lyric body text with StaticLayout
            val lyricTypeface =
                when (typography) {
                    LyricTypographyPreset.MODERN_SANS -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    LyricTypographyPreset.EDITORIAL_SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                    LyricTypographyPreset.BOLD_DISPLAY -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    LyricTypographyPreset.MONO_MINIMAL -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
            val lyricSize =
                when (typography) {
                    LyricTypographyPreset.BOLD_DISPLAY -> 62f
                    LyricTypographyPreset.MONO_MINIMAL -> 46f
                    else -> 54f
                }
            val lyricPaint =
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = lyricSize
                    typeface = lyricTypeface
                }
            val lyricBody = lyricText.trim().ifBlank { "Add your favorite lyric lines here..." }
            val layoutWidth = (cardW - pad * 2f).roundToInt().coerceAtLeast(100)
            val staticLayout =
                StaticLayout.Builder
                    .obtain(lyricBody, 0, lyricBody.length, lyricPaint, layoutWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(14f, 1.08f)
                    .setMaxLines(9)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()

            canvas.save()
            canvas.translate(cardRect.left + pad, headerY + artSize + 76f)
            staticLayout.draw(canvas)
            canvas.restore()

            // Footer signature
            val footerPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, 255, 255, 255)
                    textSize = 30f
                    letterSpacing = 0.28f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
            canvas.drawText("VANSYC LYRIC MAKER", w * 0.5f, h - 92f, footerPaint)

            bmp
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycLyricMakerDialog(
    initialTitle: String = "",
    initialArtist: String = "",
    initialArtworkUrl: String? = null,
    initialLyricLines: List<String> = emptyList(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studio = rememberVansycStudioConfig()
    val database: MusicDatabase = koinInject()
    val librarySongs by remember(database) { database.dao().songsByCreateDateAsc() }.collectAsState(initial = emptyList())

    var songTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var songArtist by remember(initialArtist) { mutableStateOf(initialArtist) }
    var artworkUrl by remember(initialArtworkUrl) { mutableStateOf(initialArtworkUrl) }
    var availableLines by remember(initialLyricLines) { mutableStateOf(initialLyricLines.filter { it.isNotBlank() }) }
    var lyricText by remember(initialLyricLines) {
        mutableStateOf(
            initialLyricLines
                .filter { it.isNotBlank() }
                .take(4)
                .joinToString("\n"),
        )
    }

    var format by remember { mutableStateOf(LyricCardFormat.STORY_9_16) }
    var typography by remember { mutableStateOf(LyricTypographyPreset.MODERN_SANS) }
    var position by remember { mutableStateOf(LyricTextPosition.CENTER) }
    var glassTheme by remember { mutableStateOf(LyricGlassTheme.LIQUID_GLASS) }
    var blurAmount by remember { mutableFloatStateOf(0.72f) }
    var selectedAccentIdx by remember { mutableIntStateOf(0) }
    var showSongPicker by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    val activeAccentColor = LYRIC_ACCENT_SWATCHES[selectedAccentIdx].first
    val activeAccentArgb = LYRIC_ACCENT_SWATCHES[selectedAccentIdx].second

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        VansycAmbientBackdrop(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            accent = activeAccentColor,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "VANSYC LYRIC MAKER",
                            style = MaterialTheme.typography.labelSmall,
                            color = studio.accentPreset.softColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Create Lyric Story & Wallpaper",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = VansycColors.PureWhite,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("lyric_maker_close")) {
                        Icon(MetrolistIcons.Outlined.Close, contentDescription = "Close", tint = VansycColors.PureWhite)
                    }
                }

                // Scrollable live preview + studio controls
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Live Card Preview
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (format == LyricCardFormat.STORY_9_16) 9f / 14f else 9f / 16f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(VansycColors.ObsidianBlack)
                                .border(1.dp, VansycColors.PureWhite.copy(alpha = 0.16f), RoundedCornerShape(28.dp)),
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                url = artworkUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .vansycBackdropBlur(radiusDp = (6f + blurAmount * 22f).dp),
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                VansycColors.ObsidianBlack.copy(alpha = 0.42f),
                                                VansycColors.ObsidianBlack.copy(alpha = 0.72f),
                                            ),
                                        ),
                                    ),
                        )

                        val previewAlignment =
                            when (position) {
                                LyricTextPosition.TOP -> Alignment.TopCenter
                                LyricTextPosition.CENTER -> Alignment.Center
                                LyricTextPosition.BOTTOM -> Alignment.BottomCenter
                            }

                        Column(
                            modifier =
                                Modifier
                                    .align(previewAlignment)
                                    .padding(18.dp)
                                    .fillMaxWidth()
                                    .vansycSurfaceGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        level =
                                            when (glassTheme) {
                                                LyricGlassTheme.LIQUID_GLASS -> VansycGlassLevel.FLOATING
                                                LyricGlassTheme.CRYSTAL_BLUE -> VansycGlassLevel.HIGHLIGHTED
                                                LyricGlassTheme.OBSIDIAN_DEEP -> VansycGlassLevel.DEEP
                                                LyricGlassTheme.PURE_MINIMAL -> VansycGlassLevel.CLEAR
                                            },
                                        ambientTint = activeAccentColor,
                                    ).padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (!artworkUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        url = artworkUrl,
                                        contentDescription = songTitle,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = songTitle.ifBlank { "Pick a Track" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = VansycColors.PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = songArtist.ifBlank { "Tap 'Select Song' below" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VansycColors.SilverMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box(
                                modifier =
                                    Modifier
                                        .size(width = 36.dp, height = 3.dp)
                                        .clip(CircleShape)
                                        .background(activeAccentColor),
                            )

                            Text(
                                text = lyricText.ifBlank { "Tap available lyric lines or type custom text below to craft your VANSYC lyric card." },
                                style =
                                    when (typography) {
                                        LyricTypographyPreset.BOLD_DISPLAY -> MaterialTheme.typography.headlineSmall
                                        LyricTypographyPreset.MONO_MINIMAL -> MaterialTheme.typography.titleMedium
                                        else -> MaterialTheme.typography.titleLarge
                                    },
                                fontFamily = typography.composeFamily,
                                fontWeight = FontWeight.Bold,
                                color = VansycColors.PureWhite,
                                lineHeight = 28.sp,
                            )
                        }
                    }

                    // Song Selector & Lyric Line Picker
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VansycSectionHeader(title = "Song & Lyrics", subtitle = "Choose from your library or edit manually")
                            VansycGlassPillButton(
                                label = "Select Song",
                                icon = MetrolistIcons.Outlined.MusicNote,
                                highlighted = true,
                                testTagName = "lyric_maker_pick_song",
                                onClick = { showSongPicker = true },
                            )
                        }

                        if (availableLines.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Tap Available Lines to Append", style = MaterialTheme.typography.labelSmall, color = VansycColors.SilverMist)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                availableLines.take(24).forEach { line ->
                                    val included = lyricText.contains(line)
                                    FilterChip(
                                        selected = included,
                                        onClick = {
                                            lyricText =
                                                if (included) {
                                                    lyricText.lines().filterNot { it.trim() == line.trim() }.joinToString("\n")
                                                } else {
                                                    if (lyricText.isBlank()) line else "$lyricText\n$line"
                                                }
                                        },
                                        label = { Text(line.take(32), maxLines = 1) },
                                        shape = CircleShape,
                                        colors = vansycFilterChipColors(accent = activeAccentColor, softAccent = activeAccentColor),
                                        border = vansycFilterChipBorder(selected = included, softAccent = activeAccentColor),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = lyricText,
                            onValueChange = { lyricText = it },
                            label = { Text("Lyric Lines (Editable)", color = VansycColors.SilverMist) },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = vansycTextFieldColors(accent = activeAccentColor),
                            modifier = Modifier.fillMaxWidth().testTag("lyric_maker_text_input"),
                        )
                    }

                    // Format, Style, Typography, Position & Blur
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        Text("Export Format", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricCardFormat.entries.forEach { fmt ->
                                val selected = format == fmt
                                FilterChip(
                                    selected = selected,
                                    onClick = { format = fmt },
                                    label = { Text(fmt.label) },
                                    shape = CircleShape,
                                    colors = vansycFilterChipColors(accent = activeAccentColor, softAccent = activeAccentColor),
                                    border = vansycFilterChipBorder(selected = selected, softAccent = activeAccentColor),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Glass Surface", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LyricGlassTheme.entries.forEach { t ->
                                val selected = glassTheme == t
                                FilterChip(
                                    selected = selected,
                                    onClick = { glassTheme = t },
                                    label = { Text(t.label) },
                                    shape = CircleShape,
                                    colors = vansycFilterChipColors(accent = activeAccentColor, softAccent = activeAccentColor),
                                    border = vansycFilterChipBorder(selected = selected, softAccent = activeAccentColor),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Typography", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LyricTypographyPreset.entries.forEach { preset ->
                                val selected = typography == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = { typography = preset },
                                    label = { Text(preset.label) },
                                    shape = CircleShape,
                                    colors = vansycFilterChipColors(accent = activeAccentColor, softAccent = activeAccentColor),
                                    border = vansycFilterChipBorder(selected = selected, softAccent = activeAccentColor),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Card Position", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricTextPosition.entries.forEach { pos ->
                                val selected = position == pos
                                FilterChip(
                                    selected = selected,
                                    onClick = { position = pos },
                                    label = { Text(pos.label) },
                                    shape = CircleShape,
                                    colors = vansycFilterChipColors(accent = activeAccentColor, softAccent = activeAccentColor),
                                    border = vansycFilterChipBorder(selected = selected, softAccent = activeAccentColor),
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Backdrop Blur", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                            Text("${(blurAmount * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = activeAccentColor)
                        }
                        Slider(
                            value = blurAmount,
                            onValueChange = { blurAmount = it },
                            colors = SliderDefaults.colors(thumbColor = activeAccentColor, activeTrackColor = activeAccentColor),
                        )

                        Spacer(Modifier.height(6.dp))
                        Text("Accent Tint", style = MaterialTheme.typography.labelMedium, color = VansycColors.SilverMist)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LYRIC_ACCENT_SWATCHES.forEachIndexed { idx, (swatch, _) ->
                                Box(
                                    modifier =
                                        Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (idx == selectedAccentIdx) 2.5.dp else 1.dp,
                                                color = if (idx == selectedAccentIdx) VansycColors.PureWhite else VansycColors.PureWhite.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ).clickable { selectedAccentIdx = idx },
                                )
                            }
                        }
                    }

                    Text(
                        text = "Licensing Note: Please respect copyright and artist rights when sharing lyric excerpts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.MutedSilver,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Bottom Save & Share bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        enabled = !isExporting && lyricText.isNotBlank(),
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val uri =
                                    runCatching {
                                        val bmp =
                                            VansycLyricCardRenderer.renderBitmap(
                                                context = context,
                                                title = songTitle,
                                                artist = songArtist,
                                                artworkUrl = artworkUrl,
                                                lyricText = lyricText,
                                                format = format,
                                                typography = typography,
                                                position = position,
                                                glassTheme = glassTheme,
                                                blurAmount = blurAmount,
                                                accentArgb = activeAccentArgb,
                                            )
                                        PosterrCompositor.saveToGallery(
                                            context = context,
                                            bitmap = bmp,
                                            filename = "VANSYC_Lyric_${System.currentTimeMillis()}.png",
                                        )
                                    }.getOrNull()
                                isExporting = false
                                Toast.makeText(
                                    context,
                                    if (uri != null) "Saved ${format.label} PNG to Pictures/VANSYC" else "Failed to save lyric card",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("lyric_maker_save"),
                    ) {
                        Text(if (isExporting) "Rendering..." else "Save PNG", color = VansycColors.PureWhite)
                    }
                    Button(
                        enabled = !isExporting && lyricText.isNotBlank(),
                        onClick = {
                            scope.launch {
                                isExporting = true
                                runCatching {
                                    val bmp =
                                        VansycLyricCardRenderer.renderBitmap(
                                            context = context,
                                            title = songTitle,
                                            artist = songArtist,
                                            artworkUrl = artworkUrl,
                                            lyricText = lyricText,
                                            format = format,
                                            typography = typography,
                                            position = position,
                                            glassTheme = glassTheme,
                                            blurAmount = blurAmount,
                                            accentArgb = activeAccentArgb,
                                        )
                                    PosterrCompositor.sharePoster(context, bmp)
                                }
                                isExporting = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = studio.accentPreset.primaryColor),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("lyric_maker_share"),
                    ) {
                        Text("Share Story", color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showSongPicker) {
        LyricMakerSongPickerSheet(
            songs = librarySongs,
            onSelect = { song ->
                songTitle = song.title
                songArtist = song.artists.joinToString(", ") { it.name }.ifBlank { "VANSYC" }
                artworkUrl = song.thumbnailUrl
                showSongPicker = false
            },
            onDismiss = { showSongPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricMakerSongPickerSheet(
    songs: List<Song>,
    onSelect: (Song) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered =
        remember(songs, query) {
            if (query.isBlank()) {
                songs
            } else {
                songs.filter { s ->
                    s.title.contains(query, ignoreCase = true) ||
                        s.artists.any { it.name.contains(query, ignoreCase = true) }
                }
            }
        }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        CompositionLocalProvider(LocalVansycDarkSurface provides true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Choose Song from Library", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = VansycColors.PureWhite)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search title or artist...", color = VansycColors.MutedSilver) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = vansycTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            if (filtered.isEmpty()) {
                Text(
                    text = "No matching tracks in your library yet. Play or save songs first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered.take(80), key = { it.id }) { song ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .vansycRoleGlass(role = VansycGlassRole.SETTINGS_FROST, shape = RoundedCornerShape(16.dp))
                                    .clickable { onSelect(song) }
                                    .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                url = song.thumbnailUrl,
                                contentDescription = song.title,
                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VansycColors.SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        }
    }
}
