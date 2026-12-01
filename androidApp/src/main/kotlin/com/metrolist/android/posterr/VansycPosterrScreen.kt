/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.posterr_brush_add
import com.metrolist.shared.generated.resources.posterr_brush_remove
import com.metrolist.shared.generated.resources.posterr_empty_hint
import com.metrolist.shared.generated.resources.posterr_export
import com.metrolist.shared.generated.resources.posterr_mode_cards
import com.metrolist.shared.generated.resources.posterr_mode_mask
import com.metrolist.shared.generated.resources.posterr_pick_photo
import com.metrolist.shared.generated.resources.posterr_pick_tracks
import com.metrolist.shared.generated.resources.posterr_saved_gallery
import com.metrolist.shared.generated.resources.posterr_segmentation_failed
import com.metrolist.shared.generated.resources.posterr_segmenting
import com.metrolist.shared.generated.resources.posterr_share
import com.metrolist.shared.generated.resources.posterr_title
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private enum class PosterrEditMode {
    CARDS,
    MASK,
    CANVAS,
}

private const val MAX_MASK_HISTORY = 8
private const val MAX_CARD_HISTORY = 20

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
    val librarySongs by remember(database) { database.dao().songsByCreateDateAsc() }.collectAsState(initial = emptyList())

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
    var selectedCardIndex by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(PosterrEditMode.CARDS) }

    // Mask tuning controls
    var brushAddsForeground by remember { mutableStateOf(true) }
    var brushSizePx by remember { mutableFloatStateOf(44f) }
    var edgeFeather by remember { mutableFloatStateOf(0.25f) }
    var maskThreshold by remember { mutableFloatStateOf(0.50f) }

    var tuning by remember { mutableStateOf(PosterrBackgroundTuning()) }
    var showTrackPicker by remember { mutableStateOf(false) }
    var previewBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var showTutorial by remember {
        val prefs = context.applicationContext.getSharedPreferences("vansyc_posterr_prefs", Context.MODE_PRIVATE)
        mutableStateOf(!prefs.getBoolean("posterr_tutorial_seen_v2", false))
    }

    fun dismissTutorial() {
        showTutorial = false
        context.applicationContext
            .getSharedPreferences("vansyc_posterr_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("posterr_tutorial_seen_v2", true)
            .apply()
    }

    val savedMessage = stringResource(Res.string.posterr_saved_gallery)
    val segFailedMessage = stringResource(Res.string.posterr_segmentation_failed)

    fun pushMaskSnapshot() {
        val current = alphaMask ?: return
        if (maskUndoStack.size >= MAX_MASK_HISTORY) {
            maskUndoStack.removeAt(0)
        }
        maskUndoStack.add(engine.copyMask(current))
        maskRedoStack.clear()
    }

    fun pushCardSnapshot() {
        if (cardUndoStack.size >= MAX_CARD_HISTORY) {
            cardUndoStack.removeAt(0)
        }
        cardUndoStack.add(cards)
        cardRedoStack.clear()
    }

    fun updateCardsWithHistory(newCards: List<PosterrCardModel>, recordHistory: Boolean = true) {
        if (recordHistory) pushCardSnapshot()
        cards = newCards
        if (cards.isNotEmpty()) {
            selectedCardIndex = selectedCardIndex.coerceIn(0, cards.lastIndex)
        } else {
            selectedCardIndex = 0
        }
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

    // Pre-populate cards if seedSongIds were passed
    LaunchedEffect(librarySongs, seedSongIds) {
        if (cards.isEmpty() && librarySongs.isNotEmpty()) {
            val initial =
                if (seedSongIds.isNotEmpty()) {
                    librarySongs.filter { it.id in seedSongIds }.take(4)
                } else {
                    librarySongs.take(2)
                }
            if (initial.isNotEmpty()) {
                cards = initial.mapIndexed { index, song -> buildCardFromSong(context, song, index) }
            }
        }
    }

    // Re-render real 3-layer composite whenever photo, cutout, cards, or tuning changes
    LaunchedEffect(originalPhoto, foregroundCutout, cards, tuning, maskRevision, editMode) {
        val photo = originalPhoto ?: return@LaunchedEffect
        val effectiveTuning =
            if (editMode == PosterrEditMode.MASK) {
                tuning
            } else {
                tuning.copy(showMaskOverlay = false)
            }
        val rendered =
            withContext(Dispatchers.Default) {
                val (pw, ph) =
                    PosterrCompositor.resolveOutputDimensions(
                        photoWidth = photo.width,
                        photoHeight = photo.height,
                        aspectRatio = effectiveTuning.aspectRatio,
                        maxEdge = 1080,
                    )
                PosterrCompositor.renderComposite(
                    originalPhoto = photo,
                    foregroundCutout = foregroundCutout,
                    cards = cards,
                    tuning = effectiveTuning,
                    outputWidth = pw,
                    outputHeight = ph,
                    alphaMaskForOverlay = alphaMask,
                )
            }
        compositePreview = rendered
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
                    val photo = engine.decodeOrientedBitmap(uri)
                    originalPhoto = photo
                    val seg =
                        engine.segmentForeground(
                            original = photo,
                            threshold = maskThreshold,
                            edgeSoftness = edgeFeather,
                        ) { p -> segmentProgress = p }
                    rawConfidence = seg.confidenceValues
                    val editableMask = engine.copyMask(seg.alphaMask)
                    alphaMask = editableMask
                    foregroundCutout =
                        withContext(Dispatchers.Default) {
                            engine.buildForegroundCutout(photo, editableMask)
                        }
                    if (!seg.subjectDetected) {
                        segmentationNotice = "$segFailedMessage • Switch to Mask mode to paint subject manually."
                    }
                    maskRevision++
                }.onFailure {
                    val photo = originalPhoto
                    if (photo != null) {
                        alphaMask = engine.clearMask(photo.width, photo.height)
                        foregroundCutout = null
                    }
                    segmentationNotice = "$segFailedMessage • Manual mask brush is ready."
                }
                isSegmenting = false
            }
        }

    val canUndo = if (editMode == PosterrEditMode.MASK) maskUndoStack.isNotEmpty() else cardUndoStack.isNotEmpty()
    val canRedo = if (editMode == PosterrEditMode.MASK) maskRedoStack.isNotEmpty() else cardRedoStack.isNotEmpty()

    Scaffold(
        containerColor = VansycColors.ObsidianBlack,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(Res.string.posterr_title),
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "3-Layer Depth Studio",
                            color = softAccent,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("posterr_back_button")) {
                        Icon(
                            MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = VansycColors.PureWhite,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showTutorial = true },
                        modifier = Modifier.testTag("posterr_tutorial_button"),
                    ) {
                        Icon(
                            MetrolistIcons.Outlined.Info,
                            contentDescription = "Posterr Guide",
                            tint = softAccent,
                        )
                    }
                    if (originalPhoto != null) {
                        IconButton(
                            onClick = ::performUndo,
                            enabled = canUndo,
                            modifier = Modifier.testTag("posterr_undo_button"),
                        ) {
                            Icon(
                                MetrolistIcons.Outlined.Refresh,
                                contentDescription = "Undo",
                                tint = if (canUndo) VansycColors.PureWhite else VansycColors.MutedSilver.copy(alpha = 0.4f),
                            )
                        }
                        IconButton(
                            onClick = ::performRedo,
                            enabled = canRedo,
                            modifier = Modifier.testTag("posterr_redo_button"),
                        ) {
                            Icon(
                                MetrolistIcons.Outlined.FastForward,
                                contentDescription = "Redo",
                                tint = if (canRedo) VansycColors.PureWhite else VansycColors.MutedSilver.copy(alpha = 0.4f),
                            )
                        }
                        IconButton(
                            enabled = !isExporting,
                            onClick = {
                                val photo = originalPhoto ?: return@IconButton
                                scope.launch {
                                    isExporting = true
                                    runCatching {
                                        val exportTuning = tuning.copy(showMaskOverlay = false)
                                        val hiRes =
                                            withContext(Dispatchers.Default) {
                                                PosterrCompositor.renderComposite(
                                                    originalPhoto = photo,
                                                    foregroundCutout = foregroundCutout,
                                                    cards = cards,
                                                    tuning = exportTuning,
                                                )
                                            }
                                        PosterrCompositor.sharePoster(context, hiRes)
                                    }
                                    isExporting = false
                                }
                            },
                            modifier = Modifier.testTag("posterr_share_button"),
                        ) {
                            Icon(
                                MetrolistIcons.Outlined.Share,
                                contentDescription = stringResource(Res.string.posterr_share),
                                tint = VansycColors.PureWhite,
                            )
                        }
                        IconButton(
                            enabled = !isExporting,
                            onClick = {
                                val photo = originalPhoto ?: return@IconButton
                                scope.launch {
                                    isExporting = true
                                    val uri =
                                        runCatching {
                                            val exportTuning = tuning.copy(showMaskOverlay = false)
                                            val hiRes =
                                                withContext(Dispatchers.Default) {
                                                    PosterrCompositor.renderComposite(
                                                        originalPhoto = photo,
                                                        foregroundCutout = foregroundCutout,
                                                        cards = cards,
                                                        tuning = exportTuning,
                                                    )
                                                }
                                            PosterrCompositor.saveToGallery(context, hiRes)
                                        }.getOrNull()
                                    isExporting = false
                                    if (uri != null) {
                                        Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("posterr_export_button"),
                        ) {
                            Icon(
                                MetrolistIcons.Filled.Check,
                                contentDescription = stringResource(Res.string.posterr_export),
                                tint = softAccent,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isSegmenting || isExporting) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .vansycSurfaceGlass(shape = RoundedCornerShape(18.dp), accentGlow = true)
                            .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isExporting) "Rendering High-Resolution PNG..." else stringResource(Res.string.posterr_segmenting),
                        color = VansycColors.PureWhite,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (isExporting) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = accent,
                            trackColor = VansycColors.PureWhite.copy(alpha = 0.14f),
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { segmentProgress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = accent,
                            trackColor = VansycColors.PureWhite.copy(alpha = 0.14f),
                        )
                    }
                }
            }

            segmentationNotice?.let { notice ->
                Text(
                    text = notice,
                    color = softAccent,
                    style = MaterialTheme.typography.bodySmall,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .vansycSurfaceGlass(shape = RoundedCornerShape(14.dp))
                            .padding(12.dp),
                )
            }

            // Main Interactive 3-Layer Canvas Area
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .vansycSurfaceGlass(shape = RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val preview = compositePreview
                if (preview == null) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Image,
                            contentDescription = "Select Photo",
                            tint = softAccent,
                            modifier = Modifier.size(52.dp),
                        )
                        Text(
                            text = stringResource(Res.string.posterr_empty_hint),
                            color = VansycColors.SilverMist,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.testTag("posterr_pick_photo_primary"),
                        ) {
                            Text(stringResource(Res.string.posterr_pick_photo), color = VansycColors.PureWhite)
                        }
                    }
                } else {
                    val aspect = (preview.width.toFloat() / preview.height.coerceAtLeast(1)).coerceIn(0.45f, 1.8f)
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "Posterr 3-Layer Preview",
                        contentScale = ContentScale.Fit,
                        modifier =
                            Modifier
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(20.dp))
                                .onSizeChanged { previewBoxSize = it }
                                .pointerInput(editMode, selectedCardIndex, cards.size, brushAddsForeground, brushSizePx, edgeFeather, tuning.aspectRatio) {
                                    if (editMode == PosterrEditMode.CARDS) {
                                        detectTransformGestures { _, pan, zoom, rotation ->
                                            if (cards.isEmpty() || previewBoxSize.width == 0 || previewBoxSize.height == 0) {
                                                return@detectTransformGestures
                                            }
                                            val idx = selectedCardIndex.coerceIn(0, cards.lastIndex)
                                            val target = cards[idx]
                                            val updated =
                                                target.copy(
                                                    normalizedX = (target.normalizedX + pan.x / previewBoxSize.width).coerceIn(0.05f, 0.95f),
                                                    normalizedY = (target.normalizedY + pan.y / previewBoxSize.height).coerceIn(0.05f, 0.95f),
                                                    scale = (target.scale * zoom).coerceIn(0.45f, 1.95f),
                                                    rotationZDeg = (target.rotationZDeg + rotation).coerceIn(-45f, 45f),
                                                )
                                            cards = cards.toMutableList().apply { this[idx] = updated }
                                        }
                                    } else if (editMode == PosterrEditMode.MASK) {
                                        detectDragGestures(
                                            onDragStart = { pushMaskSnapshot() },
                                        ) { change, _ ->
                                            change.consume()
                                            val mask = alphaMask ?: return@detectDragGestures
                                            val photo = originalPhoto ?: return@detectDragGestures
                                            if (previewBoxSize.width == 0 || previewBoxSize.height == 0) return@detectDragGestures
                                            val crop =
                                                PosterrCompositor.computeCenterCropRect(
                                                    mask.width,
                                                    mask.height,
                                                    previewBoxSize.width,
                                                    previewBoxSize.height,
                                                )
                                            val mx = crop.left + (change.position.x / previewBoxSize.width) * crop.width()
                                            val my = crop.top + (change.position.y / previewBoxSize.height) * crop.height()
                                            engine.applyBrushStroke(
                                                mask = mask,
                                                xPx = mx,
                                                yPx = my,
                                                radiusPx = brushSizePx * (crop.width().toFloat() / previewBoxSize.width.coerceAtLeast(1)),
                                                addForeground = brushAddsForeground,
                                                feather = edgeFeather,
                                            )
                                            foregroundCutout = engine.buildForegroundCutout(photo, mask)
                                            maskRevision++
                                        }
                                    } else if (editMode == PosterrEditMode.CANVAS) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            if (previewBoxSize.width == 0 || previewBoxSize.height == 0) {
                                                return@detectTransformGestures
                                            }
                                            tuning =
                                                tuning.copy(
                                                    bgScale = (tuning.bgScale * zoom).coerceIn(1f, 2.2f),
                                                    bgOffsetX = (tuning.bgOffsetX + pan.x / previewBoxSize.width).coerceIn(-0.45f, 0.45f),
                                                    bgOffsetY = (tuning.bgOffsetY + pan.y / previewBoxSize.height).coerceIn(-0.45f, 0.45f),
                                                )
                                        }
                                    }
                                },
                    )

                    // Live 3-Layer Depth Architecture Badge
                    Row(
                        modifier =
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .vansycSurfaceGlass(shape = CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val depthActive = foregroundCutout != null
                        Text(
                            text = if (depthActive) "L3 Subject • L2 Cards (${cards.size}) • L1 Photo" else "L2 Cards (${cards.size}) • L1 Photo",
                            color = if (depthActive) softAccent else VansycColors.SilverMist,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Bottom Liquid Glass Studio Dock
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(24.dp), elevated = true)
                        .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        label = { Text(stringResource(Res.string.posterr_pick_photo)) },
                        modifier = Modifier.testTag("posterr_chip_photo"),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showTrackPicker = true },
                        label = { Text("${stringResource(Res.string.posterr_pick_tracks)} (${cards.size})") },
                        modifier = Modifier.testTag("posterr_chip_tracks"),
                    )
                    FilterChip(
                        selected = editMode == PosterrEditMode.CARDS,
                        onClick = { editMode = PosterrEditMode.CARDS },
                        label = { Text(stringResource(Res.string.posterr_mode_cards)) },
                        modifier = Modifier.testTag("posterr_mode_cards"),
                    )
                    FilterChip(
                        selected = editMode == PosterrEditMode.MASK,
                        onClick = { editMode = PosterrEditMode.MASK },
                        label = { Text(stringResource(Res.string.posterr_mode_mask)) },
                        modifier = Modifier.testTag("posterr_mode_mask"),
                    )
                    FilterChip(
                        selected = editMode == PosterrEditMode.CANVAS,
                        onClick = { editMode = PosterrEditMode.CANVAS },
                        label = { Text("Canvas") },
                        modifier = Modifier.testTag("posterr_mode_canvas"),
                    )
                }

                when (editMode) {
                    PosterrEditMode.CARDS -> {
                        if (cards.isNotEmpty()) {
                            val idx = selectedCardIndex.coerceIn(0, cards.lastIndex)
                            val activeCard = cards[idx]

                            // Card switcher + layer ordering + remove
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                cards.forEachIndexed { index, c ->
                                    FilterChip(
                                        selected = index == idx,
                                        onClick = { selectedCardIndex = index },
                                        label = { Text(c.title.take(14), maxLines = 1) },
                                    )
                                }
                                if (cards.size > 1 && idx < cards.lastIndex) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            val reordered = cards.toMutableList()
                                            val item = reordered.removeAt(idx)
                                            reordered.add(idx + 1, item)
                                            updateCardsWithHistory(reordered)
                                            selectedCardIndex = idx + 1
                                        },
                                        label = { Text("Front") },
                                    )
                                }
                                FilterChip(
                                    selected = activeCard.blueAccent,
                                    onClick = {
                                        val updated = cards.toMutableList().apply { this[idx] = activeCard.copy(blueAccent = !activeCard.blueAccent) }
                                        updateCardsWithHistory(updated)
                                    },
                                    label = { Text("Blue Accent") },
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val updated = cards.toMutableList().apply { removeAt(idx) }
                                        updateCardsWithHistory(updated)
                                    },
                                    label = { Text("Remove") },
                                )
                            }

                            // Card Style Picker
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PosterrCardStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = activeCard.style == style,
                                        onClick = {
                                            val updated = cards.toMutableList().apply { this[idx] = activeCard.copy(style = style) }
                                            updateCardsWithHistory(updated)
                                        },
                                        label = { Text(style.label) },
                                    )
                                }
                            }

                            // Card Accent Color Swatches
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Accent", color = VansycColors.SilverMist, style = MaterialTheme.typography.labelSmall)
                                val swatches =
                                    listOf(
                                        0xFF3B82F6.toInt() to "Blue",
                                        0xFF38BDF8.toInt() to "Cyan",
                                        0xFFFFFFFF.toInt() to "White",
                                        0xFFF43F5E.toInt() to "Rose",
                                        0xFFF59E0B.toInt() to "Amber",
                                        0xFF10B981.toInt() to "Emerald",
                                    )
                                swatches.forEach { (argb, label) ->
                                    val isChosen = activeCard.customAccentArgb == argb || (activeCard.customAccentArgb == null && argb == 0xFF3B82F6.toInt() && activeCard.blueAccent)
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .clickable {
                                                    val updated =
                                                        cards.toMutableList().apply {
                                                            this[idx] = activeCard.copy(blueAccent = true, customAccentArgb = argb)
                                                        }
                                                    updateCardsWithHistory(updated)
                                                },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = MetrolistIcons.Filled.Check,
                                                contentDescription = label,
                                                tint = VansycColors.ObsidianBlack,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Precision Transform Sliders
                            CompactSliderRow(
                                label = "3D Tilt",
                                value = activeCard.perspectiveYDeg,
                                range = -24f..24f,
                                accent = accent,
                                softAccent = softAccent,
                                onValueChange = { v ->
                                    cards = cards.toMutableList().apply { this[idx] = activeCard.copy(perspectiveYDeg = v) }
                                },
                            )
                            CompactSliderRow(
                                label = "Text Size",
                                value = activeCard.fontScale,
                                range = 0.80f..1.30f,
                                accent = accent,
                                softAccent = softAccent,
                                onValueChange = { v ->
                                    cards = cards.toMutableList().apply { this[idx] = activeCard.copy(fontScale = v) }
                                },
                            )
                            CompactSliderRow(
                                label = "Opacity",
                                value = activeCard.opacity,
                                range = 0.35f..1.0f,
                                accent = accent,
                                softAccent = softAccent,
                                onValueChange = { v ->
                                    cards = cards.toMutableList().apply { this[idx] = activeCard.copy(opacity = v) }
                                },
                            )
                            CompactSliderRow(
                                label = "Shadow",
                                value = activeCard.shadowRadius,
                                range = 0f..48f,
                                accent = accent,
                                softAccent = softAccent,
                                onValueChange = { v ->
                                    cards = cards.toMutableList().apply { this[idx] = activeCard.copy(shadowRadius = v) }
                                },
                            )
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
                                label = { Text(stringResource(Res.string.posterr_brush_add)) },
                            )
                            FilterChip(
                                selected = !brushAddsForeground,
                                onClick = { brushAddsForeground = false },
                                label = { Text(stringResource(Res.string.posterr_brush_remove)) },
                            )
                            FilterChip(
                                selected = tuning.showMaskOverlay,
                                onClick = { tuning = tuning.copy(showMaskOverlay = !tuning.showMaskOverlay) },
                                label = { Text("Inspect Mask") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val mask = alphaMask ?: return@FilterChip
                                    val photo = originalPhoto ?: return@FilterChip
                                    pushMaskSnapshot()
                                    scope.launch {
                                        val inverted = withContext(Dispatchers.Default) { engine.invertMask(mask) }
                                        alphaMask = inverted
                                        foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(photo, inverted) }
                                        maskRevision++
                                    }
                                },
                                label = { Text("Invert") },
                            )
                            if (rawConfidence != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val conf = rawConfidence ?: return@FilterChip
                                        val photo = originalPhoto ?: return@FilterChip
                                        pushMaskSnapshot()
                                        scope.launch {
                                            val rebuilt =
                                                engine.refineMaskFromConfidence(
                                                    width = photo.width,
                                                    height = photo.height,
                                                    confidence = conf,
                                                    threshold = maskThreshold,
                                                    edgeSoftness = edgeFeather,
                                                )
                                            alphaMask = rebuilt
                                            foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(photo, rebuilt) }
                                            maskRevision++
                                        }
                                    },
                                    label = { Text("Reset Auto") },
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val photo = originalPhoto ?: return@FilterChip
                                    pushMaskSnapshot()
                                    alphaMask = engine.clearMask(photo.width, photo.height)
                                    foregroundCutout = null
                                    maskRevision++
                                },
                                label = { Text("Clear") },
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
                            onValueChange = { newFeather ->
                                edgeFeather = newFeather
                                val conf = rawConfidence
                                val photo = originalPhoto
                                if (conf != null && photo != null) {
                                    scope.launch {
                                        val rebuilt =
                                            engine.refineMaskFromConfidence(
                                                width = photo.width,
                                                height = photo.height,
                                                confidence = conf,
                                                threshold = maskThreshold,
                                                edgeSoftness = newFeather,
                                            )
                                        alphaMask = rebuilt
                                        foregroundCutout = withContext(Dispatchers.Default) { engine.buildForegroundCutout(photo, rebuilt) }
                                        maskRevision++
                                    }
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
                                FilterChip(
                                    selected = tuning.aspectRatio == ratio,
                                    onClick = { tuning = tuning.copy(aspectRatio = ratio) },
                                    label = { Text(ratio.label) },
                                )
                            }
                            FilterChip(
                                selected = tuning.showWatermark,
                                onClick = { tuning = tuning.copy(showWatermark = !tuning.showWatermark) },
                                label = { Text("VANSYC Mark") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = { tuning = tuning.copy(bgScale = 1f, bgOffsetX = 0f, bgOffsetY = 0f) },
                                label = { Text("Reset Frame") },
                            )
                        }
                        CompactSliderRow(
                            label = "Zoom",
                            value = tuning.bgScale,
                            range = 1.0f..2.2f,
                            accent = accent,
                            softAccent = softAccent,
                            onValueChange = { tuning = tuning.copy(bgScale = it) },
                        )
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
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showTrackPicker) {
        ModalBottomSheet(
            onDismissRequest = { showTrackPicker = false },
            containerColor = VansycColors.DeepGraphite,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(librarySongs, key = { it.id }) { song ->
                    val alreadyAdded = cards.any { it.id == song.id }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (alreadyAdded) accent.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable {
                                    if (alreadyAdded) {
                                        updateCardsWithHistory(cards.filterNot { it.id == song.id })
                                    } else if (cards.size < 5) {
                                        scope.launch {
                                            val newCard = buildCardFromSong(context, song, cards.size)
                                            updateCardsWithHistory(cards + newCard)
                                            selectedCardIndex = cards.lastIndex
                                        }
                                    }
                                }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            url = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = VansycColors.PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = song.artists.joinToString(", ") { it.name }.ifBlank { "VANSYC" },
                                color = VansycColors.SilverMist,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = if (alreadyAdded) MetrolistIcons.Filled.Check else MetrolistIcons.Default.Add,
                            contentDescription = null,
                            tint = if (alreadyAdded) softAccent else VansycColors.SilverMist,
                        )
                    }
                }
            }
        }
    }

    if (showTutorial) {
        PosterrGuidedTutorialSheet(
            accent = accent,
            softAccent = softAccent,
            onDismiss = ::dismissTutorial,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosterrGuidedTutorialSheet(
    accent: Color,
    softAccent: Color,
    onDismiss: () -> Unit,
) {
    val steps =
        remember {
            listOf(
                Triple("1. Pick Any Photo", "Choose a portrait or favorite shot using Android Photo Picker.", "No broad storage permissions required."),
                Triple("2. Automatic Subject Extraction", "On-device ML Kit detects and isolates your foreground subject automatically.", "Runs locally for full privacy."),
                Triple("3. True 3-Layer Depth", "Music cards sit naturally between Layer 1 (Background) and Layer 3 (Subject Cutout).", "Your subject overlaps the cards like magazine art."),
                Triple("4. Style & Position Cards", "Drag, pinch, rotate, and adjust 3D tilt, text size, style, and accent tints for up to 5 tracks.", "Tap Tracks to pick songs from your library."),
                Triple("5. Precision Mask Refinement", "Switch to Mask mode to Restore or Erase details, inspect the blue mask overlay, and tune Feather.", "Includes Undo/Redo, Invert, and Reset Auto."),
                Triple("6. Frame Your Canvas", "Switch to Canvas mode to pick 9:16 Story, 4:5 Poster, or 1:1 Square and pinch-zoom the background.", "Both Layer 1 and Layer 3 stay pixel-locked."),
                Triple("7. Save High-Res PNG & Share", "Tap Checkmark to export full-resolution PNG to Pictures/VANSYC or Share directly to social stories.", "Reopen this guide anytime via the info icon."),
            )
        }
    var stepIndex by remember { mutableIntStateOf(0) }
    val (title, body, tip) = steps[stepIndex]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "POSTERR 2.0 GUIDE • ${stepIndex + 1} / ${steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = softAccent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = VansycColors.SilverMist,
                    modifier = Modifier.clickable(onClick = onDismiss).padding(6.dp).testTag("posterr_tutorial_skip"),
                )
            }

            // Progress Dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                steps.indices.forEach { idx ->
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (idx <= stepIndex) accent else VansycColors.PureWhite.copy(alpha = 0.16f)),
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(22.dp), accentGlow = true)
                        .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VansycColors.SilverMist,
                )
                Text(
                    text = tip,
                    style = MaterialTheme.typography.labelMedium,
                    color = softAccent,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (stepIndex > 0) {
                    Button(
                        onClick = { stepIndex-- },
                        colors = ButtonDefaults.buttonColors(containerColor = VansycColors.DeepGraphite),
                        modifier = Modifier.weight(1f).testTag("posterr_tutorial_prev"),
                    ) {
                        Text("Back", color = VansycColors.PureWhite)
                    }
                }
                Button(
                    onClick = {
                        if (stepIndex < steps.lastIndex) {
                            stepIndex++
                        } else {
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.weight(1f).testTag("posterr_tutorial_next"),
                ) {
                    Text(if (stepIndex < steps.lastIndex) "Next Step" else "Start Creating", color = VansycColors.PureWhite)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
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
                if (range.endInclusive <= 1f) {
                    "${(value * 100).roundToInt()}%"
                } else {
                    "${value.roundToInt()}"
                },
            color = VansycColors.SilverMist,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )
    }
}

private suspend fun buildCardFromSong(
    context: Context,
    song: Song,
    index: Int,
): PosterrCardModel {
    val presets =
        listOf(
            Triple(0.24f, 0.28f, -8f),
            Triple(0.76f, 0.24f, 7f),
            Triple(0.24f, 0.72f, -5f),
            Triple(0.76f, 0.72f, 6f),
            Triple(0.50f, 0.50f, 0f),
        )
    val (x, y, rot) = presets[index % presets.size]
    val artBitmap =
        withContext(Dispatchers.IO) {
            val url = song.thumbnailUrl ?: return@withContext null
            val request =
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .build()
            val result = SingletonImageLoader.get(context).execute(request)
            (result as? SuccessResult)?.image?.toBitmap()
        }
    val totalSec = song.song.duration.takeIf { it > 0 } ?: 208
    val durationLabel = "%d:%02d".format(totalSec / 60, totalSec % 60)
    val elapsedSec = (totalSec * 0.62f).toInt()
    val elapsedLabel = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    return PosterrCardModel(
        id = song.id,
        title = song.title,
        artist = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
        albumName = (song.album?.title ?: song.song.albumName).orEmpty(),
        durationLabel = durationLabel,
        elapsedLabel = elapsedLabel,
        artwork = artBitmap,
        normalizedX = x,
        normalizedY = y,
        rotationZDeg = rot,
        perspectiveYDeg = if (x < 0.5f) 10f else -10f,
    )
}
