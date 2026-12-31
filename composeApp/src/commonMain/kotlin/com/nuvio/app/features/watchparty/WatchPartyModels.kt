package com.nuvio.app.features.watchparty

data class WatchPartyChatMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long,
)

data class WatchPartySession(
    val roomCode: String,
    val title: String,
    val hostName: String,
    val hostStreamLabel: String,
    val isHost: Boolean,
    val hostPositionMs: Long = 0L,
    val hostPlaying: Boolean = true,
    val participants: List<String> = emptyList(),
)

data class WatchPartyUiState(
    val session: WatchPartySession? = null,
    val isPanelOpen: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val chatMessages: List<WatchPartyChatMessage> = emptyList(),
    val localPositionMs: Long = 0L,
) {
    val isActive: Boolean get() = session != null
    val inviteUri: String? get() = session?.let { "flixio://watchparty?code=${it.roomCode}" }
    val driftMs: Long get() = session?.let { kotlin.math.abs(it.hostPositionMs - localPositionMs) } ?: 0L
}
