package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.FingerprintPreset
import com.example.data.model.BrowserProfile
import com.example.privacy.ProfileProxyManager
import com.example.privacy.WebViewProfileManager
import com.example.R
import androidx.compose.ui.res.stringResource
import com.example.i18n.localizedString
import com.example.i18n.localizedIconName
import com.example.i18n.localizedProfileName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileManagerDialog(
    profiles: List<BrowserProfile>,
    currentProfileId: String,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (displayName: String, iconName: String, colorHex: String, fingerprintPreset: String) -> Unit,
    onUpdateProfile: (BrowserProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onClearProfileData: (String) -> Unit = {},
    onRotateFingerprintSeed: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var profileToEditFingerprint by remember { mutableStateOf<BrowserProfile?>(null) }
    var profileToDelete by remember { mutableStateOf<BrowserProfile?>(null) }
    val modalBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isolationSupported = remember { WebViewProfileManager.isSupported() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.browser_profiles_identities),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isolationSupported) {
                            stringResource(R.string.separate_cookies_site_storage_and_device_fingerprints)
                        } else {
                            stringResource(R.string.separate_history_and_bookmarks_webview_cookies_are)
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.new_label), fontSize = 13.sp)
                }
            }

            if (!isolationSupported) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.this_webview_version_does_not_support_isolated),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val isCurrent = profile.id == currentProfileId
                    val pColor = try {
                        Color(android.graphics.Color.parseColor(profile.colorHex))
                    } catch (e: Exception) {
                        MaterialTheme.colorScheme.primary
                    }
                    val preset = try {
                        FingerprintPreset.valueOf(profile.fingerprintPreset)
                    } catch (e: Exception) {
                        FingerprintPreset.DEFAULT
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) pColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isCurrent) 1.5.dp else 1.dp,
                            if (isCurrent) pColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectProfile(profile.id) }
                            .testTag("profile_item_${profile.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(pColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getProfileIcon(profile.iconName),
                                        contentDescription = null,
                                        tint = pColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = formatProfileName(localizedProfileName(profile.displayName)),
                                            fontSize = if (profile.displayName.length > 20) 13.5.sp else 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (profile.requireDeviceAuth) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = stringResource(R.string.protected_by_device_lock),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        if (isCurrent) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = pColor.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.active),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = pColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(context.localizedString(preset.displayNameRes))
                                            if (profile.proxyUrl.isNotBlank()) append(context.localizedString(R.string.proxy))
                                            if (profile.webRtcProtectionEnabled) append(context.localizedString(R.string.webrtc_shield))
                                            if (!profile.adBlockEnabled) append(context.localizedString(R.string.ad_block_off))
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Identity edit button
                                IconButton(
                                    onClick = { profileToEditFingerprint = profile },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = stringResource(R.string.edit_profile_fingerprint_and_privacy),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                if (profile.id != "default_personal") {
                                    IconButton(
                                        onClick = { profileToDelete = profile },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.delete_profile),
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.tap_the_fingerprint_icon_to_edit_the),
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Create Profile Dialog
    if (showCreateDialog) {
        CreateProfileDialog(
            onConfirm = { name, icon, color, preset ->
                onCreateProfile(name, icon, color, preset)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    // Edit Profile Identity / Fingerprint Dialog
    profileToEditFingerprint?.let { profile ->
        EditProfileFingerprintDialog(
            profile = profile,
            onConfirm = { updated ->
                onUpdateProfile(updated)
                profileToEditFingerprint = null
            },
            onClearData = {
                onClearProfileData(profile.id)
            },
            onRotateFingerprintSeed = onRotateFingerprintSeed?.let { rotate ->
                { rotate(profile.id) }
            },
            onDismiss = { profileToEditFingerprint = null }
        )
    }

    // Delete Confirmation Dialog
    if (profileToDelete != null) {
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text(stringResource(R.string.delete_profile_cf2343)) },
            text = {
                Text(
                    if (isolationSupported) {
                        stringResource(R.string.deleting_permanently_erases_its_tabs_history_bookmarks_4dc14a, localizedProfileName(profileToDelete?.displayName ?: ""))
                    } else {
                        stringResource(R.string.deleting_permanently_erases_its_tabs_history_bookmarks, localizedProfileName(profileToDelete?.displayName ?: ""))
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        profileToDelete?.let { onDeleteProfile(it.id) }
                        profileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete_data_profile))
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
fun EditProfileFingerprintDialog(
    profile: BrowserProfile,
    onConfirm: (BrowserProfile) -> Unit,
    onClearData: (() -> Unit)? = null,
    onRotateFingerprintSeed: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var displayName by remember { mutableStateOf(profile.displayName) }
    var customUserAgent by remember { mutableStateOf(profile.customUserAgent) }
    var selectedPreset by remember {
        mutableStateOf(
            try {
                FingerprintPreset.valueOf(profile.fingerprintPreset)
            } catch (e: Exception) {
                FingerprintPreset.DEFAULT
            }
        )
    }
    var adBlockEnabled by remember { mutableStateOf(profile.adBlockEnabled) }
    var blockThirdPartyCookies by remember { mutableStateOf(profile.blockThirdPartyCookies) }
    var backgroundPlayEnabled by remember { mutableStateOf(profile.backgroundPlayEnabled) }
    var webRtcProtectionEnabled by remember { mutableStateOf(profile.webRtcProtectionEnabled) }
    var proxyUrl by remember { mutableStateOf(profile.proxyUrl) }
    var requireDeviceAuth by remember { mutableStateOf(profile.requireDeviceAuth) }
    var currentSeed by remember(profile.fingerprintSeed) { mutableStateOf(profile.fingerprintSeed) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val isolationSupported = remember { WebViewProfileManager.isSupported() }
    val proxySupported = remember { ProfileProxyManager.isWebViewProxySupported() }
    val isDeviceSecure = remember {
        try {
            val km = context.getSystemService(android.content.Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            km?.isDeviceSecure == true
        } catch (_: Throwable) {
            false
        }
    }
    val isProxyValid = remember(proxyUrl) { ProfileProxyManager.isValidOrBlank(proxyUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.edit_profile), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        if (it.length <= 32) {
                            displayName = it.replace("\\s+".toRegex(), " ")
                        }
                    },
                    label = { Text(stringResource(R.string.profile_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = customUserAgent,
                    onValueChange = { if (it.length <= 512) customUserAgent = it },
                    label = { Text(stringResource(R.string.custom_user_agent_optional)) },
                    placeholder = { Text(stringResource(R.string.leave_empty_to_use_the_preset)) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    supportingText = {
                        Text(
                            stringResource(R.string.only_change_this_if_a_site_needs),
                            fontSize = 10.5.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(stringResource(R.string.privacy_defaults), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.these_apply_to_this_profile_s_tabs),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ad_blocking), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.block_ads_and_trackers_in_this_profile),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = adBlockEnabled,
                        onCheckedChange = { adBlockEnabled = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.block_third_party_cookies), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.stop_cross_site_cookie_tracking),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = blockThirdPartyCookies,
                        onCheckedChange = { blockThirdPartyCookies = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.background_playback), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.keep_audio_video_playing_when_this_tab),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = backgroundPlayEnabled,
                        onCheckedChange = { backgroundPlayEnabled = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.webrtc_ip_leak_shield), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.block_stun_local_public_ip_discovery_across),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = webRtcProtectionEnabled,
                        onCheckedChange = { webRtcProtectionEnabled = it }
                    )
                }

                if (profile.id != "default_personal") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.lock_profile_with_device_pin_biometric), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(
                                if (isDeviceSecure) {
                                    stringResource(R.string.require_android_screen_lock_credential_before_opening)
                                } else {
                                    stringResource(R.string.set_a_screen_lock_pin_fingerprint_in)
                                },
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = requireDeviceAuth,
                            enabled = isDeviceSecure || requireDeviceAuth,
                            onCheckedChange = { requireDeviceAuth = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = proxyUrl,
                    onValueChange = { if (it.length <= 256) proxyUrl = it },
                    label = { Text(stringResource(R.string.per_profile_proxy_optional)) },
                    placeholder = { Text(stringResource(R.string.socks5_127_0_0_1_9050_or)) },
                    singleLine = true,
                    isError = !isProxyValid,
                    shape = RoundedCornerShape(12.dp),
                    supportingText = {
                        Text(
                            text = when {
                                !isProxyValid -> stringResource(R.string.enter_a_valid_proxy_e_g_socks5)
                                !proxySupported -> stringResource(R.string.note_webview_proxy_override_is_not_supported)
                                else -> stringResource(R.string.routes_this_profile_s_traffic_dns_through)
                            },
                            fontSize = 10.5.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Tor/Orbot preset chip + Rotate Hardware Seed button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { proxyUrl = "socks5://127.0.0.1:9050" },
                        label = { Text(stringResource(R.string.orbot_tor_9050), fontSize = 11.sp) }
                    )
                    if (proxyUrl.isNotBlank()) {
                        AssistChip(
                            onClick = { proxyUrl = "" },
                            label = { Text(stringResource(R.string.direct), fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.isolated_hardware_seed),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.canvas_webgl_audio_id, java.lang.Long.toUnsignedString(currentSeed, 16).takeLast(8).uppercase()),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                var next = java.security.SecureRandom().nextLong()
                                while (next == 0L) next = java.security.SecureRandom().nextLong()
                                currentSeed = next
                                onRotateFingerprintSeed?.invoke()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.rotate), fontSize = 11.5.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(stringResource(R.string.browser_fingerprint_identity_c2bc7a), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.choose_the_device_identity_presented_to_websites),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FingerprintPreset.entries.forEach { preset ->
                        val isSelected = selectedPreset == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedPreset = preset }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedPreset = preset },
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(preset.displayNameRes),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(preset.descriptionRes),
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (onClearData != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!isolationSupported) {
                        Text(
                            stringResource(R.string.cookie_isolation_needs_a_newer_android_system),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    TextButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.clear_cookies_site_data_for_this_profile))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        profile.copy(
                            displayName = displayName.trim().ifBlank { profile.displayName },
                            customUserAgent = customUserAgent.trim(),
                            fingerprintPreset = selectedPreset.name,
                            adBlockEnabled = adBlockEnabled,
                            blockThirdPartyCookies = blockThirdPartyCookies,
                            backgroundPlayEnabled = backgroundPlayEnabled,
                            fingerprintSeed = currentSeed,
                            webRtcProtectionEnabled = webRtcProtectionEnabled,
                            proxyUrl = proxyUrl.trim(),
                            requireDeviceAuth = requireDeviceAuth
                        )
                    )
                },
                enabled = displayName.isNotBlank() && isProxyValid
            ) {
                Text(stringResource(R.string.save_profile))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showClearConfirm && onClearData != null) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.clear_site_data)) },
            text = {
                Text(
stringResource(R.string.this_removes_cookies_and_site_storage_for, localizedProfileName(profile.displayName))
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.clear_data_4c2797))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
fun CreateProfileDialog(
    onConfirm: (name: String, icon: String, colorHex: String, preset: String) -> Unit,
    onDismiss: () -> Unit
) {
    var profileName by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("person") }
    var selectedColor by remember { mutableStateOf("#3B82F6") }
    var selectedPreset by remember { mutableStateOf(FingerprintPreset.DEFAULT) }

    val iconOptions = listOf(
        "person" to Icons.Default.Person,
        "work" to Icons.Default.Work,
        "school" to Icons.Default.School,
        "science" to Icons.Default.Science,
        "shopping" to Icons.Default.ShoppingCart,
        "globe" to Icons.Default.Public,
        "star" to Icons.Default.Star,
        "code" to Icons.Default.Code
    )

    val colorOptions = listOf(
        "#3B82F6", // Blue
        "#10B981", // Emerald
        "#8B5CF6", // Purple
        "#F59E0B", // Amber
        "#EC4899", // Pink
        "#06B6D4", // Cyan
        "#EF4444"  // Rose
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_new_profile)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = {
                        if (it.length <= 32) {
                            profileName = it.replace("\\s+".toRegex(), " ")
                        }
                    },
                    label = { Text(stringResource(R.string.profile_name)) },
                    placeholder = { Text(stringResource(R.string.e_g_dev_travel_banking)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    supportingText = {
                        Text(
                            text = "${profileName.length}/32",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(stringResource(R.string.profile_icon), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(iconOptions) { (name, icon) ->
                        val isSelected = selectedIcon == name
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { selectedIcon = name }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = localizedIconName(name),
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(stringResource(R.string.theme_color), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(colorOptions) { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(stringResource(R.string.browser_fingerprint_identity), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FingerprintPreset.entries.forEach { preset ->
                        val isSelected = selectedPreset == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPreset = preset }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedPreset = preset },
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(preset.displayNameRes),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(preset.descriptionRes),
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (profileName.isNotBlank()) {
                        onConfirm(profileName.trim(), selectedIcon, selectedColor, selectedPreset.name)
                    }
                },
                enabled = profileName.isNotBlank()
            ) {
                Text(stringResource(R.string.create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * Auto-formats profile display names to keep them clean and prevent excessive vertical wrapping.
 */
private fun formatProfileName(raw: String): String {
    val cleaned = raw.trim().replace("\\s+".toRegex(), " ")
    return if (cleaned.length > 24) {
        cleaned.take(22).trimEnd() + "…"
    } else {
        cleaned
    }
}

