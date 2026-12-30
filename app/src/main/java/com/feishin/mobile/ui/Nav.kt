package com.feishin.mobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import com.feishin.mobile.ui.components.ActionTarget
import com.feishin.mobile.ui.components.EntityActionsSheet
import com.feishin.mobile.ui.components.LocalMiniClearance
import com.feishin.mobile.ui.components.MiniPlayer
import com.feishin.mobile.ui.components.MiniPlayerHeight
import com.feishin.mobile.ui.components.MiniPlayerNavGap
import com.feishin.mobile.ui.components.OfflineBanner
import com.feishin.mobile.ui.components.rememberSheetState
import com.feishin.mobile.ui.theme.Motion
import com.feishin.mobile.ui.detail.AlbumDetailScreen
import com.feishin.mobile.ui.detail.ArtistDetailScreen
import com.feishin.mobile.ui.detail.PlaylistDetailScreen
import com.feishin.mobile.ui.home.HomeScreen
import com.feishin.mobile.ui.library.GenreScreen
import com.feishin.mobile.ui.library.GenresScreen
import com.feishin.mobile.ui.library.LibraryScreen
import com.feishin.mobile.ui.library.LibraryTab
import com.feishin.mobile.ui.navigation.NavRules
import com.feishin.mobile.ui.offline.DownloadsScreen
import com.feishin.mobile.ui.player.NowPlayingScreen
import com.feishin.mobile.ui.search.SearchScreen
import com.feishin.mobile.ui.settings.SettingsScreen
import com.feishin.mobile.ui.theme.VusicColors
import com.feishin.mobile.data.settings.BackgroundStyle

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library?tab={tab}"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val ALBUM = "album/{id}?name={name}&artist={artist}"
    const val ARTIST = "artist/{id}?name={name}"
    const val PLAYLIST = "playlist/{id}"
    const val DOWNLOADS = "downloads"
    const val GENRE = "genre/{name}"
    const val GENRES = "genres"
    fun library(tab: LibraryTab = LibraryTab.PLAYLISTS) = "library?tab=${tab.name}"

    /** Route pattern, for comparing against the current destination. */
    const val LIBRARY_PATTERN = "library?tab={tab}"
    private fun encodeRouteArg(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun album(id: String, name: String = "", artist: String = ""): String {
        val base = "album/${encodeRouteArg(id)}"
        val query = buildList {
            if (name.isNotBlank()) add("name=${encodeRouteArg(name)}")
            if (artist.isNotBlank()) add("artist=${encodeRouteArg(artist)}")
        }
        return if (query.isEmpty()) base else "$base?${query.joinToString("&")}"
    }
    fun artist(id: String, name: String = ""): String {
        val base = "artist/${encodeRouteArg(id)}"
        return if (name.isNotBlank()) "$base?name=${encodeRouteArg(name)}" else base
    }
    fun playlist(id: String) = "playlist/${encodeRouteArg(id)}"
    fun genre(name: String) = "genre/${android.net.Uri.encode(name)}"
}

/** Screens that get the shared back-arrow top app bar. */
private val DETAIL_ROUTES = NavRules.DETAIL_ROUTES

