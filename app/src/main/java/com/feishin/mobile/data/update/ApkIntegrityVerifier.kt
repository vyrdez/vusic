package com.feishin.mobile.data.update

import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest

/** Pure JVM integrity verification helpers for downloaded APK files. */
object ApkIntegrityVerifier {

    private const val BUFFER_BYTES = 8 * 1024

    sealed interface VerifyResult {
        data object Ok : VerifyResult
        data class Failed(val reason: String) : VerifyResult
    }

    /** Computes lowercase hexadecimal SHA-256 digest of [file] using a streaming buffer. */
    @Throws(IOException::class)
    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_BYTES)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexLower()
    }

    /** Constant-time string equality check backed by [MessageDigest.isEqual]. */
    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    /** Verifies file presence, optional exact byte length, and optional SHA-256 checksum. */
    fun verifySizeAndHash(
        file: File,
        expectedSizeBytes: Long,
        expectedSha256Hex: String?,
    ): VerifyResult {
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            return VerifyResult.Failed("Downloaded APK is missing or empty")
        }
        val actualSize = file.length()
        if (expectedSizeBytes > 0L && actualSize != expectedSizeBytes) {
            return VerifyResult.Failed(
                "Downloaded file size mismatch (expected $expectedSizeBytes bytes, got $actualSize)",
            )
        }
        val expectedHash = expectedSha256Hex?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (expectedHash != null) {
            val actualHash = try {
                sha256Hex(file)
            } catch (e: IOException) {
                return VerifyResult.Failed("Failed to read downloaded APK for verification")
            }
            if (!constantTimeEquals(actualHash, expectedHash)) {
                return VerifyResult.Failed("Downloaded APK checksum mismatch")
            }
        }
        return VerifyResult.Ok
    }

    /** Validates redirect targets against the allowlisted HTTPS GitHub download hosts. */
    fun isAllowedRedirectUrl(url: String): Boolean =
        UpdateAssetPicker.isAllowedDownloadUrl(url)

    private fun ByteArray.toHexLower(): String {
        val hexChars = "0123456789abcdef"
        val out = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            out[i * 2] = hexChars[v ushr 4]
            out[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(out)
    }
}
