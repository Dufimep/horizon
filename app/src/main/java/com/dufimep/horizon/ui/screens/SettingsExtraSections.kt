package com.dufimep.horizon.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.data.DownloadQuality
import com.dufimep.horizon.data.DownloadRepository
import com.dufimep.horizon.data.SyncRepository
import com.dufimep.horizon.data.lyrics.LyricsRepository
import com.dufimep.horizon.playback.EqualizerController
import com.dufimep.horizon.playback.PlaybackManager
import com.dufimep.horizon.settings.LyricsLanguage
import com.dufimep.horizon.settings.SettingsRepository
import com.dufimep.horizon.settings.SmartDownloadMode
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatBytes
import com.dufimep.horizon.ui.util.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun DownloadSettingsSection(
    settingsRepository: SettingsRepository,
    downloadRepository: DownloadRepository,
) {
    val quality by settingsRepository.downloadQuality.collectAsStateWithLifecycle(
        initialValue = DownloadQuality.SEIMBANG,
    )
    val smartMode by settingsRepository.smartDownloadMode.collectAsStateWithLifecycle(
        initialValue = SmartDownloadMode.OFF,
    )
    val wifiOnly by settingsRepository.downloadWifiOnly.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val limitMb by settingsRepository.downloadLimitMb.collectAsStateWithLifecycle(
        initialValue = SettingsRepository.DEFAULT_DOWNLOAD_LIMIT_MB,
    )
    val downloads by downloadRepository.downloads.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val usedBytes = downloads.sumOf { it.sizeBytes }
    val limitBytes = limitMb * 1024L * 1024L
    val usageFraction = if (limitBytes > 0L) {
        (usedBytes.toFloat() / limitBytes).coerceIn(0f, 1f)
    } else {
        0f
    }

    Spacer(Modifier.height(26.dp))
    SectionHeader(
        title = "Unduhan",
        subtitle = "Kualitas, unduhan cerdas, dan ruang penyimpanan",
    )
    Spacer(Modifier.height(12.dp))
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
        Column(Modifier.padding(vertical = 4.dp)) {
            ExtraRow(
                icon = Icons.Rounded.HighQuality,
                title = "Kualitas unduhan",
                subtitle = "${quality.label} · ${quality.description}",
            )
            ChoiceRow(
                options = DownloadQuality.entries.map { it.label to (it == quality) },
                onSelect = { index ->
                    scope.launch {
                        settingsRepository.setDownloadQuality(DownloadQuality.entries[index])
                    }
                },
            )
            Divider()

            ExtraRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Unduhan cerdas",
                subtitle = when (smartMode) {
                    SmartDownloadMode.OFF ->
                        "Mati · unduh manual lewat tombol di pemutar"
                    SmartDownloadMode.FAVORITES ->
                        "Otomatis menyimpan lagu favorit"
                    SmartDownloadMode.HISTORY ->
                        "Otomatis menyimpan lagu yang sering diputar"
                },
            )
            ChoiceRow(
                options = listOf(
                    "Mati" to (smartMode == SmartDownloadMode.OFF),
                    "Favorit" to (smartMode == SmartDownloadMode.FAVORITES),
                    "Riwayat" to (smartMode == SmartDownloadMode.HISTORY),
                ),
                onSelect = { index ->
                    val mode = when (index) {
                        1 -> SmartDownloadMode.FAVORITES
                        2 -> SmartDownloadMode.HISTORY
                        else -> SmartDownloadMode.OFF
                    }
                    scope.launch { settingsRepository.setSmartDownloadMode(mode) }
                },
            )
            Divider()

            ExtraToggleRow(
                icon = Icons.Rounded.Wifi,
                title = "Hanya lewat Wi-Fi",
                subtitle = "Hemat kuota saat mengunduh otomatis",
                checked = wifiOnly,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setDownloadWifiOnly(enabled) }
                },
            )
            Divider()

            ExtraRow(
                icon = Icons.Rounded.Storage,
                title = "Batas penyimpanan",
                subtitle = "${formatBytes(usedBytes)} dari ${formatBytes(limitBytes)} · " +
                    "${downloads.size} lagu",
            )
            Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                LinearProgressIndicator(
                    progress = { usageFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (usageFraction > 0.9f) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                )
            }
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                options = listOf("1 GB" to (limitMb == 1024L), "2 GB" to (limitMb == 2048L), "4 GB" to (limitMb == 4096L), "8 GB" to (limitMb == 8192L)),
                onSelect = { index ->
                    val value = listOf(1024L, 2048L, 4096L, 8192L)[index]
                    scope.launch { settingsRepository.setDownloadLimitMb(value) }
                },
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun LyricsSettingsSection(
    settingsRepository: SettingsRepository,
    lyricsRepository: LyricsRepository,
) {
    val language by settingsRepository.lyricsLanguage.collectAsStateWithLifecycle(
        initialValue = LyricsLanguage.ORIGINAL,
    )
    val showOriginal by settingsRepository.lyricsShowOriginal.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val romanize by settingsRepository.lyricsRomanize.collectAsStateWithLifecycle(
        initialValue = false,
    )
    val autoFetch by settingsRepository.lyricsAutoFetch.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Spacer(Modifier.height(26.dp))
    SectionHeader(
        title = "Lirik",
        subtitle = "Deteksi otomatis, terjemahan, dan bahasa",
    )
    Spacer(Modifier.height(12.dp))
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
        Column(Modifier.padding(vertical = 4.dp)) {
            ExtraRow(
                icon = Icons.Rounded.Lyrics,
                title = "Bahasa lirik",
                subtitle = if (language == LyricsLanguage.ORIGINAL) {
                    "Lirik asli tanpa terjemahan"
                } else {
                    "Terjemahkan otomatis ke ${language.label}"
                },
            )
            ChoiceRow(
                options = LyricsLanguage.entries.map { it.label to (it == language) },
                onSelect = { index ->
                    scope.launch {
                        settingsRepository.setLyricsLanguage(LyricsLanguage.entries[index])
                    }
                },
            )
            Divider()

            ExtraToggleRow(
                icon = Icons.Rounded.Translate,
                title = "Tampilkan teks asli",
                subtitle = "Tampilkan lirik asli bersama terjemahannya",
                checked = showOriginal,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setLyricsShowOriginal(enabled) }
                },
            )
            Divider()

            ExtraToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Romanisasi",
                subtitle = "Cara baca untuk lagu Jepang, Korea, dan Mandarin",
                checked = romanize,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setLyricsRomanize(enabled) }
                },
            )
            Divider()

            ExtraToggleRow(
                icon = Icons.Rounded.Cloud,
                title = "Deteksi otomatis",
                subtitle = "Cari lirik lagu berikutnya di latar belakang",
                checked = autoFetch,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setLyricsAutoFetch(enabled) }
                },
            )
            Divider()

            ExtraRow(
                icon = Icons.Rounded.RestartAlt,
                title = "Bersihkan cache lirik",
                subtitle = "Ambil ulang lirik dan terjemahan dari awal",
                onClick = {
                    lyricsRepository.clearCache()
                    Toast.makeText(
                        context,
                        "Cache lirik dibersihkan.",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = "Terjemahan mesin membutuhkan internet dan bisa kurang akurat. " +
            "Lirik dari NetEase dipakai saat LRCLIB tidak punya hasil.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
fun AudioSettingsSection(
    settingsRepository: SettingsRepository,
    playbackManager: PlaybackManager,
    equalizerController: EqualizerController,
) {
    val crossfade by settingsRepository.crossfadeSeconds.collectAsStateWithLifecycle(
        initialValue = 0,
    )
    val eqState by equalizerController.state.collectAsStateWithLifecycle()
    val sleepTimer by playbackManager.sleepRemaining.collectAsStateWithLifecycle()
    var showEqualizer by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }

    val sleepRemaining = sleepTimer

    Spacer(Modifier.height(26.dp))
    SectionHeader(
        title = "Audio",
        subtitle = "Equalizer, transisi lagu, dan timer tidur",
    )
    Spacer(Modifier.height(12.dp))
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
        Column(Modifier.padding(vertical = 4.dp)) {
            ExtraRow(
                icon = Icons.Rounded.GraphicEq,
                title = "Equalizer",
                subtitle = when {
                    !eqState.available -> "Tidak tersedia di perangkat ini"
                    eqState.enabled -> "Aktif · ${eqState.preset}"
                    else -> "Nonaktif · ${eqState.preset}"
                },
                onClick = { showEqualizer = true },
            )
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Timer,
                title = "Timer tidur",
                subtitle = sleepRemaining?.let {
                    "Berhenti dalam ${formatDuration(it)}"
                } ?: "Nonaktif · musik berhenti otomatis",
                onClick = { showSleep = true },
            )
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Equalizer,
                title = "Crossfade",
                subtitle = if (crossfade == 0) {
                    "Mati · perpindahan lagu langsung"
                } else {
                    "Fade $crossfade detik di awal dan akhir lagu"
                },
            )
            ChoiceRow(
                options = listOf("Mati" to (crossfade == 0), "3 dtk" to (crossfade == 3), "6 dtk" to (crossfade == 6), "12 dtk" to (crossfade == 12)),
                onSelect = { index ->
                    playbackManager.setCrossfadeSeconds(listOf(0, 3, 6, 12)[index])
                },
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showEqualizer) {
        EqualizerSheet(
            controller = equalizerController,
            onDismiss = { showEqualizer = false },
        )
    }

    if (showSleep) {
        SleepTimerSheet(
            remainingMs = sleepRemaining,
            onStart = { minutes ->
                playbackManager.startSleepTimer(minutes)
                showSleep = false
            },
            onCancel = {
                playbackManager.cancelSleepTimer()
                showSleep = false
            },
            onDismiss = { showSleep = false },
        )
    }
}

@Composable
fun AccountSyncSection(
    syncRepository: SyncRepository,
) {
    val state by syncRepository.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showProfile by remember { mutableStateOf(false) }
    var showWebdav by remember { mutableStateOf(false) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = syncRepository.backupTo(uri)
            toast(result.message)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = syncRepository.restoreFrom(uri)
            toast(result.message)
        }
    }

    val profileName = state.profile.name.ifBlank { "Akun Horizon" }
    val profileEmail = state.profile.email.ifBlank { "Profil lokal · ketuk untuk mengatur" }

    Spacer(Modifier.height(20.dp))
    ProfileHero(
        name = profileName,
        email = profileEmail,
        onClick = { showProfile = true },
    )

    Spacer(Modifier.height(18.dp))
    SectionHeader(
        title = "Akun & sinkronisasi",
        subtitle = "Profil lokal, cadangan, dan WebDAV",
    )
    Spacer(Modifier.height(12.dp))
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
        Column(Modifier.padding(vertical = 4.dp)) {
            ExtraRow(
                icon = Icons.Rounded.Person,
                title = "Profil",
                subtitle = profileName,
                onClick = { showProfile = true },
            )
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Cloud,
                title = "Sinkronisasi WebDAV",
                subtitle = when {
                    state.webdavUrl.isBlank() -> "Belum diatur · Nextcloud, Synology, dan lainnya"
                    state.syncing -> "Menyinkronkan…"
                    else -> state.webdavUrl
                },
                onClick = { showWebdav = true },
            )
            if (state.webdavUrl.isNotBlank()) {
                Divider()
                ExtraRow(
                    icon = Icons.Rounded.CloudSync,
                    title = "Sinkronkan sekarang",
                    subtitle = if (state.lastSyncAt > 0L) {
                        "Terakhir ${formatDateTime(state.lastSyncAt)}"
                    } else {
                        "Belum pernah disinkronkan"
                    },
                    onClick = {
                        scope.launch {
                            val result = syncRepository.syncNow()
                            toast(result.message)
                        }
                    },
                )
            }
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Backup,
                title = "Cadangkan ke berkas",
                subtitle = "Ekspor favorit, playlist, dan riwayat",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    backupLauncher.launch("horizon-backup-$stamp.json")
                },
            )
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Restore,
                title = "Pulihkan dari berkas",
                subtitle = "Gabungkan cadangan dengan data saat ini",
                onClick = {
                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
            )
            Divider()
            ExtraRow(
                icon = Icons.Rounded.Cloud,
                title = "Privasi",
                subtitle = "Horizon tidak meminta sandi YouTube. Semua data milikmu.",
            )
        }
    }

    if (state.message != null) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (state.error) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    },
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.error) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = syncRepository::clearMessage) {
                Text("Tutup")
            }
        }
    }

    if (showProfile) {
        ProfileDialog(
            initialName = state.profile.name,
            initialEmail = state.profile.email,
            onDismiss = { showProfile = false },
            onSave = { name, email ->
                syncRepository.saveProfile(name, email)
                showProfile = false
            },
        )
    }

    if (showWebdav) {
        WebdavDialog(
            initialUrl = state.webdavUrl,
            initialUser = state.webdavUser,
            hasPassword = state.hasPassword,
            onDismiss = { showWebdav = false },
            onSave = { url, user, password ->
                syncRepository.saveWebdav(url, user, password)
                showWebdav = false
            },
            onClear = {
                syncRepository.clearWebdav()
                showWebdav = false
            },
        )
    }
}