@Composable
fun MainScaffold(
    main: MainViewModel = hiltViewModel(),
    onLogout: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onMessageClearanceChanged: (miniVisible: Boolean, miniDragY: Float, navBarHeightPx: Int) -> Unit = { _, _, _ -> },
    openAboutRequest: Int = 0,
    onNowPlayingOpenChanged: (Boolean) -> Unit = {},
    onAboutVisibleChanged: (Boolean) -> Unit = {},
) {
    val nav = rememberNavController()
    val nowPlayingSheet = rememberSheetState(positionThreshold = 0.15f)
    val showNowPlaying = nowPlayingSheet.open
    var settingsAboutOpen by remember { mutableStateOf(false) }
    val currentOnNowPlayingOpenChanged by androidx.compose.runtime.rememberUpdatedState(onNowPlayingOpenChanged)
    val currentOnAboutVisibleChanged by androidx.compose.runtime.rememberUpdatedState(onAboutVisibleChanged)
    LaunchedEffect(showNowPlaying) {
        currentOnNowPlayingOpenChanged(showNowPlaying)
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(showNowPlaying) {
        if (showNowPlaying) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    var actionsTarget by remember { mutableStateOf<ActionTarget?>(null) }
    // A playlist delete waiting for confirmation. The action moved from a bare
    // header button into the ⋮ menu, so it now asks first.
    var pendingPlaylistDelete by remember { mutableStateOf<com.feishin.mobile.domain.model.Playlist?>(null) }
    val navScope = rememberCoroutineScope()
    val profiles by main.auth.loginState.collectAsStateWithLifecycle()
    val topBar = remember { TopBarController() }

    // Mini player visibility + drag offset, reported upward to AppNav's hoisted MessageHost.
    var miniPlayerVisible by remember { mutableStateOf(false) }
    var miniPlayerDragY by remember { mutableFloatStateOf(0f) }

    // Widget cover tap (cold start or warm): open Now Playing once per nudge.
    val nudge by com.feishin.mobile.ui.components.NowPlayingNudge.requests.collectAsStateWithLifecycle()
    LaunchedEffect(nudge) { if (nudge > 0) nowPlayingSheet.openSheet() }

    // Home widget: event-driven pushes on track/play-state/queue/favorites
    // changes while the UI is alive (the service covers the app-dead path).
    com.feishin.mobile.widget.WidgetPushEffect(main)

    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isDetail = route in DETAIL_ROUTES
    LaunchedEffect(route, settingsAboutOpen) {
        currentOnAboutVisibleChanged(route == Routes.SETTINGS && settingsAboutOpen)
    }
    LaunchedEffect(openAboutRequest) {
        if (openAboutRequest > 0) {
            nowPlayingSheet.close()
            nav.goToTab(Routes.SETTINGS)
        }
    }
    LaunchedEffect(route) {
        // The bar's trailing action and inline search belong to whichever
        // detail screen is on top. Clearing on every route change (not only on
        // a move back to a tab) means a screen that publishes no action can
        // never inherit the previous screen's.
        topBar.action = null
        topBar.search = null
        if (!isDetail) topBar.reset()
    }

    // Empty queue => nothing playing => the Now Playing overlay must go away.
    // Without this, clearing the queue leaves its transparent "Nothing playing"
    // placeholder stretched over every screen.
    val currentTrack by main.player.current.collectAsStateWithLifecycle()
    LaunchedEffect(currentTrack) { if (currentTrack == null) nowPlayingSheet.close() }

    // Hoisted lyrics list state, last scrolled index, and last measured viewport height
    // so collapsing and re-expanding Now Playing within the session can pre-snap to the
    // exact 35% anchor on Frame 1 before layout.
    val lyricsListState = rememberLazyListState()
    var lastScrolledLyricsIndex by rememberSaveable(currentTrack?.id) { mutableIntStateOf(-1) }
    var lastMeasuredLyricsViewportPx by rememberSaveable { mutableIntStateOf(0) }
    var lastLyricsTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(currentTrack?.id) {
        if (lastLyricsTrackId != currentTrack?.id) {
            lastLyricsTrackId = currentTrack?.id
            lyricsListState.scrollToItem(0)
            lastScrolledLyricsIndex = -1
        }
    }

    LaunchedEffect(showNowPlaying) {
        if (showNowPlaying) {
            focusManager.clearFocus()
            keyboardController?.hide()
        } else {
            lastScrolledLyricsIndex = -1
        }
    }

    // Replay queued scrobbles/stars as soon as the network comes back.
    val online by main.network.isOnline.collectAsStateWithLifecycle()
    val pendingUploads by main.offlineSync.pendingCount.collectAsStateWithLifecycle(initialValue = 0)
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(online, pendingUploads) {
        if (online && pendingUploads > 0) {
            com.feishin.mobile.data.download.OfflineSyncWorker.schedule(context)
        }
    }

    // Artwork color scheme for the current track, driving root MaterialTheme,
    // VusicColors, VusicControlColors, and LocalPlayingColors from one source.
    // When dynamicNpColor is OFF or nothing is playing (and no debug cover
    // override is set), FeishinTheme uses the static Dark/Light theme.
    val schemeSettings by main.settings.flow.collectAsStateWithLifecycle(initialValue = null)
    val schemeDark = com.feishin.mobile.ui.theme.resolveDark(
        schemeSettings?.theme,
        androidx.compose.foundation.isSystemInDarkTheme(),
    )
    val dynamicScheme = com.feishin.mobile.ui.theme.rememberDynamicScheme(
        coverUrl = currentTrack?.coverArt?.let { main.player.coverArtUrl(it, 128) },
        enabled = schemeSettings?.dynamicNpColor != false,
        dark = schemeDark,
        hasTrack = currentTrack != null,
    )

    com.feishin.mobile.ui.theme.FeishinTheme(
        dark = schemeDark,
        dynamicScheme = dynamicScheme,
    ) {
    CompositionLocalProvider(
        LocalTopBarController provides topBar,
    ) {
        val outerDensity = LocalDensity.current
        val configuration = LocalConfiguration.current
        val initialScreenHeightPx = with(outerDensity) {
            configuration.screenHeightDp.dp.toPx().coerceAtLeast(1f)
        }
        var screenHeightPx by remember { mutableFloatStateOf(initialScreenHeightPx) }
        LaunchedEffect(screenHeightPx) {
            nowPlayingSheet.sheetHeightPx = screenHeightPx
        }
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged {
                    if (it.height > 0) {
                        screenHeightPx = it.height.toFloat()
                        nowPlayingSheet.sheetHeightPx = screenHeightPx
                    }
                },
        ) {
            // Measured nav bar height, so the floating card can sit exactly on
            // it from outside the scaffold's inset handling.
            var navBarHeightPx by remember { mutableIntStateOf(0) }
            LaunchedEffect(miniPlayerVisible, miniPlayerDragY, navBarHeightPx) {
                onMessageClearanceChanged(miniPlayerVisible, miniPlayerDragY, navBarHeightPx)
            }
            val density = LocalDensity.current
            val imeBottomPx = WindowInsets.ime.getBottom(density)
            Scaffold(
                snackbarHost = {},
                containerColor = VusicColors.Background,
                topBar = {},
                bottomBar = {
                    // Only the nav bar lives in the bottom slot, so it keeps its
                    // own surface. The mini player is an overlay above the
                    // content (hoisted out of the scaffold entirely), which is
                    // what lets the content scroll visibly behind and around it.
                    AppNavigationBar(
                        currentRoute = route,
                        onSelect = { target -> nav.goToTab(target) },
                        modifier = Modifier.onSizeChanged { navBarHeightPx = it.height },
                    )
                },
            ) { padding ->
                // The keyboard black bar: the bottom bar (mini player + nav)
                // always reserves its height, and when the IME opens that space
                // is still reserved while the IME covers the bar, leaving a
                // blank band. Use max(ime, bar), never the sum, and consume the
                // IME inset once.
                val density = LocalDensity.current
                val layoutDirection = LocalLayoutDirection.current
                // Scaffold already lays the content out ABOVE the bottom bar, so
                // the bar's height is not added again here (doing so double-counted
                // it and pushed the floating card ~90dp off the nav bar).
                val barBottomPx = with(density) { padding.calculateBottomPadding().roundToPx() }
                // Keyboard fix: when the IME opens it covers the nav bar, so the
                // content has to give up the difference. max(ime, bar), never the
                // sum, and the IME inset is consumed once below.
                //
                // The nav bar height MUST stay in here: Scaffold's content slot
                // fills the whole window (it hands out innerPadding instead of
                // pre-shrinking), so without it the floating card is aligned to
                // the screen bottom and hides behind the nav bar.
                val bottomPx = maxOf(barBottomPx, imeBottomPx)
                // The floating card only claims content space while it is up,
                // and the claim is animated so clearing the queue shrinks the
                // padding with the card instead of jumping. The claim lives
                // INSIDE the lists (via LocalMiniClearance), never as a spacer
                // on the NavHost, so items scroll behind the card.
                val queueItems by main.player.queue.collectAsStateWithLifecycle(initialValue = emptyList())
                val hideMini = !NavRules.shouldShowMiniPlayer(
                    queueEmpty = queueItems.isEmpty(),
                    onSettingsTab = route == Routes.SETTINGS,
                    hideInSettings = schemeSettings?.hideMiniPlayerInSettings == true,
                )
                val miniClaim by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (hideMini) {
                        0.dp
                    } else {
                        MiniPlayerHeight + MiniPlayerNavGap
                    },
                    animationSpec = com.feishin.mobile.ui.theme.Motion.layoutDp(),
                    label = "mini-claim",
                )
                CompositionLocalProvider(LocalMiniClearance provides miniClaim) {
                    Column(
                        Modifier.fillMaxSize()
                            .padding(
                                top = padding.calculateTopPadding(),
                                start = padding.calculateStartPadding(layoutDirection),
                                end = padding.calculateEndPadding(layoutDirection),
                                bottom = with(density) { bottomPx.toDp() },
                            )
                            .consumeWindowInsets(WindowInsets.ime),
                    ) {
                    // Effective offline: manual toggle, or auto mode following
                    // the live network. The banner respects "Show offline chip".
                    val settingsState by main.settings.flow.collectAsStateWithLifecycle(initialValue = null)
                    val effectiveOffline = settingsState?.let { s ->
                        s.offlineMode || (s.autoOffline && !online)
                    } == true
                    // The one place that decides whether the app-wide banner is
                    // up. Screens that carry their own offline hint read this so
                    // the two can never stack or contradict each other.
                    val offlineBannerVisible = effectiveOffline && settingsState?.showOfflineChip != false
                    // The banner is a LAYOUT ROW, not an overlay: it used to be a
                    // sibling of the NavHost aligned TopCenter, so it painted on
                    // top of every screen's title and filter field instead of
                    // pushing them down. One shared Column fixes every screen at
                    // once - no per-screen offset - and the height is animated so
                    // content glides instead of jumping.
                    AnimatedVisibility(
                        visible = offlineBannerVisible,
                        enter = expandVertically(expandFrom = androidx.compose.ui.Alignment.Top, animationSpec = Motion.layoutSize()) +
                            fadeIn(Motion.fade(Motion.Normal)),
                        exit = shrinkVertically(shrinkTowards = androidx.compose.ui.Alignment.Top, animationSpec = Motion.layoutSize()) +
                            fadeOut(Motion.fade(Motion.Normal)),
                    ) {
                        OfflineBanner("You're offline — downloaded music only")
                    }
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                    NavHost(
                        nav,
                        startDestination = Routes.HOME,
                        // Transitions: crisp fade-through between top-level tabs,
                        // shared-axis horizontal slide + fade for detail pushes and pops.
                        enterTransition = {
                            val target = targetState.destination.route
                            val initial = initialState.destination.route
                            val isTopLevelToTopLevel = !NavRules.isDetail(target) && !NavRules.isDetail(initial)
                            if (isTopLevelToTopLevel) {
                                fadeIn(tween(Motion.scaled(180))) + scaleIn(initialScale = 0.98f, animationSpec = tween(Motion.scaled(180)))
                            } else {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(Motion.scaled(260), easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(Motion.scaled(200)))
                            }
                        },
                        exitTransition = {
                            val target = targetState.destination.route
                            val initial = initialState.destination.route
                            val isTopLevelToTopLevel = !NavRules.isDetail(target) && !NavRules.isDetail(initial)
                            if (isTopLevelToTopLevel) {
                                fadeOut(tween(Motion.scaled(140)))
                            } else {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(Motion.scaled(260), easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(Motion.scaled(200)))
                            }
                        },
                        popEnterTransition = {
                            val target = targetState.destination.route
                            val initial = initialState.destination.route
                            val isTopLevelToTopLevel = !NavRules.isDetail(target) && !NavRules.isDetail(initial)
                            if (isTopLevelToTopLevel) {
                                fadeIn(tween(Motion.scaled(180))) + scaleIn(initialScale = 0.98f, animationSpec = tween(Motion.scaled(180)))
                            } else {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(Motion.scaled(260), easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(Motion.scaled(200)))
                            }
                        },
                        popExitTransition = {
                            val target = targetState.destination.route
                            val initial = initialState.destination.route
                            val isTopLevelToTopLevel = !NavRules.isDetail(target) && !NavRules.isDetail(initial)
                            if (isTopLevelToTopLevel) {
                                fadeOut(tween(Motion.scaled(140)))
                            } else {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(Motion.scaled(260), easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(Motion.scaled(200)))
                            }
                        },
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                player = main.player, repo = main.repo, messenger = main.messenger,
                                onAlbum = { nav.navigate(Routes.album(it)) },
                                onArtist = { id -> nav.navigate(Routes.artist(id)) },
                                onPlaylist = { id -> nav.navigate(Routes.playlist(id)) },
                                onSettings = { nav.goToTab(Routes.SETTINGS) },
                                onExplore = { tab -> nav.goToLibraryTab(tab) },
                                onGenres = { nav.navigate(Routes.GENRES) },
                                onActions = { actionsTarget = it },
                                username = profiles.firstOrNull()?.let { profile ->
                                    (profile.credentials as? com.feishin.mobile.domain.model.ProfileCredentials.Subsonic)?.username
                                        ?: (profile.credentials as? com.feishin.mobile.domain.model.ProfileCredentials.Jellyfin)?.username
                                        ?: (profile.credentials as? com.feishin.mobile.domain.model.ProfileCredentials.GoogleDrive)?.accountEmail
                                        ?: profile.userId
                                }.orEmpty(),
                            )
                        }
                        composable(
                            Routes.LIBRARY,
                            arguments = listOf(
                                navArgument("tab") {
                                    type = NavType.StringType
                                    defaultValue = LibraryTab.PLAYLISTS.name
                                },
                            ),
                        ) { entry ->
                            val tabArg = entry.arguments?.getString("tab")
                            LibraryScreen(
                                initialTab = tabArg?.let { name ->
                                    runCatching { LibraryTab.valueOf(name) }.getOrNull()
                                },
                                player = main.player, repo = main.repo, messenger = main.messenger,
                                downloads = main.downloads,
                                onAlbum = { nav.navigate(Routes.album(it)) },
                                onArtist = { nav.navigate(Routes.artist(it)) },
                                onPlaylist = { nav.navigate(Routes.playlist(it)) },
                                onGenre = { nav.navigate(Routes.genre(it)) },
                                onOpenDownloads = { nav.navigate(Routes.DOWNLOADS) },
                                onActions = { actionsTarget = it },
                            )
                        }
                        composable(Routes.SEARCH) {
                            SearchScreen(
                                player = main.player, repo = main.repo, messenger = main.messenger,
                                settings = main.settings,
                                offlineBannerVisible = offlineBannerVisible,
                                onAlbum = { nav.navigate(Routes.album(it)) },
                                onArtist = { nav.navigate(Routes.artist(it)) },
                                onPlaylist = { nav.navigate(Routes.playlist(it)) },
                                onActions = { actionsTarget = it },
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                onLogout = onLogout,
                                onOpenDownloads = { nav.navigate(Routes.DOWNLOADS) },
                                onOpenLibraryDownloads = { nav.goToLibraryTab(LibraryTab.DOWNLOADS) },
                                openAboutRequest = openAboutRequest,
                                onAboutVisibleChanged = { settingsAboutOpen = it },
                            )
                        }
                        composable(
                            route = Routes.ALBUM,
                            arguments = listOf(
                                navArgument("id") { type = NavType.StringType },
                                navArgument("name") { type = NavType.StringType; defaultValue = ""; nullable = true },
                                navArgument("artist") { type = NavType.StringType; defaultValue = ""; nullable = true },
                            ),
                        ) {
                            DetailScreen(onBack = { nav.popBackStack() }) {
                                AlbumDetailScreen(
                                    player = main.player, repo = main.repo, messenger = main.messenger,
                                    onArtist = { nav.navigate(Routes.artist(it)) },
                                    onArtistWithHint = { id, name -> nav.navigate(Routes.artist(id, name)) },
                                    onActions = { actionsTarget = it },
                                )
                            }
                        }
                        composable(
                            route = Routes.ARTIST,
                            arguments = listOf(
                                navArgument("id") { type = NavType.StringType },
                                navArgument("name") { type = NavType.StringType; defaultValue = ""; nullable = true },
                            ),
                        ) {
                            ArtistDetailScreen(
                                player = main.player, repo = main.repo, messenger = main.messenger,
                                onAlbum = { nav.navigate(Routes.album(it)) },
                                onArtist = { nav.navigate(Routes.artist(it)) },
                                onBack = { nav.popBackStack() },
                                onActions = { actionsTarget = it },
                            )
                        }
                        composable(Routes.PLAYLIST) {
                            DetailScreen(onBack = { nav.popBackStack() }) {
                                PlaylistDetailScreen(
                                    player = main.player, repo = main.repo, messenger = main.messenger,
                                    onActions = { actionsTarget = it },
                                )
                            }
                        }
                        composable(Routes.DOWNLOADS) {
                            DetailScreen(onBack = { nav.popBackStack() }) {
                                DownloadsScreen(repo = main.repo)
                            }
                        }
                        composable(Routes.GENRE) {
                            DetailScreen(onBack = { nav.popBackStack() }) {
                                GenreScreen(repo = main.repo, onAlbum = { nav.navigate(Routes.album(it)) })
                            }
                        }
                        composable(Routes.GENRES) {
                            DetailScreen(onBack = { nav.popBackStack() }) {
                                GenresScreen(onGenre = { nav.navigate(Routes.genre(it)) })
                            }
                        }
                    }

                }
            }
        }
    }

            // Floating mini player, hoisted OUT of the scaffold's content slot
            // into the full-window box (below). Inside the slot it would sit in
            // the already-inset content area, double-counting the nav bar.
            // and anchored to the screen bottom, directly above the nav bar. No
            // IME inset is applied here (or to the nav bar), so the keyboard
            // simply draws over the card exactly as it does over the nav bar.
            // Only the scrollable content reacts to the keyboard, through the
            // max(ime, bar) bottom padding above.
            MiniPlayer(
                player = main.player,
                onOpen = { nowPlayingSheet.openSheet() },
                bgStyle = schemeSettings?.miniPlayerBgStyle ?: BackgroundStyle.DEFAULT,
                forceHidden = route == Routes.SETTINGS && schemeSettings?.hideMiniPlayerInSettings == true,
                expansionSheet = nowPlayingSheet,
                onQueueCleared = { snap ->
                    // Undo lives ~5s: restoring brings back the queue,
                    // current item and position, paused.
                    navScope.launch {
                        val autoDismiss = launch {
                            kotlinx.coroutines.delay(5_000)
                            snackbar.currentSnackbarData?.dismiss()
                        }
                        try {
                            val result = snackbar.showSnackbar(
                                message = "Queue cleared",
                                actionLabel = "Undo",
                                duration = androidx.compose.material3.SnackbarDuration.Indefinite,
                            )
                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                main.player.restoreCleared(snap)
                            }
                        } finally {
                            autoDismiss.cancel()
                        }
                    }
                },
                onVisibleChanged = { miniPlayerVisible = it; if (!it) miniPlayerDragY = 0f },
                onDragOffsetChanged = { miniPlayerDragY = it },
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomCenter)
                    .padding(bottom = with(outerDensity) { navBarHeightPx.toDp() } + MiniPlayerNavGap),
            )

            // Overlays draw above the scaffold in z-order: full-screen player
            // first, then action sheets on top of everything (a sheet opened
            // from Now Playing's ⋮ menu must be visible and tappable, which it
            // isn't when composed underneath the player's opaque background).
            if (NavRules.shouldShowNowPlaying(showNowPlaying, currentTrack == null)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = 0f
                        },
                ) {
                    NowPlayingScreen(
                        player = main.player,
                        repo = main.repo,
                        favs = main.favs,
                        downloads = main.downloads,
                        playlistEvents = main.playlistEvents,
                        messenger = main.messenger,
                        // "Dynamic Now Playing color" OFF must mean no artwork tint
                        // anywhere on the screen, so the screen needs to know.
                        dynamicColor = schemeSettings?.dynamicNpColor != false,
                        onClose = { nowPlayingSheet.close() },
                        onArtist = {
                            nowPlayingSheet.close()
                            nav.navigate(Routes.artist(it))
                        },
                        onAlbum = {
                            nowPlayingSheet.close()
                            nav.navigate(Routes.album(it))
                        },
                        onArtistWithHint = { id, name ->
                            nowPlayingSheet.close()
                            nav.navigate(Routes.artist(id, name))
                        },
                        onAlbumWithHint = { id, name, artist ->
                            nowPlayingSheet.close()
                            nav.navigate(Routes.album(id, name, artist))
                        },
                        onActions = { actionsTarget = it },
                        bgStyle = schemeSettings?.playerBgStyle ?: BackgroundStyle.GRADIENT,
                        queueBgStyle = schemeSettings?.queueBgStyle ?: BackgroundStyle.DEFAULT,
                        nowPlayingSheet = nowPlayingSheet,
                        lyricsListState = lyricsListState,
                        lastScrolledLyricsIndex = lastScrolledLyricsIndex,
                        onUpdateLastScrolledLyricsIndex = { lastScrolledLyricsIndex = it },
                        lastMeasuredLyricsViewportPx = lastMeasuredLyricsViewportPx,
                        onUpdateLastMeasuredLyricsViewportPx = { lastMeasuredLyricsViewportPx = it },
                    )
                }
            }

            EntityActionsSheet(
                target = actionsTarget,
                onDismiss = { actionsTarget = null },
                player = main.player,
                repo = main.repo,
                settings = main.settings,
                messenger = main.messenger,
                favs = main.favs,
                downloads = main.downloads,
                cachedTracks = main.cachedTracks,
                playlistEvents = main.playlistEvents,
                onStartRadio = { nowPlayingSheet.openSheet() },
                onDeletePlaylist = { pendingPlaylistDelete = it },
                onAlbum = {
                    actionsTarget = null
                    nowPlayingSheet.close()
                    nav.navigate(Routes.album(it))
                },
                onArtist = {
                    actionsTarget = null
                    nowPlayingSheet.close()
                    nav.navigate(Routes.artist(it))
                },
                onAlbumWithHint = { id, name, artist ->
                    actionsTarget = null
                    nowPlayingSheet.close()
                    nav.navigate(Routes.album(id, name, artist))
                },
                onArtistWithHint = { id, name ->
                    actionsTarget = null
                    nowPlayingSheet.close()
                    nav.navigate(Routes.artist(id, name))
                },
            )

            // Deleting a playlist is destructive and irreversible on the
            // server, so it is confirmed before anything is sent - and only
            // ever offered for a user-created playlist (the sheet decides).
            pendingPlaylistDelete?.let { doomed ->
                AlertDialog(
                    onDismissRequest = { pendingPlaylistDelete = null },
                    title = { Text("Delete playlist?") },
                    text = {
                        Text(
                            "\"${doomed.name}\" will be removed from the server. " +
                                "This cannot be undone.",
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingPlaylistDelete = null
                            navScope.launch {
                                main.repo.deletePlaylist(doomed.id)
                                main.messenger.show("Deleted \"${doomed.name}\"")
                                // The screen behind the sheet is the playlist
                                // that no longer exists, so leave it.
                                if (nav.currentBackStackEntry?.destination?.route == Routes.PLAYLIST) {
                                    nav.popBackStack()
                                }
                            }
                        }) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPlaylistDelete = null }) { Text("Cancel") }
                    },
                )
            }
        }
    }
    }
}

