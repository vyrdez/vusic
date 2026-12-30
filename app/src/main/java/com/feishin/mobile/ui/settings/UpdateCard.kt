package com.feishin.mobile.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.feishin.mobile.core.common.RowLayout
import com.feishin.mobile.data.update.AvailableUpdate
import com.feishin.mobile.data.update.UpdateUiState
import com.feishin.mobile.ui.theme.Motion
import com.feishin.mobile.ui.theme.Motion.pressScale
import com.feishin.mobile.ui.theme.VusicColors
import com.feishin.mobile.ui.theme.VusicControlDefaults
import com.feishin.mobile.ui.theme.VusicSpacing
import java.io.File
import java.util.Locale
import kotlinx.coroutines.isActive

private const val MAX_RELEASE_NOTES_CHARS = 1_500

/**
 * Stateless updates card rendered inside Settings -> About.
 * Keeps motion phase-deferred and honors [Motion.durationScale] == 0f.
 */
@Composable
fun UpdateCard(
    state: UpdateUiState,
    autoCheckUpdates: Boolean,
    autoDownloadUpdatesWifi: Boolean,
    lastUpdateCheckMs: Long,
    onCheckNow: () -> Unit,
    onDownload: (AvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSetAutoDownloadWifi: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    nowMs: Long = System.currentTimeMillis(),
    onOpenUrl: ((String) -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = onOpenUrl ?: { url -> runCatching { uriHandler.openUri(url) } }
    val reduceMotion = Motion.durationScale == 0f

    val isChecking = state is UpdateUiState.Checking
    val isReady = state is UpdateUiState.ReadyToInstall
    val activeUpdate: AvailableUpdate? = when (state) {
        is UpdateUiState.Available -> state.update
        is UpdateUiState.ReadyToInstall -> state.update
        else -> null
    }
    var notesExpanded by rememberSaveable(activeUpdate?.versionName) { mutableStateOf(false) }

    val spinRotation = remember { Animatable(0f) }
    LaunchedEffect(isChecking, reduceMotion) {
        if (reduceMotion) {
            spinRotation.snapTo(0f)
        } else if (isChecking) {
            while (isActive) {
                val remaining = 360f - (spinRotation.value % 360f)
                val duration = ((remaining / 360f) * 900f).toInt().coerceAtLeast(1)
                spinRotation.animateTo(
                    targetValue = spinRotation.value + remaining,
                    animationSpec = tween(durationMillis = duration, easing = LinearEasing),
                )
                spinRotation.snapTo(0f)
            }
        } else {
            val mod = spinRotation.value % 360f
            if (mod > 0.5f) {
                val duration = (((360f - mod) / 360f) * 420f).toInt().coerceAtLeast(80)
                spinRotation.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = duration, easing = Motion.EaseOutQuint),
                )
            }
            spinRotation.snapTo(0f)
        }
    }

    val checkmarkScale = remember { Animatable(1f) }
    LaunchedEffect(isReady, reduceMotion) {
        if (!isReady) {
            checkmarkScale.snapTo(1f)
        } else if (reduceMotion) {
            checkmarkScale.snapTo(1f)
        } else {
            checkmarkScale.snapTo(0.85f)
            checkmarkScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val showExpandable = state is UpdateUiState.Downloading ||
        state is UpdateUiState.Verifying ||
        (state is UpdateUiState.Available && (state.update.releaseNotes.isNotBlank() || state.update.htmlUrl.isNotBlank())) ||
        (state is UpdateUiState.ReadyToInstall && (state.needsInstallPermission || state.update.releaseNotes.isNotBlank() || state.update.htmlUrl.isNotBlank())) ||
        (state is UpdateUiState.Error && !state.fallbackUrl.isNullOrBlank())

    val statusCopy = remember(state, lastUpdateCheckMs, nowMs) {
        buildStatusCopy(state, lastUpdateCheckMs, nowMs)
    }

    val autoDownloadAlpha by animateFloatAsState(
        targetValue = if (autoCheckUpdates) 1f else 0.45f,
        animationSpec = if (reduceMotion) snap() else tween(Motion.scaled(Motion.Fast)),
        label = "auto-download-alpha",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSection("UPDATES")
        SettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = VusicSpacing.RowMinHeight)
                    .padding(vertical = VusicSpacing.RowVertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = statusCopy,
                    contentKey = { it.stateKey },
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(Motion.scaled(Motion.Fast))) +
                                scaleIn(tween(Motion.scaled(Motion.Fast)), initialScale = 0.96f)) togetherWith
                                (fadeOut(tween(Motion.scaled(110))) +
                                    scaleOut(tween(Motion.scaled(110)), targetScale = 0.96f))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = "update-status-copy",
                ) { copy ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (copy.icon) {
                            StatusIcon.READY -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = VusicColors.Accent,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            val s = checkmarkScale.value
                                            scaleX = s
                                            scaleY = s
                                        },
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            StatusIcon.ERROR -> {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = VusicColors.Warning,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            StatusIcon.NONE -> Unit
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = copy.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(VusicSpacing.TitleToDescription))
                            Text(
                                text = copy.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (copy.isErrorSubtitle) VusicColors.Warning else VusicColors.SecondaryText,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(VusicSpacing.ControlGap))
                UpdateActionPill(
                    state = state,
                    reduceMotion = reduceMotion,
                    spinRotation = spinRotation,
                    onCheckNow = onCheckNow,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstall = onInstall,
                    onOpenInstallPermission = onOpenInstallPermission,
                    onOpenUrl = openUrl,
                )
            }

            AnimatedVisibility(
                visible = showExpandable,
                enter = if (reduceMotion) {
                    EnterTransition.None
                } else {
                    expandVertically(Motion.layoutSize(), clip = true) +
                        fadeIn(tween(Motion.scaled(Motion.Normal)))
                },
                exit = if (reduceMotion) {
                    ExitTransition.None
                } else {
                    shrinkVertically(Motion.layoutSize(), clip = true) +
                        fadeOut(tween(Motion.scaled(Motion.Fast)))
                },
                label = "update-expandable",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = VusicSpacing.RowVertical),
                ) {
                    when (state) {
                        is UpdateUiState.Downloading -> {
                            val animatedProgress by animateFloatAsState(
                                targetValue = state.progress.coerceIn(0f, 1f),
                                animationSpec = if (reduceMotion) {
                                    snap()
                                } else {
                                    tween(Motion.scaled(220), easing = Motion.EaseOutQuint)
                                },
                                label = "update-download-progress",
                            )
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = VusicColors.Accent,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                        }
                        is UpdateUiState.Verifying -> {
                            LinearProgressIndicator(
                                color = VusicColors.Accent,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                        }
                        is UpdateUiState.Available -> {
                            ReleaseNotesSection(
                                releaseNotes = state.update.releaseNotes,
                                htmlUrl = state.update.htmlUrl,
                                expanded = notesExpanded,
                                reduceMotion = reduceMotion,
                                onToggle = { notesExpanded = !notesExpanded },
                                onOpenUrl = openUrl,
                            )
                        }
                        is UpdateUiState.ReadyToInstall -> {
                            if (state.needsInstallPermission) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Allow Vusic to install updates",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VusicColors.Warning,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onOpenInstallPermission) {
                                        Text(
                                            text = "Settings",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VusicColors.Accent,
                                        )
                                    }
                                }
                            }
                            if (state.update.releaseNotes.isNotBlank() || state.update.htmlUrl.isNotBlank()) {
                                ReleaseNotesSection(
                                    releaseNotes = state.update.releaseNotes,
                                    htmlUrl = state.update.htmlUrl,
                                    expanded = notesExpanded,
                                    reduceMotion = reduceMotion,
                                    onToggle = { notesExpanded = !notesExpanded },
                                    onOpenUrl = openUrl,
                                )
                            }
                        }
                        is UpdateUiState.Error -> {
                            val fallbackUrl = state.fallbackUrl
                            if (!fallbackUrl.isNullOrBlank()) {
                                TextButton(
                                    onClick = { openUrl(fallbackUrl) },
                                    modifier = Modifier.padding(top = 2.dp),
                                ) {
                                    Text(
                                        text = "View on GitHub",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VusicColors.Accent,
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            SettingsDivider()

            SwitchRow(
                label = "Auto-check for updates",
                value = autoCheckUpdates,
                onSet = onSetAutoCheckUpdates,
                description = "Check GitHub Releases once a day",
                showDivider = false,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = autoDownloadAlpha },
            ) {
                SettingControlRow(
                    label = "Auto-download on Wi-Fi",
                    description = "Download verified APKs on unmetered Wi-Fi",
                    controlWidthDp = RowLayout.SWITCH_WIDTH_DP,
                    showDivider = false,
                ) {
                    Switch(
                        checked = autoDownloadUpdatesWifi,
                        onCheckedChange = { if (autoCheckUpdates) onSetAutoDownloadWifi(it) },
                        enabled = autoCheckUpdates,
                        colors = VusicControlDefaults.switchColors(),
                        modifier = Modifier.widthIn(min = 52.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateActionPill(
    state: UpdateUiState,
    reduceMotion: Boolean,
    spinRotation: Animatable<Float, *>,
    onCheckNow: () -> Unit,
    onDownload: (AvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val actionSpec = when (state) {
        is UpdateUiState.Idle,
        is UpdateUiState.UpToDate,
        -> ActionPillSpec(
            key = "check",
            label = "Check",
            filled = false,
            enabled = true,
            onClick = onCheckNow,
        )
        is UpdateUiState.Checking -> ActionPillSpec(
            key = "checking",
            label = null,
            filled = false,
            enabled = false,
            onClick = {},
        )
        is UpdateUiState.Available -> ActionPillSpec(
            key = "update",
            label = "Update",
            filled = true,
            enabled = true,
            onClick = { onDownload(state.update) },
        )
        is UpdateUiState.Downloading -> ActionPillSpec(
            key = "cancel",
            label = "Cancel",
            filled = false,
            enabled = true,
            onClick = onCancelDownload,
        )
        is UpdateUiState.Verifying -> ActionPillSpec(
            key = "verifying",
            label = "Verifying",
            filled = false,
            enabled = false,
            onClick = {},
        )
        is UpdateUiState.ReadyToInstall -> if (state.needsInstallPermission) {
            ActionPillSpec(
                key = "allow",
                label = "Allow",
                filled = true,
                enabled = true,
                onClick = onOpenInstallPermission,
            )
        } else {
            ActionPillSpec(
                key = "install",
                label = "Install",
                filled = true,
                enabled = true,
                onClick = { onInstall(state.apkFile) },
            )
        }
        is UpdateUiState.Error -> when {
            state.canRetry -> ActionPillSpec(
                key = "retry",
                label = "Retry",
                filled = false,
                enabled = true,
                onClick = onCheckNow,
            )
            !state.fallbackUrl.isNullOrBlank() -> ActionPillSpec(
                key = "github",
                label = "GitHub",
                filled = false,
                enabled = true,
                onClick = { onOpenUrl(state.fallbackUrl) },
            )
            else -> ActionPillSpec(
                key = "error-retry",
                label = "Retry",
                filled = false,
                enabled = true,
                onClick = onCheckNow,
            )
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val containerColor = if (actionSpec.filled) VusicColors.Accent else Color.Transparent
    val contentColor = when {
        actionSpec.filled -> VusicColors.OnAccent
        !actionSpec.enabled -> VusicColors.SecondaryText
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (actionSpec.filled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = Modifier
            .heightIn(min = 36.dp)
            .pressScale(pressed = pressed && actionSpec.enabled, targetScale = 0.97f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = actionSpec.enabled,
                role = Role.Button,
                onClick = actionSpec.onClick,
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = actionSpec.key,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(Motion.scaled(Motion.Fast))) +
                            scaleIn(tween(Motion.scaled(Motion.Fast)), initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(Motion.scaled(110))) +
                                scaleOut(tween(Motion.scaled(110)), targetScale = 0.96f))
                    }
                },
                label = "update-cta",
            ) { key ->
                if (key == "checking") {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Checking for updates",
                        tint = VusicColors.SecondaryText,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = spinRotation.value }
                            .semantics { contentDescription = "Checking for updates" },
                    )
                } else {
                    Text(
                        text = actionSpec.label.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseNotesSection(
    releaseNotes: String,
    htmlUrl: String,
    expanded: Boolean,
    reduceMotion: Boolean,
    onToggle: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val trimmedNotes = remember(releaseNotes) {
        val clean = releaseNotes.trim()
        if (clean.length > MAX_RELEASE_NOTES_CHARS) {
            clean.take(MAX_RELEASE_NOTES_CHARS).trimEnd() + "…"
        } else {
            clean
        }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            tween(Motion.scaled(Motion.Normal), easing = Motion.EaseOutQuint)
        },
        label = "notes-chevron",
    )

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "What's new",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse release notes" else "Expand release notes",
                tint = VusicColors.SecondaryText,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (reduceMotion) {
                EnterTransition.None
            } else {
                expandVertically(Motion.layoutSize(), clip = true) +
                    fadeIn(tween(Motion.scaled(Motion.Normal)))
            },
            exit = if (reduceMotion) {
                ExitTransition.None
            } else {
                shrinkVertically(Motion.layoutSize(), clip = true) +
                    fadeOut(tween(Motion.scaled(Motion.Fast)))
            },
            label = "release-notes-body",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
            ) {
                if (trimmedNotes.isNotBlank()) {
                    Text(
                        text = trimmedNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = VusicColors.SecondaryText,
                    )
                }
                if (htmlUrl.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { onOpenUrl(htmlUrl) }) {
                        Text(
                            text = "View on GitHub",
                            style = MaterialTheme.typography.labelLarge,
                            color = VusicColors.Accent,
                        )
                    }
                }
            }
        }
    }
}

private enum class StatusIcon {
    NONE,
    READY,
    ERROR,
}

private data class UpdateStatusCopy(
    val stateKey: String,
    val title: String,
    val subtitle: String,
    val icon: StatusIcon = StatusIcon.NONE,
    val isErrorSubtitle: Boolean = false,
)

private data class ActionPillSpec(
    val key: String,
    val label: String?,
    val filled: Boolean,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

private fun buildStatusCopy(
    state: UpdateUiState,
    lastUpdateCheckMs: Long,
    nowMs: Long,
): UpdateStatusCopy = when (state) {
    is UpdateUiState.Idle -> UpdateStatusCopy(
        stateKey = "idle",
        title = "Up to date",
        subtitle = formatRelativeCheckTime(lastUpdateCheckMs, nowMs),
    )
    is UpdateUiState.Checking -> UpdateStatusCopy(
        stateKey = "checking",
        title = "Checking for updates…",
        subtitle = "GitHub Releases",
    )
    is UpdateUiState.UpToDate -> UpdateStatusCopy(
        stateKey = "up_to_date",
        title = "Up to date",
        subtitle = formatRelativeCheckTime(
            checkedAtMs = if (state.checkedAtMs > 0L) state.checkedAtMs else lastUpdateCheckMs,
            nowMs = nowMs,
        ),
    )
    is UpdateUiState.Available -> {
        val meta = listOfNotNull(
            formatSizeMb(state.update.sizeBytes).takeIf { state.update.sizeBytes > 0L },
            state.update.matchedAbi.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        UpdateStatusCopy(
            stateKey = "available_${state.update.versionName}_${state.lastError != null}",
            title = "Update available · ${state.update.versionName}",
            subtitle = state.lastError ?: meta.ifBlank { "Ready to download" },
            isErrorSubtitle = state.lastError != null,
        )
    }
    is UpdateUiState.Downloading -> UpdateStatusCopy(
        stateKey = "downloading_${state.update.versionName}",
        title = "Downloading ${state.update.versionName}…",
        subtitle = formatDownloadSubtitle(state.progress, state.downloadedBytes, state.totalBytes),
    )
    is UpdateUiState.Verifying -> UpdateStatusCopy(
        stateKey = "verifying_${state.update.versionName}",
        title = "Verifying package…",
        subtitle = "Checking SHA-256 and signature",
    )
    is UpdateUiState.ReadyToInstall -> UpdateStatusCopy(
        stateKey = "ready_${state.update.versionName}_${state.needsInstallPermission}",
        title = "Ready to install · ${state.update.versionName}",
        subtitle = if (state.needsInstallPermission) {
            "Permission needed to install"
        } else {
            val size = formatSizeMb(state.update.sizeBytes).takeIf { state.update.sizeBytes > 0L }
            listOfNotNull(size, "Verified").joinToString(" · ")
        },
        icon = StatusIcon.READY,
    )
    is UpdateUiState.Error -> UpdateStatusCopy(
        stateKey = "error_${state.canRetry}",
        title = "Update check failed",
        subtitle = state.message.ifBlank { "Unable to reach GitHub Releases" },
        icon = StatusIcon.ERROR,
        isErrorSubtitle = true,
    )
}

internal fun formatRelativeCheckTime(checkedAtMs: Long, nowMs: Long): String {
    if (checkedAtMs <= 0L) return "Not checked yet"
    val diffMs = (nowMs - checkedAtMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1L -> "Last checked just now"
        mins < 60L -> "Last checked ${mins}m ago"
        mins < 1_440L -> "Last checked ${mins / 60L}h ago"
        else -> "Last checked ${mins / 1_440L}d ago"
    }
}

private fun formatSizeMb(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes.coerceAtLeast(0L) / (1024f * 1024f))

private fun formatDownloadSubtitle(progress: Float, downloadedBytes: Long, totalBytes: Long): String {
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    return when {
        totalBytes > 0L -> "$pct% · ${formatSizeMb(downloadedBytes)} / ${formatSizeMb(totalBytes)}"
        downloadedBytes > 0L -> "$pct% · ${formatSizeMb(downloadedBytes)}"
        else -> "$pct%"
    }
}
