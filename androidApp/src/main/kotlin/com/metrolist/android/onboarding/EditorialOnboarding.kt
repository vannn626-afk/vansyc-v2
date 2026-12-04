/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil3.compose.SubcomposeAsyncImage
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.ui.component.Material3SettingsGroup
import com.metrolist.android.ui.component.Material3SettingsItem
import com.metrolist.android.ui.theme.SystemBarAppearance
import com.metrolist.android.ui.vansyc.VansycAmbientBackdrop
import com.metrolist.android.ui.vansyc.VansycAmbientDivider
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycGlassRole
import com.metrolist.android.ui.vansyc.VansycLogoMark
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycRoleGlass
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.shared.api.lastfm.LastFM
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_login
import com.metrolist.shared.generated.resources.migrated
import com.metrolist.shared.generated.resources.onboarding_account_picture
import com.metrolist.shared.generated.resources.onboarding_no_saved_accounts
import com.metrolist.shared.generated.resources.onboarding_restore_backup
import com.metrolist.shared.generated.resources.onboarding_settings_hint
import com.metrolist.shared.generated.resources.ready_to_migrate
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.onboarding.OnboardingPage
import com.metrolist.shared.ui.onboarding.OnboardingPageContent
import org.jetbrains.compose.resources.stringResource
import com.metrolist.shared.BuildConfig as SharedBuildConfig

