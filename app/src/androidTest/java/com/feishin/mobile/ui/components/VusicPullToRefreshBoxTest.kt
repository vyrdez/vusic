package com.feishin.mobile.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.feishin.mobile.ui.theme.FeishinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VusicPullToRefreshBoxTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun fastRefresh_collapsesIndicatorInsteadOfSticking() {
        var refreshCalls = 0
        rule.setContent {
            FeishinTheme(dark = true) {
                var refreshing by remember { mutableStateOf(false) }
                VusicPullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = {
                        refreshCalls++
                        // Simulate a local Room/Drive refresh completing synchronously before Compose observes true
                        refreshing = true
                        refreshing = false
                    },
                    indicatorTag = "ptr_indicator",
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize().testTag("list")) {
                        items((1..20).toList()) { i -> Text("Row $i") }
                    }
                }
            }
        }

        val initialTop = rule.onNodeWithTag("ptr_indicator", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top

        rule.onNodeWithTag("list").performTouchInput {
            swipeDown(startY = 120f, endY = 900f, durationMillis = 250L)
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000L)
        rule.waitForIdle()

        assertEquals(1, refreshCalls)
        val afterTop = rule.onNodeWithTag("ptr_indicator", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Expected indicator to collapse back near hidden position ($initialTop), was $afterTop",
            afterTop <= initialTop + 4f,
        )
        rule.onNodeWithTag("list").assertIsDisplayed()
    }
}
