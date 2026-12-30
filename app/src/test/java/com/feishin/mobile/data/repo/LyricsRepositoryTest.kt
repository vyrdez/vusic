package com.feishin.mobile.data.repo

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.LyricLine
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsKind
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.data.auth.CredentialsStore
import com.feishin.mobile.data.auth.ProfileStore
import com.feishin.mobile.data.db.LyricsCacheDao
import com.feishin.mobile.data.db.LyricsCacheEntity
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.LyricsProvider
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LyricsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun stubContext(): Context = object : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private fun sampleTrack(id: String = "p1:song-1"): Track = Track(
        id = id,
        title = "Track One",
        album = "Album",
        albumId = null,
        artist = "Artist",
        artistId = null,
        coverArt = null,
        durationSec = 180,
        trackNo = 1,
        year = 2024,
        genre = null,
        suffix = "flac",
        starred = false,
    )

    private fun syncedLyrics(text: String, source: LyricsSource): Lyrics = Lyrics(
        lines = listOf(LyricLine(1000L, text)),
        kind = LyricsKind.SYNCED,
        source = source,
    )

    private fun newStores(scope: CoroutineScope): Pair<ProfileStore, SettingsStore> {
        val settings = SettingsStore(
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { File(tmp.root, "settings_${UUID.randomUUID()}.preferences_pb") },
            ),
        )
        val profiles = ProfileStore(
            prefs = InMemorySharedPreferences(),
            legacyCredentials = CredentialsStore(stubContext()),
            settings = settings,
        )
        return profiles to settings
    }

    private fun newRepo(
        cache: LyricsCacheDao,
        profileStore: ProfileStore,
        settingsStore: SettingsStore,
        lrclib: LyricsProvider = FakeLyricsProvider(),
        betterLyrics: LyricsProvider = FakeLyricsProvider(),
        kugou: LyricsProvider = FakeLyricsProvider(),
        navidrome: LyricsProvider = FakeLyricsProvider(),
        jellyfin: LyricsProvider = FakeLyricsProvider(),
        fileTags: LyricsProvider = FakeLyricsProvider(),
    ): LyricsRepository = LyricsRepository(
        cache = cache,
        lrclib = lrclib,
        betterLyrics = betterLyrics,
        kugou = kugou,
        navidrome = navidrome,
        jellyfin = jellyfin,
        fileTags = fileTags,
        profileStore = profileStore,
        settingsStore = settingsStore,
        json = json,
        context = stubContext(),
    )

    private fun encode(lyrics: Lyrics): String =
        Json(json) { encodeDefaults = true }.encodeToString(Lyrics.serializer(), lyrics)

    @Test
    fun disabledCachedKugou_isNotReturned_andQueriesEnabledProvider() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        settings.setLyricsProviderOrder(listOf("BETTER_LYRICS", "LRCLIB", "KUGOU"))
        settings.setLyricsProviderEnabled(setOf("BETTER_LYRICS", "LRCLIB"))

        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val key = newRepo(cache, profiles, settings).cacheKeyForTrack(track)
        cache.put(LyricsCacheEntity(key, encode(syncedLyrics("KuGou cached", LyricsSource.KUGOU)), updatedAt = 100L))

        val better = FakeLyricsProvider(Result.Ok(syncedLyrics("Better line", LyricsSource.BETTER_LYRICS)))
        val kugou = FakeLyricsProvider(Result.Ok(syncedLyrics("KuGou fresh", LyricsSource.KUGOU)))
        val repo = newRepo(cache, profiles, settings, betterLyrics = better, kugou = kugou)

        val res = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.BETTER_LYRICS, res.value.source)
        assertEquals("Better line", res.value.lines.single().text)
        assertEquals(1, better.calls)
        assertEquals(0, kugou.calls)
    }

    @Test
    fun reorderedLadder_upgradesRank2LrclibToBetterLyrics_andSecondFetchHitsCache() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val key = newRepo(cache, profiles, settings).cacheKeyForTrack(track)
        cache.put(LyricsCacheEntity(key, encode(syncedLyrics("LRCLIB line", LyricsSource.LRCLIB)), updatedAt = 100L))

        settings.setLyricsProviderOrder(listOf("BETTER_LYRICS", "LRCLIB"))
        settings.setLyricsProviderEnabled(setOf("BETTER_LYRICS", "LRCLIB"))
        val changedAt = settings.flow.first().lyricsLadderChangedAtMs
        assertTrue(changedAt > 100L)

        val better = FakeLyricsProvider(Result.Ok(syncedLyrics("Better upgraded", LyricsSource.BETTER_LYRICS)))
        val lrclib = FakeLyricsProvider(Result.Ok(syncedLyrics("LRCLIB fresh", LyricsSource.LRCLIB)))
        val repo = newRepo(cache, profiles, settings, lrclib = lrclib, betterLyrics = better)

        val first = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.BETTER_LYRICS, first.value.source)
        assertEquals("Better upgraded", first.value.lines.single().text)
        assertEquals(1, better.calls)
        assertEquals(0, lrclib.calls)
        val stored = cache.getEntry(key)
        assertNotNull(stored)
        assertTrue(stored!!.updatedAt >= changedAt)

        val second = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.BETTER_LYRICS, second.value.source)
        assertEquals(1, better.calls)
        assertEquals(0, lrclib.calls)
    }

    @Test
    fun reorderedLadder_noHigherMatch_restampsCacheAndAvoidsRepeatedNetworkCalls() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val key = newRepo(cache, profiles, settings).cacheKeyForTrack(track)
        cache.put(LyricsCacheEntity(key, encode(syncedLyrics("LRCLIB line", LyricsSource.LRCLIB)), updatedAt = 100L))

        settings.setLyricsProviderOrder(listOf("BETTER_LYRICS", "LRCLIB"))
        settings.setLyricsProviderEnabled(setOf("BETTER_LYRICS", "LRCLIB"))
        val changedAt = settings.flow.first().lyricsLadderChangedAtMs

        val better = FakeLyricsProvider(Result.Ok(Lyrics(kind = LyricsKind.NONE)))
        val repo = newRepo(cache, profiles, settings, betterLyrics = better)

        val first = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.LRCLIB, first.value.source)
        assertEquals(1, better.calls)
        assertTrue(cache.getEntry(key)!!.updatedAt >= changedAt)

        val second = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.LRCLIB, second.value.source)
        assertEquals(1, better.calls)
    }

    @Test
    fun negativeCache_isBypassedWhenLadderChangedAfterUpdatedAt() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val key = newRepo(cache, profiles, settings).cacheKeyForTrack(track)
        val recentBeforeChange = System.currentTimeMillis() - 10_000L
        val none = Lyrics(emptyList(), 0, LyricsKind.NONE, source = LyricsSource.CACHE)
        cache.put(LyricsCacheEntity(key, encode(none), updatedAt = recentBeforeChange))

        settings.setLyricsProviderOrder(listOf("BETTER_LYRICS", "LRCLIB"))
        settings.setLyricsProviderEnabled(setOf("BETTER_LYRICS", "LRCLIB"))

        val better = FakeLyricsProvider(Result.Ok(syncedLyrics("Found after toggle", LyricsSource.BETTER_LYRICS)))
        val repo = newRepo(cache, profiles, settings, betterLyrics = better)

        val res = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.BETTER_LYRICS, res.value.source)
        assertEquals("Found after toggle", res.value.lines.single().text)
        assertEquals(1, better.calls)
    }

    @Test
    fun disabledCachedKugou_offlineMode_returnsNoneAndDoesNotPoisonCache() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        settings.setOfflineMode(true)
        settings.setLyricsProviderOrder(listOf("BETTER_LYRICS", "KUGOU"))
        settings.setLyricsProviderEnabled(setOf("BETTER_LYRICS"))

        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val key = newRepo(cache, profiles, settings).cacheKeyForTrack(track)
        val kugouJson = encode(syncedLyrics("KuGou cached", LyricsSource.KUGOU))
        cache.put(LyricsCacheEntity(key, kugouJson, updatedAt = 100L))

        val better = FakeLyricsProvider(Result.Ok(syncedLyrics("Better online", LyricsSource.BETTER_LYRICS)))
        val repo = newRepo(cache, profiles, settings, betterLyrics = better)

        val res = repo.getLyrics(track) as Result.Ok
        assertTrue(res.value.isNone)
        assertEquals(0, better.calls)
        // Offline read must not overwrite cache with a 7-day negative NONE entry
        assertEquals(kugouJson, cache.get(key))
    }

    @Test
    fun customUserCacheLyrics_remainUntouchedWhenAllProvidersDisabled() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        settings.setLyricsProviderEnabled(emptySet())

        val track = sampleTrack()
        val cache = InMemoryLyricsCacheDao()
        val better = FakeLyricsProvider(Result.Ok(syncedLyrics("Should not fetch", LyricsSource.BETTER_LYRICS)))
        val repo = newRepo(cache, profiles, settings, betterLyrics = better)

        val custom = syncedLyrics("User edited line", LyricsSource.CACHE)
        repo.saveCustomLyrics(track, custom)

        val res = repo.getLyrics(track) as Result.Ok
        assertEquals(LyricsSource.CACHE, res.value.source)
        assertEquals("User edited line", res.value.lines.single().text)
        assertEquals(0, better.calls)
    }

    @Test
    fun purgeProviderCache_localDataDeletesBothServerAndFileTags_andNeverCache() = runTest {
        val (profiles, settings) = newStores(backgroundScope)
        val cache = InMemoryLyricsCacheDao()
        val repo = newRepo(cache, profiles, settings)

        cache.put(LyricsCacheEntity("k1", encode(syncedLyrics("s1", LyricsSource.SERVER_METADATA)), 1L))
        cache.put(LyricsCacheEntity("k2", encode(syncedLyrics("s2", LyricsSource.FILE_TAGS)), 1L))
        cache.put(LyricsCacheEntity("k3", encode(syncedLyrics("s3", LyricsSource.KUGOU)), 1L))
        cache.put(LyricsCacheEntity("k4", encode(syncedLyrics("s4", LyricsSource.LRCLIB)), 1L))
        cache.put(LyricsCacheEntity("k5", encode(syncedLyrics("s5", LyricsSource.CACHE)), 1L))

        val deletedLocal = repo.purgeProviderCache("LOCAL_DATA")
        assertEquals(2, deletedLocal)
        assertNull(cache.get("k1"))
        assertNull(cache.get("k2"))
        assertNotNull(cache.get("k3"))
        assertNotNull(cache.get("k4"))
        assertNotNull(cache.get("k5"))

        val deletedLrclib = repo.purgeProviderCache("LRCLIB")
        assertEquals(1, deletedLrclib)
        assertNull(cache.get("k4"))

        assertEquals(0, repo.purgeProviderCache("CACHE"))
        assertNotNull(cache.get("k5"))
    }

    private class FakeLyricsProvider(
        private val response: Result<Lyrics> = Result.Ok(Lyrics(kind = LyricsKind.NONE)),
    ) : LyricsProvider {
        var calls: Int = 0
        override suspend fun lyricsForSong(
            songId: String,
            title: String,
            artist: String,
            album: String?,
            durationMs: Long,
            localUri: String?,
            localModifiedSec: Long,
        ): Result<Lyrics> {
            calls++
            return response
        }
    }

    private class InMemoryLyricsCacheDao : LyricsCacheDao {
        private val entries = mutableMapOf<String, LyricsCacheEntity>()

        override suspend fun getEntry(id: String): LyricsCacheEntity? = entries[id]
        override suspend fun get(id: String): String? = entries[id]?.json
        override suspend fun put(entry: LyricsCacheEntity) {
            entries[entry.songId] = entry
        }
        override suspend fun remove(id: String) {
            entries.remove(id)
        }
        override suspend fun deleteByProfile(profileId: String) {
            entries.entries.removeAll { it.value.profileId == profileId }
        }
        override suspend fun deleteBySource(source: String): Int {
            val needle = "\"source\":\"$source\""
            val before = entries.size
            entries.entries.removeAll { it.value.json.contains(needle) }
            return before - entries.size
        }
        override suspend fun clear() {
            entries.clear()
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            @Suppress("UNCHECKED_CAST")
            return (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        }
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor(data)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private class Editor(private val target: MutableMap<String, Any?>) : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) target.clear()
                pending.forEach { (k, v) -> if (v == null) target.remove(k) else target[k] = v }
            }
        }
    }
}
