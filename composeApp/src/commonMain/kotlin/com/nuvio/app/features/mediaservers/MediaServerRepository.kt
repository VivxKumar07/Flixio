package com.nuvio.app.features.mediaservers

import com.nuvio.app.features.settings.ThemeSettingsStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object MediaServerRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _uiState = MutableStateFlow(MediaServerUiState())
    val uiState: StateFlow<MediaServerUiState> = _uiState.asStateFlow()

    private var hasLoaded = false

    fun ensureLoaded() {
        if (hasLoaded) return
        loadFromDisk()
    }

    fun onProfileChanged() {
        loadFromDisk()
    }

    fun clearLocalState() {
        hasLoaded = false
        _uiState.value = MediaServerUiState()
    }

    suspend fun connectServer(
        type: MediaServerType,
        serverUrl: String,
        username: String,
        passwordOrToken: String,
    ): Result<MediaServerConnection> {
        ensureLoaded()
        val result = MediaServerClient.authenticate(type, serverUrl, username, passwordOrToken)
        result.onSuccess { connection ->
            val updated = _uiState.value.connections
                .filterNot { it.id == connection.id } + connection
            _uiState.value = _uiState.value.copy(connections = updated, errorMessage = null)
            persist(updated)
            refreshLibraries()
        }
        return result
    }

    fun removeServer(serverId: String) {
        ensureLoaded()
        val updated = _uiState.value.connections.filterNot { it.id == serverId }
        _uiState.value = _uiState.value.copy(
            connections = updated,
            libraryItems = _uiState.value.libraryItems.filterNot { it.serverId == serverId },
        )
        persist(updated)
    }

    fun toggleServerEnabled(serverId: String, enabled: Boolean) {
        ensureLoaded()
        val updated = _uiState.value.connections.map {
            if (it.id == serverId) it.copy(enabled = enabled) else it
        }
        _uiState.value = _uiState.value.copy(connections = updated)
        persist(updated)
        refreshLibraries()
    }

    fun refreshLibraries() {
        ensureLoaded()
        val enabledServers = _uiState.value.connections.filter { it.enabled }
        if (enabledServers.isEmpty()) {
            _uiState.value = _uiState.value.copy(libraryItems = emptyList(), isLoading = false)
            return
        }
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val collected = mutableListOf<MediaServerLibraryItem>()
            var lastError: String? = null
            for (server in enabledServers) {
                MediaServerClient.fetchLibraryItems(server)
                    .onSuccess { collected += it }
                    .onFailure { lastError = it.message }
            }
            _uiState.value = _uiState.value.copy(
                libraryItems = collected,
                isLoading = false,
                errorMessage = if (collected.isEmpty()) lastError else null,
            )
        }
    }

    private fun loadFromDisk() {
        hasLoaded = true
        val raw = ThemeSettingsStorage.loadMediaServersPayload()
        val connections = raw?.takeIf { it.isNotBlank() }?.let {
            runCatching { json.decodeFromString<List<MediaServerConnection>>(it) }.getOrNull()
        }.orEmpty()
        _uiState.value = MediaServerUiState(connections = connections)
        if (connections.any { it.enabled }) {
            refreshLibraries()
        }
    }

    private fun persist(connections: List<MediaServerConnection>) {
        ThemeSettingsStorage.saveMediaServersPayload(json.encodeToString(connections))
    }
}
