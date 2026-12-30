package com.feishin.mobile.data.update

import androidx.compose.runtime.Immutable
import java.io.File
import kotlinx.serialization.Serializable

@Serializable
data class GitHubReleaseDto(
    val tag_name: String,
    val name: String = "",
    val body: String = "",
    val html_url: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val published_at: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    val name: String,
    val size: Long = 0L,
    val browser_download_url: String,
    val content_type: String = "",
    val digest: String? = null,
)

@Immutable
@Serializable
data class AvailableUpdate(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val assetName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256Hex: String?,
    val matchedAbi: String,
)

sealed interface UpdateCheckResult {
    data class UpToDate(val checkedAtMs: Long, val etag: String?) : UpdateCheckResult
    data class UpdateAvailable(
        val update: AvailableUpdate,
        val checkedAtMs: Long,
        val etag: String?,
    ) : UpdateCheckResult
    data class NotModified(val checkedAtMs: Long) : UpdateCheckResult
    data class Error(val message: String, val rateLimited: Boolean = false) : UpdateCheckResult
}

@Immutable
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val checkedAtMs: Long) : UpdateUiState
    data class Available(
        val update: AvailableUpdate,
        val lastError: String? = null,
    ) : UpdateUiState
    data class Downloading(
        val update: AvailableUpdate,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateUiState
    data class Verifying(val update: AvailableUpdate) : UpdateUiState
    data class ReadyToInstall(
        val update: AvailableUpdate,
        val apkFile: File,
        val needsInstallPermission: Boolean = false,
    ) : UpdateUiState
    data class Error(
        val message: String,
        val canRetry: Boolean = true,
        val fallbackUrl: String? = null,
    ) : UpdateUiState
}
