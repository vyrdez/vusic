package com.feishin.mobile.data.lyrics

import com.feishin.mobile.BuildConfig
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.core.network.TtmlLyricsParser
import com.feishin.mobile.domain.repo.LyricsProvider
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
private data class LrcRedSearchItem(
    val title: String? = null,
    val artist: String? = null,
    val duration: Double? = null,
    val isrc: String? = null,
)

@Singleton
class LrcRedLyricsProvider internal constructor(
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : LyricsProvider {

    @Inject
    constructor(json: Json) : this(json, DEFAULT_BASE_URL)

    companion object {
        const val DEFAULT_BASE_URL = "https://lrc.red"
        private val ALPHANUMERIC_ISRC = Regex("^[A-Za-z0-9]+$")
    }

    private val client: OkHttpClient = buildMetadataOkHttpClient(
        userAgent = "Vusic/${BuildConfig.VERSION_NAME}",
    )

    override suspend fun lyricsForSong(
        songId: String,
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        localUri: String?,
        localModifiedSec: Long,
    ): Result<Lyrics> = withContext(Dispatchers.IO) {
        val durationSec = durationMs / 1000L
        if (shouldSkipMetadataLookup(title, artist, durationSec)) {
            return@withContext Result.Ok(noneLyrics(LyricsSource.LRC_RED))
        }

        val searchUrl = buildMetadataUrl(
            baseUrl = baseUrl,
            "api",
            "search",
            title = title,
            artist = artist,
        )

        val candidates: List<LrcRedSearchItem> = try {
            val request = Request.Builder().url(searchUrl).get().build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        runCatching { json.decodeFromString<List<LrcRedSearchItem>>(body) }
                            .getOrDefault(emptyList())
                    }
                    204, 404, 422 -> return@withContext Result.Ok(noneLyrics(LyricsSource.LRC_RED))
                    429, in 500..599 -> return@withContext Result.Err("lrc.red search HTTP error: ${response.code}")
                    else -> return@withContext Result.Ok(noneLyrics(LyricsSource.LRC_RED))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            return@withContext Result.Err("lrc.red search network error: ${e.message}", e)
        } catch (e: Exception) {
            return@withContext Result.Err("lrc.red search unexpected error: ${e.message}", e)
        }

        val bestIsrc = pickBestIsrc(candidates, title, artist, durationSec)
            ?: return@withContext Result.Ok(noneLyrics(LyricsSource.LRC_RED))

        val base = baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: return@withContext Result.Err("lrc.red invalid base URL")
        val ttmlUrl = base.newBuilder()
            .addPathSegment("s")
            .addPathSegment("$bestIsrc.ttml")
            .build()

        executeMetadataLyricsGet(client, ttmlUrl, LyricsSource.LRC_RED, "lrc.red") { body ->
            val parsed = TtmlLyricsParser.parse(body, LyricsSource.LRC_RED)
            if (parsed.isSynced) parsed else noneLyrics(LyricsSource.LRC_RED)
        }
    }

    private fun pickBestIsrc(
        candidates: List<LrcRedSearchItem>,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Long,
    ): String? {
        val normTargetTitle = LrclibMatcher.normalize(targetTitle)
        var bestIsrc: String? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for (item in candidates) {
            val isrc = item.isrc?.trim().orEmpty()
            if (isrc.isEmpty() || !ALPHANUMERIC_ISRC.matches(isrc)) continue

            val itemDurationSec = item.duration?.roundToLong()
            if (!isDurationWithinTolerance(itemDurationSec, targetDurationSec, 3L)) continue

            val itemTitle = item.title.orEmpty()
            val itemArtist = item.artist.orEmpty()
            if (!titlesMatch(targetTitle, itemTitle)) continue
            if (!isUnknownArtist(targetArtist) && !artistsMatch(targetArtist, itemArtist)) continue

            val titleSimilarity = LrclibMatcher.diceSimilarity(targetTitle, itemTitle)
            val exactBonus = if (LrclibMatcher.normalize(itemTitle) == normTargetTitle) 1.0 else 0.0
            val durationPenalty = if (targetDurationSec > 0L && itemDurationSec != null && itemDurationSec > 0L) {
                abs(itemDurationSec - targetDurationSec) * 0.1
            } else {
                0.0
            }
            val score = exactBonus + titleSimilarity - durationPenalty
            if (score > bestScore) {
                bestScore = score
                bestIsrc = isrc
            }
        }
        return bestIsrc
    }
}
