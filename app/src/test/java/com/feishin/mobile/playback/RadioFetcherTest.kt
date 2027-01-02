package com.feishin.mobile.playback

import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.SyncedLyrics
import com.feishin.mobile.data.db.LocalAlbumPlayStats
import com.feishin.mobile.data.db.LocalPlayHistoryDao
import com.feishin.mobile.data.db.LocalPlayHistoryEntity
import com.feishin.mobile.data.db.LocalPlaylistDao
import com.feishin.mobile.data.db.LocalPlaylistEntity
import com.feishin.mobile.data.db.LocalPlaylistTrackEntity
import com.feishin.mobile.domain.model.AlbumDetail
import com.feishin.mobile.domain.model.ArtistDetail
import com.feishin.mobile.domain.model.ArtistInfo
import com.feishin.mobile.domain.model.BackendCapabilities
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.PlaylistDetail
import com.feishin.mobile.domain.model.SearchResults
import com.feishin.mobile.domain.model.StarredCollection
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.MusicDataRepository
import java.util.Collections
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun track(id: String, artist: String = "Ar", artistId: String? = "ar", genre: String? = "Music") = Track(
    id = id, title = "T$id", album = "Al", albumId = "al",
    artist = artist, artistId = artistId, coverArt = "c",
    durationSec = 200, trackNo = 1, year = 2024, genre = genre,
    suffix = "flac", starred = false,
)

/** Fake that logs call order and serves genre/plain randoms separately. */
private class RadioFakeRepo(
    var similar: List<Track> = emptyList(),
    var genreRandom: List<Track> = emptyList(),
    var plainRandom: List<Track> = emptyList(),
    var failSimilar: Boolean = false,
    var failAll: Boolean = false,
) : MusicDataRepository {
    val calls: MutableList<String> = Collections.synchronizedList(mutableListOf())
    val similarArgs: MutableList<Pair<String?, String?>> = Collections.synchronizedList(mutableListOf())
    val randomProfileIds: MutableList<String?> = Collections.synchronizedList(mutableListOf())
    override suspend fun ping() = Result.Ok(Unit)
    override suspend fun albumList(type: String, size: Int, offset: Int, genre: String?) = Result.Ok(emptyList<com.feishin.mobile.domain.model.Album>())
    override suspend fun artists() = Result.Ok(emptyList<com.feishin.mobile.domain.model.Artist>())
    override suspend fun genres() = Result.Ok(emptyList<com.feishin.mobile.domain.model.Genre>())
    override suspend fun playlists() = Result.Ok(emptyList<com.feishin.mobile.domain.model.Playlist>())
    override suspend fun search(query: String) = Result.Ok(SearchResults())
    override suspend fun search(query: String, artistCount: Int, albumCount: Int, songCount: Int) =
        Result.Ok(SearchResults())
    override suspend fun serverInfo() = Result.Ok(com.feishin.mobile.domain.model.ServerInfo())
    override suspend fun startScan() = Result.Ok(Unit)
    override suspend fun scanStatus() = Result.Ok(com.feishin.mobile.domain.repo.ScanStatus())
    override suspend fun album(id: String): Result<AlbumDetail> = Result.Err("x")
    override suspend fun artist(id: String): Result<ArtistDetail> = Result.Err("x")
    override suspend fun artistInfo(id: String) = Result.Ok(ArtistInfo())
    override suspend fun randomSongs(size: Int, genre: String?): Result<List<Track>> =
        randomSongs(size, genre, profileId = null)
    override suspend fun randomSongs(size: Int, genre: String?, profileId: String?): Result<List<Track>> {
        calls += if (genre != null) "genre:$genre" else "random"
        randomProfileIds += profileId
        if (failAll) return Result.Err("boom")
        return Result.Ok(if (genre != null) genreRandom else plainRandom)
    }
    override suspend fun topSongs(artist: String, count: Int) = Result.Ok(emptyList<Track>())
    override suspend fun similarSongs(songId: String?, artistId: String?, count: Int): Result<List<Track>> {
        calls += "similar"
        similarArgs += (songId to artistId)
        if (failAll || failSimilar) return Result.Err("boom")
        return Result.Ok(similar)
    }
    override suspend fun playlist(id: String): Result<PlaylistDetail> = Result.Err("x")
    override suspend fun starred() = Result.Ok(StarredCollection())
    override suspend fun starTrack(id: String, starred: Boolean) = Result.Ok(Unit)
    override suspend fun starAlbum(id: String, starred: Boolean) = Result.Ok(Unit)
    override suspend fun starArtist(id: String, starred: Boolean) = Result.Ok(Unit)
    override suspend fun createPlaylist(name: String, trackIds: List<String>) = Result.Ok("playlist-id")
    override suspend fun addToPlaylist(playlistId: String, trackIds: List<String>) = Result.Ok(Unit)
    override suspend fun removeFromPlaylist(playlistId: String, indexes: List<Int>) = Result.Ok(Unit)
    override suspend fun deletePlaylist(id: String) = Result.Ok(Unit)
    override suspend fun scrobble(id: String, submission: Boolean) = Result.Ok(Unit)
    override suspend fun scrobbleAt(id: String, timeMs: Long, submission: Boolean) = Result.Ok(Unit)
    override suspend fun lyrics(artist: String, title: String) = Result.Ok("")
    override suspend fun lyricsForTrack(id: String, artist: String, title: String) = Result.Ok(SyncedLyrics.plain(""))
    override fun streamUrl(track: Track, maxBitrate: Int, format: String) = ""
    override fun coverArtUrl(coverArtId: String?, size: Int) = null
    override fun downloadUrl(track: Track) = ""
    override fun capabilitiesFor(id: String): BackendCapabilities =
        if (id.startsWith("gd")) BackendCapabilities.forType(BackendType.GOOGLE_DRIVE)
        else super.capabilitiesFor(id)
}

