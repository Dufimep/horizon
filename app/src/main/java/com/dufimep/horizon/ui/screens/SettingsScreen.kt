package com.dufimep.horizon.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.BuildConfig
import com.dufimep.horizon.R
import com.dufimep.horizon.data.DownloadRepository
import com.dufimep.horizon.data.SyncRepository
import com.dufimep.horizon.data.lyrics.LyricsRepository
import com.dufimep.horizon.playback.EqualizerController
import com.dufimep.horizon.playback.PlaybackManager
import com.dufimep.horizon.settings.AppAccent
import com.dufimep.horizon.settings.AppFont
import com.dufimep.horizon.settings.AppLanguage
import com.dufimep.horizon.settings.AppTextSize
import com.dufimep.horizon.settings.SettingsRepository
import com.dufimep.horizon.settings.ThemeMode
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.UpdateSection
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.update.InstallResult
import com.dufimep.horizon.update.UpdateRepository
import kotlinx.coroutines.launch

private const val REPO_URL = "https://github.com/Dufimep/horizon"

@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    playbackManager: PlaybackManager,
    updateRepository: UpdateRepository,
    downloadRepository: DownloadRepository,
    syncRepository: SyncRepository,
    equalizerController: EqualizerController,
    lyricsRepository: LyricsRepository,
) {
    val themeMode by settingsRepository.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val appFont by settingsRepository.appFont.collectAsState(initial = AppFont.JAKARTA)
    val appTextSize by settingsRepository.appTextSize.collectAsState(initial = AppTextSize.NORMAL)
    val appAccent by settingsRepository.appAccent.collectAsState(initial = AppAccent.VIOLET)
    val appLanguage by settingsRepository.appLanguage.collectAsState(initial = AppLanguage.SYSTEM)
    val autoRadio by settingsRepository.autoRadio.collectAsState(initial = true)
    val autoUpdate by settingsRepository.autoUpdateCheck.collectAsState(initial = true)
    val updateState by updateRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }

    fun openLink(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(
            colors = HorizonGradients.Rose,
            intensity = 0.6f,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.b_settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.b_settings_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                AccountSyncSection(syncRepository = syncRepository)
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_appearance_title),
                    subtitle = stringResource(R.string.b_settings_appearance_subtitle),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        ThemeTile(
                            mode = mode,
                            selected = themeMode == mode,
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { settingsRepository.setThemeMode(mode) } },
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_custom_title),
                    subtitle = stringResource(R.string.b_settings_custom_subtitle),
                )
                Spacer(Modifier.height(12.dp))
                AppearanceSection(
                    appFont = appFont,
                    appTextSize = appTextSize,
                    appAccent = appAccent,
                    onFontChange = { scope.launch { settingsRepository.setAppFont(it) } },
                    onTextSizeChange = { scope.launch { settingsRepository.setAppTextSize(it) } },
                    onAccentChange = { scope.launch { settingsRepository.setAppAccent(it) } },
                )
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_playback_title),
                    subtitle = stringResource(R.string.b_settings_playback_subtitle),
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
                    ToggleRow(
                        icon = Icons.Rounded.Radio,
                        title = stringResource(R.string.b_settings_auto_radio),
                        subtitle = stringResource(R.string.b_settings_auto_radio_subtitle),
                        checked = autoRadio,
                        onCheckedChange = playbackManager::setAutoplay,
                    )
                }
            }

            item {
                LyricsSettingsSection(
                    settingsRepository = settingsRepository,
                    lyricsRepository = lyricsRepository,
                )
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_language_title),
                    subtitle = stringResource(R.string.b_settings_language_subtitle),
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
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { language ->
                                AppearanceChip(
                                    label = appLanguageLabel(language),
                                    selected = appLanguage == language,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch {
                                            settingsRepository.setAppLanguage(language)
                                        }
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.b_settings_language_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            item {
                DownloadSettingsSection(
                    settingsRepository = settingsRepository,
                    downloadRepository = downloadRepository,
                )
            }

            item {
                AudioSettingsSection(
                    settingsRepository = settingsRepository,
                    playbackManager = playbackManager,
                    equalizerController = equalizerController,
                )
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_update_title),
                    subtitle = stringResource(R.string.b_settings_update_subtitle),
                )
                Spacer(Modifier.height(12.dp))
                UpdateSection(
                    state = updateState,
                    currentVersion = BuildConfig.VERSION_NAME,
                    autoCheck = autoUpdate,
                    onAutoCheckChange = { enabled ->
                        scope.launch { settingsRepository.setAutoUpdateCheck(enabled) }
                    },
                    onCheck = updateRepository::checkNow,
                    onDownload = updateRepository::download,
                    onInstall = {
                        when (updateRepository.install()) {
                            InstallResult.STARTED -> Unit
                            InstallResult.NEEDS_PERMISSION -> Toast.makeText(
                                context,
                                context.getString(R.string.b_settings_update_permission_toast),
                                Toast.LENGTH_LONG,
                            ).show()
                            InstallResult.FAILED -> Toast.makeText(
                                context,
                                context.getString(R.string.b_settings_installer_error_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onSkip = updateRepository::skipCurrentVersion,
                )
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_music_source_title),
                    subtitle = stringResource(R.string.b_settings_music_source_subtitle),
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
                    Column {
                        InfoRow(
                            icon = Icons.Rounded.MusicNote,
                            title = stringResource(R.string.b_settings_catalog_online),
                            subtitle = stringResource(R.string.b_settings_catalog_online_subtitle),
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                        )
                        InfoRow(
                            icon = Icons.Rounded.Code,
                            title = "NewPipeExtractor",
                            subtitle = stringResource(R.string.b_settings_audio_extraction_subtitle),
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(R.string.b_settings_about_title),
                    subtitle = stringResource(R.string.b_settings_about_subtitle),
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
                    Column {
                        SettingsRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.b_settings_version_title),
                            subtitle = stringResource(
                                R.string.b_settings_version_value,
                                BuildConfig.VERSION_NAME,
                            ),
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                        )
                        SettingsRow(
                            icon = Icons.Rounded.OpenInNew,
                            title = stringResource(R.string.b_settings_github),
                            subtitle = "Dufimep/horizon",
                            onClick = { openLink(REPO_URL) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                        )
                        SettingsRow(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.b_settings_licenses),
                            subtitle = stringResource(R.string.b_settings_licenses_summary),
                            onClick = { showLicenses = true },
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.b_settings_footer_love),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.b_settings_footer_independent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
            }
        }
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text(stringResource(R.string.b_settings_licenses)) },
            text = {
                Text(
                    text = stringResource(R.string.b_settings_licenses_body),
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) {
                    Text(stringResource(R.string.b_close))
                }
            },
        )
    }
}

