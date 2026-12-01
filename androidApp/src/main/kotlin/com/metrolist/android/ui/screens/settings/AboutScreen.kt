/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.ui.screens.settings

import android.os.Build
import android.widget.Toast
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.BuildConfig
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.ui.vansyc.VansycAmbientBackdrop
import com.metrolist.android.ui.vansyc.VansycAmbientDivider
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycGlassPillButton
import com.metrolist.android.ui.vansyc.VansycLogoMark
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

    VansycAmbientBackdrop(modifier = Modifier.fillMaxSize(), accent = accent) {
        Scaffold(
            containerColor = Color.Transparent,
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
                // 1. VANSYC 2.0 Floating Medallion Hero Card
                item(key = "vansyc_hero") {
                    VansycGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        level = VansycGlassLevel.HIGHLIGHTED,
                        contentPadding = 26.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(accent.copy(alpha = 0.45f), VansycColors.ObsidianBlack),
                                            ),
                                        ).vansycSurfaceGlass(
                                            shape = RoundedCornerShape(28.dp),
                                            level = VansycGlassLevel.FLOATING,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                VansycLogoMark(
                                    modifier = Modifier.size(66.dp),
                                    tint = VansycColors.PureWhite,
                                )
                            }

                            Text(
                                text = "VANSYC 2.0",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp,
                                color = VansycColors.PureWhite,
                            )
                            Text(
                                text = "Leovan Studio  •  Mhmmd Sofandi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = softAccent,
                            )
                            Text(
                                text = "A Liquid Glass 2.0 music experience crafted for Android 10+ featuring 7-theme Vansyc Island, on-device 3-layer Posterr Studio, Weekly Recap, Listening Streaks, and App Icon Studio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VansycColors.SilverMist,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp,
                            )

                            Spacer(Modifier.height(4.dp))

                            // Version & Build Badge (tap 7 times to unlock developer tools)
                            Box(
                                modifier =
                                    Modifier
                                        .testTag("about_version_badge")
                                        .clip(CircleShape)
                                        .vansycSurfaceGlass(shape = CircleShape, level = VansycGlassLevel.FLOATING)
                                        .clickable {
                                            versionTapCount++
                                            if (versionTapCount >= 7) {
                                                versionTapCount = 0
                                                Settings.shared.setDevtoolsEnabled(true)
                                                Toast.makeText(context, "Developer Tools Unlocked", Toast.LENGTH_SHORT).show()
                                                onDevtoolsUnlocked()
                                            }
                                        }.padding(horizontal = 18.dp, vertical = 9.dp),
                            ) {
                                val buildType = if (BuildConfig.DEBUG) "Debug" else "Release"
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • $buildType • Android ${Build.VERSION.RELEASE}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VansycColors.PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // 2. VANSYC 2.0 Architecture & Capabilities
                item(key = "vansyc_highlights") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FLOATING) {
                        VansycSectionHeader(
                            title = "VANSYC 2.0 Architecture",
                            subtitle = "Engineered for 60 FPS optical fluidity with automatic low-RAM fallbacks",
                        )
                        Spacer(Modifier.height(12.dp))
                        AboutInfoRow(
                            label = "Design System",
                            value = "Liquid Glass 2.0 • 5 Optical Material Levels & Light/Dark Frost",
                        )
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(
                            label = "Vansyc Island 2.0",
                            value = "7 Distinct Themes • Android 10+ Universal Overlay & MediaSession",
                        )
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(
                            label = "Posterr 2.0 Studio",
                            value = "On-Device ML Kit Segmentation • 3-Layer Depth & Guided 7-Step Tutorial",
                        )
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(
                            label = "Recap, Streak & Icons",
                            value = "Real PlayHistory Analytics • 9:16 PNG Cards • 7 Adaptive Launcher Icons",
                        )
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(
                            label = "Application ID & SDK",
                            value = "${BuildConfig.APPLICATION_ID} • API ${Build.VERSION.SDK_INT}",
                        )
                    }
                }

                // 3. Privacy & On-Device Processing Statement
                item(key = "vansyc_privacy") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        VansycSectionHeader(
                            title = "Privacy & On-Device Processing",
                            subtitle = "Your listening habits, photos, and notes stay under your control",
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text =
                                "Posterr subject segmentation, Weekly Recap analytics, Listening Streaks, and Music Journal entries " +
                                    "are computed locally on your device. Photo selection uses the zero-permission Android Photo Picker, " +
                                    "and Spotify Import uses Spotify's own web login session without storing passwords.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VansycColors.SilverMist,
                            lineHeight = 19.sp,
                        )
                    }
                }

                // 4. Open-Source License & Original Project Attribution (GPL-3.0)
                item(key = "vansyc_gpl_compliance") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.DEEP) {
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

                // 5. Third-Party Open-Source Acknowledgements
                item(key = "vansyc_third_party") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        VansycSectionHeader(
                            title = "Third-Party Acknowledgements",
                            subtitle = "Core open-source technologies powering playback, segmentation & UI",
                        )
                        Spacer(Modifier.height(10.dp))
                        val libs =
                            listOf(
                                "AndroidX Media3 & ExoPlayer" to "Apache-2.0 — Playback & MediaSession",
                                "Jetpack Compose & Material 3" to "Apache-2.0 — Modern UI & Fluid Motion",
                                "Google ML Kit Subject Segmentation" to "On-device foreground extraction for Posterr 2.0",
                                "Koin, Coil 3, Ktor & Room" to "Open-source DI, networking, image caching & local storage",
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
