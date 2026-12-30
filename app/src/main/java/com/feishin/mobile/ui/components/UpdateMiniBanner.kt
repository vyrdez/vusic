package com.feishin.mobile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.feishin.mobile.data.update.AvailableUpdate
import com.feishin.mobile.data.update.UpdateUiState
import com.feishin.mobile.ui.theme.Motion
import com.feishin.mobile.ui.theme.VusicColors
import com.feishin.mobile.ui.theme.VusicSpacing
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Swipe-down release velocity threshold (0.11 px/ms = 110 px/s). */
private const val SWIPE_DISMISS_VELOCITY_PX_PER_SEC = 110f

/** Swipe-down drag distance threshold relative to measured banner height. */
private const val SWIPE_DISMISS_FRACTION = 0.4f

internal fun UpdateUiState.actionableUpdate(): AvailableUpdate? = when (this) {
    is UpdateUiState.Available -> update
    is UpdateUiState.Downloading -> update
    is UpdateUiState.Verifying -> update
    is UpdateUiState.ReadyToInstall -> update
    UpdateUiState.Idle,
    UpdateUiState.Checking,
    is UpdateUiState.UpToDate,
    is UpdateUiState.Error,
    -> null
}

internal fun formatUpdateBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

/**
 * Floating single-row pill banner presenting actionable in-app update states
 * above the mini player / navigation bar (matching [MessageHost] clearance math).
 * Yields cleanly when [snackbarVisible] or [hidden] is true.
 */
