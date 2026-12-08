package com.dufimep.horizon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dufimep.horizon.R
import com.dufimep.horizon.update.UpdateInfo
import com.dufimep.horizon.update.UpdateState

@Composable
fun UpdateSection(
    state: UpdateState,
    currentVersion: String,
    autoCheck: Boolean,
    onAutoCheckChange: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onSkip: () -> Unit,
) {
    val available = state as? UpdateState.Available
    val info = available?.info

    var dismissedVersion by rememberSaveable { mutableStateOf("") }
    var dialogVersion by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(info?.versionName) {
        val version = info?.versionName ?: return@LaunchedEffect
        if (version != dismissedVersion) {
            dialogVersion = version
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                RoundedCornerShape(24.dp),
            ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            UpdateStatusRow(
                state = state,
                currentVersion = currentVersion,
                onCheck = onCheck,
                onDownload = onDownload,
                onInstall = onInstall,
            )

            if (state is UpdateState.Downloading) {
                val progress = state.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.b_update_auto_check),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.b_update_auto_check_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = autoCheck,
                    onCheckedChange = onAutoCheckChange,
                )
            }
        }
    }

    if (info != null && dialogVersion == info.versionName) {
        AlertDialog(
            onDismissRequest = {
                dismissedVersion = info.versionName
                dialogVersion = ""
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(stringResource(R.string.b_update_available_title, info.versionName))
            },
            text = {
                Column {
                    Text(
                        text = releaseNotes(info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(
                            R.string.b_update_size_current,
                            formatSize(info.sizeBytes),
                            currentVersion,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dialogVersion = ""
                        onDownload()
                    },
                ) {
                    Text(stringResource(R.string.b_update_download_install))
                }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(
                        onClick = {
                            dismissedVersion = info.versionName
                            dialogVersion = ""
                        },
                    ) {
                        Text(stringResource(R.string.b_update_later))
                    }
                    TextButton(
                        onClick = {
                            dismissedVersion = info.versionName
                            dialogVersion = ""
                            onSkip()
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.b_update_skip_version),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun UpdateStatusRow(
    state: UpdateState,
    currentVersion: String,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                is UpdateState.Failed -> Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(21.dp),
                )
                is UpdateState.UpToDate -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
                is UpdateState.Available, is UpdateState.Ready -> Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
                else -> Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                text = statusTitle(state, currentVersion),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = statusSubtitle(state),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(10.dp))

        UpdateAction(
            state = state,
            onCheck = onCheck,
            onDownload = onDownload,
            onInstall = onInstall,
        )
    }
}

@Composable
private fun UpdateAction(
    state: UpdateState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    when (state) {
        is UpdateState.Checking -> CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.4.dp,
        )

        is UpdateState.Available -> Button(
            onClick = onDownload,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        ) {
            Text(stringResource(R.string.b_update_download))
        }

        is UpdateState.Ready -> Button(
            onClick = onInstall,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        ) {
            Text(stringResource(R.string.b_update_install))
        }

        is UpdateState.Downloading -> Text(
            text = state.progress?.let { "${(it * 100).toInt()}%" } ?: "…",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        else -> TextButton(onClick = onCheck) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (state is UpdateState.Failed) {
                    stringResource(R.string.b_retry)
                } else {
                    stringResource(R.string.b_update_check)
                },
            )
        }
    }
}

@Composable
private fun statusTitle(state: UpdateState, currentVersion: String): String = when (state) {
    is UpdateState.Available ->
        stringResource(R.string.b_update_title_available, state.info.versionName)
    is UpdateState.Downloading ->
        stringResource(R.string.b_update_title_downloading, state.info.versionName)
    is UpdateState.Ready ->
        stringResource(R.string.b_update_title_ready, state.info.versionName)
    is UpdateState.Failed -> stringResource(R.string.b_update_title_failed)
    is UpdateState.UpToDate -> stringResource(R.string.b_update_title_current, currentVersion)
    is UpdateState.Checking -> stringResource(R.string.b_update_title_checking)
    else -> stringResource(R.string.b_update_title_current, currentVersion)
}

@Composable
private fun statusSubtitle(state: UpdateState): String = when (state) {
    is UpdateState.Available ->
        stringResource(
            R.string.b_update_subtitle_available,
            formatSize(state.info.sizeBytes),
        )
    is UpdateState.Downloading -> {
        val percent = state.progress?.let { "${(it * 100).toInt()}% · " }.orEmpty()
        stringResource(
            R.string.b_update_subtitle_downloading,
            percent,
            formatSize(state.downloaded),
            formatSize(state.total),
        )
    }
    is UpdateState.Ready -> stringResource(R.string.b_update_subtitle_ready)
    is UpdateState.Failed -> state.message
    is UpdateState.UpToDate -> stringResource(R.string.b_update_subtitle_uptodate)
    is UpdateState.Checking -> stringResource(R.string.b_update_subtitle_checking)
    else -> stringResource(R.string.b_update_subtitle_idle)
}

@Composable
private fun releaseNotes(info: UpdateInfo): String {
    val cleaned = info.notes.lineSequence()
        .map { line ->
            line.trim()
                .trimStart('#')
                .trim()
                .replace("**", "")
                .replace("`", "")
        }
        .filter { it.isNotEmpty() }
        .filterNot { line ->
            line.startsWith("Download", ignoreCase = true) ||
                line.startsWith("SHA-256", ignoreCase = true) ||
                line.startsWith("APK Horizon", ignoreCase = true) ||
                line.startsWith("Android 8", ignoreCase = true)
        }
        .take(8)
        .joinToString("\n")
    return cleaned.ifBlank { stringResource(R.string.b_update_notes_fallback) }
}

@Composable
private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return stringResource(R.string.b_update_size_unknown)
    val megabytes = bytes / (1024.0 * 1024.0)
    return stringResource(R.string.b_size_mb, megabytes)
}