@Composable
private fun ProfileCard() {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.linearGradient(HorizonGradients.Violet)),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.13f),
                radius = size.width * 0.38f,
                center = Offset(size.width * 0.96f, size.height * 0.02f),
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.07f),
                radius = size.width * 0.3f,
                center = Offset(size.width * 0.06f, size.height * 1.05f),
            )
        }

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_logo_mark),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = "Horizon",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.b_settings_profile_version,
                        BuildConfig.VERSION_NAME,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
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
                    text = stringResource(R.string.b_badge_open_source),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ThemeTile(
    mode: ThemeMode,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val label = themeModeLabel(mode)
    val icon = when (mode) {
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                },
                shape = shape,
            )
            .pressScale(onClick = onClick)
            .padding(9.dp),
    ) {
        ThemePreview(mode = mode)

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemePreview(mode: ThemeMode) {
    val background = when (mode) {
        ThemeMode.SYSTEM -> Brush.horizontalGradient(listOf(Color(0xFFFBF8FF), Color(0xFF101015)))
        ThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFFBF8FF), Color(0xFFF1EDFB)))
        ThemeMode.DARK -> Brush.linearGradient(listOf(Color(0xFF1D1D26), Color(0xFF101015)))
    }
    val barColor = when (mode) {
        ThemeMode.SYSTEM -> Color(0xFF7C6CFF)
        ThemeMode.LIGHT -> Color(0xFF5B4FE8)
        ThemeMode.DARK -> Color(0xFFC5C0FF)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor),
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor.copy(alpha = 0.4f)),
            )
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {    Row(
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
    }
}

