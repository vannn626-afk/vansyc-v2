/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.capsule

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metrolist.android.playback.MusicService
import com.metrolist.android.ui.vansyc.VansycColors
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
        containerColor = VansycColors.DeepGraphite,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.vansyc_capsule_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = VansycColors.PureWhite,
            )

            // Overlay permission card (Works on ALL Android 10+ phones)
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(
                            shape = RoundedCornerShape(20.dp),
                            accentGlow = !hasOverlayPermission,
                            elevated = true,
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
                        modifier = Modifier.testTag("island_grant_permission_button"),
                    ) {
                        Text(stringResource(Res.string.island_grant_permission), color = VansycColors.PureWhite)
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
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

            // Notch / Camera Punch-Hole Calibration Sliders
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycSurfaceGlass(shape = RoundedCornerShape(20.dp))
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        VansycIslandPreferences.update(context) {
                            it.copy(offsetYDp = 8, offsetXDp = 0, compactWidthDp = 204)
                        }
                    },
                    border = BorderStroke(1.dp, VansycColors.SilverMist.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f).testTag("island_reset_button"),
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
                    modifier = Modifier.weight(1f).testTag("island_preview_button"),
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
