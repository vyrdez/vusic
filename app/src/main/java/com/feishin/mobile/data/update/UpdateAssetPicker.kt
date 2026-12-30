package com.feishin.mobile.data.update

import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object UpdateAssetPicker {
    val ALLOWED_DOWNLOAD_HOSTS: Set<String> = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    private const val SHA256_PREFIX = "sha256:"
    private const val SHA256_HEX_LENGTH = 64
    private val ABI_MARKERS = listOf("arm64", "armeabi", "armv7", "x86_64", "x86")

    fun isAllowedDownloadUrl(url: String): Boolean {
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        return parsed.isHttps &&
            parsed.username.isEmpty() &&
            parsed.password.isEmpty() &&
            parsed.host.lowercase(Locale.ROOT) in ALLOWED_DOWNLOAD_HOSTS
    }

    fun parseSha256Digest(digest: String?): String? {
        val trimmed = digest?.trim() ?: return null
        if (!trimmed.startsWith(SHA256_PREFIX, ignoreCase = true)) return null
        val hex = trimmed.substring(SHA256_PREFIX.length)
        if (hex.length != SHA256_HEX_LENGTH) return null
        if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return hex.lowercase(Locale.ROOT)
    }

    fun pickApk(
        assets: List<GitHubAssetDto>,
        supportedAbis: Array<String>,
    ): Pair<GitHubAssetDto, String>? {
        val candidates = assets.filter { asset ->
            val lower = asset.name.lowercase(Locale.ROOT)
            lower.endsWith(".apk") &&
                !lower.contains("debug") &&
                isAllowedDownloadUrl(asset.browser_download_url)
        }
        if (candidates.isEmpty()) return null

        for (abi in supportedAbis) {
            val abiLower = abi.lowercase(Locale.ROOT)
            val matched = candidates.firstOrNull { asset ->
                matchesAbi(asset.name.lowercase(Locale.ROOT), abiLower)
            }
            if (matched != null) return matched to abi
        }

        val universal = candidates.firstOrNull { asset ->
            asset.name.lowercase(Locale.ROOT).contains("universal")
        }
        if (universal != null) return universal to "universal"

        val nonAbi = candidates.filter { asset ->
            val lower = asset.name.lowercase(Locale.ROOT)
            ABI_MARKERS.none { marker -> lower.contains(marker) }
        }
        return if (nonAbi.size == 1) nonAbi.single() to "universal" else null
    }

    private fun matchesAbi(assetNameLower: String, abiLower: String): Boolean = when (abiLower) {
        "arm64-v8a" -> assetNameLower.contains("arm64-v8a") || assetNameLower.contains("arm64")
        "armeabi-v7a" -> assetNameLower.contains("armeabi-v7a") || assetNameLower.contains("armv7")
        "x86_64" -> assetNameLower.contains("x86_64")
        "x86" -> assetNameLower.contains("x86") && !assetNameLower.contains("x86_64")
        else -> assetNameLower.contains(abiLower)
    }
}
