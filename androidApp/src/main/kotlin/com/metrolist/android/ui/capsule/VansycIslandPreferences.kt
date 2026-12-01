/*
 * VANSYC (Leovan studio) - Based on Metrolist Project (GPL-3.0)
 */

package com.metrolist.android.ui.capsule

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VansycIslandConfig(
    val enabled: Boolean = true,
    val showInsideApp: Boolean = false,
    val offsetYDp: Int = 8,
    val offsetXDp: Int = 0,
    val compactWidthDp: Int = 204,
)

object VansycIslandPreferences {
    private const val PREFS_NAME = "vansyc_island_prefs"
    private const val KEY_ENABLED = "island_enabled"
    private const val KEY_SHOW_INSIDE_APP = "island_show_inside_app"
    private const val KEY_OFFSET_Y = "island_offset_y_dp"
    private const val KEY_OFFSET_X = "island_offset_x_dp"
    private const val KEY_WIDTH = "island_compact_width_dp"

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
            .apply()
        return updated
    }
}
