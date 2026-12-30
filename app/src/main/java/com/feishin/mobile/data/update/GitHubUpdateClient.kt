package com.feishin.mobile.data.update

import android.os.Build
import com.feishin.mobile.BuildConfig
import com.feishin.mobile.core.common.VersionComparator
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class GitHubUpdateClient internal constructor(
    private val json: Json,
    private val baseUrl: String = DEFAULT_API_BASE_URL,
    private val client: OkHttpClient,
    private val supportedAbisProvider: () -> Array<String> = { Build.SUPPORTED_ABIS },
    private val currentVersionProvider: () -> String = { BuildConfig.VERSION_NAME },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Inject
    constructor(json: Json) : this(
        json = json,
        baseUrl = DEFAULT_API_BASE_URL,
        client = defaultClient(),
    )

    private val parser: Json = Json(json) {
        ignoreUnknownKeys = true
    }

    suspend fun checkLatest(etag: String? = null): UpdateCheckResult = withContext(Dispatchers.IO) {
        val requestBuilder = Request.Builder()
            .url(baseUrl)
            .get()
        if (!etag.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", etag)
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { resp ->
                val now = clock()
                val etagHeader = resp.header("ETag")
                when {
                    resp.code == 304 -> UpdateCheckResult.NotModified(now)
                    resp.code == 429 || resp.code == 403 -> UpdateCheckResult.Error(
                        message = "GitHub rate limit reached. Try again later.",
                        rateLimited = true,
                    )
                    resp.code == 404 -> UpdateCheckResult.Error("No published release found.")
                    !resp.isSuccessful -> {
                        if (resp.header("X-RateLimit-Remaining") == "0") {
                            UpdateCheckResult.Error(
                                message = "GitHub rate limit reached. Try again later.",
                                rateLimited = true,
                            )
                        } else {
                            UpdateCheckResult.Error("Update check failed (HTTP ${resp.code})")
                        }
                    }
                    else -> {
                        val body = resp.body?.string().orEmpty()
                        val dto = runCatching {
                            parser.decodeFromString<GitHubReleaseDto>(body)
                        }.getOrNull() ?: return@use UpdateCheckResult.Error("Invalid update response.")

                        if (dto.draft || dto.prerelease) {
                            return@use UpdateCheckResult.UpToDate(now, etagHeader)
                        }
                        if (!VersionComparator.isNewer(dto.tag_name, currentVersionProvider())) {
                            return@use UpdateCheckResult.UpToDate(now, etagHeader)
                        }

                        val supportedAbis = supportedAbisProvider()
                        val picked = UpdateAssetPicker.pickApk(dto.assets, supportedAbis)
                            ?: return@use UpdateCheckResult.Error(
                                "No compatible APK found for ${supportedAbis.firstOrNull() ?: "this device"}",
                            )
                        val (asset, matchedAbi) = picked
                        val versionName = VersionComparator.normalize(dto.tag_name)
                        val update = AvailableUpdate(
                            versionName = versionName,
                            tagName = dto.tag_name,
                            title = dto.name.ifBlank { "Vusic $versionName" },
                            releaseNotes = dto.body,
                            htmlUrl = dto.html_url,
                            publishedAt = dto.published_at,
                            assetName = asset.name,
                            downloadUrl = asset.browser_download_url,
                            sizeBytes = asset.size,
                            sha256Hex = UpdateAssetPicker.parseSha256Digest(asset.digest),
                            matchedAbi = matchedAbi,
                        )
                        UpdateCheckResult.UpdateAvailable(update, now, etagHeader)
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            UpdateCheckResult.Error("Could not reach update server. Check your connection.")
        } catch (_: Exception) {
            UpdateCheckResult.Error("Update check failed.")
        }
    }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://api.github.com/repos/vyrdez/vusic/releases/latest"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Vusic/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .build()
                chain.proceed(req)
            }
            .build()
    }
}
