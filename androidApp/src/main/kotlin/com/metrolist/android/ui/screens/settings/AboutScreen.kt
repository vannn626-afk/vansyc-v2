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
import com.metrolist.android.ui.vansyc.VansycGlassRole
import com.metrolist.android.ui.vansyc.VansycLogoMark
import com.metrolist.android.ui.vansyc.VansycSectionHeader
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycRoleGlass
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
                                text = "ABOUT VANSYC",
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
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
                // 1. VANSYC 3.0 Brand Medallion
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
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(30.dp))
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(accent.copy(alpha = 0.42f), VansycColors.ObsidianBlack),
                                            ),
                                        ).vansycRoleGlass(
                                            role = VansycGlassRole.ELEVATED_DIALOG,
                                            shape = RoundedCornerShape(30.dp),
                                            active = true,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                VansycLogoMark(
                                    modifier = Modifier.size(68.dp),
                                    tint = VansycColors.PureWhite,
                                )
                            }

                            Text(
                                text = "ABOUT VANSYC",
                                style = MaterialTheme.typography.labelMedium,
                                color = softAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.6.sp,
                            )
                            Text(
                                text = "VANSYC",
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
                                text = "A refined dark-first music client designed around translucent Liquid Glass surfaces, creative music posters, lyric story cards, and real listening insights.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VansycColors.SilverMist,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp,
                            )

                            Spacer(Modifier.height(4.dp))

                            Box(
                                modifier =
                                    Modifier
                                        .testTag("about_version_badge")
                                        .clip(CircleShape)
                                        .vansycRoleGlass(role = VansycGlassRole.CRYSTAL_CONTROL, shape = CircleShape)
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
                                    text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • $buildType • Android ${Build.VERSION.RELEASE}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VansycColors.PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // 2. Honest Build & Capabilities Overview
                item(key = "vansyc_build_info") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        VansycSectionHeader(
                            title = "Application Details",
                            subtitle = "Build environment & feature transparency",
                        )
                        Spacer(Modifier.height(12.dp))
                        AboutInfoRow(label = "Developer", value = "Leovan Studio (Mhmmd Sofandi)")
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(label = "Package & SDK", value = "${BuildConfig.APPLICATION_ID} • API ${Build.VERSION.SDK_INT}")
                        VansycAmbientDivider(Modifier.padding(vertical = 8.dp))
                        AboutInfoRow(
                            label = "Creative & Playback Suite",
                            value = "Liquid Glass UI, Posterr 3-Layer Editor, Lyric Maker, Listening Streak, Weekly Recap, and Android-compatible Vansyc Island (permission-gated overlay with MediaStyle notification fallback).",
                        )
                    }
                }

                // 3. Privacy & On-Device Processing
                item(key = "vansyc_privacy") {
                    VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                        VansycSectionHeader(
                            title = "Privacy",
                            subtitle = "Local-first analytics & photo processing",
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text =
                                "Weekly Recap, Listening Streaks, Music Journal notes, Posterr edits, and Lyric Maker exports " +
                                    "are processed locally on your device. Photo selection uses the zero-permission Android Photo Picker.",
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
                            title = "Open-Source License & Credits",
                            subtitle = "GNU General Public License v3.0 (GPL-3.0)",
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text =
                                "VANSYC is a derivative work based on the open-source Metrolist Project. " +
                                    "In accordance with the GNU General Public License v3.0 (GPL-3.0), all original copyright notices, " +
                                    "upstream contributor attributions, and copyleft obligations remain preserved.",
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
                                label = "Original Project",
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
                            subtitle = "Open-source libraries used in this application",
                        )
                        Spacer(Modifier.height(10.dp))
                        val libs =
                            listOf(
                                "AndroidX Media3 & ExoPlayer" to "Apache-2.0 — Audio playback & MediaSession",
                                "Jetpack Compose & Material 3" to "Apache-2.0 — UI toolkit & animations",
                                "Google ML Kit Subject Segmentation" to "Foreground mask extraction for Posterr",
                                "Koin, Coil 3, Ktor & Room" to "Dependency injection, networking, imaging & local storage",
                                "libopus (Xiph.Org)" to "BSD-3-Clause — Opus audio decoding",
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