@Composable
private fun SettingsRow(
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
        .padding(horizontal = 16.dp, vertical = 14.dp)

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
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AppearanceSection(
    appFont: AppFont,
    appTextSize: AppTextSize,
    appAccent: AppAccent,
    onFontChange: (AppFont) -> Unit,
    onTextSizeChange: (AppTextSize) -> Unit,
    onAccentChange: (AppAccent) -> Unit,
) {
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            AppearanceLabel(
                icon = Icons.Rounded.TextFields,
                text = stringResource(R.string.b_settings_font_label),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppFont.entries.forEach { font ->
                    AppearanceChip(
                        label = appFontLabel(font),
                        selected = appFont == font,
                        modifier = Modifier.weight(1f),
                        onClick = { onFontChange(font) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AppearanceLabel(
                icon = Icons.Rounded.FormatSize,
                text = stringResource(R.string.b_settings_text_size_label),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextSize.entries.forEach { size ->
                    AppearanceChip(
                        label = appTextSizeLabel(size),
                        selected = appTextSize == size,
                        modifier = Modifier.weight(1f),
                        onClick = { onTextSizeChange(size) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AppearanceLabel(
                icon = Icons.Rounded.Palette,
                text = stringResource(R.string.b_settings_accent_label),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppAccent.entries.forEach { accent ->
                    AccentSwatch(
                        accent = accent,
                        selected = appAccent == accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onAccentChange(accent) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceLabel(
    icon: ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AppearanceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            )
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                },
                shape = shape,
            )
            .pressScale(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccentSwatch(
    accent: AppAccent,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pressScale(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    },
                    shape = CircleShape,
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(Color(accent.lightPrimary)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = appAccentLabel(accent),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 0.sp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun appLanguageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.b_language_system)
    AppLanguage.INDONESIAN -> stringResource(R.string.b_language_indonesian)
    AppLanguage.ENGLISH -> stringResource(R.string.b_language_english)
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.b_theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.b_theme_light)
    ThemeMode.DARK -> stringResource(R.string.b_theme_dark)
}

@Composable
private fun appFontLabel(font: AppFont): String = when (font) {
    AppFont.JAKARTA -> stringResource(R.string.b_font_jakarta)
    AppFont.SANS -> stringResource(R.string.b_font_sans)
    AppFont.SERIF -> stringResource(R.string.b_font_serif)
    AppFont.MONO -> stringResource(R.string.b_font_mono)
}

@Composable
private fun appTextSizeLabel(size: AppTextSize): String = when (size) {
    AppTextSize.SMALL -> stringResource(R.string.b_text_size_small)
    AppTextSize.NORMAL -> stringResource(R.string.b_text_size_normal)
    AppTextSize.LARGE -> stringResource(R.string.b_text_size_large)
    AppTextSize.EXTRA -> stringResource(R.string.b_text_size_extra)
}

@Composable
private fun appAccentLabel(accent: AppAccent): String = when (accent) {
    AppAccent.VIOLET -> stringResource(R.string.b_accent_violet)
    AppAccent.OCEAN -> stringResource(R.string.b_accent_ocean)
    AppAccent.SUNSET -> stringResource(R.string.b_accent_sunset)
    AppAccent.MINT -> stringResource(R.string.b_accent_mint)
    AppAccent.ROSE -> stringResource(R.string.b_accent_rose)
}
