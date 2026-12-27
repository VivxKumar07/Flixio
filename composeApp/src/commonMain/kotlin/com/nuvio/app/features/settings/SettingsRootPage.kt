package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * Root Settings screen layout mirroring official Nuvio Mobile:
 * Clean grouped rounded cards (You, Look, Watch, Services, System)
 * with no uppercase section labels above the cards and tinted borderless icon chips.
 */
internal fun LazyListScope.settingsRootContent(
    isTablet: Boolean,
    onFlixioSpecialsClick: () -> Unit = {},
    onPlaybackClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onAdvancedClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onContentDiscoveryClick: () -> Unit,
    onIntegrationsClick: () -> Unit,
    onTrackingClick: () -> Unit,
    onSupportersContributorsClick: () -> Unit,
    onLicensesAttributionsClick: () -> Unit,
    onCheckForUpdatesClick: (() -> Unit)? = null,
    onDownloadsClick: () -> Unit = {},
    onAccountClick: () -> Unit,
    onSwitchProfileClick: (() -> Unit)? = null,
    showAccountSection: Boolean = true,
    showGeneralSection: Boolean = true,
    showAboutSection: Boolean = true,
    showAdvancedSection: Boolean = true,
    showSupportersContributorsPage: Boolean = true,
) {
    // 1. You (Account, Switch Profile)
    if (showAccountSection) {
        item(key = "settings_group_you") {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_account),
                    description = stringResource(Res.string.compose_settings_root_account_description),
                    icon = Icons.Default.Person,
                    isTablet = isTablet,
                    onClick = onAccountClick,
                )
                if (onSwitchProfileClick != null) {
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.compose_settings_root_switch_profile_title),
                        description = stringResource(Res.string.compose_settings_root_switch_profile_description),
                        icon = Icons.Default.People,
                        isTablet = isTablet,
                        onClick = onSwitchProfileClick,
                    )
                }
            }
        }
    }

    // 2. Look (Layout/Appearance, Flixio Specials)
    if (showGeneralSection) {
        item(key = "settings_group_look") {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_appearance),
                    description = stringResource(Res.string.compose_settings_root_appearance_description),
                    icon = Icons.Default.Palette,
                    isTablet = isTablet,
                    onClick = onAppearanceClick,
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_flixio_specials),
                    description = "Live TV, hero styles, pinned sources, overlay & backups",
                    icon = Icons.Rounded.AutoAwesome,
                    isTablet = isTablet,
                    onClick = onFlixioSpecialsClick,
                )
            }
        }

        // 3. Watch (Content & Discovery, Playback)
        item(key = "settings_group_watch") {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_content_discovery),
                    description = stringResource(Res.string.compose_settings_root_content_discovery_description),
                    icon = Icons.Default.Explore,
                    isTablet = isTablet,
                    onClick = onContentDiscoveryClick,
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_playback),
                    description = stringResource(Res.string.settings_playback_subtitle),
                    icon = Icons.Rounded.PlayArrow,
                    isTablet = isTablet,
                    onClick = onPlaybackClick,
                )
            }
        }

        // 4. Services (Integrations, Tracking)
        item(key = "settings_group_services") {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_integrations),
                    description = stringResource(Res.string.compose_settings_root_integrations_description),
                    icon = Icons.Default.Link,
                    isTablet = isTablet,
                    onClick = onIntegrationsClick,
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsNavigationRow(
                    title = stringResource(Res.string.compose_settings_page_tracking),
                    description = stringResource(Res.string.compose_settings_root_tracking_description),
                    icon = Icons.Default.Sync,
                    isTablet = isTablet,
                    onClick = onTrackingClick,
                )
            }
        }
    }

    // 5. System (Notifications, Advanced, About/Licenses/Updates)
    if (showGeneralSection || showAdvancedSection || showAboutSection) {
        item(key = "settings_group_system") {
            SettingsGroup(isTablet = isTablet) {
                var needsDivider = false
                if (showGeneralSection) {
                    SettingsNavigationRow(
                        title = stringResource(Res.string.compose_settings_page_notifications),
                        description = stringResource(Res.string.compose_settings_root_notifications_description),
                        icon = Icons.Rounded.Notifications,
                        isTablet = isTablet,
                        onClick = onNotificationsClick,
                    )
                    needsDivider = true
                }
                if (showAdvancedSection) {
                    if (needsDivider) SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.compose_settings_page_advanced),
                        description = stringResource(Res.string.compose_settings_root_advanced_description),
                        icon = Icons.Rounded.Tune,
                        isTablet = isTablet,
                        onClick = onAdvancedClick,
                    )
                    needsDivider = true
                }
                if (showAboutSection) {
                    if (showSupportersContributorsPage) {
                        if (needsDivider) SettingsGroupDivider(isTablet = isTablet)
                        SettingsNavigationRow(
                            title = stringResource(Res.string.compose_settings_page_supporters_contributors),
                            description = stringResource(Res.string.about_supporters_contributors_subtitle),
                            icon = Icons.Rounded.Favorite,
                            enabled = false,
                            isTablet = isTablet,
                            onClick = {},
                        )
                        needsDivider = true
                    }
                    if (needsDivider) SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.compose_settings_page_licenses_attributions),
                        description = stringResource(Res.string.about_licenses_attributions_subtitle),
                        icon = Icons.Default.Info,
                        isTablet = isTablet,
                        onClick = onLicensesAttributionsClick,
                    )
                    if (onCheckForUpdatesClick != null) {
                        SettingsGroupDivider(isTablet = isTablet)
                        SettingsNavigationRow(
                            title = stringResource(Res.string.compose_settings_root_check_updates_title),
                            description = stringResource(Res.string.compose_settings_root_check_updates_description),
                            icon = Icons.Rounded.CloudDownload,
                            isTablet = isTablet,
                            onClick = onCheckForUpdatesClick,
                        )
                    }
                }
            }
        }
    }

    item(key = "settings_footer") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (isTablet) 20.dp else 16.dp),
        ) {
            MemberBrandWordmark(
                height = if (isTablet) 30.dp else 26.dp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(if (isTablet) 10.dp else 8.dp))
            Text(
                text = stringResource(Res.string.compose_about_made_with),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "v1.0.0",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
