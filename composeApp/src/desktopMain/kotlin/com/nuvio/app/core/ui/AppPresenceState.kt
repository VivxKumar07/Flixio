package com.nuvio.app.core.ui

import kotlinx.coroutines.flow.MutableStateFlow

internal enum class PresenceTab(val tabName: String) {
    Home("Home"),
    Discover("Discover"),
    Search("Search"),
    Library("Library"),
    Settings("Settings");

    val nameString: String get() = name
}

internal sealed interface PresenceSnapshot {
    data class Tab(val tab: PresenceTab) : PresenceSnapshot
    data class Details(val title: String) : PresenceSnapshot
    data class Player(
        val title: String,
        val episodeLabel: String? = null,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val isPlaying: Boolean = false,
        val posterUrl: String? = null,
    ) : PresenceSnapshot
}

internal object AppPresenceState {
    val current = MutableStateFlow<PresenceSnapshot?>(null)
}
