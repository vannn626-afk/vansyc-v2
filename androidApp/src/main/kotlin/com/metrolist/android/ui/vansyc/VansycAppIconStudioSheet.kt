/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.vansyc

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.utils.AppIcon
import com.metrolist.android.utils.IconUtils
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons

data class VansycIconEdition(
    val appIcon: AppIcon,
    val title: String,
    val subtitle: String,
)

private val VANSYC_ICON_EDITIONS =
    listOf(
        VansycIconEdition(AppIcon.ORIGINAL, "Classic Blue", "Signature Obsidian & Electric Blue glow"),
        VansycIconEdition(AppIcon.ZENITH_WHITE, "Pure White", "Frosted platinum surface with obsidian emblem"),
        VansycIconEdition(AppIcon.ARCTIC_HAZE, "Deep Blue", "Cobalt sapphire gradient with luminous V-note"),
        VansycIconEdition(AppIcon.STATIC, "Monochrome", "Brushed graphite & crisp silver mist"),
        VansycIconEdition(AppIcon.LAVENDER_LEAP, "Minimal", "Matte deep graphite with electric blue mark"),
        VansycIconEdition(AppIcon.ZENITH_BLACK, "Dark Edition", "Stealth pure OLED black & soft blue emblem"),
        VansycIconEdition(AppIcon.GRADIENT, "Premium Edition", "Liquid Glass sapphire-cyan halo edition"),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycAppIconStudioSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    var selectedIcon by remember { mutableStateOf(AppIcon.fromPreference(Settings.shared.appIcon)) }
    val activeEdition = VANSYC_ICON_EDITIONS.firstOrNull { it.appIcon == selectedIcon } ?: VANSYC_ICON_EDITIONS.first()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VansycColors.ObsidianBlack,
        contentColor = VansycColors.PureWhite,
    ) {
        CompositionLocalProvider(LocalVansycDarkSurface provides true) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "VANSYC APP ICON STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = softAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = "7 Adaptive Launcher Editions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
            }

            // Active Icon Hero Preview Card
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .vansycRoleGlass(
                            role = VansycGlassRole.ELEVATED_DIALOG,
                            shape = RoundedCornerShape(24.dp),
                            active = true,
                        ).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                VansycAppIconPreviewTile(
                    appIcon = activeEdition.appIcon,
                    title = activeEdition.title,
                    selected = true,
                    softAccent = softAccent,
                    modifier = Modifier.size(68.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ACTIVE LAUNCHER ICON",
                        style = MaterialTheme.typography.labelSmall,
                        color = softAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                    )
                    Text(
                        text = activeEdition.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VansycColors.PureWhite,
                    )
                    Text(
                        text = activeEdition.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                    )
                }
            }

            // All 7 Editions rendered with crash-proof VansycDrawableImage
            VANSYC_ICON_EDITIONS.forEach { edition ->
                val isSelected = selectedIcon == edition.appIcon
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 76.dp)
                            .testTag("icon_studio_${edition.appIcon.name.lowercase()}")
                            .vansycRoleGlass(
                                role = VansycGlassRole.SETTINGS_FROST,
                                shape = RoundedCornerShape(22.dp),
                                active = isSelected,
                            ).clickable {
                                val switched =
                                    runCatching {
                                        IconUtils.setIcon(context, edition.appIcon)
                                        Settings.shared.appIcon = edition.appIcon.name
                                        selectedIcon = edition.appIcon
                                        true
                                    }.getOrDefault(false)
                                Toast
                                    .makeText(
                                        context,
                                        if (switched) {
                                            "App icon updated to ${edition.title}. Your launcher may take a few seconds to refresh."
                                        } else {
                                            "Your launcher prevented switching to ${edition.title}."
                                        },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                            }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    VansycAppIconPreviewTile(
                        appIcon = edition.appIcon,
                        title = edition.title,
                        selected = isSelected,
                        softAccent = softAccent,
                        modifier = Modifier.size(56.dp),
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = edition.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VansycColors.PureWhite,
                        )
                        Text(
                            text = edition.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = VansycColors.SilverMist,
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier =
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Filled.Check,
                                contentDescription = "Active Icon",
                                tint = VansycColors.PureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.CLEAR, contentPadding = 12.dp) {
                Text(
                    text = "Android Launcher Note: Switching icons updates Android's launcher activity-alias. Some OEM launchers (HyperOS/MIUI, One UI, ColorOS) briefly cache icons or recreate the home shortcut.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        }
    }
}

@Composable
fun VansycAppIconPreviewTile(
    appIcon: AppIcon,
    title: String,
    selected: Boolean,
    softAccent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) softAccent else VansycColors.PureWhite.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(16.dp),
                ),
        contentAlignment = Alignment.Center,
    ) {
        appIcon.previewBackgroundRes?.let { bgRes ->
            VansycDrawableImage(
                resId = bgRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        VansycDrawableImage(
            resId = appIcon.previewRes,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
