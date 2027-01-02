package com.feishin.mobile.data.cache

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.feishin.mobile.data.auth.CredentialsStore
import com.feishin.mobile.data.auth.ProfileStore
import com.feishin.mobile.data.db.CachedTrackDao
import com.feishin.mobile.data.db.CachedTrackEntity
import com.feishin.mobile.data.db.DownloadDao
import com.feishin.mobile.data.db.DownloadEntity
import com.feishin.mobile.data.db.DriveAlbumRow
import com.feishin.mobile.data.db.DriveArtistRow
import com.feishin.mobile.data.db.DriveFileModTime
import com.feishin.mobile.data.db.DriveGenreRow
import com.feishin.mobile.data.db.DriveTrackDao
import com.feishin.mobile.data.db.DriveTrackEntity
import com.feishin.mobile.data.db.LocalPlaylistDao
import com.feishin.mobile.data.db.LocalPlaylistEntity
import com.feishin.mobile.data.db.LocalPlaylistTrackEntity
import com.feishin.mobile.data.favorites.PlaylistEvent
import com.feishin.mobile.data.favorites.PlaylistEvents
import com.feishin.mobile.data.playlist.LocalPlaylistRepository
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.Track
import java.io.File
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TrackDurationBackfillTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun `backfill updates all four stores and emits TrackDurationUpdated without overwriting positive durations`() = runTest {
        val driveDao = FakeDriveTrackDao()
        val cachedDao = FakeCachedTrackDao()
        val downloadDao = FakeDownloadDao()
        val playlistDao = FakeLocalPlaylistDao()
        val events = PlaylistEvents()
        val cachedStore = CachedTrackStore(
            cachedDao,
            object : CacheBytes {
                override fun isCached(cacheKey: String, sizeBytes: Long) = true
                override fun removeResource(cacheKey: String) = Unit
            },
        )
        val settings = SettingsStore(
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { File(tmp.root, "s_${UUID.randomUUID()}.preferences_pb") },
            ),
        )
        val profileStore = ProfileStore(
            prefs = InMemorySharedPreferences(),
            legacyCredentials = CredentialsStore(object : ContextWrapper(null) {
                override fun getApplicationContext(): Context = this
            }),
            settings = settings,
        )
        val playlistRepo = LocalPlaylistRepository(playlistDao, profileStore, driveDao)
        val backfill = TrackDurationBackfill(driveDao, cachedDao, downloadDao, playlistRepo, events)

        val zeroTrack = Track(
            id = "gd1:t1", title = "The Story of Us", album = "The Story of Us",
            albumId = "gd1:al1", artist = "milet", artistId = "gd1:ar1",
            coverArt = null, durationSec = 0, trackNo = 1, year = 2026,
            genre = "Pop", suffix = "opus", starred = false,
        )
        driveDao.upsertAll(
            listOf(
                DriveTrackEntity(
                    songId = "gd1:t1", profileId = "gd1", driveFileId = "t1",
                    title = "The Story of Us", artist = "milet", albumArtist = "milet",
                    album = "The Story of Us", albumKey = "gd1:al1", artistKey = "gd1:ar1",
                    durationSec = 0,
                    fileName = "The Story of Us.opus",
                    sizeBytes = 100L,
                    tagsParsed = true,
                ),
            ),
        )
        cachedStore.recordCached(zeroTrack, cacheKey = "k1", sizeBytes = 100L)
        downloadDao.upsert(
            DownloadEntity(
                songId = "gd1:t1", title = "The Story of Us", artist = "milet",
                album = "The Story of Us", durationSec = 0,
            ),
        )
        val pl = playlistRepo.createPlaylist("Drive Mix", listOf(zeroTrack))

        val received = async { events.events.first() }
        backfill.backfill("gd1:t1", 267)

        assertEquals(PlaylistEvent.TrackDurationUpdated("gd1:t1", 267), received.await())
        assertEquals(267, driveDao.trackById("gd1:t1")?.durationSec)
        assertEquals(267, cachedStore.get("gd1:t1")?.durationSec)
        assertEquals(267, downloadDao.byId("gd1:t1")?.durationSec)
        assertEquals(267, playlistRepo.playlist(pl.id)?.second?.first()?.durationSec)

        // Second call with different value or non-positive must not overwrite existing 267
        backfill.backfill("gd1:t1", 999)
        backfill.backfill("gd1:t1", 0)
        assertEquals(267, driveDao.trackById("gd1:t1")?.durationSec)
        assertEquals(267, cachedStore.get("gd1:t1")?.durationSec)
        assertEquals(267, downloadDao.byId("gd1:t1")?.durationSec)
        assertEquals(267, playlistRepo.playlist(pl.id)?.second?.first()?.durationSec)
    }

    private class FakeDriveTrackDao : DriveTrackDao {
        private val rows = linkedMapOf<String, DriveTrackEntity>()
        override suspend fun allIdsAndModTimes(profileId: String) = emptyList<DriveFileModTime>()
        override suspend fun updateDurationIfZero(songId: String, durationSec: Int): Int {
            val e = rows[songId] ?: return 0
            if (e.durationSec > 0) return 0
            rows[songId] = e.copy(durationSec = durationSec)
            return 1
        }
        override suspend fun zeroDurationTracksForProfile(profileId: String) = rows.values.filter { it.profileId == profileId && it.durationSec <= 0 }
        override suspend fun tracksByIds(songIds: List<String>) = songIds.mapNotNull { rows[it] }
        override suspend fun upsertAll(tracks: List<DriveTrackEntity>) { tracks.forEach { rows[it.songId] = it } }
        override suspend fun deleteByIds(songIds: List<String>) { songIds.forEach { rows.remove(it) } }
        override suspend fun clearProfile(profileId: String) { rows.entries.removeAll { it.value.profileId == profileId } }
        override suspend fun countForProfile(profileId: String) = rows.values.count { it.profileId == profileId }
        override suspend fun tracksForProfile(profileId: String) = rows.values.filter { it.profileId == profileId }
        override suspend fun trackById(songId: String) = rows[songId]
        override suspend fun embeddedLyrics(songId: String): String? = null
        override suspend fun albumsForProfile(profileId: String) = emptyList<DriveAlbumRow>()
        override suspend fun albumsRecentFromHistory(profileId: String, limit: Int, offset: Int) = emptyList<DriveAlbumRow>()
        override suspend fun albumsFrequentFromHistory(profileId: String, limit: Int, offset: Int) = emptyList<DriveAlbumRow>()
        override suspend fun artistsForProfile(profileId: String) = emptyList<DriveArtistRow>()
        override suspend fun genresForProfile(profileId: String) = emptyList<DriveGenreRow>()
        override suspend fun tracksInAlbum(albumKey: String) = emptyList<DriveTrackEntity>()
        override suspend fun tracksByArtist(artistKey: String) = emptyList<DriveTrackEntity>()
        override suspend fun tracksByParentFolder(profileId: String, parentFolderId: String) = emptyList<DriveTrackEntity>()
        override suspend fun allSongsForProfile(profileId: String, limit: Int, offset: Int) = emptyList<DriveTrackEntity>()
        override suspend fun randomTracks(profileId: String, limit: Int, genre: String?) = emptyList<DriveTrackEntity>()
        override suspend fun searchTracks(profileId: String, query: String, limit: Int) = emptyList<DriveTrackEntity>()
        override suspend fun searchAlbums(profileId: String, query: String, limit: Int) = emptyList<DriveAlbumRow>()
        override suspend fun searchArtists(profileId: String, query: String, limit: Int) = emptyList<DriveArtistRow>()
    }

    private class FakeCachedTrackDao : CachedTrackDao {
        private val rows = linkedMapOf<String, CachedTrackEntity>()
        private val flow = MutableStateFlow<List<CachedTrackEntity>>(emptyList())
        override fun observeAll(): Flow<List<CachedTrackEntity>> = flow
        override suspend fun all() = rows.values.toList()
        override suspend fun byProfile(profileId: String) = rows.values.filter { it.profileId == profileId }
        override suspend fun byId(id: String) = rows[id]
        override suspend fun upsert(track: CachedTrackEntity) { rows[track.songId] = track; flow.value = rows.values.toList() }
        override suspend fun touchPlayed(id: String, now: Long) = Unit
        override suspend fun updateDurationIfZero(songId: String, durationSec: Int): Int {
            val e = rows[songId] ?: return 0
            if (e.durationSec > 0) return 0
            rows[songId] = e.copy(durationSec = durationSec)
            flow.value = rows.values.toList()
            return 1
        }
        override suspend fun delete(id: String) { rows.remove(id) }
        override suspend fun deleteByProfile(profileId: String) { rows.entries.removeAll { it.value.profileId == profileId } }
        override suspend fun clear() { rows.clear() }
        override suspend fun count() = rows.size
    }

    private class FakeDownloadDao : DownloadDao {
        private val rows = linkedMapOf<String, DownloadEntity>()
        override fun observeAll(): Flow<List<DownloadEntity>> = MutableStateFlow(rows.values.toList())
        override fun observeCompleted(): Flow<List<DownloadEntity>> = MutableStateFlow(emptyList())
        override suspend fun byId(id: String) = rows[id]
        override fun observeById(id: String): Flow<DownloadEntity?> = MutableStateFlow(rows[id])
        override suspend fun completed() = emptyList<DownloadEntity>()
        override suspend fun pending() = emptyList<DownloadEntity>()
        override suspend fun hasPending() = false
        override suspend fun requeueInterrupted(waitingWifi: String) = Unit
        override suspend fun nextQueued(limit: Int) = emptyList<DownloadEntity>()
        override suspend fun byGroup(groupId: String) = emptyList<DownloadEntity>()
        override suspend fun completedIds() = emptyList<String>()
        override suspend fun updateDurationIfZero(songId: String, durationSec: Int): Int {
            val e = rows[songId] ?: return 0
            if (e.durationSec > 0) return 0
            rows[songId] = e.copy(durationSec = durationSec)
            return 1
        }
        override suspend fun upsert(track: DownloadEntity) { rows[track.songId] = track }
        override suspend fun upsertAll(tracks: List<DownloadEntity>) { tracks.forEach { rows[it.songId] = it } }
        override suspend fun setStatus(id: String, status: String, error: String?) {
            rows[id]?.let { rows[id] = it.copy(status = status, error = error) }
        }
        override suspend fun setProgress(id: String, bytes: Long, progress: Float, tempPath: String?, status: String) = Unit
        override suspend fun markCompleted(id: String, filePath: String, size: Long, now: Long) = Unit
        override suspend fun clearPending() = Unit
        override suspend fun partialFilePaths() = emptyList<String>()
        override suspend fun byProfile(profileId: String) = rows.values.filter { it.profileId == profileId }
        override suspend fun deleteByProfile(profileId: String) = Unit
        override suspend fun delete(id: String) { rows.remove(id) }
        override suspend fun clear() { rows.clear() }
        override suspend fun completedCoverCount(coverArtId: String) = 0
        override suspend fun missingCoverArtIds() = emptyList<String>()
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()
        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (map[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false
            override fun putString(k: String?, v: String?) = apply { if (k != null) pending[k] = v }
            override fun putStringSet(k: String?, v: MutableSet<String>?) = apply { if (k != null) pending[k] = v }
            override fun putInt(k: String?, v: Int) = apply { if (k != null) pending[k] = v }
            override fun putLong(k: String?, v: Long) = apply { if (k != null) pending[k] = v }
            override fun putFloat(k: String?, v: Float) = apply { if (k != null) pending[k] = v }
            override fun putBoolean(k: String?, v: Boolean) = apply { if (k != null) pending[k] = v }
            override fun remove(k: String?) = apply { if (k != null) pending[k] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) map.clear()
                pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
            }
        }
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }

    private class FakeLocalPlaylistDao : LocalPlaylistDao {
        private val playlists = linkedMapOf<String, LocalPlaylistEntity>()
        private val tracks = mutableListOf<LocalPlaylistTrackEntity>()
        private var nextId = 1L
        override fun observePlaylists(): Flow<List<LocalPlaylistEntity>> = MutableStateFlow(playlists.values.toList())
        override suspend fun allPlaylists() = playlists.values.toList()
        override suspend fun playlistById(playlistId: String) = playlists[playlistId]
        override suspend fun searchPlaylists(query: String) = emptyList<LocalPlaylistEntity>()
        override suspend fun upsertPlaylist(playlist: LocalPlaylistEntity) { playlists[playlist.playlistId] = playlist }
        override suspend fun renamePlaylist(playlistId: String, name: String, updatedAtMs: Long) = Unit
        override suspend fun touchPlaylist(playlistId: String, updatedAtMs: Long) = Unit
        override suspend fun deletePlaylist(playlistId: String) { playlists.remove(playlistId) }
        override suspend fun tracksForPlaylist(playlistId: String) = tracks.filter { it.playlistId == playlistId }
        override fun observeTracksForPlaylist(playlistId: String): Flow<List<LocalPlaylistTrackEntity>> = MutableStateFlow(emptyList())
        override suspend fun allTracks() = tracks.toList()
        override suspend fun entriesByTrackId(trackId: String) = tracks.filter { it.trackId == trackId }
        override suspend fun updateTrackJson(entryId: Long, trackJson: String) {
            val idx = tracks.indexOfFirst { it.entryId == entryId }
            if (idx >= 0) tracks[idx] = tracks[idx].copy(trackJson = trackJson)
        }
        override suspend fun maxPosition(playlistId: String) = tracks.filter { it.playlistId == playlistId }.maxOfOrNull { it.position } ?: -1
        override suspend fun trackCount(playlistId: String) = tracks.count { it.playlistId == playlistId }
        override suspend fun insertTracks(tracks: List<LocalPlaylistTrackEntity>): List<Long> =
            tracks.map { item ->
                val id = nextId++
                this.tracks += item.copy(entryId = id)
                id
            }
        override suspend fun deleteEntries(entryIds: List<Long>) = Unit
        override suspend fun deleteByPositions(playlistId: String, positions: List<Int>) = Unit
        override suspend fun clearPlaylistTracks(playlistId: String) = Unit
        override suspend fun updatePosition(entryId: Long, position: Int) = Unit
        override suspend fun playlistIdsContainingProfile(profileId: String) = emptyList<String>()
    }
}
