/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.BuildConfig
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.R
import com.metrolist.android.ui.vansyc.VansycAmbientDivider
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassPillButton
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.LocalSettingsPageHasTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AndroidAboutScreen(
    onNavigateBack: () -> Unit,
    onDevtoolsUnlocked: () -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val miniPlayerInset = LocalMiniPlayerBottomInset.current
    val hasHostTopBar = LocalSettingsPageHasTopBar.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    var versionTapCount by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = VansycColors.ObsidianBlack,
        topBar = {
            if (!hasHostTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            text = "About VANSYC",
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("about_back_button")) {
                            Icon(
                                imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = VansycColors.PureWhite,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = miniPlayerInset + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. VANSYC Hero Brand Card
            item(key = "vansyc_hero") {
                VansycGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = true,
                    elevated = true,
                    contentPadding = 24.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(accent.copy(alpha = 0.38f), VansycColors.ObsidianBlack),
                                        ),
                                    ).vansycSurfaceGlass(shape = RoundedCornerShape(24.dp), accentGlow = true),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = "VANSYC Logo",
                                modifier = Modifier.size(72.dp),
                            )
                        }

                        Text(
                            text = "VANSYC",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp,
                            color = VansycColors.PureWhite,
                        )
                        Text(
                            text = "Leovan Studio | Mhmmd Sofandi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = softAccent,
                        )
                        Text(
                            text = "A Liquid Glass music experience crafted for Android 10+ with immersive playback, Vansyc Island, and on-device Posterr depth studio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VansycColors.SilverMist,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(4.dp))

                        // Version badge (tap 7 times to unlock developer tools)
                        Box(
                            modifier =
                                Modifier
                                    .testTag("about_version_badge")
                                    .clip(CircleShape)
                                    .vansycSurfaceGlass(shape = CircleShape, accentGlow = false)
                                    .clickable {
                                        versionTapCount++
                                        if (versionTapCount >= 7) {
                                            versionTapCount = 0
                                            Settings.shared.setDevtoolsEnabled(true)
                                            Toast.makeText(context, "Developer Tools Unlocked", Toast.LENGTH_SHORT).show()
                                            onDevtoolsUnlocked()
                                        }
                                    }.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            val buildLabel = if (BuildConfig.DEBUG) "v${BuildConfig.VERSION_NAME} • Debug" else "v${BuildConfig.VERSION_NAME}"
                            Text(
                                text = buildLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // 2. Product Architecture Highlights
            item(key = "vansyc_highlights") {
                VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                    VansycSectionHeader(
                        title = "Crafted Features",
                        subtitle = "Built for fluid 60 FPS performance with graceful low-end device fallbacks",
                    )
                    Spacer(Modifier.height(12.dp))
                    AboutInfoRow(
                        label = "Design Language",
                        value = "Liquid Glass • Obsidian & Electric Blue",
                    )
                    VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                    AboutInfoRow(
                        label = "Vansyc Island",
                        value = "Android 10+ MediaSession & Universal Overlay",
                    )
                    VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                    AboutInfoRow(
                        label = "Posterr Studio",
                        value = "On-Device ML Kit Subject Segmentation & 3-Layer PNG Export",
                    )
                    VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                    AboutInfoRow(
                        label = "Package ID",
                        value = BuildConfig.APPLICATION_ID,
                    )
                }
            }

            // 3. Open-Source License & Original Project Attribution (GPL-3.0)
            item(key = "vansyc_gpl_compliance") {
                VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                    VansycSectionHeader(
                        title = "Open-Source License & Attribution",
                        subtitle = "GNU General Public License v3.0 (GPL-3.0)",
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text =
                            "VANSYC is an independent redesign and derivative work built upon the open-source Metrolist Project. " +
                                "In full compliance with the GNU General Public License v3.0 (GPL-3.0), all original copyright notices, " +
                                "upstream contributor attributions, and copyleft obligations are preserved intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VansycColors.SilverMist,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Original Project: Metrolist Project (C) 2026 & Contributors — Licensed under GPL-3.0.",
                        style = MaterialTheme.typography.labelMedium,
                        color = VansycColors.PureWhite,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VansycGlassPillButton(
                            label = "GPL-3.0 License",
                            icon = MetrolistIcons.Outlined.Security,
                            highlighted = true,
                            testTagName = "about_gpl_link",
                            onClick = { runCatching { uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.html") } },
                            modifier = Modifier.weight(1f),
                        )
                        VansycGlassPillButton(
                            label = "Metrolist Source",
                            icon = MetrolistIcons.Outlined.Info,
                            testTagName = "about_upstream_link",
                            onClick = { runCatching { uriHandler.openUri("https://github.com/MetrolistGroup/Metrolist") } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. Third-Party Open-Source Acknowledgements
            item(key = "vansyc_third_party") {
                VansycGlassCard(modifier = Modifier.fillMaxWidth()) {
                    VansycSectionHeader(
                        title = "Third-Party Acknowledgements",
                        subtitle = "Core open-source technologies powering playback, segmentation & UI",
                    )
                    Spacer(Modifier.height(10.dp))
                    val libs =
                        listOf(
                            "AndroidX Media3 & ExoPlayer" to "Apache-2.0 — Playback & MediaSession",
                            "Jetpack Compose & Material 3" to "Apache-2.0 — Modern UI & Motion",
                            "Google ML Kit Subject Segmentation" to "On-device foreground extraction for Posterr",
                            "Koin, Coil 3, Ktor & Room" to "Open-source DI, networking, caching & storage",
                            "libopus (Xiph.Org)" to "BSD-3-Clause — High-efficiency Opus audio decoding",
                        )
                    libs.forEachIndexed { index, (name, desc) ->
                        Column(
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp).padding(vertical = 4.dp),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = VansycColors.PureWhite,
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = VansycColors.SilverMist,
                            )
                        }
                        if (index < libs.lastIndex) {
                            VansycAmbientDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VansycColors.MutedSilver,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = VansycColors.PureWhite,
        )
    }
}
