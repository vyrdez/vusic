package com.feishin.mobile.data.repo

import com.feishin.mobile.core.common.CrashGuard
import com.feishin.mobile.core.common.FederatedDeduplicator
import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.SyncedLyrics
import com.feishin.mobile.data.auth.ProfileStore
import com.feishin.mobile.data.backend.BackendClientFactory
import com.feishin.mobile.data.backend.DriveLibraryIndexer
import com.feishin.mobile.data.backend.GoogleDriveBackend
import com.feishin.mobile.data.backend.JellyfinBackend
import com.feishin.mobile.data.backend.SubsonicBackend
import com.feishin.mobile.data.cache.CACHED_SONGS_PLAYLIST_ID
import com.feishin.mobile.data.cache.CachedTrackStore
import com.feishin.mobile.data.cache.LibraryRefresh
import com.feishin.mobile.data.cache.MetadataCache
import com.feishin.mobile.data.cache.MetadataCacheKeys
import com.feishin.mobile.data.cache.toTrack
import com.feishin.mobile.data.db.DownloadDao
import com.feishin.mobile.data.db.DriveTrackDao
import com.feishin.mobile.data.db.LocalFavoriteDao
import com.feishin.mobile.data.db.LocalPlaylistDao
import com.feishin.mobile.data.download.OfflineSyncStore
import com.feishin.mobile.data.favorites.FAVORITE_SONGS_PLAYLIST_ID
import com.feishin.mobile.data.favorites.PlaylistEvent
import com.feishin.mobile.data.favorites.PlaylistEvents
import com.feishin.mobile.data.network.NetworkMonitor
import com.feishin.mobile.data.playlist.LocalPlaylistRepository
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.Album
import com.feishin.mobile.domain.model.AlbumDetail
import com.feishin.mobile.domain.model.Artist
import com.feishin.mobile.domain.model.ArtistDetail
import com.feishin.mobile.domain.model.ArtistInfo
import com.feishin.mobile.domain.model.BackendCapabilities
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.Genre
import com.feishin.mobile.domain.model.Playlist
import com.feishin.mobile.domain.model.PlaylistDetail
import com.feishin.mobile.domain.model.SearchResults
import com.feishin.mobile.domain.model.ServerInfo
import com.feishin.mobile.domain.model.ServerProfile
import com.feishin.mobile.domain.model.StarredCollection
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.BackendRegistry
import com.feishin.mobile.domain.repo.FederatedHealthState
import com.feishin.mobile.domain.repo.MusicBackend
import com.feishin.mobile.domain.repo.MusicDataRepository
import com.feishin.mobile.domain.repo.ProfileHealth
import com.feishin.mobile.domain.repo.ScanStatus
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Multi-backend federated [MusicDataRepository] and [BackendRegistry].
 *
 * Maintains a live map of [MusicBackend] instances synchronized with [ProfileStore.profiles],
 * dispatches single-entity operations directly by [GlobalId], and fans out collection/search
 * reads concurrently under `supervisorScope` with per-backend timeout isolation, stale-cache
 * fallback, health tracking, and deterministic [FederatedDeduplicator] merging.
 */
