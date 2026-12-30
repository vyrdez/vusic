package com.feishin.mobile.data.update

import android.content.Context
import com.feishin.mobile.BuildConfig
import com.feishin.mobile.core.common.VersionComparator
import com.feishin.mobile.data.settings.SettingsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** Single source of truth for app update checks, verified APK downloads, and install state. */
@Singleton
class AppUpdateRepository internal constructor(
    private val updatesDir: File,
    private val settingsStore: SettingsStore,
    private val checkLatest: suspend (etag: String?) -> UpdateCheckResult,
    private val json: kotlinx.serialization.json.Json,
    private val clock: () -> Long = System::currentTimeMillis,
    private val currentVersionProvider: () -> String = { BuildConfig.VERSION_NAME },
    private val downloadClient: OkHttpClient = defaultDownloadClient(),
    private val urlValidator: (String) -> Boolean = { UpdateAssetPicker.isAllowedDownloadUrl(it) },
    private val archiveVerifier: (File) -> ApkInstaller.ArchiveCheck,
    private val canInstallProvider: () -> Boolean,
    private val launchInstaller: (File) -> ApkInstaller.InstallResult,
    private val notificationAvailable: (AvailableUpdate) -> Unit = {},
    private val notificationProgress: (AvailableUpdate, Int) -> Unit = { _, _ -> },
    private val notificationReady: (AvailableUpdate, File) -> Unit = { _, _ -> },
    private val notificationCancel: () -> Unit = {},
    private val scheduleSyncer: (Boolean) -> Unit = {},
    private val downloadEnqueuer: (AvailableUpdate, Boolean) -> Unit = { _, _ -> },
    private val downloadWorkCanceller: () -> Unit = {},
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        settingsStore: SettingsStore,
        client: GitHubUpdateClient,
        installer: ApkInstaller,
        scheduler: UpdateScheduler,
        json: kotlinx.serialization.json.Json,
    ) : this(
        updatesDir = File(context.cacheDir, UPDATES_DIR_NAME),
        settingsStore = settingsStore,
        checkLatest = { etag -> client.checkLatest(etag) },
        json = json,
        archiveVerifier = { file -> installer.verifyArchive(file) },
        canInstallProvider = { installer.canInstallPackages() },
        launchInstaller = { file -> installer.launchInstall(file) },
        notificationAvailable = { update -> UpdateNotifications.postAvailable(context, update) },
        notificationProgress = { update, pct -> UpdateNotifications.postProgress(context, update, pct) },
        notificationReady = { update, apk -> UpdateNotifications.postReady(context, update, apk) },
        notificationCancel = { UpdateNotifications.cancel(context) },
        scheduleSyncer = { enabled -> scheduler.syncSchedule(enabled) },
        downloadEnqueuer = { update, unmetered -> scheduler.enqueueDownload(update, unmetered) },
        downloadWorkCanceller = { scheduler.cancelDownload() },
    )

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val checkMutex = Mutex()
    private val downloadMutex = Mutex()
    private val jobLock = Any()
    private var activeDownloadJob: Job? = null
    private var activeDownloadVersion: String? = null

    /** Syncs background schedule and restores or cleans cached update artifacts off the main thread. */
    suspend fun initialize() = withContext(Dispatchers.IO) {
        val settings = settingsStore.settingsNow()
        runCatching { scheduleSyncer(settings.autoCheckUpdates) }

        val currentVersion = currentVersionProvider()
        if (settings.dismissedUpdateVersion.isNotBlank() &&
            !VersionComparator.isNewer(settings.dismissedUpdateVersion, currentVersion)
        ) {
            settingsStore.setDismissedUpdateVersion("")
        }

        val cached = decodeCachedUpdate(settings.cachedUpdateJson)
        if (cached == null) {
            if (settings.cachedUpdateJson.isNotBlank()) {
                settingsStore.setCachedUpdateJson("")
            }
            cleanUpdatesDir()
            return@withContext
        }

        if (!VersionComparator.isNewer(cached.versionName, currentVersion)) {
            settingsStore.setCachedUpdateJson("")
            cleanUpdatesDir()
            notificationCancel()
            if (_state.value is UpdateUiState.Idle) {
                _state.value = UpdateUiState.Idle
            }
            return@withContext
        }

        val restoredState = restoreStateForUpdate(cached)
        if (_state.value is UpdateUiState.Idle) {
            _state.value = restoredState
        }
    }

    /** Checks GitHub Releases for a newer version; silent background calls respect throttle & preferences. */
    suspend fun checkForUpdates(
        manual: Boolean,
        allowBackgroundNotify: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        checkMutex.withLock {
            val settings = settingsStore.settingsNow()
            val now = clock()
            val currentVersion = currentVersionProvider()

            if (!manual) {
                if (!settings.autoCheckUpdates || settings.offlineMode) return@withLock
                if (settings.lastUpdateCheckMs > 0L && (now - settings.lastUpdateCheckMs) < CHECK_INTERVAL_MS) {
                    return@withLock
                }
            } else if (settings.offlineMode) {
                _state.value = UpdateUiState.Error("Offline mode is enabled", canRetry = false)
                return@withLock
            }

            if (_state.value is UpdateUiState.Downloading || _state.value is UpdateUiState.Verifying) {
                return@withLock
            }

            val cached = decodeCachedUpdate(settings.cachedUpdateJson)
                ?.takeIf { VersionComparator.isNewer(it.versionName, currentVersion) }

            if (manual) {
                _state.value = UpdateUiState.Checking
            }

            val etag = settings.updateEtag.ifBlank { null }
            when (val result = checkLatest(etag)) {
                is UpdateCheckResult.NotModified -> {
                    settingsStore.setLastUpdateCheckMs(result.checkedAtMs)
                    if (cached != null) {
                        _state.value = restoreStateForUpdate(cached)
                    } else if (manual || _state.value is UpdateUiState.Idle || _state.value is UpdateUiState.Checking) {
                        _state.value = UpdateUiState.UpToDate(result.checkedAtMs)
                    }
                }

                is UpdateCheckResult.UpToDate -> {
                    settingsStore.setLastUpdateCheckMs(result.checkedAtMs)
                    result.etag?.let { settingsStore.setUpdateEtag(it) }
                    settingsStore.setCachedUpdateJson("")
                    cleanUpdatesDir()
                    notificationCancel()
                    _state.value = UpdateUiState.UpToDate(result.checkedAtMs)
                }

                is UpdateCheckResult.UpdateAvailable -> {
                    val update = result.update
                    settingsStore.setLastUpdateCheckMs(result.checkedAtMs)
                    result.etag?.let { settingsStore.setUpdateEtag(it) }
                    if (!VersionComparator.isNewer(update.versionName, currentVersion)) {
                        settingsStore.setCachedUpdateJson("")
                        cleanUpdatesDir()
                        notificationCancel()
                        _state.value = UpdateUiState.UpToDate(result.checkedAtMs)
                        return@withLock
                    }
                    settingsStore.setCachedUpdateJson(
                        json.encodeToString(AvailableUpdate.serializer(), update),
                    )
                    val nextState = restoreStateForUpdate(update)
                    _state.value = nextState

                    if (allowBackgroundNotify && settings.dismissedUpdateVersion != update.versionName) {
                        notificationAvailable(update)
                    }
                    if (!manual &&
                        settings.autoCheckUpdates &&
                        settings.autoDownloadUpdatesWifi &&
                        nextState is UpdateUiState.Available
                    ) {
                        runCatching { downloadEnqueuer(update, true) }
                    }
                }

                is UpdateCheckResult.Error -> {
                    if (manual) {
                        _state.value = if (cached != null) {
                            UpdateUiState.Available(cached, lastError = result.message)
                        } else {
                            UpdateUiState.Error(
                                message = result.message,
                                canRetry = true,
                                fallbackUrl = null,
                            )
                        }
                    }
                }
            }
        }
    }

    /** Starts an immediate cancellable APK download in the repository scope. */
    fun startDownload(update: AvailableUpdate) {
        synchronized(jobLock) {
            if (activeDownloadJob?.isActive == true && activeDownloadVersion == update.versionName) {
                return
            }
            activeDownloadJob?.cancel()
            activeDownloadVersion = update.versionName
            activeDownloadJob = scope.launch {
                try {
                    performDownloadInternal(update)
                } finally {
                    synchronized(jobLock) {
                        if (activeDownloadVersion == update.versionName) {
                            activeDownloadJob = null
                            activeDownloadVersion = null
                        }
                    }
                }
            }
        }
    }

    /** Cancels any active foreground or scheduled download and removes partial files. */
    fun cancelDownload() {
        val current = _state.value
        synchronized(jobLock) {
            activeDownloadJob?.cancel()
            activeDownloadJob = null
            activeDownloadVersion = null
        }
        runCatching { downloadWorkCanceller() }
        notificationCancel()
        deletePartialFiles()
        when (current) {
            is UpdateUiState.Downloading -> _state.value = UpdateUiState.Available(current.update)
            is UpdateUiState.Verifying -> _state.value = UpdateUiState.Available(current.update)
            else -> Unit
        }
    }

    /** Downloads, verifies hash/size/signature, and atomically finalizes [update] on disk. */
    internal suspend fun performDownloadInternal(update: AvailableUpdate): Boolean = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            if (!urlValidator(update.downloadUrl)) {
                _state.value = UpdateUiState.Error(
                    message = "Untrusted update download URL",
                    canRetry = false,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                _state.value = UpdateUiState.Error(
                    message = "Unable to create update cache directory",
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            val finalFile = apkFileFor(update.versionName)
            val partFile = File(updatesDir, "${finalFile.name}.part")
            cleanUpdatesDir(keep = finalFile.takeIf { it.exists() })
            if (partFile.exists()) partFile.delete()

            // Reuse existing verified APK instead of re-downloading.
            if (finalFile.exists() && isVerifiedApk(finalFile, update)) {
                val needsPerm = !canInstallProvider()
                _state.value = UpdateUiState.ReadyToInstall(update, finalFile, needsInstallPermission = needsPerm)
                notificationReady(update, finalFile)
                return@withLock true
            }
            if (finalFile.exists()) finalFile.delete()

            _state.value = UpdateUiState.Downloading(
                update = update,
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = update.sizeBytes.coerceAtLeast(0L),
            )

            val response = try {
                openAllowedResponse(update.downloadUrl)
            } catch (e: CancellationException) {
                partFile.delete()
                _state.value = UpdateUiState.Available(update)
                throw e
            } catch (e: Exception) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Error(
                    message = e.message ?: "Failed to download update",
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            try {
                response.use { resp ->
                    val body = resp.body ?: throw IOException("Empty response body")
                    val contentLength = body.contentLength()
                    val totalBytes = when {
                        contentLength > 0L -> contentLength
                        update.sizeBytes > 0L -> update.sizeBytes
                        else -> -1L
                    }

                    var downloaded = 0L
                    var lastProgress = -1f
                    var lastEmitMs = 0L
                    val buffer = ByteArray(STREAM_BUFFER_BYTES)

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = clock()
                                val progress = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                val shouldEmit = if (totalBytes > 0L) {
                                    progress >= 1f ||
                                        lastProgress < 0f ||
                                        (progress - lastProgress) >= PROGRESS_MIN_DELTA ||
                                        (now - lastEmitMs) >= PROGRESS_MIN_INTERVAL_MS
                                } else {
                                    lastEmitMs == 0L || (now - lastEmitMs) >= PROGRESS_MIN_INTERVAL_MS
                                }
                                if (shouldEmit) {
                                    lastProgress = progress
                                    lastEmitMs = now
                                    _state.value = UpdateUiState.Downloading(
                                        update = update,
                                        progress = progress,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes.coerceAtLeast(0L),
                                    )
                                    val pct = (progress * 100f).toInt().coerceIn(0, 100)
                                    notificationProgress(update, pct)
                                }
                            }
                            output.flush()
                        }
                    }
                }
            } catch (e: CancellationException) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Available(update)
                throw e
            } catch (e: Exception) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Error(
                    message = e.message ?: "Download interrupted",
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            _state.value = UpdateUiState.Verifying(update)

            val integrity = ApkIntegrityVerifier.verifySizeAndHash(
                file = partFile,
                expectedSizeBytes = update.sizeBytes,
                expectedSha256Hex = update.sha256Hex,
            )
            if (integrity is ApkIntegrityVerifier.VerifyResult.Failed) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Error(
                    message = integrity.reason,
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            val archiveCheck = archiveVerifier(partFile)
            if (archiveCheck is ApkInstaller.ArchiveCheck.Invalid) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Error(
                    message = archiveCheck.reason,
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.delete()
                notificationCancel()
                _state.value = UpdateUiState.Error(
                    message = "Failed to save verified update file",
                    canRetry = true,
                    fallbackUrl = update.htmlUrl,
                )
                return@withLock false
            }

            val needsPerm = !canInstallProvider()
            _state.value = UpdateUiState.ReadyToInstall(
                update = update,
                apkFile = finalFile,
                needsInstallPermission = needsPerm,
            )
            notificationReady(update, finalFile)
            true
        }
    }

    fun installUpdate(apkFile: File): ApkInstaller.InstallResult {
        val result = launchInstaller(apkFile)
        if (result is ApkInstaller.InstallResult.NeedsPermission) {
            val current = _state.value
            if (current is UpdateUiState.ReadyToInstall && !current.needsInstallPermission) {
                _state.value = current.copy(needsInstallPermission = true)
            }
        }
        return result
    }

    fun refreshInstallPermission() {
        val current = _state.value
        if (current is UpdateUiState.ReadyToInstall) {
            val needsPerm = !canInstallProvider()
            if (current.needsInstallPermission != needsPerm) {
                _state.value = current.copy(needsInstallPermission = needsPerm)
            }
        }
    }

    suspend fun dismissBanner(version: String) {
        settingsStore.setDismissedUpdateVersion(version)
        notificationCancel()
    }

    suspend fun setAutoCheckEnabled(enabled: Boolean) {
        settingsStore.setAutoCheckUpdates(enabled)
        runCatching { scheduleSyncer(enabled) }
    }

    suspend fun setAutoDownloadWifiEnabled(enabled: Boolean) {
        settingsStore.setAutoDownloadUpdatesWifi(enabled)
    }

    private fun openAllowedResponse(initialUrl: String): Response {
        var currentUrl = initialUrl
        val userAgent = "Vusic/${currentVersionProvider()} (Android)"

        repeat(MAX_REDIRECTS + 1) { hop ->
            if (!urlValidator(currentUrl)) {
                throw IOException("Blocked redirect to untrusted host")
            }
            val request = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()
            val response = downloadClient.newCall(request).execute()
            if (!response.isRedirect) {
                if (!response.isSuccessful) {
                    val code = response.code
                    response.close()
                    throw IOException("Download failed (HTTP $code)")
                }
                return response
            }
            val location = response.header("Location")
            val resolved = location?.let { response.request.url.resolve(it)?.toString() }
            response.close()
            if (resolved.isNullOrBlank()) {
                throw IOException("Redirect missing Location header")
            }
            if (hop == MAX_REDIRECTS) {
                throw IOException("Too many redirects while downloading update")
            }
            currentUrl = resolved
        }
        throw IOException("Too many redirects while downloading update")
    }

    private fun restoreStateForUpdate(update: AvailableUpdate): UpdateUiState {
        val apk = apkFileFor(update.versionName)
        return if (apk.exists() && isVerifiedApk(apk, update)) {
            UpdateUiState.ReadyToInstall(
                update = update,
                apkFile = apk,
                needsInstallPermission = !canInstallProvider(),
            )
        } else {
            if (apk.exists()) apk.delete()
            UpdateUiState.Available(update)
        }
    }

    private fun isVerifiedApk(file: File, update: AvailableUpdate): Boolean {
        val integrity = ApkIntegrityVerifier.verifySizeAndHash(
            file = file,
            expectedSizeBytes = update.sizeBytes,
            expectedSha256Hex = update.sha256Hex,
        )
        if (integrity !is ApkIntegrityVerifier.VerifyResult.Ok) return false
        return archiveVerifier(file) is ApkInstaller.ArchiveCheck.Valid
    }

    private fun decodeCachedUpdate(raw: String): AvailableUpdate? {
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString(AvailableUpdate.serializer(), raw) }.getOrNull()
    }

    private fun apkFileFor(versionName: String): File {
        val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(updatesDir, "vusic-$safeVersion.apk")
    }

    private fun cleanUpdatesDir(keep: File? = null) {
        val files = updatesDir.listFiles() ?: return
        val keepPath = keep?.canonicalPath
        for (file in files) {
            if (keepPath != null && runCatching { file.canonicalPath }.getOrNull() == keepPath) continue
            runCatching { file.delete() }
        }
    }

    private fun deletePartialFiles() {
        val files = updatesDir.listFiles() ?: return
        for (file in files) {
            if (file.name.endsWith(".part")) {
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        private const val UPDATES_DIR_NAME = "updates"
        private const val MAX_REDIRECTS = 5
        private const val STREAM_BUFFER_BYTES = 8 * 1024
        private const val PROGRESS_MIN_DELTA = 0.04f
        private const val PROGRESS_MIN_INTERVAL_MS = 250L

        internal fun defaultDownloadClient(): OkHttpClient =
            OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(10, TimeUnit.MINUTES)
                .build()
    }
}