@Composable
fun UpdateMiniBanner(
    state: UpdateUiState,
    dismissedUpdateVersion: String,
    hidden: Boolean,
    miniPlayerVisible: Boolean,
    miniPlayerDragY: Float,
    navBarHeightPx: Int,
    imeBottomPx: Int,
    onOpenDetails: () -> Unit,
    onDownload: (AvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
    snackbarVisible: Boolean = false,
) {
    val activeUpdate = state.actionableUpdate()
    val dismissed = activeUpdate != null && dismissedUpdateVersion == activeUpdate.versionName
    val visible = !hidden && !snackbarVisible && activeUpdate != null && !dismissed

    // Preserve the last actionable state so exit animations render content instead of blanking out.
    var lastActionableState by remember { mutableStateOf<UpdateUiState?>(null) }
    LaunchedEffect(state) {
        if (state.actionableUpdate() != null) {
            lastActionableState = state
        }
    }
    val displayedState = if (activeUpdate != null) state else lastActionableState
    val displayedUpdate = displayedState?.actionableUpdate()

    val density = LocalDensity.current
    val navBottomDp = with(density) { navBarHeightPx.toDp() }
    val keyboardBottomDp = with(density) { imeBottomPx.toDp() }
    val baseBottomDp = maxOf(navBottomDp, keyboardBottomDp)
    val miniExtraDp = if (miniPlayerVisible && keyboardBottomDp.value == 0f) {
        (MiniPlayerHeight - miniPlayerDragY.dp + MiniPlayerNavGap).coerceAtLeast(0.dp)
    } else {
        0.dp
    }
    val bottomClearanceDp = baseBottomDp + MiniPlayerNavGap + miniExtraDp

    var bannerHeightPx by remember { mutableIntStateOf(0) }
    var rawDragPx by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var snapBackJob by remember { mutableStateOf<Job?>(null) }
    val currentDisplayedUpdate by rememberUpdatedState(displayedUpdate)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            snapBackJob?.cancel()
            rawDragPx = 0f
        }
    }

    val draggableState = rememberDraggableState { delta ->
        rawDragPx = (rawDragPx + delta).coerceAtLeast(0f)
    }

    val enterTransition = if (Motion.durationScale == 0f) {
        EnterTransition.None
    } else {
        slideInVertically(tween(Motion.scaled(250), easing = Motion.EaseOutQuint)) { it / 2 } +
            fadeIn(tween(Motion.scaled(200))) +
            scaleIn(tween(Motion.scaled(250), easing = Motion.EaseOutQuint), initialScale = 0.97f)
    }
    val exitTransition = if (Motion.durationScale == 0f) {
        ExitTransition.None
    } else {
        slideOutVertically(tween(Motion.scaled(180), easing = Motion.EaseOutQuint)) { it / 2 } +
            fadeOut(tween(Motion.scaled(150))) +
            shrinkVertically(tween(Motion.scaled(180), easing = Motion.EaseOutQuint))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = bottomClearanceDp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible && displayedState != null && displayedUpdate != null,
            enter = enterTransition,
            exit = exitTransition,
        ) {
            val contentState = displayedState ?: return@AnimatedVisibility
            val update = displayedUpdate ?: return@AnimatedVisibility

            val rawProgress = (contentState as? UpdateUiState.Downloading)
                ?.progress
                ?.coerceIn(0f, 1f)
                ?: 0f
            val animatedProgress by animateFloatAsState(
                targetValue = rawProgress,
                animationSpec = if (Motion.durationScale == 0f) {
                    snap()
                } else {
                    tween(Motion.scaled(220), easing = Motion.EaseOutQuint)
                },
                label = "update-banner-progress",
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VusicColors.SurfaceHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VusicSpacing.ScreenHorizontal)
                    .heightIn(min = 52.dp)
                    .onSizeChanged { if (it.height > 0) bannerHeightPx = it.height }
                    .graphicsLayer { translationY = rawDragPx }
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        onDragStarted = { snapBackJob?.cancel() },
                        onDragStopped = { velocity ->
                            val version = currentDisplayedUpdate?.versionName
                            val shouldDismiss = velocity > SWIPE_DISMISS_VELOCITY_PX_PER_SEC ||
                                (bannerHeightPx > 0 && rawDragPx > bannerHeightPx * SWIPE_DISMISS_FRACTION)
                            if (shouldDismiss && version != null) {
                                currentOnDismiss(version)
                            } else {
                                snapBackJob?.cancel()
                                snapBackJob = scope.launch {
                                    if (Motion.durationScale == 0f) {
                                        rawDragPx = 0f
                                    } else {
                                        animate(
                                            initialValue = rawDragPx,
                                            targetValue = 0f,
                                            animationSpec = Motion.snapBackSpring(),
                                        ) { value, _ -> rawDragPx = value }
                                    }
                                }
                            }
                        },
                    )
                    .testTag("update_mini_banner"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "View update details",
                                    onClick = onOpenDetails,
                                )
                                .testTag("update_mini_banner_body"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UpdateBannerLeadingIcon(
                                state = contentState,
                                animatedProgress = animatedProgress,
                            )
                            Spacer(Modifier.width(10.dp))
                            UpdateBannerText(
                                state = contentState,
                                update = update,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        UpdateBannerCta(
                            state = contentState,
                            onDownload = onDownload,
                            onCancelDownload = onCancelDownload,
                            onInstall = onInstall,
                        )

                        IconButton(
                            onClick = { onDismiss(update.versionName) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("update_mini_banner_dismiss"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss update banner",
                                tint = VusicColors.SecondaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    when (contentState) {
                        is UpdateUiState.Downloading -> {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.BottomCenter),
                                color = VusicColors.Accent,
                                trackColor = Color.Transparent,
                                strokeCap = StrokeCap.Butt,
                            )
                        }
                        is UpdateUiState.Verifying -> {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.BottomCenter),
                                color = VusicColors.Accent,
                                trackColor = Color.Transparent,
                                strokeCap = StrokeCap.Butt,
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateBannerLeadingIcon(
    state: UpdateUiState,
    animatedProgress: Float,
) {
    Box(
        modifier = Modifier.size(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            is UpdateUiState.Downloading -> {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = VusicColors.Accent,
                    trackColor = VusicColors.Accent.copy(alpha = 0.2f),
                )
            }
            is UpdateUiState.Verifying -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = VusicColors.Accent,
                )
            }
            is UpdateUiState.ReadyToInstall -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = VusicColors.Accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = VusicColors.Accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun UpdateBannerText(
    state: UpdateUiState,
    update: AvailableUpdate,
    modifier: Modifier = Modifier,
) {
    val sizeText = formatUpdateBytes(update.sizeBytes)
    val (title, subtitle, subtitleColor) = when (state) {
        is UpdateUiState.Available -> {
            val sub = if (state.lastError != null) {
                state.lastError
            } else if (sizeText.isNotEmpty()) {
                "$sizeText · Tap to update"
            } else {
                "Tap to update"
            }
            Triple(
                "Vusic ${update.versionName} available",
                sub,
                if (state.lastError != null) VusicColors.Warning else VusicColors.SecondaryText,
            )
        }
        is UpdateUiState.Downloading -> {
            val pct = (state.progress.coerceIn(0f, 1f) * 100f).toInt()
            val downloaded = formatUpdateBytes(state.downloadedBytes)
            val total = formatUpdateBytes(state.totalBytes)
            val sub = if (downloaded.isNotEmpty() && total.isNotEmpty()) {
                "$downloaded / $total"
            } else {
                "Vusic ${update.versionName}"
            }
            Triple("Downloading… $pct%", sub, VusicColors.SecondaryText)
        }
        is UpdateUiState.Verifying -> {
            Triple("Verifying package…", "Vusic ${update.versionName}", VusicColors.SecondaryText)
        }
        is UpdateUiState.ReadyToInstall -> {
            val sub = if (state.needsInstallPermission) {
                "Permission needed · Vusic ${update.versionName}"
            } else {
                "Vusic ${update.versionName}"
            }
            Triple("Ready to install", sub, VusicColors.SecondaryText)
        }
        else -> Triple("Vusic ${update.versionName} available", "Tap to update", VusicColors.SecondaryText)
    }

    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UpdateBannerCta(
    state: UpdateUiState,
    onDownload: (AvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
) {
    val label: String
    val onClick: () -> Unit
    val isOutlined: Boolean

    when (state) {
        is UpdateUiState.Available -> {
            label = "Update"
            onClick = { onDownload(state.update) }
            isOutlined = false
        }
        is UpdateUiState.Downloading -> {
            label = "Cancel"
            onClick = onCancelDownload
            isOutlined = true
        }
        is UpdateUiState.ReadyToInstall -> {
            label = "Install"
            onClick = { onInstall(state.apkFile) }
            isOutlined = false
        }
        else -> return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleModifier = with(Motion) { Modifier.pressScale(pressed = pressed, targetScale = 0.97f) }
    val pillShape = RoundedCornerShape(999.dp)
    val contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)

    if (isOutlined) {
        OutlinedButton(
            onClick = onClick,
            shape = pillShape,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = scaleModifier
                .heightIn(min = 34.dp)
                .testTag("update_mini_banner_cta"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    } else {
        Button(
            onClick = onClick,
            shape = pillShape,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = VusicColors.Accent,
                contentColor = VusicColors.OnAccent,
            ),
            modifier = scaleModifier
                .heightIn(min = 34.dp)
                .testTag("update_mini_banner_cta"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

/**
 * Material 3 modal sheet displaying full release metadata, scrollable release
 * notes, download progress, unknown-sources permission prompt, and update CTAs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDetailsSheet(
    state: UpdateUiState,
    onDismissRequest: () -> Unit,
    onDownload: (AvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onNotNow: (String) -> Unit,
) {
    val update = state.actionableUpdate() ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uriHandler = LocalUriHandler.current

    val rawProgress = (state as? UpdateUiState.Downloading)
        ?.progress
        ?.coerceIn(0f, 1f)
        ?: 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (Motion.durationScale == 0f) {
            snap()
        } else {
            tween(Motion.scaled(220), easing = Motion.EaseOutQuint)
        },
        label = "update-sheet-progress",
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = VusicColors.SurfaceHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VusicSpacing.ScreenHorizontal)
                .padding(bottom = VusicSpacing.ContentBottom)
                .testTag("update_details_sheet"),
        ) {
            Text(
                text = "Vusic ${update.versionName}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (update.title.isNotBlank() && update.title != update.versionName && update.title != update.tagName) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = update.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val metaParts = buildList {
                if (update.matchedAbi.isNotBlank()) add(update.matchedAbi)
                val formattedSize = formatUpdateBytes(update.sizeBytes)
                if (formattedSize.isNotEmpty()) add(formattedSize)
            }
            if (metaParts.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = VusicColors.SecondaryText,
                )
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = update.releaseNotes.ifBlank { "No release notes provided." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state is UpdateUiState.Available && state.lastError != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = VusicColors.Warning,
                )
            }

            when (state) {
                is UpdateUiState.Downloading -> {
                    Spacer(Modifier.height(16.dp))
                    val pct = (state.progress.coerceIn(0f, 1f) * 100f).toInt()
                    val downloaded = formatUpdateBytes(state.downloadedBytes)
                    val total = formatUpdateBytes(state.totalBytes)
                    Text(
                        text = if (downloaded.isNotEmpty() && total.isNotEmpty()) {
                            "Downloading… $pct% ($downloaded / $total)"
                        } else {
                            "Downloading… $pct%"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = VusicColors.SecondaryText,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = VusicColors.Accent,
                        trackColor = VusicColors.Accent.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round,
                    )
                }
                is UpdateUiState.Verifying -> {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Verifying package…",
                        style = MaterialTheme.typography.labelMedium,
                        color = VusicColors.SecondaryText,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = VusicColors.Accent,
                        trackColor = VusicColors.Accent.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round,
                    )
                }
                is UpdateUiState.ReadyToInstall -> {
                    if (state.needsInstallPermission) {
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = onOpenInstallPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_details_permission_button"),
                        ) {
                            Text("Allow Vusic to install updates")
                        }
                    }
                }
                else -> Unit
            }

            if (update.htmlUrl.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { runCatching { uriHandler.openUri(update.htmlUrl) } },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "View on GitHub",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { onNotNow(update.versionName) },
                    modifier = Modifier.testTag("update_details_not_now"),
                ) {
                    Text("Not now")
                }

                when (state) {
                    is UpdateUiState.Available -> {
                        Button(
                            onClick = { onDownload(state.update) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VusicColors.Accent,
                                contentColor = VusicColors.OnAccent,
                            ),
                            modifier = Modifier.testTag("update_details_cta"),
                        ) {
                            Text("Update")
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.testTag("update_details_cta"),
                        ) {
                            Text("Cancel")
                        }
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Button(
                            onClick = { onInstall(state.apkFile) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VusicColors.Accent,
                                contentColor = VusicColors.OnAccent,
                            ),
                            modifier = Modifier.testTag("update_details_cta"),
                        ) {
                            Text("Install")
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}