@Singleton
class FederatedMusicRepository internal constructor(
    private val profilesFlow: StateFlow<List<ServerProfile>>,
    private val backendFactory: (ServerProfile, CoroutineScope) -> MusicBackend,
    private val settingsProvider: suspend () -> SettingsStore.Settings,
    private val refresh: LibraryRefresh,
    private val cachedTracks: dagger.Lazy<CachedTrackStore>? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CrashGuard.handler),
    private val profilePreloader: (suspend () -> Unit)? = null,
    private val localPlaylists: LocalPlaylistRepository? = null,
    private val playlistEvents: dagger.Lazy<PlaylistEvents>? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val cache: MetadataCache? = null,
    private val downloadDao: DownloadDao? = null,
    private val localPlaylistDao: LocalPlaylistDao? = null,
    private val json: Json? = null,
) : MusicDataRepository, BackendRegistry {

    @Inject
    constructor(
        profileStore: ProfileStore,
        clientFactory: BackendClientFactory,
        cache: MetadataCache,
        refresh: LibraryRefresh,
        network: NetworkMonitor,
        settings: SettingsStore,
        offlineSync: dagger.Lazy<OfflineSyncStore>,
        playlistEvents: dagger.Lazy<PlaylistEvents>,
        cachedTracks: dagger.Lazy<CachedTrackStore>,
        downloadDao: DownloadDao,
        driveTrackDao: DriveTrackDao,
        localFavoriteDao: LocalFavoriteDao,
        localPlaylistDao: LocalPlaylistDao,
        driveIndexer: DriveLibraryIndexer,
        localPlaylists: LocalPlaylistRepository,
        json: Json,
    ) : this(
        profilesFlow = profileStore.profiles,
        backendFactory = defaultBackendFactory(
            clientFactory = clientFactory,
            cache = cache,
            refresh = refresh,
            network = network,
            settings = settings,
            offlineSync = offlineSync,
            playlistEvents = playlistEvents,
            driveTrackDao = driveTrackDao,
            localFavoriteDao = localFavoriteDao,
            driveIndexer = driveIndexer,
            json = json,
        ),
        settingsProvider = defaultSettingsProvider(settings),
        refresh = refresh,
        cachedTracks = cachedTracks,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CrashGuard.handler),
        profilePreloader = profileStore::preloadIfNeeded,
        localPlaylists = localPlaylists,
        playlistEvents = playlistEvents,
        clock = System::currentTimeMillis,
        cache = cache,
        downloadDao = downloadDao,
        localPlaylistDao = localPlaylistDao,
        json = json,
    )

    private val registryLock = Any()
    @Volatile
    private var lastSyncedProfiles: List<ServerProfile>? = null
    @Volatile
    private var orderedBackends: List<MusicBackend> = emptyList()
    @Volatile
    private var backendMap: Map<String, MusicBackend> = emptyMap()
    private val liveEntries = LinkedHashMap<String, Pair<ServerProfile, MusicBackend>>()
    private val degradedUntilMs = ConcurrentHashMap<String, Long>()

    private val _healthState = MutableStateFlow(FederatedHealthState())
    override val healthState: StateFlow<FederatedHealthState> = _healthState.asStateFlow()

    init {
        if (profilePreloader == null) {
            syncBackends(profilesFlow.value)
        }
        scope.launch {
            ensureLoaded()
            profilesFlow.collect { list -> syncBackends(list) }
        }
    }

    private fun syncBackends(current: List<ServerProfile>) {
        if (lastSyncedProfiles === current) return
        val removedIds: Set<String>
        val clearedIds = ArrayList<String>()
        synchronized(registryLock) {
            if (lastSyncedProfiles === current) return
            val sorted = current.sortedWith(compareBy<ServerProfile> { it.priority }.thenBy { it.id })
            val nextIds = sorted.mapTo(HashSet(sorted.size)) { it.id }
            removedIds = liveEntries.keys.filterTo(HashSet()) { it !in nextIds }
            val nextEntries = LinkedHashMap<String, Pair<ServerProfile, MusicBackend>>(sorted.size)
            for (profile in sorted) {
                val existing = liveEntries[profile.id]
                val backend = if (existing != null && existing.first == profile) {
                    existing.second
                } else {
                    if (
                        existing != null &&
                        (
                            existing.first.credentials != profile.credentials ||
                                existing.first.url != profile.url ||
                                (!existing.first.enabled && profile.enabled)
                            )
                    ) {
                        clearedIds += profile.id
                    }
                    backendFactory(profile, scope)
                }
                nextEntries[profile.id] = profile to backend
            }
            liveEntries.clear()
            liveEntries.putAll(nextEntries)
            orderedBackends = nextEntries.values.map { it.second }
            backendMap = nextEntries.mapValues { it.value.second }
            lastSyncedProfiles = current
        }
        removedIds.forEach { degradedUntilMs.remove(it) }
        clearedIds.forEach { degradedUntilMs.remove(it) }
        if (removedIds.isNotEmpty()) {
            _healthState.update { state ->
                val remaining = state.profiles.filterKeys { it !in removedIds }
                if (remaining.size == state.profiles.size) state else FederatedHealthState(remaining)
            }
        }
    }

    private fun ensureSynced() {
        val current = profilesFlow.value
        if (lastSyncedProfiles !== current) {
            syncBackends(current)
        }
    }

    private suspend fun ensureLoaded() {
        profilePreloader?.invoke()
        ensureSynced()
    }

    override fun all(): List<MusicBackend> {
        ensureSynced()
        return orderedBackends
    }

    override fun enabled(): List<MusicBackend> {
        ensureSynced()
        return orderedBackends.filter { it.profile.enabled }
    }

    override fun get(profileId: String): MusicBackend? {
        ensureSynced()
        return backendMap[profileId]
    }

    override fun capabilitiesFor(id: String): BackendCapabilities {
        if (GlobalId.isDeviceLocal(id)) return BackendCapabilities.DEVICE_LOCAL
        val profileId = GlobalId.profileIdOrNull(id)
        if (profileId != null) {
            get(profileId)?.let { return it.capabilities }
        }
        return enabled().firstOrNull()?.capabilities ?: BackendCapabilities.forType(BackendType.NAVIDROME)
    }

    private fun resolveBackend(id: String): MusicBackend? {
        val parsed = GlobalId.parse(id)
        if (parsed != null) {
            return get(parsed.first)?.takeIf { it.profile.enabled }
        }
        if (GlobalId.isDeviceLocal(id) || GlobalId.isReserved(id)) return null
        val active = enabled()
        get("p1")?.takeIf { it.profile.enabled }?.let { return it }
        return if (active.size == 1) active.single() else null
    }

    private fun resolveAnyBackend(id: String): MusicBackend? {
        val parsed = GlobalId.parse(id)
        if (parsed != null) {
            return get(parsed.first)
        }
        if (GlobalId.isDeviceLocal(id) || GlobalId.isReserved(id)) return null
        val active = enabled()
        get("p1")?.takeIf { it.profile.enabled }?.let { return it }
        return if (active.size == 1) active.single() else all().firstOrNull()
    }

    private suspend fun readSettings(): SettingsStore.Settings =
        runCatching { settingsProvider() }.getOrElse { SettingsStore.Settings() }

    private fun isUnfilteredSource(settings: SettingsStore.Settings): Boolean {
        val filter = settings.librarySourceFilter.trim()
        return filter.isBlank() ||
            filter.equals(SOURCE_ALL, ignoreCase = true) ||
            filter.equals(SOURCE_DEVICE, ignoreCase = true)
    }

    /**
     * Resolves enabled backends matching [SettingsStore.Settings.librarySourceFilter].
     *
     * Treats `"DEVICE"` as `"ALL"` inside [FederatedMusicRepository] so Home, Search,
     * and Radio never blank out while the Library tab is viewing local device files.
     */
    private fun matchingBackends(settings: SettingsStore.Settings): List<MusicBackend> {
        val active = enabled()
        if (isUnfilteredSource(settings)) {
            return active
        }
        val filter = settings.librarySourceFilter.trim()
        if (filter.startsWith(PREFIX_TYPE, ignoreCase = true)) {
            val typeName = filter.substring(PREFIX_TYPE.length).trim()
            return active.filter { it.profile.type.name.equals(typeName, ignoreCase = true) }
        }
        if (filter.startsWith(PREFIX_PROFILE, ignoreCase = true)) {
            val pid = filter.substring(PREFIX_PROFILE.length).trim()
            return active.filter { it.profile.id == pid }
        }
        return active.filter { it.profile.id == filter }
    }

    override fun clearDegradedCooldown(profileId: String?) {
        if (profileId == null) {
            degradedUntilMs.clear()
        } else {
            degradedUntilMs.remove(profileId)
        }
    }

    private fun isInCooldown(profileId: String, nowMs: Long = clock()): Boolean {
        val until = degradedUntilMs[profileId] ?: return false
        if (nowMs < until) return true
        degradedUntilMs.remove(profileId, until)
        return false
    }

    private fun markCooldownIfApplicable(profileId: String, message: String, cause: Throwable?) {
        if (shouldTriggerCooldown(message, cause)) {
            degradedUntilMs[profileId] = clock() + COOLDOWN_MS
        }
    }

    private fun shouldTriggerCooldown(message: String, cause: Throwable?): Boolean {
        var current = cause
        var depth = 0
        while (current != null && depth < 4) {
            when (current) {
                is HttpException -> {
                    val code = current.code()
                    if (code == 401 || code == 403 || code >= 500) return true
                }
                is IOException -> return true
            }
            current = current.cause
            depth++
        }
        return message.contains("HTTP 401", ignoreCase = true) ||
            message.contains("HTTP 403", ignoreCase = true) ||
            message.contains("HTTP 5", ignoreCase = true) ||
            message.contains("Timed out", ignoreCase = true)
    }

    private fun profilePriorities(backends: List<MusicBackend>): Map<String, Int> =
        backends.associate { it.profile.id to it.profile.priority }

    private fun recordHealthy(profile: ServerProfile) {
        _healthState.update { state ->
            val current = state.profiles[profile.id]
            val next = ProfileHealth(profile.id, profile.name, degraded = false, lastError = null)
            if (current == next) state else FederatedHealthState(state.profiles + (profile.id to next))
        }
    }

    private fun recordDegraded(profile: ServerProfile, error: String?) {
        _healthState.update { state ->
            val next = ProfileHealth(profile.id, profile.name, degraded = true, lastError = error)
            FederatedHealthState(state.profiles + (profile.id to next))
        }
    }

    private data class BackendOutcome<T>(
        val backend: MusicBackend,
        val value: T?,
        val fromCache: Boolean = false,
        val error: String? = null,
    )

    private suspend fun <T> executeLiveCall(
        backend: MusicBackend,
        effectiveTimeout: Long,
        call: suspend (MusicBackend) -> Result<T>,
    ): BackendOutcome<T> {
        return try {
            when (val timed = withTimeoutOrNull(effectiveTimeout) { call(backend) }) {
                is Result.Ok -> {
                    degradedUntilMs.remove(backend.profile.id)
                    recordHealthy(backend.profile)
                    BackendOutcome(backend, timed.value)
                }
                is Result.Err -> {
                    markCooldownIfApplicable(backend.profile.id, timed.message, timed.cause)
                    recordDegraded(backend.profile, timed.message)
                    BackendOutcome(backend, null, fromCache = false, error = timed.message)
                }
                null -> {
                    val msg = "Timed out after ${effectiveTimeout}ms"
                    markCooldownIfApplicable(backend.profile.id, msg, null)
                    recordDegraded(backend.profile, msg)
                    BackendOutcome(backend, null, fromCache = false, error = msg)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: "Server error"
            markCooldownIfApplicable(backend.profile.id, msg, e)
            recordDegraded(backend.profile, msg)
            BackendOutcome(backend, null, fromCache = false, error = msg)
        }
    }

    private suspend fun <T> fanOut(
        backends: List<MusicBackend>,
        timeoutMs: Long,
        logicalRefreshKey: String? = null,
        allowCrossBackendFallback: Boolean = false,
        fallbackPredicate: (MusicBackend) -> Boolean = { true },
        isEmpty: (T) -> Boolean,
        fallbackCache: (suspend (MusicBackend) -> T?)? = null,
        call: suspend (MusicBackend) -> Result<T>,
    ): Result<List<BackendOutcome<T>>> {
        if (backends.isEmpty()) return Result.Ok(emptyList())
        val effectiveTimeout = timeoutMs.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)

        // Stage 1: Execute live calls across non-cooldown targets first (never invoking fallbackCache here).
        val activeTargets = backends.filterNot { isInCooldown(it.profile.id) }
        val stage1Outcomes = if (activeTargets.isEmpty()) {
            emptyList()
        } else {
            supervisorScope {
                activeTargets.map { backend ->
                    async { executeLiveCall(backend, effectiveTimeout, call) }
                }.awaitAll()
            }
        }
        val liveOutcomes = stage1Outcomes.filter { it.value != null }.toMutableList()
        val errors = stage1Outcomes.mapNotNull { it.error }.toMutableList()

        // Stage 2: Only if all Stage 1 targets failed or were in cooldown AND the source filter
        // is unfiltered (ALL / DEVICE), retry remaining enabled non-cooldown backends by priority.
        if (liveOutcomes.isEmpty() && allowCrossBackendFallback) {
            val attemptedIds = backends.mapTo(HashSet(backends.size)) { it.profile.id }
            val remaining = enabled().filter {
                it.profile.id !in attemptedIds &&
                    fallbackPredicate(it) &&
                    !isInCooldown(it.profile.id)
            }
            for (backend in remaining) {
                val outcome = executeLiveCall(backend, effectiveTimeout, call)
                if (outcome.value != null) {
                    liveOutcomes += outcome
                    break
                }
                outcome.error?.let { errors += it }
            }
        }

        if (liveOutcomes.isNotEmpty()) {
            return Result.Ok(liveOutcomes)
        }

        // Stage 3: Invoke fallbackCache ONLY when all live attempts failed or were skipped in cooldown.
        if (fallbackCache != null) {
            val cachedOutcomes = supervisorScope {
                backends.map { backend ->
                    async {
                        val lastErr = errors.firstOrNull()
                            ?: _healthState.value.profiles[backend.profile.id]?.lastError
                            ?: "All servers failed"
                        fallbackOutcome(backend, lastErr, isEmpty, fallbackCache)
                    }
                }.awaitAll()
            }.filter { it.value != null }
            if (cachedOutcomes.isNotEmpty()) {
                if (logicalRefreshKey != null) {
                    refresh.emitStale(logicalRefreshKey)
                }
                return Result.Ok(cachedOutcomes)
            }
        }

        val errMsg = errors.firstOrNull()
            ?: backends.firstNotNullOfOrNull { _healthState.value.profiles[it.profile.id]?.lastError }
            ?: "All servers failed"
        return Result.Err(errMsg)
    }

    private suspend fun <T> fallbackOutcome(
        backend: MusicBackend,
        error: String,
        isEmpty: (T) -> Boolean,
        fallbackCache: (suspend (MusicBackend) -> T?)?,
    ): BackendOutcome<T> {
        val cached = fallbackCache?.let { runCatching { it(backend) }.getOrNull() }
        return if (cached != null && !isEmpty(cached)) {
            BackendOutcome(backend, cached, fromCache = true, error = error)
        } else {
            BackendOutcome(backend, null, fromCache = false, error = error)
        }
    }

    override suspend fun ping(): Result<Unit> {
        ensureLoaded()
        val settings = readSettings()
        val targets = enabled()
        if (targets.isEmpty()) return Result.Err("Not logged in")
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                isEmpty = { false },
            ) { it.ping() }
        ) {
            is Result.Ok -> Result.Ok(Unit)
            is Result.Err -> r
        }
    }

    override suspend fun ping(profileId: String): Result<Unit> {
        ensureLoaded()
        val backend = get(profileId) ?: return Result.Err("Server not found")
        val res = backend.ping()
        when (res) {
            is Result.Ok -> {
                degradedUntilMs.remove(profileId)
                recordHealthy(backend.profile)
            }
            is Result.Err -> recordDegraded(backend.profile, res.message)
        }
        return res
    }

    override suspend fun albumList(type: String, size: Int, offset: Int, genre: String?): Result<List<Album>> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        if (targets.isEmpty()) return Result.Ok(emptyList())
        val logicalKey = if (genre.isNullOrBlank()) {
            MetadataCacheKeys.albums(type, offset)
        } else {
            "${MetadataCacheKeys.albums(type, offset)}:$genre"
        }
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                logicalRefreshKey = logicalKey,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
                fallbackCache = { it.readCachedAlbumList(type, offset, genre) },
            ) { it.albumList(type, size, offset, genre) }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val lists = r.value.mapNotNull { it.value }
                val priorities = profilePriorities(enabled())
                val merged = when (type) {
                    "frequent" -> lists.flatten().sortedWith(
                        compareByDescending<Album> { it.playCount }
                            .thenBy { priorities[it.sourceProfileId ?: GlobalId.profileIdOrNull(it.id)] ?: Int.MAX_VALUE }
                            .thenBy { it.id },
                    )
                    "newest" -> interleave(lists).sortedByDescending { it.year ?: 0 }
                    "alphabeticalByName" -> lists.flatten().sortedWith(
                        compareBy<Album> { it.name.lowercase(Locale.ROOT) }.thenBy { it.id },
                    )
                    "alphabeticalByArtist" -> lists.flatten().sortedWith(
                        compareBy<Album> { it.artist.lowercase(Locale.ROOT) }
                            .thenBy { it.name.lowercase(Locale.ROOT) }
                            .thenBy { it.id },
                    )
                    else -> interleave(lists)
                }
                val deduped = FederatedDeduplicator.deduplicateAlbums(merged, priorities)
                val finalList = when (type) {
                    "alphabeticalByName", "alphabeticalByArtist", "byGenre" -> deduped
                    else -> if (size > 0) deduped.take(size) else deduped
                }
                Result.Ok(finalList)
            }
        }
    }

    override suspend fun artists(): Result<List<Artist>> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        if (targets.isEmpty()) return Result.Ok(emptyList())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                logicalRefreshKey = MetadataCacheKeys.ARTISTS,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
                fallbackCache = { it.readCachedArtists() },
            ) { it.artists() }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val merged = r.value.flatMap { it.value.orEmpty() }
                    .distinctBy { it.id }
                    .sortedWith(compareBy<Artist> { it.name.lowercase(Locale.ROOT) }.thenBy { it.id })
                Result.Ok(merged)
            }
        }
    }

    override suspend fun genres(): Result<List<Genre>> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        if (targets.isEmpty()) return Result.Ok(emptyList())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                logicalRefreshKey = MetadataCacheKeys.GENRES,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
                fallbackCache = { it.readCachedGenres() },
            ) { it.genres() }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val merged = LinkedHashMap<String, Genre>()
                for (outcome in r.value) {
                    for (genre in outcome.value.orEmpty()) {
                        val trimmed = genre.name.trim()
                        if (trimmed.isEmpty()) continue
                        val key = trimmed.lowercase(Locale.ROOT)
                        val existing = merged[key]
                        if (existing == null) {
                            merged[key] = genre.copy(name = trimmed)
                        } else {
                            merged[key] = existing.copy(
                                songCount = existing.songCount + genre.songCount,
                                albumCount = existing.albumCount + genre.albumCount,
                            )
                        }
                    }
                }
                Result.Ok(merged.values.sortedBy { it.name.lowercase(Locale.ROOT) })
            }
        }
    }

    override suspend fun playlists(): Result<List<Playlist>> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        val local = localPlaylists?.allPlaylists().orEmpty()
        if (targets.isEmpty()) return Result.Ok(local)
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                logicalRefreshKey = MetadataCacheKeys.PLAYLISTS,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
                fallbackCache = { it.readCachedPlaylists() },
            ) { it.playlists() }
        ) {
            is Result.Err -> if (local.isNotEmpty()) Result.Ok(local) else r
            is Result.Ok -> Result.Ok((r.value.flatMap { it.value.orEmpty() } + local).distinctBy { it.id })
        }
    }

    override suspend fun search(query: String): Result<SearchResults> =
        search(query, artistCount = 20, albumCount = 20, songCount = 50)

    override suspend fun search(
        query: String,
        artistCount: Int,
        albumCount: Int,
        songCount: Int,
    ): Result<SearchResults> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        val localMatched = if (query.isNotBlank()) localPlaylists?.search(query).orEmpty() else emptyList()
        if (targets.isEmpty()) return Result.Ok(SearchResults(playlists = localMatched))
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.artists.isEmpty() && it.albums.isEmpty() && it.tracks.isEmpty() && it.playlists.isEmpty() },
            ) { it.search(query, artistCount, albumCount, songCount) }
        ) {
            is Result.Err -> if (localMatched.isNotEmpty()) Result.Ok(SearchResults(playlists = localMatched)) else r
            is Result.Ok -> {
                val results = r.value.mapNotNull { it.value }
                val priorities = profilePriorities(enabled())
                Result.Ok(
                    SearchResults(
                        artists = interleave(results.map { it.artists }).distinctBy { it.id },
                        albums = FederatedDeduplicator.deduplicateAlbums(
                            interleave(results.map { it.albums }),
                            priorities,
                        ),
                        tracks = FederatedDeduplicator.deduplicateTracks(
                            interleave(results.map { it.tracks }),
                            priorities,
                        ),
                        playlists = (interleave(results.map { it.playlists }) + localMatched).distinctBy { it.id },
                    ),
                )
            }
        }
    }

    override suspend fun serverInfo(): Result<ServerInfo> {
        ensureLoaded()
        val primary = enabled().firstOrNull() ?: return Result.Err("Not logged in")
        return primary.serverInfo()
    }

    override suspend fun serverInfo(profileId: String): Result<ServerInfo> {
        ensureLoaded()
        return get(profileId)?.serverInfo() ?: Result.Err("Server not found")
    }

    override suspend fun startScan(): Result<Unit> {
        ensureLoaded()
        val target = enabled().firstOrNull { it.capabilities.supportsLibraryScan }
            ?: return Result.Err("No scannable server configured")
        return target.startScan()
    }

    override suspend fun startScan(profileId: String): Result<Unit> {
        ensureLoaded()
        return get(profileId)?.startScan() ?: Result.Err("Server not found")
    }

    override suspend fun scanStatus(): Result<ScanStatus> {
        ensureLoaded()
        val target = enabled().firstOrNull { it.capabilities.supportsLibraryScan }
            ?: return Result.Err("No scannable server configured")
        return target.scanStatus()
    }

    override suspend fun scanStatus(profileId: String): Result<ScanStatus> {
        ensureLoaded()
        return get(profileId)?.scanStatus() ?: Result.Err("Server not found")
    }

    override suspend fun album(id: String): Result<AlbumDetail> =
        album(id, nameHint = "", artistHint = "")

    suspend fun album(id: String, nameHint: String = "", artistHint: String = ""): Result<AlbumDetail> {
        ensureLoaded()
        val backend = resolveBackend(id)
        val primary = backend?.album(id)
        if (primary is Result.Ok) return primary
        val fallback = resolveAlbumFallback(id, nameHint, artistHint)
        if (fallback != null) return Result.Ok(fallback)
        if (primary is Result.Err) return primary
        return Result.Err(disabledOrUnavailableMessage(id, "album"))
    }

    override suspend fun artist(id: String): Result<ArtistDetail> =
        artist(id, nameHint = "")

    suspend fun artist(id: String, nameHint: String = ""): Result<ArtistDetail> {
        ensureLoaded()
        val backend = resolveBackend(id)
        val primary = backend?.artist(id)
        if (primary is Result.Ok) return primary
        val fallback = resolveArtistFallback(id, nameHint)
        if (fallback != null) return Result.Ok(fallback)
        if (primary is Result.Err) return primary
        return Result.Err(disabledOrUnavailableMessage(id, "artist"))
    }

    override suspend fun artistInfo(id: String): Result<ArtistInfo> {
        ensureLoaded()
        val backend = resolveBackend(id)
        if (backend != null) {
            val primary = backend.artistInfo(id)
            if (primary is Result.Ok) return primary
        }
        val targetArtist = discoverArtistHint(id, nameHint = "", cachedArtist = readCachedArtist(id))
        val normTarget = FederatedDeduplicator.normalizeText(targetArtist)
        if (normTarget.isNotBlank()) {
            val ownerId = GlobalId.profileIdOrNull(id)
            val candidates = enabled().filter { it.profile.id != ownerId }
            val timeoutMs = readSettings().federatedTimeoutMs.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
            for (candidate in candidates) {
                val searchRes = try {
                    withTimeoutOrNull(timeoutMs) {
                        candidate.search(query = targetArtist, artistCount = 10, albumCount = 0, songCount = 0)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val match = (searchRes as? Result.Ok)?.value?.artists?.firstOrNull {
                    FederatedDeduplicator.normalizeText(it.name) == normTarget
                }
                if (match != null) {
                    val infoRes = try {
                        withTimeoutOrNull(timeoutMs) { candidate.artistInfo(match.id) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    if (infoRes is Result.Ok) return infoRes
                }
            }
        }
        return Result.Err("Artist info not available")
    }

    private fun disabledOrUnavailableMessage(id: String, kind: String): String {
        val owner = resolveAnyBackend(id)?.profile
        return if (owner != null && !owner.enabled) {
            "Server \"${owner.name}\" is disabled and no matching $kind was found on active servers."
        } else {
            "Server unavailable"
        }
    }

    private suspend fun readCachedAlbum(id: String): AlbumDetail? {
        val metaCache = cache ?: return null
        val profileId = GlobalId.profileIdOrNull(id)
        if (profileId != null) {
            metaCache.read(
                MetadataCacheKeys.scoped(profileId, MetadataCacheKeys.album(id)),
                AlbumDetail.serializer(),
            )?.let { return it }
        }
        return metaCache.read(MetadataCacheKeys.album(id), AlbumDetail.serializer())
    }

    private suspend fun readCachedArtist(id: String): ArtistDetail? {
        val metaCache = cache ?: return null
        val profileId = GlobalId.profileIdOrNull(id)
        if (profileId != null) {
            metaCache.read(
                MetadataCacheKeys.scoped(profileId, MetadataCacheKeys.artist(id)),
                ArtistDetail.serializer(),
            )?.let { return it }
        }
        return metaCache.read(MetadataCacheKeys.artist(id), ArtistDetail.serializer())
    }

    private suspend fun discoverAlbumHint(
        id: String,
        nameHint: String,
        artistHint: String,
        cachedAlbum: AlbumDetail?,
    ): Pair<String, String> {
        var targetName = nameHint.trim()
        var targetArtist = artistHint.trim()
        if (targetName.isNotBlank() && targetArtist.isNotBlank()) return targetName to targetArtist

        if (cachedAlbum != null) {
            if (targetName.isBlank()) targetName = cachedAlbum.name.trim()
            if (targetArtist.isBlank()) targetArtist = cachedAlbum.artist.trim()
        }
        if (targetName.isNotBlank() && targetArtist.isNotBlank()) return targetName to targetArtist

        runCatching {
            downloadDao?.completed()?.firstOrNull { it.albumId == id }
        }.getOrNull()?.let { row ->
            if (targetName.isBlank()) targetName = row.album.trim()
            if (targetArtist.isBlank()) targetArtist = row.artist.trim()
        }
        if (targetName.isNotBlank() && targetArtist.isNotBlank()) return targetName to targetArtist

        runCatching {
            cachedTracks?.get()?.all()?.firstOrNull { it.albumId == id }
        }.getOrNull()?.let { row ->
            if (targetName.isBlank()) targetName = row.album.trim()
            if (targetArtist.isBlank()) targetArtist = row.artist.trim()
        }
        if (targetName.isNotBlank() && targetArtist.isNotBlank()) return targetName to targetArtist

        val decoder = json ?: LocalPlaylistRepository.DEFAULT_JSON
        runCatching {
            localPlaylistDao?.allTracks()?.firstNotNullOfOrNull { row ->
                runCatching { decoder.decodeFromString(Track.serializer(), row.trackJson) }
                    .getOrNull()
                    ?.takeIf { it.albumId == id }
            }
        }.getOrNull()?.let { track ->
            if (targetName.isBlank()) targetName = track.album.trim()
            if (targetArtist.isBlank()) targetArtist = track.artist.trim()
        }
        return targetName to targetArtist
    }

    private suspend fun discoverArtistHint(
        id: String,
        nameHint: String,
        cachedArtist: ArtistDetail?,
    ): String {
        var targetName = nameHint.trim()
        if (targetName.isNotBlank()) return targetName

        if (cachedArtist != null) {
            targetName = cachedArtist.name.trim()
            if (targetName.isNotBlank()) return targetName
        }

        runCatching {
            downloadDao?.completed()?.firstOrNull { it.artistId == id }?.artist?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }

        runCatching {
            cachedTracks?.get()?.all()?.firstOrNull { it.artistId == id }?.artist?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }

        val decoder = json ?: LocalPlaylistRepository.DEFAULT_JSON
        runCatching {
            localPlaylistDao?.allTracks()?.firstNotNullOfOrNull { row ->
                runCatching { decoder.decodeFromString(Track.serializer(), row.trackJson) }
                    .getOrNull()
                    ?.takeIf { it.artistId == id }
                    ?.artist
                    ?.trim()
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }

        return ""
    }

    private suspend fun resolveAlbumFallback(
        id: String,
        nameHint: String,
        artistHint: String,
    ): AlbumDetail? {
        val cachedAlbum = readCachedAlbum(id)
        val (targetAlbum, targetArtist) = discoverAlbumHint(id, nameHint, artistHint, cachedAlbum)
        val normTargetAlbum = FederatedDeduplicator.normalizeText(targetAlbum)
        val normTargetArtist = FederatedDeduplicator.normalizeText(targetArtist)
        if (normTargetAlbum.isNotBlank()) {
            val ownerId = GlobalId.profileIdOrNull(id)
            val candidates = enabled().filter { it.profile.id != ownerId }
            val timeoutMs = readSettings().federatedTimeoutMs.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
            for (candidate in candidates) {
                val searchRes = try {
                    withTimeoutOrNull(timeoutMs) {
                        candidate.search(query = targetAlbum, artistCount = 10, albumCount = 10, songCount = 0)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val match = (searchRes as? Result.Ok)?.value?.albums?.firstOrNull { album ->
                    FederatedDeduplicator.normalizeText(album.name) == normTargetAlbum &&
                        (normTargetArtist.isBlank() || FederatedDeduplicator.normalizeText(album.artist) == normTargetArtist)
                }
                if (match != null) {
                    val detailRes = try {
                        withTimeoutOrNull(timeoutMs) { candidate.album(match.id) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    if (detailRes is Result.Ok) return detailRes.value
                }
            }
        }
        return cachedAlbum
    }

    private suspend fun resolveArtistFallback(
        id: String,
        nameHint: String,
    ): ArtistDetail? {
        val cachedArtist = readCachedArtist(id)
        val targetArtist = discoverArtistHint(id, nameHint, cachedArtist)
        val normTargetArtist = FederatedDeduplicator.normalizeText(targetArtist)
        if (normTargetArtist.isNotBlank()) {
            val ownerId = GlobalId.profileIdOrNull(id)
            val candidates = enabled().filter { it.profile.id != ownerId }
            val timeoutMs = readSettings().federatedTimeoutMs.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
            for (candidate in candidates) {
                val searchRes = try {
                    withTimeoutOrNull(timeoutMs) {
                        candidate.search(query = targetArtist, artistCount = 10, albumCount = 10, songCount = 0)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val match = (searchRes as? Result.Ok)?.value?.artists?.firstOrNull { artist ->
                    FederatedDeduplicator.normalizeText(artist.name) == normTargetArtist
                }
                if (match != null) {
                    val detailRes = try {
                        withTimeoutOrNull(timeoutMs) { candidate.artist(match.id) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    if (detailRes is Result.Ok) return detailRes.value
                }
            }
        }
        return cachedArtist
    }

    override suspend fun randomSongs(size: Int, genre: String?): Result<List<Track>> =
        randomSongs(size, genre, profileId = null)

    override suspend fun randomSongs(size: Int, genre: String?, profileId: String?): Result<List<Track>> {
        ensureLoaded()
        if (profileId != null) {
            val backend = get(profileId)?.takeIf { it.profile.enabled }
                ?: return Result.Err("Server unavailable")
            return backend.randomSongs(size, genre)
        }
        val settings = readSettings()
        val targets = matchingBackends(settings)
        if (targets.isEmpty()) return Result.Ok(emptyList())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
            ) { it.randomSongs(size, genre) }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val priorities = profilePriorities(enabled())
                val merged = interleave(r.value.mapNotNull { it.value })
                val deduped = FederatedDeduplicator.deduplicateTracks(merged, priorities)
                Result.Ok(if (size > 0) deduped.take(size) else deduped)
            }
        }
    }

    override suspend fun topSongs(artist: String, count: Int): Result<List<Track>> =
        topSongs(artist, count, preferredProfileId = null)

    override suspend fun topSongs(artist: String, count: Int, preferredProfileId: String?): Result<List<Track>> {
        ensureLoaded()
        val settings = readSettings()
        val baseTargets = matchingBackends(settings)
        val targets = if (preferredProfileId != null) {
            val preferred = get(preferredProfileId)?.takeIf { it.profile.enabled }
            if (preferred != null) {
                listOf(preferred) + baseTargets.filter { it.profile.id != preferredProfileId }
            } else {
                baseTargets
            }
        } else {
            baseTargets
        }
        if (targets.isEmpty()) return Result.Ok(emptyList())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.isEmpty() },
            ) { it.topSongs(artist, count) }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val priorities = profilePriorities(enabled()).toMutableMap()
                if (preferredProfileId != null) {
                    priorities[preferredProfileId] = Int.MIN_VALUE / 2
                }
                val preferredTracks = if (preferredProfileId != null) {
                    r.value.firstOrNull { it.backend.profile.id == preferredProfileId }?.value.orEmpty()
                } else {
                    emptyList()
                }
                val otherLists = r.value
                    .filter { preferredProfileId == null || it.backend.profile.id != preferredProfileId }
                    .mapNotNull { it.value }
                val combined = preferredTracks + interleave(otherLists)
                val deduped = FederatedDeduplicator.deduplicateTracks(combined, priorities)
                Result.Ok(if (count > 0) deduped.take(count) else deduped)
            }
        }
    }

    override suspend fun similarSongs(songId: String?, artistId: String?, count: Int): Result<List<Track>> {
        ensureLoaded()
        val seedId = songId ?: artistId
        val seedProfileId = seedId?.let { GlobalId.profileIdOrNull(it) }
        if (seedProfileId != null) {
            val backend = get(seedProfileId) ?: return Result.Err("Similar songs not available")
            if (!backend.capabilities.supportsRadioMix) return Result.Ok(emptyList())
            return backend.similarSongs(songId, artistId, count)
        }
        val settings = readSettings()
        val targets = matchingBackends(settings).filter { it.capabilities.supportsRadioMix }
        if (targets.isEmpty()) return Result.Ok(emptyList())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                fallbackPredicate = { it.capabilities.supportsRadioMix },
                isEmpty = { it.isEmpty() },
            ) { it.similarSongs(songId, artistId, count) }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val priorities = profilePriorities(enabled())
                val deduped = FederatedDeduplicator.deduplicateTracks(
                    interleave(r.value.mapNotNull { it.value }),
                    priorities,
                )
                Result.Ok(if (count > 0) deduped.take(count) else deduped)
            }
        }
    }

    override suspend fun playlist(id: String): Result<PlaylistDetail> {
        ensureLoaded()
        if (id == FAVORITE_SONGS_PLAYLIST_ID) {
            return when (val r = starred()) {
                is Result.Ok -> {
                    val tracks = r.value.tracks
                    Result.Ok(
                        PlaylistDetail(
                            id = FAVORITE_SONGS_PLAYLIST_ID,
                            name = "Favorite songs",
                            songCount = tracks.size,
                            durationSec = tracks.sumOf { it.durationSec },
                            tracks = tracks,
                        ),
                    )
                }
                is Result.Err -> r
            }
        }
        if (id == CACHED_SONGS_PLAYLIST_ID) {
            val tracks = cachedTracks?.get()?.all()?.map { it.toTrack() }.orEmpty()
            return Result.Ok(
                PlaylistDetail(
                    id = CACHED_SONGS_PLAYLIST_ID,
                    name = "Cached",
                    songCount = tracks.size,
                    durationSec = tracks.sumOf { it.durationSec },
                    tracks = tracks,
                ),
            )
        }
        if (LocalPlaylistRepository.isLocalPlaylist(id)) {
            val found = localPlaylists?.playlist(id) ?: return Result.Err("Playlist not found")
            val (pl, tracks) = found
            return Result.Ok(
                PlaylistDetail(
                    id = pl.id,
                    name = pl.name,
                    songCount = pl.songCount,
                    durationSec = pl.durationSec,
                    tracks = tracks,
                ),
            )
        }
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        return backend.playlist(id)
    }

    override suspend fun cachedPlaylist(id: String): PlaylistDetail? {
        ensureLoaded()
        if (LocalPlaylistRepository.isLocalPlaylist(id)) {
            val found = localPlaylists?.playlist(id) ?: return null
            val (pl, tracks) = found
            return PlaylistDetail(
                id = pl.id,
                name = pl.name,
                songCount = pl.songCount,
                durationSec = pl.durationSec,
                tracks = tracks,
            )
        }
        if (id in GlobalId.VIRTUAL_IDS) return null
        return resolveAnyBackend(id)?.cachedPlaylist(id)
    }

    override suspend fun starred(): Result<StarredCollection> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings)
        if (targets.isEmpty()) return Result.Ok(StarredCollection())
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                logicalRefreshKey = MetadataCacheKeys.STARRED,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                isEmpty = { it.artists.isEmpty() && it.albums.isEmpty() && it.tracks.isEmpty() },
                fallbackCache = { it.readCachedStarred() },
            ) { it.starred() }
        ) {
            is Result.Err -> r
            is Result.Ok -> {
                val collections = r.value.mapNotNull { it.value }
                val priorities = profilePriorities(enabled())
                Result.Ok(
                    StarredCollection(
                        artists = collections.flatMap { it.artists }.distinctBy { it.id },
                        albums = FederatedDeduplicator.deduplicateAlbums(
                            collections.flatMap { it.albums },
                            priorities,
                        ),
                        tracks = FederatedDeduplicator.deduplicateTracks(
                            collections.flatMap { it.tracks },
                            priorities,
                        ),
                    ),
                )
            }
        }
    }

    override suspend fun starTrack(id: String, starred: Boolean): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        val res = backend.starTrack(id, starred)
        if (res is Result.Ok) refresh.policy.forceLogical(MetadataCacheKeys.STARRED)
        return res
    }

    override suspend fun starAlbum(id: String, starred: Boolean): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        val res = backend.starAlbum(id, starred)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.STARRED)
            refresh.policy.forceLogical(MetadataCacheKeys.album(id))
        }
        return res
    }

    override suspend fun starArtist(id: String, starred: Boolean): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        val res = backend.starArtist(id, starred)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.STARRED)
            refresh.policy.forceLogical(MetadataCacheKeys.artist(id))
        }
        return res
    }

    override suspend fun createPlaylist(name: String, trackIds: List<String>): Result<String> =
        createPlaylist(name, trackIds, profileId = null)

    override suspend fun createPlaylist(
        name: String,
        trackIds: List<String>,
        profileId: String?,
    ): Result<String> {
        ensureLoaded()
        val target = when {
            profileId != null -> get(profileId)
            else -> {
                val trackProfile = trackIds.firstNotNullOfOrNull { GlobalId.profileIdOrNull(it) }
                trackProfile?.let { get(it) }
                    ?: matchingBackends(readSettings()).firstOrNull { it.capabilities.supportsServerPlaylists }
                    ?: enabled().firstOrNull { it.capabilities.supportsServerPlaylists }
            }
        } ?: return Result.Err("No server available for playlist creation")

        val compatibleTrackIds = trackIds.filter { tid ->
            if (GlobalId.isDeviceLocal(tid)) return@filter false
            val owner = GlobalId.profileIdOrNull(tid)
            owner == null || owner == target.profile.id
        }
        val res = target.createPlaylist(name, compatibleTrackIds)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
        }
        return res
    }

    override suspend fun createPlaylistWithTracks(
        name: String,
        tracks: List<Track>,
        profileId: String?,
    ): Result<Playlist> {
        ensureLoaded()
        val targetBackend = profileId?.let { get(it) }
        val distinctProfiles = tracks.mapNotNull { track ->
            GlobalId.profileIdOrNull(track.id) ?: track.sourceProfileId?.takeIf { s -> s.isNotBlank() }
        }.distinct()
        val hasLocalDevice = tracks.any { it.isLocal || GlobalId.isDeviceLocal(it.id) }
        val useLocal = profileId == null ||
            targetBackend == null ||
            !targetBackend.capabilities.supportsServerPlaylists ||
            hasLocalDevice ||
            distinctProfiles.size > 1 ||
            (distinctProfiles.size == 1 && distinctProfiles.single() != profileId)

        if (useLocal && localPlaylists != null) {
            val created = localPlaylists.createPlaylist(name = name, tracks = tracks)
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
            playlistEvents?.get()?.emit(PlaylistEvent.TracksAdded(created.id))
            return Result.Ok(created)
        }

        val target = targetBackend ?: return Result.Err("No server available for playlist creation")
        val compatibleTrackIds = tracks.mapNotNull { track ->
            if (track.isLocal || GlobalId.isDeviceLocal(track.id)) return@mapNotNull null
            val owner = GlobalId.profileIdOrNull(track.id) ?: track.sourceProfileId?.takeIf { it.isNotBlank() }
            if (owner == null || owner == target.profile.id) track.id else null
        }
        return when (val res = target.createPlaylist(name, compatibleTrackIds)) {
            is Result.Err -> res
            is Result.Ok -> {
                refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
                playlistEvents?.get()?.emit(PlaylistEvent.TracksAdded(res.value))
                Result.Ok(
                    Playlist(
                        id = res.value,
                        name = name,
                        songCount = compatibleTrackIds.size,
                        durationSec = tracks.sumOf { it.durationSec.coerceAtLeast(0) },
                        coverArt = null,
                    ),
                )
            }
        }
    }

    override suspend fun addToPlaylist(playlistId: String, trackIds: List<String>): Result<Unit> {
        ensureLoaded()
        if (LocalPlaylistRepository.isLocalPlaylist(playlistId)) {
            val store = localPlaylists ?: return Result.Err("Local playlists unavailable")
            val cachedById = cachedTracks?.get()?.all()?.associate { it.songId to it.toTrack() }.orEmpty()
            val resolved = trackIds.map { tid ->
                cachedById[tid] ?: Track(
                    id = tid,
                    title = tid,
                    album = "",
                    albumId = null,
                    artist = "",
                    artistId = null,
                    coverArt = null,
                    durationSec = 0,
                    trackNo = null,
                    year = null,
                    genre = null,
                    suffix = null,
                    starred = false,
                )
            }
            store.addTracks(playlistId, resolved)
            refresh.policy.forceLogical(MetadataCacheKeys.playlist(playlistId))
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
            return Result.Ok(Unit)
        }
        val backend = resolveBackend(playlistId) ?: return Result.Err("Server unavailable")
        val compatible = trackIds.filter { tid ->
            if (GlobalId.isDeviceLocal(tid)) return@filter false
            val owner = GlobalId.profileIdOrNull(tid)
            owner == null || owner == backend.profile.id
        }
        val res = backend.addToPlaylist(playlistId, compatible)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.playlist(playlistId))
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
        }
        return res
    }

    override suspend fun addToPlaylistOptimistic(
        playlistId: String,
        tracks: List<Track>,
        playlistName: String,
        onRollback: (() -> Unit)?,
    ): Result<Unit> {
        ensureLoaded()
        if (LocalPlaylistRepository.isLocalPlaylist(playlistId)) {
            val store = localPlaylists ?: return Result.Err("Local playlists unavailable")
            return try {
                store.addTracks(playlistId, tracks)
                refresh.policy.forceLogical(MetadataCacheKeys.playlist(playlistId))
                refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
                playlistEvents?.get()?.emit(PlaylistEvent.TracksAdded(playlistId))
                Result.Ok(Unit)
            } catch (e: Exception) {
                onRollback?.invoke()
                Result.Err(e.message ?: "Could not add to playlist")
            }
        }
        val backend = resolveBackend(playlistId) ?: return Result.Err("Server unavailable")
        val compatible = tracks.filter { track ->
            if (track.isLocal || GlobalId.isDeviceLocal(track.id)) return@filter false
            val owner = track.sourceProfileId ?: GlobalId.profileIdOrNull(track.id)
            owner == null || owner == backend.profile.id
        }
        return backend.addToPlaylistOptimistic(playlistId, compatible, playlistName, onRollback)
    }

    override suspend fun removeFromPlaylist(playlistId: String, indexes: List<Int>): Result<Unit> =
        removeFromPlaylist(playlistId, indexes, emptyList())

    override suspend fun removeFromPlaylist(
        playlistId: String,
        indexes: List<Int>,
        entryIds: List<String>,
    ): Result<Unit> {
        ensureLoaded()
        if (LocalPlaylistRepository.isLocalPlaylist(playlistId)) {
            val store = localPlaylists ?: return Result.Err("Local playlists unavailable")
            store.removeTracks(
                playlistId = playlistId,
                positions = indexes,
                entryIds = entryIds.mapNotNull { it.toLongOrNull() },
            )
            refresh.policy.forceLogical(MetadataCacheKeys.playlist(playlistId))
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
            playlistEvents?.get()?.emit(PlaylistEvent.TracksAdded(playlistId))
            return Result.Ok(Unit)
        }
        val backend = resolveBackend(playlistId) ?: return Result.Err("Server unavailable")
        val res = backend.removeFromPlaylist(playlistId, indexes, entryIds)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.playlist(playlistId))
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
        }
        return res
    }

    override suspend fun deletePlaylist(id: String): Result<Unit> {
        ensureLoaded()
        if (LocalPlaylistRepository.isLocalPlaylist(id)) {
            val store = localPlaylists ?: return Result.Err("Local playlists unavailable")
            store.deletePlaylist(id)
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
            playlistEvents?.get()?.emit(PlaylistEvent.TracksAdded(id))
            return Result.Ok(Unit)
        }
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        val res = backend.deletePlaylist(id)
        if (res is Result.Ok) {
            refresh.policy.forceLogical(MetadataCacheKeys.PLAYLISTS)
        }
        return res
    }

    override suspend fun scrobble(id: String, submission: Boolean): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        if (!backend.capabilities.supportsScrobbling) return Result.Ok(Unit)
        return backend.scrobble(id, submission)
    }

    override suspend fun scrobbleAt(id: String, timeMs: Long, submission: Boolean): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        if (!backend.capabilities.supportsScrobbling) return Result.Ok(Unit)
        return backend.scrobbleAt(id, timeMs, submission)
    }

    override suspend fun reportPlaybackStart(
        id: String,
        positionMs: Long,
        playSessionId: String,
        isDirect: Boolean,
    ): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        if (!backend.capabilities.supportsScrobbling) return Result.Ok(Unit)
        return backend.reportPlaybackStart(id, positionMs, playSessionId, isDirect)
    }

    override suspend fun reportPlaybackProgress(
        id: String,
        positionMs: Long,
        isPaused: Boolean,
        playSessionId: String,
        isDirect: Boolean,
    ): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        if (!backend.capabilities.supportsScrobbling) return Result.Ok(Unit)
        return backend.reportPlaybackProgress(id, positionMs, isPaused, playSessionId, isDirect)
    }

    override suspend fun reportPlaybackStopped(
        id: String,
        positionMs: Long,
        playSessionId: String,
    ): Result<Unit> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(Unit)
        val backend = resolveBackend(id) ?: return Result.Err("Server unavailable")
        if (!backend.capabilities.supportsScrobbling) return Result.Ok(Unit)
        return backend.reportPlaybackStopped(id, positionMs, playSessionId)
    }

    override fun isSessionScrobbleBackend(id: String): Boolean {
        if (GlobalId.isDeviceLocal(id)) return false
        return resolveBackend(id)?.profile?.type == BackendType.JELLYFIN
    }

    override suspend fun lyricsForTrack(id: String, artist: String, title: String): Result<SyncedLyrics> {
        ensureLoaded()
        if (GlobalId.isDeviceLocal(id)) return Result.Ok(SyncedLyrics.EMPTY)
        val backend = resolveBackend(id) ?: return Result.Ok(SyncedLyrics.EMPTY)
        if (!backend.capabilities.supportsServerLyrics) return Result.Ok(SyncedLyrics.EMPTY)
        return backend.lyricsForTrack(id, artist, title)
    }

    override suspend fun lyrics(artist: String, title: String): Result<String> {
        ensureLoaded()
        val settings = readSettings()
        val targets = matchingBackends(settings).filter { it.capabilities.supportsServerLyrics }
        if (targets.isEmpty()) return Result.Ok("")
        return when (
            val r = fanOut(
                backends = targets,
                timeoutMs = settings.federatedTimeoutMs,
                allowCrossBackendFallback = isUnfilteredSource(settings),
                fallbackPredicate = { it.capabilities.supportsServerLyrics },
                isEmpty = { it.isBlank() },
            ) { it.lyrics(artist, title) }
        ) {
            is Result.Err -> r
            is Result.Ok -> Result.Ok(r.value.firstNotNullOfOrNull { it.value?.takeIf(String::isNotBlank) }.orEmpty())
        }
    }

    override fun streamUrl(track: Track, maxBitrate: Int, format: String): String {
        if (track.isLocal) return track.localUri.orEmpty()
        val backend = track.sourceProfileId?.let { get(it) } ?: resolveAnyBackend(track.id)
            ?: throw IllegalStateException("No backend registered for track ${track.id}")
        return backend.streamUrl(track, maxBitrate, format)
    }

    override fun coverArtUrl(coverArtId: String?, size: Int): String? {
        if (coverArtId.isNullOrBlank()) return null
        if (
            coverArtId.startsWith("drive-cover://", ignoreCase = true) ||
            coverArtId.startsWith("content://") ||
            coverArtId.startsWith("file://") ||
            coverArtId.startsWith("http://") ||
            coverArtId.startsWith("https://")
        ) {
            return coverArtId
        }
        return resolveAnyBackend(coverArtId)?.coverArtUrl(coverArtId, size)
    }

    override fun downloadUrl(track: Track): String {
        if (track.isLocal) return track.localUri.orEmpty()
        val backend = track.sourceProfileId?.let { get(it) } ?: resolveAnyBackend(track.id)
            ?: throw IllegalStateException("No backend registered for track ${track.id}")
        return backend.downloadUrl(track)
    }

    private fun <T> interleave(lists: List<List<T>>): List<T> {
        if (lists.isEmpty()) return emptyList()
        if (lists.size == 1) return lists[0]
        val maxLen = lists.maxOf { it.size }
        val result = ArrayList<T>(lists.sumOf { it.size })
        for (i in 0 until maxLen) {
            for (list in lists) {
                if (i < list.size) result.add(list[i])
            }
        }
        return result
    }

    companion object {
        const val SOURCE_ALL = "ALL"
        const val SOURCE_DEVICE = "DEVICE"
        const val PREFIX_TYPE = "TYPE:"
        const val PREFIX_PROFILE = "PROFILE:"
        private const val MIN_TIMEOUT_MS = 2_000L
        private const val MAX_TIMEOUT_MS = 10_000L
        private const val COOLDOWN_MS = 30_000L

        private fun defaultBackendFactory(
            clientFactory: BackendClientFactory,
            cache: MetadataCache,
            refresh: LibraryRefresh,
            network: NetworkMonitor,
            settings: SettingsStore,
            offlineSync: dagger.Lazy<OfflineSyncStore>,
            playlistEvents: dagger.Lazy<PlaylistEvents>,
            driveTrackDao: DriveTrackDao,
            localFavoriteDao: LocalFavoriteDao,
            driveIndexer: DriveLibraryIndexer,
            json: Json,
        ): (ServerProfile, CoroutineScope) -> MusicBackend = { profile, repoScope ->
            when (profile.type) {
                BackendType.NAVIDROME,
                BackendType.OPENSUBSONIC -> SubsonicBackend(
                    profile = profile,
                    api = clientFactory.subsonicApi(profile),
                    cache = cache,
                    refresh = refresh,
                    network = network,
                    settings = settings,
                    offlineSync = offlineSync,
                    playlistEvents = playlistEvents,
                    cacheScope = repoScope,
                )
                BackendType.JELLYFIN -> JellyfinBackend(
                    profile = profile,
                    api = clientFactory.jellyfinApi(profile),
                    cache = cache,
                    refresh = refresh,
                    network = network,
                    settings = settings,
                    offlineSync = offlineSync,
                    playlistEvents = playlistEvents,
                    cacheScope = repoScope,
                )
                BackendType.GOOGLE_DRIVE -> GoogleDriveBackend(
                    profile = profile,
                    api = clientFactory.driveApi(profile),
                    driveTrackDao = driveTrackDao,
                    localFavoriteDao = localFavoriteDao,
                    indexer = driveIndexer,
                    json = json,
                )
            }
        }

        private fun defaultSettingsProvider(
            settings: SettingsStore,
        ): suspend () -> SettingsStore.Settings = {
            try {
                settings.settingsNow()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                settings.latestSettings ?: SettingsStore.Settings()
            }
        }
    }
}
