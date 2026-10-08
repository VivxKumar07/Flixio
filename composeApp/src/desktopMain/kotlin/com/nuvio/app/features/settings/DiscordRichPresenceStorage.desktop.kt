package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopStorage

internal object DiscordRichPresencePlatform {
    val isSupported: Boolean = true
}

internal object DiscordRichPresenceStorage {
    private const val enabledKey = "enabled"
    private val store = DesktopStorage.store("nuvio_discord_rich_presence")

    fun loadEnabled(): Boolean? =
        if (store.contains(enabledKey)) store.getBoolean(enabledKey) else null

    fun saveEnabled(enabled: Boolean) {
        store.putBoolean(enabledKey, enabled)
    }
}
