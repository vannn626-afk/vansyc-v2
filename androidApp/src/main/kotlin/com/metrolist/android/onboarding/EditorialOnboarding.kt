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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.metrolist.android.ui.component.Material3SettingsGroup
import com.metrolist.android.ui.component.Material3SettingsItem
import com.metrolist.android.ui.vansyc.VansycAmbientBackdrop
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycGlassRole
import com.metrolist.android.ui.vansyc.VansycLogoMark
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycRoleGlass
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
    val studio = rememberVansycStudioConfig()
    val accent = studio.accentPreset.primaryColor
    val softAccent = studio.accentPreset.softColor
    val preferredActionFocusRequester = remember { FocusRequester() }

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
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top progress & back bar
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
                                .size(44.dp)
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
                        VansycLogoMark(modifier = Modifier.size(26.dp), tint = softAccent)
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
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(VansycColors.PureWhite.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(progressFraction)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(accent, softAccent))),
                    )
                }

                Text(
                    text = "${content.step}/${content.stepCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VansycColors.SilverMist,
                    fontWeight = FontWeight.SemiBold,
                )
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
                        // Bespoke VANSYC 3.0 Floating Glass Medallion
                        Box(
                            modifier =
                                Modifier
                                    .size(124.dp)
                                    .clip(RoundedCornerShape(34.dp))
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(accent.copy(alpha = 0.42f), VansycColors.ObsidianBlack),
                                        ),
                                    ).vansycRoleGlass(
                                        role = VansycGlassRole.ELEVATED_DIALOG,
                                        shape = RoundedCornerShape(34.dp),
                                        active = true,
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            VansycLogoMark(
                                modifier = Modifier.size(84.dp),
                                tint = VansycColors.PureWhite,
                            )
                        }
                        Spacer(Modifier.height(28.dp))
                        Text(
                            text = "LEOVAN STUDIO",
                            style = MaterialTheme.typography.labelMedium,
                            color = softAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "WELCOME TO VANSYC",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp,
                            color = VansycColors.PureWhite,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = pageData.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VansycColors.SilverMist,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        Spacer(Modifier.height(24.dp))
                        // Highlight capability pills (honest, real features)
                        VansycGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            level = VansycGlassLevel.FROSTED,
                            contentPadding = 16.dp,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OnboardingFeatureRow("Liquid Glass Interface", "Obsidian depth, floating glass dock & artwork-driven player")
                                OnboardingFeatureRow("Posterr & Lyric Maker", "3-layer music posters & shareable 9:16 lyric story cards")
                                OnboardingFeatureRow("Recap, Streak & Island", "Real listening analytics, evolving streak flame & compact controls")
                            }
                        }
                    } else {
                        Box(
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .vansycRoleGlass(
                                        role = VansycGlassRole.ELEVATED_DIALOG,
                                        shape = RoundedCornerShape(18.dp),
                                        active = true,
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
                            lineHeight = 21.sp,
                        )

                        pageData.error?.let { errText ->
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
                                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                            ) {
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VansycColors.PureWhite,
                                )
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

                        EditorialFeature(pageData.page, accounts, onLogin, onRestore)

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

            // Bottom Liquid Glass CTA dock
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    enabled = !content.isWorking,
                    onClick = content.onPrimary,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VansycColors.PureWhite),
                    shape = RoundedCornerShape(20.dp),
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
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                val secondaryLabel = content.secondaryLabel
                val onSecondary = content.onSecondary
                if (secondaryLabel != null && onSecondary != null) {
                    OutlinedButton(
                        enabled = !content.isWorking,
                        onClick = onSecondary,
                        shape = RoundedCornerShape(20.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("onboarding_secondary_button"),
                    ) {
                        Text(
                            text = secondaryLabel,
                            color = VansycColors.SilverMist,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        )
    }
}

@Composable
private fun EditorialFeature(
    page: OnboardingPage,
    accounts: List<OnboardingAccount>,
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
            FinishActions(onLogin, onRestore)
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
    onLogin: () -> Unit,
    onRestore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalButton(
            onClick = onLogin,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(MetrolistIcons.AutoMirrored.Filled.Login, contentDescription = null)
            Text(stringResource(Res.string.action_login), modifier = Modifier.padding(start = 10.dp))
        }
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(MetrolistIcons.Outlined.SettingsBackupRestore, contentDescription = null)
            Text(stringResource(Res.string.onboarding_restore_backup), modifier = Modifier.padding(start = 10.dp))
        }
        Text(
            text = stringResource(Res.string.onboarding_settings_hint),
            style = MaterialTheme.typography.bodySmall,
            color = VansycColors.SilverMist,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun MigratedAccountsCard(
    accounts: List<OnboardingAccount>,
    migrated: Boolean,
) {
    Box(Modifier.fillMaxWidth().padding(top = 24.dp)) {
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
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(50.dp).align(Alignment.Center),
        ) {
            if (resolvedImage.isNullOrBlank()) {
                Icon(account.fallbackIcon, contentDescription = null, modifier = Modifier.padding(13.dp))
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
            color = if (migrated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (migrated) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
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
