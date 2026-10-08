package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object StreamSourcePreferencesStorage {
    private const val pinnedSourcesKey = "pinned_sources"
    private const val pinnedSourceIdKey = "pinned_source_id"
    private const val pinnedSourceNameKey = "pinned_source_name"

    private val store = DesktopStorage.store("nuvio_stream_source_preferences")

    actual fun loadPinnedSourcesPayload(): String? =
        store.getString(ProfileScopedKey.of(pinnedSourcesKey))

    actual fun savePinnedSourcesPayload(payload: String) {
        store.putString(ProfileScopedKey.of(pinnedSourcesKey), payload)
        store.remove(ProfileScopedKey.of(pinnedSourceIdKey))
        store.remove(ProfileScopedKey.of(pinnedSourceNameKey))
    }

    actual fun loadLegacyPinnedSourceId(): String? =
        store.getString(ProfileScopedKey.of(pinnedSourceIdKey))

    actual fun loadLegacyPinnedSourceName(): String? =
        store.getString(ProfileScopedKey.of(pinnedSourceNameKey))

    actual fun clearPinnedSources() {
        store.remove(ProfileScopedKey.of(pinnedSourcesKey))
        store.remove(ProfileScopedKey.of(pinnedSourceIdKey))
        store.remove(ProfileScopedKey.of(pinnedSourceNameKey))
    }
}
