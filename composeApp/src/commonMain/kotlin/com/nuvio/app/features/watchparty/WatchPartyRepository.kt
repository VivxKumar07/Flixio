package com.nuvio.app.features.watchparty

import com.nuvio.app.core.network.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
private data class RemoteWatchPartyRoom(
    @SerialName("room_code") val roomCode: String,
    val title: String = "",
    @SerialName("host_name") val hostName: String = "Host",
    @SerialName("host_stream_label") val hostStreamLabel: String = "Synced Stream",
    @SerialName("host_position_ms") val hostPositionMs: Long = 0L,
    @SerialName("host_playing") val hostPlaying: Boolean = true,
)

@Serializable
private data class RemoteWatchPartyMessage(
    val id: String,
    @SerialName("room_code") val roomCode: String,
    @SerialName("sender_name") val senderName: String,
    val text: String,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
)

object WatchPartyRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(WatchPartyUiState())
    val uiState: StateFlow<WatchPartyUiState> = _uiState.asStateFlow()
    private var syncJob: Job? = null

    fun createRoom(
        title: String,
        hostName: String,
        streamLabel: String,
        currentPositionMs: Long,
    ) {
        val code = buildString {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
        val session = WatchPartySession(
            roomCode = code,
            title = title,
            hostName = hostName,
            hostStreamLabel = streamLabel.ifBlank { "Direct Stream" },
            isHost = true,
            hostPositionMs = currentPositionMs,
            hostPlaying = true,
            participants = listOf(hostName),
        )
        _uiState.value = WatchPartyUiState(
            session = session,
            isPanelOpen = true,
            localPositionMs = currentPositionMs,
            chatMessages = listOf(
                WatchPartyChatMessage(
                    id = "sys-1",
                    senderName = "Watch Party",
                    text = "Room $code created. Share the code to watch together.",
                    timestampMs = 0L,
                ),
            ),
        )
        scope.launch {
            runCatching {
                SupabaseProvider.client.postgrest["watch_party_rooms"].upsert(
                    RemoteWatchPartyRoom(
                        roomCode = code,
                        title = title,
                        hostName = hostName,
                        hostStreamLabel = session.hostStreamLabel,
                        hostPositionMs = currentPositionMs,
                        hostPlaying = true,
                    ),
                )
            }
        }
        startSyncLoop(code, isHost = true)
    }

    fun joinRoom(
        roomCode: String,
        participantName: String,
        title: String,
    ) {
        val normalized = roomCode.trim().uppercase()
        if (normalized.isBlank()) return
        val session = WatchPartySession(
            roomCode = normalized,
            title = title,
            hostName = "Host",
            hostStreamLabel = "Synced Stream",
            isHost = false,
            hostPositionMs = _uiState.value.localPositionMs,
            hostPlaying = true,
            participants = listOf("Host", participantName),
        )
        _uiState.value = _uiState.value.copy(
            session = session,
            isPanelOpen = true,
            chatMessages = _uiState.value.chatMessages + WatchPartyChatMessage(
                id = "sys-join-$normalized",
                senderName = "Watch Party",
                text = "$participantName joined room $normalized.",
                timestampMs = 0L,
            ),
        )
        startSyncLoop(normalized, isHost = false)
    }

    fun leaveRoom() {
        syncJob?.cancel()
        syncJob = null
        _uiState.value = WatchPartyUiState()
    }

    fun togglePanel() {
        _uiState.value = _uiState.value.copy(isPanelOpen = !_uiState.value.isPanelOpen)
    }

    fun setPanelOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isPanelOpen = open)
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(autoSyncEnabled = enabled)
    }

    fun updatePlaybackPosition(positionMs: Long, isPlaying: Boolean) {
        val current = _uiState.value
        val session = current.session ?: return
        val updatedSession = if (session.isHost) {
            session.copy(hostPositionMs = positionMs, hostPlaying = isPlaying)
        } else {
            session
        }
        _uiState.value = current.copy(
            session = updatedSession,
            localPositionMs = positionMs,
        )
    }

    fun sendChatMessage(senderName: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val roomCode = _uiState.value.session?.roomCode
        val msgId = "msg-${_uiState.value.chatMessages.size + 1}-${Random.nextInt(1000)}"
        val msg = WatchPartyChatMessage(
            id = msgId,
            senderName = senderName.ifBlank { "Guest" },
            text = trimmed,
            timestampMs = 0L,
        )
        _uiState.value = _uiState.value.copy(
            chatMessages = _uiState.value.chatMessages + msg,
        )
        if (!roomCode.isNullOrBlank()) {
            scope.launch {
                runCatching {
                    SupabaseProvider.client.postgrest["watch_party_messages"].insert(
                        RemoteWatchPartyMessage(
                            id = msgId,
                            roomCode = roomCode,
                            senderName = msg.senderName,
                            text = msg.text,
                        ),
                    )
                }
            }
        }
    }

    private fun startSyncLoop(roomCode: String, isHost: Boolean) {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (isActive) {
                delay(2_000L)
                val current = _uiState.value
                val session = current.session ?: break
                if (isHost) {
                    runCatching {
                        SupabaseProvider.client.postgrest["watch_party_rooms"].upsert(
                            RemoteWatchPartyRoom(
                                roomCode = roomCode,
                                title = session.title,
                                hostName = session.hostName,
                                hostStreamLabel = session.hostStreamLabel,
                                hostPositionMs = session.hostPositionMs,
                                hostPlaying = session.hostPlaying,
                            ),
                        )
                    }
                } else {
                    runCatching {
                        val remoteRoom = SupabaseProvider.client.postgrest["watch_party_rooms"]
                            .select { filter { eq("room_code", roomCode) } }
                            .decodeList<RemoteWatchPartyRoom>()
                            .firstOrNull()
                        if (remoteRoom != null) {
                            _uiState.value = _uiState.value.copy(
                                session = _uiState.value.session?.copy(
                                    hostName = remoteRoom.hostName,
                                    hostStreamLabel = remoteRoom.hostStreamLabel,
                                    hostPositionMs = remoteRoom.hostPositionMs,
                                    hostPlaying = remoteRoom.hostPlaying,
                                ),
                            )
                        }
                    }
                }
                runCatching {
                    val remoteMsgs = SupabaseProvider.client.postgrest["watch_party_messages"]
                        .select { filter { eq("room_code", roomCode) } }
                        .decodeList<RemoteWatchPartyMessage>()
                    if (remoteMsgs.isNotEmpty()) {
                        val existingIds = _uiState.value.chatMessages.map { it.id }.toSet()
                        val newMsgs = remoteMsgs
                            .filter { it.id !in existingIds }
                            .map { WatchPartyChatMessage(it.id, it.senderName, it.text, it.createdAtMs) }
                        if (newMsgs.isNotEmpty()) {
                            _uiState.value = _uiState.value.copy(
                                chatMessages = _uiState.value.chatMessages + newMsgs,
                            )
                        }
                    }
                }
            }
        }
    }
}
