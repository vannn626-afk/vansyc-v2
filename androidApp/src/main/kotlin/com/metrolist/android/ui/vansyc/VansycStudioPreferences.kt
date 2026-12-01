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
    ELECTRIC_BLUE("Electric Blue", 0xFF3B82F6L, 0xFF60A5FAL),
    SOFT_BLUE("Soft Blue", 0xFF60A5FAL, 0xFF93C5FDL),
    ARCTIC_CYAN("Arctic Cyan", 0xFF0EA5E9L, 0xFF38BDF8L),
    COBALT_INDIGO("Cobalt", 0xFF4F46E5L, 0xFF818CF8L),
    SILVER_FROST("Silver Mist", 0xFFBFC5D1L, 0xFFE2E8F0L),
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

data class VansycStudioConfig(
    val glassIntensity: Float = 0.78f,
    val accentPreset: VansycAccentPreset = VansycAccentPreset.ELECTRIC_BLUE,
    val visualizerStyle: VansycVisualizerStyle = VansycVisualizerStyle.LIQUID_BARS,
    val showHomeGreeting: Boolean = true,
    val showHomeQuickDock: Boolean = true,
    val reducedMotionOverride: Boolean = false,
    val widgetDarkGlass: Boolean = true,
)

object VansycStudioPreferences {
    private const val PREFS_NAME = "vansyc_studio_prefs"
    private const val KEY_GLASS_INTENSITY = "studio_glass_intensity"
    private const val KEY_ACCENT_PRESET = "studio_accent_preset"
    private const val KEY_VISUALIZER_STYLE = "studio_visualizer_style"
    private const val KEY_SHOW_HOME_GREETING = "studio_show_home_greeting"
    private const val KEY_SHOW_HOME_QUICK_DOCK = "studio_show_home_quick_dock"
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
                            showHomeGreeting = prefs.getBoolean(KEY_SHOW_HOME_GREETING, true),
                            showHomeQuickDock = prefs.getBoolean(KEY_SHOW_HOME_QUICK_DOCK, true),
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
            .putBoolean(KEY_SHOW_HOME_GREETING, updated.showHomeGreeting)
            .putBoolean(KEY_SHOW_HOME_QUICK_DOCK, updated.showHomeQuickDock)
            .putBoolean(KEY_REDUCED_MOTION_OVERRIDE, updated.reducedMotionOverride)
            .putBoolean(KEY_WIDGET_DARK_GLASS, updated.widgetDarkGlass)
            .apply()
        return updated
    }

    fun reset(context: Context): VansycStudioConfig = update(context) { VansycStudioConfig() }
}
