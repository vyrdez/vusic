package com.feishin.mobile.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.data.playlist.LocalPlaylistRepository
import com.feishin.mobile.domain.model.Playlist
import com.feishin.mobile.ui.theme.VusicColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.feishin.mobile.core.common.QueueContextResolver
import com.feishin.mobile.core.common.UiState
import com.feishin.mobile.data.cache.CACHED_SONGS_PLAYLIST_ID
import com.feishin.mobile.data.favorites.FAVORITE_SONGS_PLAYLIST_ID
import com.feishin.mobile.data.settings.LayoutMode
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.PlaylistCover
import com.feishin.mobile.domain.model.ProfileCredentials
import com.feishin.mobile.domain.model.ServerProfile
import com.feishin.mobile.domain.repo.MusicDataRepository
import com.feishin.mobile.playback.PlayerManager
import com.feishin.mobile.ui.EmptyBox
import com.feishin.mobile.ui.components.ActionTarget
import com.feishin.mobile.ui.components.LocalMiniClearance
import com.feishin.mobile.ui.components.AlbumCard
import com.feishin.mobile.ui.components.ArtistCard
import com.feishin.mobile.ui.components.CoverImage
import com.feishin.mobile.ui.components.EmptyState
import com.feishin.mobile.ui.components.ErrorState
import com.feishin.mobile.ui.components.FilterChipRow
import com.feishin.mobile.ui.components.PlaylistCoverArt
import com.feishin.mobile.ui.components.SectionHeader
import com.feishin.mobile.ui.components.TrackRow
import com.feishin.mobile.ui.components.UiMessenger
import com.feishin.mobile.ui.components.rememberSavableGridState
import com.feishin.mobile.ui.components.rememberSavableListState
import com.feishin.mobile.ui.theme.VusicSpacing

internal data class ViewMyTypeFilter(
    val type: BackendType,
    val key: String,
    val label: String,
    val count: Int,
)

internal data class ViewMyProfileFilter(
    val id: String,
    val key: String,
    val name: String,
    val subtitle: String,
)

internal data class ViewMyFilterModel(
    val allSubtitle: String,
    val typeFilters: List<ViewMyTypeFilter>,
    val profileFilters: List<ViewMyProfileFilter>,
    val showDeviceFiles: Boolean,
)

internal fun buildViewMyFilterModel(
    profiles: List<ServerProfile>,
    showDeviceFiles: Boolean,
    degradedProfileIds: Set<String> = emptySet(),
): ViewMyFilterModel {
    val enabledProfiles = profiles
        .filter { it.enabled }
        .sortedBy { it.priority }
    val distinctTypes = enabledProfiles.map { it.type }.distinct()
    val allSubtitle = when (enabledProfiles.size) {
        0 -> "No active remote servers"
        1 -> "1 active server · ${enabledProfiles.single().name}"
        else -> "${enabledProfiles.size} active servers"
    }
    val typeFilters = if (distinctTypes.size > 1) {
        distinctTypes.map { type ->
            ViewMyTypeFilter(
                type = type,
                key = "TYPE:${type.name}",
                label = backendTypeLabel(type),
                count = enabledProfiles.count { it.type == type },
            )
        }
    } else {
        emptyList()
    }
    val profileFilters = enabledProfiles.map { profile ->
        val user = profileUsernameLabel(profile)
        val subtitleParts = buildList {
            add(backendTypeLabel(profile.type))
            if (user.isNotBlank()) add(user)
            if (profile.url.isNotBlank()) add(profile.url)
        }
        val subtitle = if (profile.id in degradedProfileIds) {
            "${subtitleParts.joinToString(" · ")} · Degraded"
        } else {
            subtitleParts.joinToString(" · ")
        }
        ViewMyProfileFilter(
            id = profile.id,
            key = "PROFILE:${profile.id}",
            name = profile.name,
            subtitle = subtitle,
        )
    }
    return ViewMyFilterModel(
        allSubtitle = allSubtitle,
        typeFilters = typeFilters,
        profileFilters = profileFilters,
        showDeviceFiles = showDeviceFiles,
    )
}

private fun backendTypeLabel(type: BackendType): String = when (type) {
    BackendType.NAVIDROME -> "Navidrome"
    BackendType.OPENSUBSONIC -> "OpenSubsonic"
    BackendType.JELLYFIN -> "Jellyfin"
    BackendType.GOOGLE_DRIVE -> "Google Drive"
}

private fun backendTypeLabel(rawType: String): String =
    BackendType.entries.firstOrNull { it.name.equals(rawType, ignoreCase = true) }
        ?.let(::backendTypeLabel)
        ?: rawType

private fun profileUsernameLabel(profile: ServerProfile): String = when (val c = profile.credentials) {
    is ProfileCredentials.Subsonic -> c.username
    is ProfileCredentials.Jellyfin -> c.username
    is ProfileCredentials.GoogleDrive -> c.accountEmail
}

