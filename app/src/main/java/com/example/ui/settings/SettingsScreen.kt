package com.example.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsPhone
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.permissions.RuntimePermissionSnapshot
import com.example.domain.model.PhonixThemeMode
import com.example.domain.model.UserPreferences
import com.example.telecom.DefaultDialerStatus
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.incoming.labelRes
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    defaultDialerStatus: DefaultDialerStatus,
    permissions: RuntimePermissionSnapshot,
    canUseFullScreenIntent: Boolean,
    detectedSimCount: Int,
    onBack: () -> Unit,
    onOpenThemeSelection: () -> Unit,
    onOpenSimSelection: () -> Unit,
    onOpenCallScreenPreview: () -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onOpenAppPermissionsSettings: () -> Unit,
    onOpenRestoreDefaultDialerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenSystemCallingSettings: () -> Unit,
    onClearLocalPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showClearConfirm by remember { mutableStateOf(false) }

    val themeName = stringResource(
        id = if (preferences.themeMode == PhonixThemeMode.MIDNIGHT_AMBER) {
            R.string.theme_midnight_name
        } else {
            R.string.theme_crystal_name
        },
    )
    val callStyleName = stringResource(id = preferences.callPresentationStyle.labelRes())
    val onLabel = stringResource(id = R.string.permission_state_on)
    val offLabel = stringResource(id = R.string.permission_state_off)

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.settings_title),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_phonix_logo),
                            contentDescription = stringResource(id = R.string.cd_phonix_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, phonixColors.glassBorder, RoundedCornerShape(14.dp)),
                        )
                        Column {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.app_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Appearance & Dialing
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.settings_section_appearance))
                Spacer(modifier = Modifier.height(8.dp))
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(id = R.string.settings_theme_title),
                        subtitle = stringResource(
                            id = R.string.settings_theme_subtitle,
                            themeName,
                            callStyleName,
                        ),
                        testTag = "settings_theme_row",
                        onClick = onOpenThemeSelection,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.SimCard,
                        title = stringResource(id = R.string.settings_sim_title),
                        subtitle = if (detectedSimCount > 0) {
                            stringResource(id = R.string.settings_sim_subtitle_count, detectedSimCount)
                        } else {
                            stringResource(id = R.string.settings_sim_subtitle_none)
                        },
                        testTag = "settings_sim_row",
                        onClick = onOpenSimSelection,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                            .clickable(role = Role.Switch) {
                                onHapticToggle(!preferences.hapticDialpadEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("settings_haptics_row"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = phonixColors.amberGlow,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.settings_haptics_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(id = R.string.settings_haptics_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preferences.hapticDialpadEnabled,
                            onCheckedChange = onHapticToggle,
                            modifier = Modifier.testTag("settings_haptics_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = phonixColors.amberGlow,
                            ),
                        )
                    }
                }
            }

            // PHONIX UI Studio -> Call Screen Preview
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.settings_section_ui_studio))
                Spacer(modifier = Modifier.height(8.dp))
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    SettingsNavigationRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(id = R.string.settings_call_preview_title),
                        subtitle = stringResource(id = R.string.settings_call_preview_subtitle),
                        testTag = "settings_call_preview_row",
                        onClick = onOpenCallScreenPreview,
                    )
                }
            }

            // Default Dialer, Lock-Screen Calls, Notifications & Permissions
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.settings_section_system))
                Spacer(modifier = Modifier.height(8.dp))
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    val dialerStatusSubtitle = when {
                        defaultDialerStatus.isDefaultDialer -> stringResource(id = R.string.settings_default_dialer_active)
                        !defaultDialerStatus.isRoleSupported -> stringResource(id = R.string.settings_default_dialer_unsupported)
                        else -> stringResource(id = R.string.settings_default_dialer_inactive)
                    }
                    SettingsNavigationRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        title = stringResource(id = R.string.settings_default_dialer_title),
                        subtitle = dialerStatusSubtitle,
                        testTag = "settings_default_dialer_row",
                        onClick = onRequestDefaultDialer,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = stringResource(id = R.string.settings_notifications_title),
                        subtitle = stringResource(
                            id = if (permissions.postNotificationsGranted) {
                                R.string.settings_notifications_allowed
                            } else {
                                R.string.settings_notifications_denied
                            },
                        ),
                        testTag = "settings_notifications_row",
                        onClick = onRequestNotificationPermission,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.ScreenLockPortrait,
                        title = stringResource(id = R.string.settings_fullscreen_title),
                        subtitle = stringResource(
                            id = if (canUseFullScreenIntent) {
                                R.string.settings_fullscreen_allowed
                            } else {
                                R.string.settings_fullscreen_denied
                            },
                        ),
                        testTag = "settings_fullscreen_row",
                        onClick = onOpenFullScreenIntentSettings,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Security,
                        title = stringResource(id = R.string.settings_permissions_title),
                        subtitle = stringResource(
                            id = R.string.settings_permissions_summary,
                            if (permissions.callPhoneGranted) onLabel else offLabel,
                            if (permissions.readContactsGranted) onLabel else offLabel,
                            if (permissions.readCallLogGranted) onLabel else offLabel,
                            if (permissions.readPhoneStateGranted) onLabel else offLabel,
                        ),
                        testTag = "settings_permissions_row",
                        onClick = onOpenAppPermissionsSettings,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.SwapHoriz,
                        title = stringResource(id = R.string.settings_restore_title),
                        subtitle = stringResource(id = R.string.settings_restore_body),
                        testTag = "settings_restore_dialer_row",
                        onClick = onOpenRestoreDefaultDialerSettings,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.AccessibilityNew,
                        title = stringResource(id = R.string.settings_accessibility_title),
                        subtitle = stringResource(id = R.string.settings_accessibility_subtitle),
                        testTag = "settings_accessibility_row",
                        onClick = onOpenAccessibilitySettings,
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.SettingsPhone,
                        title = stringResource(id = R.string.settings_system_calling_title),
                        subtitle = stringResource(id = R.string.settings_system_calling_subtitle),
                        testTag = "settings_carrier_calling_row",
                        onClick = onOpenSystemCallingSettings,
                    )
                }
            }

            // Privacy, Data & About
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.settings_section_privacy))
                Spacer(modifier = Modifier.height(8.dp))
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    SettingsNavigationRow(
                        icon = Icons.Outlined.DeleteSweep,
                        title = stringResource(id = R.string.settings_clear_data_title),
                        subtitle = stringResource(id = R.string.settings_clear_data_subtitle),
                        testTag = "settings_clear_data_row",
                        onClick = { showClearConfirm = true },
                    )
                    HorizontalDivider(color = phonixColors.glassBorder)
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsInfoBlock(
                            icon = Icons.Outlined.PrivacyTip,
                            title = stringResource(id = R.string.settings_privacy_title),
                            body = stringResource(id = R.string.settings_privacy_body),
                        )
                        HorizontalDivider(color = phonixColors.glassBorder)
                        SettingsInfoBlock(
                            icon = Icons.Outlined.Info,
                            title = stringResource(id = R.string.settings_about_title),
                            body = stringResource(
                                id = R.string.settings_about_version,
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE,
                                BuildConfig.APPLICATION_ID,
                            ),
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = {
                Text(
                    text = stringResource(id = R.string.settings_clear_data_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.settings_clear_data_confirm),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearLocalPreferences()
                        showClearConfirm = false
                    },
                    modifier = Modifier.testTag("settings_confirm_clear_data_button"),
                ) {
                    Text(
                        text = stringResource(id = R.string.action_confirm),
                        color = phonixColors.danger,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    val phonixColors = PhonixThemeTokens.colors
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = if (phonixColors.isDark) phonixColors.amberGlow else MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = phonixColors.amberGlow,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsInfoBlock(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = phonixColors.amberGlow,
            modifier = Modifier.padding(top = 2.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}
