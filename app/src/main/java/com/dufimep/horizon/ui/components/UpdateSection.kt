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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dufimep.horizon.update.UpdateInfo
import com.dufimep.horizon.update.UpdateState
import java.util.Locale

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
                        text = "Periksa otomatis",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Sekali sehari saat Horizon dibuka.",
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
            title = { Text("Horizon v${info.versionName} tersedia") },
            text = {
                Column {
                    Text(
                        text = releaseNotes(info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Ukuran ${formatSize(info.sizeBytes)} · versi sekarang v$currentVersion",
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
                    Text("Unduh & pasang")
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
                        Text("Nanti")
                    }
                    TextButton(
                        onClick = {
                            dismissedVersion = info.versionName
                            dialogVersion = ""
                            onSkip()
                        },
                    ) {
                        Text(
                            text = "Lewati versi ini",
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
            Text("Unduh")
        }

        is UpdateState.Ready -> Button(
            onClick = onInstall,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        ) {
            Text("Pasang")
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
            Text(if (state is UpdateState.Failed) "Coba lagi" else "Periksa")
        }
    }
}

private fun statusTitle(state: UpdateState, currentVersion: String): String = when (state) {
    is UpdateState.Available -> "v${state.info.versionName} tersedia"
    is UpdateState.Downloading -> "Mengunduh v${state.info.versionName}"
    is UpdateState.Ready -> "v${state.info.versionName} siap dipasang"
    is UpdateState.Failed -> "Pembaruan gagal"
    is UpdateState.UpToDate -> "Horizon v$currentVersion"
    is UpdateState.Checking -> "Memeriksa pembaruan…"
    else -> "Horizon v$currentVersion"
}

private fun statusSubtitle(state: UpdateState): String = when (state) {
    is UpdateState.Available ->
        "${formatSize(state.info.sizeBytes)} · ketuk Unduh untuk memperbarui"
    is UpdateState.Downloading -> {
        val percent = state.progress?.let { "${(it * 100).toInt()}% · " }.orEmpty()
        "$percent${formatSize(state.downloaded)} dari ${formatSize(state.total)}"
    }
    is UpdateState.Ready -> "Ketuk Pasang, lalu setujui di layar Android."
    is UpdateState.Failed -> state.message
    is UpdateState.UpToDate -> "Versi terbaru sudah terpasang."
    is UpdateState.Checking -> "Menghubungi GitHub Releases."
    else -> "Unduh versi terbaru langsung dari dalam aplikasi."
}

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
    return cleaned.ifBlank { "Perbaikan dan peningkatan terbaru dari Horizon." }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "ukuran tidak diketahui"
    val megabytes = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", megabytes)
}
