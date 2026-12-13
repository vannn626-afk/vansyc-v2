/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.MediaPlayer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.ui.vansyc.VansycAmbientBackdrop
import com.metrolist.android.ui.vansyc.VansycArtworkColorExtractor
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycGlassRole
import com.metrolist.android.ui.vansyc.VansycLogoMark
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycFilterChipBorder
import com.metrolist.android.ui.vansyc.vansycFilterChipColors
import com.metrolist.android.ui.vansyc.vansycRoleGlass
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.android.ui.vansyc.vansycTextFieldColors
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.posterr_saved_gallery
import com.metrolist.shared.generated.resources.posterr_segmentation_failed
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private enum class PosterrEditMode(val label: String) {
    CARDS("Cards"),
    LIVE("Live Photo"),
    MASK("Depth Mask"),
    CANVAS("Canvas"),
}

private data class PosterrTemplatePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val aspectRatio: PosterrAspectRatio,
    val cardStyle: PosterrCardStyle,
    val enableLiveMode: Boolean = false,
)

private val POSTERR_TEMPLATES =
    listOf(
        PosterrTemplatePreset(
            id = "live_motion_glass",
            title = "Live Motion Glass",
            subtitle = "Floating Liquid Glass cards, lyric player & custom music clip",
            aspectRatio = PosterrAspectRatio.STORY_9_16,
            cardStyle = PosterrCardStyle.LIQUID_GLASS,
            enableLiveMode = true,
        ),
        PosterrTemplatePreset(
            id = "story_glass",
            title = "9:16 Depth Story",
            subtitle = "Liquid Glass cards behind subject",
            aspectRatio = PosterrAspectRatio.STORY_9_16,
            cardStyle = PosterrCardStyle.LIQUID_GLASS,
        ),
        PosterrTemplatePreset(
            id = "vinyl_story",
            title = "Vinyl Spin Story",
            subtitle = "Floating vinyl disc + album sleeve",
            aspectRatio = PosterrAspectRatio.STORY_9_16,
            cardStyle = PosterrCardStyle.MINIMAL_PLAYER,
        ),
        PosterrTemplatePreset(
            id = "editorial_4_5",
            title = "4:5 Editorial",
            subtitle = "Album poster framing & depth",
            aspectRatio = PosterrAspectRatio.PORTRAIT_4_5,
            cardStyle = PosterrCardStyle.ALBUM_ARTWORK,
        ),
        PosterrTemplatePreset(
            id = "crystal_blue",
            title = "Crystal Sapphire",
            subtitle = "VANSYC Electric Blue glass cards",
            aspectRatio = PosterrAspectRatio.STORY_9_16,
            cardStyle = PosterrCardStyle.CRYSTAL_BLUE,
        ),
        PosterrTemplatePreset(
            id = "obsidian_4_5",
            title = "Minimal Obsidian",
            subtitle = "Ultra-clean dark matte optical card",
            aspectRatio = PosterrAspectRatio.PORTRAIT_4_5,
            cardStyle = PosterrCardStyle.PREMIUM_DARK,
        ),
        PosterrTemplatePreset(
            id = "square_pill",
            title = "1:1 Now Playing",
            subtitle = "Square frame + floating pill",
            aspectRatio = PosterrAspectRatio.SQUARE_1_1,
            cardStyle = PosterrCardStyle.COMPACT_NOW_PLAYING,
        ),
    )

private val POSTERR_ACCENT_SWATCHES =
    listOf(
        Color(0xFF3985FF) to AndroidColor.rgb(57, 133, 255),
        Color(0xFF72ACFF) to AndroidColor.rgb(114, 172, 255),
        Color(0xFF56B6FF) to AndroidColor.rgb(86, 182, 255),
        Color(0xFF1E5ED6) to AndroidColor.rgb(30, 94, 214),
        Color(0xFFFFFFFF) to AndroidColor.WHITE,
        Color(0xFFBFC7D5) to AndroidColor.rgb(191, 199, 213),
    )

private const val MAX_MASK_HISTORY = 8
private const val MAX_CARD_HISTORY = 20

