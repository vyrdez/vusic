package com.feishin.mobile.data.repo

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewModelScope
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.SyncedLyrics
import com.feishin.mobile.data.cache.LibraryRefresh
import com.feishin.mobile.data.cache.MetadataCacheKeys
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
import com.feishin.mobile.domain.model.ProfileCredentials
import com.feishin.mobile.domain.model.SearchResults
import com.feishin.mobile.domain.model.ServerInfo
import com.feishin.mobile.domain.model.ServerProfile
import com.feishin.mobile.domain.model.StarredCollection
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.MusicBackend
import com.feishin.mobile.domain.repo.MusicDataRepository
import com.feishin.mobile.domain.repo.ScanStatus
import com.feishin.mobile.ui.home.HomeViewModel
import com.feishin.mobile.ui.home.InMemoryHomeCache
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class FederatedFallbackTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun httpException(code: Int): HttpException =
        HttpException(
            Response.error<Any>(
                code,
                """{"error":"HTTP $code"}""".toResponseBody("application/json".toMediaType()),
            ),
        )

    private fun subsonicProfile(id: String, priority: Int = 0) = ServerProfile(
        id = id,
        name = "Server $id",
        type = BackendType.NAVIDROME,
        url = "https://$id.example.com",
        userId = "user",
        credentials = ProfileCredentials.Subsonic("user", "pass"),
        enabled = true,
        priority = priority,
    )

    private fun driveProfile(id: String, token: String = "tok-1", priority: Int = 2) = ServerProfile(
        id = id,
        name = "Drive $id",
        type = BackendType.GOOGLE_DRIVE,
        url = "https://www.googleapis.com",
        userId = "user@gmail.com",
        credentials = ProfileCredentials.GoogleDrive("user@gmail.com", token),
        enabled = true,
        priority = priority,
    )

    private fun sampleAlbum(profileId: String, rawId: String, name: String) = Album(
        id = "$profileId:$rawId",
        name = name,
        artist = "Artist",
        artistId = "$profileId:ar1",
        coverArt = "$profileId:cv-$rawId",
        songCount = 10,
        durationSec = 2000,
        playCount = 5,
        year = 2024,
        genre = "Rock",
        starred = false,
        sourceProfileId = profileId,
        sourceLabel = "Server $profileId",
    )

    private fun sampleTrack(profileId: String, rawId: String, title: String) = Track(
        id = "$profileId:$rawId",
        title = title,
        album = "Album",
        albumId = "$profileId:al1",
        artist = "Artist",
        artistId = "$profileId:ar1",
        coverArt = "$profileId:cv1",
        durationSec = 200,
        trackNo = 1,
        year = 2024,
        genre = "Rock",
        suffix = "flac",
        starred = false,
        bitRate = 900,
        sourceProfileId = profileId,
        sourceLabel = "Server $profileId",
    )

    private class FakeBackend(
        override val profile: ServerProfile,
        var delayMs: Long = 0L,
        var failMessage: String? = null,
        var failCause: Throwable? = null,
        var albums: List<Album> = emptyList(),
        var cachedAlbums: List<Album>? = null,
        var artistsList: List<Artist> = emptyList(),
        var cachedArtists: List<Artist>? = null,
        var genresList: List<Genre> = emptyList(),
        var playlistsList: List<Playlist> = emptyList(),
        var tracksList: List<Track> = emptyList(),
        var starredCollection: StarredCollection = StarredCollection(),
    ) : MusicBackend {
        override val capabilities: BackendCapabilities = BackendCapabilities.forType(profile.type)
        val calls = mutableListOf<String>()

        private suspend fun <T> runOp(op: String, block: () -> T): Result<T> {
            calls += op
            if (delayMs > 0L) delay(delayMs)
            val err = failMessage
            val cause = failCause
            return if (err != null || cause != null) {
                Result.Err(err ?: "Server error", cause)
            } else {
                Result.Ok(block())
            }
        }

        override suspend fun ping(): Result<Unit> = runOp("ping") { }
        override suspend fun serverInfo(): Result<ServerInfo> = runOp("serverInfo") { ServerInfo(product = profile.name) }
        override suspend fun startScan(): Result<Unit> = runOp("startScan") { }
        override suspend fun scanStatus(): Result<ScanStatus> = runOp("scanStatus") { ScanStatus() }
        override suspend fun albumList(type: String, size: Int, offset: Int, genre: String?): Result<List<Album>> =
            runOp("albumList:$type") { albums }
        override suspend fun artists(): Result<List<Artist>> = runOp("artists") { artistsList }
        override suspend fun genres(): Result<List<Genre>> = runOp("genres") { genresList }
        override suspend fun playlists(): Result<List<Playlist>> = runOp("playlists") { playlistsList }
        override suspend fun search(query: String, artistCount: Int, albumCount: Int, songCount: Int): Result<SearchResults> =
            runOp("search:$query") { SearchResults(albums = albums, tracks = tracksList) }
        override suspend fun album(id: String): Result<AlbumDetail> = runOp("album:$id") {
            AlbumDetail(id, "Album $id", "Artist", null, null, 1, 200, 2024, "Rock", false, emptyList())
        }
        override suspend fun artist(id: String): Result<ArtistDetail> = runOp("artist:$id") {
            ArtistDetail(id, "Artist $id", null, 1, false, albums)
        }
        override suspend fun artistInfo(id: String): Result<ArtistInfo> = runOp("artistInfo:$id") { ArtistInfo() }
        override suspend fun randomSongs(size: Int, genre: String?): Result<List<Track>> =
            runOp("randomSongs") { tracksList }
        override suspend fun topSongs(artist: String, count: Int): Result<List<Track>> =
            runOp("topSongs:$artist") { tracksList }
        override suspend fun similarSongs(songId: String?, artistId: String?, count: Int): Result<List<Track>> =
            runOp("similarSongs:${songId ?: artistId}") { tracksList }
        override suspend fun playlist(id: String): Result<PlaylistDetail> = runOp("playlist:$id") {
            PlaylistDetail(id, "Playlist $id", 0, 0, emptyList())
        }
        override suspend fun starred(): Result<StarredCollection> = runOp("starred") { starredCollection }
        override suspend fun starTrack(id: String, starred: Boolean): Result<Unit> = runOp("starTrack:$id") { }
        override suspend fun starAlbum(id: String, starred: Boolean): Result<Unit> = runOp("starAlbum:$id") { }
        override suspend fun starArtist(id: String, starred: Boolean): Result<Unit> = runOp("starArtist:$id") { }
        override suspend fun createPlaylist(name: String, trackIds: List<String>): Result<String> =
            runOp("createPlaylist:$name") { "${profile.id}:pl1" }
        override suspend fun addToPlaylist(playlistId: String, trackIds: List<String>): Result<Unit> =
            runOp("addToPlaylist:$playlistId") { }
        override suspend fun removeFromPlaylist(playlistId: String, indexes: List<Int>): Result<Unit> =
            runOp("removeFromPlaylist:$playlistId") { }
        override suspend fun deletePlaylist(id: String): Result<Unit> = runOp("deletePlaylist:$id") { }
        override suspend fun scrobble(id: String, submission: Boolean): Result<Unit> = runOp("scrobble:$id") { }
        override suspend fun scrobbleAt(id: String, timeMs: Long, submission: Boolean): Result<Unit> =
            runOp("scrobbleAt:$id") { }
        override suspend fun lyricsForTrack(id: String, artist: String, title: String): Result<SyncedLyrics> =
            runOp("lyricsForTrack:$id") { SyncedLyrics.EMPTY }
        override suspend fun lyrics(artist: String, title: String): Result<String> = runOp("lyrics") { "" }
        override fun streamUrl(track: Track, maxBitrate: Int, format: String): String = ""
        override fun coverArtUrl(coverArtId: String?, size: Int): String? = null
        override fun downloadUrl(track: Track): String = ""

        override suspend fun readCachedAlbumList(type: String, offset: Int, genre: String?): List<Album>? = cachedAlbums
        override suspend fun readCachedArtists(): List<Artist>? = cachedArtists
    }

    @Test
    fun primary403_fallsBackToSecondaryLiveData_preferringLiveOverPrimaryStaleCache() = runTest {
        val p1 = subsonicProfile("p1", priority = 0)
        val p2 = subsonicProfile("p2", priority = 1)
        val b1 = FakeBackend(
            profile = p1,
            failMessage = "Access denied",
            failCause = httpException(403),
            cachedAlbums = listOf(sampleAlbum("p1", "al-stale", "Stale Primary")),
        )
        val b2 = FakeBackend(
            profile = p2,
            albums = listOf(sampleAlbum("p2", "al-live", "Live Secondary")),
            genresList = listOf(Genre("Indie", songCount = 8, albumCount = 2)),
            playlistsList = listOf(Playlist("p2:pl1", "Mix", 5, 900, null)),
            tracksList = listOf(sampleTrack("p2", "t1", "Live Track")),
            starredCollection = StarredCollection(tracks = listOf(sampleTrack("p2", "t2", "Fav Live"))),
        )
        val refresh = LibraryRefresh()
        val staleEvents = mutableListOf<String>()
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            refresh.stale.collect { staleEvents += it }
        }

        val repo = FederatedMusicRepository(
            profilesFlow = MutableStateFlow(listOf(p1, p2)),
            backendFactory = { p, _ -> if (p.id == "p1") b1 else b2 },
            settingsProvider = { SettingsStore.Settings(librarySourceFilter = "ALL") },
            refresh = refresh,
            scope = backgroundScope,
            clock = { 1_000L },
        )

        val albumRes = repo.albumList("recent", size = 10)
        assertTrue(albumRes is Result.Ok)
        assertEquals(listOf("p2:al-live"), (albumRes as Result.Ok).value.map { it.id })
        assertTrue(staleEvents.isEmpty())

        // Remaining Home reads also succeed live from #2 with zero error and zero calls to cooled-down #1.
        assertEquals(listOf("Indie"), (repo.genres() as Result.Ok).value.map { it.name })
        assertEquals(listOf("p2:pl1"), (repo.playlists() as Result.Ok).value.map { it.id })
        assertEquals(listOf("p2:t1"), (repo.randomSongs(10) as Result.Ok).value.map { it.id })
        assertEquals(listOf("p2:t2"), (repo.starred() as Result.Ok).value.tracks.map { it.id })
        assertEquals(1, b1.calls.size)
        assertTrue(repo.healthState.value.profiles["p1"]!!.degraded)
        assertFalse(repo.healthState.value.profiles["p2"]!!.degraded)

        advanceUntilIdle()
        collectJob.cancel()
    }

    @Test
    fun cooldownSkipsDegradedBackendWithin30s_andReEnablesAfter30sOrClearDegradedCooldown() = runTest {
        var nowMs = 10_000L
        val p1 = subsonicProfile("p1", priority = 0)
        val p2 = subsonicProfile("p2", priority = 1)
        val b1 = FakeBackend(
            profile = p1,
            failMessage = "Access denied",
            failCause = httpException(403),
        )
        val b2 = FakeBackend(
            profile = p2,
            albums = listOf(sampleAlbum("p2", "al2", "Secondary Live")),
        )
        val repo = FederatedMusicRepository(
            profilesFlow = MutableStateFlow(listOf(p1, p2)),
            backendFactory = { p, _ -> if (p.id == "p1") b1 else b2 },
            settingsProvider = { SettingsStore.Settings() },
            refresh = LibraryRefresh(),
            scope = backgroundScope,
            clock = { nowMs },
        )

        // First call at t=10s hits #1 (403 -> cooldown until 40s) and falls back to #2.
        assertEquals(listOf("p2:al2"), (repo.albumList("recent") as Result.Ok).value.map { it.id })
        assertEquals(1, b1.calls.size)
        assertEquals(1, b2.calls.size)

        // Subsequent call within 30s (t=39_999ms) skips #1 immediately (0 new calls to #1).
        nowMs = 39_999L
        assertEquals(listOf("p2:al2"), (repo.albumList("newest") as Result.Ok).value.map { it.id })
        assertEquals(1, b1.calls.size)
        assertEquals(2, b2.calls.size)

        // Advancing fake clock past 30s re-enables #1 and recovers its health state.
        nowMs = 40_001L
        b1.failMessage = null
        b1.failCause = null
        b1.albums = listOf(sampleAlbum("p1", "al1", "Primary Recovered"))
        val recovered = (repo.albumList("recent") as Result.Ok).value.map { it.id }
        assertEquals(setOf("p1:al1", "p2:al2"), recovered.toSet())
        assertEquals(2, b1.calls.size)
        assertFalse(repo.healthState.value.profiles["p1"]!!.degraded)

        // Trigger cooldown again (HTTP 503), verify skipped, then clearDegradedCooldown("p1") re-enables immediately.
        b1.failMessage = "Server error (HTTP 503)."
        b1.failCause = httpException(503)
        b1.albums = emptyList()
        nowMs = 50_000L
        assertEquals(listOf("p2:al2"), (repo.albumList("recent") as Result.Ok).value.map { it.id })
        assertEquals(3, b1.calls.size)

        nowMs = 55_000L
        assertEquals(listOf("p2:al2"), (repo.albumList("recent") as Result.Ok).value.map { it.id })
        assertEquals(3, b1.calls.size)

        b1.failMessage = null
        b1.failCause = null
        b1.albums = listOf(sampleAlbum("p1", "al1b", "Primary Manual Clear"))
        repo.clearDegradedCooldown("p1")
        val afterClear = (repo.albumList("recent") as Result.Ok).value.map { it.id }
        assertEquals(setOf("p1:al1b", "p2:al2"), afterClear.toSet())
        assertEquals(4, b1.calls.size)

        // Also verify clearDegradedCooldown(null) clears all cooled-down backends.
        b1.failMessage = "HTTP 401"
        b1.failCause = httpException(401)
        nowMs = 60_000L
        repo.albumList("recent")
        assertEquals(5, b1.calls.size)
        nowMs = 62_000L
        repo.albumList("recent")
        assertEquals(5, b1.calls.size)

        b1.failMessage = null
        b1.failCause = null
        b1.albums = listOf(sampleAlbum("p1", "al1c", "Primary Clear All"))
        repo.clearDegradedCooldown(null)
        val afterClearAll = (repo.albumList("recent") as Result.Ok).value.map { it.id }
        assertTrue("p1:al1c" in afterClearAll)
        assertEquals(6, b1.calls.size)
    }

    @Test
    fun profileSourceFilter_neverLeaksSecondary_whenPrimaryFailsOrIsInCooldown() = runTest {
        var nowMs = 1_000L
        val p1 = subsonicProfile("p1", priority = 0)
        val p2 = subsonicProfile("p2", priority = 1)
        val b1 = FakeBackend(
            profile = p1,
            failMessage = "Access denied",
            failCause = httpException(403),
            cachedAlbums = null,
        )
        val b2 = FakeBackend(
            profile = p2,
            albums = listOf(sampleAlbum("p2", "al2", "Secondary Secret")),
        )
        val repo = FederatedMusicRepository(
            profilesFlow = MutableStateFlow(listOf(p1, p2)),
            backendFactory = { p, _ -> if (p.id == "p1") b1 else b2 },
            settingsProvider = { SettingsStore.Settings(librarySourceFilter = "PROFILE:p1") },
            refresh = LibraryRefresh(),
            scope = backgroundScope,
            clock = { nowMs },
        )

        // Primary fails and has no cache -> Err, zero calls to #2.
        assertTrue(repo.albumList("recent") is Result.Err)
        assertTrue(b2.calls.isEmpty())

        // Subsequent call while #1 is in cooldown -> STILL Err (never empty Ok, never leaks #2).
        nowMs = 5_000L
        assertTrue(repo.albumList("recent") is Result.Err)
        assertEquals(1, b1.calls.size)
        assertTrue(b2.calls.isEmpty())

        // If #1 has stale cache while in cooldown, it serves #1's cache without touching #2.
        b1.cachedAlbums = listOf(sampleAlbum("p1", "al1-cached", "Primary Stale"))
        val cached = repo.albumList("recent")
        assertTrue(cached is Result.Ok)
        assertEquals(listOf("p1:al1-cached"), (cached as Result.Ok).value.map { it.id })
        assertTrue(b2.calls.isEmpty())
    }

    @Test
    fun allBackendsFail_returnsStaleCacheIfPresent_andErrWhenNoneHaveCache() = runTest {
        var nowMs = 1_000L
        val p1 = subsonicProfile("p1", priority = 0)
        val p2 = subsonicProfile("p2", priority = 1)
        val b1 = FakeBackend(
            profile = p1,
            failMessage = "Network down",
            failCause = IOException("Connection reset"),
            cachedAlbums = listOf(sampleAlbum("p1", "al1-stale", "Primary Stale")),
        )
        val b2 = FakeBackend(
            profile = p2,
            failMessage = "Server error (HTTP 500).",
            failCause = httpException(500),
            cachedAlbums = null,
        )
        val refresh = LibraryRefresh()
        val staleEvents = mutableListOf<String>()
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            refresh.stale.collect { staleEvents += it }
        }

        val repo = FederatedMusicRepository(
            profilesFlow = MutableStateFlow(listOf(p1, p2)),
            backendFactory = { p, _ -> if (p.id == "p1") b1 else b2 },
            settingsProvider = { SettingsStore.Settings() },
            refresh = refresh,
            scope = backgroundScope,
            clock = { nowMs },
        )

        // Stage 1 fails on both -> Stage 3 serves #1's stale cache + emits stale.
        val withCache = repo.albumList("recent")
        assertTrue(withCache is Result.Ok)
        assertEquals(listOf("p1:al1-stale"), (withCache as Result.Ok).value.map { it.id })
        assertEquals(listOf(MetadataCacheKeys.albums("recent", 0)), staleEvents)

        // While both backends are in cooldown, Stage 3 still returns stale cache instead of Ok(emptyList()).
        nowMs = 10_000L
        val duringCooldown = repo.albumList("recent")
        assertTrue(duringCooldown is Result.Ok)
        assertEquals(listOf("p1:al1-stale"), (duringCooldown as Result.Ok).value.map { it.id })
        assertEquals(1, b1.calls.size)
        assertEquals(1, b2.calls.size)

        // With no cache on any backend, returns Result.Err (even when skipped in cooldown).
        b1.cachedAlbums = emptyList()
        val allEmpty = repo.albumList("recent")
        assertTrue(allEmpty is Result.Err)

        advanceUntilIdle()
        collectJob.cancel()
    }

    @Test
    fun singleIdLookups_neverFallback_and_404DoesNotTriggerCooldown_and_driveCredentialRefreshClearsCooldown() = runTest {
        var nowMs = 1_000L
        val p1 = subsonicProfile("p1", priority = 0)
        val p2 = subsonicProfile("p2", priority = 1)
        val d1 = driveProfile("d1", token = "expired-tok", priority = 2)
        val profiles = MutableStateFlow(listOf(p1, p2, d1))
        val b1 = FakeBackend(profile = p1, failMessage = "Not found (HTTP 404).", failCause = httpException(404))
        val b2 = FakeBackend(profile = p2, albums = listOf(sampleAlbum("p2", "al2", "P2 Album")))
        val bd = FakeBackend(profile = d1, failMessage = "Google Drive authorization expired or invalid.", failCause = httpException(401))

        val repo = FederatedMusicRepository(
            profilesFlow = profiles,
            backendFactory = { p, _ ->
                when (p.id) {
                    "p1" -> b1
                    "p2" -> b2
                    else -> bd
                }
            },
            settingsProvider = { SettingsStore.Settings() },
            refresh = LibraryRefresh(),
            scope = backgroundScope,
            clock = { nowMs },
        )

        // HTTP 404 on p1 must NOT trigger cooldown (next call within 30s still calls p1).
        // Meanwhile d1's 401 on the first call puts d1 into cooldown, skipping it on subsequent calls.
        repo.albumList("recent")
        assertEquals(1, b1.calls.size)
        assertEquals(1, bd.calls.size)
        nowMs = 5_000L
        repo.albumList("recent")
        assertEquals(2, b1.calls.size)
        assertEquals(1, bd.calls.size)

        // Timeout string / SocketTimeoutException triggers cooldown on p1.
        b1.failMessage = "Connection timed out"
        b1.failCause = SocketTimeoutException("timeout")
        repo.albumList("recent")
        assertEquals(3, b1.calls.size)
        assertEquals(1, bd.calls.size)

        nowMs = 10_000L
        repo.albumList("recent")
        assertEquals(3, b1.calls.size)
        assertEquals(1, bd.calls.size)

        // Simulating DriveTokenRefresher + ProfileStore.upsert refreshing Drive accessToken clears d1 cooldown.
        val refreshedDrive = d1.copy(
            credentials = ProfileCredentials.GoogleDrive("user@gmail.com", "fresh-tok"),
        )
        val bdFresh = FakeBackend(profile = refreshedDrive, albums = listOf(sampleAlbum("d1", "al-drive", "Drive Fresh")))
        val repoWithDriveRefresh = FederatedMusicRepository(
            profilesFlow = profiles,
            backendFactory = { p, _ ->
                when {
                    p.id == "p1" -> b1
                    p.id == "p2" -> b2
                    (p.credentials as? ProfileCredentials.GoogleDrive)?.accessToken == "fresh-tok" -> bdFresh
                    else -> bd
                }
            },
            settingsProvider = { SettingsStore.Settings() },
            refresh = LibraryRefresh(),
            scope = backgroundScope,
            clock = { nowMs },
        )
        // Put d1 into cooldown on repoWithDriveRefresh, then refresh token in profilesFlow.
        assertEquals(listOf("p2:al2"), (repoWithDriveRefresh.albumList("recent") as Result.Ok).value.map { it.id })
        profiles.value = listOf(p1, p2, refreshedDrive)
        advanceUntilIdle()
        val afterRefresh = (repoWithDriveRefresh.albumList("recent") as Result.Ok).value.map { it.id }
        assertTrue("d1:al-drive" in afterRefresh)

        // Single-ID lookups on p1 fail directly without falling back to p2.
        b2.calls.clear()
        assertTrue(repo.album("p1:al-missing") is Result.Err)
        assertTrue(repo.artist("p1:ar-missing") is Result.Err)
        assertTrue(repo.playlist("p1:pl-missing") is Result.Err)
        assertTrue(b2.calls.isEmpty())
    }

    @Test
    fun homeViewModel_refresh_clearsDegradedCooldown() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val clearedArgs = mutableListOf<String?>()
        val fakeRepo = object : MusicDataRepository {
            override fun clearDegradedCooldown(profileId: String?) {
                clearedArgs += profileId
            }
            override suspend fun ping() = Result.Ok(Unit)
            override suspend fun albumList(type: String, size: Int, offset: Int, genre: String?) =
                Result.Ok(listOf(sampleAlbum("p1", "a1", "Album")))
            override suspend fun artists() = Result.Ok(emptyList<Artist>())
            override suspend fun genres() = Result.Ok(emptyList<Genre>())
            override suspend fun playlists() = Result.Ok(emptyList<Playlist>())
            override suspend fun search(query: String) = Result.Ok(SearchResults())
            override suspend fun search(query: String, artistCount: Int, albumCount: Int, songCount: Int) =
                Result.Ok(SearchResults())
            override suspend fun serverInfo() = Result.Ok(ServerInfo())
            override suspend fun startScan() = Result.Ok(Unit)
            override suspend fun scanStatus() = Result.Ok(ScanStatus())
            override suspend fun album(id: String): Result<AlbumDetail> = Result.Err("stub")
            override suspend fun artist(id: String): Result<ArtistDetail> = Result.Err("stub")
            override suspend fun artistInfo(id: String) = Result.Ok(ArtistInfo())
            override suspend fun randomSongs(size: Int, genre: String?) = Result.Ok(emptyList<Track>())
            override suspend fun topSongs(artist: String, count: Int) = Result.Ok(emptyList<Track>())
            override suspend fun similarSongs(songId: String?, artistId: String?, count: Int) = Result.Ok(emptyList<Track>())
            override suspend fun playlist(id: String): Result<PlaylistDetail> = Result.Err("stub")
            override suspend fun starred() = Result.Ok(StarredCollection())
            override suspend fun starTrack(id: String, starred: Boolean) = Result.Ok(Unit)
            override suspend fun starAlbum(id: String, starred: Boolean) = Result.Ok(Unit)
            override suspend fun starArtist(id: String, starred: Boolean) = Result.Ok(Unit)
            override suspend fun createPlaylist(name: String, trackIds: List<String>) = Result.Ok("pl1")
            override suspend fun addToPlaylist(playlistId: String, trackIds: List<String>) = Result.Ok(Unit)
            override suspend fun removeFromPlaylist(playlistId: String, indexes: List<Int>) = Result.Ok(Unit)
            override suspend fun deletePlaylist(id: String) = Result.Ok(Unit)
            override suspend fun scrobble(id: String, submission: Boolean) = Result.Ok(Unit)
            override suspend fun scrobbleAt(id: String, timeMs: Long, submission: Boolean) = Result.Ok(Unit)
            override suspend fun lyricsForTrack(id: String, artist: String, title: String) = Result.Ok(SyncedLyrics.EMPTY)
            override suspend fun lyrics(artist: String, title: String) = Result.Ok("")
            override fun streamUrl(track: Track, maxBitrate: Int, format: String) = ""
            override fun coverArtUrl(coverArtId: String?, size: Int): String? = null
            override fun downloadUrl(track: Track) = ""
        }
        val settingsFile = File(tempFolder.root, "home_refresh_test.preferences_pb")
        val settings = SettingsStore(PreferenceDataStoreFactory.create { settingsFile })
        val vm = HomeViewModel(fakeRepo, settings, InMemoryHomeCache())
        try {
            assertTrue(clearedArgs.isEmpty())
            vm.refresh()
            assertEquals(listOf<String?>(null), clearedArgs)
            assertNull(vm.ui.value.globalError)
        } finally {
            vm.viewModelScope.cancel()
            Thread.sleep(50)
            Dispatchers.resetMain()
        }
    }
}
