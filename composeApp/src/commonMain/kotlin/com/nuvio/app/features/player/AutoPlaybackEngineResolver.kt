package com.nuvio.app.features.player

/**
 * Mirrors Nuvio Mobile's dynamic `resolveAutoPlaybackEngine()`:
 * - HDR / HDR10 / HDR10+ / Dolby Vision always go to ExoPlayer (libmpv tonemaps HDR to SDR).
 * - Anime (kitsu:/mal:/anilist: IDs, Anime genre, or Japanese Animation) goes to libmpv
 *   for native ASS/SSA styling and rendering.
 * - Everything else starts on ExoPlayer with automatic fallback to libmpv on playback error.
 */
internal fun resolveAutoPlaybackEngine(
    playbackEngineSetting: AndroidPlaybackEngine,
    videoId: String?,
    streamFilename: String?,
    streamName: String?,
    streamDescription: String?,
    contentTitle: String?,
    genres: List<String>,
    country: String?,
): AndroidPlaybackEngine? {
    if (playbackEngineSetting != AndroidPlaybackEngine.Auto) return null

    val streamMetadataText = buildString {
        streamFilename?.let { appendLine(it) }
        streamName?.let { appendLine(it) }
        streamDescription?.let { appendLine(it) }
        append(contentTitle.orEmpty())
    }

    // HDR / Dolby Vision takes precedence over anime routing.
    if (HDR_OR_DOLBY_VISION_REGEX.containsMatchIn(streamMetadataText)) {
        return AndroidPlaybackEngine.ExoPlayer
    }

    val hasAnimeId = videoId?.startsWith("kitsu:", ignoreCase = true) == true ||
        videoId?.startsWith("mal:", ignoreCase = true) == true ||
        videoId?.startsWith("anilist:", ignoreCase = true) == true
    if (hasAnimeId) return AndroidPlaybackEngine.Libmpv

    if (genres.any { it.equals("anime", ignoreCase = true) }) {
        return AndroidPlaybackEngine.Libmpv
    }

    val isAnimationFromJapan = genres.any { it.equals("animation", ignoreCase = true) } &&
        isJapan(country)
    if (isAnimationFromJapan) return AndroidPlaybackEngine.Libmpv

    return AndroidPlaybackEngine.ExoPlayer
}

private val HDR_OR_DOLBY_VISION_REGEX = Regex("""(?i)\b(hdr|hdr10\+?|dv|dolby\s*vision)\b""")

private fun isJapan(country: String?): Boolean =
    country?.split(',')?.any { token ->
        val value = token.trim()
        value.equals("japan", ignoreCase = true) || value.equals("jp", ignoreCase = true)
    } == true
