/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.LocalStartupPresentation
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.ui.capsule.VansycIslandSetupSheet
import com.metrolist.android.ui.component.AdaptiveModalBottomSheet
import com.metrolist.android.ui.component.tabContentTopPadding
import com.metrolist.android.ui.components.ErrorBox
import com.metrolist.android.ui.components.handleItemClick
import com.metrolist.android.data.PlayHistoryRepository
import com.metrolist.android.ui.utils.playSong
import com.metrolist.android.ui.vansyc.VansycAppIconStudioSheet
import com.metrolist.android.ui.vansyc.VansycAudioVisualizer
import com.metrolist.android.ui.vansyc.VansycColors
import com.metrolist.android.ui.vansyc.VansycGlassCard
import com.metrolist.android.ui.vansyc.VansycGlassLevel
import com.metrolist.android.ui.vansyc.VansycGlassPillButton
import com.metrolist.android.ui.vansyc.VansycLogoMark
import com.metrolist.android.ui.vansyc.VansycLyricMakerDialog
import com.metrolist.android.ui.vansyc.VansycMusicJournalSheet
import com.metrolist.android.ui.vansyc.VansycStreakEngine
import com.metrolist.android.ui.vansyc.VansycStreakFlame
import com.metrolist.android.ui.vansyc.VansycStreakSheet
import com.metrolist.android.ui.vansyc.VansycStudioSheet
import com.metrolist.android.ui.vansyc.VansycVisualizerSheet
import com.metrolist.android.ui.vansyc.VansycWeeklyRecapDialog
import com.metrolist.android.ui.vansyc.rememberVansycStudioConfig
import com.metrolist.android.ui.vansyc.vansycSurfaceGlass
import com.metrolist.android.viewmodels.HomeViewModel
import com.metrolist.shared.auth.AuthManager
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.error_occurred
import com.metrolist.shared.generated.resources.home_load_failed
import com.metrolist.shared.generated.resources.home_offline_empty
import com.metrolist.shared.generated.resources.no_playable_items
import com.metrolist.shared.generated.resources.pin_to_speed_dial
import com.metrolist.shared.generated.resources.player_not_ready
import com.metrolist.shared.generated.resources.posterr_create
import com.metrolist.shared.generated.resources.recognize_music
import com.metrolist.shared.generated.resources.refresh
import com.metrolist.shared.generated.resources.refreshing
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.try_again
import com.metrolist.shared.generated.resources.unpin_from_speed_dial
import com.metrolist.shared.generated.resources.vansyc_capsule_title
import com.metrolist.shared.model.BrowseItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.settings.LibraryFilterType
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.ChipShelf
import com.metrolist.shared.ui.components.HomeLoadingPlaceholder
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.RefreshIndicator
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.LocalRootContentActive
import com.metrolist.shared.ui.screens.HomeContent
import com.metrolist.shared.ui.screens.HomeShelf
import com.metrolist.shared.ui.screens.homeContentText
import com.metrolist.shared.ui.tv.RequestTvFocus
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.wrapped.WrappedHomeCard
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.util.Calendar

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HomeScreen(
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToPlaylist: (String, String?) -> Unit = { _, _ -> },
    onNavigateToPodcast: (String) -> Unit = {},
    onNavigateToRecognition: () -> Unit = {},
    onNavigateToPosterr: () -> Unit = {},
    onNavigateToWrapped: () -> Unit = {},
    onNavigateToBrowse: (String, String?, String) -> Unit = { _, _, _ -> },
    onNavigateToVideoBrowse: (String, String?, String) -> Unit = onNavigateToBrowse,
    onNavigateToHomeSection: (HomeShelf) -> Unit = {},
    onNavigateToLibrary: (LibraryFilterType?) -> Unit = {},
    floatingActionsBottomInset: State<Dp>,
    scrollToTopEvents: Flow<Long> = emptyFlow(),
    viewModel: HomeViewModel = koinViewModel<HomeViewModel>(),
) {
    val playerNotReadyText = stringResource(Res.string.player_not_ready)
    val noPlayableItemsText = stringResource(Res.string.no_playable_items)
    val shuffleText = stringResource(Res.string.shuffle)

    val rootActive = LocalRootContentActive.current
    val context = LocalContext.current
    val uiState by viewModel.shared.uiState.collectAsStateWithLifecycle()
    val startupPresentation = LocalStartupPresentation.current
    SideEffect { startupPresentation?.homeCacheReady = !uiState.isRestoringCache }
    val playerConnection = LocalPlayerConnection.current
    val currentSong = playerConnection?.currentSong?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying = playerConnection?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val database: MusicDatabase = koinInject()
    val scope = rememberCoroutineScope()
    val networkState by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    val cachedSongIds by remember(database) {
        database
            .dao()
            .cachedAudioIds()
            .map { it.toSet() }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = emptySet())
    val isOffline = !networkState.connected
    val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
        !isOffline || item.isAvailableOffline(cachedSongIds)
    }

    val listState = rememberLazyListState()

    var lastScrollToTopEvent by rememberSaveable { mutableLongStateOf(-1L) }
    LaunchedEffect(scrollToTopEvents) {
        scrollToTopEvents.collect { event ->
            if (event != lastScrollToTopEvent) {
                lastScrollToTopEvent = event
                listState.scrollToItem(0)
            }
        }
    }

    var selectedMenuItem by remember { mutableStateOf<YTItem?>(null) }
    var showSpeedDialSurpriseMenu by remember { mutableStateOf(false) }
    var showIslandSetupSheet by remember { mutableStateOf(false) }
    var showVansycStudioSheet by remember { mutableStateOf(false) }
    var showVisualizerSheet by remember { mutableStateOf(false) }
    var showWeeklyRecapDialog by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    var showAppIconStudioSheet by remember { mutableStateOf(false) }
    var showJournalSheet by remember { mutableStateOf(false) }
    var showLyricMakerDialog by remember { mutableStateOf(false) }
    var currentStreakDays by remember { mutableStateOf(0) }
    val historyRepository = remember(database) { PlayHistoryRepository(database, database.dao()) }
    LaunchedEffect(historyRepository, currentSong.value?.id) {
        currentStreakDays = runCatching { VansycStreakEngine.compute(context, historyRepository).currentStreakDays }.getOrDefault(0)
    }
    val studioConfig = rememberVansycStudioConfig()
    val authManager = remember { AuthManager() }
    var isRefreshing by remember { mutableStateOf(false) }
    val showTopRefreshIndicator = isRefreshing || uiState.isRefreshing
    val isTv = LocalIsTv.current
    var showFloatingActions by remember { mutableStateOf(true) }
    val fabNestedScrollConnection =
        remember {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput) {
                        when {
                            available.y < -1f -> showFloatingActions = false
                            available.y > 1f -> showFloatingActions = true
                        }
                    }
                    return Offset.Zero
                }
            }
        }

    val selectedChip = uiState.selectedChip

    val miniPlayerInset = LocalMiniPlayerBottomInset.current
    val enablePullToRefresh = !isTv
    val topPadding = tabContentTopPadding()

    val initialTvFocusRequester = remember { FocusRequester() }
    RequestTvFocus(initialTvFocusRequester, enabled = rootActive && !showTopRefreshIndicator)

    fun shuffleHomeContent() {
        if (playerConnection == null) {
            Toast.makeText(context, playerNotReadyText, Toast.LENGTH_SHORT).show()
            return
        }
        val songs = uiState.loadedHomeSongs().filter(isHomeItemEnabled)
        if (songs.isEmpty()) {
            Toast.makeText(context, noPlayableItemsText, Toast.LENGTH_SHORT).show()
            return
        }
        playerConnection.shuffleQueue(
            songs,
            queueTitle = shuffleText,
        )
    }

    val homeContent: @Composable () -> Unit = {
        val sharedText = homeContentText()
        val onHomeItemClick: (YTItem) -> Unit = { item ->
            handleItemClick(
                item,
                onNavigateToAlbum,
                onNavigateToArtist,
                onNavigateToPlaylist,
                onNavigateToPodcast,
                playerConnection,
                scope,
                onNavigateToBrowse,
                startVideo = false,
            )
        }
        HomeContent(
            uiState = uiState,
            shelfCache = viewModel.shared.shelfCache,
            onLoadMore = viewModel.shared::loadMoreSections,
            text = sharedText,
            onVideoItemClick = { item ->
                when (item) {
                    is SongItem -> playSong(item, playerConnection, scope)
                    is BrowseItem -> onNavigateToVideoBrowse(item.id, item.params, item.title)
                    else -> Unit
                }
            },
            onItemClick = onHomeItemClick,
            onSpeedDialItemClick = { item ->
                if (item is SongItem) {
                    playerConnection?.startRadio(item)
                } else {
                    onHomeItemClick(item)
                }
            },
            onItemLongClick = { selectedMenuItem = it },
            onShuffleSongs = { songs -> playerConnection?.shuffleQueue(songs, queueTitle = sharedText.shuffle) },
            onPlaySongs = { songs -> playerConnection?.playQueue(songs, queueTitle = sharedText.quickPicks) },
            onLibraryClick = onNavigateToLibrary,
            onLocalShelfClick = onNavigateToHomeSection,
            onArtistClick = { artistId -> onNavigateToArtist(artistId) },
            onPlayAlbum = { album ->
                playerConnection?.playAlbum(album.id, album.title)
            },
            isItemEnabled = isHomeItemEnabled,
            onShowSurpriseMenu = { showSpeedDialSurpriseMenu = true },
            currentSongId = remember(currentSong) { derivedStateOf { currentSong.value?.id } },
            isPlaying = isPlaying,
            speedDialSurpriseAtEndOfFirstPage = true,
            listState = listState,
            contentPadding =
                PaddingValues(
                    top = topPadding,
                    bottom = miniPlayerInset + 16.dp,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        startupPresentation?.homeLaidOut = true
                    }.focusGroup()
                    .focusRestorer(),
            header = { horizontalShelves ->
                if (isTv) {
                    item(key = "tv_refresh") {
                        Button(
                            onClick = {
                                isRefreshing = true
                                viewModel.shared.refresh { isRefreshing = false }
                            },
                            enabled = rootActive && !showTopRefreshIndicator,
                            modifier =
                                Modifier
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .focusRequester(initialTvFocusRequester)
                                    .tvFocusHighlight(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(if (showTopRefreshIndicator) Res.string.refreshing else Res.string.refresh))
                        }
                    }
                }
                when {
                    uiState.showLoadingPlaceholder -> {
                        item(key = "home_loading") {
                            HomeLoadingPlaceholder(horizontalShelves = horizontalShelves)
                        }
                    }

                    isOffline && uiState.hasNoHomeContent() -> {
                        item(key = "home_offline") {
                            Text(stringResource(Res.string.home_offline_empty), modifier = Modifier.padding(24.dp))
                        }
                    }

                    !isOffline && uiState.error != null -> {
                        item {
                            Column(
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Text(stringResource(Res.string.error_occurred))
                                ErrorBox(stringResource(Res.string.home_load_failed))
                                TextButton(onClick = { viewModel.shared.refresh {} }, shapes = ButtonDefaults.shapes()) {
                                    Text(stringResource(Res.string.try_again))
                                }
                            }
                        }
                    }

                    else -> {
                        if (!isTv && (studioConfig.showHomeGreeting || studioConfig.showHomeQuickDock)) {
                            item(key = "vansyc_home_hero") {
                                VansycHomeHeroSection(
                                    showGreeting = studioConfig.showHomeGreeting,
                                    showQuickDock = studioConfig.showHomeQuickDock,
                                    currentSong = currentSong.value,
                                    isPlaying = isPlaying.value,
                                    streakDays = currentStreakDays,
                                    onTogglePlayPause = { playerConnection?.togglePlayPause() },
                                    onSkipNext = { playerConnection?.skipToNext() },
                                    onOpenStudio = { showVansycStudioSheet = true },
                                    onOpenRecap = { showWeeklyRecapDialog = true },
                                    onOpenStreak = { showStreakSheet = true },
                                    onOpenAppIcons = { showAppIconStudioSheet = true },
                                    onOpenJournal = { showJournalSheet = true },
                                    onOpenLyricMaker = { showLyricMakerDialog = true },
                                    onOpenPosterr = onNavigateToPosterr,
                                    onOpenIsland = { showIslandSetupSheet = true },
                                    onOpenVisualizer = { showVisualizerSheet = true },
                                    onOpenRecognition = onNavigateToRecognition,
                                )
                            }
                        }
                        item {
                            ChipShelf(
                                options = uiState.chips,
                                selectedOption = selectedChip,
                                onSelectionChange = viewModel.shared::toggleChip,
                                label = { it.title },
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                        item(key = "wrapped_card") {
                            WrappedHomeCard(
                                onClick = onNavigateToWrapped,
                                onDismissed = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() },
                            )
                        }
                    }
                }
            },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().nestedScroll(fabNestedScrollConnection),
    ) {
        if (enablePullToRefresh) {
            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    viewModel.shared.refresh { isRefreshing = false }
                },
                state = pullToRefreshState,
                indicator = {
                    RefreshIndicator(
                        state = pullToRefreshState,
                        isRefreshing = isRefreshing,
                        modifier =
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = topPadding),
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                homeContent()
            }
        } else {
            homeContent()
        }

        if (!isTv) {
            AnimatedVisibility(
                visible = (LocalIsTv.current || showFloatingActions),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            bottom = floatingActionsBottomInset.value,
                        ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SmallFloatingActionButton(
                        onClick = { showVansycStudioSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = VansycColors.DeepGraphite,
                        contentColor = studioConfig.accentPreset.softColor,
                        modifier = Modifier.testTag("home_fab_vansyc_studio"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Tune,
                            contentDescription = "Vansyc Studio",
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = { showIslandSetupSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = VansycColors.DeepGraphite,
                        contentColor = VansycColors.PureWhite,
                        modifier = Modifier.testTag("home_fab_vansyc_island"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Equalizer,
                            contentDescription = stringResource(Res.string.vansyc_capsule_title),
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = onNavigateToPosterr,
                        shape = RoundedCornerShape(12.dp),
                        containerColor = VansycColors.DeepGraphite,
                        contentColor = studioConfig.accentPreset.softColor,
                        modifier = Modifier.testTag("home_fab_posterr"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Image,
                            contentDescription = stringResource(Res.string.posterr_create),
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = onNavigateToRecognition,
                        shape = RoundedCornerShape(12.dp),
                        containerColor = VansycColors.DeepGraphite,
                        contentColor = VansycColors.PureWhite,
                        modifier = Modifier.testTag("home_fab_recognize"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.AudioCapture,
                            contentDescription = stringResource(Res.string.recognize_music),
                        )
                    }
                    FloatingActionButton(
                        onClick = ::shuffleHomeContent,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = studioConfig.accentPreset.primaryColor,
                        contentColor = VansycColors.PureWhite,
                        modifier = Modifier.testTag("home_fab_shuffle"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Rounded.Shuffle,
                            contentDescription = stringResource(Res.string.shuffle),
                        )
                    }
                }
            }
        }
    }

    HomeItemMenu(
        selectedItem = selectedMenuItem,
        onDismiss = { selectedMenuItem = null },
        onNavigateToAlbum = onNavigateToAlbum,
        onNavigateToArtist = onNavigateToArtist,
        onNavigateToPodcast = onNavigateToPodcast,
        onSongMetadataUpdated = viewModel.shared::updateSongMetadata,
        active = rootActive,
    )

    if (showIslandSetupSheet) {
        VansycIslandSetupSheet(onDismiss = { showIslandSetupSheet = false })
    }

    if (showVansycStudioSheet) {
        VansycStudioSheet(
            isPlaying = isPlaying.value,
            onDismiss = { showVansycStudioSheet = false },
            onOpenIslandSetup = { showIslandSetupSheet = true },
            onOpenPosterr = onNavigateToPosterr,
        )
    }

    if (showVisualizerSheet) {
        val activeSong = currentSong.value
        VansycVisualizerSheet(
            songTitle = activeSong?.title.orEmpty(),
            songArtist = activeSong?.artists?.joinToString(", ") { it.name }.orEmpty(),
            isPlaying = isPlaying.value,
            onTogglePlayPause = { playerConnection?.togglePlayPause() },
            onSkipPrevious = { playerConnection?.skipToPrevious() },
            onSkipNext = { playerConnection?.skipToNext() },
            onDismiss = { showVisualizerSheet = false },
        )
    }

    if (showWeeklyRecapDialog) {
        VansycWeeklyRecapDialog(onDismiss = { showWeeklyRecapDialog = false })
    }

    if (showStreakSheet) {
        VansycStreakSheet(onDismiss = { showStreakSheet = false })
    }

    if (showAppIconStudioSheet) {
        VansycAppIconStudioSheet(onDismiss = { showAppIconStudioSheet = false })
    }

    if (showJournalSheet) {
        val activeSong = currentSong.value
        VansycMusicJournalSheet(
            currentSongTitle = activeSong?.title.orEmpty(),
            currentSongArtist = activeSong?.artists?.joinToString(", ") { it.name }.orEmpty(),
            onDismiss = { showJournalSheet = false },
        )
    }

    if (showLyricMakerDialog) {
        val activeSong = currentSong.value
        VansycLyricMakerDialog(
            initialTitle = activeSong?.title.orEmpty(),
            initialArtist = activeSong?.artists?.joinToString(", ") { it.name }.orEmpty(),
            initialArtworkUrl = activeSong?.thumbnail,
            onDismiss = { showLyricMakerDialog = false },
        )
    }

    PopupVisibility(visible = rootActive && showSpeedDialSurpriseMenu) {
        HomeSpeedDialSurpriseMenu(
            isPinned = uiState.speedDialSurprisePinned,
            onDismiss = { showSpeedDialSurpriseMenu = false },
            onSetPinned = viewModel.shared::setSpeedDialSurprisePinned,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeSpeedDialSurpriseMenu(
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onSetPinned: (Boolean) -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(Res.string.shuffle),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            ListItem(
                leadingContent = {
                    Icon(
                        if (isPinned) MetrolistIcons.Outlined.KeepOff else MetrolistIcons.Filled.PushPin,
                        contentDescription = null,
                    )
                },
                modifier =
                    Modifier.clickable {
                        onSetPinned(!isPinned)
                        onDismiss()
                    },
            ) {
                Text(stringResource(if (isPinned) Res.string.unpin_from_speed_dial else Res.string.pin_to_speed_dial))
            }
        }
    }
}

@Composable
private fun VansycHomeHeroSection(
    showGreeting: Boolean,
    showQuickDock: Boolean,
    currentSong: SongItem?,
    isPlaying: Boolean,
    streakDays: Int,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenAppIcons: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenLyricMaker: () -> Unit,
    onOpenPosterr: () -> Unit,
    onOpenIsland: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenRecognition: () -> Unit,
) {
    val studio = rememberVansycStudioConfig()
    val softAccent = studio.accentPreset.softColor
    val greeting =
        remember {
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good Morning"
                in 12..16 -> "Good Afternoon"
                in 17..21 -> "Good Evening"
                else -> "Late Night Session"
            }
        }
    val accountName = Settings.shared.accountName.trim()

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showGreeting) {
            VansycGlassCard(
                modifier = Modifier.fillMaxWidth(),
                level = if (isPlaying) VansycGlassLevel.HIGHLIGHTED else VansycGlassLevel.FLOATING,
                contentPadding = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VansycLogoMark(modifier = Modifier.size(30.dp), tint = softAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VANSYC 3.0 • LEOVAN STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = softAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (accountName.isNotBlank()) "$greeting, $accountName" else greeting,
                                style = MaterialTheme.typography.titleLarge,
                                color = VansycColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Live Streak Pill Badge
                    Row(
                        modifier =
                            Modifier
                                .testTag("home_hero_streak_pill")
                                .vansycSurfaceGlass(shape = RoundedCornerShape(50), level = VansycGlassLevel.CLEAR)
                                .clickable(onClick = onOpenStreak)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VansycStreakFlame(streakDays = streakDays, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${streakDays}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VansycColors.PureWhite,
                        )
                    }

                    IconButton(
                        onClick = onOpenStudio,
                        modifier = Modifier.testTag("home_hero_studio_button"),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Tune,
                            contentDescription = "Open Vansyc Studio",
                            tint = softAccent,
                        )
                    }
                }

                if (currentSong != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            url = currentSong.thumbnail,
                            contentDescription = currentSong.title,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentSong.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VansycColors.PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentSong.artists.joinToString(", ") { it.name }.ifBlank { "Continue Listening" },
                                style = MaterialTheme.typography.bodySmall,
                                color = VansycColors.SilverMist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        VansycAudioVisualizer(
                            isPlaying = isPlaying,
                            style = studio.visualizerStyle,
                            barCount = 10,
                            modifier = Modifier.size(width = 40.dp, height = 22.dp),
                        )
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.testTag("home_resume_play_pause"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = softAccent,
                            )
                        }
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.testTag("home_resume_next"),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Rounded.SkipNext,
                                contentDescription = "Next Track",
                                tint = VansycColors.PureWhite,
                            )
                        }
                    }
                }
            }
        }

        if (showQuickDock) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VansycGlassPillButton(
                    label = "Studio 3.0",
                    icon = MetrolistIcons.Outlined.Tune,
                    highlighted = true,
                    testTagName = "home_dock_studio",
                    onClick = onOpenStudio,
                )
                VansycGlassPillButton(
                    label = "Lyric Maker",
                    icon = MetrolistIcons.Outlined.Edit,
                    testTagName = "home_dock_lyric_maker",
                    onClick = onOpenLyricMaker,
                )
                VansycGlassPillButton(
                    label = "Weekly Recap",
                    icon = MetrolistIcons.Outlined.SsidChart,
                    testTagName = "home_dock_recap",
                    onClick = onOpenRecap,
                )
                VansycGlassPillButton(
                    label = "Streak",
                    icon = MetrolistIcons.Filled.NewReleases,
                    testTagName = "home_dock_streak",
                    onClick = onOpenStreak,
                )
                VansycGlassPillButton(
                    label = "Posterr 2.0",
                    icon = MetrolistIcons.Outlined.Image,
                    testTagName = "home_dock_posterr",
                    onClick = onOpenPosterr,
                )
                VansycGlassPillButton(
                    label = "Island 2.0",
                    icon = MetrolistIcons.Outlined.Equalizer,
                    testTagName = "home_dock_island",
                    onClick = onOpenIsland,
                )
                VansycGlassPillButton(
                    label = "App Icons",
                    icon = MetrolistIcons.Outlined.LibraryMusic,
                    testTagName = "home_dock_icons",
                    onClick = onOpenAppIcons,
                )
                VansycGlassPillButton(
                    label = "Journal",
                    icon = MetrolistIcons.Outlined.Edit,
                    testTagName = "home_dock_journal",
                    onClick = onOpenJournal,
                )
                VansycGlassPillButton(
                    label = "Visualizer",
                    icon = MetrolistIcons.Filled.SsidChart,
                    testTagName = "home_dock_visualizer",
                    onClick = onOpenVisualizer,
                )
                VansycGlassPillButton(
                    label = "Recognize",
                    icon = MetrolistIcons.Outlined.AudioCapture,
                    testTagName = "home_dock_recognize",
                    onClick = onOpenRecognition,
                )
            }
        }
    }
}