@Composable
private fun ProfileHero(
    name: String,
    email: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.linearGradient(HorizonGradients.Violet)),
        )
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.trim().take(1).uppercase().ifBlank { "H" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "LOKAL",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ProfileDialog(
    initialName: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil Horizon") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Profil ini tersimpan di perangkatmu dan dipakai untuk " +
                        "menandai cadangan. Tidak ada akun YouTube yang diminta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (opsional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, email) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun WebdavDialog(
    initialUrl: String,
    initialUser: String,
    hasPassword: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onClear: () -> Unit,
) {
    var url by remember { mutableStateOf(initialUrl) }
    var user by remember { mutableStateOf(initialUser) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sinkronisasi WebDAV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Masukkan alamat berkas cadangan di server WebDAV, misalnya " +
                        "Nextcloud. Horizon akan menggabungkan data lalu mengunggahnya. " +
                        "Kredensial disimpan hanya di perangkat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL berkas WebDAV") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Nama pengguna") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = {
                        Text(if (hasPassword) "Sandi (kosongkan untuk tetap)" else "Sandi")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(url, user, password) },
                enabled = url.isNotBlank(),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (initialUrl.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text("Matikan")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqualizerSheet(
    controller: EqualizerController,
    onDismiss: () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF17171F),
    ) {
        MaterialTheme(colorScheme = com.dufimep.horizon.ui.theme.HorizonDarkColors) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = com.dufimep.horizon.ui.theme.HorizonDarkColors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Equalizer",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = if (state.available) {
                                "Preset ${state.preset}"
                            } else {
                                "Tidak tersedia di perangkat ini"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = controller::setEnabled,
                        enabled = state.available,
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (!state.available) {
                    Text(
                        text = "Perangkat atau audio session ini tidak mendukung efek " +
                            "equalizer. Coba mulai pemutaran lalu buka kembali.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    return@Column
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EqualizerController.PRESETS.take(5).forEach { preset ->
                        ChoiceChip(
                            label = preset,
                            selected = state.preset == preset,
                            modifier = Modifier.weight(1f),
                            onClick = { controller.setPreset(preset) },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                state.bands.forEach { band ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatFrequency(band.freqHz),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(54.dp),
                        )
                        Slider(
                            value = band.levelDb,
                            onValueChange = { controller.setBandLevel(band.index, it) },
                            valueRange = state.minLevelDb..state.maxLevelDb,
                            modifier = Modifier.weight(1f),
                            enabled = state.enabled,
                        )
                        Text(
                            text = formatGain(band.levelDb),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(54.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = { controller.setPreset(EqualizerController.PRESET_NORMAL) },
                    ) {
                        Text("Datar")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Selesai")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepTimerSheet(
    remainingMs: Long?,
    onStart: (Int) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF17171F),
    ) {
        MaterialTheme(colorScheme = com.dufimep.horizon.ui.theme.HorizonDarkColors) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = com.dufimep.horizon.ui.theme.HorizonDarkColors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Timer tidur",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = remainingMs?.let {
                                "Berhenti dalam ${formatDuration(it)}"
                            } ?: "Musik berhenti otomatis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Pilih durasi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 30, 45, 60).forEach { minutes ->
                        ChoiceChip(
                            label = "$minutes mnt",
                            selected = false,
                            modifier = Modifier.weight(1f),
                            onClick = { onStart(minutes) },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (remainingMs != null) {
                        TextButton(onClick = onCancel) {
                            Text("Batalkan timer")
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, (label, selected) ->
            ChoiceChip(
                label = label,
                selected = selected,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            },
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun ExtraRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
) {
    val base = Modifier
        .fillMaxWidth()
        .let { modifier ->
            if (onClick != null) modifier.pressScale(onClick = onClick) else modifier
        }
        .padding(horizontal = 16.dp, vertical = 13.dp)

    Row(
        modifier = base,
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
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ExtraToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
    )
}

private fun formatFrequency(hz: Int): String = when {
    hz >= 1000 -> String.format(Locale.US, "%.1f kHz", hz / 1000f)
    else -> "$hz Hz"
}

private fun formatGain(db: Float): String = when {
    db > 0.05f -> String.format(Locale.US, "+%.1f dB", db)
    db < -0.05f -> String.format(Locale.US, "%.1f dB", db)
    else -> "0 dB"
}

private fun formatDateTime(value: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(value))
