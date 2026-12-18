package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.ui.DalgaViewModel
import com.example.ui.NavTab
import com.example.ui.components.ColorStudioOverlay
import com.example.ui.components.EqualizerOverlay
import com.example.ui.components.FullPlayerOverlay
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AiDjScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.DalgaTheme
import com.example.ui.theme.LocalZonePalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: DalgaViewModel = viewModel()
            DalgaApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun DalgaApp(viewModel: DalgaViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistLinks by viewModel.playlistLinks.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val downloadedIds = remember(downloadedTracks) { downloadedTracks.map { it.id }.toSet() }
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    fun tapHaptic() {
        if (prefs.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var showFullPlayer by remember { mutableStateOf(false) }
    var showColorStudio by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (activeTab != NavTab.DISCOVER && !showFullPlayer && !showColorStudio && !showEqualizer) {
        BackHandler { viewModel.selectTab(NavTab.DISCOVER) }
    }

    DalgaTheme(
        themeMode = prefs.themeMode,
        zonePalette = prefs.zonePalette
    ) {
        val palette = LocalZonePalette.current
        val animatedTopBg by animateColorAsState(palette.topBarBg, tween(260), label = "top_bg")
        val animatedBottomBg by animateColorAsState(palette.bottomBarBg, tween(260), label = "bottom_bg")

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = palette.contentBg,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    // Independently colorable Top Bar Zone!
                    Surface(
                        color = animatedTopBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "D",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onAccent
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.topBarFg
                                )
                                Text(
                                    text = if (prefs.offlineMode) strings.offlineMode else strings.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.offlineMode) palette.accent else palette.topBarMuted
                                )
                            }
                            // Offline Mode quick toggle pill (48dp touch target)
                            IconButton(
                                onClick = { viewModel.setOfflineMode(!prefs.offlineMode) },
                                modifier = Modifier.testTag("topbar_offline_toggle")
                            ) {
                                Icon(
                                    imageVector = if (prefs.offlineMode) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
                                    contentDescription = if (prefs.offlineMode) strings.offlineMode else strings.onlineMode,
                                    tint = if (prefs.offlineMode) palette.accent else palette.topBarFg
                                )
                            }
                            IconButton(
                                onClick = { tapHaptic(); showColorStudio = true },
                                modifier = Modifier.testTag("topbar_color_studio_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = strings.colorStudio,
                                    tint = palette.accent
                                )
                            }
                            IconButton(
                                onClick = { tapHaptic(); viewModel.selectTab(NavTab.PROFILE) },
                                modifier = Modifier.testTag("topbar_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = strings.navProfile,
                                    tint = if (activeTab == NavTab.PROFILE) palette.accent else palette.topBarFg
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Independently colorable Mini Player Zone!
                        MiniPlayerBar(
                            playerState = playerState,
                            strings = strings,
                            onExpandClick = { showFullPlayer = true },
                            onPlayPauseClick = { viewModel.togglePlayPause() },
                            onNextClick = { viewModel.skipNext() }
                        )
                        // Independently colorable Bottom Navigation Bar Zone!
                        Surface(
                            color = animatedBottomBg,
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BottomNavItem(
                                    tab = NavTab.DISCOVER,
                                    selected = activeTab == NavTab.DISCOVER,
                                    label = strings.navDiscover,
                                    activeIcon = Icons.Rounded.Explore,
                                    inactiveIcon = Icons.Outlined.Explore,
                                    onClick = { tapHaptic(); viewModel.selectTab(NavTab.DISCOVER) }
                                )
                                BottomNavItem(
                                    tab = NavTab.SEARCH,
                                    selected = activeTab == NavTab.SEARCH,
                                    label = strings.navSearch,
                                    activeIcon = Icons.Rounded.Search,
                                    inactiveIcon = Icons.Outlined.Search,
                                    onClick = { tapHaptic(); viewModel.selectTab(NavTab.SEARCH) }
                                )
                                BottomNavItem(
                                    tab = NavTab.LIBRARY,
                                    selected = activeTab == NavTab.LIBRARY,
                                    label = strings.navLibrary,
                                    activeIcon = Icons.Rounded.DownloadDone,
                                    inactiveIcon = Icons.Outlined.DownloadDone,
                                    onClick = { tapHaptic(); viewModel.selectTab(NavTab.LIBRARY) }
                                )
                                BottomNavItem(
                                    tab = NavTab.AI,
                                    selected = activeTab == NavTab.AI,
                                    label = strings.navAi,
                                    activeIcon = Icons.Rounded.AutoAwesome,
                                    inactiveIcon = Icons.Outlined.AutoAwesome,
                                    onClick = { tapHaptic(); viewModel.selectTab(NavTab.AI) }
                                )
                                BottomNavItem(
                                    tab = NavTab.PROFILE,
                                    selected = activeTab == NavTab.PROFILE,
                                    label = strings.navProfile,
                                    activeIcon = Icons.Rounded.Settings,
                                    inactiveIcon = Icons.Outlined.Settings,
                                    onClick = { tapHaptic(); viewModel.selectTab(NavTab.PROFILE) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                // Custom per-page transition animations!
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { pageTransitionFor(targetState) },
                    label = "dalga_page_transition",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { tab ->
                    when (tab) {
                        NavTab.DISCOVER -> DiscoverScreen(
                            discoverState = discoverState,
                            selectedGenre = selectedGenre,
                            downloadedIds = downloadedIds,
                            downloadProgress = downloadProgress,
                            playerState = playerState,
                            offlineMode = prefs.offlineMode,
                            ownerName = prefs.ownerName,
                            strings = strings,
                            onSelectGenre = viewModel::selectGenre,
                            onPlayTrack = viewModel::playTrack,
                            onDownloadTrack = viewModel::downloadTrack,
                            onOpenColorStudio = { showColorStudio = true },
                            onOpenEqualizer = { showEqualizer = true },
                            onOpenSettings = { viewModel.selectTab(NavTab.PROFILE) },
                            onGoToSearch = { viewModel.selectTab(NavTab.SEARCH) },
                            onRetry = { viewModel.loadDiscoverTracks() }
                        )
                        NavTab.SEARCH -> SearchScreen(
                            query = searchQuery,
                            searchState = searchState,
                            downloadedIds = downloadedIds,
                            downloadProgress = downloadProgress,
                            playerState = playerState,
                            strings = strings,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearch = viewModel::performSearch,
                            onPlayTrack = viewModel::playTrack,
                            onDownloadTrack = viewModel::downloadTrack,
                            onImportLocalAudio = viewModel::importLocalAudio
                        )
                        NavTab.LIBRARY -> LibraryScreen(
                            downloadedTracks = downloadedTracks,
                            playlists = playlists,
                            playlistLinks = playlistLinks,
                            storageUsedMb = stats.storageUsedMb,
                            playerState = playerState,
                            strings = strings,
                            onPlayTrack = viewModel::playTrack,
                            onDeleteTrack = viewModel::deleteDownloadedTrack,
                            onExportTrack = viewModel::exportTrack,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onAddTrackToPlaylist = viewModel::addTrackToPlaylist
                        )
                        NavTab.AI -> AiDjScreen(
                            aiState = aiState,
                            historyCount = stats.totalPlays,
                            offlineMode = prefs.offlineMode,
                            strings = strings,
                            onGenerate = viewModel::generateAiRecommendations,
                            onFindSuggestion = viewModel::findSuggestionInCatalog
                        )
                        NavTab.PROFILE -> ProfileScreen(
                            stats = stats,
                            language = prefs.language,
                            themeMode = prefs.themeMode,
                            reminders = reminders,
                            currentTrackTitle = playerState.currentTrack?.title,
                            currentTrackArtist = playerState.currentTrack?.artist,
                            ownerName = prefs.ownerName,
                            hapticsEnabled = prefs.hapticsEnabled,
                            keepScreenOn = prefs.keepScreenOnPlayer,
                            strings = strings,
                            onSelectLanguage = viewModel::setLanguage,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSaveOwnerName = viewModel::setOwnerName,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onToggleKeepScreenOn = viewModel::setKeepScreenOnPlayer,
                            onOpenColorStudio = { showColorStudio = true },
                            onOpenEqualizer = { showEqualizer = true },
                            onAddReminder = viewModel::addReminder,
                            onToggleReminder = viewModel::toggleReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onSendTestNotification = viewModel::sendTestNotification
                        )
                    }
                }
            }

            // Full-screen Now Playing Player with spring slide-up animation
            AnimatedVisibility(
                visible = showFullPlayer,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(220)
                ) + fadeOut(tween(160))
            ) {
                FullPlayerOverlay(
                    playerState = playerState,
                    isDownloaded = playerState.currentTrack?.id?.let { it in downloadedIds } == true,
                    downloadProgress = playerState.currentTrack?.id?.let { downloadProgress[it] },
                    hapticsEnabled = prefs.hapticsEnabled,
                    keepScreenOn = prefs.keepScreenOnPlayer,
                    strings = strings,
                    onDismiss = { showFullPlayer = false },
                    onPlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::skipNext,
                    onPrevious = viewModel::skipPrevious,
                    onSeek = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onToggleRepeat = viewModel::toggleRepeat,
                    onDownloadClick = viewModel::downloadTrack,
                    onOpenEqualizer = { showEqualizer = true },
                    onOpenColorStudio = { showColorStudio = true }
                )
            }

            // Per-Zone Color Studio Overlay
            AnimatedVisibility(
                visible = showColorStudio,
                enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(stiffness = 320f)) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(200)) + fadeOut()
            ) {
                ColorStudioOverlay(
                    palette = prefs.zonePalette,
                    themeMode = prefs.themeMode,
                    strings = strings,
                    onDismiss = { showColorStudio = false },
                    onThemeModeSelected = viewModel::setThemeMode,
                    onPresetSelected = viewModel::applyZonePreset,
                    onZoneColorChanged = viewModel::updateZoneColor,
                    onReset = viewModel::resetZonePalette
                )
            }

            // Equalizer Overlay
            AnimatedVisibility(
                visible = showEqualizer,
                enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(stiffness = 320f)) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(200)) + fadeOut()
            ) {
                EqualizerOverlay(
                    enabled = prefs.eqEnabled,
                    activePreset = prefs.eqPreset,
                    bands = prefs.eqBands,
                    bassBoost = prefs.bassBoost,
                    strings = strings,
                    onDismiss = { showEqualizer = false },
                    onToggleEnabled = viewModel::setEqEnabled,
                    onSelectPreset = viewModel::applyEqPreset,
                    onBandChange = viewModel::updateEqBand,
                    onBassBoostChange = viewModel::updateBassBoost
                )
            }
        }
    }
}

