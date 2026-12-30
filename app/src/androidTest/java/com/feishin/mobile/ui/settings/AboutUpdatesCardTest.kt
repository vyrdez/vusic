package com.feishin.mobile.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feishin.mobile.data.update.AvailableUpdate
import com.feishin.mobile.data.update.UpdateUiState
import com.feishin.mobile.ui.theme.FeishinTheme
import com.feishin.mobile.ui.theme.Motion
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutUpdatesCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun resetMotionScale() {
        Motion.durationScale = 1f
    }

    private fun sampleUpdate(
        versionName: String = "1.6.0",
        notes: String = "- Faster library refresh\n- Fixed gapless transitions",
        htmlUrl: String = "https://github.com/example/vusic/releases/tag/v1.6.0",
    ) = AvailableUpdate(
        versionName = versionName,
        tagName = "v$versionName",
        title = "Vusic $versionName",
        releaseNotes = notes,
        htmlUrl = htmlUrl,
        publishedAt = "2026-12-30T00:00:00Z",
        assetName = "vusic-$versionName-arm64-v8a.apk",
        downloadUrl = "https://github.com/example/vusic/releases/download/v$versionName/vusic.apk",
        sizeBytes = 30L * 1024L * 1024L,
        sha256Hex = "abc123",
        matchedAbi = "arm64-v8a",
    )

    private fun setCard(
        state: UpdateUiState,
        autoCheckUpdates: Boolean = true,
        autoDownloadUpdatesWifi: Boolean = false,
        lastUpdateCheckMs: Long = 0L,
        nowMs: Long = 10_000_000L,
        onCheckNow: () -> Unit = {},
        onDownload: (AvailableUpdate) -> Unit = {},
        onCancelDownload: () -> Unit = {},
        onInstall: (File) -> Unit = {},
        onOpenInstallPermission: () -> Unit = {},
        onSetAutoCheckUpdates: (Boolean) -> Unit = {},
        onSetAutoDownloadWifi: (Boolean) -> Unit = {},
        onOpenUrl: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            FeishinTheme(dark = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    UpdateCard(
                        state = state,
                        autoCheckUpdates = autoCheckUpdates,
                        autoDownloadUpdatesWifi = autoDownloadUpdatesWifi,
                        lastUpdateCheckMs = lastUpdateCheckMs,
                        onCheckNow = onCheckNow,
                        onDownload = onDownload,
                        onCancelDownload = onCancelDownload,
                        onInstall = onInstall,
                        onOpenInstallPermission = onOpenInstallPermission,
                        onSetAutoCheckUpdates = onSetAutoCheckUpdates,
                        onSetAutoDownloadWifi = onSetAutoDownloadWifi,
                        nowMs = nowMs,
                        onOpenUrl = onOpenUrl,
                    )
                }
            }
        }
    }

    @Test
    fun upToDate_showsRelativeTimeAndTriggersCheck() {
        var checks = 0
        val now = 2 * 60 * 60 * 1000L + 5_000L
        setCard(
            state = UpdateUiState.UpToDate(checkedAtMs = 5_000L),
            nowMs = now,
            onCheckNow = { checks++ },
        )

        composeRule.onNodeWithText("UPDATES").assertIsDisplayed()
        composeRule.onNodeWithText("Up to date").assertIsDisplayed()
        composeRule.onNodeWithText("Last checked 2h ago").assertIsDisplayed()
        composeRule.onNodeWithText("Check").performClick()

        assertEquals(1, checks)
    }

    @Test
    fun checking_showsCheckingCopyAndDisabledSpinningIcon() {
        composeRule.mainClock.autoAdvance = false
        try {
            setCard(state = UpdateUiState.Checking)
            composeRule.mainClock.advanceTimeByFrame()

            composeRule.onNodeWithText("Checking for updates…").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Checking for updates")
                .assertIsDisplayed()
                .assertIsNotEnabled()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun available_expandsAndCollapsesWhatsNewAndDownloads() {
        val update = sampleUpdate()
        var downloaded: AvailableUpdate? = null
        var openedUrl: String? = null
        setCard(
            state = UpdateUiState.Available(update),
            onDownload = { downloaded = it },
            onOpenUrl = { openedUrl = it },
        )

        composeRule.onNodeWithText("Update available · 1.6.0").assertIsDisplayed()
        composeRule.onNodeWithText("30.0 MB · arm64-v8a").assertIsDisplayed()

        composeRule.onNodeWithText("What's new").performClick()
        composeRule.onNodeWithText(update.releaseNotes).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("View on GitHub").performScrollTo().performClick()
        assertEquals(update.htmlUrl, openedUrl)

        composeRule.onNodeWithText("What's new").performScrollTo().performClick()
        composeRule.onNodeWithText(update.releaseNotes).assertDoesNotExist()

        composeRule.onNodeWithText("Update").performScrollTo().performClick()
        assertEquals(update, downloaded)
    }

    @Test
    fun downloading_showsProgressAndCancels() {
        var cancelled = 0
        setCard(
            state = UpdateUiState.Downloading(
                update = sampleUpdate(),
                progress = 0.4f,
                downloadedBytes = 12L * 1024L * 1024L,
                totalBytes = 30L * 1024L * 1024L,
            ),
            onCancelDownload = { cancelled++ },
        )

        composeRule.onNodeWithText("Downloading 1.6.0…").assertIsDisplayed()
        composeRule.onNodeWithText("40% · 12.0 MB / 30.0 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, cancelled)
    }

    @Test
    fun readyToInstall_withAndWithoutPermission() {
        val update = sampleUpdate()
        val fakeApk = File("/tmp/vusic-1.6.0.apk")
        var installed: File? = null
        var permOpened = 0
        var needsPermission by mutableStateOf(true)

        composeRule.setContent {
            FeishinTheme(dark = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    UpdateCard(
                        state = UpdateUiState.ReadyToInstall(
                            update = update,
                            apkFile = fakeApk,
                            needsInstallPermission = needsPermission,
                        ),
                        autoCheckUpdates = true,
                        autoDownloadUpdatesWifi = false,
                        lastUpdateCheckMs = 0L,
                        onCheckNow = {},
                        onDownload = {},
                        onCancelDownload = {},
                        onInstall = { installed = it },
                        onOpenInstallPermission = { permOpened++ },
                        onSetAutoCheckUpdates = {},
                        onSetAutoDownloadWifi = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Ready to install · 1.6.0").assertIsDisplayed()
        composeRule.onNodeWithText("Allow Vusic to install updates").assertIsDisplayed()
        composeRule.onNodeWithText("Allow").performClick()
        assertEquals(1, permOpened)

        composeRule.runOnIdle { needsPermission = false }
        composeRule.onNodeWithText("Install").performClick()
        assertEquals(fakeApk, installed)
    }

    @Test
    fun error_showsFallbackLinkAndRetries() {
        var retried = 0
        var openedUrl: String? = null
        val fallback = "https://github.com/example/vusic/releases/latest"
        setCard(
            state = UpdateUiState.Error(
                message = "Network unavailable",
                canRetry = true,
                fallbackUrl = fallback,
            ),
            onCheckNow = { retried++ },
            onOpenUrl = { openedUrl = it },
        )

        composeRule.onNodeWithText("Update check failed").assertIsDisplayed()
        composeRule.onNodeWithText("Network unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("View on GitHub").performClick()
        assertEquals(fallback, openedUrl)

        composeRule.onNodeWithText("Retry").performClick()
        assertEquals(1, retried)
    }

    @Test
    fun toggles_autoDownloadDisabledWhenAutoCheckOff() {
        var autoCheck by mutableStateOf(true)
        var autoDownload by mutableStateOf(true)
        val downloadCallbacks = mutableListOf<Boolean>()

        composeRule.setContent {
            FeishinTheme(dark = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    UpdateCard(
                        state = UpdateUiState.Idle,
                        autoCheckUpdates = autoCheck,
                        autoDownloadUpdatesWifi = autoDownload,
                        lastUpdateCheckMs = 0L,
                        onCheckNow = {},
                        onDownload = {},
                        onCancelDownload = {},
                        onInstall = {},
                        onOpenInstallPermission = {},
                        onSetAutoCheckUpdates = { autoCheck = it },
                        onSetAutoDownloadWifi = {
                            autoDownload = it
                            downloadCallbacks.add(it)
                        },
                    )
                }
            }
        }

        val switches = composeRule.onAllNodes(isToggleable())
        switches[0].assertIsOn().assertIsEnabled()
        switches[1].assertIsOn().assertIsEnabled()

        // Turn Auto-check OFF
        switches[0].performClick()
        composeRule.waitForIdle()

        switches[0].assertIsOff().assertIsEnabled()
        switches[1].assertIsNotEnabled()

        // Tapping disabled switch must not invoke callback
        switches[1].performClick()
        assertEquals(emptyList<Boolean>(), downloadCallbacks)
    }

    @Test
    fun reduceMotion_rendersAndExpandsCleanlyWithZeroDurationScale() {
        Motion.durationScale = 0f
        val update = sampleUpdate()
        var toggled: Boolean? = null

        setCard(
            state = UpdateUiState.Available(update),
            autoCheckUpdates = true,
            onSetAutoCheckUpdates = { toggled = it },
        )

        composeRule.onNodeWithText("Update available · 1.6.0").assertIsDisplayed()
        composeRule.onNodeWithText("What's new").performClick()
        composeRule.onNodeWithText(update.releaseNotes).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodes(isToggleable())[0].performScrollTo().performClick()
        assertEquals(false, toggled)
    }
}
