package com.feishin.mobile.data.lyrics

import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.domain.repo.LyricsProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

@Serializable
private data class BiniLyricsResponse(
    val ttml: String? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null,
)

@Singleton
class BiniLyricsProvider internal constructor(
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : LyricsProvider {

    @Inject
    constructor(json: Json) : this(json, DEFAULT_BASE_URL)

    companion object {
        const val DEFAULT_BASE_URL = "https://lyrics-api.binimum.org"
    }

    private val client: OkHttpClient = buildMetadataOkHttpClient()

    override suspend fun lyricsForSong(
        songId: String,
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        localUri: String?,
        localModifiedSec: Long,
    ): Result<Lyrics> {
        val durationSec = durationMs / 1000L
        if (shouldSkipMetadataLookup(title, artist, durationSec)) {
            return Result.Ok(noneLyrics(LyricsSource.BINILYRICS))
        }
        val url = buildMetadataUrl(
            baseUrl = baseUrl,
            "lyrics",
            title = title,
            artist = artist,
            album = album,
            durationSec = durationSec,
        )
        return executeMetadataLyricsGet(client, url, LyricsSource.BINILYRICS, "BiniLyrics") { body ->
            val dto = runCatching { json.decodeFromString<BiniLyricsResponse>(body) }.getOrNull()
                ?: return@executeMetadataLyricsGet noneLyrics(LyricsSource.BINILYRICS)
            resolveBestLyrics(
                source = LyricsSource.BINILYRICS,
                ttml = dto.ttml,
                lrc = dto.syncedLyrics,
                plain = dto.plainLyrics,
            )
        }
    }
}
