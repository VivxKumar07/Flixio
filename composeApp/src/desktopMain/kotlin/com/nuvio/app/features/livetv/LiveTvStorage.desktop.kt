package com.nuvio.app.features.livetv

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object LiveTvStorage {
    private const val sourceTypeKey = "source_type"
    private const val sourceUrlKey = "m3u_source_url"
    private const val localPlaylistDataKey = "m3u_local_playlist_data"
    private const val stalkerPortalUrlKey = "stalker_portal_url"
    private const val stalkerMacAddressKey = "stalker_mac_address"
    private const val stalkerUsernameKey = "stalker_username"
    private const val stalkerPasswordKey = "stalker_password"
    private const val xtreamServerUrlKey = "xtream_server_url"
    private const val xtreamUsernameKey = "xtream_username"
    private const val xtreamPasswordKey = "xtream_password"
    private const val favoriteUrlsKey = "favorite_channel_urls"
    private const val recentChannelUrlKey = "recent_channel_url"
    private const val recentChannelNameKey = "recent_channel_name"
    private const val recentChannelLogoKey = "recent_channel_logo"
    private const val recentChannelGroupKey = "recent_channel_group"
    private const val recentChannelTvgIdKey = "recent_channel_tvg_id"

    private val store = DesktopStorage.store("nuvio_live_tv")

    actual fun loadSourceType(): LiveTvSourceType =
        when (store.getString(ProfileScopedKey.of(sourceTypeKey)) ?: LiveTvSourceType.M3u.name) {
            LiveTvSourceType.Stalker.name -> LiveTvSourceType.Stalker
            LiveTvSourceType.Xtream.name -> LiveTvSourceType.Xtream
            else -> LiveTvSourceType.M3u
        }

    actual fun saveSourceType(type: LiveTvSourceType) {
        store.putString(ProfileScopedKey.of(sourceTypeKey), type.name)
    }

    actual fun loadSourceUrl(): String? =
        store.getString(ProfileScopedKey.of(sourceUrlKey))

    actual fun saveSourceUrl(url: String) {
        store.putString(ProfileScopedKey.of(sourceUrlKey), url)
    }

    actual fun loadLocalPlaylistData(): String? =
        store.getString(ProfileScopedKey.of(localPlaylistDataKey))

    actual fun saveLocalPlaylistData(data: String) {
        store.putString(ProfileScopedKey.of(localPlaylistDataKey), data)
    }

    actual fun loadStalkerSettings(): LiveTvStalkerSettings =
        LiveTvStalkerSettings(
            portalUrl = store.getString(ProfileScopedKey.of(stalkerPortalUrlKey)).orEmpty(),
            macAddress = store.getString(ProfileScopedKey.of(stalkerMacAddressKey)).orEmpty(),
            username = store.getString(ProfileScopedKey.of(stalkerUsernameKey)).orEmpty(),
            password = store.getString(ProfileScopedKey.of(stalkerPasswordKey)).orEmpty(),
        )

    actual fun saveStalkerSettings(settings: LiveTvStalkerSettings) {
        store.putString(ProfileScopedKey.of(stalkerPortalUrlKey), settings.portalUrl)
        store.putString(ProfileScopedKey.of(stalkerMacAddressKey), settings.macAddress)
        store.putString(ProfileScopedKey.of(stalkerUsernameKey), settings.username)
        store.putString(ProfileScopedKey.of(stalkerPasswordKey), settings.password)
    }

    actual fun loadXtreamSettings(): LiveTvXtreamSettings =
        LiveTvXtreamSettings(
            serverUrl = store.getString(ProfileScopedKey.of(xtreamServerUrlKey)).orEmpty(),
            username = store.getString(ProfileScopedKey.of(xtreamUsernameKey)).orEmpty(),
            password = store.getString(ProfileScopedKey.of(xtreamPasswordKey)).orEmpty(),
        )

    actual fun saveXtreamSettings(settings: LiveTvXtreamSettings) {
        store.putString(ProfileScopedKey.of(xtreamServerUrlKey), settings.serverUrl)
        store.putString(ProfileScopedKey.of(xtreamUsernameKey), settings.username)
        store.putString(ProfileScopedKey.of(xtreamPasswordKey), settings.password)
    }

    actual fun loadFavoriteUrls(): Set<String> {
        val payload = store.getString(ProfileScopedKey.of(favoriteUrlsKey)) ?: return emptySet()
        return payload.split("\n").filter { it.isNotBlank() }.toSet()
    }

    actual fun saveFavoriteUrls(urls: Set<String>) {
        store.putString(ProfileScopedKey.of(favoriteUrlsKey), urls.sorted().joinToString("\n"))
    }

    actual fun loadRecentChannel(): LiveTvRecentChannel? {
        val streamUrl = store.getString(ProfileScopedKey.of(recentChannelUrlKey))?.trim().orEmpty()
        val name = store.getString(ProfileScopedKey.of(recentChannelNameKey))?.trim().orEmpty()
        if (streamUrl.isBlank() || name.isBlank()) return null
        return LiveTvRecentChannel(
            streamUrl = streamUrl,
            name = name,
            logoUrl = store.getString(ProfileScopedKey.of(recentChannelLogoKey))?.takeIf(String::isNotBlank),
            group = store.getString(ProfileScopedKey.of(recentChannelGroupKey)).orEmpty(),
            tvgId = store.getString(ProfileScopedKey.of(recentChannelTvgIdKey))?.takeIf(String::isNotBlank),
        )
    }

    actual fun saveRecentChannel(channel: LiveTvRecentChannel?) {
        if (channel == null) {
            store.remove(ProfileScopedKey.of(recentChannelUrlKey))
            store.remove(ProfileScopedKey.of(recentChannelNameKey))
            store.remove(ProfileScopedKey.of(recentChannelLogoKey))
            store.remove(ProfileScopedKey.of(recentChannelGroupKey))
            store.remove(ProfileScopedKey.of(recentChannelTvgIdKey))
        } else {
            store.putString(ProfileScopedKey.of(recentChannelUrlKey), channel.streamUrl)
            store.putString(ProfileScopedKey.of(recentChannelNameKey), channel.name)
            channel.logoUrl?.let { store.putString(ProfileScopedKey.of(recentChannelLogoKey), it) } ?: store.remove(ProfileScopedKey.of(recentChannelLogoKey))
            store.putString(ProfileScopedKey.of(recentChannelGroupKey), channel.group)
            channel.tvgId?.let { store.putString(ProfileScopedKey.of(recentChannelTvgIdKey), it) } ?: store.remove(ProfileScopedKey.of(recentChannelTvgIdKey))
        }
    }
}