/**
 * Wraps detail screens so that the top app bar is part of the destination's
 * composition node within [NavHost]. This ensures the back arrow and bar
 * animate seamlessly in lockstep with the page content during enter and exit
 * transitions, avoiding late pop-ins, layout jumps, or shared controller leaks.
 */
@Composable
private fun DetailScreen(
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val controller = remember { TopBarController() }
    CompositionLocalProvider(LocalTopBarController provides controller) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(controller, onBack = onBack)
            Box(Modifier.fillMaxWidth().weight(1f)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(controller: TopBarController, onBack: () -> Unit) {
    val title = controller.title
    val search = controller.search
    val showTitle = (controller.alwaysShowTitle || controller.scrolled) && title != null
    TopAppBar(
        title = {
            if (search != null) {
                // Search replaces the title instead of taking a row from the
                // screen's own content, so opening it never pushes the list
                // down or re-measures it under the keyboard.
                TopBarSearchField(search)
            } else if (showTitle) {
                Text(title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            // While searching, back closes the search (and keeps the list where
            // it is) rather than leaving the screen.
            IconButton(onClick = search?.onClose ?: onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (search != null) "Close search" else "Back",
                )
            }
        },
        actions = {
            controller.action?.let { action ->
                IconButton(onClick = action.onSelect, modifier = Modifier.size(48.dp)) {
                    Icon(action.icon, contentDescription = action.label)
                }
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = VusicColors.Background,
            // Theme-aware: white-on-dark in Dark, dark-on-light in Light.
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

/**
 * The bar's inline filter field. Focus is taken one frame after the field has
 * been laid out, so the keyboard opens onto a measured row instead of covering
 * the row as it grows.
 */
@Composable
private fun TopBarSearchField(search: TopBarSearch) {
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(search) {
        kotlinx.coroutines.delay(64)
        focusRequester.requestFocus()
    }
    // The field keeps its own text and pushes edits out, instead of rendering
    // straight from the screen's StateFlow: a keystroke would otherwise have to
    // wait a frame for the ViewModel to echo it back, and the cursor/selection
    // would fight the incoming value.
    var text by remember { mutableStateOf(search.query) }
    LaunchedEffect(search.query) {
        // External change only (clear, close, a new screen): never while typing.
        if (search.query != text) text = search.query
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VusicColors.SurfaceHigh)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (text.isEmpty()) {
            Text(
                search.hint,
                style = MaterialTheme.typography.bodyMedium,
                color = VusicColors.SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = {
                text = it
                search.onQuery(it)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        )
    }
}

@Composable
private fun AppNavigationBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = NavRules.BOTTOM_NAV_LABELS.map { label ->
        Triple(
            NavRules.bottomNavTarget(label),
            label,
            when (label) {
                "Home" -> Icons.Default.Home
                "Library" -> Icons.Default.LibraryMusic
                "Search" -> Icons.Default.Search
                else -> Icons.Default.Settings
            },
        )
    }
    NavigationBar(modifier = modifier, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        items.forEach { (target, label, icon) ->
            val selected = NavRules.selectedLabel(currentRoute) == label
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(target) },
                icon = { Icon(icon, label) },
                label = {
                    Text(
                        label,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    unselectedIconColor = VusicColors.SecondaryText,
                    unselectedTextColor = VusicColors.SecondaryText,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            )
        }
    }
}

/**
 * The single way to move between top-level tabs. Using the same options for the
 * bottom bar and the Home avatar keeps every tab reachable from anywhere (the
 * old avatar path pushed a second Settings destination that broke the back stack).
 *
 * When a detail screen (album/artist/playlist/genre) sits above the tabs it is
 * popped as its own step first. Folding it into the target tab's saved state via
 * `popUpTo(saveState = true)` + `restoreState = true` made `restoreState` re-create
 * the detail, so tapping Home from an album appeared to do nothing.
 */
private fun NavHostController.goToTab(route: String) {
    if (NavRules.isDetail(currentDestination?.route)) {
        popBackStack()
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Library tab switching must not be swallowed by restored state, so the existing
 * Library entry is replaced when a different tab is requested.
 */
private fun NavHostController.goToLibraryTab(tab: LibraryTab) {
    if (NavRules.libraryNeedsReplace(currentDestination?.route)) {
        navigate(Routes.library(tab)) {
            popUpTo(Routes.LIBRARY_PATTERN) { inclusive = true }
            launchSingleTop = true
        }
    } else {
        navigate(Routes.library(tab)) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
        }
    }
}