internal fun filterPlaylistsBySource(
    playlists: List<Playlist>,
    sourceFilter: String,
    profiles: List<ServerProfile>,
    localPlaylistSourceMap: Map<String, Set<String>>,
): List<Playlist> {
    val filter = sourceFilter.trim()
    if (filter.isBlank() || filter.equals("ALL", ignoreCase = true) || filter.equals("DEVICE", ignoreCase = true)) {
        return playlists
    }
    val matchingIds: Set<String> = when {
        filter.startsWith("TYPE:", ignoreCase = true) -> {
            val rawType = filter.substringAfter(":").trim()
            val targetType = BackendType.entries.firstOrNull { it.name.equals(rawType, ignoreCase = true) }
                ?: return emptyList()
            profiles.filter { it.type == targetType }.mapTo(HashSet()) { it.id }
        }
        filter.startsWith("PROFILE:", ignoreCase = true) -> {
            setOf(filter.substringAfter(":").trim())
        }
        else -> setOf(filter)
    }
    return playlists.filter { playlist ->
        if (LocalPlaylistRepository.isLocalPlaylist(playlist.id)) {
            localPlaylistSourceMap[playlist.id].orEmpty().any { it in matchingIds }
        } else {
            GlobalId.profileIdOrNull(playlist.id) in matchingIds
        }
    }
}

private fun resolveLibraryTitle(
    sourceFilter: String,
    isDeviceMode: Boolean,
    showDeviceFiles: Boolean,
    profiles: List<ServerProfile>,
    enabledProfiles: List<ServerProfile>,
): String {
    if (isDeviceMode) return "Device files"
    val filter = sourceFilter.trim()
    return when {
        filter.isBlank() || filter.equals("ALL", ignoreCase = true) -> {
            if (enabledProfiles.size > 1 || (showDeviceFiles && profiles.isNotEmpty())) {
                "All sources"
            } else {
                "Library"
            }
        }
        filter.startsWith("TYPE:", ignoreCase = true) ->
            backendTypeLabel(filter.substringAfter(":").trim())
        filter.startsWith("PROFILE:", ignoreCase = true) -> {
            val pid = filter.substringAfter(":").trim()
            profiles.firstOrNull { it.id == pid }?.name?.takeIf { it.isNotBlank() } ?: "Library"
        }
        else -> {
            profiles.firstOrNull { it.id == filter }?.name?.takeIf { it.isNotBlank() } ?: "Library"
        }
    }
}

