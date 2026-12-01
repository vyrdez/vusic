package com.feishin.mobile.ui.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feishin.mobile.domain.repo.MusicDataRepository
import com.feishin.mobile.ui.theme.FeishinTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class LibraryPlaylistsEmptyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fakeRepo: MusicDataRepository = Proxy.newProxyInstance(
        MusicDataRepository::class.java.classLoader,
        arrayOf(MusicDataRepository::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "coverArtUrl" -> null
            else -> null
        }
    } as MusicDataRepository

    @Test
    fun listMode_emptyPlaylists_stacksBuiltInsWithoutOverlap_andShowsEmptyHint() {
        composeRule.setContent {
            FeishinTheme(dark = true) {
                PlaylistsContent(
                    shown = emptyList(),
                    favCount = 3,
                    favCovers = emptyList(),
                    cachedCount = 37,
                    cachedCovers = emptyList(),
                    query = "",
                    grid = false,
                    repo = fakeRepo,
                    onPlaylist = {},
                )
            }
        }

        val favNode = composeRule.onNodeWithText("Favorite songs").assertIsDisplayed()
        val cachedNode = composeRule.onNodeWithText("Cached").assertIsDisplayed()
        composeRule.onNodeWithText("No playlists yet").assertIsDisplayed()

        val favBounds = favNode.fetchSemanticsNode().boundsInRoot
        val cachedBounds = cachedNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected Favorite songs ($favBounds) above Cached ($cachedBounds)",
            favBounds.bottom <= cachedBounds.top,
        )
    }

    @Test
    fun gridMode_emptyPlaylists_placesBuiltInsSideBySide_andShowsEmptyHint() {
        composeRule.setContent {
            FeishinTheme(dark = true) {
                PlaylistsContent(
                    shown = emptyList(),
                    favCount = 0,
                    favCovers = emptyList(),
                    cachedCount = 37,
                    cachedCovers = emptyList(),
                    query = "",
                    grid = true,
                    repo = fakeRepo,
                    onPlaylist = {},
                )
            }
        }

        val favNode = composeRule.onNodeWithText("Favorite songs").assertIsDisplayed()
        val cachedNode = composeRule.onNodeWithText("Cached").assertIsDisplayed()
        composeRule.onNodeWithText("No playlists yet").assertIsDisplayed()

        val favBounds = favNode.fetchSemanticsNode().boundsInRoot
        val cachedBounds = cachedNode.fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected Favorite songs ($favBounds) left of Cached ($cachedBounds)",
            favBounds.right <= cachedBounds.left,
        )
    }

    @Test
    fun nonBlankQuery_emptyPlaylists_showsNoMatchHint() {
        composeRule.setContent {
            FeishinTheme(dark = true) {
                PlaylistsContent(
                    shown = emptyList(),
                    favCount = 0,
                    favCovers = emptyList(),
                    cachedCount = 0,
                    cachedCovers = emptyList(),
                    query = "lofi",
                    grid = false,
                    repo = fakeRepo,
                    onPlaylist = {},
                )
            }
        }

        composeRule.onNodeWithText("No playlists match \"lofi\"").assertIsDisplayed()
    }

    @Test
    fun longQuery_emptyPlaylists_truncatesCleanly() {
        val longQuery = "a".repeat(80)
        composeRule.setContent {
            FeishinTheme(dark = true) {
                PlaylistsContent(
                    shown = emptyList(),
                    favCount = 0,
                    favCovers = emptyList(),
                    cachedCount = 0,
                    cachedCovers = emptyList(),
                    query = longQuery,
                    grid = true,
                    repo = fakeRepo,
                    onPlaylist = {},
                )
            }
        }

        composeRule.onNodeWithText("No playlists match", substring = true).assertIsDisplayed()
    }
}
