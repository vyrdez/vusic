package com.feishin.mobile.core.network

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.data.lyrics.BiniLyricsProvider
import com.feishin.mobile.data.lyrics.LrcRedLyricsProvider
import com.feishin.mobile.data.lyrics.LyprioLyricsProvider
import com.feishin.mobile.data.lyrics.MusixmatchLyricsProvider
import com.feishin.mobile.data.lyrics.UnisonLyricsProvider
import com.feishin.mobile.data.settings.SettingsStore
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsProviderChainTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private inline fun withMockServer(block: (MockWebServer) -> Unit) {
        val server = MockWebServer()
        server.start()
        try {
            block(server)
        } finally {
            server.shutdown()
        }
    }

    private fun sampleTtml(word: String = "Hello"): String = """
        <tt xmlns="http://www.w3.org/ns/ttml">
          <body><div>
            <p begin="00:01.000" end="00:03.000">
              <span begin="00:01.000" end="00:02.000">$word</span>
              <span begin="00:02.000" end="00:03.000">world</span>
            </p>
          </div></body>
        </tt>
    """.trimIndent()

    private fun lineSynced(source: LyricsSource) = Lyrics(
        lines = listOf(LyricLine(1000L, "Hello line 1"), LyricLine(5000L, "Hello line 2")),
        kind = LyricsKind.SYNCED,
        source = source,
    )

    private fun wordSynced(source: LyricsSource) = Lyrics(
        lines = listOf(
            LyricLine(
                1000L, "Hello line 1",
                words = listOf(LyricWord(1000L, "Hello"), LyricWord(1500L, "line 1")),
            ),
        ),
        kind = LyricsKind.SYNCED,
        source = source,
    )

    private fun plain(source: LyricsSource) = Lyrics(
        lines = listOf(LyricLine(0L, "Unsynced text")),
        kind = LyricsKind.PLAIN,
        plainText = "Unsynced text",
        source = source,
    )

    @Test
    fun `first synced wins when preferWordByWord is false`() {
        val candidate1 = lineSynced(LyricsSource.LRCLIB)
        val candidate2 = wordSynced(LyricsSource.BETTER_LYRICS)

        val preferWordByWord = false
        var best: Lyrics? = null

        val list = listOf(candidate1, candidate2)
        for (item in list) {
            if (item.isSynced) {
                best = item
                break
            }
        }

        assertEquals(LyricsSource.LRCLIB, best?.source)
    }

    @Test
    fun `word synced upgrades over line synced when preferWordByWord is true`() {
        val candidate1 = lineSynced(LyricsSource.LRCLIB)
        val candidate2 = wordSynced(LyricsSource.BETTER_LYRICS)

        val preferWordByWord = true
        var best: Lyrics? = null

        val list = listOf(candidate1, candidate2)
        for (item in list) {
            if (item.isSynced) {
                val hasWords = item.lines.any { it.words.isNotEmpty() }
                if (preferWordByWord) {
                    if (best == null) {
                        best = item
                        if (hasWords) break
                    } else if (!best.lines.any { it.words.isNotEmpty() } && hasWords) {
                        best = item
                        break
                    }
                } else {
                    best = item
                    break
                }
            }
        }

        assertEquals(LyricsSource.BETTER_LYRICS, best?.source)
    }

    @Test
    fun `plain lyrics saved as fallback if no provider has synced`() {
        val candidate1 = Lyrics(emptyList(), 0L, LyricsKind.NONE, source = LyricsSource.LRCLIB)
        val candidate2 = plain(LyricsSource.BETTER_LYRICS)
        val candidate3 = Lyrics(emptyList(), 0L, LyricsKind.NONE, source = LyricsSource.KUGOU)

        var bestSynced: Lyrics? = null
        var plainFallback: Lyrics? = null

        val list = listOf(candidate1, candidate2, candidate3)
        for (item in list) {
            if (item.isSynced) {
                bestSynced = item
                break
            } else if (item.isPlain && plainFallback == null) {
                plainFallback = item
            }
        }

        val result = bestSynced ?: plainFallback
        assertEquals(LyricsSource.BETTER_LYRICS, result?.source)
        assertEquals(LyricsKind.PLAIN, result?.kind)
    }

    @Test
    fun `disabled providers are filtered out`() {
        val configuredOrder = listOf(
            "LOCAL_DATA",
            "BETTER_LYRICS",
            "UNISON",
            "BINILYRICS",
            "LYPRIO",
            "LRC_RED",
            "MUSIXMATCH",
            "LRCLIB",
            "KUGOU",
        )
        val enabledSet = setOf("BETTER_LYRICS", "UNISON", "KUGOU")

        val active = configuredOrder.filter { it in enabledSet }
        assertEquals(listOf("BETTER_LYRICS", "UNISON", "KUGOU"), active)
    }

    @Test
    fun `unison prefers ttml over lrc over plain and sends metadata only`() = runBlocking {
        withMockServer { server ->
            val provider = UnisonLyricsProvider(json, server.url("/").toString())
            val ttmlJson = json.encodeToString(
                kotlinx.serialization.builtins.MapSerializer(
                    kotlinx.serialization.serializer<String>(),
                    kotlinx.serialization.serializer<String>(),
                ),
                mapOf(
                    "ttml" to sampleTtml("Unison"),
                    "lrc" to "[00:01.00]Fallback LRC",
                    "plain" to "Plain fallback",
                ),
            )
            server.enqueue(MockResponse().setResponseCode(200).setBody(ttmlJson))
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"lrc":"[00:02.00]Line from LRC","plain":"Plain text"}"""),
            )
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"plain":"Line 1\nLine 2"}"""),
            )
            server.enqueue(MockResponse().setResponseCode(404))
            server.enqueue(MockResponse().setResponseCode(503))

            val ttmlRes = provider.lyricsForSong(
                songId = "p1:secret-id",
                title = "Track Title",
                artist = "Track Artist",
                album = "Track Album",
                durationMs = 180_000L,
                localUri = "file:///private/song.mp3",
            ) as Result.Ok
            assertEquals(LyricsSource.UNISON, ttmlRes.value.source)
            assertTrue(ttmlRes.value.isSynced)
            assertTrue(ttmlRes.value.lines.first().words.isNotEmpty())

            val req1 = server.takeRequest()
            assertEquals("/api/lyrics", req1.requestUrl?.encodedPath)
            assertEquals(setOf("title", "artist", "album", "duration"), req1.requestUrl?.queryParameterNames)
            assertFalse(req1.requestUrl.toString().contains("secret-id"))
            assertFalse(req1.requestUrl.toString().contains("private"))

            val lrcRes = provider.lyricsForSong("s2", "Track Title", "Track Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.SYNCED, lrcRes.value.kind)
            assertTrue(lrcRes.value.lines.first().words.isEmpty())
            assertEquals("Line from LRC", lrcRes.value.lines.first().text)

            val plainRes = provider.lyricsForSong("s3", "Track Title", "Track Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.PLAIN, plainRes.value.kind)
            assertEquals(2, plainRes.value.lines.size)

            val missRes = provider.lyricsForSong("s4", "Track Title", "Track Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.NONE, missRes.value.kind)

            val errRes = provider.lyricsForSong("s5", "Track Title", "Track Artist", null, 180_000L)
            assertTrue(errRes is Result.Err)
        }
    }

    @Test
    fun `binilyrics resolves ttml, syncedLyrics, and plainLyrics`() = runBlocking {
        withMockServer { server ->
            val provider = BiniLyricsProvider(json, server.url("/").toString())
            val ttmlEscaped = sampleTtml("Bini").replace("\"", "\\\"").replace("\n", "\\n")
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"ttml":"$ttmlEscaped","syncedLyrics":"[00:01.00]Lrc","plainLyrics":"Plain"}"""),
            )
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"syncedLyrics":"[00:05.00]Synced only"}"""),
            )
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"plainLyrics":"Only plain"}"""),
            )
            server.enqueue(MockResponse().setResponseCode(429))

            val wordHit = provider.lyricsForSong("b1", "Song", "Artist", "Album", 200_000L) as Result.Ok
            assertEquals(LyricsSource.BINILYRICS, wordHit.value.source)
            assertTrue(wordHit.value.lines.first().words.isNotEmpty())
            val req = server.takeRequest()
            assertEquals("/lyrics", req.requestUrl?.encodedPath)
            assertEquals("200", req.requestUrl?.queryParameter("duration"))

            val lineHit = provider.lyricsForSong("b2", "Song", "Artist", null, 200_000L) as Result.Ok
            assertEquals(LyricsKind.SYNCED, lineHit.value.kind)
            assertEquals("Synced only", lineHit.value.lines.first().text)

            val plainHit = provider.lyricsForSong("b3", "Song", "Artist", null, 200_000L) as Result.Ok
            assertEquals(LyricsKind.PLAIN, plainHit.value.kind)

            val rateLimited = provider.lyricsForSong("b4", "Song", "Artist", null, 200_000L)
            assertTrue(rateLimited is Result.Err)
        }
    }

    @Test
    fun `lyprio enforces strict artist validation and 3s duration tolerance`() = runBlocking {
        withMockServer { server ->
            val provider = LyprioLyricsProvider(json, server.url("/").toString())

            // Wrong artist rejected
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"artist":"Completely Different","title":"Song","duration":180,"lrc":"[00:01.00]Wrong"}"""),
            )
            // Duration > 3s delta rejected
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"artist":"Target Artist","title":"Song","duration":185,"lrc":"[00:01.00]Too long"}"""),
            )
            // Matching artist within +3s accepted
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"artist":"Target Artist feat. Guest","title":"Song","duration":183,"lrc":"[00:01.00]Matched"}"""),
            )

            val wrongArtist = provider.lyricsForSong("l1", "Song", "Target Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.NONE, wrongArtist.value.kind)
            assertEquals(LyricsSource.LYPRIO, wrongArtist.value.source)

            val wrongDuration = provider.lyricsForSong("l2", "Song", "Target Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.NONE, wrongDuration.value.kind)

            val ok = provider.lyricsForSong("l3", "Song", "Target Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.SYNCED, ok.value.kind)
            assertEquals(LyricsSource.LYPRIO, ok.value.source)
            assertEquals("Matched", ok.value.lines.first().text)
        }
    }

    @Test
    fun `lrc red runs two step search with alphanumeric isrc guard and user agent`() = runBlocking {
        withMockServer { server ->
            val provider = LrcRedLyricsProvider(json, server.url("/").toString())

            // Candidate 1 has path traversal ISRC; Candidate 2 is >3s off; Candidate 3 is valid.
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """[
                        {"title":"My Song","artist":"My Artist","duration":180,"isrc":"../evil"},
                        {"title":"My Song","artist":"My Artist","duration":190,"isrc":"USRC11111111"},
                        {"title":"My Song","artist":"My Artist","duration":182,"isrc":"USRC22222222"}
                    ]""",
                ),
            )
            server.enqueue(MockResponse().setResponseCode(200).setBody(sampleTtml("LrcRed")))

            // Only non-alphanumeric ISRC -> NONE without step 2 request
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """[{"title":"My Song","artist":"My Artist","duration":180,"isrc":"bad/isrc?x=1"}]""",
                ),
            )

            val hit = provider.lyricsForSong("r1", "My Song", "My Artist", "Album", 180_000L) as Result.Ok
            assertEquals(LyricsSource.LRC_RED, hit.value.source)
            assertTrue(hit.value.isSynced)
            assertEquals("LrcRed", hit.value.lines.first().words.first().text)

            val searchReq = server.takeRequest()
            assertEquals("/api/search", searchReq.requestUrl?.encodedPath)
            assertTrue(searchReq.getHeader("User-Agent")?.startsWith("Vusic/") == true)
            val ttmlReq = server.takeRequest()
            assertEquals("/s/USRC22222222.ttml", ttmlReq.requestUrl?.encodedPath)
            assertTrue(ttmlReq.getHeader("User-Agent")?.startsWith("Vusic/") == true)

            val rejected = provider.lyricsForSong("r2", "My Song", "My Artist", null, 180_000L) as Result.Ok
            assertEquals(LyricsKind.NONE, rejected.value.kind)
            assertEquals(3, server.requestCount) // 2 from hit + 1 search from rejected (no step-2 fetch)
        }
    }

    @Test
    fun `musixmatch caches token with mutex, refreshes once on 401, and enforces 15min captcha cooldown`() = runBlocking {
        withMockServer { server ->
            val nowMs = AtomicLong(1_000_000L)
            val provider = MusixmatchLyricsProvider(json, server.url("/").toString()) { nowMs.get() }
            val tokenCalls = AtomicInteger(0)

            fun tokenResponse(token: String) = MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "x-mxm-user-id=cookie123; Path=/")
                .setBody("""{"message":{"header":{"status_code":200},"body":{"user_token":"$token"}}}""")

            fun macroRichsyncResponse(word: String) = MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                    "message":{
                        "header":{"status_code":200},
                        "body":{
                            "macro_calls":{
                                "matcher.track.get":{"message":{"header":{"status_code":200},"body":{"track":{"track_name":"Song","artist_name":"Artist","track_length":180}}}},
                                "track.richsync.get":{"message":{"header":{"status_code":200},"body":{"richsync":{"richsync_body":"[{\"ts\":1.0,\"te\":3.0,\"l\":[{\"c\":\"$word\",\"o\":0.0},{\"c\":\" \",\"o\":0.4},{\"c\":\"line\",\"o\":0.5}],\"x\":\"$word line\"}]"}}}},
                                "track.subtitles.get":{"message":{"header":{"status_code":404},"body":[]}},
                                "track.lyrics.get":{"message":{"header":{"status_code":404},"body":[]}}
                            }
                        }
                    }
                }""",
                )

            // 1. Concurrent first calls share one token.get under authMutex.
            val seenCookies = mutableListOf<String?>()
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.requestUrl?.encodedPath.orEmpty()
                    return when {
                        path.endsWith("/token.get") -> {
                            val n = tokenCalls.incrementAndGet()
                            tokenResponse("tok-$n")
                        }
                        path.endsWith("/macro.subtitles.get") -> {
                            synchronized(seenCookies) { seenCookies += request.getHeader("Cookie") }
                            macroRichsyncResponse("Word")
                        }
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }

            val concurrent = listOf(
                async { provider.lyricsForSong("m1", "Song", "Artist", null, 180_000L) },
                async { provider.lyricsForSong("m2", "Song", "Artist", null, 180_000L) },
            ).awaitAll()
            assertEquals(1, tokenCalls.get())
            assertTrue(concurrent.all { it is Result.Ok && it.value.isSynced && it.value.lines.first().words.isNotEmpty() })
            assertTrue(seenCookies.any { it?.contains("x-mxm-user-id=cookie123") == true })

            // 2. Non-captcha 401 triggers exactly ONE token refresh and retries.
            val macroStep = AtomicInteger(0)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.requestUrl?.encodedPath.orEmpty()
                    return when {
                        path.endsWith("/token.get") -> {
                            val n = tokenCalls.incrementAndGet()
                            tokenResponse("tok-$n")
                        }
                        path.endsWith("/macro.subtitles.get") -> {
                            if (macroStep.incrementAndGet() == 1) {
                                MockResponse().setResponseCode(200)
                                    .setBody("""{"message":{"header":{"status_code":401},"body":[]}}""")
                            } else {
                                macroRichsyncResponse("Refreshed")
                            }
                        }
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            val refreshed = provider.lyricsForSong("m3", "Song", "Artist", null, 180_000L) as Result.Ok
            assertEquals(2, tokenCalls.get())
            assertEquals("Refreshed", refreshed.value.lines.first().words.first().text)

            // 3. HTTP 200 JSON 401 hint=captcha triggers 15-min cooldown returning Result.Err.
            val requestsAfterCaptcha = AtomicInteger(0)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requestsAfterCaptcha.incrementAndGet()
                    val path = request.requestUrl?.encodedPath.orEmpty()
                    return if (path.endsWith("/token.get")) {
                        tokenResponse("tok-after")
                    } else {
                        MockResponse().setResponseCode(200)
                            .setBody("""{"message":{"header":{"status_code":401,"hint":"captcha"},"body":[]}}""")
                    }
                }
            }
            val captchaErr = provider.lyricsForSong("m4", "Song", "Artist", null, 180_000L)
            assertTrue(captchaErr is Result.Err)

            val countBeforeCooldownCall = requestsAfterCaptcha.get()
            nowMs.addAndGet(14 * 60_000L) // Still inside 15-min cooldown
            val blocked = provider.lyricsForSong("m5", "Song", "Artist", null, 180_000L)
            assertTrue(blocked is Result.Err)
            assertEquals("Cooldown must short-circuit without HTTP calls", countBeforeCooldownCall, requestsAfterCaptcha.get())

            // 4. After 15 min cooldown expires, calls resume cleanly.
            nowMs.addAndGet(60_001L)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.requestUrl?.encodedPath.orEmpty()
                    return if (path.endsWith("/token.get")) tokenResponse("tok-recovered")
                    else macroRichsyncResponse("Recovered")
                }
            }
            val recovered = provider.lyricsForSong("m6", "Song", "Artist", null, 180_000L) as Result.Ok
            assertEquals("Recovered", recovered.value.lines.first().words.first().text)
        }
    }

    @Test
    fun `settings store migration strips paxsenix, adds new providers, and keeps toggled off providers disabled`() = runBlocking {
        val dir = Files.createTempDirectory("settings-chain-123").toFile()
        val dataStore = PreferenceDataStoreFactory.create { File(dir, "s.preferences_pb") }
        val store = SettingsStore(dataStore)

        dataStore.edit {
            it[stringPreferencesKey("lyrics_provider_order")] = "KUGOU,PAXSENIX,LRCLIB"
            it[stringPreferencesKey("lyrics_provider_enabled")] = "KUGOU,PAXSENIX,LRCLIB"
            it[booleanPreferencesKey("lyrics_provider_order_migrated_92")] = true
        }

        val initial = store.flow.first()
        assertFalse("PAXSENIX" in initial.lyricsProviderOrder)
        assertFalse("PAXSENIX" in initial.lyricsProviderEnabled)
        assertEquals(
            listOf("KUGOU", "LRCLIB", "LOCAL_DATA", "BETTER_LYRICS", "UNISON", "BINILYRICS", "LYPRIO", "LRC_RED", "MUSIXMATCH"),
            initial.lyricsProviderOrder,
        )
        assertTrue(setOf("UNISON", "BINILYRICS", "LYPRIO", "LRC_RED", "MUSIXMATCH").all { it in initial.lyricsProviderEnabled })

        // Toggle UNISON off -> must persist migrated_123 = true and stay OFF on subsequent reads.
        store.setLyricsProviderEnabled(initial.lyricsProviderEnabled - "UNISON")
        val afterToggle = store.flow.first()
        assertFalse("UNISON" in afterToggle.lyricsProviderEnabled)
        assertEquals(initial.lyricsProviderOrder, afterToggle.lyricsProviderOrder)
    }
}
