package com.nuvio.app.features.p2p

import com.nuvio.app.core.storage.DesktopStorage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

actual object P2pStreamingEngine {
    private const val MISSING_ENGINE_MESSAGE =
        "P2P torrent streaming requires nuvio-engine-jvm on Desktop. Use Debrid, Media Servers, Stremio HTTP addons, or Telegram TDLib."

    private val _state = MutableStateFlow<P2pStreamingState>(P2pStreamingState.Idle)
    actual val state: StateFlow<P2pStreamingState> = _state.asStateFlow()

    private val _cacheState = MutableStateFlow(P2pCacheUiState())
    actual val cacheState: StateFlow<P2pCacheUiState> = _cacheState.asStateFlow()

    actual suspend fun startStream(request: P2pStreamRequest): String = withContext(Dispatchers.IO) {
        _state.value = P2pStreamingState.Error(MISSING_ENGINE_MESSAGE)
        throw IllegalStateException(MISSING_ENGINE_MESSAGE)
    }

    actual suspend fun clearCache(): P2pCacheClearResult = withContext(Dispatchers.IO) {
        _cacheState.value = _cacheState.value.copy(isClearing = true)
        try {
            val cacheDir = File(DesktopStorage.cacheDir.toFile(), "p2p-cache")
            val before = directorySize(cacheDir)
            runCatching { cacheDir.deleteRecursively() }
            val after = directorySize(cacheDir)
            _cacheState.value = P2pCacheUiState(usedBytes = after, protectedBytes = 0L, isClearing = false)
            P2pCacheClearResult(
                reclaimedBytes = (before - after).coerceAtLeast(0L),
                remainingBytes = after,
                protectedBytes = 0L,
            )
        } finally {
            _cacheState.value = _cacheState.value.copy(isClearing = false)
        }
    }

    actual fun stopStream() {
        _state.value = P2pStreamingState.Idle
    }

    actual fun shutdown() {
        _state.value = P2pStreamingState.Idle
    }

    private fun directorySize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }
}
