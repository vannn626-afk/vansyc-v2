/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.capsule

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metrolist.android.playback.MusicService
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.island_always_show
import com.metrolist.shared.generated.resources.island_enable_title
import com.metrolist.shared.generated.resources.island_grant_permission
import com.metrolist.shared.generated.resources.island_oem_hint
import com.metrolist.shared.generated.resources.island_offset_x
import com.metrolist.shared.generated.resources.island_offset_y
import com.metrolist.shared.generated.resources.island_permission_granted
import com.metrolist.shared.generated.resources.island_permission_missing
import com.metrolist.shared.generated.resources.island_preview_button
import com.metrolist.shared.generated.resources.island_reset_position
import com.metrolist.shared.generated.resources.island_width
import com.metrolist.shared.generated.resources.vansyc_capsule_title
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycIslandSetupSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val config by VansycIslandPreferences.config.collectAsState()
    val studioConfig = rememberVansycStudioConfig()
    val accent = studioConfig.accentPreset.primaryColor
    val softAccent = studioConfig.accentPreset.softColor
    var hasOverlayPermission by remember { mutableStateOf(VansycCapsulePermissions.canDrawOverlay(context)) }

    DisposableEffect(lifecycleOwner, context) {
        VansycIslandPreferences.load(context)
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasOverlayPermission = VansycCapsulePermissions.canDrawOverlay(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "VANSYC ISLAND 2.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = softAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = stringResource(Res.string.vansyc_capsule_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
            }

            // 1. Live Island Theme Gallery (7 Distinct Styles)
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(
                            shape = RoundedCornerShape(22.dp),
                            level = VansycGlassLevel.FLOATING,
                        ).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VansycSectionHeader(
                    title = "Island Theme (${config.theme.displayName})",
                    subtitle = config.theme.subtitle,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VansycIslandTheme.entries.forEach { theme ->
                        val selected = config.theme == theme
                        IslandThemePreviewTile(
                            theme = theme,
                            selected = selected,
                            selectionAccent = softAccent,
                            onClick = {
                                VansycIslandPreferences.update(context) { it.copy(theme = theme) }
                                if (hasOverlayPermission) {
                                    runCatching {
                                        context.startService(
                                            Intent(context, MusicService::class.java).setAction(MusicService.ACTION_PREVIEW_ISLAND),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // 2. Overlay Permission Card (Works on ALL Android 10+ phones)
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(
                            shape = RoundedCornerShape(20.dp),
                            level = if (!hasOverlayPermission) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FROSTED,
                        ).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text =
                        stringResource(
                            if (hasOverlayPermission) Res.string.island_permission_granted else Res.string.island_permission_missing,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasOverlayPermission) softAccent else VansycColors.PureWhite,
                )
                if (!hasOverlayPermission) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(VansycCapsulePermissions.createOverlaySettingsIntent(context))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("island_grant_permission_button"),
                    ) {
                        Text(stringResource(Res.string.island_grant_permission), color = VansycColors.PureWhite)
                    }
                }
            }

            // 3. Toggles
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(20.dp), level = VansycGlassLevel.FROSTED)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(Res.string.island_enable_title), color = VansycColors.PureWhite)
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = { checked ->
                            VansycIslandPreferences.update(context) { it.copy(enabled = checked) }
                        },
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = VansycColors.PureWhite,
                                checkedTrackColor = accent,
                            ),
                        modifier = Modifier.testTag("island_enable_switch"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(Res.string.island_always_show), color = VansycColors.SilverMist)
                    Switch(
                        checked = config.showInsideApp,
                        onCheckedChange = { checked ->
                            VansycIslandPreferences.update(context) { it.copy(showInsideApp = checked) }
                        },
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = VansycColors.PureWhite,
                                checkedTrackColor = accent,
                            ),
                        modifier = Modifier.testTag("island_show_inside_app_switch"),
                    )
                }
            }

            // 4. Notch / Camera Punch-Hole Calibration Sliders
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(20.dp), level = VansycGlassLevel.DEEP)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "${stringResource(Res.string.island_offset_y)} (${config.offsetYDp}dp)",
                    color = VansycColors.SilverMist,
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = config.offsetYDp.toFloat(),
                    onValueChange = { v -> VansycIslandPreferences.update(context) { it.copy(offsetYDp = v.toInt()) } },
                    valueRange = -8f..120f,
                    colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
                    modifier = Modifier.testTag("island_offset_y_slider"),
                )
                Text(
                    "${stringResource(Res.string.island_offset_x)} (${config.offsetXDp}dp)",
                    color = VansycColors.SilverMist,
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = config.offsetXDp.toFloat(),
                    onValueChange = { v -> VansycIslandPreferences.update(context) { it.copy(offsetXDp = v.toInt()) } },
                    valueRange = -100f..100f,
                    colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
                    modifier = Modifier.testTag("island_offset_x_slider"),
                )
                Text(
                    "${stringResource(Res.string.island_width)} (${config.compactWidthDp}dp)",
                    color = VansycColors.SilverMist,
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = config.compactWidthDp.toFloat(),
                    onValueChange = { v -> VansycIslandPreferences.update(context) { it.copy(compactWidthDp = v.toInt()) } },
                    valueRange = 160f..260f,
                    colors = SliderDefaults.colors(thumbColor = softAccent, activeTrackColor = accent),
                    modifier = Modifier.testTag("island_width_slider"),
                )
            }

            // 5. Reset & Live Preview Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        VansycIslandPreferences.update(context) {
                            it.copy(
                                offsetYDp = 8,
                                offsetXDp = 0,
                                compactWidthDp = 204,
                                theme = VansycIslandTheme.LIQUID_GLASS,
                            )
                        }
                    },
                    border = BorderStroke(1.dp, VansycColors.SilverMist.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("island_reset_button"),
                ) {
                    Text(stringResource(Res.string.island_reset_position), color = VansycColors.SilverMist)
                }
                Button(
                    onClick = {
                        if (!hasOverlayPermission) {
                            runCatching {
                                context.startActivity(VansycCapsulePermissions.createOverlaySettingsIntent(context))
                            }
                        } else {
                            runCatching {
                                context.startService(
                                    Intent(context, MusicService::class.java).setAction(MusicService.ACTION_PREVIEW_ISLAND),
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("island_preview_button"),
                ) {
                    Text(stringResource(Res.string.island_preview_button), color = VansycColors.PureWhite)
                }
            }

            Text(
                text = stringResource(Res.string.island_oem_hint),
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist.copy(alpha = 0.78f),
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun IslandThemePreviewTile(
    theme: VansycIslandTheme,
    selected: Boolean,
    selectionAccent: Color,
    onClick: () -> Unit,
) {
    val pillTextColor = if (theme.isLightSurface) VansycColors.ObsidianBlack else VansycColors.PureWhite
    val pillAccent = Color(theme.previewAccentHex)
    Column(
        modifier =
            Modifier
                .width(126.dp)
                .testTag("island_theme_${theme.name.lowercase()}")
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (selected) selectionAccent.copy(alpha = 0.16f) else VansycColors.DeepGraphite.copy(alpha = 0.65f),
                ).border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) selectionAccent else VansycColors.PureWhite.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp),
                ).clickable(onClick = onClick)
                .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Miniature capsule pill showing true surface, border & waveform palette
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(theme.previewTopHex), Color(theme.previewBottomHex)),
                        ),
                    ).border(1.dp, Color(theme.previewBorderHex), CircleShape)
                    .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(pillAccent.copy(alpha = 0.85f)),
            )
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(pillTextColor.copy(alpha = 0.65f)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 2.dp, height = 7.dp).clip(CircleShape).background(pillAccent))
                Box(Modifier.size(width = 2.dp, height = 11.dp).clip(CircleShape).background(pillTextColor.copy(alpha = 0.85f)))
                Box(Modifier.size(width = 2.dp, height = 6.dp).clip(CircleShape).background(pillAccent))
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Check,
                    contentDescription = "Selected",
                    tint = selectionAccent,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = theme.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) VansycColors.PureWhite else VansycColors.SilverMist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
