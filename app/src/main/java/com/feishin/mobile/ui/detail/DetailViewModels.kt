package com.feishin.mobile.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.feishin.mobile.domain.model.AlbumDetail
import com.feishin.mobile.domain.model.ArtistDetail
import com.feishin.mobile.domain.model.ArtistInfo
import com.feishin.mobile.domain.model.PlaylistDetail
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.MusicDataRepository
import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.common.UiState
import com.feishin.mobile.data.favorites.FAVORITE_SONGS_PLAYLIST_ID
import com.feishin.mobile.data.cache.LibraryRefresh
import com.feishin.mobile.data.cache.MetadataCacheKeys
import com.feishin.mobile.data.cache.toTrack
import com.feishin.mobile.data.favorites.PlaylistEvent
import com.feishin.mobile.data.favorites.PlaylistEvents
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AlbumDetailViewModel @Inject constructor(
    private val repo: MusicDataRepository,
    private val playlistEvents: PlaylistEvents,
    private val libraryRefresh: LibraryRefresh,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val id: String = savedStateHandle.get<String>("id") ?: ""
    val nameHint: String = savedStateHandle.get<String>("name").orEmpty()
    val artistHint: String = savedStateHandle.get<String>("artist").orEmpty()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    private val _ui = MutableStateFlow<UiState<AlbumDetail>>(UiState.Loading)
    val ui: StateFlow<UiState<AlbumDetail>> = _ui.asStateFlow()

    init {
        refresh()
        // A background revalidation landed for this album: swap it in, keeping
        // the page (and its scroll position) on screen the whole time.
        viewModelScope.launch {
            libraryRefresh.refreshed.collect { key ->
                if (key == MetadataCacheKeys.album(id)) refresh()
            }
        }
        viewModelScope.launch {
            playlistEvents.events.collect { e ->
                if (e is PlaylistEvent.TrackDurationUpdated) {
                    val cur = (_ui.value as? UiState.Data)?.value ?: return@collect
                    var changed = false
                    val patched = cur.tracks.map { t ->
                        if (t.id == e.songId && t.durationSec <= 0) {
                            changed = true
                            t.copy(durationSec = e.durationSec)
                        } else {
                            t
                        }
                    }
                    if (changed) {
                        _ui.value = UiState.Data(cur.copy(tracks = patched, durationSec = patched.sumOf { it.durationSec }))
                    }
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val previous = (_ui.value as? UiState.Data)?.value
            _refreshing.value = true
            if (previous == null) _ui.value = UiState.Loading
            val result = if (repo is com.feishin.mobile.data.repo.FederatedMusicRepository) {
                repo.album(id, nameHint = nameHint, artistHint = artistHint)
            } else {
                repo.album(id)
            }
            _ui.value = when (result) {
                is Result.Ok -> UiState.Data(result.value)
                is Result.Err -> if (previous != null) UiState.Data(previous) else UiState.Error(result.message)
            }
            _refreshing.value = false
        }
    }

    /** Optimistic star toggle: flips UI immediately, rolls back on failure. */
    fun toggleStar(starred: Boolean) {
        val current = (_ui.value as? UiState.Data)?.value ?: return
        _ui.value = UiState.Data(current.copy(starred = !starred))
        viewModelScope.launch {
            when (repo.starAlbum(id, !starred)) {
                is Result.Ok -> playlistEvents.emit(PlaylistEvent.FavoritesChanged)
                is Result.Err -> _ui.value = UiState.Data(current)
            }
        }
    }
}

@HiltViewModel
class ArtistDetailViewModel @Inject constructor(
    private val repo: MusicDataRepository,
    private val playlistEvents: PlaylistEvents,
    private val libraryRefresh: LibraryRefresh,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val id: String = savedStateHandle.get<String>("id") ?: ""
    val nameHint: String = savedStateHandle.get<String>("name").orEmpty()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    private val _ui = MutableStateFlow<UiState<ArtistDetail>>(UiState.Loading)
    val ui: StateFlow<UiState<ArtistDetail>> = _ui.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            libraryRefresh.refreshed.collect { key ->
                if (key == MetadataCacheKeys.artist(id)) refresh()
            }
        }
        viewModelScope.launch {
            playlistEvents.events.collect { e ->
                if (e is PlaylistEvent.TrackDurationUpdated) {
                    val cur = (_topSongs.value as? UiState.Data)?.value ?: return@collect
                    var changed = false
                    val patched = cur.map { t ->
                        if (t.id == e.songId && t.durationSec <= 0) {
                            changed = true
                            t.copy(durationSec = e.durationSec)
                        } else {
                            t
                        }
                    }
                    if (changed) _topSongs.value = UiState.Data(patched)
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val previous = (_ui.value as? UiState.Data)?.value
            _refreshing.value = true
            if (previous == null) _ui.value = UiState.Loading
            val result = if (repo is com.feishin.mobile.data.repo.FederatedMusicRepository) {
                repo.artist(id, nameHint = nameHint)
            } else {
                repo.artist(id)
            }
            _ui.value = when (result) {
                is Result.Ok -> UiState.Data(result.value)
                is Result.Err -> if (previous != null) UiState.Data(previous) else UiState.Error(result.message)
            }
            _refreshing.value = false
        }
    }

    /** Optimistic star toggle: flips UI immediately, rolls back on failure. */
    fun toggleStar(starred: Boolean) {
        val current = (_ui.value as? UiState.Data)?.value ?: return
        _ui.value = UiState.Data(current.copy(starred = !starred))
        viewModelScope.launch {
            when (repo.starArtist(id, !starred)) {
                is Result.Ok -> playlistEvents.emit(PlaylistEvent.FavoritesChanged)
                is Result.Err -> _ui.value = UiState.Data(current)
            }
        }
    }

    private val _info = MutableStateFlow<ArtistInfo?>(null)
    val info: StateFlow<ArtistInfo?> = _info.asStateFlow()

    private val _topSongs = MutableStateFlow<UiState<List<Track>>>(UiState.Loading)
    val topSongs: StateFlow<UiState<List<Track>>> = _topSongs.asStateFlow()

    fun loadExtras(artistName: String) {
        viewModelScope.launch {
            _info.value = (repo.artistInfo(id) as? Result.Ok)?.value
            _topSongs.value = when (val r = repo.topSongs(artistName, 10, GlobalId.profileIdOrNull(id))) {
                is Result.Ok -> if (r.value.isEmpty()) UiState.Empty else UiState.Data(r.value)
                is Result.Err -> UiState.Empty
            }
        }
    }
}

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val repo: MusicDataRepository,
    private val playlistEvents: PlaylistEvents,
    private val cachedTracks: com.feishin.mobile.data.cache.CachedTrackStore,
    private val settings: com.feishin.mobile.data.settings.SettingsStore,
    private val libraryRefresh: LibraryRefresh,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val id: String = savedStateHandle.get<String>("id") ?: ""
    /** The built-in Favorite songs collection is virtual: no delete/rename. */
    val isVirtualFavorites: Boolean = id == FAVORITE_SONGS_PLAYLIST_ID
    /** The built-in Cached collection is virtual: no delete/rename/remove. */
    val isVirtualCached: Boolean = id == com.feishin.mobile.data.cache.CACHED_SONGS_PLAYLIST_ID
    /** Local cross-server or imported `.m3u` playlist (`local_pl:*`). */
    val isLocalPlaylist: Boolean = com.feishin.mobile.data.playlist.LocalPlaylistRepository.isLocalPlaylist(id)
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    private val _ui = MutableStateFlow<UiState<PlaylistDetail>>(UiState.Loading)
    val ui: StateFlow<UiState<PlaylistDetail>> = _ui.asStateFlow()

    // ---- view-only ordering (P8-E) ----------------------------------------
    // The sort is remembered per playlist; the query is deliberately not
    // persisted so a filtered view never looks stale on re-entry.
    private val _sort = MutableStateFlow(com.feishin.mobile.core.common.PlaylistOrdering.DEFAULT)
    val sort: StateFlow<com.feishin.mobile.core.common.PlaylistSort> = _sort.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    init {
        refresh()
        // Cache-first page: when the stored copy is revalidated, read it back
        // instead of leaving a stale list up for the whole visit.
        viewModelScope.launch {
            libraryRefresh.refreshed.collect { key ->
                val mine = when {
                    isVirtualFavorites -> MetadataCacheKeys.STARRED
                    isVirtualCached -> null
                    else -> MetadataCacheKeys.playlist(id)
                }
                if (key == mine) refresh()
            }
        }
        viewModelScope.launch {
            settings.playlistSortFlow(id).collect { _sort.value = it }
        }
        // Added tracks refresh this playlist's cover; star changes re-sync
        // the Favorite songs collection.
        viewModelScope.launch {
            playlistEvents.events.collect { e ->
                when (e) {
                    is PlaylistEvent.TracksAdded -> if (e.playlistId == id) {
                        // The change is already on the server: do not read the
                        // pre-edit payload back from the cache.
                        libraryRefresh.invalidate(MetadataCacheKeys.playlist(id))
                        refresh()
                    }
                    is PlaylistEvent.FavoritesChanged -> if (isVirtualFavorites) {
                        libraryRefresh.invalidate(MetadataCacheKeys.STARRED)
                        refresh()
                    }
                    is PlaylistEvent.TrackDurationUpdated -> {
                        val cur = (_ui.value as? UiState.Data)?.value ?: return@collect
                        var changed = false
                        val patched = cur.tracks.map { t ->
                            if (t.id == e.songId && t.durationSec <= 0) {
                                changed = true
                                t.copy(durationSec = e.durationSec)
                            } else {
                                t
                            }
                        }
                        if (changed) {
                            _ui.value = UiState.Data(cur.copy(tracks = patched, durationSec = patched.sumOf { it.durationSec }))
                        }
                    }
                }
            }
        }
    }

    /** "Clear cache" from the Cached collection menu. */
    fun clearCachedCollection(onDone: () -> Unit = {}) {
        if (!isVirtualCached) return
        viewModelScope.launch {
            cachedTracks.clearSongCache()
            refresh()
            onDone()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val previous = (_ui.value as? UiState.Data)?.value
            _refreshing.value = true
            if (previous == null) _ui.value = UiState.Loading
            _ui.value = if (isVirtualCached) {
                // Drop rows the LRU evictor already removed, then list newest first.
                cachedTracks.pruneEvicted()
                val tracks = cachedTracks.all().map { it.toTrack() }
                if (tracks.isEmpty()) UiState.Empty
                else UiState.Data(
                    PlaylistDetail(
                        id = com.feishin.mobile.data.cache.CACHED_SONGS_PLAYLIST_ID,
                        name = "Cached",
                        songCount = tracks.size,
                        durationSec = tracks.sumOf { it.durationSec },
                        tracks = tracks,
                    ),
                )
            } else if (isVirtualFavorites) {
                when (val r = repo.starred()) {
                    is Result.Ok -> {
                        val tracks = r.value.tracks
                        if (tracks.isEmpty()) UiState.Empty
                        else UiState.Data(
                            PlaylistDetail(
                                id = FAVORITE_SONGS_PLAYLIST_ID,
                                name = "Favorite songs",
                                songCount = tracks.size,
                                durationSec = tracks.sumOf { it.durationSec },
                                tracks = tracks,
                            ),
                        )
                    }
                    is Result.Err -> if (previous != null) UiState.Data(previous) else UiState.Error(r.message)
                }
            } else {
                when (val r = repo.playlist(id)) {
                    is Result.Ok -> UiState.Data(r.value)
                    is Result.Err -> if (previous != null) UiState.Data(previous) else UiState.Error(r.message)
                }
            }
            _refreshing.value = false
        }
    }

    /**
     * Remove by SOURCE INDEX, never by the row the user saw and never by
     * track id.
     *
     * Navidrome removes playlist entries by server position, so the source
     * index is the only thing that identifies the right entry: a playlist may
     * legitimately hold the same song twice, and looking the row up by id
     * would delete the first copy instead of the one tapped. The caller maps
     * the row back through the visible -> source table, so a removal stays
     * correct under any sort or filter.
     */
    fun removeAt(sourceIndex: Int) {
        if (isVirtualFavorites || isVirtualCached) return
        val tracks = (_ui.value as? UiState.Data)?.value?.tracks ?: return
        if (sourceIndex !in tracks.indices) return
        viewModelScope.launch {
            // `sourceIndex` is always the STORED position (the caller maps a
            // visible row back through the visible->source table), so a removal
            // under a sort or filter still hits the entry the user pointed at.
            val entryIds = listOfNotNull(tracks[sourceIndex].playlistItemId)
            repo.removeFromPlaylist(id, listOf(sourceIndex), entryIds)
            // Optimistic: the row is gone from the server, so the cached copy
            // must not be served back over it.
            libraryRefresh.invalidate(MetadataCacheKeys.playlist(id))
            refresh()
        }
    }

    /** Sets key and direction outright, for the sort sheet (see [setSort]). */
    fun setSort(key: com.feishin.mobile.core.common.PlaylistSortKey, descending: Boolean) {
        val next = com.feishin.mobile.core.common.PlaylistSort(key, descending)
        if (next == _sort.value) return
        _sort.value = next
        viewModelScope.launch { settings.setPlaylistSort(id, next) }
    }

    fun setQuery(q: String) {
        _query.value = q
    }

    /** Remote tracks eligible for offline download (skips `local:` device files). */
    fun downloadableTracks(): List<Track> =
        (_ui.value as? UiState.Data)?.value?.tracks
            ?.filter { !it.id.startsWith("local:") && it.localUri == null }
            .orEmpty()

    fun delete(onDone: () -> Unit) {
        if (isVirtualFavorites || isVirtualCached) return
        viewModelScope.launch {
            repo.deletePlaylist(id)
            onDone()
        }
    }
}
