package com.feishin.mobile.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.feishin.mobile.ui.theme.Motion
import kotlinx.coroutines.flow.first

/**
 * Wrapper around Material3 [PullToRefreshBox] that prevents the stuck refresh arrow
 * observed on Material3 1.3.0 when a refresh finishes synchronously or within a frame
 * (where `isRefreshing` flips `false -> true -> false` before Compose observes `true`,
 * leaving `distanceFraction = 1f` parked indefinitely).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VusicPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTag: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var wasRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing, refreshTrigger) {
        if (isRefreshing) {
            wasRefreshing = true
        } else if (refreshTrigger > 0 || wasRefreshing) {
            // Wait for M3's onRelease animateToThreshold() to settle before collapsing.
            snapshotFlow { state.isAnimating }.first { !it }
            withFrameNanos {}
            if (!isRefreshing && state.distanceFraction > 0f) {
                if (Motion.durationScale == 0f) {
                    state.snapTo(0f)
                } else {
                    state.animateToHidden()
                }
            }
            wasRefreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            refreshTrigger++
            onRefresh()
        },
        state = state,
        modifier = modifier,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .let { if (indicatorTag != null) it.testTag(indicatorTag) else it },
            )
        },
        content = content,
    )
}
