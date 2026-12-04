/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VansycAccentPreset(
    val displayName: String,
    val primaryHex: Long,
    val softHex: Long,
) {
    ELECTRIC_BLUE("Electric Blue", 0xFF3985FFL, 0xFF72ACFFL),
    SOFT_BLUE("Soft Blue", 0xFF5A9BFFL, 0xFF91C2FFL),
    ARCTIC_CYAN("Crystal Azure", 0xFF2B7CE9L, 0xFF68B6FFL),
    COBALT_INDIGO("Deep Cobalt", 0xFF2563EBL, 0xFF60A5FAL),
    SILVER_FROST("Silver Mist", 0xFFBFC7D5L, 0xFFF4F6FAL),
    ;

    val primaryColor: Color get() = Color(primaryHex)
    val softColor: Color get() = Color(softHex)
    val primaryArgb: Int get() = primaryHex.toInt()
    val softArgb: Int get() = softHex.toInt()

    companion object {
        fun fromName(name: String?): VansycAccentPreset =
            entries.firstOrNull { it.name == name } ?: ELECTRIC_BLUE
    }
}

enum class VansycVisualizerStyle(
    val displayName: String,
) {
    LIQUID_BARS("Liquid Bars"),
    HORIZON_WAVE("Horizon Wave"),
    PULSE_ORBS("Pulse Orbs"),
    MINIMAL_LINE("Minimal Line"),
    ;

    companion object {
        fun fromName(name: String?): VansycVisualizerStyle =
            entries.firstOrNull { it.name == name } ?: LIQUID_BARS
    }
}

enum class VansycPlayerDeckMode(
    val displayName: String,
) {
    ARTWORK("Artwork"),
    VINYL("Vinyl"),
    ;

    companion object {
        fun fromName(name: String?): VansycPlayerDeckMode =
            entries.firstOrNull { it.name == name } ?: ARTWORK
    }
}

data class VansycStudioConfig(
    val glassIntensity: Float = 0.78f,
    val accentPreset: VansycAccentPreset = VansycAccentPreset.ELECTRIC_BLUE,
    val visualizerStyle: VansycVisualizerStyle = VansycVisualizerStyle.LIQUID_BARS,
    val playerDeckMode: VansycPlayerDeckMode = VansycPlayerDeckMode.ARTWORK,
    val showHomeGreeting: Boolean = true,
    val showHomeQuickDock: Boolean = true,
    val showContinueListening: Boolean = true,
    val reducedMotionOverride: Boolean = false,
    val widgetDarkGlass: Boolean = true,
)

/**
 * Lightweight in-process sleep timer deadline tracker synchronized with
 * PlayerConnection.startSleepTimer / cancelSleepTimer so Player headers
 * can show a live countdown pill without depending on internal timer internals.
 */
object VansycSleepTimerTracker {
    private val _endTimeMs = MutableStateFlow<Long?>(null)
    val endTimeMs: StateFlow<Long?> = _endTimeMs.asStateFlow()

    fun onStarted(durationMs: Long) {
        if (durationMs <= 0L) {
            _endTimeMs.value = null
        } else {
            _endTimeMs.value = System.currentTimeMillis() + durationMs
        }
    }

    fun onCancelled() {
        _endTimeMs.value = null
    }

    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = _endTimeMs.value ?: return 0L
        val diff = target - nowMs
        if (diff <= 0L) {
            _endTimeMs.value = null
            return 0L
        }
        return diff
    }
}

object VansycStudioPreferences {
    private const val PREFS_NAME = "vansyc_studio_prefs"
    private const val KEY_GLASS_INTENSITY = "studio_glass_intensity"
    private const val KEY_ACCENT_PRESET = "studio_accent_preset"
    private const val KEY_VISUALIZER_STYLE = "studio_visualizer_style"
    private const val KEY_PLAYER_DECK_MODE = "studio_player_deck_mode"
    private const val KEY_SHOW_HOME_GREETING = "studio_show_home_greeting"
    private const val KEY_SHOW_HOME_QUICK_DOCK = "studio_show_home_quick_dock"
    private const val KEY_SHOW_CONTINUE_LISTENING = "studio_show_continue_listening"
    private const val KEY_REDUCED_MOTION_OVERRIDE = "studio_reduced_motion_override"
    private const val KEY_WIDGET_DARK_GLASS = "studio_widget_dark_glass"

    private val _config = MutableStateFlow(VansycStudioConfig())
    val config: StateFlow<VansycStudioConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): VansycStudioConfig {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _config.value =
                        VansycStudioConfig(
                            glassIntensity = prefs.getFloat(KEY_GLASS_INTENSITY, 0.78f).coerceIn(0.30f, 1.0f),
                            accentPreset = VansycAccentPreset.fromName(prefs.getString(KEY_ACCENT_PRESET, null)),
                            visualizerStyle = VansycVisualizerStyle.fromName(prefs.getString(KEY_VISUALIZER_STYLE, null)),
                            playerDeckMode = VansycPlayerDeckMode.fromName(prefs.getString(KEY_PLAYER_DECK_MODE, null)),
                            showHomeGreeting = prefs.getBoolean(KEY_SHOW_HOME_GREETING, true),
                            showHomeQuickDock = prefs.getBoolean(KEY_SHOW_HOME_QUICK_DOCK, true),
                            showContinueListening = prefs.getBoolean(KEY_SHOW_CONTINUE_LISTENING, true),
                            reducedMotionOverride = prefs.getBoolean(KEY_REDUCED_MOTION_OVERRIDE, false),
                            widgetDarkGlass = prefs.getBoolean(KEY_WIDGET_DARK_GLASS, true),
                        )
                    loaded = true
                }
            }
        }
        return _config.value
    }

    fun update(
        context: Context,
        transform: (VansycStudioConfig) -> VansycStudioConfig,
    ): VansycStudioConfig {
        val current = load(context)
        val raw = transform(current)
        val updated = raw.copy(glassIntensity = raw.glassIntensity.coerceIn(0.30f, 1.0f))
        _config.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_GLASS_INTENSITY, updated.glassIntensity)
            .putString(KEY_ACCENT_PRESET, updated.accentPreset.name)
            .putString(KEY_VISUALIZER_STYLE, updated.visualizerStyle.name)
            .putString(KEY_PLAYER_DECK_MODE, updated.playerDeckMode.name)
            .putBoolean(KEY_SHOW_HOME_GREETING, updated.showHomeGreeting)
            .putBoolean(KEY_SHOW_HOME_QUICK_DOCK, updated.showHomeQuickDock)
            .putBoolean(KEY_SHOW_CONTINUE_LISTENING, updated.showContinueListening)
            .putBoolean(KEY_REDUCED_MOTION_OVERRIDE, updated.reducedMotionOverride)
            .putBoolean(KEY_WIDGET_DARK_GLASS, updated.widgetDarkGlass)
            .apply()
        return updated
    }

    fun reset(context: Context): VansycStudioConfig = update(context) { VansycStudioConfig() }
}
