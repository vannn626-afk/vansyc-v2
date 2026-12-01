/*
 * VANSYC (Leovan studio) - Based on Metrolist Project (GPL-3.0)
 * Universal Floating Music Player Island compatible with all Android 10+ devices (API 24-37).
 */

package com.metrolist.android.ui.capsule

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.toBitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import com.metrolist.android.MainActivity
import com.metrolist.android.R
import com.metrolist.android.ui.vansyc.VansycStudioPreferences
import com.metrolist.shared.equalizer.AudioSpectrumMeter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

data class VansycIslandTrackState(
    val songId: String? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val isLiked: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

interface VansycIslandActions {
    fun onTogglePlayPause()
    fun onSkipPrevious()
    fun onSkipNext()
    fun onToggleLike()
}

/**
 * Lightweight native-View WindowManager overlay that renders the Liquid Glass Music Island
 * reliably across Samsung, Xiaomi (MIUI/HyperOS), Oppo/Realme (ColorOS), Vivo, Infinix,
 * Pixel, and AOSP devices on Android 10+ (and back to API 24).
 */
class VansycIslandOverlayController(
    private val context: Context,
    private val actions: VansycIslandActions,
) : DefaultLifecycleObserver {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val density = appContext.resources.displayMetrics.density
    private val isLowRam =
        runCatching {
            appContext.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
        }.getOrDefault(false)

    private var rootContainer: FrameLayout? = null
    private var cardShell: LinearLayout? = null
    private var compactRow: LinearLayout? = null
    private var expandedPanel: LinearLayout? = null
    private var compactArtView: ImageView? = null
    private var compactTitleView: TextView? = null
    private var compactWaveView: IslandWaveformView? = null

    private var expandedArtView: ImageView? = null
    private var expandedTitleView: TextView? = null
    private var expandedArtistView: TextView? = null
    private var expandedProgressBar: ProgressBar? = null
    private var expandedElapsedView: TextView? = null
    private var expandedDurationView: TextView? = null
    private var expandedPlayPauseBtn: ImageButton? = null
    private var expandedLikeBtn: ImageButton? = null

    private var layoutParams: WindowManager.LayoutParams? = null
    private var attached = false
    private var expanded = false
    private var appInForeground = true
    private var dismissedSongId: String? = null
    private var previewActive = false

    private var currentState = VansycIslandTrackState()
    private var loadedArtworkUri: String? = null
    private var loadedArtworkBitmap: Bitmap? = null
    private var artworkJob: Job? = null
    private var waveformJob: Job? = null
    private var configJob: Job? = null
    private var studioConfigJob: Job? = null

    private val autoCollapseRunnable = Runnable {
        if (expanded) setExpanded(false)
    }

    private val endPreviewRunnable = Runnable {
        previewActive = false
        reconcileVisibility()
    }

    fun start() {
        VansycIslandPreferences.load(appContext)
        VansycStudioPreferences.load(appContext)
        mainHandler.post {
            val lifecycle = ProcessLifecycleOwner.get().lifecycle
            appInForeground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            lifecycle.addObserver(this)
        }
        configJob?.cancel()
        configJob =
            scope.launch {
                VansycIslandPreferences.config.collect {
                    applyLayoutMetrics()
                    reconcileVisibility()
                }
            }
        studioConfigJob?.cancel()
        studioConfigJob =
            scope.launch {
                VansycStudioPreferences.config.collect {
                    if (attached) {
                        applyStudioTheme()
                    }
                }
            }
    }

    override fun onStart(owner: LifecycleOwner) {
        appInForeground = true
        reconcileVisibility()
    }

    override fun onStop(owner: LifecycleOwner) {
        appInForeground = false
        reconcileVisibility()
    }

    fun updateTrack(state: VansycIslandTrackState) {
        mainHandler.post {
            val songChanged = state.songId != null && state.songId != currentState.songId
            if (songChanged) {
                dismissedSongId = null
            }
            currentState = state
            if (state.artworkUri != loadedArtworkUri) {
                loadArtwork(state.artworkUri)
            }
            if (attached) {
                bindViews()
            }
            reconcileVisibility()
        }
    }

    fun updateProgress(
        positionMs: Long,
        durationMs: Long,
    ) {
        mainHandler.post {
            currentState = currentState.copy(positionMs = positionMs, durationMs = durationMs)
            if (attached && expanded) {
                bindProgressOnly()
            }
        }
    }

    /** Shows a live 5-second interactive preview so users can position the Island on any phone. */
    fun showPreview(sampleTitle: String = "VANSYC Music", sampleArtist: String = "Leovan studio") {
        mainHandler.post {
            if (!canDrawOverlay()) return@post
            dismissedSongId = null
            previewActive = true
            if (currentState.songId == null && currentState.title.isBlank()) {
                currentState =
                    VansycIslandTrackState(
                        songId = "preview",
                        title = sampleTitle,
                        artist = sampleArtist,
                        isPlaying = true,
                        positionMs = 82_000L,
                        durationMs = 204_000L,
                    )
            }
            reconcileVisibility()
            mainHandler.removeCallbacks(endPreviewRunnable)
            mainHandler.postDelayed(endPreviewRunnable, 5_500L)
        }
    }

    fun release() {
        mainHandler.post {
            runCatching { ProcessLifecycleOwner.get().lifecycle.removeObserver(this) }
            mainHandler.removeCallbacksAndMessages(null)
            detachOverlay()
        }
        artworkJob?.cancel()
        waveformJob?.cancel()
        configJob?.cancel()
        studioConfigJob?.cancel()
        scope.cancel()
    }

    private fun canDrawOverlay(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(appContext)

    private fun shouldBeVisible(): Boolean {
        val cfg = VansycIslandPreferences.config.value
        if (!cfg.enabled) return false
        if (!canDrawOverlay()) return false
        if (previewActive) return true
        if (currentState.songId == null || currentState.title.isBlank()) return false
        if (dismissedSongId != null && dismissedSongId == currentState.songId) return false
        if (!currentState.isPlaying && !expanded) return false
        return cfg.showInsideApp || !appInForeground
    }

    private fun reconcileVisibility() {
        if (shouldBeVisible()) {
            attachOverlayIfNeeded()
            bindViews()
            startWaveformIfNeeded()
        } else {
            detachOverlay()
        }
    }

    private fun attachOverlayIfNeeded() {
        if (attached || !canDrawOverlay()) return
        val cfg = VansycIslandPreferences.config.value
        val overlayType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = dp(cfg.offsetXDp)
                y = dp(cfg.offsetYDp)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

        val view = buildOverlayView()
        val added =
            runCatching {
                windowManager.addView(view, params)
                true
            }.onFailure { err ->
                Timber.w(err, "VansycIsland could not attach overlay window")
            }.getOrDefault(false)

        if (added) {
            rootContainer = view
            layoutParams = params
            attached = true
            view.alpha = 0f
            view.scaleX = 0.86f
            view.scaleY = 0.86f
            view
                .animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
                .start()
        }
    }

    private fun detachOverlay() {
        stopWaveform()
        mainHandler.removeCallbacks(autoCollapseRunnable)
        val view = rootContainer
        if (attached && view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { Timber.w(it, "VansycIsland detach failed") }
        }
        rootContainer = null
        cardShell = null
        compactRow = null
        expandedPanel = null
        layoutParams = null
        attached = false
        expanded = false
    }

    private fun applyLayoutMetrics() {
        if (!attached) return
        val cfg = VansycIslandPreferences.config.value
        val params = layoutParams ?: return
        val root = rootContainer ?: return
        params.x = dp(cfg.offsetXDp)
        params.y = dp(cfg.offsetYDp)
        if (!expanded) {
            cardShell?.layoutParams =
                FrameLayout.LayoutParams(dp(cfg.compactWidthDp), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        runCatching { windowManager.updateViewLayout(root, params) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildOverlayView(): FrameLayout {
        val cfg = VansycIslandPreferences.config.value
        val container = FrameLayout(appContext).apply {
            setPadding(dp(8), dp(4), dp(8), dp(8))
        }

        val shell = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            background = createLiquidGlassBackground(expanded = false)
            elevation = dp(10).toFloat()
            layoutParams = FrameLayout.LayoutParams(dp(cfg.compactWidthDp), ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        // --- COMPACT PILL ROW ---
        val compact = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38))
        }

        val cArt = ImageView(appContext).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.ic_notification)
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            clipToOutline = true
            outlineProvider = roundedOutline(dp(13).toFloat())
            setBackgroundColor(Color.parseColor("#17191F"))
        }

        val cTitle = TextView(appContext).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
        }

        val cWave = IslandWaveformView(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(16))
        }

        compact.addView(cArt)
        compact.addView(cTitle)
        compact.addView(cWave)

        // --- EXPANDED ISLAND PANEL ---
        val expandedBox = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(12))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val headerRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val eArt = ImageView(appContext).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.ic_notification)
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
            clipToOutline = true
            outlineProvider = roundedOutline(dp(14).toFloat())
            setBackgroundColor(Color.parseColor("#17191F"))
            setOnClickListener { openAppPlayer() }
        }

        val metaCol = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(8)
            }
            setOnClickListener { openAppPlayer() }
        }

        val eTitle = TextView(appContext).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val eArtist = TextView(appContext).apply {
            setTextColor(Color.parseColor("#BFC5D1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        metaCol.addView(eTitle)
        metaCol.addView(eArtist)

        val closeBtn = createControlButton(R.drawable.ic_notification_close, dp(32), Color.parseColor("#BFC5D1")) {
            setExpanded(false)
        }

        headerRow.addView(eArt)
        headerRow.addView(metaCol)
        headerRow.addView(closeBtn)

        // Progress bar + timestamps
        val progressBar = ProgressBar(appContext, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressDrawable = createProgressDrawable()
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)).apply {
                topMargin = dp(12)
            }
        }

        val timeRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        }
        val eElapsed = TextView(appContext).apply {
            setTextColor(Color.parseColor("#99BFC5D1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val eDuration = TextView(appContext).apply {
            setTextColor(Color.parseColor("#99BFC5D1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            gravity = Gravity.END
        }
        timeRow.addView(eElapsed)
        timeRow.addView(eDuration)

        // Playback controls row
        val controlsRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10)
            }
        }

        val likeBtn = createControlButton(R.drawable.ic_widget_heart_outline_nav, dp(40), Color.parseColor("#BFC5D1")) {
            resetAutoCollapse()
            actions.onToggleLike()
        }
        val prevBtn = createControlButton(R.drawable.ic_widget_skip_previous, dp(42), Color.WHITE) {
            resetAutoCollapse()
            actions.onSkipPrevious()
        }
        val playPauseBtn = createControlButton(R.drawable.ic_widget_pause, dp(46), Color.WHITE, accentPill = true) {
            resetAutoCollapse()
            actions.onTogglePlayPause()
        }
        val nextBtn = createControlButton(R.drawable.ic_widget_skip_next, dp(42), Color.WHITE) {
            resetAutoCollapse()
            actions.onSkipNext()
        }

        listOf(likeBtn, prevBtn, playPauseBtn, nextBtn).forEach { btn ->
            btn.layoutParams = LinearLayout.LayoutParams(btn.layoutParams.width, btn.layoutParams.height).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
            controlsRow.addView(btn)
        }

        expandedBox.addView(headerRow)
        expandedBox.addView(progressBar)
        expandedBox.addView(timeRow)
        expandedBox.addView(controlsRow)

        shell.addView(compact)
        shell.addView(expandedBox)
        container.addView(shell)

        // Touch handling on compact pill: Tap to expand, Swipe up to dismiss, Drag to reposition
        val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragging = false

        compact.setOnTouchListener { _, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        params.x = (startX + dx).roundToInt().coerceIn(-dp(140), dp(140))
                        params.y = (startY + dy).roundToInt().coerceIn(-dp(12), dp(160))
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dy = event.rawY - downRawY
                    if (!dragging) {
                        setExpanded(true)
                    } else if (dy < -dp(36)) {
                        dismissedSongId = currentState.songId
                        previewActive = false
                        detachOverlay()
                    } else {
                        val savedX = (params.x / density).roundToInt()
                        val savedY = (params.y / density).roundToInt()
                        VansycIslandPreferences.update(appContext) {
                            it.copy(offsetXDp = savedX, offsetYDp = savedY)
                        }
                    }
                    true
                }

                else -> false
            }
        }

        cardShell = shell
        compactRow = compact
        expandedPanel = expandedBox
        compactArtView = cArt
        compactTitleView = cTitle
        compactWaveView = cWave
        expandedArtView = eArt
        expandedTitleView = eTitle
        expandedArtistView = eArtist
        expandedProgressBar = progressBar
        expandedElapsedView = eElapsed
        expandedDurationView = eDuration
        expandedPlayPauseBtn = playPauseBtn
        expandedLikeBtn = likeBtn
        return container
    }

    private fun setExpanded(expand: Boolean) {
        if (!attached || expanded == expand) return
        expanded = expand
        val container = rootContainer ?: return
        val shell = cardShell ?: return
        val cfg = VansycIslandPreferences.config.value

        val transition =
            AutoTransition().apply {
                duration = 240L
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            }
        TransitionManager.beginDelayedTransition(container, transition)

        shell.background = createLiquidGlassBackground(expanded = expand)
        shell.layoutParams =
            FrameLayout.LayoutParams(
                if (expand) dp(316) else dp(cfg.compactWidthDp),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        compactRow?.visibility = if (expand) View.GONE else View.VISIBLE
        expandedPanel?.visibility = if (expand) View.VISIBLE else View.GONE

        if (expand) {
            bindViews()
            resetAutoCollapse()
        } else {
            mainHandler.removeCallbacks(autoCollapseRunnable)
            if (!shouldBeVisible()) {
                detachOverlay()
            }
        }
    }

    private fun resetAutoCollapse() {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        mainHandler.postDelayed(autoCollapseRunnable, 6_000L)
    }

    private fun bindViews() {
        val state = currentState
        compactTitleView?.text = state.title
        expandedTitleView?.text = state.title
        expandedArtistView?.text = state.artist
        expandedPlayPauseBtn?.setImageResource(
            if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        expandedLikeBtn?.setImageResource(
            if (state.isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav,
        )
        expandedLikeBtn?.setColorFilter(
            if (state.isLiked) studioAccentSoft() else Color.parseColor("#BFC5D1"),
        )
        compactWaveView?.updateAccentColor(studioAccentSoft())
        loadedArtworkBitmap?.let { bmp ->
            compactArtView?.setImageBitmap(bmp)
            expandedArtView?.setImageBitmap(bmp)
        }
        bindProgressOnly()
    }

    private fun applyStudioTheme() {
        cardShell?.background = createLiquidGlassBackground(expanded = expanded)
        expandedProgressBar?.progressDrawable = createProgressDrawable()
        expandedPlayPauseBtn?.background = createAccentPillBackground()
        compactWaveView?.updateAccentColor(studioAccentSoft())
        bindViews()
    }

    private fun studioAccentPrimary(): Int = VansycStudioPreferences.load(appContext).accentPreset.primaryArgb

    private fun studioAccentSoft(): Int = VansycStudioPreferences.load(appContext).accentPreset.softArgb

    private fun withAlpha(
        argb: Int,
        alpha: Int,
    ): Int = (argb and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun bindProgressOnly() {
        val dur = currentState.durationMs.coerceAtLeast(0L)
        val pos = currentState.positionMs.coerceIn(0L, dur.coerceAtLeast(1L))
        val ratio = if (dur > 0L) ((pos * 1000L) / dur).toInt().coerceIn(0, 1000) else 0
        expandedProgressBar?.progress = ratio
        expandedElapsedView?.text = formatTimeMs(pos)
        expandedDurationView?.text = formatTimeMs(dur)
    }

    private fun loadArtwork(uri: String?) {
        loadedArtworkUri = uri
        artworkJob?.cancel()
        if (uri.isNullOrBlank()) {
            loadedArtworkBitmap = null
            compactArtView?.setImageResource(R.drawable.ic_notification)
            expandedArtView?.setImageResource(R.drawable.ic_notification)
            return
        }
        artworkJob =
            scope.launch {
                val bmp =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val req =
                                ImageRequest
                                    .Builder(appContext)
                                    .data(uri)
                                    .size(160, 160)
                                    .allowHardware(false)
                                    .build()
                            val res = SingletonImageLoader.get(appContext).execute(req)
                            (res as? SuccessResult)?.image?.toBitmap()
                        }.getOrNull()
                    }
                if (uri == loadedArtworkUri && bmp != null) {
                    loadedArtworkBitmap = bmp
                    compactArtView?.setImageBitmap(bmp)
                    expandedArtView?.setImageBitmap(bmp)
                }
            }
    }

    private fun startWaveformIfNeeded() {
        if (waveformJob?.isActive == true) return
        waveformJob =
            scope.launch {
                AudioSpectrumMeter.addConsumer()
                try {
                    var phase = 0f
                    while (isActive && attached) {
                        val reducedMotion = VansycStudioPreferences.config.value.reducedMotionOverride
                        val delayMs =
                            when {
                                reducedMotion -> 110L
                                isLowRam -> 55L
                                else -> 33L
                            }
                        val bands = AudioSpectrumMeter.levels()
                        val hasRealEnergy = bands.any { it > 0.03f }
                        val bars =
                            if (!currentState.isPlaying) {
                                FloatArray(5) { 0.16f }
                            } else if (hasRealEnergy) {
                                FloatArray(5) { idx ->
                                    val start = idx * 3
                                    val avg = (0..2).map { bands.getOrElse(start + it) { 0.15f } }.average().toFloat()
                                    avg.coerceIn(0.18f, 1f)
                                }
                            } else {
                                // Smooth fallback when offloaded playback bypasses PCM tap on some OEMs
                                phase += if (reducedMotion) 0.18f else 0.35f
                                FloatArray(5) { idx ->
                                    (0.35f + 0.45f * abs(sin((phase + idx * 0.9f).toDouble()).toFloat()))
                                }
                            }
                        compactWaveView?.updateLevels(bars)
                        delay(delayMs)
                    }
                } finally {
                    AudioSpectrumMeter.removeConsumer()
                }
            }
    }

    private fun stopWaveform() {
        waveformJob?.cancel()
        waveformJob = null
    }

    private fun openAppPlayer() {
        setExpanded(false)
        val intent =
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        runCatching { appContext.startActivity(intent) }
    }

    private fun createControlButton(
        iconRes: Int,
        sizePx: Int,
        tint: Int,
        accentPill: Boolean = false,
        onClick: () -> Unit,
    ): ImageButton =
        ImageButton(appContext).apply {
            setImageResource(iconRes)
            setColorFilter(tint)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = if (accentPill) dp(10) else dp(8)
            setPadding(pad, pad, pad, pad)
            layoutParams = ViewGroup.LayoutParams(sizePx, sizePx)
            background =
                if (accentPill) {
                    createAccentPillBackground()
                } else {
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#1EFFFFFF"))
                    }
                }
            setOnClickListener { onClick() }
        }

    private fun createAccentPillBackground(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(studioAccentPrimary())
            setStroke(dp(1), withAlpha(studioAccentSoft(), 0x80))
        }

    private fun createLiquidGlassBackground(expanded: Boolean): GradientDrawable {
        val studio = VansycStudioPreferences.load(appContext)
        val intensity = studio.glassIntensity.coerceIn(0.30f, 1.0f)
        val topAlpha = (244 - (intensity * 26f)).roundToInt().coerceIn(210, 245)
        val bottomAlpha = (248 - (intensity * 20f)).roundToInt().coerceIn(218, 248)
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                withAlpha(Color.parseColor("#17191F"), topAlpha),
                withAlpha(Color.parseColor("#08090C"), bottomAlpha),
            ),
        ).apply {
            cornerRadius = if (expanded) dp(26).toFloat() else dp(22).toFloat()
            setStroke(
                dp(1),
                if (expanded) withAlpha(studio.accentPreset.softArgb, 0x66) else Color.parseColor("#38FFFFFF"),
            )
        }
    }

    private fun createProgressDrawable(): LayerDrawable {
        val bg =
            GradientDrawable().apply {
                cornerRadius = dp(4).toFloat()
                setColor(Color.parseColor("#2BFFFFFF"))
            }
        val fill =
            GradientDrawable().apply {
                cornerRadius = dp(4).toFloat()
                setColor(studioAccentPrimary())
            }
        return LayerDrawable(arrayOf(bg, ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL))).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
    }

    private fun roundedOutline(radiusPx: Float): ViewOutlineProvider =
        object : ViewOutlineProvider() {
            override fun getOutline(
                view: View,
                outline: Outline,
            ) {
                outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
            }
        }

    private fun formatTimeMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%d:%02d".format(min, sec)
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}

private class IslandWaveformView(
    context: Context,
) : View(context) {
    private var levels = FloatArray(5) { 0.2f }
    private val rect = RectF()
    private val bluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#60A5FA") }
    private val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6FFFFFF") }

    fun updateAccentColor(argb: Int) {
        if (bluePaint.color != argb) {
            bluePaint.color = argb
            invalidate()
        }
    }

    fun updateLevels(next: FloatArray) {
        levels = next
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || levels.isEmpty()) return
        val barW = w / (levels.size * 1.85f)
        val gap = (w - barW * levels.size) / (levels.size - 1).coerceAtLeast(1)
        val r = barW / 2f
        for (i in levels.indices) {
            val barH = (h * levels[i].coerceIn(0.15f, 1f)).coerceAtLeast(3f)
            val left = i * (barW + gap)
            val top = (h - barH) / 2f
            rect.set(left, top, left + barW, top + barH)
            canvas.drawRoundRect(rect, r, r, if (i % 2 == 0) bluePaint else whitePaint)
        }
    }
}
