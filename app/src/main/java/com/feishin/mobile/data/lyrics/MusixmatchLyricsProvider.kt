package com.feishin.mobile.data.lyrics

import com.feishin.mobile.BuildConfig
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.core.network.LyricLine
import com.feishin.mobile.core.network.LyricWord
import com.feishin.mobile.core.network.Lyrics
import com.feishin.mobile.core.network.LyricsKind
import com.feishin.mobile.core.network.LyricsSource
import com.feishin.mobile.domain.repo.LyricsProvider
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
private data class MxHeader(
    @SerialName("status_code") val statusCode: Int = 0,
    val hint: String? = null,
)

@Serializable
private data class MxTokenBody(
    @SerialName("user_token") val userToken: String? = null,
)

@Serializable
private data class MxTokenMessage(
    val header: MxHeader = MxHeader(),
    val body: JsonElement? = null,
)

@Serializable
private data class MxTokenEnvelope(
    val message: MxTokenMessage = MxTokenMessage(),
)

@Serializable
private data class MxSubCallMessage(
    val header: MxHeader = MxHeader(),
    val body: JsonElement? = null,
)

@Serializable
private data class MxSubCallEnvelope(
    val message: MxSubCallMessage = MxSubCallMessage(),
)

@Serializable
private data class MxMacroBody(
    @SerialName("macro_calls") val macroCalls: Map<String, MxSubCallEnvelope> = emptyMap(),
)

@Serializable
private data class MxTrackWrapper(
    val track: MxTrackDto? = null,
)

@Serializable
private data class MxTrackDto(
    @SerialName("track_name") val trackName: String? = null,
    @SerialName("artist_name") val artistName: String? = null,
    @SerialName("track_length") val trackLength: Double? = null,
)

@Serializable
private data class MxRichsyncWrapper(
    val richsync: MxRichsyncDto? = null,
)

@Serializable
private data class MxRichsyncDto(
    @SerialName("richsync_body") val richsyncBody: String? = null,
)

@Serializable
private data class MxSubtitleListWrapper(
    @SerialName("subtitle_list") val subtitleList: List<MxSubtitleItem> = emptyList(),
)

@Serializable
private data class MxSubtitleItem(
    val subtitle: MxSubtitleDto? = null,
)

@Serializable
private data class MxSubtitleDto(
    @SerialName("subtitle_body") val subtitleBody: String? = null,
)

@Serializable
private data class MxLyricsWrapper(
    val lyrics: MxLyricsDto? = null,
)

@Serializable
private data class MxLyricsDto(
    @SerialName("lyrics_body") val lyricsBody: String? = null,
)

@Serializable
private data class MxRichsyncLine(
    val ts: Double = 0.0,
    val te: Double = 0.0,
    val l: List<MxRichsyncWord> = emptyList(),
    val x: String = "",
)

@Serializable
private data class MxRichsyncWord(
    val c: String = "",
    val o: Double = 0.0,
)