private class FakePlaylistDao(
    private val entries: List<LocalPlaylistTrackEntity>,
) : LocalPlaylistDao {
    private val emptyPlaylists = MutableStateFlow<List<LocalPlaylistEntity>>(emptyList())
    private val emptyTracks = MutableStateFlow<List<LocalPlaylistTrackEntity>>(emptyList())
    override fun observePlaylists(): Flow<List<LocalPlaylistEntity>> = emptyPlaylists
    override suspend fun allPlaylists(): List<LocalPlaylistEntity> = emptyList()
    override suspend fun playlistById(playlistId: String): LocalPlaylistEntity? = null
    override suspend fun searchPlaylists(query: String): List<LocalPlaylistEntity> = emptyList()
    override suspend fun upsertPlaylist(playlist: LocalPlaylistEntity) = Unit
    override suspend fun renamePlaylist(playlistId: String, name: String, updatedAtMs: Long) = Unit
    override suspend fun touchPlaylist(playlistId: String, updatedAtMs: Long) = Unit
    override suspend fun deletePlaylist(playlistId: String) = Unit
    override suspend fun tracksForPlaylist(playlistId: String): List<LocalPlaylistTrackEntity> =
        entries.filter { it.playlistId == playlistId }
    override fun observeTracksForPlaylist(playlistId: String): Flow<List<LocalPlaylistTrackEntity>> = emptyTracks
    override suspend fun allTracks(): List<LocalPlaylistTrackEntity> = entries
    override suspend fun entriesByTrackId(trackId: String): List<LocalPlaylistTrackEntity> =
        entries.filter { it.trackId == trackId }
    override suspend fun updateTrackJson(entryId: Long, trackJson: String) = Unit
    override suspend fun maxPosition(playlistId: String): Int = -1
    override suspend fun trackCount(playlistId: String): Int = entries.count { it.playlistId == playlistId }
    override suspend fun insertTracks(tracks: List<LocalPlaylistTrackEntity>): List<Long> = emptyList()
    override suspend fun deleteEntries(entryIds: List<Long>) = Unit
    override suspend fun deleteByPositions(playlistId: String, positions: List<Int>) = Unit
    override suspend fun clearPlaylistTracks(playlistId: String) = Unit
    override suspend fun updatePosition(entryId: Long, position: Int) = Unit
    override suspend fun playlistIdsContainingProfile(profileId: String): List<String> = emptyList()
}

