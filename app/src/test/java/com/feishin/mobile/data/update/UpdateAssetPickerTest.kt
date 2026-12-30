package com.feishin.mobile.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateAssetPickerTest {

    private fun asset(
        name: String,
        url: String = "https://github.com/vyrdez/vusic/releases/download/v1.5.5/$name",
        size: Long = 1024L,
        digest: String? = null,
    ) = GitHubAssetDto(
        name = name,
        size = size,
        browser_download_url = url,
        content_type = "application/vnd.android.package-archive",
        digest = digest,
    )

    @Test
    fun pickApk_arm64DevicePicksArm64OverX86_64() {
        val x86 = asset("vusic-1.5.5-x86_64-release.apk")
        val arm64 = asset("vusic-1.5.5-arm64-v8a-release.apk")

        val picked = UpdateAssetPicker.pickApk(listOf(x86, arm64), arrayOf("arm64-v8a"))

        assertEquals(arm64 to "arm64-v8a", picked)
    }

    @Test
    fun pickApk_x86_64EmulatorPicksX86_64OverArm64() {
        val arm64 = asset("vusic-1.5.5-arm64-v8a-release.apk")
        val x86_64 = asset("vusic-1.5.5-x86_64-release.apk")

        val picked = UpdateAssetPicker.pickApk(listOf(arm64, x86_64), arrayOf("x86_64", "arm64-v8a"))

        assertEquals(x86_64 to "x86_64", picked)
    }

    @Test
    fun pickApk_x86DoesNotMatchX86_64() {
        val x86_64 = asset("vusic-1.5.5-x86_64-release.apk")
        assertNull(UpdateAssetPicker.pickApk(listOf(x86_64), arrayOf("x86")))

        val x86 = asset("vusic-1.5.5-x86-release.apk")
        val picked = UpdateAssetPicker.pickApk(listOf(x86_64, x86), arrayOf("x86"))
        assertEquals(x86 to "x86", picked)
    }

    @Test
    fun pickApk_armeabiV7aMatchesArmeabiV7aAndArmv7() {
        val armeabi = asset("vusic-1.5.5-armeabi-v7a-release.apk")
        assertEquals(armeabi to "armeabi-v7a", UpdateAssetPicker.pickApk(listOf(armeabi), arrayOf("armeabi-v7a")))

        val armv7 = asset("vusic-1.5.5-armv7-release.apk")
        assertEquals(armv7 to "armeabi-v7a", UpdateAssetPicker.pickApk(listOf(armv7), arrayOf("armeabi-v7a")))
    }

    @Test
    fun pickApk_fallsBackToUniversalWhenNoAbiMatches() {
        val x86 = asset("vusic-1.5.5-x86-release.apk")
        val universal = asset("vusic-1.5.5-universal-release.apk")

        val picked = UpdateAssetPicker.pickApk(listOf(x86, universal), arrayOf("arm64-v8a"))

        assertEquals(universal to "universal", picked)
    }

    @Test
    fun pickApk_fallsBackToSoleNonAbiNonDebugApk() {
        val release = asset("vusic-1.5.5-release.apk")
        assertEquals(release to "universal", UpdateAssetPicker.pickApk(listOf(release), arrayOf("arm64-v8a")))

        val second = asset("vusic-1.5.5-alt.apk")
        assertNull(UpdateAssetPicker.pickApk(listOf(release, second), arrayOf("arm64-v8a")))
    }

    @Test
    fun pickApk_returnsNullWhenOnlyIncompatibleAbiApksExist() {
        val x86 = asset("vusic-1.5.5-x86-release.apk")
        val x86_64 = asset("vusic-1.5.5-x86_64-release.apk")

        assertNull(UpdateAssetPicker.pickApk(listOf(x86, x86_64), arrayOf("arm64-v8a", "armeabi-v7a")))
    }

    @Test
    fun pickApk_rejectsDebugNonApkHttpAndUntrustedHosts() {
        val rejected = listOf(
            asset("debug.apk"),
            asset("app-debug.apk"),
            asset("vusic-1.5.5-arm64-v8a-debug.apk"),
            asset("vusic-1.5.5-arm64-v8a.apk.sha256"),
            asset("vusic-1.5.5-source.zip"),
            asset(
                name = "vusic-1.5.5-arm64-v8a-release.apk",
                url = "http://github.com/vyrdez/vusic/releases/download/v1.5.5/vusic.apk",
            ),
            asset(
                name = "vusic-1.5.5-universal.apk",
                url = "https://evil.example/app.apk",
            ),
            asset(
                name = "vusic-1.5.5-universal.apk",
                url = "https://user:pass@github.com/vyrdez/vusic/releases/download/v1.5.5/vusic.apk",
            ),
        )

        assertNull(UpdateAssetPicker.pickApk(rejected, arrayOf("arm64-v8a")))
    }

    @Test
    fun isAllowedDownloadUrl_allowsOfficialGitHubHttpsHosts() {
        assertTrue(UpdateAssetPicker.isAllowedDownloadUrl("https://github.com/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
        assertTrue(UpdateAssetPicker.isAllowedDownloadUrl("https://objects.githubusercontent.com/some/path/app.apk"))
        assertTrue(UpdateAssetPicker.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/some/path/app.apk"))
        assertFalse(UpdateAssetPicker.isAllowedDownloadUrl("http://github.com/vyrdez/vusic/releases/download/v1.5.5/app.apk"))
        assertFalse(UpdateAssetPicker.isAllowedDownloadUrl("https://evil.example/app.apk"))
    }

    @Test
    fun parseSha256Digest_acceptsValidLowerAndUpperHex() {
        val lower = "a".repeat(64)
        val upper = "ABCDEF0123456789".repeat(4)

        assertEquals(lower, UpdateAssetPicker.parseSha256Digest("sha256:$lower"))
        assertEquals(upper.lowercase(), UpdateAssetPicker.parseSha256Digest("SHA256:$upper"))
        assertEquals(lower, UpdateAssetPicker.parseSha256Digest("  sha256:$lower  "))
        assertNotNull(UpdateAssetPicker.parseSha256Digest("sha256:${"0".repeat(64)}"))
    }

    @Test
    fun parseSha256Digest_rejectsInvalidValues() {
        assertNull(UpdateAssetPicker.parseSha256Digest(null))
        assertNull(UpdateAssetPicker.parseSha256Digest(""))
        assertNull(UpdateAssetPicker.parseSha256Digest("   "))
        assertNull(UpdateAssetPicker.parseSha256Digest("sha256:${"a".repeat(63)}"))
        assertNull(UpdateAssetPicker.parseSha256Digest("sha256:${"a".repeat(65)}"))
        assertNull(UpdateAssetPicker.parseSha256Digest("sha512:${"a".repeat(64)}"))
        assertNull(UpdateAssetPicker.parseSha256Digest("a".repeat(64)))
        assertNull(UpdateAssetPicker.parseSha256Digest("sha256:${"g".repeat(64)}"))
    }
}
