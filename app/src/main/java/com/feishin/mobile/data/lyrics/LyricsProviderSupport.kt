package com.feishin.mobile.data.lyrics

import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.LrcParser
import com.feishin.mobile.core.network.LyricLine
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsKind
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.core.network.TtmlLyricsParser
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

internal fun buildMetadataOkHttpClient(
    userAgent: String? = null,
    cookieJar: CookieJar? = null,
): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(4, TimeUnit.SECONDS)
    .readTimeout(4, TimeUnit.SECONDS)
    .callTimeout(4, TimeUnit.SECONDS)
    .retryOnConnectionFailure(false)
    .apply {
        if (cookieJar != null) cookieJar(cookieJar)
        if (!userAgent.isNullOrBlank()) {
            addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", userAgent)
                    .build()
                chain.proceed(req)
            }
        }
    }
    .build()

internal fun noneLyrics(source: LyricsSource): Lyrics =
    Lyrics(emptyList(), 0, LyricsKind.NONE, source = source)

internal fun isUnknownArtist(artist: String): Boolean =
    artist.isBlank() ||
        artist.equals("Unknown Artist", ignoreCase = true) ||
        artist.equals("<unknown>", ignoreCase = true)

internal fun shouldSkipMetadataLookup(
    title: String,
    artist: String,
    durationSec: Long,
): Boolean = title.isBlank() || (isUnknownArtist(artist) && (durationSec <= 0L || title.length < 3))

internal fun buildMetadataUrl(
    baseUrl: String,
    vararg pathSegments: String,
    title: String? = null,
    artist: String? = null,
    album: String? = null,
    durationSec: Long = 0L,
): HttpUrl {
    val base = baseUrl.trimEnd('/').toHttpUrlOrNull()
        ?: throw IllegalArgumentException("Invalid lyrics base URL: $baseUrl")
    val builder = base.newBuilder()
    for (segment in pathSegments) {
        if (segment.isNotBlank()) builder.addPathSegment(segment)
    }
    if (!title.isNullOrBlank()) builder.addQueryParameter("title", title)
    if (!artist.isNullOrBlank() && !isUnknownArtist(artist)) builder.addQueryParameter("artist", artist)
    if (!album.isNullOrBlank()) builder.addQueryParameter("album", album)
    if (durationSec > 0L) builder.addQueryParameter("duration", durationSec.toString())
    return builder.build()
}

internal fun resolveBestLyrics(
    source: LyricsSource,
    ttml: String? = null,
    lrc: String? = null,
    plain: String? = null,
): Lyrics {
    if (!ttml.isNullOrBlank()) {
        val parsed = TtmlLyricsParser.parse(ttml, source)
        if (parsed.isSynced) return parsed
    }
    if (!lrc.isNullOrBlank()) {
        val parsed = LrcParser.parse(lrc, source)
        if (parsed.isSynced) return parsed
    }
    if (!plain.isNullOrBlank()) {
        val lines = plain.lineSequence()
            .filter { it.isNotBlank() }
            .map { LyricLine(0L, it.trim()) }
            .toList()
        if (lines.isNotEmpty()) {
            return Lyrics(
                lines = lines,
                kind = LyricsKind.PLAIN,
                plainText = plain,
                source = source,
            )
        }
    }
    return noneLyrics(source)
}

internal fun isDurationWithinTolerance(
    candidateSec: Long?,
    targetSec: Long,
    toleranceSec: Long = 3L,
): Boolean {
    if (targetSec <= 0L || candidateSec == null || candidateSec <= 0L) return true
    return abs(candidateSec - targetSec) <= toleranceSec
}

internal fun artistsMatch(expectedArtist: String, actualArtist: String): Boolean {
    val normExpected = LrclibMatcher.normalize(expectedArtist)
    if (normExpected.isBlank() || isUnknownArtist(expectedArtist)) return true
    val normActual = LrclibMatcher.normalize(actualArtist)
    if (normActual.isBlank()) return false
    if (normActual == normExpected || normActual.contains(normExpected)) return true
    val expectedParts = LrclibMatcher.splitArtists(expectedArtist)
        .map { LrclibMatcher.normalize(it) }
        .filter { it.isNotBlank() }
    val actualParts = LrclibMatcher.splitArtists(actualArtist)
        .map { LrclibMatcher.normalize(it) }
        .filter { it.isNotBlank() }
    return expectedParts.any { exp ->
        actualParts.any { act -> act == exp || act.contains(exp) }
    }
}

internal fun titlesMatch(expectedTitle: String, actualTitle: String): Boolean {
    val normActual = LrclibMatcher.normalize(actualTitle)
    if (normActual.isBlank()) return false
    val variants = LrclibMatcher.generateTitleVariants(expectedTitle)
    return variants.any { variant ->
        val normVariant = LrclibMatcher.normalize(variant)
        normVariant == normActual || LrclibMatcher.diceSimilarity(variant, actualTitle) >= 0.65
    }
}

internal suspend fun executeMetadataLyricsGet(
    client: OkHttpClient,
    url: HttpUrl,
    source: LyricsSource,
    providerName: String,
    parseBody: (String) -> Lyrics,
): Result<Lyrics> = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            when (response.code) {
                200 -> Result.Ok(parseBody(response.body?.string().orEmpty()))
                204, 404, 422 -> Result.Ok(noneLyrics(source))
                429, in 500..599 -> Result.Err("$providerName HTTP error: ${response.code}")
                else -> Result.Ok(noneLyrics(source))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Result.Err("$providerName network error: ${e.message}", e)
    } catch (e: Exception) {
        Result.Err("$providerName unexpected error: ${e.message}", e)
    }
}