@Singleton
class MusixmatchLyricsProvider internal constructor(
    private val json: Json,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val clock: () -> Long = System::currentTimeMillis,
) : LyricsProvider {

    @Inject
    constructor(json: Json) : this(json, DEFAULT_BASE_URL, System::currentTimeMillis)

    companion object {
        const val DEFAULT_BASE_URL = "https://apic-desktop.musixmatch.com"
        const val APP_ID = "web-desktop-app-v1.0"
        const val TOKEN_TTL_MS = 10 * 60_000L
        const val COOLDOWN_MS = 15 * 60_000L
        private val DISCLAIMER_MARKER = "******* This Lyrics is NOT for Commercial use *******"
    }

    private class InMemoryCookieJar : CookieJar {
        private val cookies = CopyOnWriteArrayList<Cookie>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            for (incoming in cookies) {
                this.cookies.removeAll { existing ->
                    existing.name == incoming.name &&
                        existing.domain == incoming.domain &&
                        existing.path == incoming.path
                }
                this.cookies.add(incoming)
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> =
            cookies.filter { it.matches(url) }
    }

    private val cookieJar = InMemoryCookieJar()
    private val client: OkHttpClient = buildMetadataOkHttpClient(
        userAgent = "Vusic/${BuildConfig.VERSION_NAME}",
        cookieJar = cookieJar,
    )

    private val authMutex = Mutex()

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenFetchedAtMs: Long = 0L

    @Volatile
    private var cooldownUntilMs: Long? = null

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
            return@withContext Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH))
        }

        if (isCooldownActive()) {
            return@withContext Result.Err("Musixmatch rate-limited (cooldown active)")
        }

        val tokenResult = getOrRefreshToken(staleToken = null)
        val initialToken = when (tokenResult) {
            is Result.Ok -> tokenResult.value
            is Result.Err -> return@withContext tokenResult
        }

        when (val firstAttempt = executeMacro(initialToken, title, artist, album, durationSec)) {
            is MacroOutcome.Done -> firstAttempt.result
            is MacroOutcome.RefreshAndRetry -> {
                val refreshed = getOrRefreshToken(staleToken = initialToken)
                val newToken = when (refreshed) {
                    is Result.Ok -> refreshed.value
                    is Result.Err -> return@withContext refreshed
                }
                when (val retryAttempt = executeMacro(newToken, title, artist, album, durationSec)) {
                    is MacroOutcome.Done -> retryAttempt.result
                    is MacroOutcome.RefreshAndRetry -> Result.Err("Musixmatch unauthorized (401 after token refresh)")
                }
            }
        }
    }

    private fun isCooldownActive(): Boolean {
        val until = cooldownUntilMs ?: return false
        return clock() < until
    }

    private fun triggerCooldown() {
        cachedToken = null
        cooldownUntilMs = clock() + COOLDOWN_MS
    }

    private suspend fun getOrRefreshToken(staleToken: String?): Result<String> = authMutex.withLock {
        if (isCooldownActive()) {
            return@withLock Result.Err("Musixmatch rate-limited (cooldown active)")
        }

        val existing = cachedToken
        val now = clock()
        if (existing != null && existing != staleToken && (now - tokenFetchedAtMs) < TOKEN_TTL_MS) {
            return@withLock Result.Ok(existing)
        }

        val base = baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: return@withLock Result.Err("Musixmatch invalid base URL")
        val url = base.newBuilder()
            .addPathSegments("ws/1.1/token.get")
            .addQueryParameter("app_id", APP_ID)
            .build()

        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        val envelope = runCatching { json.decodeFromString<MxTokenEnvelope>(body) }.getOrNull()
                            ?: return@withLock Result.Err("Musixmatch token decode failed")
                        val header = envelope.message.header
                        if (isCooldownHeader(header)) {
                            triggerCooldown()
                            return@withLock Result.Err("Musixmatch token blocked (${header.statusCode})")
                        }
                        if (header.statusCode != 200) {
                            return@withLock Result.Err("Musixmatch token error (${header.statusCode})")
                        }
                        val tokenObj = envelope.message.body as? JsonObject
                            ?: return@withLock Result.Err("Musixmatch token body missing")
                        val token = runCatching {
                            json.decodeFromJsonElement<MxTokenBody>(tokenObj).userToken
                        }.getOrNull().orEmpty()
                        if (token.isBlank()) {
                            return@withLock Result.Err("Musixmatch token empty")
                        }
                        cachedToken = token
                        tokenFetchedAtMs = clock()
                        Result.Ok(token)
                    }
                    403, 429 -> {
                        triggerCooldown()
                        Result.Err("Musixmatch token HTTP ${response.code}")
                    }
                    else -> Result.Err("Musixmatch token HTTP ${response.code}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.Err("Musixmatch token network error: ${e.message}", e)
        } catch (e: Exception) {
            Result.Err("Musixmatch token unexpected error: ${e.message}", e)
        }
    }

    private sealed interface MacroOutcome {
        data class Done(val result: Result<Lyrics>) : MacroOutcome
        data object RefreshAndRetry : MacroOutcome
    }

    private fun executeMacro(
        token: String,
        title: String,
        artist: String,
        album: String?,
        durationSec: Long,
    ): MacroOutcome {
        val base = baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: return MacroOutcome.Done(Result.Err("Musixmatch invalid base URL"))
        val url = base.newBuilder()
            .addPathSegments("ws/1.1/macro.subtitles.get")
            .addQueryParameter("format", "json")
            .addQueryParameter("namespace", "lyrics_richsynched")
            .addQueryParameter("subtitle_format", "lrc")
            .addQueryParameter("app_id", APP_ID)
            .addQueryParameter("usertoken", token)
            .addQueryParameter("q_track", title)
            .apply {
                if (!isUnknownArtist(artist)) addQueryParameter("q_artist", artist)
                if (!album.isNullOrBlank()) addQueryParameter("q_album", album)
                if (durationSec > 0L) addQueryParameter("q_duration", durationSec.toString())
            }
            .build()

        return try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> parseMacroResponse(response.body?.string().orEmpty(), title, artist, durationSec)
                    401 -> MacroOutcome.RefreshAndRetry
                    403, 429 -> {
                        triggerCooldown()
                        MacroOutcome.Done(Result.Err("Musixmatch HTTP ${response.code}"))
                    }
                    204, 404, 422 -> MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
                    in 500..599 -> MacroOutcome.Done(Result.Err("Musixmatch HTTP ${response.code}"))
                    else -> MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            MacroOutcome.Done(Result.Err("Musixmatch network error: ${e.message}", e))
        } catch (e: Exception) {
            MacroOutcome.Done(Result.Err("Musixmatch unexpected error: ${e.message}", e))
        }
    }

    private fun parseMacroResponse(
        body: String,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Long,
    ): MacroOutcome {
        val envelope = runCatching { json.decodeFromString<MxSubCallEnvelope>(body) }.getOrNull()
            ?: return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))

        val header = envelope.message.header
        if (isCooldownHeader(header)) {
            triggerCooldown()
            return MacroOutcome.Done(Result.Err("Musixmatch blocked (${header.statusCode}${header.hint?.let { " $it" }.orEmpty()})"))
        }
        if (header.statusCode == 401) {
            return MacroOutcome.RefreshAndRetry
        }
        if (header.statusCode == 404) {
            return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
        }
        if (header.statusCode in 500..599) {
            return MacroOutcome.Done(Result.Err("Musixmatch server error (${header.statusCode})"))
        }
        if (header.statusCode != 200) {
            return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
        }

        val macroBodyObj = envelope.message.body as? JsonObject
            ?: return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
        val macroBody = runCatching { json.decodeFromJsonElement<MxMacroBody>(macroBodyObj) }.getOrNull()
            ?: return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))

        val calls = macroBody.macroCalls

        // Validate matched track metadata if present.
        val matchedTrack = decodeSubBody<MxTrackWrapper>(calls["matcher.track.get"])?.track
        if (matchedTrack != null) {
            if (!isDurationWithinTolerance(matchedTrack.trackLength?.roundToLong(), targetDurationSec, 3L)) {
                return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
            }
            val matchedTitle = matchedTrack.trackName.orEmpty()
            if (matchedTitle.isNotBlank() && !titlesMatch(targetTitle, matchedTitle)) {
                return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
            }
            val matchedArtist = matchedTrack.artistName.orEmpty()
            if (!isUnknownArtist(targetArtist) && matchedArtist.isNotBlank() && !artistsMatch(targetArtist, matchedArtist)) {
                return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
            }
        }

        // 1. Word-synced richsync JSON
        val richsyncBody = decodeSubBody<MxRichsyncWrapper>(calls["track.richsync.get"])?.richsync?.richsyncBody
        if (!richsyncBody.isNullOrBlank()) {
            val richLyrics = parseRichsync(richsyncBody)
            if (richLyrics.isSynced) return MacroOutcome.Done(Result.Ok(richLyrics))
        }

        // 2. Line-synced subtitles (may be LRC or richsync JSON)
        val subtitleBody = decodeSubBody<MxSubtitleListWrapper>(calls["track.subtitles.get"])
            ?.subtitleList
            ?.firstOrNull()
            ?.subtitle
            ?.subtitleBody
        if (!subtitleBody.isNullOrBlank()) {
            val trimmed = subtitleBody.trimStart()
            if (trimmed.startsWith("[") && trimmed.contains("\"ts\"")) {
                val richLyrics = parseRichsync(subtitleBody)
                if (richLyrics.isSynced) return MacroOutcome.Done(Result.Ok(richLyrics))
            }
            val lrcLyrics = resolveBestLyrics(LyricsSource.MUSIXMATCH, lrc = subtitleBody)
            if (lrcLyrics.isSynced) return MacroOutcome.Done(Result.Ok(lrcLyrics))
        }

        // 3. Plain lyrics fallback
        val rawPlain = decodeSubBody<MxLyricsWrapper>(calls["track.lyrics.get"])?.lyrics?.lyricsBody
        if (!rawPlain.isNullOrBlank()) {
            val cleanedPlain = rawPlain.substringBefore(DISCLAIMER_MARKER).trim()
            val plainLyrics = resolveBestLyrics(LyricsSource.MUSIXMATCH, plain = cleanedPlain)
            if (plainLyrics.isPlain) return MacroOutcome.Done(Result.Ok(plainLyrics))
        }

        return MacroOutcome.Done(Result.Ok(noneLyrics(LyricsSource.MUSIXMATCH)))
    }

    private inline fun <reified T> decodeSubBody(sub: MxSubCallEnvelope?): T? {
        if (sub == null || sub.message.header.statusCode != 200) return null
        val obj = sub.message.body as? JsonObject ?: return null
        return runCatching { json.decodeFromJsonElement<T>(obj) }.getOrNull()
    }

    private fun parseRichsync(rawJson: String): Lyrics {
        val entries = runCatching { json.decodeFromString<List<MxRichsyncLine>>(rawJson) }
            .getOrNull()
            ?: return noneLyrics(LyricsSource.MUSIXMATCH)

        val lines = entries.mapNotNull { entry ->
            val lineStartMs = (entry.ts * 1000.0).roundToLong().coerceAtLeast(0L)
            val words = entry.l.mapNotNull { token ->
                val wordText = token.c.trim()
                if (wordText.isEmpty()) return@mapNotNull null
                val wordStartMs = ((entry.ts + token.o) * 1000.0).roundToLong().coerceAtLeast(lineStartMs)
                LyricWord(startMs = wordStartMs, text = wordText)
            }
            val text = entry.x.trim().ifBlank { entry.l.joinToString("") { it.c }.trim() }
            if (text.isEmpty()) return@mapNotNull null
            LyricLine(
                startMs = lineStartMs,
                text = text,
                words = words,
            )
        }.sortedBy { it.startMs }

        return if (lines.isNotEmpty()) {
            Lyrics(lines = lines, kind = LyricsKind.SYNCED, source = LyricsSource.MUSIXMATCH)
        } else {
            noneLyrics(LyricsSource.MUSIXMATCH)
        }
    }

    private fun isCooldownHeader(header: MxHeader): Boolean {
        if (header.statusCode == 403 || header.statusCode == 429) return true
        return header.statusCode == 401 && header.hint.equals("captcha", ignoreCase = true)
    }
}