/**
 * VANSYC Posterr 3.0 — Dedicated Landing Page + Real 3-Layer Depth Poster Studio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycPosterrScreen(
    playlistId: String? = null,
    seedSongIds: List<String> = emptyList(),
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor

    val database: MusicDatabase = koinInject()
    val playerViewModel: PlayerViewModel = koinInject()
    val playerUiState by playerViewModel.uiState.collectAsState()
    val playerConnection = LocalPlayerConnection.current
    val currentPlayingSong = playerConnection?.currentSong?.collectAsState()?.value
    val queueSongs = playerConnection?.queueSongs?.collectAsState()?.value.orEmpty()

    val playingLyricLines =
        remember(playerUiState.lyrics, playerUiState.rawLyrics) {
            val raw =
                LyricsUtils
                    .toPlainText(playerUiState.lyrics)
                    .ifBlank { playerUiState.rawLyrics.orEmpty() }
            raw
                .lines()
                .map { line -> line.replace(Regex("\\[\\d{1,2}:\\d{2}(?:\\.\\d{1,3})?\\]"), "").trim() }
                .filter { it.isNotBlank() }
                .take(10)
        }

    val engine = remember(context) { PosterrSegmentationEngine(context) }
    DisposableEffect(engine) { onDispose { engine.close() } }

    var originalPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var rawConfidence by remember { mutableStateOf<FloatArray?>(null) }
    var alphaMask by remember { mutableStateOf<Bitmap?>(null) }
    var foregroundCutout by remember { mutableStateOf<Bitmap?>(null) }
    var compositePreview by remember { mutableStateOf<Bitmap?>(null) }
    var maskRevision by remember { mutableIntStateOf(0) }

    val maskUndoStack = remember { mutableStateListOf<Bitmap>() }
    val maskRedoStack = remember { mutableStateListOf<Bitmap>() }
    val cardUndoStack = remember { mutableStateListOf<List<PosterrCardModel>>() }
    val cardRedoStack = remember { mutableStateListOf<List<PosterrCardModel>>() }

    var isSegmenting by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var segmentProgress by remember { mutableFloatStateOf(0f) }
    var segmentationNotice by remember { mutableStateOf<String?>(null) }

    var cards by remember { mutableStateOf<List<PosterrCardModel>>(emptyList()) }
    var textOverlays by remember { mutableStateOf<List<PosterrTextOverlay>>(emptyList()) }
    var selectedCardIndex by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(PosterrEditMode.CARDS) }
    var defaultCardStyle by remember { mutableStateOf(PosterrCardStyle.LIQUID_GLASS) }
    var inspectorExpanded by remember { mutableStateOf(true) }

    var brushAddsForeground by remember { mutableStateOf(true) }
    var brushSizePx by remember { mutableFloatStateOf(44f) }
    var edgeFeather by remember { mutableFloatStateOf(0.25f) }
    var maskThreshold by remember { mutableFloatStateOf(0.50f) }

    var tuning by remember { mutableStateOf(PosterrBackgroundTuning()) }
    var liveConfig by remember { mutableStateOf(PosterrLiveConfig()) }
    var isLivePreviewPlaying by remember { mutableStateOf(true) }
    var isAudioPreviewPlaying by remember { mutableStateOf(false) }
    var showLiveExportSheet by remember { mutableStateOf(false) }
    var liveExportProgress by remember { mutableFloatStateOf(0f) }
    var liveExportStatus by remember { mutableStateOf("") }
    var showMusicPicker by remember { mutableStateOf(false) }
    var replacingCardIndex by remember { mutableStateOf<Int?>(null) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
    var previewBoxSize by remember { mutableStateOf(IntSize.Zero) }

    // Real saved recent posters from PosterrProjectStore
    var savedPosters by remember { mutableStateOf<List<SavedPosterrEntry>>(emptyList()) }
    var recentReloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(recentReloadTick) {
        savedPosters = PosterrProjectStore.loadRecent(context)
    }

    val savedMessage = stringResource(Res.string.posterr_saved_gallery)
    val segFailedMessage = stringResource(Res.string.posterr_segmentation_failed)

    BackHandler(enabled = originalPhoto != null) {
        isAudioPreviewPlaying = false
        originalPhoto = null
        foregroundCutout = null
        alphaMask = null
        compositePreview = null
        rawConfidence = null
    }

    fun pushMaskSnapshot() {
        val current = alphaMask ?: return
        if (maskUndoStack.size >= MAX_MASK_HISTORY) maskUndoStack.removeAt(0)
        maskUndoStack.add(engine.copyMask(current))
        maskRedoStack.clear()
    }

    fun pushCardSnapshot() {
        if (cardUndoStack.size >= MAX_CARD_HISTORY) cardUndoStack.removeAt(0)
        cardUndoStack.add(cards)
        cardRedoStack.clear()
    }

    fun updateCardsWithHistory(
        newCards: List<PosterrCardModel>,
        recordHistory: Boolean = true,
    ) {
        if (recordHistory) pushCardSnapshot()
        cards = newCards
        selectedCardIndex = if (cards.isNotEmpty()) selectedCardIndex.coerceIn(0, cards.lastIndex) else 0
    }

    fun performUndo() {
        if (editMode == PosterrEditMode.MASK && maskUndoStack.isNotEmpty()) {
            val photo = originalPhoto ?: return
            alphaMask?.let { maskRedoStack.add(engine.copyMask(it)) }
            val restored = maskUndoStack.removeAt(maskUndoStack.lastIndex)
            alphaMask = restored
            scope.launch {
                foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(photo, restored) }
                maskRevision++
            }
        } else if (cardUndoStack.isNotEmpty()) {
            cardRedoStack.add(cards)
            cards = cardUndoStack.removeAt(cardUndoStack.lastIndex)
            selectedCardIndex = selectedCardIndex.coerceIn(0, cards.lastIndex.coerceAtLeast(0))
        }
    }

    fun performRedo() {
        if (editMode == PosterrEditMode.MASK && maskRedoStack.isNotEmpty()) {
            val photo = originalPhoto ?: return
            alphaMask?.let { maskUndoStack.add(engine.copyMask(it)) }
            val restored = maskRedoStack.removeAt(maskRedoStack.lastIndex)
            alphaMask = restored
            scope.launch {
                foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(photo, restored) }
                maskRevision++
            }
        } else if (cardRedoStack.isNotEmpty()) {
            cardUndoStack.add(cards)
            cards = cardRedoStack.removeAt(cardRedoStack.lastIndex)
            selectedCardIndex = selectedCardIndex.coerceIn(0, cards.lastIndex.coerceAtLeast(0))
        }
    }

    // Seed initial card when seedSongIds were explicitly provided (checks active player, queue, AND database)
    LaunchedEffect(seedSongIds, currentPlayingSong, queueSongs) {
        if (cards.isEmpty() && seedSongIds.isNotEmpty()) {
            val fromPlayer =
                buildList {
                    currentPlayingSong?.takeIf { it.id in seedSongIds }?.let { add(it.toPosterrTrack("Now Playing")) }
                    queueSongs.filter { it.id in seedSongIds }.forEach { add(it.toPosterrTrack("Queue")) }
                }
            val missingIds = seedSongIds.filter { id -> fromPlayer.none { it.id == id } }
            val fromDb =
                if (missingIds.isNotEmpty()) {
                    runCatching { database.dao().getSongsByIds(missingIds).map { it.toPosterrTrack("Library") } }
                        .getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            val seeded = (fromPlayer + fromDb).distinctBy { it.id }.take(3)
            if (seeded.isNotEmpty()) {
                cards = seeded.mapIndexed { idx, track -> buildCardFromTrack(context, track, idx, defaultCardStyle) }
            }
        }
    }

    // Re-render live 3-layer composite preview (static or smooth floating motion loop)
    LaunchedEffect(
        originalPhoto,
        foregroundCutout,
        cards,
        textOverlays,
        tuning,
        maskRevision,
        liveConfig,
        isLivePreviewPlaying,
        editMode,
    ) {
        val photo = originalPhoto ?: return@LaunchedEffect
        val liveActive = liveConfig.enabled && editMode != PosterrEditMode.MASK
        if (!liveActive || !isLivePreviewPlaying) {
            compositePreview =
                withContext(Dispatchers.Default) {
                    val (prevW, prevH) =
                        PosterrCompositor.resolveOutputDimensions(
                            photoWidth = photo.width,
                            photoHeight = photo.height,
                            aspectRatio = tuning.aspectRatio,
                            maxEdge = 960,
                        )
                    PosterrCompositor.renderComposite(
                        originalPhoto = photo,
                        foregroundCutout = foregroundCutout,
                        cards = cards,
                        tuning = tuning,
                        outputWidth = prevW,
                        outputHeight = prevH,
                        alphaMaskForOverlay = if (editMode == PosterrEditMode.MASK) alphaMask else null,
                        textOverlays = textOverlays,
                        animationTimeSec = if (liveConfig.enabled) 0f else null,
                        liveConfig = if (liveConfig.enabled) liveConfig else null,
                    )
                }
            return@LaunchedEffect
        }

        val durationSec = liveConfig.durationSec.coerceIn(4, 15).toFloat()
        val startNanos = System.nanoTime()
        while (isActive) {
            val elapsedSec = ((System.nanoTime() - startNanos) / 1_000_000_000f) % durationSec
            val frame =
                withContext(Dispatchers.Default) {
                    val (prevW, prevH) =
                        PosterrCompositor.resolveOutputDimensions(
                            photoWidth = photo.width,
                            photoHeight = photo.height,
                            aspectRatio = tuning.aspectRatio,
                            maxEdge = 640,
                        )
                    PosterrCompositor.renderComposite(
                        originalPhoto = photo,
                        foregroundCutout = foregroundCutout,
                        cards = cards,
                        tuning = tuning,
                        outputWidth = prevW,
                        outputHeight = prevH,
                        alphaMaskForOverlay = null,
                        textOverlays = textOverlays,
                        animationTimeSec = elapsedSec,
                        liveConfig = liveConfig,
                    )
                }
            compositePreview = frame
            delay(55L)
        }
    }

    // Real trimmed audio clip preview using Android MediaPlayer
    LaunchedEffect(
        isAudioPreviewPlaying,
        liveConfig.audioUri,
        liveConfig.audioStartMs,
        liveConfig.durationSec,
        originalPhoto,
    ) {
        val uri = liveConfig.audioUri
        if (!isAudioPreviewPlaying || uri == null || originalPhoto == null) return@LaunchedEffect
        val startMs = liveConfig.audioStartMs.coerceAtLeast(0L)
        val endMs = startMs + liveConfig.durationSec.coerceIn(4, 15) * 1000L
        var mediaPlayer: MediaPlayer? = null
        try {
            val prepared =
                withContext(Dispatchers.IO) {
                    runCatching {
                        MediaPlayer().apply {
                            setDataSource(context, uri)
                            prepare()
                            val safeStart = startMs.coerceAtMost(duration.toLong().coerceAtLeast(0L))
                            seekTo(safeStart.toInt())
                            start()
                        }
                    }.getOrNull()
                }
            if (prepared == null) {
                isAudioPreviewPlaying = false
                Toast.makeText(context, "Unable to preview this audio file.", Toast.LENGTH_SHORT).show()
                return@LaunchedEffect
            }
            mediaPlayer = prepared
            while (isActive && isAudioPreviewPlaying) {
                delay(120L)
                val pos = runCatching { prepared.currentPosition.toLong() }.getOrDefault(endMs)
                if (!prepared.isPlaying || pos >= endMs) {
                    runCatching {
                        prepared.seekTo(startMs.toInt())
                        if (!prepared.isPlaying) prepared.start()
                    }
                }
            }
        } finally {
            runCatching { mediaPlayer?.stop() }
            runCatching { mediaPlayer?.release() }
        }
    }

    val audioPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val (label, durationMs) =
                    withContext(Dispatchers.IO) {
                        val name = PosterrLiveEncoder.resolveAudioDisplayName(context, uri)
                        val dur = PosterrLiveEncoder.probeAudioDurationMs(context, uri)
                        name to dur
                    }
                isAudioPreviewPlaying = false
                liveConfig =
                    liveConfig.copy(
                        enabled = true,
                        audioUri = uri,
                        audioLabel = label,
                        audioDurationMs = durationMs,
                        audioStartMs = 0L,
                    )
                Toast.makeText(context, "Audio added: $label", Toast.LENGTH_SHORT).show()
            }
        }

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                isSegmenting = true
                segmentProgress = 0.08f
                segmentationNotice = null
                maskUndoStack.clear()
                maskRedoStack.clear()
                runCatching {
                    val decoded = engine.decodeOrientedBitmap(uri, maxDimension = 1800)
                    originalPhoto = decoded
                    val result =
                        engine.segmentForeground(
                            original = decoded,
                            threshold = maskThreshold,
                            edgeSoftness = edgeFeather,
                            onProgress = { segmentProgress = it },
                        )
                    rawConfidence = result.confidenceValues
                    alphaMask = result.alphaMask
                    foregroundCutout =
                        withContext(Dispatchers.Default) {
                            engine.buildForegroundCutout(decoded, result.alphaMask)
                        }
                    maskRevision++
                    if (!result.subjectDetected) {
                        segmentationNotice = "No dominant subject detected — refine manually in Depth Mask mode."
                    }
                }.onFailure {
                    segmentationNotice = segFailedMessage
                    Toast.makeText(context, segFailedMessage, Toast.LENGTH_LONG).show()
                }
                isSegmenting = false
            }
        }

    fun launchPhotoPicker() {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun applyTemplateAndPick(template: PosterrTemplatePreset) {
        defaultCardStyle = template.cardStyle
        tuning = tuning.copy(aspectRatio = template.aspectRatio)
        liveConfig = liveConfig.copy(enabled = template.enableLiveMode)
        if (template.enableLiveMode) {
            editMode = PosterrEditMode.LIVE
            isLivePreviewPlaying = true
        }
        if (cards.isNotEmpty()) {
            cards = cards.map { it.copy(style = template.cardStyle) }
        }
        launchPhotoPicker()
    }

    Scaffold(
        containerColor = VansycColors.ObsidianBlack,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "VANSYC POSTERR",
                            style = MaterialTheme.typography.labelSmall,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text =
                                when {
                                    originalPhoto == null -> "Depth Music Studio"
                                    liveConfig.enabled -> "Live Motion Studio"
                                    else -> "3-Layer Editor"
                                },
                            style = MaterialTheme.typography.titleMedium,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (originalPhoto != null) {
                                isAudioPreviewPlaying = false
                                originalPhoto = null
                                foregroundCutout = null
                                alphaMask = null
                                compositePreview = null
                            } else {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.testTag("posterr_back_button"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = VansycColors.PureWhite,
                        )
                    }
                },
                actions = {
                    if (originalPhoto != null) {
                        val canUndo = if (editMode == PosterrEditMode.MASK) maskUndoStack.isNotEmpty() else cardUndoStack.isNotEmpty()
                        val canRedo = if (editMode == PosterrEditMode.MASK) maskRedoStack.isNotEmpty() else cardRedoStack.isNotEmpty()
                        TextButton(enabled = canUndo, onClick = { performUndo() }) {
                            Text("Undo", color = if (canUndo) softAccent else VansycColors.SilverMist.copy(alpha = 0.35f))
                        }
                        TextButton(enabled = canRedo, onClick = { performRedo() }) {
                            Text("Redo", color = if (canRedo) softAccent else VansycColors.SilverMist.copy(alpha = 0.35f))
                        }
                    }
                    IconButton(
                        onClick = { showTutorial = true },
                        modifier = Modifier.testTag("posterr_help_button"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Info,
                            contentDescription = "How Posterr works",
                            tint = softAccent,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        VansycAmbientBackdrop(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            accent = accent,
        ) {
            val activePhoto = originalPhoto
            if (activePhoto == null) {
                // =========================================================
                // DEDICATED POSTERR 3.0 LANDING SCREEN
                // =========================================================
                PosterrLandingScreen(
                    accent = accent,
                    softAccent = softAccent,
                    savedPosters = savedPosters,
                    onCreateNew = { launchPhotoPicker() },
                    onPickTemplate = { applyTemplateAndPick(it) },
                    onOpenTutorial = { showTutorial = true },
                    onShareSaved = { entry ->
                        scope.launch {
                            val bmp = PosterrProjectStore.decodeThumbnail(entry.file, maxEdge = 2048)
                            if (bmp != null) PosterrCompositor.sharePoster(context, bmp)
                        }
                    },
                    onDeleteSaved = { entry ->
                        scope.launch {
                            PosterrProjectStore.delete(entry.file)
                            recentReloadTick++
                        }
                    },
                )
            } else {
                // =========================================================
                // POSTERR 3.0 FULL 3-LAYER EDITOR
                // =========================================================
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isSegmenting) {
                        LinearProgressIndicator(
                            progress = { segmentProgress.coerceIn(0.05f, 1f) },
                            color = accent,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                        )
                    }
                    segmentationNotice?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            color = softAccent,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    // Primary Interactive 3-Layer Canvas
                    val previewAspect =
                        tuning.aspectRatio.ratio
                            ?: (activePhoto.width.toFloat() / activePhoto.height.coerceAtLeast(1).toFloat()).coerceIn(0.56f, 1.5f)
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .aspectRatio(previewAspect)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                                    .background(VansycColors.DeepGraphite)
                                    .onSizeChanged { previewBoxSize = it }
                                    .pointerInput(editMode, cards, previewBoxSize) {
                                        if (editMode == PosterrEditMode.CARDS && cards.size > 1) {
                                            detectTapGestures { offset ->
                                                val w = previewBoxSize.width.coerceAtLeast(1).toFloat()
                                                val h = previewBoxSize.height.coerceAtLeast(1).toFloat()
                                                val tapX = offset.x / w
                                                val tapY = offset.y / h
                                                val nearestIdx =
                                                    cards.indices.minByOrNull { idx ->
                                                        val dx = cards[idx].normalizedX - tapX
                                                        val dy = cards[idx].normalizedY - tapY
                                                        dx * dx + dy * dy
                                                    }
                                                if (nearestIdx != null) {
                                                    selectedCardIndex = nearestIdx
                                                }
                                            }
                                        }
                                    }.pointerInput(editMode, selectedCardIndex, cards.size, previewBoxSize) {
                                        if (editMode == PosterrEditMode.CARDS && cards.isNotEmpty()) {
                                            detectTransformGestures { _, pan, zoom, rotation ->
                                                val w = previewBoxSize.width.coerceAtLeast(1).toFloat()
                                                val h = previewBoxSize.height.coerceAtLeast(1).toFloat()
                                                val idx = selectedCardIndex.coerceIn(0, cards.lastIndex)
                                                val current = cards[idx]
                                                val updated =
                                                    current.copy(
                                                        normalizedX = (current.normalizedX + pan.x / w).coerceIn(0.06f, 0.94f),
                                                        normalizedY = (current.normalizedY + pan.y / h).coerceIn(0.06f, 0.94f),
                                                        scale = (current.scale * zoom).coerceIn(0.45f, 2.2f),
                                                        rotationZDeg = (current.rotationZDeg + rotation).coerceIn(-60f, 60f),
                                                    )
                                                cards = cards.toMutableList().also { it[idx] = updated }
                                            }
                                        }
                                    }.pointerInput(editMode, brushAddsForeground, brushSizePx, edgeFeather, previewBoxSize, tuning.aspectRatio) {
                                        if (editMode == PosterrEditMode.MASK) {
                                            detectDragGestures(
                                                onDragStart = { pushMaskSnapshot() },
                                                onDrag = { change, _ ->
                                                    val photo = originalPhoto ?: return@detectDragGestures
                                                    val mask = alphaMask ?: return@detectDragGestures
                                                    val bw = previewBoxSize.width.coerceAtLeast(1).toFloat()
                                                    val bh = previewBoxSize.height.coerceAtLeast(1).toFloat()
                                                    val (outW, outH) =
                                                        PosterrCompositor.resolveOutputDimensions(
                                                            photo.width,
                                                            photo.height,
                                                            tuning.aspectRatio,
                                                        )
                                                    val crop = PosterrCompositor.computeCenterCropRect(mask.width, mask.height, outW, outH)
                                                    val mx = crop.left + (change.position.x / bw).coerceIn(0f, 1f) * crop.width()
                                                    val my = crop.top + (change.position.y / bh).coerceIn(0f, 1f) * crop.height()
                                                    val scaledBrush = brushSizePx * (crop.width().toFloat() / bw)
                                                    engine.applyBrushStroke(
                                                        mask = mask,
                                                        xPx = mx,
                                                        yPx = my,
                                                        radiusPx = scaledBrush,
                                                        addForeground = brushAddsForeground,
                                                        feather = edgeFeather,
                                                    )
                                                    foregroundCutout = engine.buildForegroundCutout(photo, mask)
                                                    maskRevision++
                                                },
                                            )
                                        }
                                    }.testTag("posterr_live_canvas"),
                            contentAlignment = Alignment.Center,
                        ) {
                            compositePreview?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Posterr 3-layer composite preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Floating LIVE indicator + play/pause preview pill
                            if (liveConfig.enabled) {
                                Row(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopStart)
                                            .padding(12.dp)
                                            .vansycRoleGlass(VansycGlassRole.DOCK, CircleShape)
                                            .clip(CircleShape)
                                            .clickable { isLivePreviewPlaying = !isLivePreviewPlaying }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("posterr_live_play_pause"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isLivePreviewPlaying) softAccent else VansycColors.SilverMist),
                                    )
                                    Text(
                                        text = if (isLivePreviewPlaying) "LIVE • ${liveConfig.durationSec}s" else "LIVE PAUSED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VansycColors.PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    )
                                    Icon(
                                        imageVector = if (isLivePreviewPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                        contentDescription = if (isLivePreviewPlaying) "Pause live preview" else "Play live preview",
                                        tint = softAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }

                            // Helpful prompt badge if no music card added yet
                            if (cards.isEmpty()) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(14.dp)
                                            .vansycRoleGlass(VansycGlassRole.DOCK, CircleShape)
                                            .clip(CircleShape)
                                            .clickable { showMusicPicker = true }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "Tap + ADD MUSIC to float a track behind your subject",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VansycColors.PureWhite,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    // PROMINENT PRIMARY ACTION BAR (+ ADD MUSIC, + TEXT, SAVE, SHARE)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { showMusicPicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1.35f).defaultMinSize(minHeight = 46.dp).testTag("posterr_add_music_cta"),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Default.Add,
                                contentDescription = null,
                                tint = VansycColors.PureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "ADD MUSIC",
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = { showAddTextDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp).testTag("posterr_add_text_cta"),
                        ) {
                            Text("+ Text", color = softAccent, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            enabled = !isExporting,
                            onClick = {
                                if (liveConfig.enabled) {
                                    isAudioPreviewPlaying = false
                                    showLiveExportSheet = true
                                } else {
                                    scope.launch {
                                        isExporting = true
                                        runCatching {
                                            val finalBmp =
                                                withContext(Dispatchers.Default) {
                                                    PosterrCompositor.renderComposite(
                                                        originalPhoto = activePhoto,
                                                        foregroundCutout = foregroundCutout,
                                                        cards = cards,
                                                        tuning = tuning.copy(showMaskOverlay = false),
                                                        textOverlays = textOverlays,
                                                    )
                                                }
                                            PosterrCompositor.saveToGallery(context, finalBmp)
                                            val label = cards.firstOrNull()?.title ?: "Depth Poster"
                                            PosterrProjectStore.archivePoster(context, finalBmp, label)
                                            recentReloadTick++
                                            Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
                                        }
                                        isExporting = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VansycColors.DeepGraphite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp).testTag("posterr_export_save"),
                        ) {
                            Text(
                                text =
                                    when {
                                        isExporting -> "..."
                                        liveConfig.enabled -> "Live"
                                        else -> "Save"
                                    },
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        IconButton(
                            enabled = !isExporting,
                            onClick = {
                                if (liveConfig.enabled) {
                                    isAudioPreviewPlaying = false
                                    showLiveExportSheet = true
                                } else {
                                    scope.launch {
                                        isExporting = true
                                        runCatching {
                                            val finalBmp =
                                                withContext(Dispatchers.Default) {
                                                    PosterrCompositor.renderComposite(
                                                        originalPhoto = activePhoto,
                                                        foregroundCutout = foregroundCutout,
                                                        cards = cards,
                                                        tuning = tuning.copy(showMaskOverlay = false),
                                                        textOverlays = textOverlays,
                                                    )
                                                }
                                            PosterrCompositor.sharePoster(context, finalBmp)
                                        }
                                        isExporting = false
                                    }
                                }
                            },
                            modifier =
                                Modifier
                                    .size(46.dp)
                                    .vansycRoleGlass(VansycGlassRole.CRYSTAL_CONTROL, RoundedCornerShape(16.dp))
                                    .testTag("posterr_export_share"),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.Share,
                                contentDescription = "Share poster",
                                tint = softAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Mode Tabs + Collapsible Optical Liquid Glass Inspector Panel
                    VansycGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        level = VansycGlassLevel.FLOATING,
                        contentPadding = 12.dp,
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = if (inspectorExpanded) 264.dp else 54.dp)
                                    .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PosterrEditMode.entries.forEach { mode ->
                                        val isModeSelected = editMode == mode
                                        FilterChip(
                                            selected = isModeSelected,
                                            onClick = {
                                                editMode = mode
                                                inspectorExpanded = true
                                                tuning = tuning.copy(showMaskOverlay = mode == PosterrEditMode.MASK)
                                            },
                                            label = { Text(mode.label) },
                                            colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                            border = vansycFilterChipBorder(selected = isModeSelected, softAccent = softAccent),
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("posterr_mode_${mode.name.lowercase()}"),
                                        )
                                    }
                                }
                                TextButton(onClick = { launchPhotoPicker() }) {
                                    Text("Photo", color = softAccent, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = { inspectorExpanded = !inspectorExpanded },
                                    modifier = Modifier.testTag("posterr_toggle_inspector"),
                                ) {
                                    Text(
                                        text = if (inspectorExpanded) "Hide" else "Tools",
                                        color = VansycColors.SilverMist,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }

                            if (inspectorExpanded) {
                                when (editMode) {
                                    PosterrEditMode.CARDS -> {
                                        if (cards.isEmpty()) {
                                            Text(
                                                text = "Tap + ADD MUSIC above to search YouTube Music, pick playing/recent songs, or import local device tracks.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = VansycColors.SilverMist,
                                            )
                                        } else {
                                            val activeIdx = selectedCardIndex.coerceIn(0, cards.lastIndex)
                                            val activeCard = cards[activeIdx]

                                            // Card Selector + Replace + Layer Order + Delete
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                cards.forEachIndexed { idx, card ->
                                                    val isCardSelected = idx == activeIdx
                                                    FilterChip(
                                                        selected = isCardSelected,
                                                        onClick = { selectedCardIndex = idx },
                                                        label = {
                                                            Text(
                                                                text = "${idx + 1}. ${card.title}",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        },
                                                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                        border = vansycFilterChipBorder(selected = isCardSelected, softAccent = softAccent),
                                                        shape = CircleShape,
                                                    )
                                                }
                                                FilterChip(
                                                    selected = false,
                                                    onClick = {
                                                        replacingCardIndex = activeIdx
                                                        showMusicPicker = true
                                                    },
                                                    label = { Text("Replace") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                    shape = CircleShape,
                                                    modifier = Modifier.testTag("posterr_replace_card"),
                                                )
                                                FilterChip(
                                                    selected = activeCard.behindSubject,
                                                    onClick = {
                                                        val updated = cards.toMutableList()
                                                        updated[activeIdx] = activeCard.copy(behindSubject = !activeCard.behindSubject)
                                                        updateCardsWithHistory(updated)
                                                    },
                                                    label = {
                                                        Text(if (activeCard.behindSubject) "Behind Subject" else "In Front")
                                                    },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = activeCard.behindSubject, softAccent = softAccent),
                                                    shape = CircleShape,
                                                    modifier = Modifier.testTag("posterr_layer_depth_toggle"),
                                                )
                                                if (cards.size > 1 && activeIdx < cards.lastIndex) {
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = {
                                                            val list = cards.toMutableList()
                                                            val item = list.removeAt(activeIdx)
                                                            list.add(activeIdx + 1, item)
                                                            updateCardsWithHistory(list)
                                                            selectedCardIndex = activeIdx + 1
                                                        },
                                                        label = { Text("Front") },
                                                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                        border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                        shape = CircleShape,
                                                    )
                                                }
                                                if (cards.size > 1 && activeIdx > 0) {
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = {
                                                            val list = cards.toMutableList()
                                                            val item = list.removeAt(activeIdx)
                                                            list.add(activeIdx - 1, item)
                                                            updateCardsWithHistory(list)
                                                            selectedCardIndex = activeIdx - 1
                                                        },
                                                        label = { Text("Back") },
                                                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                        border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                        shape = CircleShape,
                                                    )
                                                }
                                                FilterChip(
                                                    selected = false,
                                                    onClick = {
                                                        val list = cards.toMutableList().also { it.removeAt(activeIdx) }
                                                        updateCardsWithHistory(list)
                                                    },
                                                    label = { Text("Remove") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                    shape = CircleShape,
                                                )
                                            }

                                            // 7 Card Style Chips
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                PosterrCardStyle.entries.forEach { style ->
                                                    val isStyleSelected = activeCard.style == style
                                                    FilterChip(
                                                        selected = isStyleSelected,
                                                        onClick = {
                                                            val updated = cards.toMutableList()
                                                            updated[activeIdx] = activeCard.copy(style = style)
                                                            updateCardsWithHistory(updated)
                                                        },
                                                        label = { Text(style.label) },
                                                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                        border = vansycFilterChipBorder(selected = isStyleSelected, softAccent = softAccent),
                                                        shape = CircleShape,
                                                        modifier = Modifier.testTag("posterr_style_${style.name.lowercase()}"),
                                                    )
                                                }
                                            }

                                            // Tint Swatches + Waveform / Progress toggles
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("Tint", style = MaterialTheme.typography.labelSmall, color = VansycColors.SilverMist)
                                                FilterChip(
                                                    selected = false,
                                                    onClick = {
                                                        val extracted = VansycArtworkColorExtractor.extractHarmonizedAccent(activeCard.artwork)
                                                        val updated = cards.toMutableList()
                                                        updated[activeIdx] = activeCard.copy(customAccentArgb = extracted)
                                                        updateCardsWithHistory(updated, recordHistory = false)
                                                        Toast.makeText(
                                                            context,
                                                            if (activeCard.artwork != null) "Artwork harmony tint applied" else "Electric Blue tint applied",
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    },
                                                    label = { Text("Auto Tint") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                    shape = CircleShape,
                                                    modifier = Modifier.testTag("posterr_auto_harmony_tint"),
                                                )
                                                POSTERR_ACCENT_SWATCHES.forEach { (swatchColor, swatchArgb) ->
                                                    val selected = activeCard.customAccentArgb == swatchArgb
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .size(26.dp)
                                                                .clip(CircleShape)
                                                                .background(swatchColor)
                                                                .border(
                                                                    width = if (selected) 2.dp else 1.dp,
                                                                    color = if (selected) VansycColors.PureWhite else Color.White.copy(alpha = 0.25f),
                                                                    shape = CircleShape,
                                                                ).clickable {
                                                                    val updated = cards.toMutableList()
                                                                    updated[activeIdx] = activeCard.copy(customAccentArgb = swatchArgb)
                                                                    updateCardsWithHistory(updated, recordHistory = false)
                                                                },
                                                    )
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                FilterChip(
                                                    selected = activeCard.showWaveform,
                                                    onClick = {
                                                        val updated = cards.toMutableList()
                                                        updated[activeIdx] = activeCard.copy(showWaveform = !activeCard.showWaveform)
                                                        updateCardsWithHistory(updated, recordHistory = false)
                                                    },
                                                    label = { Text("Waveform") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = activeCard.showWaveform, softAccent = softAccent),
                                                    shape = CircleShape,
                                                )
                                                FilterChip(
                                                    selected = activeCard.showProgress,
                                                    onClick = {
                                                        val updated = cards.toMutableList()
                                                        updated[activeIdx] = activeCard.copy(showProgress = !activeCard.showProgress)
                                                        updateCardsWithHistory(updated, recordHistory = false)
                                                    },
                                                    label = { Text("Progress") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = activeCard.showProgress, softAccent = softAccent),
                                                    shape = CircleShape,
                                                )
                                            }

                                            CompactSliderRow(
                                                label = "Opacity",
                                                value = activeCard.opacity,
                                                range = 0.35f..1f,
                                                accent = accent,
                                                softAccent = softAccent,
                                                onValueChange = { v ->
                                                    cards = cards.toMutableList().also { it[activeIdx] = activeCard.copy(opacity = v) }
                                                },
                                            )
                                            CompactSliderRow(
                                                label = "3D Tilt",
                                                value = activeCard.perspectiveYDeg,
                                                range = -28f..28f,
                                                accent = accent,
                                                softAccent = softAccent,
                                                onValueChange = { v ->
                                                    cards = cards.toMutableList().also { it[activeIdx] = activeCard.copy(perspectiveYDeg = v) }
                                                },
                                            )
                                            CompactSliderRow(
                                                label = "Shadow",
                                                value = activeCard.shadowRadius,
                                                range = 0f..56f,
                                                accent = accent,
                                                softAccent = softAccent,
                                                onValueChange = { v ->
                                                    cards = cards.toMutableList().also { it[activeIdx] = activeCard.copy(shadowRadius = v) }
                                                },
                                            )
                                        }

                                        // Custom Text Overlays Quick Chips
                                        if (textOverlays.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                textOverlays.forEach { overlay ->
                                                    FilterChip(
                                                        selected = overlay.behindSubject,
                                                        onClick = {
                                                            textOverlays =
                                                                textOverlays.map {
                                                                    if (it.id == overlay.id) it.copy(behindSubject = !it.behindSubject) else it
                                                                }
                                                        },
                                                        label = {
                                                            Text(
                                                                "${overlay.text} (${if (overlay.behindSubject) "Behind" else "Front"})",
                                                                maxLines = 1,
                                                            )
                                                        },
                                                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                        border = vansycFilterChipBorder(selected = overlay.behindSubject, softAccent = softAccent),
                                                        shape = CircleShape,
                                                    )
                                                }
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { textOverlays = emptyList() },
                                                    label = { Text("Clear Text") },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                    shape = CircleShape,
                                                )
                                            }
                                        }
                                    }

                                    PosterrEditMode.MASK -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            FilterChip(
                                                selected = brushAddsForeground,
                                                onClick = { brushAddsForeground = true },
                                                label = { Text("Restore Subject") },
                                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                border = vansycFilterChipBorder(selected = brushAddsForeground, softAccent = softAccent),
                                                shape = CircleShape,
                                            )
                                            FilterChip(
                                                selected = !brushAddsForeground,
                                                onClick = { brushAddsForeground = false },
                                                label = { Text("Erase Mask") },
                                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                border = vansycFilterChipBorder(selected = !brushAddsForeground, softAccent = softAccent),
                                                shape = CircleShape,
                                            )
                                            FilterChip(
                                                selected = tuning.showMaskOverlay,
                                                onClick = { tuning = tuning.copy(showMaskOverlay = !tuning.showMaskOverlay) },
                                                label = { Text("Blue Tint") },
                                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                border = vansycFilterChipBorder(selected = tuning.showMaskOverlay, softAccent = softAccent),
                                                shape = CircleShape,
                                            )
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    val current = alphaMask ?: return@FilterChip
                                                    pushMaskSnapshot()
                                                    val inverted = engine.invertMask(current)
                                                    alphaMask = inverted
                                                    foregroundCutout = engine.buildForegroundCutout(activePhoto, inverted)
                                                    maskRevision++
                                                },
                                                label = { Text("Invert") },
                                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                border = vansycFilterChipBorder(selected = false, softAccent = softAccent),
                                                shape = CircleShape,
                                            )
                                        }
                                        CompactSliderRow(
                                            label = "Brush",
                                            value = brushSizePx,
                                            range = 14f..110f,
                                            accent = accent,
                                            softAccent = softAccent,
                                            onValueChange = { brushSizePx = it },
                                        )
                                        CompactSliderRow(
                                            label = "Feather",
                                            value = edgeFeather,
                                            range = 0.05f..0.45f,
                                            accent = accent,
                                            softAccent = softAccent,
                                            onValueChange = { feather ->
                                                edgeFeather = feather
                                                val conf = rawConfidence ?: return@CompactSliderRow
                                                scope.launch {
                                                    val refined = engine.refineMaskFromConfidence(activePhoto.width, activePhoto.height, conf, maskThreshold, feather)
                                                    alphaMask = refined
                                                    foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(activePhoto, refined) }
                                                    maskRevision++
                                                }
                                            },
                                        )
                                    }

                                    PosterrEditMode.CANVAS -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            PosterrAspectRatio.entries.forEach { ratio ->
                                                val isRatioSelected = tuning.aspectRatio == ratio
                                                FilterChip(
                                                    selected = isRatioSelected,
                                                    onClick = { tuning = tuning.copy(aspectRatio = ratio) },
                                                    label = { Text(ratio.label) },
                                                    colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                    border = vansycFilterChipBorder(selected = isRatioSelected, softAccent = softAccent),
                                                    shape = CircleShape,
                                                )
                                            }
                                            FilterChip(
                                                selected = tuning.showWatermark,
                                                onClick = { tuning = tuning.copy(showWatermark = !tuning.showWatermark) },
                                                label = { Text("VANSYC Mark") },
                                                colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                                                border = vansycFilterChipBorder(selected = tuning.showWatermark, softAccent = softAccent),
                                                shape = CircleShape,
                                            )
                                        }
                                        CompactSliderRow(
                                            label = "Dim",
                                            value = tuning.dimAlpha,
                                            range = 0f..0.60f,
                                            accent = accent,
                                            softAccent = softAccent,
                                            onValueChange = { tuning = tuning.copy(dimAlpha = it) },
                                        )
                                        CompactSliderRow(
                                            label = "Vignette",
                                            value = tuning.vignetteStrength,
                                            range = 0f..0.85f,
                                            accent = accent,
                                            softAccent = softAccent,
                                            onValueChange = { tuning = tuning.copy(vignetteStrength = it) },
                                        )
                                    }

                                    PosterrEditMode.LIVE -> {
                                        PosterrLiveInspectorPanel(
                                            liveConfig = liveConfig,
                                            accent = accent,
                                            softAccent = softAccent,
                                            isAudioPreviewPlaying = isAudioPreviewPlaying,
                                            canImportPlayingLyrics = playingLyricLines.isNotEmpty(),
                                            onUpdateLiveConfig = { updated ->
                                                if (!updated.enabled) isAudioPreviewPlaying = false
                                                liveConfig = updated
                                            },
                                            onPickAudio = { audioPicker.launch("audio/*") },
                                            onClearAudio = {
                                                isAudioPreviewPlaying = false
                                                liveConfig =
                                                    liveConfig.copy(
                                                        audioUri = null,
                                                        audioLabel = "",
                                                        audioDurationMs = 0L,
                                                        audioStartMs = 0L,
                                                    )
                                            },
                                            onToggleAudioPreview = {
                                                isAudioPreviewPlaying = !isAudioPreviewPlaying
                                            },
                                            onImportPlayingLyrics = {
                                                if (playingLyricLines.isNotEmpty()) {
                                                    liveConfig =
                                                        liveConfig.copy(
                                                            enabled = true,
                                                            lyricConfig =
                                                                liveConfig.lyricConfig.copy(
                                                                    enabled = true,
                                                                    lines = playingLyricLines,
                                                                ),
                                                        )
                                                    Toast.makeText(
                                                        context,
                                                        "Loaded ${playingLyricLines.size} lyric lines from current track",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Real Multi-Source Tabbed Music Picker Sheet (Player, Library, History, YouTube Music, Device Audio)
    if (showMusicPicker) {
        PosterrMusicPickerSheet(
            database = database,
            isReplacingCard = replacingCardIndex != null,
            onSelectTrack = { track ->
                val replaceAt = replacingCardIndex
                scope.launch {
                    val freshCard = buildCardFromTrack(context, track, replaceAt ?: cards.size, defaultCardStyle)
                    if (replaceAt != null && replaceAt in cards.indices) {
                        val existing = cards[replaceAt]
                        val swapped =
                            existing.copy(
                                id = freshCard.id,
                                title = freshCard.title,
                                artist = freshCard.artist,
                                albumName = freshCard.albumName,
                                durationLabel = freshCard.durationLabel,
                                elapsedLabel = freshCard.elapsedLabel,
                                artwork = freshCard.artwork,
                            )
                        val updated = cards.toMutableList().also { it[replaceAt] = swapped }
                        updateCardsWithHistory(updated)
                        selectedCardIndex = replaceAt
                    } else {
                        updateCardsWithHistory(cards + freshCard)
                        selectedCardIndex = cards.lastIndex.coerceAtLeast(0)
                    }
                    // Auto-attach local device audio clip if this track came from local storage
                    val localUri = track.contentUri
                    if (localUri != null && liveConfig.audioUri == null) {
                        val durMs =
                            withContext(Dispatchers.IO) {
                                PosterrLiveEncoder.probeAudioDurationMs(context, localUri)
                            }
                        liveConfig =
                            liveConfig.copy(
                                audioUri = localUri,
                                audioLabel = track.title,
                                audioDurationMs = durMs,
                                audioStartMs = 0L,
                            )
                    }
                    replacingCardIndex = null
                    showMusicPicker = false
                }
            },
            onDismiss = {
                replacingCardIndex = null
                showMusicPicker = false
            },
        )
    }

    // Live Poster Export Sheet (Live Photo .jpg Motion Photo, Story Clip .mp4, Static .png)
    val exportPhoto = originalPhoto
    if (showLiveExportSheet && exportPhoto != null) {
        PosterrLiveExportSheet(
            liveConfig = liveConfig,
            accent = accent,
            softAccent = softAccent,
            isExporting = isExporting,
            exportProgress = liveExportProgress,
            exportStatus = liveExportStatus,
            onDismiss = { showLiveExportSheet = false },
            onSaveLivePhoto = {
                scope.launch {
                    isExporting = true
                    liveExportProgress = 0.05f
                    liveExportStatus = "Rendering Motion Photo (.jpg)..."
                    runCatching {
                        val result =
                            PosterrLiveEncoder.exportLivePhotoToGallery(
                                context = context,
                                originalPhoto = exportPhoto,
                                foregroundCutout = foregroundCutout,
                                cards = cards,
                                tuning = tuning,
                                textOverlays = textOverlays,
                                liveConfig = liveConfig,
                                saveToGallery = true,
                                onProgress = { p -> liveExportProgress = p },
                            )
                        recentReloadTick++
                        val msg =
                            if (result.audioIncluded) {
                                "Live Photo saved to Gallery (with audio)"
                            } else {
                                "Live Photo saved to Gallery (Pictures/VANSYC)"
                            }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        showLiveExportSheet = false
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Live Photo export failed: ${err.localizedMessage ?: "codec error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    isExporting = false
                    liveExportProgress = 0f
                    liveExportStatus = ""
                }
            },
            onShareLivePhoto = {
                scope.launch {
                    isExporting = true
                    liveExportProgress = 0.05f
                    liveExportStatus = "Packaging Live Photo (.jpg)..."
                    runCatching {
                        val result =
                            PosterrLiveEncoder.exportLivePhotoToGallery(
                                context = context,
                                originalPhoto = exportPhoto,
                                foregroundCutout = foregroundCutout,
                                cards = cards,
                                tuning = tuning,
                                textOverlays = textOverlays,
                                liveConfig = liveConfig,
                                saveToGallery = false,
                                onProgress = { p -> liveExportProgress = p },
                            )
                        recentReloadTick++
                        showLiveExportSheet = false
                        PosterrLiveEncoder.shareLiveFile(
                            context = context,
                            file = result.file,
                            mimeType = "image/jpeg",
                            title = "Share VANSYC Live Photo",
                        )
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Live Photo share failed: ${err.localizedMessage ?: "codec error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    isExporting = false
                    liveExportProgress = 0f
                    liveExportStatus = ""
                }
            },
            onSaveStoryClip = {
                scope.launch {
                    isExporting = true
                    liveExportProgress = 0.05f
                    liveExportStatus = "Encoding Story Clip (.mp4)..."
                    runCatching {
                        val result =
                            PosterrLiveEncoder.exportStoryClipToGallery(
                                context = context,
                                originalPhoto = exportPhoto,
                                foregroundCutout = foregroundCutout,
                                cards = cards,
                                tuning = tuning,
                                textOverlays = textOverlays,
                                liveConfig = liveConfig,
                                saveToGallery = true,
                                onProgress = { p -> liveExportProgress = p },
                            )
                        recentReloadTick++
                        val msg =
                            if (result.audioIncluded) {
                                "Story Clip saved to Movies/VANSYC (with audio)"
                            } else {
                                "Story Clip saved to Movies/VANSYC"
                            }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        showLiveExportSheet = false
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Story Clip export failed: ${err.localizedMessage ?: "codec error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    isExporting = false
                    liveExportProgress = 0f
                    liveExportStatus = ""
                }
            },
            onShareStoryClip = {
                scope.launch {
                    isExporting = true
                    liveExportProgress = 0.05f
                    liveExportStatus = "Encoding Story Clip (.mp4)..."
                    runCatching {
                        val result =
                            PosterrLiveEncoder.exportStoryClipToGallery(
                                context = context,
                                originalPhoto = exportPhoto,
                                foregroundCutout = foregroundCutout,
                                cards = cards,
                                tuning = tuning,
                                textOverlays = textOverlays,
                                liveConfig = liveConfig,
                                saveToGallery = false,
                                onProgress = { p -> liveExportProgress = p },
                            )
                        recentReloadTick++
                        showLiveExportSheet = false
                        PosterrLiveEncoder.shareLiveFile(
                            context = context,
                            file = result.file,
                            mimeType = "video/mp4",
                            title = "Share VANSYC Live Poster Clip",
                        )
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Story Clip share failed: ${err.localizedMessage ?: "codec error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    isExporting = false
                    liveExportProgress = 0f
                    liveExportStatus = ""
                }
            },
            onSaveStaticPng = {
                scope.launch {
                    isExporting = true
                    liveExportProgress = 0.35f
                    liveExportStatus = "Rendering high-res PNG..."
                    runCatching {
                        val finalBmp =
                            withContext(Dispatchers.Default) {
                                PosterrCompositor.renderComposite(
                                    originalPhoto = exportPhoto,
                                    foregroundCutout = foregroundCutout,
                                    cards = cards,
                                    tuning = tuning.copy(showMaskOverlay = false),
                                    textOverlays = textOverlays,
                                    animationTimeSec = 0f,
                                    liveConfig = liveConfig,
                                )
                            }
                        PosterrCompositor.saveToGallery(context, finalBmp)
                        val label = cards.firstOrNull()?.title ?: "Depth Poster"
                        PosterrProjectStore.archivePoster(context, finalBmp, label)
                        recentReloadTick++
                        Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
                        showLiveExportSheet = false
                    }
                    isExporting = false
                    liveExportProgress = 0f
                    liveExportStatus = ""
                }
            },
        )
    }

    // Custom Text Overlay Dialog
    if (showAddTextDialog) {
        var draftText by remember { mutableStateOf("") }
        var behindSubject by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            containerColor = VansycColors.DeepGraphite,
            titleContentColor = VansycColors.PureWhite,
            textContentColor = VansycColors.SilverMist,
            title = { Text("Add Depth Text Badge", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = { Text("e.g., LATE NIGHT SESSION") },
                        singleLine = true,
                        colors = vansycTextFieldColors(accent = accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FilterChip(
                        selected = behindSubject,
                        onClick = { behindSubject = !behindSubject },
                        label = { Text(if (behindSubject) "Layer 2: Behind Subject" else "Layer 4: Above Subject") },
                        colors = vansycFilterChipColors(accent = accent, softAccent = softAccent),
                        border = vansycFilterChipBorder(selected = behindSubject, softAccent = softAccent),
                        shape = CircleShape,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            textOverlays =
                                textOverlays +
                                PosterrTextOverlay(
                                    id = "txt_${System.currentTimeMillis()}",
                                    text = draftText.trim(),
                                    normalizedY = (0.14f + textOverlays.size * 0.12f).coerceIn(0.12f, 0.85f),
                                    behindSubject = behindSubject,
                                )
                        }
                        showAddTextDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                ) {
                    Text("Add", color = VansycColors.PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) {
                    Text("Cancel", color = VansycColors.SilverMist)
                }
            },
        )
    }

    // Posterr 3-Layer Interactive Tutorial
    if (showTutorial) {
        ModalBottomSheet(
            onDismissRequest = { showTutorial = false },
            containerColor = VansycColors.ObsidianBlack,
            contentColor = VansycColors.PureWhite,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VansycSectionHeader(
                    title = "HOW POSTERR 3.0 WORKS",
                    subtitle = "True 3-layer depth compositing with on-device ML Kit segmentation",
                )
                TutorialStepCard("1. Background Photo", "Select any portrait or scene. On-device ML Kit automatically isolates the foreground subject.")
                TutorialStepCard("2. Floating Music Cards", "Tap + ADD MUSIC to pick real tracks from your library. Drag, pinch-scale, rotate, and pick from 7 card styles.")
                TutorialStepCard("3. Depth Occlusion & Export", "Your subject cleanly overlaps the floating cards. Fine-tune edges in Depth Mask mode and save high-res PNGs.")
                Button(
                    onClick = { showTutorial = false },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Got It", color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun PosterrLandingScreen(
    accent: Color,
    softAccent: Color,
    savedPosters: List<SavedPosterrEntry>,
    onCreateNew: () -> Unit,
    onPickTemplate: (PosterrTemplatePreset) -> Unit,
    onOpenTutorial: () -> Unit,
    onShareSaved: (SavedPosterrEntry) -> Unit,
    onDeleteSaved: (SavedPosterrEntry) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Hero Depth Banner
        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.HIGHLIGHTED,
            contentPadding = 20.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DEPTH MUSIC POSTERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    Text(
                        text = "Float Your Music Behind Any Subject",
                        style = MaterialTheme.typography.headlineSmall,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Pick a photo, let on-device segmentation extract your subject, and arrange up to 7 Liquid Glass music card styles in true 3-layer depth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                }
                Spacer(Modifier.width(12.dp))
                VansycLogoMark(modifier = Modifier.size(44.dp), tint = softAccent)
            }

            Spacer(Modifier.height(14.dp))

            // 3-Layer Visual Diagram
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LayerDiagramChip("L1", "Photo", Modifier.weight(1f))
                LayerDiagramChip("L2", "Music Cards", Modifier.weight(1f), highlighted = true, accent = softAccent)
                LayerDiagramChip("L3", "Subject", Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("posterr_create_new_button"),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Image,
                    contentDescription = null,
                    tint = VansycColors.PureWhite,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Create New Poster (Pick Photo)",
                    color = VansycColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // One-Tap Templates
        VansycSectionHeader(
            title = "POSTER TEMPLATES",
            subtitle = "Choose a framing preset and jump straight into your photo",
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            POSTERR_TEMPLATES.forEach { preset ->
                Column(
                    modifier =
                        Modifier
                            .width(168.dp)
                            .vansycRoleGlass(VansycGlassRole.SETTINGS_FROST, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onPickTemplate(preset) }
                            .padding(14.dp)
                            .testTag("posterr_template_${preset.id}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = preset.aspectRatio.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                        maxLines = 2,
                    )
                }
            }
        }

        // Real Saved Posters Section
        VansycSectionHeader(
            title = "RECENT SAVED POSTERS",
            subtitle = if (savedPosters.isEmpty()) "Your exported posters will appear here" else "${savedPosters.size} saved locally on device",
        )
        if (savedPosters.isEmpty()) {
            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.CLEAR, contentPadding = 18.dp) {
                Text(
                    text = "No posters saved yet. Create and save a poster above to build your personal Posterr gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                savedPosters.forEach { entry ->
                    SavedPosterThumbnailCard(
                        entry = entry,
                        softAccent = softAccent,
                        onShare = { onShareSaved(entry) },
                        onDelete = { onDeleteSaved(entry) },
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenTutorial,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp),
        ) {
            Text("View 3-Layer Guide", color = softAccent, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SavedPosterThumbnailCard(
    entry: SavedPosterrEntry,
    softAccent: Color,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var thumb by remember(entry.file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(entry.file.absolutePath) {
        thumb = PosterrProjectStore.decodeThumbnail(entry.file, maxEdge = 360)
    }

    Column(
        modifier =
            Modifier
                .width(136.dp)
                .vansycSurfaceGlass(shape = RoundedCornerShape(18.dp), level = VansycGlassLevel.FROSTED)
                .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VansycColors.DeepGraphite),
            contentAlignment = Alignment.Center,
        ) {
            thumb?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = entry.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            color = VansycColors.PureWhite,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Share",
                style = MaterialTheme.typography.labelSmall,
                color = softAccent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onShare).padding(4.dp),
            )
            Text(
                text = "Delete",
                style = MaterialTheme.typography.labelSmall,
                color = VansycColors.SilverMist,
                modifier = Modifier.clickable(onClick = onDelete).padding(4.dp),
            )
        }
    }
}

@Composable
private fun LayerDiagramChip(
    badge: String,
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accent: Color = VansycColors.SoftBlue,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (highlighted) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                .border(
                    width = 0.8.dp,
                    color = if (highlighted) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                ).padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) accent else VansycColors.SilverMist,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.PureWhite,
            maxLines = 1,
        )
    }
}

@Composable
private fun TutorialStepCard(
    title: String,
    body: String,
) {
    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.CLEAR, contentPadding = 14.dp) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(text = body, style = MaterialTheme.typography.bodySmall, color = VansycColors.SilverMist)
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    softAccent: Color,
    onValueChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = VansycColors.SilverMist,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(56.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
            modifier = Modifier.weight(1f),
        )
        Text(
            text =
                if (range.endInclusive <= 1f && range.start >= 0f) {
                    "${(value * 100).roundToInt()}%"
                } else {
                    "${value.roundToInt()}"
                },
            color = VansycColors.SilverMist,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp),
        )
    }
}

private suspend fun buildCardFromTrack(
    context: Context,
    track: PosterrTrackCandidate,
    index: Int,
    style: PosterrCardStyle,
): PosterrCardModel {
    val presets =
        listOf(
            Triple(0.26f, 0.28f, -7f),
            Triple(0.74f, 0.25f, 7f),
            Triple(0.25f, 0.70f, -5f),
            Triple(0.74f, 0.70f, 6f),
            Triple(0.50f, 0.48f, 0f),
        )
    val (x, y, rot) = presets[index % presets.size]
    val artBitmap = PosterrLocalAudioLoader.loadArtworkBitmap(context, track)
    val totalSec = track.durationSec.takeIf { it > 0 } ?: 208
    val durationLabel = "%d:%02d".format(totalSec / 60, totalSec % 60)
    val elapsedSec = (totalSec * 0.62f).toInt()
    val elapsedLabel = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    return PosterrCardModel(
        id = "${track.id}_${System.currentTimeMillis()}_$index",
        title = track.title,
        artist = track.artist,
        albumName = track.album,
        durationLabel = durationLabel,
        elapsedLabel = elapsedLabel,
        artwork = artBitmap,
        normalizedX = x,
        normalizedY = y,
        rotationZDeg = rot,
        perspectiveYDeg = if (x < 0.5f) 10f else -10f,
        style = style,
    )
}
