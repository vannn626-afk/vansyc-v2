/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.spotifyimport

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.vansyc.VansycAmbientDivider
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.shared.ui.icons.MetrolistIcons

/**
 * Spotify Import 2.0 — Liquid Glass guided transfer landing sheet.
 * Clearly explains what can and cannot transfer, presents the 6-step pipeline,
 * and launches the real [AndroidSpotifyImportManager] / [SpotifyLoginScreen] flow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VansycSpotifyImportGuideSheet(
    isAuthenticated: Boolean,
    linkInputState: TextFieldState,
    onConnectAccount: () -> Unit,
    onImportPublicLink: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val steps =
        remember {
            listOf(
                "1. Connect" to "Sign in via Spotify's official web login or paste a public playlist link.",
                "2. Select" to "Pick one or multiple playlists from your Spotify library.",
                "3. Preview" to "Inspect playlist covers and track lists before transferring.",
                "4. Match" to "VANSYC matches tracks automatically against the streaming catalog.",
                "5. Track Progress" to "Monitor live matching progress with foreground reliability.",
                "6. Review" to "Inspect matched tracks and handle any unavailable items cleanly.",
            )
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
                    text = "SPOTIFY IMPORT 2.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = softAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = "Bring Your Playlists to VANSYC",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
            }

            // Primary Account Transfer Card
            VansycGlassCard(
                modifier = Modifier.fillMaxWidth(),
                level = VansycGlassLevel.HIGHLIGHTED,
                contentPadding = 16.dp,
            ) {
                Text(
                    text = if (isAuthenticated) "Spotify Session Connected" else "Connect Your Spotify Account",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Uses Spotify's web session directly inside a private view. VANSYC never collects, logs, or stores your Spotify password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onConnectAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("spotify_import2_connect_button"),
                ) {
                    Text(
                        text = if (isAuthenticated) "Load My Spotify Playlists" else "Connect Spotify & Select Playlists",
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Direct Public Link Import
            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                Text(
                    text = "Or Paste a Public Spotify Playlist Link",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VansycColors.PureWhite,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    state = linkInputState,
                    placeholder = { Text("https://open.spotify.com/playlist/...", color = VansycColors.MutedSilver) },
                    modifier = Modifier.fillMaxWidth().testTag("spotify_import2_link_input"),
                )
                Spacer(Modifier.height(10.dp))
                val urlText = linkInputState.text.toString().trim()
                OutlinedButton(
                    enabled = urlText.isNotEmpty(),
                    onClick = {
                        onDismiss()
                        onImportPublicLink(urlText)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("spotify_import2_link_submit"),
                ) {
                    Text("Import From Public Link", color = softAccent, fontWeight = FontWeight.SemiBold)
                }
            }

            // Honest Transfer Capabilities Card
            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.DEEP) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(MetrolistIcons.Filled.Check, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                    Text("What Transfers", style = MaterialTheme.typography.labelLarge, color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Playlist names, track titles, artists, and batch selections matched against available streaming catalog tracks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
                VansycAmbientDivider(Modifier.padding(vertical = 10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(MetrolistIcons.Outlined.Info, contentDescription = null, tint = softAccent, modifier = Modifier.size(18.dp))
                    Text("What Cannot Transfer", style = MaterialTheme.typography.labelLarge, color = VansycColors.PureWhite, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "DRM-encrypted Spotify offline audio files, Spotify Premium subscriptions, or regional exclusives unavailable in the catalog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VansycColors.SilverMist,
                )
            }

            // 6-Step Guided Workflow Overview
            VansycGlassCard(modifier = Modifier.fillMaxWidth(), level = VansycGlassLevel.FROSTED) {
                Text(
                    text = "How the 6-Step Import Works",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VansycColors.PureWhite,
                )
                Spacer(Modifier.height(10.dp))
                steps.forEachIndexed { idx, (stepTitle, desc) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (idx + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = softAccent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stepTitle, style = MaterialTheme.typography.labelMedium, color = VansycColors.PureWhite, fontWeight = FontWeight.SemiBold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = VansycColors.SilverMist)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
