package com.nuvio.app.features.mediaservers

import kotlinx.serialization.Serializable

@Serializable
enum class MediaServerType(val displayName: String, val defaultPort: Int) {
    JELLYFIN("Jellyfin", 8096),
    EMBY("Emby", 8096),
    PLEX("Plex", 32400),
    SILO("Silo", 8080),
}

@Serializable
data class MediaServerConnection(
    val id: String,
    val type: MediaServerType,
    val name: String,
    val serverUrl: String,
    val accessToken: String,
    val userId: String? = null,
    val username: String? = null,
    val enabled: Boolean = true,
)

@Serializable
data class MediaServerLibraryItem(
    val id: String,
    val serverId: String,
    val serverType: MediaServerType,
    val title: String,
    val type: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val year: String? = null,
    val overview: String? = null,
    val streamUrl: String? = null,
    val played: Boolean = false,
    val resumePositionMs: Long = 0L,
)

data class MediaServerUiState(
    val connections: List<MediaServerConnection> = emptyList(),
    val libraryItems: List<MediaServerLibraryItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
