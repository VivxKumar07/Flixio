package com.nuvio.app.features.player

import com.nuvio.app.core.i18n.localizedNoSubtitleLinesFound
import com.nuvio.app.core.i18n.localizedSubtitleLinesLoadError
import com.nuvio.app.features.addons.httpGetTextWithHeaders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun PlayerScreenRuntime.fetchAddonSubtitlesForActiveItem() {
    if (activeSourceUrl.startsWith("file:") && externalSubtitles.isNotEmpty()) {
        SubtitleRepository.clear()
        return
    }
    val type = activeAddonSubtitleType.takeIf { it.isNotBlank() } ?: return
    val videoId = activeVideoId?.takeIf { it.isNotBlank() } ?: return
    SubtitleRepository.fetchAddonSubtitles(type, videoId)
}

internal fun PlayerScreenRuntime.setSubtitleDelay(delayMs: Int) {
    val clamped = delayMs.coerceIn(SUBTITLE_DELAY_MIN_MS, SUBTITLE_DELAY_MAX_MS)
    subtitleDelayMs = clamped
    PlayerTrackPreferenceStorage.saveSubtitleDelayMs(playbackSession.videoId, clamped)
    playerController?.setSubtitleDelayMs(clamped)
}

internal fun PlayerScreenRuntime.loadSubtitleAutoSyncCues(force: Boolean = false) {
    val subtitle = selectedAddonSubtitle ?: return
    if (!force && subtitleAutoSyncState.cues.isNotEmpty()) return
    subtitleAutoSyncState = subtitleAutoSyncState.copy(isLoading = true, errorMessage = null)
    scope.launch {
        val result = runCatching {
            val body = httpGetTextWithHeaders(
                url = subtitle.url,
                headers = sanitizePlaybackHeaders(activeSourceHeaders),
            )
            PlayerSubtitleCueParser.parse(body, subtitle.url)
        }
        result.fold(
            onSuccess = { cues ->
                subtitleAutoSyncState = subtitleAutoSyncState.copy(
                    cues = cues,
                    isLoading = false,
                    errorMessage = if (cues.isEmpty()) localizedNoSubtitleLinesFound() else null,
                )
            },
            onFailure = { error ->
                subtitleAutoSyncState = subtitleAutoSyncState.copy(
                    isLoading = false,
                    errorMessage = error.message ?: localizedSubtitleLinesLoadError(),
                )
            },
        )
    }
}

internal fun PlayerScreenRuntime.captureSubtitleAutoSyncTime() {
    subtitleAutoSyncState = subtitleAutoSyncState.copy(
        capturedPositionMs = playbackSnapshot.positionMs.coerceAtLeast(0L),
        errorMessage = null,
    )
    loadSubtitleAutoSyncCues()
}

internal fun PlayerScreenRuntime.applySubtitleAutoSyncCue(cue: SubtitleSyncCue) {
    val capturedPositionMs = subtitleAutoSyncState.capturedPositionMs ?: return
    val newDelayMs = (capturedPositionMs - cue.startTimeMs - SUBTITLE_AUTO_SYNC_REACTION_COMPENSATION_MS)
        .toInt()
        .coerceIn(SUBTITLE_DELAY_MIN_MS, SUBTITLE_DELAY_MAX_MS)
    subtitleAutoSyncState = subtitleAutoSyncState.copy(previousDelayMs = subtitleDelayMs)
    setSubtitleDelay(newDelayMs)
}

internal fun PlayerScreenRuntime.runAutoSubtitleSync() {
    val selected = selectedAddonSubtitle ?: return
    if (subtitleAutoSyncState.isAutoSyncing) return
    val priorDelay = subtitleDelayMs
    subtitleAutoSyncState = subtitleAutoSyncState.copy(
        isAutoSyncing = true,
        errorMessage = null,
    )
    scope.launch {
        val result = runCatching {
            val headers = sanitizePlaybackHeaders(activeSourceHeaders)
            val targetCues = subtitleAutoSyncState.cues.ifEmpty {
                val body = withContext(Dispatchers.Default) {
                    httpGetTextWithHeaders(url = selected.url, headers = headers)
                }
                withContext(Dispatchers.Default) {
                    PlayerSubtitleCueParser.parse(body, selected.url)
                }
            }
            if (targetCues.size < 4) {
                error("Not enough subtitle lines to auto-sync.")
            }

            // 1. Prefer live embedded reference track cues captured during playback
            val embeddedRef = PlayerSubtitleReferenceBuffer.snapshot()
            var aligned: AutoSyncResult? = if (embeddedRef.size >= 6) {
                withContext(Dispatchers.Default) {
                    AutoSubtitleSyncEngine.align(
                        targetCues = targetCues,
                        referenceCues = embeddedRef,
                        sourceLabel = "Embedded track",
                    )
                }
            } else {
                null
            }

            // 2. Otherwise align against the strongest available addon reference subtitle
            if (aligned == null) {
                val candidate = AutoSubtitleSyncEngine.pickBestReferenceCandidate(
                    selected = selected,
                    allAddonSubtitles = addonSubtitles,
                )
                if (candidate != null) {
                    val refBody = withContext(Dispatchers.Default) {
                        httpGetTextWithHeaders(url = candidate.url, headers = headers)
                    }
                    val refCues = withContext(Dispatchers.Default) {
                        PlayerSubtitleCueParser.parse(refBody, candidate.url)
                    }
                    val label = candidate.addonName?.takeIf { it.isNotBlank() }
                        ?: candidate.language.uppercase()
                    aligned = withContext(Dispatchers.Default) {
                        AutoSubtitleSyncEngine.align(
                            targetCues = targetCues,
                            referenceCues = refCues,
                            sourceLabel = label,
                        )
                    }
                }
            }

            targetCues to aligned
        }

        result.fold(
            onSuccess = { (targetCues, aligned) ->
                if (aligned != null) {
                    setSubtitleDelay(aligned.offsetMs)
                    subtitleAutoSyncState = subtitleAutoSyncState.copy(
                        cues = targetCues,
                        isAutoSyncing = false,
                        lastAutoSyncResult = aligned,
                        previousDelayMs = priorDelay,
                        errorMessage = null,
                    )
                } else {
                    subtitleAutoSyncState = subtitleAutoSyncState.copy(
                        cues = targetCues,
                        isAutoSyncing = false,
                        errorMessage = "No strong reference match found. Play briefly with an embedded sub or use Capture Line below.",
                    )
                }
            },
            onFailure = { error ->
                subtitleAutoSyncState = subtitleAutoSyncState.copy(
                    isAutoSyncing = false,
                    errorMessage = error.message ?: localizedSubtitleLinesLoadError(),
                )
            },
        )
    }
}

internal fun PlayerScreenRuntime.revertAutoSubtitleSync() {
    val previous = subtitleAutoSyncState.previousDelayMs ?: return
    setSubtitleDelay(previous)
    subtitleAutoSyncState = subtitleAutoSyncState.copy(
        lastAutoSyncResult = null,
        previousDelayMs = null,
        errorMessage = null,
    )
}
