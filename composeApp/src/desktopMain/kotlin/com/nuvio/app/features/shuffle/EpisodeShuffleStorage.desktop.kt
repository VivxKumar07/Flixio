package com.nuvio.app.features.shuffle

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal object EpisodeShuffleStorage {
    private val store = DesktopStorage.store("episode_shuffle")

    fun load(profileId: Int): String? =
        store.getString(ProfileScopedKey.of("episode_shuffle", profileId))

    fun save(profileId: Int, payload: String) {
        store.putString(ProfileScopedKey.of("episode_shuffle", profileId), payload)
    }
}
