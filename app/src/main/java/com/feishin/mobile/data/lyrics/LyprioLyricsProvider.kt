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
private data class LyprioResponse(
    val artist: String = "",
    val title: String = "",
    val duration: Int? = null,
    val ttml: String? = null,
    val lrc: String? = null,
    val plain: String? = null,
)

@Singleton
class LyprioLyricsProvider internal constructor(
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : LyricsProvider {

    @Inject
    constructor(json: Json) : this(json, DEFAULT_BASE_URL)

    companion object {
        const val DEFAULT_BASE_URL = "https://lyprio.com"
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
            return Result.Ok(noneLyrics(LyricsSource.LYPRIO))
        }
        val url = buildMetadataUrl(
            baseUrl = baseUrl,
            "api",
            "lyrics",
            title = title,
            artist = artist,
            album = album,
            durationSec = durationSec,
        )
        return executeMetadataLyricsGet(client, url, LyricsSource.LYPRIO, "Lyprio") { body ->
            val dto = runCatching { json.decodeFromString<LyprioResponse>(body) }.getOrNull()
                ?: return@executeMetadataLyricsGet noneLyrics(LyricsSource.LYPRIO)

            // Strict artist validation: reject when track artist is known and response artist mismatches.
            if (!isUnknownArtist(artist) && !artistsMatch(artist, dto.artist)) {
                return@executeMetadataLyricsGet noneLyrics(LyricsSource.LYPRIO)
            }
            if (dto.title.isNotBlank() && !titlesMatch(title, dto.title)) {
                return@executeMetadataLyricsGet noneLyrics(LyricsSource.LYPRIO)
            }
            if (!isDurationWithinTolerance(dto.duration?.toLong(), durationSec, 3L)) {
                return@executeMetadataLyricsGet noneLyrics(LyricsSource.LYPRIO)
            }

            resolveBestLyrics(
                source = LyricsSource.LYPRIO,
                ttml = dto.ttml,
                lrc = dto.lrc,
                plain = dto.plain,
            )
        }
    }
}
