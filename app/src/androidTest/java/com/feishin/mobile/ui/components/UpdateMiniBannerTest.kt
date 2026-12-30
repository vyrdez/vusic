package com.feishin.mobile.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feishin.mobile.data.update.AvailableUpdate
import com.feishin.mobile.data.update.UpdateUiState
import com.feishin.mobile.ui.theme.FeishinTheme
import com.feishin.mobile.ui.theme.Motion
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateMiniBannerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val originalDurationScale = Motion.durationScale

    private val sampleUpdate = AvailableUpdate(
        versionName = "1.6.0",
        tagName = "v1.6.0",
        title = "Summer Update",
        releaseNotes = "- Added in-app updates\n- Fixed queue sync",
        htmlUrl = "https://github.com/example/vusic/releases/tag/v1.6.0",
        publishedAt = "2026-12-01T00:00:00Z",
        assetName = "vusic-arm64-v8a-1.6.0.apk",
        downloadUrl = "https://github.com/example/vusic/releases/download/v1.6.0/vusic.apk",
        sizeBytes = 14L * 1024L * 1024L,
        sha256Hex = null,
        matchedAbi = "arm64-v8a",
    )

    @After
    fun restoreMotionScale() {
        Motion.durationScale = originalDurationScale
    }

    @Test
    fun hidden_forNonActionableStates() {
        var state by mutableStateOf<UpdateUiState>(UpdateUiState.Idle)
        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = state,
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    onOpenDetails = {},
                    onDownload = {},
                    onCancelDownload = {},
                    onInstall = {},
                    onDismiss = {},
                )
            }
        }

        listOf(
            UpdateUiState.Idle,
            UpdateUiState.Checking,
            UpdateUiState.UpToDate(checkedAtMs = 123L),
            UpdateUiState.Error(message = "Network error"),
        ).forEach { nonActionable ->
            composeRule.runOnIdle { state = nonActionable }
            composeRule.waitForIdle()
            assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)
        }
    }

    @Test
    fun hidden_whenDismissedOrSuppressedByHostFlags() {
        var dismissedVersion by mutableStateOf("1.6.0")
        var hidden by mutableStateOf(false)
        var snackbarVisible by mutableStateOf(false)
        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = UpdateUiState.Available(sampleUpdate),
                    dismissedUpdateVersion = dismissedVersion,
                    hidden = hidden,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    snackbarVisible = snackbarVisible,
                    onOpenDetails = {},
                    onDownload = {},
                    onCancelDownload = {},
                    onInstall = {},
                    onDismiss = {},
                )
            }
        }

        // Dismissed version hides banner.
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)

        // Undismissed, hidden flag (e.g. onAboutRoute or nowPlayingOpen) hides banner.
        composeRule.runOnIdle {
            dismissedVersion = ""
            hidden = true
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)

        // Snackbar visible yields banner cleanly.
        composeRule.runOnIdle {
            hidden = false
            snackbarVisible = true
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)
    }

    @Test
    fun available_showsCopyAndTriggersDownloadOpenDetailsAndDismiss() {
        var downloaded: AvailableUpdate? = null
        var openedDetails = false
        var dismissed: String? = null

        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = UpdateUiState.Available(sampleUpdate),
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = true,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 120,
                    imeBottomPx = 0,
                    onOpenDetails = { openedDetails = true },
                    onDownload = { downloaded = it },
                    onCancelDownload = {},
                    onInstall = {},
                    onDismiss = { dismissed = it },
                )
            }
        }

        composeRule.onNodeWithTag("update_mini_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Vusic 1.6.0 available").assertIsDisplayed()
        composeRule.onNodeWithText("14.0 MB · Tap to update").assertIsDisplayed()
        composeRule.onNodeWithText("Update").assertIsDisplayed()

        composeRule.onNodeWithTag("update_mini_banner_body").performClick()
        assertTrue(openedDetails)

        composeRule.onNodeWithTag("update_mini_banner_cta").performClick()
        assertEquals(sampleUpdate, downloaded)

        composeRule.onNodeWithContentDescription("Dismiss update banner").performClick()
        assertEquals("1.6.0", dismissed)
    }

    @Test
    fun downloadingAndVerifying_renderExpectedStateAndCancelCallback() {
        var cancelled = false
        var state by mutableStateOf<UpdateUiState>(
            UpdateUiState.Downloading(
                update = sampleUpdate,
                progress = 0.42f,
                downloadedBytes = 6L * 1024L * 1024L,
                totalBytes = 14L * 1024L * 1024L,
            ),
        )

        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = state,
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    onOpenDetails = {},
                    onDownload = {},
                    onCancelDownload = { cancelled = true },
                    onInstall = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Downloading… 42%").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        assertTrue(cancelled)

        composeRule.runOnIdle { state = UpdateUiState.Verifying(sampleUpdate) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Verifying package…").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner_cta").fetchSemanticsNodes().size)
    }

    @Test
    fun readyToInstall_triggersInstallCallback() {
        val apk = File("/tmp/vusic-1.6.0.apk")
        var installedFile: File? = null

        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = UpdateUiState.ReadyToInstall(sampleUpdate, apkFile = apk),
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    onOpenDetails = {},
                    onDownload = {},
                    onCancelDownload = {},
                    onInstall = { installedFile = it },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Ready to install").assertIsDisplayed()
        composeRule.onNodeWithText("Install").assertIsDisplayed().performClick()
        assertEquals(apk, installedFile)
    }

    @Test
    fun tapCardBody_opensDetailsSheetWithReleaseNotesAndPermissionCta() {
        val apk = File("/tmp/vusic-1.6.0.apk")
        var showSheet by mutableStateOf(false)
        var permissionRequested = false
        var dismissedVersion: String? = null
        val state = UpdateUiState.ReadyToInstall(
            update = sampleUpdate,
            apkFile = apk,
            needsInstallPermission = true,
        )

        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = state,
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    onOpenDetails = { showSheet = true },
                    onDownload = {},
                    onCancelDownload = {},
                    onInstall = {},
                    onDismiss = {},
                )
                if (showSheet) {
                    UpdateDetailsSheet(
                        state = state,
                        onDismissRequest = { showSheet = false },
                        onDownload = {},
                        onCancelDownload = {},
                        onInstall = {},
                        onOpenInstallPermission = { permissionRequested = true },
                        onNotNow = { version ->
                            dismissedVersion = version
                            showSheet = false
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("update_mini_banner_body").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("update_details_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Vusic 1.6.0").assertIsDisplayed()
        composeRule.onNodeWithText("Summer Update").assertIsDisplayed()
        composeRule.onNodeWithText("arm64-v8a · 14.0 MB").assertIsDisplayed()
        composeRule.onNodeWithText(sampleUpdate.releaseNotes).assertIsDisplayed()
        composeRule.onNodeWithText("View on GitHub").assertIsDisplayed()

        composeRule.onNodeWithTag("update_details_permission_button").performClick()
        assertTrue(permissionRequested)

        composeRule.onNodeWithTag("update_details_not_now").performClick()
        assertEquals("1.6.0", dismissedVersion)
    }

    @Test
    fun durationScaleZero_snapsVisibilityImmediately() {
        Motion.durationScale = 0f
        composeRule.mainClock.autoAdvance = false
        var visible by mutableStateOf(false)

        composeRule.setContent {
            FeishinTheme(dark = true) {
                UpdateMiniBanner(
                    state = if (visible) UpdateUiState.Available(sampleUpdate) else UpdateUiState.Idle,
                    dismissedUpdateVersion = "",
                    hidden = false,
                    miniPlayerVisible = false,
                    miniPlayerDragY = 0f,
                    navBarHeightPx = 0,
                    imeBottomPx = 0,
                    onOpenDetails = {},
                    onDownload = {},
                    onCancelDownload = {},
                    onInstall = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)

        composeRule.runOnIdle { visible = true }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("update_mini_banner").assertIsDisplayed()

        composeRule.runOnIdle { visible = false }
        composeRule.mainClock.advanceTimeBy(16L)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0, composeRule.onAllNodesWithTag("update_mini_banner").fetchSemanticsNodes().size)
    }
}
