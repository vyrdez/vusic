package com.feishin.mobile.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feishin.mobile.ui.components.LocalMiniClearance
import com.feishin.mobile.ui.settings.SettingsActionButton
import com.feishin.mobile.ui.theme.FeishinTheme
import com.feishin.mobile.ui.theme.VusicColors
import com.feishin.mobile.ui.theme.VusicSpacing
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDownloadsTabTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun downloadsTab_whenRefreshingTrue_showsNoIndicatorAndPullDoesNotRefresh() {
        var refreshCalls = 0
        composeRule.setContent {
            FeishinTheme(dark = true) {
                LibraryPullToRefreshContent(
                    tab = LibraryTab.DOWNLOADS,
                    isRefreshing = true,
                    refreshFailed = true,
                    onRefresh = { refreshCalls++ },
                ) {
                    DownloadsHeaderList(modifier = Modifier.testTag("downloads_list"))
                }
            }
        }

        composeRule.onNodeWithTag(LIBRARY_PTR_INDICATOR_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Couldn't refresh").assertDoesNotExist()
        composeRule.onNodeWithText("1175 songs").assertIsDisplayed()
        composeRule.onNodeWithText("14.50 GB").assertIsDisplayed()
        composeRule.onNodeWithText("Manage").assertIsDisplayed()

        composeRule.onNodeWithTag("downloads_list").performTouchInput {
            swipeDown(startY = height * 0.1f, endY = height * 0.9f, durationMillis = 300)
        }
        composeRule.waitForIdle()

        assertEquals(0, refreshCalls)
        composeRule.onNodeWithTag(LIBRARY_PTR_INDICATOR_TAG).assertDoesNotExist()
    }

    @Test
    fun switchFromRefreshingRemoteTab_toDownloads_removesIndicatorAndRendersHeader() {
        var tab by mutableStateOf(LibraryTab.ALBUMS)
        var refreshCalls = 0

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.setContent {
                FeishinTheme(dark = true) {
                    LibraryPullToRefreshContent(
                        tab = tab,
                        isRefreshing = true,
                        refreshFailed = false,
                        onRefresh = { refreshCalls++ },
                    ) {
                        when (tab) {
                            LibraryTab.DOWNLOADS -> DownloadsHeaderList(
                                modifier = Modifier.testTag("downloads_list"),
                            )
                            else -> LazyColumn(Modifier.fillMaxSize()) {
                                item { Text("Albums content") }
                            }
                        }
                    }
                }
            }

            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.onNodeWithTag(LIBRARY_PTR_INDICATOR_TAG).assertExists()
            composeRule.onNodeWithText("Albums content").assertIsDisplayed()

            composeRule.runOnIdle { tab = LibraryTab.DOWNLOADS }
            composeRule.mainClock.advanceTimeBy(300L)

            composeRule.onNodeWithTag(LIBRARY_PTR_INDICATOR_TAG).assertDoesNotExist()
            composeRule.onNodeWithText("1175 songs").assertIsDisplayed()
            composeRule.onNodeWithText("14.50 GB").assertIsDisplayed()
            composeRule.onNodeWithText("Manage").assertIsDisplayed()

            composeRule.onNodeWithTag("downloads_list").performTouchInput {
                swipeDown(startY = height * 0.1f, endY = height * 0.9f, durationMillis = 300)
            }
            composeRule.mainClock.advanceTimeBy(300L)
            assertEquals(0, refreshCalls)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun remoteTab_pullDownTriggersRefresh() {
        var refreshCalls = 0
        composeRule.setContent {
            FeishinTheme(dark = true) {
                LibraryPullToRefreshContent(
                    tab = LibraryTab.ALBUMS,
                    isRefreshing = false,
                    refreshFailed = false,
                    onRefresh = { refreshCalls++ },
                ) {
                    LazyColumn(Modifier.fillMaxSize().testTag("albums_list")) {
                        item { Text("Albums content") }
                    }
                }
            }
        }

        composeRule.onNodeWithTag(LIBRARY_PTR_INDICATOR_TAG).assertExists()
        composeRule.onNodeWithTag("albums_list").performTouchInput {
            swipeDown(startY = height * 0.1f, endY = height * 0.9f, durationMillis = 300)
        }
        composeRule.waitForIdle()

        assertEquals(1, refreshCalls)
    }
}

@androidx.compose.runtime.Composable
private fun DownloadsHeaderList(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = VusicSpacing.ContentBottom + LocalMiniClearance.current),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("1175 songs", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "14.50 GB",
                        style = MaterialTheme.typography.bodySmall,
                        color = VusicColors.SecondaryText,
                    )
                }
                SettingsActionButton(label = "Manage", onClick = {})
            }
        }
    }
}
