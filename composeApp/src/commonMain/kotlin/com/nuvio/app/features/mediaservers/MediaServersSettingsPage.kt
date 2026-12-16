package com.nuvio.app.features.mediaservers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsGroupDivider
import com.nuvio.app.features.settings.SettingsNavigationRow
import com.nuvio.app.features.settings.SettingsSection
import com.nuvio.app.features.settings.SettingsSwitchRow
import kotlinx.coroutines.launch

internal fun LazyListScope.mediaServersSettingsContent(
    isTablet: Boolean,
) {
    item {
        val uiState by remember {
            MediaServerRepository.ensureLoaded()
            MediaServerRepository.uiState
        }.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        var addServerType by remember { mutableStateOf<MediaServerType?>(null) }

        SettingsSection(
            title = "Media Servers (Beta)",
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                MediaServerType.entries.forEachIndexed { index, type ->
                    if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = "Connect ${type.displayName}",
                        description = "Add a personal ${type.displayName} server for this profile",
                        isTablet = isTablet,
                        onClick = { addServerType = type },
                    )
                }
            }
        }

        if (uiState.connections.isNotEmpty()) {
            SettingsSection(
                title = "Connected Servers (${uiState.connections.size})",
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    uiState.connections.forEachIndexed { index, conn ->
                        if (index > 0) SettingsGroupDivider(isTablet = isTablet)
                        SettingsSwitchRow(
                            title = "${conn.type.displayName} • ${conn.serverUrl}",
                            description = conn.username?.let { "Signed in as $it" } ?: "Token connected",
                            checked = conn.enabled,
                            isTablet = isTablet,
                            onCheckedChange = { MediaServerRepository.toggleServerEnabled(conn.id, it) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { MediaServerRepository.removeServer(conn.id) }) {
                                Text("Disconnect", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        addServerType?.let { type ->
            MediaServerConnectDialog(
                type = type,
                onDismiss = { addServerType = null },
                onConnect = { url, user, secret ->
                    scope.launch {
                        val res = MediaServerRepository.connectServer(type, url, user, secret)
                        if (res.isSuccess) addServerType = null
                    }
                },
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MediaServerConnectDialog(
    type: MediaServerType,
    onDismiss: () -> Unit,
    onConnect: (url: String, username: String, secret: String) -> Unit,
) {
    var serverUrl by remember { mutableStateOf("http://192.168.1.100:${type.defaultPort}") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismissSheet: () -> Unit = {
        scope.launch { com.nuvio.app.core.ui.dismissNuvioBottomSheet(sheetState, onDismiss) }
    }

    com.nuvio.app.core.ui.NuvioModalBottomSheet(
        onDismissRequest = dismissSheet,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Connect ${type.displayName}",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Server URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (type == MediaServerType.JELLYFIN || type == MediaServerType.EMBY) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username (optional if using API key)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it },
                label = {
                    Text(
                        when (type) {
                            MediaServerType.PLEX -> "X-Plex-Token"
                            MediaServerType.SILO -> "Bearer Token (optional)"
                            else -> "Password or API Key"
                        },
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = dismissSheet,
                    modifier = Modifier.weight(1f),
                ) { Text("Cancel") }
                com.nuvio.app.core.ui.NuvioPrimaryButton(
                    text = "Connect",
                    onClick = { onConnect(serverUrl, username, secret) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