private class FakeHistoryDao(
    private val entries: List<LocalPlayHistoryEntity>,
) : LocalPlayHistoryDao {
    override suspend fun insert(entry: LocalPlayHistoryEntity): Long = 1L
    override suspend fun recentForProfile(profileId: String, limit: Int): List<LocalPlayHistoryEntity> =
        entries.filter { it.profileId == profileId }.take(limit)
    override suspend fun recent(limit: Int): List<LocalPlayHistoryEntity> = entries.take(limit)
    override suspend fun recentAlbumsForProfile(profileId: String, limit: Int, offset: Int): List<LocalAlbumPlayStats> = emptyList()
    override suspend fun frequentAlbumsForProfile(profileId: String, limit: Int, offset: Int): List<LocalAlbumPlayStats> = emptyList()
    override suspend fun clearProfile(profileId: String) = Unit
    override suspend fun clear() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class RadioFetcherTest {
    private val seed = track("seed", artist = "Seed Artist", artistId = "seed-ar", genre = "Rock")

    @Test
    fun fetchBatch_fetchesAllThreeSourcesInParallel_forwardsSongIdPrimaryGenreAndProfileId() = runTest {
        val multiGenreSeed = track(
            id = "p1:seed",
            artist = "Seed Artist",
            artistId = "p1:seed-ar",
            genre = "Electronic; Soundtrack",
        ).copy(sourceProfileId = "p1")
        val repo = RadioFakeRepo(
            similar = (1..30).map { track("p1:s$it", artist = "Sim$it", artistId = "p1:sa$it") },
            genreRandom = (1..30).map { track("p1:g$it", artist = "Gen$it", artistId = "p1:ga$it", genre = "Electronic") },
            plainRandom = (1..30).map { track("p1:r$it", artist = "Rnd$it", artistId = "p1:ra$it", genre = "Jazz") },
        )
        // Deliberately omit seed.id from excludeIds to verify RadioFetcher always excludes it.
        val out = (RadioFetcher(repo).fetchBatch(multiGenreSeed, emptySet(), want = 20) as Result.Ok).value
        assertEquals(20, out.size)
        assertEquals(setOf("similar", "genre:Electronic", "random"), repo.calls.toSet())
        assertEquals(listOf("p1:seed" to "p1:seed-ar"), repo.similarArgs.toList())
        assertTrue(repo.randomProfileIds.isNotEmpty() && repo.randomProfileIds.all { it == "p1" })
        assertTrue(out.none { it.id == "p1:seed" })
    }

    @Test
    fun fallbackOrder_similarThenGenreThenRandom() = runTest {
        val repo = RadioFakeRepo(
            similar = listOf(track("s1", artist = "A1", artistId = "a1")),
            genreRandom = listOf(track("g1", artist = "A2", artistId = "a2")),
            plainRandom = listOf(track("r1", artist = "A3", artistId = "a3")),
        )
        val out = (RadioFetcher(repo).fetchBatch(seed, setOf("seed"), want = 3) as Result.Ok).value
        assertEquals(setOf("similar", "genre:Rock", "random"), repo.calls.toSet())
        assertEquals(3, out.size)
    }

    @Test
    fun emptySimilar_fallsThroughSilently() = runTest {
        val repo = RadioFakeRepo(
            similar = emptyList(),
            genreRandom = (1..25).map { track("g$it", artist = "G$it", artistId = "g$it") },
        )
        val out = (RadioFetcher(repo).fetchBatch(seed, emptySet()) as Result.Ok).value
        assertEquals(20, out.size)
        assertEquals(setOf("similar", "genre:Rock", "random"), repo.calls.toSet())
    }

    @Test
    fun emptyLibrary_returnsEmpty() = runTest {
        val repo = RadioFakeRepo()
        val out = (RadioFetcher(repo).fetchBatch(seed, emptySet()) as Result.Ok).value
        assertTrue(out.isEmpty())
        assertEquals(setOf("similar", "genre:Rock", "random"), repo.calls.toSet())
    }

    @Test
    fun allSourcesFail_returnsErr() = runTest {
        val repo = RadioFakeRepo()
        repo.failAll = true
        val r = RadioFetcher(repo).fetchBatch(seed, emptySet())
        assertTrue(r is Result.Err)
    }

    @Test
    fun partialFailure_stillFillsFromWorkingSources() = runTest {
        val repo = RadioFakeRepo(
            genreRandom = (1..25).map { track("g$it", artist = "G$it", artistId = "g$it") },
        )
        repo.failSimilar = true
        val out = (RadioFetcher(repo).fetchBatch(seed, emptySet()) as Result.Ok).value
        assertEquals(20, out.size)
        assertEquals(setOf("similar", "genre:Rock", "random"), repo.calls.toSet())
    }

    @Test
    fun dedupsAgainstQueueAndHistory() = runTest {
        val repo = RadioFakeRepo(
            similar = listOf(track("s1"), track("old")),
            plainRandom = listOf(track("s1"), track("new")),
        )
        val out = (
            RadioFetcher(repo).fetchBatch(
                seed.copy(genre = null), setOf("old"), want = 20,
            ) as Result.Ok
            ).value
        val ids = out.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("old" !in ids)
        assertEquals(1, ids.count { it == "s1" })
        assertTrue("new" in ids)
    }

    @Test
    fun fetchLocalBatch_derivesSimilarArtistsFromPlaylistsAndRecentHistoryWindow() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val seedTrack = track("gd1:seed", artist = "Seed Artist", artistId = "gd1:ar:seed", genre = "Rock")
            .copy(year = 2020, sourceProfileId = "gd1")
        val playlistCoArtistTrack = track("gd1:pl_co", artist = "Playlist CoArtist", artistId = "gd1:ar:pl", genre = "Classical")
            .copy(year = 1980, sourceProfileId = "gd1")
        val historyWithinWindowTrack = track("gd1:hist_near", artist = "Session CoArtist", artistId = "gd1:ar:hist_near", genre = "Jazz")
            .copy(year = 1975, sourceProfileId = "gd1")
        val historyOutsideWindowTrack = track("gd1:hist_far", artist = "Stale Artist", artistId = "gd1:ar:hist_far", genre = "Jazz")
            .copy(year = 1975, sourceProfileId = "gd1")
        val sameGenreTrack = track("gd1:genre", artist = "Genre Band", artistId = "gd1:ar:genre", genre = "Rock")
            .copy(year = 2020, sourceProfileId = "gd1")

        val playlistDao = FakePlaylistDao(
            listOf(
                LocalPlaylistTrackEntity(
                    entryId = 1L,
                    playlistId = "local_pl:1",
                    trackId = seedTrack.id,
                    position = 0,
                    trackJson = json.encodeToString(Track.serializer(), seedTrack),
                ),
                LocalPlaylistTrackEntity(
                    entryId = 2L,
                    playlistId = "local_pl:1",
                    trackId = playlistCoArtistTrack.id,
                    position = 1,
                    trackJson = json.encodeToString(Track.serializer(), playlistCoArtistTrack),
                ),
                LocalPlaylistTrackEntity(
                    entryId = 3L,
                    playlistId = "local_pl:1",
                    trackId = "broken",
                    position = 2,
                    trackJson = "{malformed-json",
                ),
            ),
        )
        val baseTime = 10_000_000L
        val historyDao = FakeHistoryDao(
            listOf(
                LocalPlayHistoryEntity(
                    id = 1L,
                    trackId = seedTrack.id,
                    profileId = "gd1",
                    albumKey = "gd1:al:s",
                    artistKey = "gd1:ar:seed",
                    trackJson = json.encodeToString(Track.serializer(), seedTrack),
                    playedAtMs = baseTime,
                ),
                LocalPlayHistoryEntity(
                    id = 2L,
                    trackId = historyWithinWindowTrack.id,
                    profileId = "gd1",
                    albumKey = "gd1:al:hn",
                    artistKey = "gd1:ar:hist_near",
                    trackJson = "",
                    playedAtMs = baseTime + 1_800_000L, // exact +30 min boundary
                ),
                LocalPlayHistoryEntity(
                    id = 3L,
                    trackId = historyOutsideWindowTrack.id,
                    profileId = "gd1",
                    albumKey = "gd1:al:hf",
                    artistKey = "gd1:ar:hist_far",
                    trackJson = "",
                    playedAtMs = baseTime + 1_800_001L, // 1 ms outside 30 min window
                ),
            ),
        )

        val fetcher = RadioFetcher.forTest(
            repo = RadioFakeRepo(),
            localPlaylistDao = playlistDao,
            localPlayHistoryDao = historyDao,
            json = json,
        )
        val out = fetcher.fetchLocalBatch(
            seed = seedTrack,
            excludeIds = emptySet(),
            want = 10,
            includeDriveTracks = false,
            downloadedOverride = listOf(
                historyOutsideWindowTrack,
                sameGenreTrack,
                playlistCoArtistTrack,
                historyWithinWindowTrack,
            ),
        )

        val ids = out.map { it.id }
        assertEquals(4, ids.size)
        // Tier 2 (playlist + ±30 min history co-occurring artists) rank ahead of Tier 3a (same genre), ahead of Tier 4.
        assertEquals(setOf("gd1:pl_co", "gd1:hist_near"), ids.subList(0, 2).toSet())
        assertEquals("gd1:genre", ids[2])
        assertEquals("gd1:hist_far", ids[3])
    }
}
