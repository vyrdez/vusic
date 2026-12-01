package com.feishin.mobile.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feishin.mobile.ui.theme.FeishinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricsSourcesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val defaultNineOrder = listOf(
        "LOCAL_DATA",
        "BETTER_LYRICS",
        "UNISON",
        "BINILYRICS",
        "LYPRIO",
        "LRC_RED",
        "MUSIXMATCH",
        "LRCLIB",
        "KUGOU",
    )

    private val expectedTitlesById = listOf(
        "LOCAL_DATA" to "Local data",
        "BETTER_LYRICS" to "BetterLyrics",
        "UNISON" to "Unison",
        "BINILYRICS" to "BiniLyrics",
        "LYPRIO" to "Lyprio",
        "LRC_RED" to "lrc.red",
        "MUSIXMATCH" to "Musixmatch",
        "LRCLIB" to "LRCLIB",
        "KUGOU" to "KuGou",
    )

    @Test
    fun rendersAllNineUniqueProviders_zeroPaxsenix_zeroDuplicates() {
        composeRule.setContent {
            FeishinTheme(dark = true) {
                LyricsSourcesScreen(
                    order = defaultNineOrder,
                    enabled = defaultNineOrder.toSet(),
                    onReorder = {},
                    onToggle = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(
            "Tried in this order. Drag to reorder or switch one off to skip.",
        ).assertIsDisplayed()

        expectedTitlesById.forEach { (id, title) ->
            assertEquals(title, lyricsProviderDisplayName(id))
            composeRule.onNodeWithTag("lyrics_sources_list")
                .performScrollToNode(hasTestTag("lyrics_source_row_$id"))
            composeRule.waitForIdle()
            composeRule.onNodeWithText(title).assertIsDisplayed()
            composeRule.onAllNodesWithText(title).assertCountEquals(1)
            composeRule.onNodeWithTag("lyrics_source_switch_$id").assertIsOn()
        }

        composeRule.onAllNodesWithText("Paxsenix", substring = true, ignoreCase = true)
            .assertCountEquals(0)
    }

    @Test
    fun talkBackCustomActions_moveUpAndMoveDown_triggerOnReorder() {
        var currentOrder by mutableStateOf(defaultNineOrder)
        val reorderedCalls = mutableListOf<List<String>>()

        composeRule.setContent {
            FeishinTheme(dark = true) {
                LyricsSourcesScreen(
                    order = currentOrder,
                    enabled = defaultNineOrder.toSet(),
                    onReorder = { updated ->
                        reorderedCalls.add(updated)
                        currentOrder = updated
                    },
                    onToggle = { _, _ -> },
                )
            }
        }

        // First item should expose only "Move down".
        val firstActions = composeRule.onNodeWithTag("lyrics_source_row_LOCAL_DATA")
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
        assertEquals(listOf("Move down"), firstActions.map { it.label })

        // Middle item exposes both "Move up" and "Move down".
        val betterActions = composeRule.onNodeWithTag("lyrics_source_row_BETTER_LYRICS")
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
        assertEquals(listOf("Move up", "Move down"), betterActions.map { it.label })

        composeRule.runOnUiThread {
            assertTrue(betterActions.first { it.label == "Move up" }.action())
        }
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                "BETTER_LYRICS",
                "LOCAL_DATA",
                "UNISON",
                "BINILYRICS",
                "LYPRIO",
                "LRC_RED",
                "MUSIXMATCH",
                "LRCLIB",
                "KUGOU",
            ),
            reorderedCalls.last(),
        )

        // Move BETTER_LYRICS back down via "Move down".
        val betterAfterUp = composeRule.onNodeWithTag("lyrics_source_row_BETTER_LYRICS")
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
        assertEquals(listOf("Move down"), betterAfterUp.map { it.label })

        composeRule.runOnUiThread {
            assertTrue(betterAfterUp.first { it.label == "Move down" }.action())
        }
        composeRule.waitForIdle()
        assertEquals(defaultNineOrder, reorderedCalls.last())

        // Last item exposes only "Move up".
        composeRule.onNodeWithTag("lyrics_sources_list")
            .performScrollToNode(hasTestTag("lyrics_source_row_KUGOU"))
        composeRule.waitForIdle()
        val lastActions = composeRule.onNodeWithTag("lyrics_source_row_KUGOU")
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
        assertEquals(listOf("Move up"), lastActions.map { it.label })
    }

    @Test
    fun switchToggle_triggersOnToggle() {
        var enabledSet by mutableStateOf(defaultNineOrder.toSet())
        val toggleCalls = mutableListOf<Pair<String, Boolean>>()

        composeRule.setContent {
            FeishinTheme(dark = true) {
                LyricsSourcesScreen(
                    order = defaultNineOrder,
                    enabled = enabledSet,
                    onReorder = {},
                    onToggle = { id, isEnabled ->
                        toggleCalls.add(id to isEnabled)
                        enabledSet = if (isEnabled) enabledSet + id else enabledSet - id
                    },
                )
            }
        }

        val unisonSwitch = composeRule.onNodeWithTag("lyrics_source_switch_UNISON")
        unisonSwitch.assertIsOn()
        unisonSwitch.performClick()
        composeRule.waitForIdle()
        unisonSwitch.assertIsOff()

        unisonSwitch.performClick()
        composeRule.waitForIdle()
        unisonSwitch.assertIsOn()

        assertEquals(listOf("UNISON" to false, "UNISON" to true), toggleCalls)
    }

    @Test
    fun subScreenAndBackHandler_popLyricsSourcesToAppearance_andRespectLargeFontActions() {
        assertEquals(SettingsRoute.APPEARANCE, settingsBackTarget(SettingsRoute.LYRICS_SOURCES))
        assertEquals(SettingsRoute.HOME, settingsBackTarget(SettingsRoute.APPEARANCE))
        assertEquals(null, settingsBackTarget(SettingsRoute.HOME))
        assertEquals(null, settingsBackTarget(SettingsRoute.SERVER_EDIT))

        var route by mutableStateOf(SettingsRoute.LYRICS_SOURCES)
        var resetClicks by mutableIntStateOf(0)
        var backDispatcherOwner: androidx.activity.OnBackPressedDispatcherOwner? = null

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
            ) {
                FeishinTheme(dark = true) {
                    settingsBackTarget(route)?.let { backTarget ->
                        BackHandler { route = backTarget }
                    }
                    when (route) {
                        SettingsRoute.LYRICS_SOURCES -> SubScreen(
                            title = "Lyrics sources",
                            onBack = { route = SettingsRoute.APPEARANCE },
                            scrollable = false,
                            actions = {
                                TextButton(onClick = { resetClicks++ }) {
                                    Text("Reset to default")
                                }
                            },
                        ) {
                            LyricsSourcesScreen(
                                order = defaultNineOrder,
                                enabled = defaultNineOrder.toSet(),
                                onReorder = {},
                                onToggle = { _, _ -> },
                            )
                        }
                        SettingsRoute.APPEARANCE -> SubScreen(
                            title = "Appearance & Layout",
                            onBack = { route = SettingsRoute.HOME },
                        ) {
                            Text("Appearance body")
                        }
                        else -> Unit
                    }
                }
            }
        }

        val titleBounds = composeRule.onNodeWithText("Lyrics sources")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val resetBounds = composeRule.onNodeWithText("Reset to default")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            "Title ($titleBounds) should not overlap Reset action ($resetBounds)",
            titleBounds.right <= resetBounds.left,
        )

        composeRule.onNodeWithText("Reset to default").performClick()
        composeRule.waitForIdle()
        assertEquals(1, resetClicks)

        // System back from LYRICS_SOURCES lands on APPEARANCE (not HOME).
        composeRule.runOnUiThread {
            backDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
        }
        composeRule.waitForIdle()
        assertEquals(SettingsRoute.APPEARANCE, route)
        composeRule.onNodeWithText("Appearance & Layout").assertIsDisplayed()

        // Top bar back arrow from LYRICS_SOURCES also returns to APPEARANCE.
        composeRule.runOnUiThread {
            route = SettingsRoute.LYRICS_SOURCES
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        assertEquals(SettingsRoute.APPEARANCE, route)
    }
}
