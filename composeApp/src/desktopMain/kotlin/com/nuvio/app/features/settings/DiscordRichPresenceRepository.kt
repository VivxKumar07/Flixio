package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object DiscordRichPresenceRepository {
    private val store = DesktopStorage.store("nuvio_discord_rpc")
    private val _enabled = MutableStateFlow(true)
    val enabled = _enabled.asStateFlow()

    fun ensureLoaded() {
        _enabled.value = store.getBoolean("discord_rpc_enabled") ?: true
    }

    fun setEnabled(value: Boolean) {
        _enabled.value = value
        store.putBoolean("discord_rpc_enabled", value)
    }
}
