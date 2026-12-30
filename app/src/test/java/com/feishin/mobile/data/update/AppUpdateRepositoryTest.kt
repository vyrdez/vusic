package com.feishin.mobile.data.update

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.feishin.mobile.data.settings.SettingsStore
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdateRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var updatesDir: File
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var repoScope: CoroutineScope
    private lateinit var settingsStore: SettingsStore
    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        updatesDir = File(tmp.root, "updates").apply { mkdirs() }
        dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repoScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        settingsStore = SettingsStore(
            PreferenceDataStoreFactory.create(
                scope = dataStoreScope,
                produceFile = { File(tmp.root, "settings_${UUID.randomUUID()}.preferences_pb") },
            ),
        )
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
        repoScope.cancel()
        dataStoreScope.cancel()
    }

    private fun sampleUpdate(
        version: String = "1.5.5",
        downloadUrl: String = "https://github.com/vyrdez/vusic/releases/download/v$version/vusic-$version.apk",
        sizeBytes: Long = 1024L,
        sha256Hex: String? = null,
    ) = AvailableUpdate(
        versionName = version,
        tagName = "v$version",
        title = "Vusic $version",
        releaseNotes = "Release notes for $version",
        htmlUrl = "https://github.com/vyrdez/vusic/releases/tag/v$version",
        publishedAt = "2026-12-30T00:00:00Z",
        assetName = "vusic-$version.apk",
        downloadUrl = downloadUrl,
        sizeBytes = sizeBytes,
        sha256Hex = sha256Hex,
        matchedAbi = "arm64-v8a",
    )

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun newRepo(
        checkLatest: suspend (String?) -> UpdateCheckResult = { UpdateCheckResult.UpToDate(0L, null) },
        nowMs: () -> Long = { 10_000_000_000L },
        currentVersion: String = "1.5.4",
        downloadClient: OkHttpClient = AppUpdateRepository.defaultDownloadClient(),
        urlValidator: (String) -> Boolean = { UpdateAssetPicker.isAllowedDownloadUrl(it) },
        archiveVerifier: (File) -> ApkInstaller.ArchiveCheck = { ApkInstaller.ArchiveCheck.Valid },
        canInstall: Boolean = true,
        notificationAvailable: (AvailableUpdate) -> Unit = {},
        notificationReady: (AvailableUpdate, File) -> Unit = { _, _ -> },
        notificationCancel: () -> Unit = {},
        scheduleSyncer: (Boolean) -> Unit = {},
        downloadEnqueuer: (AvailableUpdate, Boolean) -> Unit = { _, _ -> },
    ) = AppUpdateRepository(
        updatesDir = updatesDir,
        settingsStore = settingsStore,
        checkLatest = checkLatest,
        json = json,
        clock = nowMs,
        currentVersionProvider = { currentVersion },
        downloadClient = downloadClient,
        urlValidator = urlValidator,
        archiveVerifier = archiveVerifier,
        canInstallProvider = { canInstall },
        launchInstaller = { ApkInstaller.InstallResult.Launched },
        notificationAvailable = notificationAvailable,
        notificationReady = notificationReady,
        notificationCancel = notificationCancel,
        scheduleSyncer = scheduleSyncer,
        downloadEnqueuer = downloadEnqueuer,
        scope = repoScope,
    )

    @Test
    fun autoCheckDisabled_skipsBackgroundCheckAndSetAutoCheckSyncsSchedule() = runTest {
        val synced = mutableListOf<Boolean>()
        val httpCalls = AtomicInteger(0)
        val repo = newRepo(
            checkLatest = {
                httpCalls.incrementAndGet()
                UpdateCheckResult.UpToDate(123L, null)
            },
            scheduleSyncer = { synced.add(it) },
        )

        repo.setAutoCheckEnabled(false)
        repo.checkForUpdates(manual = false)

        assertFalse(settingsStore.settingsNow().autoCheckUpdates)
        assertEquals(listOf(false), synced)
        assertEquals(0, httpCalls.get())
    }

    @Test
    fun autoCheckEnabled_throttlesWithin24hAndRunsPast24h() = runTest {
        val now = 10_000_000_000L
        val httpCalls = AtomicInteger(0)
        val repo = newRepo(
            checkLatest = {
                httpCalls.incrementAndGet()
                UpdateCheckResult.UpToDate(now, null)
            },
            nowMs = { now },
        )

        settingsStore.setAutoCheckUpdates(true)
        settingsStore.setLastUpdateCheckMs(now - AppUpdateRepository.CHECK_INTERVAL_MS + 1_000L)
        repo.checkForUpdates(manual = false)
        assertEquals(0, httpCalls.get())

        settingsStore.setLastUpdateCheckMs(now - AppUpdateRepository.CHECK_INTERVAL_MS)
        repo.checkForUpdates(manual = false)
        assertEquals(1, httpCalls.get())
    }

    @Test
    fun manualCheck_overridesAutoCheckDisabledAnd24hThrottle() = runTest {
        val now = 10_000_000_000L
        val update = sampleUpdate("1.5.5")
        val httpCalls = AtomicInteger(0)
        val repo = newRepo(
            checkLatest = {
                httpCalls.incrementAndGet()
                UpdateCheckResult.UpdateAvailable(update, now, "\"e1\"")
            },
            nowMs = { now },
        )

        settingsStore.setAutoCheckUpdates(false)
        settingsStore.setLastUpdateCheckMs(now - 1_000L)
        repo.checkForUpdates(manual = true)

        assertEquals(1, httpCalls.get())
        assertTrue(repo.state.value is UpdateUiState.Available)
        assertEquals(update, (repo.state.value as UpdateUiState.Available).update)
    }

    @Test
    fun offlineMode_skipsBackgroundSilentlyAndManualEmitsNonRetryableError() = runTest {
        val httpCalls = AtomicInteger(0)
        val repo = newRepo(
            checkLatest = {
                httpCalls.incrementAndGet()
                UpdateCheckResult.UpToDate(0L, null)
            },
        )
        settingsStore.setOfflineMode(true)

        repo.checkForUpdates(manual = false)
        assertEquals(0, httpCalls.get())
        assertEquals(UpdateUiState.Idle, repo.state.value)

        repo.checkForUpdates(manual = true)
        assertEquals(0, httpCalls.get())
        assertEquals(
            UpdateUiState.Error("Offline mode is enabled", canRetry = false),
            repo.state.value,
        )
    }

    @Test
    fun dismissBanner_persistsVersionAndNewerVersionIsNotDismissed() = runTest {
        val notified = mutableListOf<String>()
        val cancelled = AtomicInteger(0)
        val nextUpdate = AtomicReference(sampleUpdate("1.5.5"))
        val repo = newRepo(
            checkLatest = { UpdateCheckResult.UpdateAvailable(nextUpdate.get(), 10_000_000_000L, null) },
            notificationAvailable = { notified.add(it.versionName) },
            notificationCancel = { cancelled.incrementAndGet() },
        )

        repo.dismissBanner("1.5.5")
        assertEquals("1.5.5", settingsStore.settingsNow().dismissedUpdateVersion)
        assertEquals(1, cancelled.get())

        repo.checkForUpdates(manual = false, allowBackgroundNotify = true)
        assertTrue(notified.isEmpty())

        settingsStore.setLastUpdateCheckMs(0L)
        nextUpdate.set(sampleUpdate("1.5.6"))
        repo.checkForUpdates(manual = false, allowBackgroundNotify = true)
        assertEquals(listOf("1.5.6"), notified)
    }

    @Test
    fun initialize_clearsStaleCacheDismissedVersionAndOldApksWhenUpToDate() = runTest {
        val staleUpdate = sampleUpdate("1.5.5")
        settingsStore.setCachedUpdateJson(json.encodeToString(AvailableUpdate.serializer(), staleUpdate))
        settingsStore.setDismissedUpdateVersion("1.5.5")
        val oldApk = File(updatesDir, "vusic-1.5.4.apk").apply { writeText("old") }
        val stalePart = File(updatesDir, "vusic-1.5.5.apk.part").apply { writeText("part") }
        val cancelled = AtomicInteger(0)

        val repo = newRepo(
            currentVersion = "1.5.5",
            notificationCancel = { cancelled.incrementAndGet() },
        )
        repo.initialize()

        val settings = settingsStore.settingsNow()
        assertEquals("", settings.cachedUpdateJson)
        assertEquals("", settings.dismissedUpdateVersion)
        assertFalse(oldApk.exists())
        assertFalse(stalePart.exists())
        assertEquals(1, cancelled.get())
        assertEquals(UpdateUiState.Idle, repo.state.value)
    }

    @Test
    fun autoDownloadWifiEnabled_backgroundCheckEnqueuesUnmeteredDownload() = runTest {
        val update = sampleUpdate("1.5.5")
        val enqueued = mutableListOf<Pair<AvailableUpdate, Boolean>>()
        val repo = newRepo(
            checkLatest = { UpdateCheckResult.UpdateAvailable(update, 10_000_000_000L, null) },
            downloadEnqueuer = { u, unmetered -> enqueued.add(u to unmetered) },
        )

        settingsStore.setAutoCheckUpdates(true)
        settingsStore.setAutoDownloadUpdatesWifi(true)
        repo.checkForUpdates(manual = false)

        assertEquals(listOf(update to true), enqueued)
    }

    @Test
    fun performDownloadInternal_transitionsDownloadingVerifyingReadyToInstallAndCleansStaleFiles() = runTest {
        val payloadText = "fake-apk-payload-bytes-for-testing".repeat(64)
        val payload = payloadText.toByteArray(Charsets.UTF_8)
        val update = sampleUpdate(
            version = "1.5.5",
            downloadUrl = server.url("/vusic-1.5.5.apk").toString(),
            sizeBytes = payload.size.toLong(),
            sha256Hex = sha256Hex(payload),
        )
        val staleApk = File(updatesDir, "vusic-1.5.0.apk").apply { writeText("stale") }
        val stalePart = File(updatesDir, "vusic-1.5.5.apk.part").apply { writeText("partial") }

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(payloadText),
        )

        lateinit var repo: AppUpdateRepository
        var stateDuringDownload: UpdateUiState? = null
        var stateDuringVerify: UpdateUiState? = null
        var notifiedReadyFile: File? = null

        val observingClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                stateDuringDownload = repo.state.value
                chain.proceed(chain.request())
            }
            .build()

        repo = newRepo(
            downloadClient = observingClient,
            urlValidator = { true },
            archiveVerifier = {
                stateDuringVerify = repo.state.value
                ApkInstaller.ArchiveCheck.Valid
            },
            canInstall = true,
            notificationReady = { _, file -> notifiedReadyFile = file },
        )

        val ok = repo.performDownloadInternal(update)

        assertTrue(ok)
        assertTrue(stateDuringDownload is UpdateUiState.Downloading)
        assertTrue(stateDuringVerify is UpdateUiState.Verifying)
        assertTrue(repo.state.value is UpdateUiState.ReadyToInstall)
        val ready = repo.state.value as UpdateUiState.ReadyToInstall
        assertEquals(update, ready.update)
        assertFalse(ready.needsInstallPermission)
        assertFalse(staleApk.exists())
        assertFalse(stalePart.exists())
        assertTrue(ready.apkFile.exists())
        assertEquals(ready.apkFile, notifiedReadyFile)
        assertArrayEquals(payload, ready.apkFile.readBytes())
    }

    @Test
    fun performDownloadInternal_rejectedArchiveVerifierDeletesPartAndEmitsRetryableError() = runTest {
        val payloadText = "signed-with-wrong-key".repeat(32)
        val payload = payloadText.toByteArray(Charsets.UTF_8)
        val update = sampleUpdate(
            version = "1.5.5",
            downloadUrl = server.url("/vusic-1.5.5.apk").toString(),
            sizeBytes = payload.size.toLong(),
            sha256Hex = sha256Hex(payload),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(payloadText),
        )

        val repo = newRepo(
            urlValidator = { true },
            archiveVerifier = { ApkInstaller.ArchiveCheck.Invalid("Update signature doesn't match this app") },
        )

        val ok = repo.performDownloadInternal(update)

        assertFalse(ok)
        val finalApk = File(updatesDir, "vusic-1.5.5.apk")
        val partFile = File(updatesDir, "vusic-1.5.5.apk.part")
        assertFalse(partFile.exists())
        assertFalse(finalApk.exists())
        assertEquals(
            UpdateUiState.Error(
                message = "Update signature doesn't match this app",
                canRetry = true,
                fallbackUrl = update.htmlUrl,
            ),
            repo.state.value,
        )
    }
}
