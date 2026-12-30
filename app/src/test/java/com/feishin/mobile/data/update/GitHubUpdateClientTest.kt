package com.feishin.mobile.data.update

import com.feishin.mobile.BuildConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GitHubUpdateClientTest {

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun productionClient(): OkHttpClient {
        val instance = GitHubUpdateClient(json)
        val field = GitHubUpdateClient::class.java.getDeclaredField("client")
        field.isAccessible = true
        return field.get(instance) as OkHttpClient
    }

    private fun newClient(
        httpClient: OkHttpClient = productionClient(),
        abis: Array<String> = arrayOf("arm64-v8a", "x86_64"),
        currentVersion: String = "1.5.4",
        nowMs: Long = 1_700_000_000_000L,
    ) = GitHubUpdateClient(
        json = json,
        baseUrl = server.url("/repos/vyrdez/vusic/releases/latest").toString(),
        client = httpClient,
        supportedAbisProvider = { abis },
        currentVersionProvider = { currentVersion },
        clock = { nowMs },
    )

    @Test
    fun checkLatest_200NewerReleaseReturnsUpdateAvailableAndVerifiesHeaders() = runTest {
        val sha = "ABCDEF0123456789".repeat(4)
        val body = """
            {
              "tag_name": "v1.5.5",
              "name": "Vusic 1.5.5",
              "body": "Bug fixes and improvements",
              "html_url": "https://github.com/vyrdez/vusic/releases/tag/v1.5.5",
              "prerelease": false,
              "draft": false,
              "published_at": "2026-12-30T00:00:00Z",
              "assets": [
                {
                  "name": "vusic-1.5.5-x86_64-release.apk",
                  "size": 1000,
                  "browser_download_url": "https://github.com/vyrdez/vusic/releases/download/v1.5.5/vusic-1.5.5-x86_64-release.apk",
                  "digest": "sha256:${"1".repeat(64)}"
                },
                {
                  "name": "vusic-1.5.5-arm64-v8a-release.apk",
                  "size": 2048,
                  "browser_download_url": "https://github.com/vyrdez/vusic/releases/download/v1.5.5/vusic-1.5.5-arm64-v8a-release.apk",
                  "digest": "sha256:$sha"
                }
              ]
            }
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("ETag", "\"etag-155\"")
                .setBody(body),
        )

        val result = newClient().checkLatest(etag = "\"etag-154\"")

        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val available = result as UpdateCheckResult.UpdateAvailable
        assertEquals(1_700_000_000_000L, available.checkedAtMs)
        assertEquals("\"etag-155\"", available.etag)
        assertEquals("1.5.5", available.update.versionName)
        assertEquals("v1.5.5", available.update.tagName)
        assertEquals("Vusic 1.5.5", available.update.title)
        assertEquals("Bug fixes and improvements", available.update.releaseNotes)
        assertEquals("https://github.com/vyrdez/vusic/releases/tag/v1.5.5", available.update.htmlUrl)
        assertEquals("2026-12-30T00:00:00Z", available.update.publishedAt)
        assertEquals("vusic-1.5.5-arm64-v8a-release.apk", available.update.assetName)
        assertEquals(
            "https://github.com/vyrdez/vusic/releases/download/v1.5.5/vusic-1.5.5-arm64-v8a-release.apk",
            available.update.downloadUrl,
        )
        assertEquals(2048L, available.update.sizeBytes)
        assertEquals(sha.lowercase(), available.update.sha256Hex)
        assertEquals("arm64-v8a", available.update.matchedAbi)

        val recorded = server.takeRequest()
        assertEquals("Vusic/${BuildConfig.VERSION_NAME}", recorded.getHeader("User-Agent"))
        assertEquals("application/vnd.github+json", recorded.getHeader("Accept"))
        assertEquals("2022-11-28", recorded.getHeader("X-GitHub-Api-Version"))
        assertEquals("\"etag-154\"", recorded.getHeader("If-None-Match"))
        assertNull(recorded.getHeader("Authorization"))
        assertNull(recorded.getHeader("X-Emby-Token"))
    }

    @Test
    fun checkLatest_omitsIfNoneMatchWhenEtagNullOrBlank() = runTest {
        server.enqueue(MockResponse().setResponseCode(304))
        newClient().checkLatest(etag = null)
        assertNull(server.takeRequest().getHeader("If-None-Match"))

        server.enqueue(MockResponse().setResponseCode(304))
        newClient().checkLatest(etag = "   ")
        assertNull(server.takeRequest().getHeader("If-None-Match"))
    }

    @Test
    fun checkLatest_200EqualOrOlderVersionReturnsUpToDate() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("ETag", "\"etag-eq\"")
                .setBody("""{"tag_name":"v1.5.4","assets":[]}"""),
        )
        val eqResult = newClient(currentVersion = "1.5.4").checkLatest()
        assertEquals(UpdateCheckResult.UpToDate(1_700_000_000_000L, "\"etag-eq\""), eqResult)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("ETag", "\"etag-old\"")
                .setBody("""{"tag_name":"v1.5.3","assets":[]}"""),
        )
        val oldResult = newClient(currentVersion = "1.5.4").checkLatest()
        assertEquals(UpdateCheckResult.UpToDate(1_700_000_000_000L, "\"etag-old\""), oldResult)
    }

    @Test
    fun checkLatest_200DraftReturnsUpToDate() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"tag_name":"v2.0.0","draft":true,"assets":[]}"""),
        )
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun checkLatest_200PrereleaseReturnsUpToDate() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"tag_name":"v2.0.0","prerelease":true,"assets":[]}"""),
        )
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun checkLatest_200NoCompatibleApkReturnsError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "tag_name": "v1.5.5",
                      "assets": [
                        {
                          "name": "vusic-1.5.5-x86-release.apk",
                          "size": 1000,
                          "browser_download_url": "https://github.com/vyrdez/vusic/releases/download/v1.5.5/vusic-1.5.5-x86-release.apk"
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
        )
        val result = newClient(abis = arrayOf("arm64-v8a")).checkLatest()
        assertTrue(result is UpdateCheckResult.Error)
        val err = result as UpdateCheckResult.Error
        assertTrue(err.message.startsWith("No compatible APK "))
    }

    @Test
    fun checkLatest_304ReturnsNotModified() = runTest {
        server.enqueue(MockResponse().setResponseCode(304))
        val result = newClient().checkLatest(etag = "\"prev\"")
        assertEquals(UpdateCheckResult.NotModified(1_700_000_000_000L), result)
    }

    @Test
    fun checkLatest_403ReturnsRateLimitedError() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error && result.rateLimited)
    }

    @Test
    fun checkLatest_429ReturnsRateLimitedError() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error && result.rateLimited)
    }

    @Test
    fun checkLatest_zeroRateLimitRemainingReturnsRateLimitedError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setHeader("X-RateLimit-Remaining", "0"),
        )
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error && result.rateLimited)
    }

    @Test
    fun checkLatest_404ReturnsError() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error && !result.rateLimited)
    }

    @Test
    fun checkLatest_500ReturnsError() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error && !result.rateLimited)
    }

    @Test
    fun checkLatest_malformedJsonReturnsError() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{not valid json"))
        val result = newClient().checkLatest()
        assertTrue(result is UpdateCheckResult.Error)
    }

    @Test
    fun checkLatest_closedSocketReturnsError() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val client = OkHttpClient.Builder().retryOnConnectionFailure(false).build()
        val result = newClient(httpClient = client).checkLatest()
        assertTrue(result is UpdateCheckResult.Error)
    }
}
