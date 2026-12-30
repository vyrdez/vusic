package com.feishin.mobile.data.repo

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsCacheKey
import com.feishin.mobile.core.network.LyricsKind
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.data.auth.ProfileStore
import com.feishin.mobile.data.db.LyricsCacheDao
import com.feishin.mobile.data.db.LyricsCacheEntity
import com.feishin.mobile.data.lyrics.BetterLyricsProvider
import com.feishin.mobile.data.lyrics.BiniLyricsProvider
import com.feishin.mobile.data.lyrics.DriveEmbeddedLyricsProvider
import com.feishin.mobile.data.lyrics.FileTagLyricsProvider
import com.feishin.mobile.data.lyrics.KuGouLyricsProvider
import com.feishin.mobile.data.lyrics.LrcRedLyricsProvider
import com.feishin.mobile.data.lyrics.LrclibLyricsProvider
import com.feishin.mobile.data.lyrics.LyprioLyricsProvider
import com.feishin.mobile.data.lyrics.MusixmatchLyricsProvider
import com.feishin.mobile.data.lyrics.UnisonLyricsProvider
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.LyricsProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json

@Singleton
class LyricsRepository private constructor(
    private val cache: LyricsCacheDao,
    private val lrclib: LyricsProvider,
    private val betterLyrics: LyricsProvider,
    private val unison: LyricsProvider,
    private val biniLyrics: LyricsProvider,
    private val lyprio: LyricsProvider,
    private val lrcRed: LyricsProvider,
    private val musixmatch: LyricsProvider,
    private val kugou: LyricsProvider,
    private val navidrome: LyricsProvider,
    private val jellyfin: LyricsProvider,
    private val driveLyricsProvider: LyricsProvider,
    private val fileTags: LyricsProvider,
    private val profileStore: ProfileStore,
    private val settingsStore: SettingsStore,
    private val json: Json,
    private val context: Context,
) {
    @Inject
    constructor(
        cache: LyricsCacheDao,
        lrclib: LrclibLyricsProvider,
        betterLyrics: BetterLyricsProvider,
        unison: UnisonLyricsProvider,
        biniLyrics: BiniLyricsProvider,
        lyprio: LyprioLyricsProvider,
        lrcRed: LrcRedLyricsProvider,
        musixmatch: MusixmatchLyricsProvider,
        kugou: KuGouLyricsProvider,
        navidrome: NavidromeLyricsProvider,
        jellyfin: JellyfinLyricsProvider,
        driveLyricsProvider: DriveEmbeddedLyricsProvider,
        fileTags: FileTagLyricsProvider,
        profileStore: ProfileStore,
        settingsStore: SettingsStore,
        json: Json,
        @ApplicationContext context: Context,
    ) : this(
        cache = cache,
        lrclib = lrclib as LyricsProvider,
        betterLyrics = betterLyrics as LyricsProvider,
        unison = unison as LyricsProvider,
        biniLyrics = biniLyrics as LyricsProvider,
        lyprio = lyprio as LyricsProvider,
        lrcRed = lrcRed as LyricsProvider,
        musixmatch = musixmatch as LyricsProvider,
        kugou = kugou as LyricsProvider,
        navidrome = navidrome as LyricsProvider,
        jellyfin = jellyfin as LyricsProvider,
        driveLyricsProvider = driveLyricsProvider as LyricsProvider,
        fileTags = fileTags as LyricsProvider,
        profileStore = profileStore,
        settingsStore = settingsStore,
        json = json,
        context = context,
    )

    internal constructor(
        cache: LyricsCacheDao,
        lrclib: LyricsProvider,
        betterLyrics: LyricsProvider,
        unison: LyricsProvider = NoopLyricsProvider,
        biniLyrics: LyricsProvider = NoopLyricsProvider,
        lyprio: LyricsProvider = NoopLyricsProvider,
        lrcRed: LyricsProvider = NoopLyricsProvider,
        musixmatch: LyricsProvider = NoopLyricsProvider,
        kugou: LyricsProvider,
        navidrome: LyricsProvider,
        jellyfin: LyricsProvider,
        driveLyricsProvider: LyricsProvider = NoopLyricsProvider,
        fileTags: LyricsProvider,
        profileStore: ProfileStore,
        settingsStore: SettingsStore,
        json: Json,
        context: Context,
        @Suppress("UNUSED_PARAMETER") forTest: Unit = Unit,
    ) : this(
        cache = cache,
        lrclib = lrclib,
        betterLyrics = betterLyrics,
        unison = unison,
        biniLyrics = biniLyrics,
        lyprio = lyprio,
        lrcRed = lrcRed,
        musixmatch = musixmatch,
        kugou = kugou,
        navidrome = navidrome,
        jellyfin = jellyfin,
        driveLyricsProvider = driveLyricsProvider,
        fileTags = fileTags,
        profileStore = profileStore,
        settingsStore = settingsStore,
        json = json,
        context = context,
    )

    private object NoopLyricsProvider : LyricsProvider {
        override suspend fun lyricsForSong(
            songId: String,
            title: String,
            artist: String,
            album: String?,
            durationMs: Long,
            localUri: String?,
            localModifiedSec: Long,
        ): Result<Lyrics> = Result.Ok(Lyrics(kind = LyricsKind.NONE))
    }
    /** 7-day TTL for negative cache entries ("nothing found"). */
    private val negativeTtlMs = 7 * 24 * 60 * 60 * 1000L

    /** Total lookup budget per song across all providers before giving up (25s for 9-provider chain). */
    private val totalLookupBudgetMs = 25_000L

    /** Global mutex to ensure requests across all providers are strictly sequential. */
    private val globalLookupMutex = Mutex()

    /** Guard against multiple simultaneous lookups for the same song. */
    private val lookupLocks = ConcurrentHashMap<String, Mutex>()

    /** In-memory tracking of transient network failures within this app session. */
    private val sessionFailedKeys = ConcurrentHashMap.newKeySet<String>()

    /** Always encode default fields (e.g. LyricsSource.LRCLIB) so SQL deleteBySource matches every row. */
    private val cacheEncodeJson = Json(json) { encodeDefaults = true }

    fun cacheKeyForTrack(track: Track): String = LyricsCacheKey.of(track)

    private fun trackProfileId(track: Track): String =
        GlobalId.profileIdOrNull(track.id) ?: "p1"

    private fun LyricsSource.toProviderId(): String? = when (this) {
        LyricsSource.BETTER_LYRICS -> "BETTER_LYRICS"
        LyricsSource.LRCLIB -> "LRCLIB"
        LyricsSource.BINILYRICS -> "BINILYRICS"
        LyricsSource.UNISON -> "UNISON"
        LyricsSource.LYPRIO -> "LYPRIO"
        LyricsSource.LRC_RED -> "LRC_RED"
        LyricsSource.MUSIXMATCH -> "MUSIXMATCH"
        LyricsSource.KUGOU -> "KUGOU"
        LyricsSource.SERVER_METADATA,
        LyricsSource.FILE_TAGS -> "LOCAL_DATA"
        LyricsSource.CACHE -> null
    }

    private fun resolveCachedLyrics(cachedLyrics: Lyrics): Lyrics {
        val needsRomanize = cachedLyrics.lines.any {
            it.romanizedText == null && com.feishin.mobile.data.lyrics.Romanizer.hasRomanizableScript(it.text)
        }
        return if (needsRomanize) {
            com.feishin.mobile.data.lyrics.Romanizer.romanizeLyrics(cachedLyrics)
        } else {
            cachedLyrics
        }
    }

    suspend fun getLyrics(track: Track, bypassCache: Boolean = false): Result<Lyrics> = withContext(Dispatchers.IO) {
        val key = cacheKeyForTrack(track)
        val lock = lookupLocks.computeIfAbsent(key) { Mutex() }

        lock.withLock {
            val settings = settingsStore.flow.first()
            val enabledOrder = settings.lyricsProviderOrder.filter { it in settings.lyricsProviderEnabled }
            val isOnlineAllowed = settings.lyricsFetchOnline &&
                !settings.offlineMode &&
                isNetworkAvailable()

            var fallbackCachedLyrics: Lyrics? = null
            var providersToQuery: List<String> = enabledOrder
            var ladderInvalidated = false
            var skipNegativeCacheWrite = false

            // 1. Check local cache unless explicitly bypassing
            if (!bypassCache) {
                val cachedEntry = runCatching { cache.getEntry(key) }.getOrNull()
                if (cachedEntry != null) {
                    val cachedLyrics = runCatching {
                        json.decodeFromString<Lyrics>(cachedEntry.json)
                    }.getOrNull()

                    if (cachedLyrics != null) {
                        val entryInvalidated = cachedEntry.updatedAt < settings.lyricsLadderChangedAtMs
                        if (cachedLyrics.isNone) {
                            ladderInvalidated = entryInvalidated
                            val age = System.currentTimeMillis() - cachedEntry.updatedAt
                            if (!entryInvalidated && age < negativeTtlMs) {
                                return@withContext Result.Ok(cachedLyrics)
                            }
                            // Expired or ladder-invalidated negative entry: fall through to re-query
                        } else {
                            val cachedProviderId = cachedLyrics.source.toProviderId()
                            when {
                                // Custom user-edited lyrics (CACHE) stay untouched regardless of provider toggles
                                cachedProviderId == null -> {
                                    return@withContext Result.Ok(resolveCachedLyrics(cachedLyrics))
                                }
                                // Case 1: cached provider has been disabled — never return it
                                cachedProviderId !in settings.lyricsProviderEnabled -> {
                                    ladderInvalidated = true
                                    skipNegativeCacheWrite = !isOnlineAllowed
                                    providersToQuery = enabledOrder
                                }
                                // Case 2: ladder changed and a higher-priority enabled provider exists
                                entryInvalidated -> {
                                    val cachedRank = enabledOrder.indexOf(cachedProviderId)
                                    val higherProviders = if (cachedRank > 0) enabledOrder.subList(0, cachedRank) else emptyList()
                                    val canCheckHigher = higherProviders.isNotEmpty() &&
                                        !sessionFailedKeys.contains(key) &&
                                        (isOnlineAllowed || "LOCAL_DATA" in higherProviders)
                                    if (canCheckHigher) {
                                        ladderInvalidated = true
                                        fallbackCachedLyrics = cachedLyrics
                                        providersToQuery = higherProviders
                                    } else {
                                        return@withContext Result.Ok(resolveCachedLyrics(cachedLyrics))
                                    }
                                }
                                else -> {
                                    return@withContext Result.Ok(resolveCachedLyrics(cachedLyrics))
                                }
                            }
                        }
                    }
                }
            }

            // Check if transient failure occurred this session and we aren't bypassing
            if (!bypassCache && !ladderInvalidated && sessionFailedKeys.contains(key)) {
                return@withContext Result.Ok(Lyrics(emptyList(), 0, LyricsKind.NONE, source = LyricsSource.CACHE))
            }

            val durationMs = track.durationSec.toLong() * 1000L

            // Run sequential chain inside global mutex with total 25s budget
            var finalLyrics: Lyrics? = null
            var transientError: Result.Err? = null
            var budgetExpired = false

            globalLookupMutex.withLock {
                val finished = withTimeoutOrNull(totalLookupBudgetMs) {
                    var bestSynced: Lyrics? = null
                    var plainCandidate: Lyrics? = null

                    for (providerId in providersToQuery) {
                        // Providers use blocking OkHttp, which ignores cancellation
                        // until the call returns; at least stop between providers.
                        currentCoroutineContext().ensureActive()
                        val isOnlineProvider = providerId != "LOCAL_DATA"
                        if (isOnlineProvider && !isOnlineAllowed) {
                            continue
                        }

                        val provider: LyricsProvider = when (providerId) {
                            "LRCLIB" -> lrclib
                            "BETTER_LYRICS" -> betterLyrics
                            "UNISON" -> unison
                            "BINILYRICS" -> biniLyrics
                            "LYPRIO" -> lyprio
                            "LRC_RED" -> lrcRed
                            "MUSIXMATCH" -> musixmatch
                            "KUGOU" -> kugou
                            "LOCAL_DATA" -> when {
                                track.isLocal -> fileTags
                                else -> when (GlobalId.profileIdOrNull(track.id)?.let { profileStore.byId(it)?.type }) {
                                    BackendType.JELLYFIN -> jellyfin
                                    BackendType.GOOGLE_DRIVE -> driveLyricsProvider
                                    else -> navidrome
                                }
                            }
                            else -> continue
                        }

                        // One broken provider must not kill the rest of the chain.
                        val result = runCatching {
                            provider.lyricsForSong(
                                songId = track.id,
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                durationMs = durationMs,
                                localUri = track.localUri,
                                localModifiedSec = track.localModifiedSec,
                            )
                        }.getOrElse { e ->
                            // Cancellation is not a provider failure: let the
                            // timeout end the chain instead of trying the next one.
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            Result.Err(e.message ?: e::class.simpleName ?: "lyrics provider failed")
                        }

                        when (result) {
                            is Result.Ok -> {
                                val lyrics = result.value
                                if (lyrics.isSynced) {
                                    val hasWords = lyrics.lines.any { it.words.isNotEmpty() }
                                    if (settings.lyricsPreferWordByWord) {
                                        if (bestSynced == null) {
                                            bestSynced = lyrics
                                            if (hasWords) break // Found word-timed lyrics, best possible
                                        } else if (!bestSynced.lines.any { it.words.isNotEmpty() } && hasWords) {
                                            bestSynced = lyrics
                                            break // Upgraded line-synced to word-synced!
                                        }
                                    } else {
                                        // First line-synced wins
                                        bestSynced = lyrics
                                        break
                                    }
                                } else if (lyrics.isPlain && plainCandidate == null) {
                                    plainCandidate = lyrics
                                }
                            }
                            is Result.Err -> {
                                if (transientError == null) transientError = result
                            }
                        }
                    }

                    finalLyrics = bestSynced ?: plainCandidate
                }
                budgetExpired = finished == null
            }

            // Persist & Return
            val cacheStampMs = maxOf(System.currentTimeMillis(), settings.lyricsLadderChangedAtMs)
            val fallback = fallbackCachedLyrics
            val shouldUpgrade = finalLyrics != null && !finalLyrics!!.isNone && (
                fallback == null ||
                    finalLyrics!!.isSynced ||
                    (!fallback.isSynced && finalLyrics!!.isPlain)
                )
            if (shouldUpgrade) {
                sessionFailedKeys.remove(key)
                val processed = com.feishin.mobile.data.lyrics.Romanizer.romanizeLyrics(finalLyrics!!)
                runCatching {
                    val encoded = cacheEncodeJson.encodeToString(Lyrics.serializer(), processed)
                    cache.put(LyricsCacheEntity(key, encoded, cacheStampMs, profileId = trackProfileId(track)))
                }
                return@withContext Result.Ok(processed)
            } else if (fallback != null) {
                if (transientError != null || budgetExpired) {
                    // Keep valid enabled fallback without bumping updatedAt, guard against same-session retries
                    sessionFailedKeys.add(key)
                    return@withContext Result.Ok(resolveCachedLyrics(fallback))
                }
                // Confirmed no higher-priority provider matched: re-stamp so future fetches hit cache cleanly
                val resolved = resolveCachedLyrics(fallback)
                runCatching {
                    val encoded = cacheEncodeJson.encodeToString(Lyrics.serializer(), resolved)
                    cache.put(LyricsCacheEntity(key, encoded, cacheStampMs, profileId = trackProfileId(track)))
                }
                return@withContext Result.Ok(resolved)
            } else if (transientError != null || budgetExpired) {
                // Do NOT cache transient errors or an exhausted time budget
                // negatively in Room; remember in session guard only.
                sessionFailedKeys.add(key)
                return@withContext transientError ?: Result.Err("Lyrics lookup timed out")
            } else {
                // Definitive nothing found: cache negative result with 7-day TTL (unless offline after disabling cached provider)
                val emptyLyrics = Lyrics(emptyList(), 0, LyricsKind.NONE, source = LyricsSource.CACHE)
                if (!skipNegativeCacheWrite) {
                    runCatching {
                        val encoded = cacheEncodeJson.encodeToString(Lyrics.serializer(), emptyLyrics)
                        cache.put(LyricsCacheEntity(key, encoded, cacheStampMs, profileId = trackProfileId(track)))
                    }
                }
                return@withContext Result.Ok(emptyLyrics)
            }
        }
    }

    /** Quietly prefetches lyrics for the upcoming track when on an unmetered connection. */
    suspend fun prefetch(track: Track) = withContext(Dispatchers.IO) {
        if (!isUnmeteredConnection()) return@withContext
        val key = cacheKeyForTrack(track)
        if (sessionFailedKeys.contains(key)) return@withContext
        getLyrics(track, bypassCache = false)
    }

    suspend fun saveCustomLyrics(track: Track, lyrics: Lyrics) = withContext(Dispatchers.IO) {
        val key = cacheKeyForTrack(track)
        sessionFailedKeys.remove(key)
        val processed = com.feishin.mobile.data.lyrics.Romanizer.romanizeLyrics(lyrics)
        val encoded = cacheEncodeJson.encodeToString(Lyrics.serializer(), processed)
        cache.put(LyricsCacheEntity(key, encoded, System.currentTimeMillis(), profileId = trackProfileId(track)))
    }

    suspend fun removeCached(track: Track) = withContext(Dispatchers.IO) {
        val key = cacheKeyForTrack(track)
        cache.remove(key)
        sessionFailedKeys.remove(key)
    }

    suspend fun purgeProviderCache(providerId: String): Int = withContext(Dispatchers.IO) {
        val sources = when (providerId.trim()) {
            "LOCAL_DATA" -> listOf("SERVER_METADATA", "FILE_TAGS")
            "BETTER_LYRICS",
            "LRCLIB",
            "BINILYRICS",
            "UNISON",
            "LYPRIO",
            "LRC_RED",
            "MUSIXMATCH",
            "KUGOU",
            -> listOf(providerId.trim())
            else -> emptyList()
        }
        var deleted = 0
        for (source in sources) {
            deleted += runCatching { cache.deleteBySource(source) }.getOrDefault(0)
        }
        deleted
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cache.clear()
        sessionFailedKeys.clear()
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = runCatching { context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }.getOrNull() ?: return true
        val active = runCatching { cm.activeNetwork }.getOrNull() ?: return true
        val caps = runCatching { cm.getNetworkCapabilities(active) }.getOrNull() ?: return true
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isUnmeteredConnection(): Boolean {
        val cm = runCatching { context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }.getOrNull() ?: return true
        val active = runCatching { cm.activeNetwork }.getOrNull() ?: return true
        val caps = runCatching { cm.getNetworkCapabilities(active) }.getOrNull() ?: return true
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