@Composable
internal fun OnboardingContent(
    content: OnboardingPageContent,
    preferences: @Composable (OnboardingPage) -> Unit,
    accounts: List<OnboardingAccount>,
    onLogin: () -> Unit,
    onRestore: () -> Unit,
    previousContent: OnboardingPageContent? = null,
) {
    val isTv = LocalIsTv.current
    val context = LocalContext.current
    val view = LocalView.current
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val preferredActionFocusRequester = remember { FocusRequester() }

    // Enforce light (white) status & navigation bar icons over the dark Obsidian onboarding canvas
    DisposableEffect(Unit) {
        val previous = SystemBarAppearance.playerLightStatusBars
        SystemBarAppearance.playerLightStatusBars = false
        onDispose {
            SystemBarAppearance.playerLightStatusBars = previous
        }
    }
    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    LaunchedEffect(isTv, content.page, content.isWorking) {
        if (isTv && !content.isWorking) {
            withFrameNanos { }
            preferredActionFocusRequester.requestFocus()
        }
    }

    val progressFraction by animateFloatAsState(
        targetValue = (content.step.toFloat() / content.stepCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "onboarding_progress",
    )

    VansycAmbientBackdrop(
        modifier = Modifier.fillMaxSize(),
        accent = accent,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Brand / Back + Optical Progress Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (content.onBack != null && !content.isWorking) {
                    IconButton(
                        onClick = { content.onBack?.invoke() },
                        modifier =
                            Modifier
                                .size(48.dp)
                                .testTag("onboarding_back_button")
                                .vansycRoleGlass(
                                    role = VansycGlassRole.CRYSTAL_CONTROL,
                                    shape = CircleShape,
                                ),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = content.backLabel,
                            tint = VansycColors.PureWhite,
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VansycLogoMark(modifier = Modifier.size(24.dp), tint = softAccent)
                        Text(
                            text = "VANSYC",
                            style = MaterialTheme.typography.labelLarge,
                            color = VansycColors.PureWhite,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp,
                        )
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(VansycColors.PureWhite.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(progressFraction)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(accent, softAccent))),
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .vansycSurfaceGlass(
                                shape = CircleShape,
                                level = VansycGlassLevel.CLEAR,
                                borderWidth = 0.8.dp,
                            ).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${content.step}/${content.stepCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VansycColors.SilverMist,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Main scrollable Liquid Glass body
            AnimatedContent(
                targetState = content,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "vansyc_onboarding_page",
            ) { pageData ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 20.dp),
                    horizontalAlignment =
                        if (pageData.page == OnboardingPage.WELCOME) Alignment.CenterHorizontally else Alignment.Start,
                    verticalArrangement =
                        if (pageData.page == OnboardingPage.WELCOME) Arrangement.Center else Arrangement.Top,
                ) {
                    if (pageData.page == OnboardingPage.WELCOME) {
                        // Bespoke VANSYC 3.1 Dark Crystal Glass Logo Medallion
                        Box(
                            modifier = Modifier.size(136.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Subtle ambient Electric Blue aura behind crystal glass medallion
                            Box(
                                modifier =
                                    Modifier
                                        .size(132.dp)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent),
                                            ),
                                            shape = CircleShape,
                                        ),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .size(112.dp)
                                        .vansycSurfaceGlass(
                                            shape = RoundedCornerShape(32.dp),
                                            level = VansycGlassLevel.HIGHLIGHTED,
                                            borderWidth = 1.25.dp,
                                            ambientTint = accent,
                                            lightMode = false,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                VansycLogoMark(
                                    modifier = Modifier.size(68.dp),
                                    tint = VansycColors.PureWhite,
                                )
                            }
                        }

                        Spacer(Modifier.height(26.dp))
                        Text(
                            text = "LEOVAN STUDIO",
                            style = MaterialTheme.typography.labelMedium,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.2.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "WELCOME TO VANSYC",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp,
                            color = VansycColors.PureWhite,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = pageData.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VansycColors.SilverMist,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        Spacer(Modifier.height(26.dp))

                        // Dark Optical Liquid Glass Capability Panel (always crisp contrast)
                        VansycGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            level = VansycGlassLevel.FROSTED,
                            contentPadding = 16.dp,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OnboardingFeatureRow(
                                    icon = MetrolistIcons.Outlined.MusicNote,
                                    title = "Liquid Glass Interface",
                                    subtitle = "Obsidian depth, floating glass dock & artwork-driven player",
                                    accent = accent,
                                    softAccent = softAccent,
                                )
                                VansycAmbientDivider()
                                OnboardingFeatureRow(
                                    icon = MetrolistIcons.Outlined.Image,
                                    title = "Posterr & Lyric Maker",
                                    subtitle = "3-layer depth music posters & shareable 9:16 lyric cards",
                                    accent = accent,
                                    softAccent = softAccent,
                                )
                                VansycAmbientDivider()
                                OnboardingFeatureRow(
                                    icon = MetrolistIcons.Outlined.SsidChart,
                                    title = "Recap, Streak & Island",
                                    subtitle = "Real listening analytics, evolving streak & compact controls",
                                    accent = accent,
                                    softAccent = softAccent,
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .vansycSurfaceGlass(
                                        shape = RoundedCornerShape(18.dp),
                                        level = VansycGlassLevel.HIGHLIGHTED,
                                        borderWidth = 1.1.dp,
                                        ambientTint = accent,
                                        lightMode = false,
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = pageData.icon,
                                contentDescription = null,
                                tint = softAccent,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = pageData.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = VansycColors.PureWhite,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pageData.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VansycColors.SilverMist,
                            lineHeight = 22.sp,
                        )

                        pageData.error?.let { errText ->
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF3A161A).copy(alpha = 0.72f))
                                        .border(1.dp, Color(0xFFFF6B7A).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                            ) {
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VansycColors.PureWhite,
                                )
                            }
                        }

                        if (pageData.page == OnboardingPage.CRASH_REPORTS) {
                            Spacer(Modifier.height(20.dp))
                            VansycGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = VansycGlassLevel.FROSTED,
                                contentPadding = 16.dp,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OnboardingFeatureRow(
                                        icon = MetrolistIcons.Outlined.Security,
                                        title = "Privacy-First Diagnostics",
                                        subtitle = "Only technical crash traces are shared to help fix playback stability.",
                                        accent = accent,
                                        softAccent = softAccent,
                                    )
                                    VansycAmbientDivider()
                                    OnboardingFeatureRow(
                                        icon = MetrolistIcons.Outlined.Tune,
                                        title = "Always Under Your Control",
                                        subtitle = "Change this preference anytime in VANSYC Settings.",
                                        accent = accent,
                                        softAccent = softAccent,
                                    )
                                }
                            }
                        }

                        if (pageData.page == OnboardingPage.NOTIFICATIONS) {
                            Spacer(Modifier.height(20.dp))
                            VansycGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = VansycGlassLevel.FROSTED,
                                contentPadding = 16.dp,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OnboardingFeatureRow(
                                        icon = MetrolistIcons.Outlined.MusicNote,
                                        title = "Media Playback Controls",
                                        subtitle = "Keep smooth lock-screen controls and download progress visible.",
                                        accent = accent,
                                        softAccent = softAccent,
                                    )
                                    VansycAmbientDivider()
                                    OnboardingFeatureRow(
                                        icon = MetrolistIcons.Outlined.NotificationsNone,
                                        title = "Quiet & Respectful",
                                        subtitle = "No promotional spam — only essential playback and update alerts.",
                                        accent = accent,
                                        softAccent = softAccent,
                                    )
                                }
                            }
                        }

                        if (pageData.page == OnboardingPage.LANGUAGE_LYRICS || pageData.page == OnboardingPage.PLAYBACK) {
                            Spacer(Modifier.height(18.dp))
                            VansycGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = VansycGlassLevel.FROSTED,
                                contentPadding = 12.dp,
                            ) {
                                preferences(pageData.page)
                            }
                        }

                        EditorialFeature(pageData.page, accounts, accent, softAccent, onLogin, onRestore)

                        if (pageData.isWorking) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ContainedLoadingIndicator(Modifier.size(48.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Liquid Glass CTA Dock
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    enabled = !content.isWorking,
                    onClick = content.onPrimary,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = VansycColors.PureWhite,
                            disabledContainerColor = accent.copy(alpha = 0.42f),
                            disabledContentColor = VansycColors.PureWhite.copy(alpha = 0.7f),
                        ),
                    shape = RoundedCornerShape(18.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .testTag("onboarding_primary_button")
                            .then(if (isTv) Modifier.focusRequester(preferredActionFocusRequester) else Modifier),
                ) {
                    Text(
                        text = content.primaryLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                val secondaryLabel = content.secondaryLabel
                val onSecondary = content.onSecondary
                if (secondaryLabel != null && onSecondary != null) {
                    OutlinedButton(
                        enabled = !content.isWorking,
                        onClick = onSecondary,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, VansycColors.PureWhite.copy(alpha = 0.16f)),
                        colors =
                            ButtonDefaults.outlinedButtonColors(
                                containerColor = VansycColors.ElevatedGraphite.copy(alpha = 0.46f),
                                contentColor = VansycColors.SoftWhite,
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("onboarding_secondary_button"),
                    ) {
                        Text(
                            text = secondaryLabel,
                            color = VansycColors.SoftWhite,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    softAccent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.9.dp, softAccent.copy(alpha = 0.34f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = softAccent,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = VansycColors.PureWhite,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VansycColors.SilverMist,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun EditorialFeature(
    page: OnboardingPage,
    accounts: List<OnboardingAccount>,
    accent: Color,
    softAccent: Color,
    onLogin: () -> Unit,
    onRestore: () -> Unit,
) {
    when (page) {
        OnboardingPage.MIGRATION,
        OnboardingPage.MIGRATION_COMPLETE,
        -> {
            MigratedAccountsCard(accounts, migrated = page == OnboardingPage.MIGRATION_COMPLETE)
        }

        OnboardingPage.FINISH -> {
            FinishActions(accent, softAccent, onLogin, onRestore)
        }

        OnboardingPage.LANGUAGE_LYRICS,
        OnboardingPage.PLAYBACK,
        OnboardingPage.WELCOME,
        OnboardingPage.CRASH_REPORTS,
        OnboardingPage.NOTIFICATIONS,
        -> {
        }
    }
}

@Composable
private fun FinishActions(
    accent: Color,
    softAccent: Color,
    onLogin: () -> Unit,
    onRestore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.FROSTED,
            contentPadding = 16.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onLogin,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, softAccent.copy(alpha = 0.55f)),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = accent.copy(alpha = 0.18f),
                            contentColor = VansycColors.PureWhite,
                        ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_login_button"),
                ) {
                    Icon(MetrolistIcons.AutoMirrored.Filled.Login, contentDescription = null, tint = softAccent)
                    Text(
                        text = stringResource(Res.string.action_login),
                        color = VansycColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                OutlinedButton(
                    onClick = onRestore,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VansycColors.PureWhite.copy(alpha = 0.16f)),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = VansycColors.ElevatedGraphite.copy(alpha = 0.52f),
                            contentColor = VansycColors.SoftWhite,
                        ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_restore_button"),
                ) {
                    Icon(MetrolistIcons.Outlined.SettingsBackupRestore, contentDescription = null, tint = VansycColors.SilverMist)
                    Text(
                        text = stringResource(Res.string.onboarding_restore_backup),
                        color = VansycColors.SoftWhite,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        }
        Text(
            text = stringResource(Res.string.onboarding_settings_hint),
            style = MaterialTheme.typography.bodySmall,
            color = VansycColors.MutedSilver,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        )
    }
}

@Composable
private fun MigratedAccountsCard(
    accounts: List<OnboardingAccount>,
    migrated: Boolean,
) {
    Box(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        VansycGlassCard(
            modifier = Modifier.fillMaxWidth(),
            level = VansycGlassLevel.FROSTED,
            contentPadding = 12.dp,
        ) {
            Material3SettingsGroup(
                items =
                    if (accounts.isEmpty()) {
                        listOf(
                            Material3SettingsItem(
                                icon = MetrolistIcons.Filled.Info,
                                title = { Text(stringResource(Res.string.onboarding_no_saved_accounts)) },
                            ),
                        )
                    } else {
                        accounts.map { account ->
                            Material3SettingsItem(
                                leadingContent = { OnboardingAccountAvatar(account, migrated) },
                                title = { Text(account.displayName, maxLines = 1) },
                                description = { Text(account.service) },
                            )
                        }
                    },
                horizontalPadding = 0.dp,
            )
        }
    }
}

@Composable
private fun OnboardingAccountAvatar(
    account: OnboardingAccount,
    migrated: Boolean,
) {
    val resolvedImage by
        produceState(account.imageUrl, account.service, account.displayName) {
            if (value.isNullOrBlank() && account.fetchGoogleImage && Settings.shared.innerTubeCookie.isNotBlank()) {
                GlobalYouTube.updateCookie(Settings.shared.innerTubeCookie)
                value = GlobalYouTubeRepository.instance.getAccountInfo()?.thumbnailUrl
                if (!value.isNullOrBlank()) Settings.shared.accountThumbnail = value.orEmpty()
            }
            if (value.isNullOrBlank() && account.fetchLastFmImage && SharedBuildConfig.LASTFM_API_KEY.isNotBlank()) {
                value =
                    LastFM
                        .getUserInfo(GlobalYouTube.client, account.displayName, SharedBuildConfig.LASTFM_API_KEY)
                        .getOrNull()
                        ?.image
                        ?.lastOrNull { it.url.isNotBlank() }
                        ?.url
            }
        }
    Box(Modifier.size(54.dp)) {
        Surface(
            shape = CircleShape,
            color = VansycColors.ElevatedGraphite,
            modifier = Modifier.size(50.dp).align(Alignment.Center),
        ) {
            if (resolvedImage.isNullOrBlank()) {
                Icon(
                    account.fallbackIcon,
                    contentDescription = null,
                    tint = VansycColors.SilverMist,
                    modifier = Modifier.padding(13.dp),
                )
            } else {
                SubcomposeAsyncImage(
                    model = resolvedImage,
                    contentDescription = stringResource(Res.string.onboarding_account_picture, account.service),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { Icon(account.fallbackIcon, contentDescription = null, modifier = Modifier.padding(13.dp)) },
                    error = { Icon(account.fallbackIcon, contentDescription = null, modifier = Modifier.padding(13.dp)) },
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = if (migrated) VansycColors.ElectricBlue else VansycColors.ElevatedGraphite,
            contentColor = VansycColors.PureWhite,
            modifier = Modifier.size(21.dp).align(Alignment.BottomEnd),
        ) {
            Icon(
                imageVector = if (migrated) MetrolistIcons.Filled.Check else MetrolistIcons.Outlined.Cached,
                contentDescription = stringResource(if (migrated) Res.string.migrated else Res.string.ready_to_migrate),
                modifier = Modifier.padding(3.dp),
            )
        }
    }
}
