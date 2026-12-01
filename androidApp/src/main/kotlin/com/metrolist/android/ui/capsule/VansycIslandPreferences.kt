/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.capsule

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Seven genuinely distinct visual & motion themes for Vansyc Island 2.0.
 */
enum class VansycIslandTheme(
    val displayName: String,
    val subtitle: String,
    val previewTopHex: Long,
    val previewBottomHex: Long,
    val previewBorderHex: Long,
    val previewAccentHex: Long,
    val isLightSurface: Boolean = false,
) {
    LIQUID_GLASS(
        displayName = "Liquid Glass",
        subtitle = "Translucent specular glass with soft refraction sheen",
        previewTopHex = 0xD8222733L,
        previewBottomHex = 0xE80C0E14L,
        previewBorderHex = 0x66FFFFFFL,
        previewAccentHex = 0xFF60A5FAL,
    ),
    DEEP_GLASS(
        displayName = "Deep Glass",
        subtitle = "High-contrast smoked graphite with frosted rim",
        previewTopHex = 0xEE1A1E27L,
        previewBottomHex = 0xF50A0C10L,
        previewBorderHex = 0x38BFC5D1L,
        previewAccentHex = 0xFF3B82F6L,
    ),
    CRYSTAL_BLUE(
        displayName = "Crystal Blue",
        subtitle = "Luminous sapphire glass with electric blue edges",
        previewTopHex = 0xE6152A4DL,
        previewBottomHex = 0xF0091326L,
        previewBorderHex = 0x9960A5FAL,
        previewAccentHex = 0xFF38BDF8L,
    ),
    OBSIDIAN(
        displayName = "Obsidian",
        subtitle = "Matte obsidian capsule with precision silver trim",
        previewTopHex = 0xF514161BL,
        previewBottomHex = 0xFA08090CL,
        previewBorderHex = 0x4DBFC5D1L,
        previewAccentHex = 0xFFE2E8F0L,
    ),
    MINIMAL_WHITE(
        displayName = "Minimal White",
        subtitle = "Crisp light frost glass with obsidian typography",
        previewTopHex = 0xF2FFFFFFL,
        previewBottomHex = 0xE8E8EEF8L,
        previewBorderHex = 0xCCFFFFFFL,
        previewAccentHex = 0xFF2563EBL,
        isLightSurface = true,
    ),
    AURORA(
        displayName = "Aurora",
        subtitle = "Dynamic cyan-cobalt atmospheric sheen & fluid bounce",
        previewTopHex = 0xE60F2842L,
        previewBottomHex = 0xEE181A38L,
        previewBorderHex = 0x8838BDF8L,
        previewAccentHex = 0xFF38BDF8L,
    ),
    PURE_BLACK(
        displayName = "Pure Black",
        subtitle = "True OLED black seamless around punch-hole cameras",
        previewTopHex = 0xFF000000L,
        previewBottomHex = 0xFF000000L,
        previewBorderHex = 0x24FFFFFFL,
        previewAccentHex = 0xFF3B82F6L,
    ),
    ;

    companion object {
        fun fromName(name: String?): VansycIslandTheme =
            entries.firstOrNull { it.name == name } ?: LIQUID_GLASS
    }
}

data class VansycIslandConfig(
    val enabled: Boolean = true,
    val showInsideApp: Boolean = false,
    val offsetYDp: Int = 8,
    val offsetXDp: Int = 0,
    val compactWidthDp: Int = 204,
    val theme: VansycIslandTheme = VansycIslandTheme.LIQUID_GLASS,
)

object VansycIslandPreferences {
    private const val PREFS_NAME = "vansyc_island_prefs"
    private const val KEY_ENABLED = "island_enabled"
    private const val KEY_SHOW_INSIDE_APP = "island_show_inside_app"
    private const val KEY_OFFSET_Y = "island_offset_y_dp"
    private const val KEY_OFFSET_X = "island_offset_x_dp"
    private const val KEY_WIDTH = "island_compact_width_dp"
    private const val KEY_THEME = "island_theme"

    private val _config = MutableStateFlow(VansycIslandConfig())
    val config: StateFlow<VansycIslandConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context): VansycIslandConfig {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _config.value =
                        VansycIslandConfig(
                            enabled = prefs.getBoolean(KEY_ENABLED, true),
                            showInsideApp = prefs.getBoolean(KEY_SHOW_INSIDE_APP, false),
                            offsetYDp = prefs.getInt(KEY_OFFSET_Y, 8),
                            offsetXDp = prefs.getInt(KEY_OFFSET_X, 0),
                            compactWidthDp = prefs.getInt(KEY_WIDTH, 204),
                            theme = VansycIslandTheme.fromName(prefs.getString(KEY_THEME, null)),
                        )
                    loaded = true
                }
            }
        }
        return _config.value
    }

    fun update(
        context: Context,
        transform: (VansycIslandConfig) -> VansycIslandConfig,
    ): VansycIslandConfig {
        val current = load(context)
        val updated = transform(current)
        _config.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, updated.enabled)
            .putBoolean(KEY_SHOW_INSIDE_APP, updated.showInsideApp)
            .putInt(KEY_OFFSET_Y, updated.offsetYDp.coerceIn(-12, 160))
            .putInt(KEY_OFFSET_X, updated.offsetXDp.coerceIn(-140, 140))
            .putInt(KEY_WIDTH, updated.compactWidthDp.coerceIn(156, 280))
            .putString(KEY_THEME, updated.theme.name)
            .apply()
        return updated
    }
}
