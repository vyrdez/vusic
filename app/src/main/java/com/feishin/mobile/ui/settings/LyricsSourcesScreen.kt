package com.feishin.mobile.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.feishin.mobile.ui.components.LocalMiniClearance
import com.feishin.mobile.ui.theme.VusicColors
import com.feishin.mobile.ui.theme.VusicControlDefaults
import com.feishin.mobile.ui.theme.VusicSpacing
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyColumnState

@Immutable
private data class LyricsProviderMetadata(
    val title: String,
    val subtitle: String,
)

private val LYRICS_PROVIDER_METADATA: Map<String, LyricsProviderMetadata> = mapOf(
    "LOCAL_DATA" to LyricsProviderMetadata(
        title = "Local data",
        subtitle = "Server lyrics & device/Drive file tags",
    ),
    "BETTER_LYRICS" to LyricsProviderMetadata(
        title = "BetterLyrics",
        subtitle = "Word & syllable-synced TTML with singer roles",
    ),
    "UNISON" to LyricsProviderMetadata(
        title = "Unison",
        subtitle = "Crowdsourced word, line, or plain lyrics",
    ),
    "BINILYRICS" to LyricsProviderMetadata(
        title = "BiniLyrics",
        subtitle = "Word & syllable-synced TTML",
    ),
    "LYPRIO" to LyricsProviderMetadata(
        title = "Lyprio",
        subtitle = "Word/line timing, singer roles & transliterations",
    ),
    "LRC_RED" to LyricsProviderMetadata(
        title = "lrc.red",
        subtitle = "Word & line-timed TTML (lrc.red)",
    ),
    "MUSIXMATCH" to LyricsProviderMetadata(
        title = "Musixmatch",
        subtitle = "Word & line-synced lyrics via Musixmatch",
    ),
    "LRCLIB" to LyricsProviderMetadata(
        title = "LRCLIB",
        subtitle = "Community database with line-synced & plain lyrics",
    ),
    "KUGOU" to LyricsProviderMetadata(
        title = "KuGou",
        subtitle = "Line-synced LRC, strong for Asian & CJK music",
    ),
)

/** Returns the user-facing display name for a lyrics provider ID. */
fun lyricsProviderDisplayName(id: String): String =
    LYRICS_PROVIDER_METADATA[id]?.title ?: id

/**
 * Full-screen drag-to-reorder and toggle list for lyrics lookup providers.
 * Stateless so tests and Settings can drive it with arbitrary provider order/state.
 */
@Composable
fun LyricsSourcesScreen(
    order: List<String>,
    enabled: Set<String>,
    onReorder: (List<String>) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uniqueOrder = remember(order) { order.distinct() }
    var displayOrder by remember(uniqueOrder) { mutableStateOf(uniqueOrder) }
    val latestOrder by rememberUpdatedState(displayOrder)
    val latestOnReorder by rememberUpdatedState(onReorder)
    val latestOnToggle by rememberUpdatedState(onToggle)

    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val reorderState = rememberReorderableLazyColumnState(listState) { from, to ->
        val fromIdx = displayOrder.indexOfFirst { it == from.key }
        val toIdx = displayOrder.indexOfFirst { it == to.key }
        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
            val mutable = displayOrder.toMutableList()
            val item = mutable.removeAt(fromIdx)
            mutable.add(toIdx, item)
            displayOrder = mutable
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_sources_list"),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = LocalMiniClearance.current + 48.dp,
        ),
    ) {
        item(key = "subtitle", contentType = "subtitle") {
            Text(
                text = "Tried in this order. Drag to reorder or switch one off to skip.",
                style = MaterialTheme.typography.bodySmall,
                color = VusicColors.SecondaryText,
                modifier = Modifier.padding(
                    start = 4.dp,
                    end = 4.dp,
                    top = 4.dp,
                    bottom = 12.dp,
                ),
            )
        }

        itemsIndexed(
            items = displayOrder,
            key = { _, id -> id },
            contentType = { _, _ -> "lyrics_source" },
        ) { index, id ->
            val metadata = LYRICS_PROVIDER_METADATA[id]
            val title = metadata?.title ?: id
            val subtitle = metadata?.subtitle.orEmpty()
            val isEnabled = id in enabled

            ReorderableItem(
                state = reorderState,
                key = id,
                animateItemModifier = if (reorderState.isAnyItemDragging) Modifier.animateItem() else Modifier,
            ) { isDragging ->
                val shape = when {
                    isDragging || displayOrder.size <= 1 -> RoundedCornerShape(12.dp)
                    index == 0 -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                    index == displayOrder.lastIndex -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                    else -> RoundedCornerShape(0.dp)
                }

                val accessibilityActions = buildList {
                    if (index > 0) {
                        add(
                            CustomAccessibilityAction("Move up") {
                                val current = latestOrder
                                val idx = current.indexOf(id)
                                if (idx > 0) {
                                    val moved = current.toMutableList().apply {
                                        add(idx - 1, removeAt(idx))
                                    }
                                    displayOrder = moved
                                    latestOnReorder(moved)
                                    true
                                } else {
                                    false
                                }
                            },
                        )
                    }
                    if (index < displayOrder.lastIndex) {
                        add(
                            CustomAccessibilityAction("Move down") {
                                val current = latestOrder
                                val idx = current.indexOf(id)
                                if (idx in 0 until current.lastIndex) {
                                    val moved = current.toMutableList().apply {
                                        add(idx + 1, removeAt(idx))
                                    }
                                    displayOrder = moved
                                    latestOnReorder(moved)
                                    true
                                } else {
                                    false
                                }
                            },
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                scaleX = 1.015f
                                scaleY = 1.015f
                                shadowElevation = 8.dp.toPx()
                            } else {
                                scaleX = 1f
                                scaleY = 1f
                                shadowElevation = 0f
                            }
                        }
                        .clip(shape)
                        .background(VusicColors.SurfaceHigh)
                        .testTag("lyrics_source_row_$id")
                        .semantics {
                            customActions = accessibilityActions
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = VusicSpacing.RowMinHeight)
                            .padding(
                                start = 4.dp,
                                end = VusicSpacing.CardPadding,
                                top = VusicSpacing.RowVertical,
                                bottom = VusicSpacing.RowVertical,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .draggableHandle(
                                    onDragStarted = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragStopped = {
                                        val committed = latestOrder
                                        if (committed != uniqueOrder) {
                                            latestOnReorder(committed)
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragIndicator,
                                contentDescription = "Reorder $title",
                                tint = VusicColors.SecondaryText,
                            )
                        }

                        Spacer(Modifier.width(4.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = VusicSpacing.ControlGap),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitle.isNotEmpty()) {
                                Spacer(Modifier.height(VusicSpacing.TitleToDescription))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VusicColors.SecondaryText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { checked -> latestOnToggle(id, checked) },
                            colors = VusicControlDefaults.switchColors(),
                            modifier = Modifier
                                .widthIn(min = 52.dp)
                                .testTag("lyrics_source_switch_$id")
                                .semantics { contentDescription = "Enable $title" },
                        )
                    }

                    if (!isDragging && index < displayOrder.lastIndex) {
                        Box(Modifier.padding(horizontal = VusicSpacing.CardPadding)) {
                            SettingsDivider()
                        }
                    }
                }
            }
        }
    }
}
