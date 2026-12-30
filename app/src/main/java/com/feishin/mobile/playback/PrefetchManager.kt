@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.feishin.mobile.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.PrefetchWindow
import com.feishin.mobile.core.common.VLog
import com.feishin.mobile.core.common.QualityPolicy
import com.feishin.mobile.core.common.StableCacheKey
import com.feishin.mobile.core.network.BackendUrlResolver
import com.feishin.mobile.data.cache.CachedTrackStore
import com.feishin.mobile.data.download.DownloadRepository
import com.feishin.mobile.data.network.NetworkMonitor
import com.feishin.mobile.data.remote.ProfileAuthInterceptor
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Buffers upcoming queue items fully into the shared Media3 [SimpleCache] so
 * song transitions have no loading gap.
 *
 * Every fetch uses [StableCacheKey] — the same function the player's
 * CacheDataSource keys with — so prefetched bytes are exactly what playback
 * consumes. Fetches run on IO at minimum priority, never touch the current
 * item, and are cancelled the moment the queue window moves past them.
 */
@Singleton
class PrefetchManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cache: SimpleCache,
    @Named("streaming") private val http: OkHttpClient,
    private val settings: SettingsStore,
    private val network: NetworkMonitor,
    private val urlResolver: BackendUrlResolver,
    private val downloads: DownloadRepository,
    private val cachedTracks: CachedTrackStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + com.feishin.mobile.core.common.CrashGuard.handler)

    /** queueId -> in-flight fetch. Guarded by confinement to [scope]. */
    private val active = ConcurrentHashMap<Long, Job>()

    init {
        // The "auto-cache over mobile data" switch has to take effect while
        // the app is running: a fetch that started under the old rule is
        // dropped, so nothing half-caches on mobile data behind the user's
        // back.
        scope.launch {
            settings.flow.collect { s ->
                if (!allowedOnCurrentNetwork(s)) cancelAll()
            }
        }
    }

    /**
     * Recomputes the prefetch window from the live queue. Called on track
     * transitions, queue edits, shuffle changes, radio appends and skip/seek —
     * i.e. everywhere the "next N" can move.
     */
    fun onQueue(queue: List<QueueItem>, currentIndex: Int) {
        scope.launch {
            val s = settings.flow.first()
            if (!s.cacheUpcoming) {
                cancelAll()
                return@launch
            }
            if (isOffline()) {
                cancelAll()
                return@launch
            }
            if (!allowedOnCurrentNetwork(s)) {
                cancelAll()
                return@launch
            }
            // Safety floor: caching pauses automatically below 1 GB free.
            if (!com.feishin.mobile.core.common.StorageLimits.cachingAllowed(downloads.freeBytes())) {
                cancelAll()
                return@launch
            }
            val window = PrefetchWindow.window(
                queueIds = queue.map { it.queueId },
                currentIndex = currentIndex,
                n = s.tracksToCache,
            )
            // Cancel fetches that left the window.
            PrefetchWindow.stale(active.keys, window).forEach { active.remove(it)?.cancel() }
            val byId = queue.associateBy { it.queueId }
            val quality = QualityPolicy.forNetwork(
                network = network.networkClass.value,
                wifiBitrate = s.wifiBitrate, wifiFormat = s.wifiFormat,
                mobileBitrate = s.mobileBitrate, mobileFormat = s.mobileFormat,
            )
            for (qid in window) {
                if (active.containsKey(qid)) continue
                val item = byId[qid] ?: continue
                if (item.song.isLocal) continue
                if (downloads.localFile(item.song.id) != null) continue
                if (alreadyCached(item.song, quality.bitrateKbps, quality.format)) continue
                active[qid] = launch {
                    fetch(
                        track = item.song,
                        queueId = qid,
                        bitrate = quality.bitrateKbps,
                        format = quality.format,
                    )
                }
            }
        }
    }

    /**
     * Whether caching may run on the connection as it is right now.
     *
     * The decision is the shared [com.feishin.mobile.core.common.MobileDataPolicy]:
     * metered is decided by `NET_CAPABILITY_NOT_METERED` (so a metered Wi-Fi
     * hotspot counts as mobile data), roaming is always refused, and the user's
     * "auto-cache over mobile data" switch decides the rest.
     */
    private fun allowedOnCurrentNetwork(
        s: com.feishin.mobile.data.settings.SettingsStore.Settings,
    ): Boolean = com.feishin.mobile.core.common.MobileDataPolicy.allows(
        online = network.isOnline.value,
        unmetered = network.unmetered.value,
        roaming = network.roaming.value,
        allowMobileData = !s.cacheWifiOnly,
    )

    /**
     * Ensures one specific song is fully cached (auto-cache-played path).
     * No-ops when it is already cached, stored locally, or in flight.
     */
    fun ensureFull(track: Track, queueId: Long) {
        scope.launch {
            val s = settings.flow.first()
            if (isOffline()) return@launch
            if (!allowedOnCurrentNetwork(s)) return@launch
            if (active.containsKey(queueId)) return@launch
            if (track.isLocal) return@launch
            if (downloads.localFile(track.id) != null) return@launch
            val quality = QualityPolicy.forNetwork(
                network = network.networkClass.value,
                wifiBitrate = s.wifiBitrate, wifiFormat = s.wifiFormat,
                mobileBitrate = s.mobileBitrate, mobileFormat = s.mobileFormat,
            )
            if (alreadyCached(track, quality.bitrateKbps, quality.format)) return@launch
            active[queueId] = launch {
                fetch(
                    track = track,
                    queueId = queueId,
                    bitrate = quality.bitrateKbps,
                    format = quality.format,
                )
            }
        }
    }

    fun cancelAll() {
        active.values.forEach { it.cancel() }
        active.clear()
    }

    fun activeCount(): Int = active.size

    private suspend fun isOffline(): Boolean =
        runCatching { settings.settingsNow().offlineMode }.getOrDefault(false) || !network.isOnline.value

    /**
     * True when the Room registry has this song and its bytes are still fully
     * in the cache at the requested quality.
     */
    private suspend fun alreadyCached(track: Track, bitrate: Int, format: String): Boolean {
        val row = cachedTracks.get(track.id) ?: return false
        if (row.sizeBytes <= 0) return false
        val url = urlResolver.streamUrl(track, bitrate, format) ?: return false
        val expectedKey = StableCacheKey.keyFor(url, GlobalId.profileIdOrNull(track.id))
        if (!isCachedQualityMatch(row.cacheKey, expectedKey, isGoogleDriveStreamUrl(url))) {
            return false
        }
        return runCatching { cache.isCached(row.cacheKey, 0, row.sizeBytes) }.getOrDefault(false)
    }

    /**
     * Fully fetches one song into the shared cache, then records it for the
     * Cached collection. Minimum-priority IO: playback always wins.
     */
    private suspend fun fetch(
        track: Track,
        queueId: Long,
        bitrate: Int,
        format: String,
    ) {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_LOWEST)
        try {
            val url = urlResolver.streamUrl(track, bitrate, format) ?: return
            if (!url.startsWith("http://") && !url.startsWith("https://")) return
            val profileId = GlobalId.profileIdOrNull(track.id)
            val key = StableCacheKey.keyFor(url, profileId)
            val dataSpec = DataSpec.Builder()
                .setUri(Uri.parse(url))
                .setKey(key)
                .apply {
                    if (!profileId.isNullOrBlank()) {
                        setHttpRequestHeaders(mapOf(ProfileAuthInterceptor.HEADER_PROFILE_ID to profileId))
                    }
                }
                .build()
            val upstream = OkHttpDataSource.Factory(http).createDataSource()
            val cds = CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory { upstream }
                .setCacheKeyFactory { spec -> spec.key ?: StableCacheKey.keyFor(spec.uri.toString(), profileId) }
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                .createDataSource()
            val writer = CacheWriter(cds, dataSpec, ByteArray(DEFAULT_BUFFER), null)
            // Returns only once EOF is reached: the song is whole.
            writer.cache()
            val bytes = runCatching { cache.getCachedBytes(key, 0L, Long.MAX_VALUE) }.getOrDefault(0L)
            val headerBytes = runCatching {
                cache.getCachedSpans(key).firstOrNull()?.file?.let { f ->
                    if (f.exists()) {
                        f.inputStream().use { input ->
                            val buf = ByteArray(512)
                            val read = input.read(buf)
                            if (read > 0) buf.copyOf(read) else null
                        }
                    } else null
                }
            }.getOrNull()

            if (PlaybackRecovery.isInvalidCachedPayload(bytes, headerBytes)) {
                runCatching { cache.removeResource(key) }
                VLog.w(TAG, "prefetch rejected corrupt or error body song=${track.id} key=$key bytes=$bytes")
                return
            }

            cachedTracks.recordCached(track, key, bytes)
            VLog.d(TAG, "prefetch complete song=${track.id} key=$key bytes=$bytes")
        } catch (e: Exception) {
            // Quiet by design: prefetch must never surface errors or retries.
            VLog.d(TAG, "prefetch skipped song=${track.id}: ${e.message}")
        } finally {
            active.remove(queueId)
        }
    }

    companion object {
        const val TAG = "Prefetch"
        const val DEFAULT_BUFFER = 128 * 1024
    }
}

/**
 * Returns true when a cached entry at [cachedKey] satisfies a request for
 * [expectedKey]. Google Drive only serves the original raw file (no server-side
 * transcoder), so any cached Drive copy matches regardless of requested bitrate
 * or format.
 */
internal fun isCachedQualityMatch(
    cachedKey: String,
    expectedKey: String,
    isGoogleDrive: Boolean,
): Boolean = isGoogleDrive || cachedKey == expectedKey

internal fun isGoogleDriveStreamUrl(url: String): Boolean =
    url.startsWith("https://www.googleapis.com/drive/v3/files/", ignoreCase = true)
