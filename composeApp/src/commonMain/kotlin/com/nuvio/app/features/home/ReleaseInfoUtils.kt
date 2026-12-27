package com.nuvio.app.features.home

import com.nuvio.app.core.time.EpisodeReleaseDatePlatform
import com.nuvio.app.core.time.isEpisodeReleaseAired
import com.nuvio.app.core.time.parseEpisodeReleaseEpochMs

private val yearRegex = Regex("""\b(19|20)\d{2}\b""")

private const val MILLIS_PER_DAY = 86_400_000L
private const val RECENT_RELEASE_WINDOW_MS = 30L * MILLIS_PER_DAY

internal enum class HeroCardRibbon(val label: String) {
    RECENTLY_ADDED("Recently Added"),
    COMING_SOON("Coming Soon"),
}

/**
 * Real release-date based ribbon for hero cards: "Coming Soon" for titles that have
 * not aired yet, "Recently Added" for titles released within the last 30 days,
 * null otherwise.
 */
internal fun MetaPreview.heroCardRibbon(
    todayIsoDate: String,
    nowEpochMs: Long = EpisodeReleaseDatePlatform.nowEpochMs(),
): HeroCardRibbon? {
    if (isUnreleased(todayIsoDate, nowEpochMs)) return HeroCardRibbon.COMING_SOON

    val raw = rawReleaseDate?.trim()?.takeIf { it.isNotEmpty() }
        ?: releaseInfo?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null
    val releasedEpochMs = parseEpisodeReleaseEpochMs(raw) ?: return null
    return if (releasedEpochMs > nowEpochMs - RECENT_RELEASE_WINDOW_MS) {
        HeroCardRibbon.RECENTLY_ADDED
    } else {
        null
    }
}

internal fun MetaPreview.isUnreleased(
    todayIsoDate: String,
    nowEpochMs: Long = EpisodeReleaseDatePlatform.nowEpochMs(),
): Boolean {
    // Only trust an exact full release date (YYYY-MM-DD / ISO timestamp) so addons
    // with ambiguous or range year strings like "2026-2027" never produce fake badges.
    rawReleaseDate
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { rawReleased ->
            parseEpisodeReleaseEpochMs(rawReleased)?.let { epochMs ->
                return epochMs > nowEpochMs
            }
        }

    val info = releaseInfo?.trim()?.takeIf { it.isNotEmpty() } ?: return false
    parseEpisodeReleaseEpochMs(info)?.let { epochMs ->
        return epochMs > nowEpochMs
    }

    // Only treat a standalone future year (> currentYear) as unreleased if it is NOT a range.
    if (info.matches(Regex("""^(19|20)\d{2}$"""))) {
        val releaseYear = info.toIntOrNull() ?: return false
        val currentYear = todayIsoDate.take(4).toIntOrNull() ?: return false
        return releaseYear > currentYear
    }
    return false
}

internal fun HomeCatalogSection.filterReleasedItems(
    todayIsoDate: String,
    nowEpochMs: Long = EpisodeReleaseDatePlatform.nowEpochMs(),
): HomeCatalogSection {
    val filteredItems = items.filterReleasedItems(todayIsoDate, nowEpochMs)
    return if (filteredItems.size == items.size) this else copy(items = filteredItems)
}

internal fun List<MetaPreview>.filterReleasedItems(
    todayIsoDate: String,
    nowEpochMs: Long = EpisodeReleaseDatePlatform.nowEpochMs(),
): List<MetaPreview> = filterNot { item -> item.isUnreleased(todayIsoDate, nowEpochMs) }

/**
 * Returns a human-readable countdown string when [rawDate] or [releaseInfo]
 * represents a future release date, or null if already released / unknown.
 */
internal fun formatReleaseCountdown(
    rawDate: String?,
    releaseInfo: String? = null,
    nowEpochMs: Long = EpisodeReleaseDatePlatform.nowEpochMs(),
): String? {
    val candidate = rawDate?.trim()?.takeIf { it.isNotEmpty() }
        ?: releaseInfo?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null
    val releaseEpochMs = parseEpisodeReleaseEpochMs(candidate) ?: return null
    val diffMs = releaseEpochMs - nowEpochMs
    if (diffMs <= 0L) return null

    val totalDays = ((diffMs + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY).coerceAtLeast(1L)
    return when {
        totalDays == 1L -> "Releases tomorrow"
        totalDays < 14L -> "Releases in $totalDays days"
        totalDays < 60L -> {
            val weeks = totalDays / 7L
            if (weeks <= 1L) "Releases in 1 week" else "Releases in $weeks weeks"
        }
        totalDays < 365L -> {
            val months = totalDays / 30L
            if (months <= 1L) "Releases in 1 month" else "Releases in $months months"
        }
        else -> {
            val years = totalDays / 365L
            if (years <= 1L) "Releases in 1 year" else "Releases in $years years"
        }
    }
}