private fun pageTransitionFor(target: NavTab): ContentTransform = when (target) {
    NavTab.DISCOVER -> (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
        fadeOut(tween(150))
    NavTab.SEARCH -> (slideInHorizontally(initialOffsetX = { it / 3 }, animationSpec = spring(stiffness = 360f)) + fadeIn(tween(200))) togetherWith
        (slideOutHorizontally(targetOffsetX = { -it / 5 }, animationSpec = tween(160)) + fadeOut(tween(140)))
    NavTab.LIBRARY -> (slideInVertically(initialOffsetY = { it / 6 }, animationSpec = spring(stiffness = 340f)) + fadeIn(tween(220))) togetherWith
        fadeOut(tween(150))
    NavTab.AI -> (fadeIn(tween(280)) + scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = 300f))) togetherWith
        (scaleOut(targetScale = 1.03f, animationSpec = tween(150)) + fadeOut(tween(150)))
    NavTab.PROFILE -> (slideInHorizontally(initialOffsetX = { -it / 3 }, animationSpec = spring(stiffness = 350f)) + fadeIn(tween(220))) togetherWith
        fadeOut(tween(140))
}

@Composable
private fun BottomNavItem(
    tab: NavTab,
    selected: Boolean,
    label: String,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalZonePalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("nav_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) palette.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) activeIcon else inactiveIcon,
                contentDescription = label,
                tint = if (selected) palette.accent else palette.bottomBarMuted,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) palette.accent else palette.bottomBarMuted,
            maxLines = 1
        )
    }
}
