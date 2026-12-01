/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 * Vansyc Island 2.0 — Universal Floating Music Island compatible with Android 10+ (API 24-37).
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
import android.graphics.drawable.Drawable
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
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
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

private data class IslandThemeStyle(
    val surfaceColors: IntArray,
    val topSheenAlpha: Int,
    val borderCompact: Int,
    val borderExpanded: Int,
    val borderWidthDp: Int,
    val compactCornerDp: Int,
    val expandedCornerDp: Int,
    val compactArtCornerDp: Int,
    val expandedArtCornerDp: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val timeText: Int,
    val controlBg: Int,
    val controlIcon: Int,
    val accentPillBg: Int,
    val accentPillStroke: Int,
    val accentPillIcon: Int,
    val progressTrack: Int,
    val progressFillStart: Int,
    val progressFillEnd: Int,
    val wavePrimary: Int,
    val waveSecondary: Int,
    val expandDurationMs: Long,
    val interpolator: PathInterpolator,
)

/**
 * Lightweight native-View WindowManager overlay rendering Vansyc Island 2.0 across
 * Samsung, Xiaomi (MIUI/HyperOS), Oppo/Realme (ColorOS), Vivo, Infinix, Pixel & AOSP devices.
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
    private var expandedCloseBtn: ImageButton? = null
    private var expandedProgressBar: ProgressBar? = null
    private var expandedElapsedView: TextView? = null
    private var expandedDurationView: TextView? = null
    private var expandedPlayPauseBtn: ImageButton? = null
    private var expandedPrevBtn: ImageButton? = null
    private var expandedNextBtn: ImageButton? = null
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
                    if (attached) {
                        applyIslandTheme()
                    }
                    reconcileVisibility()
                }
            }
        studioConfigJob?.cancel()
        studioConfigJob =
            scope.launch {
                VansycStudioPreferences.config.collect {
                    if (attached) {
                        applyIslandTheme()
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

    /** Shows a live interactive preview so users can calibrate position & compare all 7 themes. */
    fun showPreview(
        sampleTitle: String = "VANSYC 2.0",
        sampleArtist: String = "Leovan Studio",
    ) {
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
            applyIslandTheme()
            mainHandler.removeCallbacks(endPreviewRunnable)
            mainHandler.postDelayed(endPreviewRunnable, 6_500L)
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
            val style = resolveThemeStyle()
            val reducedMotion = VansycStudioPreferences.config.value.reducedMotionOverride
            if (reducedMotion) {
                view.alpha = 1f
                view.scaleX = 1f
                view.scaleY = 1f
            } else {
                view.alpha = 0f
                view.scaleX = 0.86f
                view.scaleY = 0.86f
                view
                    .animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(style.expandDurationMs)
                    .setInterpolator(style.interpolator)
                    .start()
            }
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
        expandedCloseBtn = null
        expandedPrevBtn = null
        expandedNextBtn = null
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
        val style = resolveThemeStyle()
        val container = FrameLayout(appContext).apply {
            setPadding(dp(8), dp(4), dp(8), dp(8))
        }

        val shell = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            background = createThemedIslandBackground(style = style, expanded = false)
            elevation = dp(12).toFloat()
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
            outlineProvider = roundedOutline(dp(style.compactArtCornerDp).toFloat())
            setBackgroundColor(Color.parseColor("#17191F"))
        }

        val cTitle = TextView(appContext).apply {
            setTextColor(style.primaryText)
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
            updateColors(style.wavePrimary, style.waveSecondary)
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
            outlineProvider = roundedOutline(dp(style.expandedArtCornerDp).toFloat())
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
            setTextColor(style.primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val eArtist = TextView(appContext).apply {
            setTextColor(style.secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        metaCol.addView(eTitle)
        metaCol.addView(eArtist)

        val closeBtn = createControlButton(R.drawable.ic_notification_close, dp(32), style.secondaryText, style, accentPill = false) {
            setExpanded(false)
        }

        headerRow.addView(eArt)
        headerRow.addView(metaCol)
        headerRow.addView(closeBtn)

        // Progress bar + timestamps
        val progressBar = ProgressBar(appContext, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressDrawable = createProgressDrawable(style)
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
            setTextColor(style.timeText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val eDuration = TextView(appContext).apply {
            setTextColor(style.timeText)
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

        val likeBtn = createControlButton(R.drawable.ic_widget_heart_outline_nav, dp(40), style.secondaryText, style, accentPill = false) {
            resetAutoCollapse()
            actions.onToggleLike()
        }
        val prevBtn = createControlButton(R.drawable.ic_widget_skip_previous, dp(42), style.controlIcon, style, accentPill = false) {
            resetAutoCollapse()
            actions.onSkipPrevious()
        }
        val playPauseBtn = createControlButton(R.drawable.ic_widget_pause, dp(46), style.accentPillIcon, style, accentPill = true) {
            resetAutoCollapse()
            actions.onTogglePlayPause()
        }
        val nextBtn = createControlButton(R.drawable.ic_widget_skip_next, dp(42), style.controlIcon, style, accentPill = false) {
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
        expandedCloseBtn = closeBtn
        expandedProgressBar = progressBar
        expandedElapsedView = eElapsed
        expandedDurationView = eDuration
        expandedPlayPauseBtn = playPauseBtn
        expandedPrevBtn = prevBtn
        expandedNextBtn = nextBtn
        expandedLikeBtn = likeBtn
        return container
    }

    private fun setExpanded(expand: Boolean) {
        if (!attached || expanded == expand) return
        expanded = expand
        val container = rootContainer ?: return
        val shell = cardShell ?: return
        val cfg = VansycIslandPreferences.config.value
        val style = resolveThemeStyle()
        val reducedMotion = VansycStudioPreferences.config.value.reducedMotionOverride

        if (!reducedMotion) {
            val transition =
                AutoTransition().apply {
                    duration = style.expandDurationMs
                    interpolator = style.interpolator
                }
            TransitionManager.beginDelayedTransition(container, transition)
        }

        shell.background = createThemedIslandBackground(style = style, expanded = expand)
        shell.layoutParams =
            FrameLayout.LayoutParams(
                if (expand) dp(318) else dp(cfg.compactWidthDp),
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
        val style = resolveThemeStyle()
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
            if (state.isLiked) style.wavePrimary else style.secondaryText,
        )
        compactWaveView?.updateColors(style.wavePrimary, style.waveSecondary)
        loadedArtworkBitmap?.let { bmp ->
            compactArtView?.setImageBitmap(bmp)
            expandedArtView?.setImageBitmap(bmp)
        }
        bindProgressOnly()
    }

    private fun applyIslandTheme() {
        val style = resolveThemeStyle()
        cardShell?.background = createThemedIslandBackground(style = style, expanded = expanded)
        compactArtView?.outlineProvider = roundedOutline(dp(style.compactArtCornerDp).toFloat())
        expandedArtView?.outlineProvider = roundedOutline(dp(style.expandedArtCornerDp).toFloat())
        compactTitleView?.setTextColor(style.primaryText)
        expandedTitleView?.setTextColor(style.primaryText)
        expandedArtistView?.setTextColor(style.secondaryText)
        expandedElapsedView?.setTextColor(style.timeText)
        expandedDurationView?.setTextColor(style.timeText)
        expandedCloseBtn?.setColorFilter(style.secondaryText)
        expandedCloseBtn?.background = createControlOval(style.controlBg)
        expandedLikeBtn?.background = createControlOval(style.controlBg)
        expandedPrevBtn?.setColorFilter(style.controlIcon)
        expandedPrevBtn?.background = createControlOval(style.controlBg)
        expandedNextBtn?.setColorFilter(style.controlIcon)
        expandedNextBtn?.background = createControlOval(style.controlBg)
        expandedPlayPauseBtn?.setColorFilter(style.accentPillIcon)
        expandedPlayPauseBtn?.background = createAccentPillBackground(style)
        expandedProgressBar?.progressDrawable = createProgressDrawable(style)
        compactWaveView?.updateColors(style.wavePrimary, style.waveSecondary)
        bindViews()
    }

    private fun resolveThemeStyle(): IslandThemeStyle {
        val studio = VansycStudioPreferences.load(appContext)
        val islandTheme = VansycIslandPreferences.load(appContext).theme
        val intensity = studio.glassIntensity.coerceIn(0.30f, 1.0f)
        val studioPrimary = studio.accentPreset.primaryArgb
        val studioSoft = studio.accentPreset.softArgb

        return when (islandTheme) {
            VansycIslandTheme.LIQUID_GLASS -> {
                val topAlpha = (232 - (intensity * 30f)).roundToInt().coerceIn(194, 238)
                val bottomAlpha = (244 - (intensity * 22f)).roundToInt().coerceIn(210, 246)
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            withAlpha(Color.parseColor("#232836"), topAlpha),
                            withAlpha(Color.parseColor("#13161E"), bottomAlpha),
                            withAlpha(Color.parseColor("#0A0C12"), bottomAlpha),
                        ),
                    topSheenAlpha = (38 * intensity).roundToInt(),
                    borderCompact = Color.parseColor("#52FFFFFF"),
                    borderExpanded = withAlpha(studioSoft, 0x88),
                    borderWidthDp = 1,
                    compactCornerDp = 22,
                    expandedCornerDp = 28,
                    compactArtCornerDp = 13,
                    expandedArtCornerDp = 14,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#BFC5D1"),
                    timeText = Color.parseColor("#A6BFC5D1"),
                    controlBg = Color.parseColor("#22FFFFFF"),
                    controlIcon = Color.WHITE,
                    accentPillBg = studioPrimary,
                    accentPillStroke = withAlpha(studioSoft, 0x99),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#30FFFFFF"),
                    progressFillStart = studioSoft,
                    progressFillEnd = studioPrimary,
                    wavePrimary = studioSoft,
                    waveSecondary = Color.parseColor("#EBFFFFFF"),
                    expandDurationMs = 240L,
                    interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f),
                )
            }

            VansycIslandTheme.DEEP_GLASS ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.parseColor("#F0191C24"),
                            Color.parseColor("#F70B0D12"),
                        ),
                    topSheenAlpha = 20,
                    borderCompact = Color.parseColor("#30BFC5D1"),
                    borderExpanded = Color.parseColor("#4D60A5FA"),
                    borderWidthDp = 1,
                    compactCornerDp = 20,
                    expandedCornerDp = 24,
                    compactArtCornerDp = 10,
                    expandedArtCornerDp = 12,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#AEB6C6"),
                    timeText = Color.parseColor("#8CAEB6C6"),
                    controlBg = Color.parseColor("#18FFFFFF"),
                    controlIcon = Color.WHITE,
                    accentPillBg = studioPrimary,
                    accentPillStroke = withAlpha(studioSoft, 0x66),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#24FFFFFF"),
                    progressFillStart = studioPrimary,
                    progressFillEnd = studioSoft,
                    wavePrimary = studioPrimary,
                    waveSecondary = Color.parseColor("#BFC5D1"),
                    expandDurationMs = 220L,
                    interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f),
                )

            VansycIslandTheme.CRYSTAL_BLUE ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.parseColor("#E8162C52"),
                            Color.parseColor("#EE0E1E3B"),
                            Color.parseColor("#F4081122"),
                        ),
                    topSheenAlpha = 44,
                    borderCompact = Color.parseColor("#8860A5FA"),
                    borderExpanded = Color.parseColor("#CC38BDF8"),
                    borderWidthDp = 1,
                    compactCornerDp = 24,
                    expandedCornerDp = 30,
                    compactArtCornerDp = 13,
                    expandedArtCornerDp = 16,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#BFDBFE"),
                    timeText = Color.parseColor("#9993C5FD"),
                    controlBg = Color.parseColor("#2B60A5FA"),
                    controlIcon = Color.WHITE,
                    accentPillBg = Color.parseColor("#3B82F6"),
                    accentPillStroke = Color.parseColor("#CC93C5FD"),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#3860A5FA"),
                    progressFillStart = Color.parseColor("#38BDF8"),
                    progressFillEnd = Color.parseColor("#3B82F6"),
                    wavePrimary = Color.parseColor("#38BDF8"),
                    waveSecondary = Color.parseColor("#DBEAFE"),
                    expandDurationMs = 260L,
                    interpolator = PathInterpolator(0.18f, 0.9f, 0.26f, 1f),
                )

            VansycIslandTheme.OBSIDIAN ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.parseColor("#F714161B"),
                            Color.parseColor("#FA08090C"),
                        ),
                    topSheenAlpha = 14,
                    borderCompact = Color.parseColor("#44BFC5D1"),
                    borderExpanded = Color.parseColor("#66E2E8F0"),
                    borderWidthDp = 1,
                    compactCornerDp = 18,
                    expandedCornerDp = 22,
                    compactArtCornerDp = 8,
                    expandedArtCornerDp = 10,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#BFC5D1"),
                    timeText = Color.parseColor("#8CBFC5D1"),
                    controlBg = Color.parseColor("#1AFFFFFF"),
                    controlIcon = Color.WHITE,
                    accentPillBg = Color.WHITE,
                    accentPillStroke = Color.parseColor("#80BFC5D1"),
                    accentPillIcon = Color.parseColor("#08090C"),
                    progressTrack = Color.parseColor("#24FFFFFF"),
                    progressFillStart = Color.WHITE,
                    progressFillEnd = Color.parseColor("#BFC5D1"),
                    wavePrimary = Color.WHITE,
                    waveSecondary = Color.parseColor("#94A3B8"),
                    expandDurationMs = 200L,
                    interpolator = PathInterpolator(0.3f, 0f, 0.2f, 1f),
                )

            VansycIslandTheme.MINIMAL_WHITE ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.parseColor("#F4FFFFFF"),
                            Color.parseColor("#ECECF1FA"),
                        ),
                    topSheenAlpha = 60,
                    borderCompact = Color.parseColor("#FFFFFFFF"),
                    borderExpanded = Color.parseColor("#993B82F6"),
                    borderWidthDp = 1,
                    compactCornerDp = 24,
                    expandedCornerDp = 28,
                    compactArtCornerDp = 13,
                    expandedArtCornerDp = 14,
                    primaryText = Color.parseColor("#08090C"),
                    secondaryText = Color.parseColor("#475569"),
                    timeText = Color.parseColor("#64748B"),
                    controlBg = Color.parseColor("#1408090C"),
                    controlIcon = Color.parseColor("#08090C"),
                    accentPillBg = Color.parseColor("#2563EB"),
                    accentPillStroke = Color.parseColor("#663B82F6"),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#2208090C"),
                    progressFillStart = Color.parseColor("#2563EB"),
                    progressFillEnd = Color.parseColor("#3B82F6"),
                    wavePrimary = Color.parseColor("#2563EB"),
                    waveSecondary = Color.parseColor("#0F172A"),
                    expandDurationMs = 230L,
                    interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f),
                )

            VansycIslandTheme.AURORA ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.parseColor("#E60F2944"),
                            Color.parseColor("#EC161B3A"),
                            Color.parseColor("#F20C1022"),
                        ),
                    topSheenAlpha = 48,
                    borderCompact = Color.parseColor("#8838BDF8"),
                    borderExpanded = Color.parseColor("#AA818CF8"),
                    borderWidthDp = 1,
                    compactCornerDp = 26,
                    expandedCornerDp = 32,
                    compactArtCornerDp = 13,
                    expandedArtCornerDp = 16,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#C7D2FE"),
                    timeText = Color.parseColor("#99A5B4FC"),
                    controlBg = Color.parseColor("#2838BDF8"),
                    controlIcon = Color.WHITE,
                    accentPillBg = Color.parseColor("#0EA5E9"),
                    accentPillStroke = Color.parseColor("#CC818CF8"),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#32FFFFFF"),
                    progressFillStart = Color.parseColor("#38BDF8"),
                    progressFillEnd = Color.parseColor("#818CF8"),
                    wavePrimary = Color.parseColor("#38BDF8"),
                    waveSecondary = Color.parseColor("#A5B4FC"),
                    expandDurationMs = 290L,
                    interpolator = PathInterpolator(0.16f, 1f, 0.3f, 1f),
                )

            VansycIslandTheme.PURE_BLACK ->
                IslandThemeStyle(
                    surfaceColors =
                        intArrayOf(
                            Color.BLACK,
                            Color.BLACK,
                        ),
                    topSheenAlpha = 0,
                    borderCompact = Color.parseColor("#22FFFFFF"),
                    borderExpanded = Color.parseColor("#38FFFFFF"),
                    borderWidthDp = 1,
                    compactCornerDp = 24,
                    expandedCornerDp = 28,
                    compactArtCornerDp = 13,
                    expandedArtCornerDp = 14,
                    primaryText = Color.WHITE,
                    secondaryText = Color.parseColor("#A1A8B6"),
                    timeText = Color.parseColor("#80A1A8B6"),
                    controlBg = Color.parseColor("#19FFFFFF"),
                    controlIcon = Color.WHITE,
                    accentPillBg = studioPrimary,
                    accentPillStroke = withAlpha(studioSoft, 0x55),
                    accentPillIcon = Color.WHITE,
                    progressTrack = Color.parseColor("#24FFFFFF"),
                    progressFillStart = studioPrimary,
                    progressFillEnd = studioSoft,
                    wavePrimary = studioSoft,
                    waveSecondary = Color.WHITE,
                    expandDurationMs = 200L,
                    interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f),
                )
        }
    }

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
        style: IslandThemeStyle,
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
            background = if (accentPill) createAccentPillBackground(style) else createControlOval(style.controlBg)
            setOnClickListener { onClick() }
        }

    private fun createControlOval(bgColor: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bgColor)
        }

    private fun createAccentPillBackground(style: IslandThemeStyle): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(style.accentPillBg)
            setStroke(dp(1), style.accentPillStroke)
        }

    private fun createThemedIslandBackground(
        style: IslandThemeStyle,
        expanded: Boolean,
    ): Drawable {
        val radius = dp(if (expanded) style.expandedCornerDp else style.compactCornerDp).toFloat()
        val base =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                style.surfaceColors,
            ).apply {
                cornerRadius = radius
                setStroke(
                    dp(style.borderWidthDp).coerceAtLeast(1),
                    if (expanded) style.borderExpanded else style.borderCompact,
                )
            }
        if (style.topSheenAlpha <= 0) return base

        val sheen =
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(style.topSheenAlpha, 255, 255, 255),
                    Color.TRANSPARENT,
                ),
            ).apply {
                cornerRadius = radius
            }
        return LayerDrawable(arrayOf(base, sheen)).apply {
            setLayerInset(1, dp(1), dp(1), dp(1), dp(if (expanded) 44 else 16))
        }
    }

    private fun createProgressDrawable(style: IslandThemeStyle): LayerDrawable {
        val bg =
            GradientDrawable().apply {
                cornerRadius = dp(4).toFloat()
                setColor(style.progressTrack)
            }
        val fill =
            GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(style.progressFillStart, style.progressFillEnd),
            ).apply {
                cornerRadius = dp(4).toFloat()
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
    private val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#60A5FA") }
    private val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6FFFFFF") }

    fun updateColors(
        primaryArgb: Int,
        secondaryArgb: Int,
    ) {
        if (primaryPaint.color != primaryArgb || secondaryPaint.color != secondaryArgb) {
            primaryPaint.color = primaryArgb
            secondaryPaint.color = secondaryArgb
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
            canvas.drawRoundRect(rect, r, r, if (i % 2 == 0) primaryPaint else secondaryPaint)
        }
    }
}
