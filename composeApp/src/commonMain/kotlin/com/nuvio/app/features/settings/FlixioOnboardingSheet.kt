package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioBottomSheetActionRow
import com.nuvio.app.core.ui.NuvioBottomSheetDivider
import com.nuvio.app.core.ui.NuvioModalBottomSheet
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.dismissNuvioBottomSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FlixioOnboardingSheet(
    visible: Boolean,
    onOpenSettingsPage: (SettingsPage) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val completeAndClose: () -> Unit = {
        FlixioSpecialsSettingsRepository.setOnboardingCompleted(true)
        scope.launch { dismissNuvioBottomSheet(sheetState, onDismiss) }
    }

    NuvioModalBottomSheet(
        onDismissRequest = completeAndClose,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Welcome to Flixio",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Text(
                text = "Pick what you use to get started in seconds. Smart caching (512 MB cap) and auto-fallback are enabled by default.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            NuvioBottomSheetDivider()
            NuvioBottomSheetActionRow(
                icon = Icons.Rounded.Extension,
                title = "Stremio Addons",
                onClick = {
                    FlixioSpecialsSettingsRepository.setOnboardingCompleted(true)
                    scope.launch {
                        dismissNuvioBottomSheet(sheetState) {
                            onDismiss()
                            onOpenSettingsPage(SettingsPage.Addons)
                        }
                    }
                },
            )
            NuvioBottomSheetDivider()
            NuvioBottomSheetActionRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "CloudStream Providers",
                onClick = {
                    FlixioSpecialsSettingsRepository.setOnboardingCompleted(true)
                    scope.launch {
                        dismissNuvioBottomSheet(sheetState) {
                            onDismiss()
                            onOpenSettingsPage(SettingsPage.CloudStreamExtensions)
                        }
                    }
                },
            )
            NuvioBottomSheetDivider()
            NuvioBottomSheetActionRow(
                icon = Icons.Rounded.Bolt,
                title = "Debrid Services",
                onClick = {
                    FlixioSpecialsSettingsRepository.setOnboardingCompleted(true)
                    scope.launch {
                        dismissNuvioBottomSheet(sheetState) {
                            onDismiss()
                            onOpenSettingsPage(SettingsPage.Debrid)
                        }
                    }
                },
            )
            NuvioBottomSheetDivider()
            NuvioBottomSheetActionRow(
                icon = Icons.Rounded.Dns,
                title = "Media Servers (Jellyfin / Emby / Plex / Silo)",
                onClick = {
                    FlixioSpecialsSettingsRepository.setOnboardingCompleted(true)
                    scope.launch {
                        dismissNuvioBottomSheet(sheetState) {
                            onDismiss()
                            onOpenSettingsPage(SettingsPage.MediaServers)
                        }
                    }
                },
            )
            NuvioPrimaryButton(
                text = "Start Watching",
                onClick = completeAndClose,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }
}