private fun tabLabel(t: LibraryTab) = when (t) {
    LibraryTab.PLAYLISTS -> "Playlists"
    LibraryTab.ALBUMS -> "Albums"
    LibraryTab.ARTISTS -> "Artists"
    LibraryTab.SONGS -> "Songs"
    LibraryTab.FAVORITES -> "Favorites"
    LibraryTab.DOWNLOADS -> "Downloads"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    initialTab: LibraryTab? = null,
    vm: LibraryViewModel = hiltViewModel(),
    player: PlayerManager,
    repo: MusicDataRepository,
    messenger: UiMessenger,
    downloads: com.feishin.mobile.data.download.DownloadRepository,
    onAlbum: (String) -> Unit,
    onArtist: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    onGenre: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onActions: (ActionTarget) -> Unit,
) {
    val tab by vm.tab.collectAsStateWithLifecycle()
    val layouts by vm.layouts.collectAsStateWithLifecycle()
    val sorts by vm.sorts.collectAsStateWithLifecycle()
    val queries by vm.queries.collectAsStateWithLifecycle()
    // Read the mode from the collected map (subscribes to changes): reading
    // vm.layoutFor() here would sample StateFlow.value without subscribing,
    // so the icon and layout would never update on toggle.
    val grid = (layouts[tab] ?: LayoutMode.GRID) == LayoutMode.GRID
    var showSortSheet by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val nowPlaying by player.current.collectAsStateWithLifecycle()
    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val query = queries[tab].orEmpty()

    val settings by vm.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val sourceFilter by vm.librarySourceFilter.collectAsStateWithLifecycle()
    val localPlaylistSources by vm.localPlaylistSources.collectAsStateWithLifecycle()
    val healthState by vm.healthState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPlaylistsOverflow by remember { mutableStateOf(false) }
    val m3uImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            vm.importM3uUri(context.contentResolver, uri) { result ->
                when (result) {
                    is Result.Ok -> {
                        val r = result.value
                        val msg = if (r.unmatchedCount > 0) {
                            "Imported ${r.importedCount} tracks (${r.unmatchedCount} unmatched)"
                        } else {
                            "Imported ${r.importedCount} tracks"
                        }
                        messenger.show(msg)
                    }
                    is Result.Err -> messenger.show(result.message)
                }
            }
        }
    }
    val showDeviceFiles = settings?.showDeviceFiles == true
    val enabledProfiles = remember(profiles) {
        profiles.filter { it.enabled }.sortedBy { it.priority }
    }
    val canSwitchSource = showDeviceFiles || profiles.isNotEmpty()
    val isDeviceMode = showDeviceFiles && sourceFilter.equals("DEVICE", ignoreCase = true)
    val currentTitle = remember(sourceFilter, isDeviceMode, showDeviceFiles, profiles, enabledProfiles) {
        resolveLibraryTitle(
            sourceFilter = sourceFilter,
            isDeviceMode = isDeviceMode,
            showDeviceFiles = showDeviceFiles,
            profiles = profiles,
            enabledProfiles = enabledProfiles,
        )
    }
    var showViewMySheet by remember { mutableStateOf(false) }

    // The nav arg is authoritative only the first time each value is seen
    // (Explore pills); a back re-entry must not reset the user's tab.
    LaunchedEffect(initialTab) { vm.applyNavTab(initialTab) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(com.feishin.mobile.ui.components.TopLevelTitleBar.RowHeight)
                .padding(start = VusicSpacing.ScreenHorizontal, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (canSwitchSource) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showViewMySheet = true }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    } else Modifier,
                ) {
                    Text(
                        currentTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VusicColors.Accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                    if (canSwitchSource) {
                        Spacer(Modifier.width(8.dp))
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (showViewMySheet) 180f else 0f,
                            animationSpec = tween(250),
                            label = "chevron",
                        )
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(VusicColors.SurfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Switch library source",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = chevronRotation },
                            )
                        }
                    }
                }
            }
            if (!isDeviceMode) {
                IconButton(onClick = { searchOpen = !searchOpen }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Search, contentDescription = "Search library")
                }
                IconButton(onClick = { vm.toggleLayout(tab) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (grid) Icons.Default.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle view",
                    )
                }
                IconButton(onClick = { showSortSheet = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Sort, contentDescription = "Sort")
                }
                if (tab == LibraryTab.PLAYLISTS) {
                    Box {
                        IconButton(onClick = { showPlaylistsOverflow = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Playlist options")
                        }
                        DropdownMenu(
                            expanded = showPlaylistsOverflow,
                            onDismissRequest = { showPlaylistsOverflow = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import .m3u / .m3u8 playlist") },
                                onClick = {
                                    showPlaylistsOverflow = false
                                    m3uImportLauncher.launch(
                                        arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/plain"),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        Crossfade(
            targetState = isDeviceMode,
            animationSpec = tween(250),
            label = "library_source_crossfade",
        ) { deviceMode ->
            if (deviceMode) {
                DeviceFilesScreen(player = player, onActions = onActions)
            } else {
                Column(Modifier.fillMaxSize()) {
                    // Inline search
                    AnimatedVisibility(
                        visible = searchOpen,
                        enter = expandVertically(
                            expandFrom = androidx.compose.ui.Alignment.Top,
                            animationSpec = com.feishin.mobile.ui.theme.Motion.layoutTween(),
                        ) + fadeIn(com.feishin.mobile.ui.theme.Motion.fade()),
                        exit = shrinkVertically(
                            shrinkTowards = androidx.compose.ui.Alignment.Top,
                            animationSpec = com.feishin.mobile.ui.theme.Motion.layoutTween(),
                        ) + fadeOut(com.feishin.mobile.ui.theme.Motion.fade()),
                    ) {
                        LibrarySearchField(
                            query = query,
                            onQuery = { vm.setQuery(tab, it) },
                            onClose = { searchOpen = false; vm.clearQuery(tab) },
                            autoFocus = true,
                        )
                    }
                    // Chips own their line and scroll on their own.
                    FilterChipRow(
                        options = LibraryTab.entries.map(::tabLabel),
                        selected = tabLabel(tab),
                        onSelect = { label -> vm.selectTab(LibraryTab.entries.first { tabLabel(it) == label }) },
                    )
                    if (showSortSheet) {
                        SortBottomSheet(
                            tabName = tab.name,
                            current = sorts[tab] ?: com.feishin.mobile.core.common.LibrarySorts.default(tab.name),
                            onSelect = { vm.setSort(tab, it) },
                            onDismiss = { showSortSheet = false },
                        )
                    }
                    LibraryPullToRefresh(vm, tab) {
            when (tab) {
                LibraryTab.ALBUMS -> {
                    val ui by vm.albums.collectAsStateWithLifecycle()
                    when (val s = ui) {
                        is UiState.Loading -> com.feishin.mobile.ui.LoadingBox()
                        is UiState.Error -> ErrorState(message = s.message, onRetry = { vm.loadAlbums(true) })
                        is UiState.Empty -> EmptyState(if (query.isBlank()) "No albums" else "No albums match \"$query\"")
                        is UiState.Data -> {
                            val shown = remember(s.value, query) {
                                com.feishin.mobile.core.common.LibraryOrdering
                                    .filterAlbums(s.value, query)
                                    .distinctBy { it.id }
                            }
                            if (shown.isEmpty()) {
                                EmptyState("No albums match \"$query\"")
                            } else if (grid) {
                                val gridState = rememberSavableGridState()
                                val shownSize by rememberUpdatedState(shown.size)
                                val atEnd by remember {
                                    derivedStateOf {
                                        gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                                            ?.let { it >= shownSize - 6 } == true
                                    }
                                }
                                LaunchedEffect(atEnd, shownSize) { if (atEnd) vm.loadAlbums() }
                                LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), state = gridState, contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current)) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { a ->
                                        AlbumCard(a, repo.coverArtUrl(a.coverArt, 300), onClick = { onAlbum(a.id) })
                                    }
                                }
                            } else {
                                val listState = rememberSavableListState()
                                val shownSize by rememberUpdatedState(shown.size)
                                val atEnd by remember {
                                    derivedStateOf {
                                        listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                                            ?.let { it >= shownSize - 6 } == true
                                    }
                                }
                                LaunchedEffect(atEnd, shownSize) { if (atEnd) vm.loadAlbums() }
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    state = listState,
                                    contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { a ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                            .clickable(onClick = { onAlbum(a.id) })
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CoverImage(repo.coverArtUrl(a.coverArt, 128), a.name, modifier = Modifier.size(56.dp), roundedDp = 4.dp)
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(a.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                            Text(
                                                "${a.artist} • ${a.year?.toString() ?: "—"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
                                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { onActions(ActionTarget.Album(a)) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.MoreVert, "Album options")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
                LibraryTab.ARTISTS -> {
                    val ui by vm.artists.collectAsStateWithLifecycle()
                    when (val s = ui) {
                        is UiState.Loading -> com.feishin.mobile.ui.LoadingBox()
                        is UiState.Error -> ErrorState(s.message, vm::refresh)
                        is UiState.Empty -> EmptyState(if (query.isBlank()) "No artists" else "No artists match \"$query\"")
                        is UiState.Data -> {
                            val shown = com.feishin.mobile.core.common.LibraryOrdering.filterArtists(s.value, query)
                            if (shown.isEmpty()) {
                                EmptyState("No artists match \"$query\"")
                            } else if (grid) {
                                LazyVerticalGrid(
                                    GridCells.Fixed(2),
                                    Modifier.fillMaxSize(),
                                    state = rememberSavableGridState(),
                                    contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { a ->
                                        ArtistPhotoCard(a, photoUrl = vm.artistPhotoUrl(a), repo = repo, onClick = { onArtist(a.id) })
                                        LaunchedEffect(a.id) { vm.prefetchArtistPhoto(a) }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    state = rememberSavableListState(),
                                    contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { a ->
                                        ArtistPhotoRow(a, photoUrl = vm.artistPhotoUrl(a), repo = repo, onClick = { onArtist(a.id) })
                                        LaunchedEffect(a.id) { vm.prefetchArtistPhoto(a) }
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.SONGS -> {
                    val ui by vm.songs.collectAsStateWithLifecycle()
                    when (val s = ui) {
                        is UiState.Loading -> com.feishin.mobile.ui.LoadingBox()
                        is UiState.Error -> ErrorState(s.message, vm::refresh)
                        is UiState.Empty -> EmptyState(if (query.isBlank()) "No songs" else "No songs match \"$query\"")
                        is UiState.Data -> {
                            val shown = com.feishin.mobile.core.common.LibraryOrdering.filterSongs(s.value, query)
                            if (shown.isEmpty()) {
                                EmptyState("No songs match \"$query\"")
                            } else if (grid) {
                                LazyVerticalGrid(
                                    GridCells.Fixed(2), Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { song ->
                                        Box(Modifier.animateItem()) {
                                            SongGridCell(
                                                song = song, artUrl = repo.coverArtUrl(song.coverArt, 300),
                                                onClick = {
                                                    val ctx = QueueContextResolver.resolvePlayContext(s.value, song)
                                                    player.playAll(ctx.tracks, ctx.startIndex, source = "Songs")
                                                },
                                                onActions = { onActions(ActionTarget.Track(song)) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    state = rememberSavableListState(),
                                    contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    items(shown, key = { it.id }, contentType = { "item" }) { song ->
                                        TrackRow(
                                            track = song, artUrl = repo.coverArtUrl(song.coverArt, 128),
                                            onClick = {
                                                val ctx = QueueContextResolver.resolvePlayContext(s.value, song)
                                                player.playAll(ctx.tracks, ctx.startIndex, source = "Songs")
                                            },
                                            onActions = { onActions(ActionTarget.Track(song)) },
                                            onArtist = { id -> onArtist(id) },
                                            isCurrent = song.id == nowPlaying?.id, isPlaying = isPlaying,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.PLAYLISTS -> {
                    val ui by vm.playlists.collectAsStateWithLifecycle()
                    val favsUi by vm.favs.collectAsStateWithLifecycle()
                    val favTracks = (favsUi as? UiState.Data)?.value?.tracks.orEmpty()
                    val cached by vm.cached.collectAsStateWithLifecycle()
                    val favCovers = remember(favTracks) { favTracks.map { it.coverArt } }
                    val cachedCovers = remember(cached) { cached.map { it.coverArt } }
                    when (val s = ui) {
                        is UiState.Loading -> com.feishin.mobile.ui.LoadingBox()
                        is UiState.Error -> ErrorState(s.message, vm::refresh)
                        is UiState.Empty, is UiState.Data -> {
                            val playlists = (s as? UiState.Data)?.value.orEmpty()
                            val sourceFiltered = remember(playlists, sourceFilter, profiles, localPlaylistSources) {
                                filterPlaylistsBySource(
                                    playlists = playlists,
                                    sourceFilter = sourceFilter,
                                    profiles = profiles,
                                    localPlaylistSourceMap = localPlaylistSources,
                                )
                            }
                            val shown = remember(sourceFiltered, query) {
                                com.feishin.mobile.core.common.LibraryOrdering.filterPlaylists(sourceFiltered, query)
                            }
                            PlaylistsContent(
                                shown = shown,
                                favCount = favTracks.size,
                                favCovers = favCovers,
                                cachedCount = cached.size,
                                cachedCovers = cachedCovers,
                                query = query,
                                grid = grid,
                                repo = repo,
                                onPlaylist = onPlaylist,
                            )
                        }
                    }
                }
                LibraryTab.FAVORITES -> {
                    val ui by vm.favs.collectAsStateWithLifecycle()
                    when (val s = ui) {
                        is UiState.Loading -> com.feishin.mobile.ui.LoadingBox()
                        is UiState.Error -> ErrorState(s.message, vm::refresh)
                        is UiState.Empty -> EmptyState("Nothing starred yet")
                        is UiState.Data -> {
                            val rawFavs = s.value
                            val favs = remember(rawFavs) {
                                rawFavs.copy(
                                    tracks = rawFavs.tracks.distinctBy { it.id },
                                    albums = rawFavs.albums.distinctBy { it.id },
                                    artists = rawFavs.artists.distinctBy { it.id },
                                )
                            }
                            if (grid) {
                                LazyVerticalGrid(
                                    GridCells.Fixed(2), Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current),
                                ) {
                                    if (favs.tracks.isNotEmpty()) {
                                        item(span = { GridItemSpan(2) }) { SectionHeader(title = "Songs") }
                                        items(favs.tracks, key = { "so${it.id}" }) { song ->
                                            SongGridCell(
                                                song = song, artUrl = repo.coverArtUrl(song.coverArt, 300),
                                                onClick = { player.playAll(favs.tracks, favs.tracks.indexOf(song), source = "Favorites") },
                                                onActions = { onActions(ActionTarget.Track(song)) },
                                            )
                                        }
                                    }
                                    if (favs.albums.isNotEmpty()) {
                                        item(span = { GridItemSpan(2) }) { SectionHeader(title = "Albums") }
                                        items(favs.albums, key = { "al${it.id}" }) { a ->
                                            AlbumCard(a, repo.coverArtUrl(a.coverArt, 300), onClick = { onAlbum(a.id) }, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    if (favs.artists.isNotEmpty()) {
                                        item(span = { GridItemSpan(2) }) { SectionHeader(title = "Artists") }
                                        items(favs.artists, key = { "ar${it.id}" }) { a ->
                                            ArtistPhotoCard(a, photoUrl = vm.artistPhotoUrl(a), repo = repo, onClick = { onArtist(a.id) })
                                            LaunchedEffect(a.id) { vm.prefetchArtistPhoto(a) }
                                        }
                                    }
                                }
                            } else {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current)) {
                                if (favs.tracks.isNotEmpty()) {
                                    item(key = "fav-songs") {
                                        FavoriteSongsRow(
                                            count = favs.tracks.size,
                                            covers = favs.tracks.map { it.coverArt },
                                            repo = repo,
                                            onClick = { onPlaylist(FAVORITE_SONGS_PLAYLIST_ID) },
                                        )
                                    }
                                }
                                if (favs.albums.isNotEmpty()) {
                                    item { SectionHeader(title = "Albums") }
                                    items(favs.albums, key = { "al${it.id}" }) { a ->
                                        AlbumCard(a, repo.coverArtUrl(a.coverArt, 300), onClick = { onAlbum(a.id) }, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                if (favs.tracks.isNotEmpty()) {
                                    item { SectionHeader(title = "Songs") }
                                    items(favs.tracks, key = { "so${it.id}" }) { song ->
                                        TrackRow(
                                            track = song, artUrl = repo.coverArtUrl(song.coverArt, 128),
                                            onClick = { player.playAll(favs.tracks, favs.tracks.indexOf(song), source = "Favorites") },
                                            onActions = { onActions(ActionTarget.Track(song)) },
                                            onArtist = { id -> onArtist(id) },
                                            isCurrent = song.id == nowPlaying?.id, isPlaying = isPlaying,
                                        )
                                    }
                                }
                                if (favs.artists.isNotEmpty()) {
                                        item { SectionHeader(title = "Artists") }
                                        items(favs.artists, key = { "ar${it.id}" }) { a ->
                                            androidx.compose.foundation.layout.Row(
                                                Modifier.fillMaxWidth()
                                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                                    .clickable(onClick = { onArtist(a.id) })
                                                    .padding(16.dp, 8.dp),
                                            ) {
                                                Text(a.name)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.DOWNLOADS -> {
                    DownloadsTab(
                        vm = vm,
                        player = player,
                        downloads = downloads,
                        repo = repo,
                        grid = grid,
                        onManage = onOpenDownloads,
                        onActions = onActions,
                    )
                }
            }
        }
    }
}
        }
    }

    if (showViewMySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val selectFilter: (String) -> Unit = { key ->
            vm.setLibrarySourceFilter(key)
            scope.launch { sheetState.hide() }.invokeOnCompletion { showViewMySheet = false }
        }
        val degradedIds = remember(healthState.profiles) {
            healthState.profiles.filterValues { it.degraded }.keys
        }
        val filterModel = remember(profiles, showDeviceFiles, degradedIds) {
            buildViewMyFilterModel(
                profiles = profiles,
                showDeviceFiles = showDeviceFiles,
                degradedProfileIds = degradedIds,
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showViewMySheet = false },
            sheetState = sheetState,
            containerColor = VusicColors.SurfaceHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    "View my",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                ViewMySourceRow(
                    title = "All sources",
                    subtitle = filterModel.allSubtitle,
                    selected = !isDeviceMode && sourceFilter.equals("ALL", ignoreCase = true),
                    onClick = { selectFilter("ALL") },
                )

                filterModel.typeFilters.forEach { typeFilter ->
                    Spacer(Modifier.height(6.dp))
                    ViewMySourceRow(
                        title = typeFilter.label,
                        subtitle = "${typeFilter.count} ${if (typeFilter.count == 1) "server" else "servers"}",
                        selected = !isDeviceMode && sourceFilter.equals(typeFilter.key, ignoreCase = true),
                        onClick = { selectFilter(typeFilter.key) },
                    )
                }

                filterModel.profileFilters.forEach { profileFilter ->
                    Spacer(Modifier.height(6.dp))
                    val isSelected = !isDeviceMode && (
                        sourceFilter.equals(profileFilter.key, ignoreCase = true) ||
                            sourceFilter == profileFilter.id
                        )
                    ViewMySourceRow(
                        title = profileFilter.name,
                        subtitle = profileFilter.subtitle,
                        selected = isSelected,
                        onClick = { selectFilter(profileFilter.key) },
                    )
                }

                if (filterModel.showDeviceFiles) {
                    Spacer(Modifier.height(6.dp))
                    ViewMySourceRow(
                        title = "Device files",
                        subtitle = "Music stored on this device",
                        selected = isDeviceMode,
                        onClick = { selectFilter("DEVICE") },
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewMySourceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) VusicColors.Accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VusicColors.SecondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Active",
                tint = VusicColors.Accent,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Downloaded music: totals, then the songs. */
@Composable
private fun DownloadsTab(
    vm: LibraryViewModel,
    player: PlayerManager,
    downloads: com.feishin.mobile.data.download.DownloadRepository,
    repo: MusicDataRepository,
    grid: Boolean,
    onManage: () -> Unit,
    onActions: (ActionTarget) -> Unit,
    onRemove: ((String) -> Unit)? = null,
) {
    val all by downloads.downloads.collectAsStateWithLifecycle(initialValue = emptyList())
    val queries by vm.queries.collectAsStateWithLifecycle()
    val sorts by vm.sorts.collectAsStateWithLifecycle()
    val query = queries[LibraryTab.DOWNLOADS].orEmpty()
    val sort = sorts[LibraryTab.DOWNLOADS] ?: com.feishin.mobile.core.common.LibrarySorts.default(LibraryTab.DOWNLOADS.name)
    val nowPlaying by player.current.collectAsStateWithLifecycle()
    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()

    val done = all.filter { it.statusEnum == com.feishin.mobile.data.db.DownloadStatus.COMPLETED }
    if (done.isEmpty()) {
        EmptyState("Nothing downloaded yet. Use the download button on a song, album or playlist.")
        return
    }
    val filtered = sortDownloads(filterDownloads(done, query), sort)
    if (filtered.isEmpty()) {
        EmptyState("No songs match \"$query\"")
        return
    }
    val fullSortedTracks = remember(done, sort) {
        sortDownloads(done, sort).map { it.toDomainTrack() }
    }
    val total = filtered.fold(0L) { acc, e -> acc + e.sizeBytes }
    if (grid) {
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current),
        ) {
            item(span = { GridItemSpan(2) }) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${filtered.size} songs", style = MaterialTheme.typography.titleMedium)
                        Text(
                            com.feishin.mobile.core.common.CacheSizePolicy.human(total),
                            style = MaterialTheme.typography.bodySmall,
                            color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
                        )
                    }
                    com.feishin.mobile.ui.settings.SettingsActionButton(label = "Manage", onClick = onManage)
                }
            }
            itemsIndexed(filtered, key = { _, entity -> entity.songId }, contentType = { _, _ -> "item" }) { _, entity ->
                val track = entity.toDomainTrack()
                SongGridCell(
                    song = track,
                    artUrl = repo.coverArtUrl(entity.coverArt, 300),
                    onClick = {
                        val ctx = QueueContextResolver.resolvePlayContext(fullSortedTracks, track)
                        player.playAll(ctx.tracks, startIndex = ctx.startIndex, source = "Downloads")
                    },
                    onActions = { onActions(ActionTarget.Track(track)) },
                )
            }
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${filtered.size} songs", style = MaterialTheme.typography.titleMedium)
                    Text(
                        com.feishin.mobile.core.common.CacheSizePolicy.human(total),
                        style = MaterialTheme.typography.bodySmall,
                        color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
                    )
                }
                com.feishin.mobile.ui.settings.SettingsActionButton(label = "Manage", onClick = onManage)
            }
        }
        itemsIndexed(filtered, key = { _, entity -> entity.songId }, contentType = { _, _ -> "item" }) { _, entity ->
            val track = entity.toDomainTrack()
            TrackRow(
                track = track,
                artUrl = repo.coverArtUrl(entity.coverArt, 128),
                onClick = {
                    val ctx = QueueContextResolver.resolvePlayContext(fullSortedTracks, track)
                    player.playAll(ctx.tracks, startIndex = ctx.startIndex, source = "Downloads")
                },
                onActions = { onActions(ActionTarget.Track(track)) },
                downloadState = entity,
                isCurrent = entity.songId == nowPlaying?.id,
                isPlaying = isPlaying,
            )
        }
    }
}

internal fun filterDownloads(
    list: List<com.feishin.mobile.data.db.DownloadEntity>,
    query: String,
): List<com.feishin.mobile.data.db.DownloadEntity> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return list
    return list.filter {
        it.title.lowercase().contains(q) ||
            it.artist.lowercase().contains(q) ||
            it.album.lowercase().contains(q)
    }
}

internal fun sortDownloads(
    list: List<com.feishin.mobile.data.db.DownloadEntity>,
    choice: com.feishin.mobile.core.common.SortChoice,
): List<com.feishin.mobile.data.db.DownloadEntity> {
    val effectiveChoice = com.feishin.mobile.core.common.LibrarySorts.migrate("DOWNLOADS", choice)
    val by: Comparator<com.feishin.mobile.data.db.DownloadEntity> = when (effectiveChoice.option) {
        "artist" -> compareBy({ it.artist.lowercase() }, { it.title.lowercase() })
        "date_added" -> compareBy { it.completedAt ?: it.enqueuedAt }
        "duration" -> compareBy { it.durationSec }
        else -> compareBy { it.title.lowercase() }
    }
    val sorted = list.sortedWith(by)
    return if (effectiveChoice.ascending) sorted else sorted.reversed()
}

/** A stored download as a playable domain track (used by the Downloads tab). */
internal fun com.feishin.mobile.data.db.DownloadEntity.toDomainTrack() =
    com.feishin.mobile.domain.model.Track(
        id = songId,
        title = title,
        album = album,
        albumId = albumId,
        artist = artist,
        artistId = artistId,
        coverArt = coverArt,
        durationSec = durationSec,
        trackNo = trackNo,
        year = year,
        genre = genre,
        suffix = suffix,
        starred = false,
        path = path,
        replayGainTrack = replayGainTrack,
        replayGainAlbum = replayGainAlbum,
        replayGainPeak = replayGainPeak,
    )

/**
 * Pinned "Favorite songs" row: heart-on-gradient cover, or a collage of the
 * latest favorites. Opens the built-in collection page.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongGridCell(
    song: com.feishin.mobile.domain.model.Track,
    artUrl: String?,
    onClick: () -> Unit,
    onActions: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .combinedClickable(onClick = onClick, onLongClick = onActions)
            .padding(4.dp),
    ) {
        CoverImage(artUrl, song.title, modifier = Modifier.fillMaxWidth().aspectRatio(1f), roundedDp = 8.dp)
        Text(
            song.title, style = MaterialTheme.typography.bodyMedium,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Text(
            song.artist, style = MaterialTheme.typography.bodySmall,
            color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 2-column grid cell for a playlist: collage/cover, name, song count. */
@Composable
private fun PlaylistGridCell(
    name: String,
    count: String,
    cover: PlaylistCover,
    repo: MusicDataRepository,
    onClick: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        PlaylistCoverArt(
            cover = cover,
            resolver = { id -> repo.coverArtUrl(id, 300) },
            contentDescription = name,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            roundedDp = 8.dp,
        )
        Text(
            name, style = MaterialTheme.typography.bodyMedium,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Text(
            count, style = MaterialTheme.typography.bodySmall,
            color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
@Composable
private fun FavoriteSongsRow(
    count: Int,
    covers: List<String?>,
    repo: MusicDataRepository,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistCoverArt(
            cover = PlaylistCover.Favorites(covers.filterNotNull().distinct().take(4)),
            resolver = { id -> repo.coverArtUrl(id, 128) },
            contentDescription = "Favorite songs",
            modifier = Modifier.size(56.dp),
            roundedDp = 4.dp,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("Favorite songs", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(
                "$count songs",
                style = MaterialTheme.typography.bodySmall,
                color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
            )
        }
    }
}

/**
 * Shared playlists body for both [UiState.Empty] and [UiState.Data]: keeps built-in
 * Favorite/Cached collections pinned in either grid or list mode and shows an empty hint below.
 */
@Composable
internal fun PlaylistsContent(
    shown: List<Playlist>,
    favCount: Int,
    favCovers: List<String?>,
    cachedCount: Int,
    cachedCovers: List<String?>,
    query: String,
    grid: Boolean,
    repo: MusicDataRepository,
    onPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trimmedQuery = query.trim()
    val emptyHint = if (trimmedQuery.isEmpty()) {
        "No playlists yet"
    } else {
        val displayQuery = if (trimmedQuery.length > 48) "${trimmedQuery.take(48)}…" else trimmedQuery
        "No playlists match \"$displayQuery\""
    }
    if (grid) {
        LazyVerticalGrid(
            GridCells.Fixed(2),
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, VusicSpacing.ContentBottom + LocalMiniClearance.current),
        ) {
            item(key = "favorites") {
                PlaylistGridCell(
                    name = "Favorite songs",
                    count = "$favCount songs",
                    cover = PlaylistCover.Favorites(favCovers.filterNotNull().distinct().take(4)),
                    repo = repo,
                    onClick = { onPlaylist(FAVORITE_SONGS_PLAYLIST_ID) },
                )
            }
            item(key = "cached") {
                PlaylistGridCell(
                    name = "Cached",
                    count = "$cachedCount songs",
                    cover = PlaylistCover.select(null, cachedCovers),
                    repo = repo,
                    onClick = { onPlaylist(CACHED_SONGS_PLAYLIST_ID) },
                )
            }
            if (shown.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(emptyHint)
                }
            }
            items(shown, key = { it.id }, contentType = { "item" }) { p ->
                PlaylistGridCell(
                    name = p.name,
                    count = "${p.songCount} songs",
                    cover = PlaylistCover.select(p.coverArt, emptyList()),
                    repo = repo,
                    onClick = { onPlaylist(p.id) },
                )
            }
        }
    } else {
        LazyColumn(
            modifier.fillMaxSize(),
            state = rememberSavableListState(),
            contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
        ) {
            // Built-in collections stay pinned above server playlists.
            item(key = "favorites") {
                FavoriteSongsRow(
                    count = favCount,
                    covers = favCovers,
                    repo = repo,
                    onClick = { onPlaylist(FAVORITE_SONGS_PLAYLIST_ID) },
                )
            }
            item(key = "cached") {
                CachedSongsRow(
                    count = cachedCount,
                    covers = cachedCovers,
                    repo = repo,
                    onClick = { onPlaylist(CACHED_SONGS_PLAYLIST_ID) },
                )
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    EmptyState(emptyHint)
                }
            }
            items(shown, key = { it.id }, contentType = { "item" }) { p ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .clickable(onClick = { onPlaylist(p.id) })
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaylistCoverArt(
                        cover = PlaylistCover.select(p.coverArt, emptyList()),
                        resolver = { id -> repo.coverArtUrl(id, 128) },
                        contentDescription = p.name,
                        modifier = Modifier.size(56.dp),
                        roundedDp = 4.dp,
                    )
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            "${p.songCount} songs",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.feishin.mobile.ui.theme.VusicColors.SecondaryText,
                        )
                    }
                }
            }
        }
    }
}

internal const val LIBRARY_PTR_INDICATOR_TAG = "library_ptr_indicator"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryPullToRefresh(
    vm: LibraryViewModel,
    tab: LibraryTab,
    content: @Composable () -> Unit,
) {
    if (tab == LibraryTab.DOWNLOADS) {
        content()
        return
    }
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val favs by vm.favs.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val tabRefreshing = when (tab) {
        LibraryTab.ALBUMS -> albums is UiState.Loading
        LibraryTab.ARTISTS -> artists is UiState.Loading
        LibraryTab.SONGS -> songs is UiState.Loading
        LibraryTab.PLAYLISTS -> playlists is UiState.Loading
        LibraryTab.FAVORITES -> favs is UiState.Loading
        LibraryTab.DOWNLOADS -> false
    }
    // Cache hits never show Loading, so a background refresh needs its own
    // signal. It is the same small pull indicator, never a full-screen spinner.
    val networkRefreshing by vm.refreshing.collectAsStateWithLifecycle()
    val failed by vm.refreshFailed.collectAsStateWithLifecycle()
    LibraryPullToRefreshContent(
        tab = tab,
        isRefreshing = tabRefreshing || networkRefreshing,
        refreshFailed = failed,
        onRefresh = { vm.refresh() },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryPullToRefreshContent(
    tab: LibraryTab,
    isRefreshing: Boolean,
    refreshFailed: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (tab == LibraryTab.DOWNLOADS) {
        content()
        return
    }
    key(tab) {
        val state = rememberPullToRefreshState()
        LaunchedEffect(isRefreshing) {
            if (!isRefreshing) {
                state.animateToHidden()
            }
        }
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = state,
            modifier = modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = state,
                    isRefreshing = isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .testTag(LIBRARY_PTR_INDICATOR_TAG),
                )
            },
        ) {
            Box(Modifier.fillMaxSize()) {
                content()
                // At most one small line, and it takes itself away: a failed
                // refresh keeps the old list on screen.
                AnimatedVisibility(
                    visible = refreshFailed,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                ) {
                    Text(
                        "Couldn't refresh",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
