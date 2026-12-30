package com.feishin.mobile.data.cache

import com.feishin.mobile.data.db.CachedTrackDao
import com.feishin.mobile.data.db.CachedTrackEntity
import com.feishin.mobile.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CachedTrackStoreTest {

    private class FakeCachedTrackDao : CachedTrackDao {
        private val rows = linkedMapOf<String, CachedTrackEntity>()
        private val flow = MutableStateFlow<List<CachedTrackEntity>>(emptyList())

        override fun observeAll(): Flow<List<CachedTrackEntity>> = flow
        override suspend fun all(): List<CachedTrackEntity> = rows.values.toList()
        override suspend fun byProfile(profileId: String): List<CachedTrackEntity> =
            rows.values.filter { it.profileId == profileId }
        override suspend fun byId(id: String): CachedTrackEntity? = rows[id]
        override suspend fun upsert(track: CachedTrackEntity) {
            rows[track.songId] = track
            flow.value = rows.values.toList()
        }
        override suspend fun touchPlayed(id: String, now: Long) {
            rows[id]?.let { rows[id] = it.copy(lastPlayedAt = now) }
            flow.value = rows.values.toList()
        }
        override suspend fun updateDurationIfZero(songId: String, durationSec: Int): Int {
            val existing = rows[songId] ?: return 0
            if (existing.durationSec > 0) return 0
            rows[songId] = existing.copy(durationSec = durationSec)
            flow.value = rows.values.toList()
            return 1
        }
        override suspend fun delete(id: String) {
            rows.remove(id)
            flow.value = rows.values.toList()
        }
        override suspend fun deleteByProfile(profileId: String) {
            rows.entries.removeAll { it.value.profileId == profileId }
            flow.value = rows.values.toList()
        }
        override suspend fun clear() {
            rows.clear()
            flow.value = emptyList()
        }
        override suspend fun count(): Int = rows.size
    }

    private val fakeBytes = object : CacheBytes {
        override fun isCached(cacheKey: String, sizeBytes: Long): Boolean = true
        override fun removeResource(cacheKey: String) = Unit
    }

    private fun track(id: String, durationSec: Int) = Track(
        id = id,
        title = "Title $id",
        album = "Album",
        albumId = "a1",
        artist = "Artist",
        artistId = "ar1",
        coverArt = null,
        durationSec = durationSec,
        trackNo = 1,
        year = 2026,
        genre = "Electronic",
        suffix = "opus",
        starred = false,
    )

    @Test
    fun `backfillDuration updates zero duration to positive`() = runTest {
        val dao = FakeCachedTrackDao()
        val store = CachedTrackStore(dao, fakeBytes)
        store.recordCached(track("gd1:s1", durationSec = 0), cacheKey = "k1", sizeBytes = 1024L)

        store.backfillDuration("gd1:s1", 213)

        assertEquals(213, store.get("gd1:s1")?.durationSec)
    }

    @Test
    fun `backfillDuration never overwrites existing positive duration`() = runTest {
        val dao = FakeCachedTrackDao()
        val store = CachedTrackStore(dao, fakeBytes)
        store.recordCached(track("gd1:s2", durationSec = 180), cacheKey = "k2", sizeBytes = 2048L)

        store.backfillDuration("gd1:s2", 240)
        store.backfillDuration("gd1:s2", 0)

        assertEquals(180, store.get("gd1:s2")?.durationSec)
    }

    @Test
    fun `backfillDuration ignores non-positive values`() = runTest {
        val dao = FakeCachedTrackDao()
        val store = CachedTrackStore(dao, fakeBytes)
        store.recordCached(track("gd1:s3", durationSec = 0), cacheKey = "k3", sizeBytes = 512L)

        store.backfillDuration("gd1:s3", 0)
        store.backfillDuration("gd1:s3", -15)

        assertEquals(0, store.get("gd1:s3")?.durationSec)
    }
}
