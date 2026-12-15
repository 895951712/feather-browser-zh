package com.example.ui.components

import android.os.Build
import android.webkit.WebView
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.*
import com.example.R
import androidx.compose.ui.res.stringResource
import com.example.i18n.localizedString
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    searchEngine: SearchEngine,
    onSearchEngineChange: (SearchEngine) -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    useMaterialYou: Boolean,
    onToggleMaterialYou: (Boolean) -> Unit,
    newTabStyle: NewTabStyle,
    onNewTabStyleChange: (NewTabStyle) -> Unit,
    toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    onToolbarPositionChange: (ToolbarPosition) -> Unit = {},
    isWeatherEnabled: Boolean = true,
    onToggleWeather: (Boolean) -> Unit = {},
    isWeatherFahrenheit: Boolean = false,
    onToggleWeatherFahrenheit: (Boolean) -> Unit = {},
    isAdBlockEnabled: Boolean,
    onToggleAdBlock: (Boolean) -> Unit,
    blockThirdPartyCookies: Boolean,
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit,
    httpsMode: HttpsMode,
    onHttpsModeChange: (HttpsMode) -> Unit,
    enableBackgroundPlay: Boolean,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    downloadProvider: DownloadProvider,
    onDownloadProviderChange: (DownloadProvider) -> Unit,
    stripTrackingParams: Boolean = true,
    onToggleStripTrackingParams: (Boolean) -> Unit = {},
    sendPrivacySignals: Boolean = true,
    onToggleSendPrivacySignals: (Boolean) -> Unit = {},
    hideCookieBanners: Boolean = true,
    onToggleHideCookieBanners: (Boolean) -> Unit = {},
    pageTextZoom: Int = 100,
    onPageTextZoomChange: (Int) -> Unit = {},
    appLanguage: com.example.i18n.AppLanguage = com.example.i18n.AppLanguage.SYSTEM,
    onAppLanguageChange: (com.example.i18n.AppLanguage) -> Unit = {},
    onOpenRepository: () -> Unit = {},
    onExportBackup: suspend () -> String = { "" },
    onImportBackup: suspend (String) -> String = { "" },
    onBackupImported: () -> Unit = {},
    onOpenClearData: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val webViewInfo = remember {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pkg = WebView.getCurrentWebViewPackage()
                context.localizedString(
                    R.string.str_427156c0,
                    pkg?.packageName ?: "Android System WebView",
                    pkg?.versionName ?: context.localizedString(R.string.standard)
                )
            } else {
                "Android System WebView"
            }
        } catch (e: Exception) {
            "Android System WebView"
        }
    }

    val supportsMaterialYou = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    val backupScope = rememberCoroutineScope()
    val webDavPrefs = remember {
        context.getSharedPreferences(
            com.example.data.WebDavBackup.PREFS_NAME, android.content.Context.MODE_PRIVATE
        )
    }
    var webDavUrl by remember {
        mutableStateOf(webDavPrefs.getString(com.example.data.WebDavBackup.KEY_URL, "") ?: "")
    }
    var webDavUser by remember {
        mutableStateOf(webDavPrefs.getString(com.example.data.WebDavBackup.KEY_USER, "") ?: "")
    }
    var webDavPassword by remember {
        mutableStateOf(
            webDavPrefs.getString(com.example.data.WebDavBackup.KEY_PASSWORD, "") ?: ""
        )
    }
    var webDavBusy by remember { mutableStateOf(false) }
    fun saveWebDav() {
        webDavPrefs.edit()
            .putString(com.example.data.WebDavBackup.KEY_URL, webDavUrl.trim())
            .putString(com.example.data.WebDavBackup.KEY_USER, webDavUser.trim())
            .putString(com.example.data.WebDavBackup.KEY_PASSWORD, webDavPassword)
            .apply()
    }
    fun webDavToast(message: String) {
        android.widget.Toast.makeText(
            context, message, android.widget.Toast.LENGTH_LONG
        ).show()
    }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val exportBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                try {
                    val content = onExportBackup()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(content.toByteArray(Charsets.UTF_8))
                    }
                    val profiles = org.json.JSONObject(content)
                        .optJSONArray("profiles")?.length() ?: 0
                    val bookmarks = org.json.JSONObject(content)
                        .optJSONArray("bookmarks")?.length() ?: 0
                    android.widget.Toast.makeText(
                        context,
                        context.localizedString(R.string.backup_exported, profiles, bookmarks),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        context,
                        context.localizedString(R.string.backup_failed, e.localizedMessage ?: ""),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    val importBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                try {
                    pendingImport = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        context,
                        context.localizedString(R.string.backup_failed, e.localizedMessage ?: ""),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    if (pendingImport != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.import_backup_confirm_title)) },
            text = { Text(stringResource(R.string.import_backup_confirm_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    val content = pendingImport
                    pendingImport = null
                    if (content != null) {
                        backupScope.launch {
                            try {
                                val message = onImportBackup(content)
                                android.widget.Toast.makeText(
                                    context, message, android.widget.Toast.LENGTH_LONG
                                ).show()
                                onBackupImported()
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(
                                    context,
                                    context.localizedString(
                                        R.string.backup_failed, e.localizedMessage ?: ""
                                    ),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }) { Text(stringResource(R.string.restore)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_browser),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Section: APPEARANCE & THEME
            item(key = "appearance_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.appearance_theme),
                    icon = Icons.Default.Palette
                ) {
                    Text(
                        text = stringResource(R.string.language),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.language_description),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            com.example.i18n.AppLanguage.SYSTEM to R.string.language_follow_system,
                            com.example.i18n.AppLanguage.SIMPLIFIED_CHINESE to R.string.language_simplified_chinese,
                            com.example.i18n.AppLanguage.ENGLISH to R.string.language_english
                        ).forEach { (language, labelRes) ->
                            val isSelected = appLanguage == language
                            FilterChip(
                                selected = isSelected,
                                onClick = { if (!isSelected) onAppLanguageChange(language) },
                                shape = RoundedCornerShape(10.dp),
                                label = {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                    Text(
                        text = stringResource(R.string.theme_mode),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.choose_between_light_dark_or_amoled_true),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(AppThemeMode.SYSTEM, AppThemeMode.LIGHT).forEach { mode ->
                                val isSelected = themeMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = RoundedCornerShape(10.dp),
                                    label = {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (mode == AppThemeMode.SYSTEM) stringResource(R.string.system_default) else stringResource(R.string.light_theme),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(AppThemeMode.DARK, AppThemeMode.AMOLED).forEach { mode ->
                                val isSelected = themeMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = RoundedCornerShape(10.dp),
                                    label = {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (mode == AppThemeMode.DARK) stringResource(R.string.dark_theme) else stringResource(R.string.amoled_black),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (supportsMaterialYou) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.material_you_dynamic_colors),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.extracts_accent_tones_from_system_wallpaper),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = useMaterialYou,
                                onCheckedChange = onToggleMaterialYou
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                    )

                    Text(
                        text = stringResource(R.string.toolbar_position),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.choose_between_the_compact_floating_command_dock),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolbarPosition.entries.forEach { pos ->
                            val isSelected = toolbarPosition == pos
                            FilterChip(
                                selected = isSelected,
                                onClick = { onToolbarPositionChange(pos) },
                                shape = RoundedCornerShape(10.dp),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                label = {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(pos.displayNameRes),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.default_web_page_text_zoom),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.adjusts_text_scale_across_websites, pageTextZoom),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pageTextZoom != 100) {
                            TextButton(onClick = { onPageTextZoomChange(100) }) {
                                Text(stringResource(R.string.reset), fontSize = 12.sp)
                            }
                        }
                    }
                    Slider(
                        value = pageTextZoom.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 10f).toInt() * 10).coerceIn(50, 200)
                            onPageTextZoomChange(snapped)
                        },
                        valueRange = 50f..200f,
                        steps = 14
                    )
                }
            }

            // Section: NEW TAB PAGE
            item(key = "new_tab_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.new_tab_page),
                    icon = Icons.Default.Tab
                ) {
                    Text(
                        text = stringResource(R.string.layout_style),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.customize_the_look_and_density_of_the),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NewTabStyle.entries.forEach { style ->
                            FilterChip(
                                selected = newTabStyle == style,
                                onClick = { onNewTabStyleChange(style) },
                                label = { Text(stringResource(style.displayNameRes), fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )

                    // Weather on New Tab toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.local_weather_widget),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.shows_real_time_weather_on_home_screen),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isWeatherEnabled,
                            onCheckedChange = onToggleWeather
                        )
                    }

                    if (isWeatherEnabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.temperature_unit),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isWeatherFahrenheit) stringResource(R.string.displaying_in_fahrenheit_f) else stringResource(R.string.displaying_in_celsius_c),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilterChip(
                                selected = isWeatherFahrenheit,
                                onClick = { onToggleWeatherFahrenheit(!isWeatherFahrenheit) },
                                label = { Text(if (isWeatherFahrenheit) "°F" else "°C", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
            }

            // Section: SEARCH ENGINE
            item(key = "search_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.search_general),
                    icon = Icons.Default.Search
                ) {
                    Text(
                        text = stringResource(R.string.default_search_engine),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SearchEngine.entries.forEach { engine ->
                        val isSelected = searchEngine == engine
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSearchEngineChange(engine) }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSearchEngineChange(engine) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = engine.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Section: MEDIA & BACKGROUND PLAYBACK
            item(key = "media_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.media_background_playback),
                    icon = Icons.Default.PlayCircle
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.background_play_youtube_media),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.keep_audio_and_video_playing_when_switching),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enableBackgroundPlay,
                            onCheckedChange = onToggleBackgroundPlay
                        )
                    }
                }
            }

            // Section: DOWNLOADS & EXTERNAL TOOLS
            item(key = "downloads_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.downloads_external_tools),
                    icon = Icons.Default.Download
                ) {
                    Text(
                        text = stringResource(R.string.download_provider),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.choose_whether_to_download_files_using_the),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    DownloadProvider.entries.forEach { provider ->
                        val isSelected = downloadProvider == provider
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onDownloadProviderChange(provider) }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onDownloadProviderChange(provider) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = stringResource(provider.displayNameRes),
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(provider.descriptionRes),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section: PRIVACY & SECURITY
            item(key = "privacy_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.privacy_security),
                    icon = Icons.Default.Shield
                ) {
                    // Ad & Tracker Blocker
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ad_tracker_blocker),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.native_rule_engine_intercepts_ads_tracking_beacons),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isAdBlockEnabled,
                            onCheckedChange = onToggleAdBlock
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )

                    // 3rd-Party Cookies
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.block_3rd_party_cookies),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.prevents_cross_site_tracking_and_profiling),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    Switch(
                        checked = blockThirdPartyCookies,
                        onCheckedChange = onToggleBlockThirdPartyCookies
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                // Strip Tracking Parameters
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.strip_link_tracking_parameters),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.automatically_removes_utm_fbclid_gclid_msclkid_and),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = stripTrackingParams,
                        onCheckedChange = onToggleStripTrackingParams
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                // Global Privacy Control (GPC) & Do Not Track
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.global_privacy_control_gpc_dnt),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.sends_navigator_globalprivacycontrol_and_do_not_track),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = sendPrivacySignals,
                        onCheckedChange = onToggleSendPrivacySignals
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                // Cookie Consent Banner Auto-Decliner
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.hide_cookie_consent_popups),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.automatically_declines_non_essential_cookie_banners_onetrust),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hideCookieBanners,
                        onCheckedChange = onToggleHideCookieBanners
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                // HTTPS Enforcement
                    Text(
                        text = stringResource(R.string.https_enforcement),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            HttpsMode.PREFER_HTTPS to stringResource(R.string.prefer_https),
                            HttpsMode.HTTPS_ONLY to stringResource(R.string.https_only),
                            HttpsMode.NORMAL to stringResource(R.string.standard)
                        ).forEach { (mode, label) ->
                            val isSelected = httpsMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { onHttpsModeChange(mode) },
                                shape = RoundedCornerShape(10.dp),
                                label = {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )

                    // Clear data button
                    OutlinedButton(
                        onClick = onOpenClearData,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.clear_browsing_data_cache), fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Section: BACKUP & RESTORE
            item(key = "backup_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.backup_restore),
                    icon = Icons.Default.Backup
                ) {
                    Text(
                        text = stringResource(R.string.backup_restore_desc),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val stamp = java.text.SimpleDateFormat(
                                    "yyyyMMdd-HHmm", java.util.Locale.US
                                ).format(java.util.Date())
                                exportBackupLauncher.launch("feather-backup-$stamp.json")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.export_backup))
                        }
                        OutlinedButton(
                            onClick = {
                                importBackupLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.import_backup))
                        }
                    }
                }
            }

            // Section: WEBDAV SYNC
            item(key = "webdav_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.webdav_sync),
                    icon = Icons.Default.CloudSync
                ) {
                    Text(
                        text = stringResource(R.string.webdav_desc),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = webDavUrl,
                        onValueChange = { webDavUrl = it },
                        label = { Text(stringResource(R.string.webdav_url)) },
                        placeholder = { Text("https://dav.example.com/remote.php/dav/files/user/feather") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = webDavUser,
                            onValueChange = { webDavUser = it },
                            label = { Text(stringResource(R.string.webdav_user)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = webDavPassword,
                            onValueChange = { webDavPassword = it },
                            label = { Text(stringResource(R.string.webdav_password)) },
                            singleLine = true,
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            enabled = !webDavBusy,
                            onClick = {
                                if (webDavUrl.isBlank()) {
                                    webDavToast(
                                        context.localizedString(R.string.webdav_fill_first)
                                    )
                                } else {
                                    saveWebDav()
                                    webDavBusy = true
                                    backupScope.launch {
                                        try {
                                            com.example.data.WebDavBackup.upload(
                                                webDavUrl, webDavUser.trim(),
                                                webDavPassword, onExportBackup()
                                            )
                                            webDavToast(
                                                context.localizedString(R.string.webdav_uploaded)
                                            )
                                        } catch (e: Exception) {
                                            webDavToast(
                                                context.localizedString(
                                                    R.string.backup_failed,
                                                    e.localizedMessage ?: ""
                                                )
                                            )
                                        } finally {
                                            webDavBusy = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.webdav_upload))
                        }
                        OutlinedButton(
                            enabled = !webDavBusy,
                            onClick = {
                                if (webDavUrl.isBlank()) {
                                    webDavToast(
                                        context.localizedString(R.string.webdav_fill_first)
                                    )
                                } else {
                                    saveWebDav()
                                    webDavBusy = true
                                    backupScope.launch {
                                        try {
                                            pendingImport =
                                                com.example.data.WebDavBackup.download(
                                                    webDavUrl, webDavUser.trim(), webDavPassword
                                                )
                                        } catch (e: Exception) {
                                            webDavToast(
                                                context.localizedString(
                                                    R.string.backup_failed,
                                                    e.localizedMessage ?: ""
                                                )
                                            )
                                        } finally {
                                            webDavBusy = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.webdav_download))
                        }
                    }
                }
            }

            // Section: ABOUT & ENGINE
            item(key = "about_section") {
                GlassySettingsCard(
                    title = stringResource(R.string.about_engine),
                    icon = Icons.Default.Info
                ) {
                    Text(
                        text = stringResource(R.string.feather_browser),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.version_jetpack_compose_m3_multi_profile_identities, com.example.BuildConfig.VERSION_NAME),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.engine_info),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = webViewInfo,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenRepository)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.about_developer_source_code),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.aanneion_feather_browser_on_github),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = stringResource(R.string.open_github_repository),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Elevated Settings Card Container with solid surface, crisp borders, and soft ambient shadow for pristine light mode distinction.
 */
@Composable
private fun GlassySettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun ClearBrowsingDataDialog(
    activeProfileName: String = stringResource(R.string.active_profile),
    onConfirm: (
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearSiteData: Boolean,
        clearDownloads: Boolean,
        currentProfileOnly: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var clearSiteData by remember { mutableStateOf(true) }
    var clearDownloads by remember { mutableStateOf(false) }
    var currentProfileOnly by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clear_browsing_data), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.profile_scope),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentProfileOnly,
                        onClick = { currentProfileOnly = true },
                        label = { Text(activeProfileName, fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !currentProfileOnly,
                        onClick = { currentProfileOnly = false },
                        label = { Text(stringResource(R.string.all_profiles), fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.select_the_data_categories_you_would_like),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { clearHistory = !clearHistory }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = clearHistory, onCheckedChange = { clearHistory = it })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.browsing_history), fontSize = 14.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val next = !clearCookies
                            clearCookies = next
                            clearSiteData = next
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = clearCookies,
                        onCheckedChange = {
                            clearCookies = it
                            clearSiteData = it
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.cookies_site_storage), fontSize = 14.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { clearCache = !clearCache }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = clearCache, onCheckedChange = { clearCache = it })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.cached_images_files), fontSize = 14.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { clearDownloads = !clearDownloads }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = clearDownloads, onCheckedChange = { clearDownloads = it })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.downloads_offline_archives), fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        clearHistory,
                        clearCookies,
                        clearCache,
                        clearSiteData,
                        clearDownloads,
                        currentProfileOnly
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.clear_data))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
