package com.feishin.mobile.data.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdateIntegrityTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun sha256Hex_matchesKnownVectors() {
        val hello = tmp.newFile("hello.bin").apply { writeText("hello world", Charsets.UTF_8) }
        assertEquals(
            "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9",
            ApkIntegrityVerifier.sha256Hex(hello),
        )

        val empty = tmp.newFile("empty.bin")
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            ApkIntegrityVerifier.sha256Hex(empty),
        )
    }

    @Test
    fun constantTimeEquals_checksEqualityAndLength() {
        assertTrue(ApkIntegrityVerifier.constantTimeEquals("abc123", "abc123"))
        assertTrue(ApkIntegrityVerifier.constantTimeEquals("", ""))
        assertFalse(ApkIntegrityVerifier.constantTimeEquals("abc123", "abc124"))
        assertFalse(ApkIntegrityVerifier.constantTimeEquals("abc", "abcd"))
    }

    @Test
    fun verifySizeAndHash_validFileReturnsOk() {
        val content = "hello world".toByteArray(Charsets.UTF_8)
        val file = tmp.newFile("valid.apk").apply { writeBytes(content) }
        val expectedHash = "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9"

        assertEquals(
            ApkIntegrityVerifier.VerifyResult.Ok,
            ApkIntegrityVerifier.verifySizeAndHash(file, content.size.toLong(), expectedHash),
        )
        assertEquals(
            ApkIntegrityVerifier.VerifyResult.Ok,
            ApkIntegrityVerifier.verifySizeAndHash(file, content.size.toLong(), expectedHash.uppercase()),
        )
        assertEquals(
            ApkIntegrityVerifier.VerifyResult.Ok,
            ApkIntegrityVerifier.verifySizeAndHash(file, content.size.toLong(), null),
        )
        assertEquals(
            ApkIntegrityVerifier.VerifyResult.Ok,
            ApkIntegrityVerifier.verifySizeAndHash(file, 0L, expectedHash),
        )
    }

    @Test
    fun verifySizeAndHash_missingOrEmptyFileReturnsFailed() {
        val missing = File(tmp.root, "does-not-exist.apk")
        assertTrue(
            ApkIntegrityVerifier.verifySizeAndHash(missing, 10L, null) is ApkIntegrityVerifier.VerifyResult.Failed,
        )

        val dir = tmp.newFolder("subdir")
        assertTrue(
            ApkIntegrityVerifier.verifySizeAndHash(dir, 0L, null) is ApkIntegrityVerifier.VerifyResult.Failed,
        )

        val empty = tmp.newFile("empty.apk")
        assertTrue(
            ApkIntegrityVerifier.verifySizeAndHash(empty, 0L, null) is ApkIntegrityVerifier.VerifyResult.Failed,
        )
    }

    @Test
    fun verifySizeAndHash_sizeMismatchReturnsFailed() {
        val file = tmp.newFile("size.apk").apply { writeBytes("12345".toByteArray()) }
        val result = ApkIntegrityVerifier.verifySizeAndHash(file, 10L, null)
        assertTrue(result is ApkIntegrityVerifier.VerifyResult.Failed)
    }

    @Test
    fun verifySizeAndHash_sha256MismatchReturnsFailed() {
        val file = tmp.newFile("hash.apk").apply { writeText("hello world", Charsets.UTF_8) }
        val wrongHash = "0".repeat(64)
        val result = ApkIntegrityVerifier.verifySizeAndHash(file, file.length(), wrongHash)
        assertTrue(result is ApkIntegrityVerifier.VerifyResult.Failed)
    }

    @Test
    fun isAllowedRedirectUrl_allowsOfficialHttpsGitHubHosts() {
        assertTrue(ApkIntegrityVerifier.isAllowedRedirectUrl("https://github.com/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
        assertTrue(ApkIntegrityVerifier.isAllowedRedirectUrl("https://objects.githubusercontent.com/github-production-release-asset/1"))
        assertTrue(ApkIntegrityVerifier.isAllowedRedirectUrl("https://release-assets.githubusercontent.com/github-production-release-asset/1"))
        assertTrue(ApkIntegrityVerifier.isAllowedRedirectUrl("https://GITHUB.COM/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
    }

    @Test
    fun isAllowedRedirectUrl_rejectsHttpUserinfoAndEvilHosts() {
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl("http://github.com/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl("https://user:pass@github.com/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl("https://evil.example/app.apk"))
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl("https://github.com.evil.example/app.apk"))
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl("not-a-url"))
        assertFalse(ApkIntegrityVerifier.isAllowedRedirectUrl(""))
    }
}
