package com.nuvio.app.features.settings

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class FlixioSpecialsSettings(
    // Flixio-exclusive toggles
    val disableWallpaper: Boolean = true,
    val disableHeroCarousel: Boolean = false,
    val ottRowEnabled: Boolean = true,

    // Nuvio Mobile Enhanced features
    val liveTvEnabled: Boolean = true,
    val streamSourcePinningEnabled: Boolean = false,
    val backgroundStreamPrefetchEnabled: Boolean = false,
    val playerStatusOverlayEnabled: Boolean = false,
    val statusBarVisible: Boolean = true,
    val memorySafeExoPlayerBufferEnabled: Boolean = false,
    val hideUnreleasedContent: Boolean = false,
    val playerControlGlassEnabled: Boolean = true,
    val hideSkipButtons: Boolean = false,
    val animeLineSharpenerEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,

    // Info-Rich Hero Suite
    val infoRichHeroEnabled: Boolean = false,
    val streamingShowcaseVideoPreviewEnabled: Boolean = true,
    val streamingShowcaseVideoPreviewSoundEnabled: Boolean = false,
    val compactHeroMetadata: Boolean = true,
    val showHeroRatings: Boolean = true,
    val showHeroOverview: Boolean = false,
    val heroRefreshHapticsEnabled: Boolean = true,
    val autoScrollHeroCarousel: Boolean = false,
    val heroMotionPreview: Boolean = true,

    // App Icon
    val selectedAppIconId: String = "original",

    // New Year 2027 Edition
    val newYear2027ThemeEnabled: Boolean = true,
    val newYear2027WelcomeSeen: Boolean = false,

    // Playback speed cycling bounds (editable in Playback settings)
    val playbackSpeedMin: Float = 1.0f,
    val playbackSpeedMax: Float = 3.0f,

    // Pinned stream sources
    val pinnedStreamSources: List<String> = emptyList(),
)

internal object FlixioSpecialsSettingsRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var stored = FlixioSpecialsSettings()
    private var loaded = false

    private val _settings = MutableStateFlow(stored)
    val settings: StateFlow<FlixioSpecialsSettings> = _settings.asStateFlow()
    val currentSettings: StateFlow<FlixioSpecialsSettings> get() = settings

    private val _newYearGreetingReplayRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val newYearGreetingReplayRequests: SharedFlow<Unit> = _newYearGreetingReplayRequests.asSharedFlow()

    private val _startupIntroFinished = MutableStateFlow(false)
    val startupIntroFinished: StateFlow<Boolean> = _startupIntroFinished.asStateFlow()

    fun markStartupIntroFinished() {
        _startupIntroFinished.value = true
    }

    fun requestReplayNewYearGreeting() {
        _newYearGreetingReplayRequests.tryEmit(Unit)
    }

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val payload = FlixioSpecialsSettingsStorage.loadPayload()
        if (!payload.isNullOrBlank()) {
            runCatching {
                stored = json.decodeFromString<FlixioSpecialsSettings>(payload)
            }
        }
        _settings.value = stored
    }

    fun snapshot(): FlixioSpecialsSettings {
        ensureLoaded()
        return _settings.value
    }

    private fun update(transform: FlixioSpecialsSettings.() -> FlixioSpecialsSettings) {
        ensureLoaded()
        val next = stored.transform()
        if (next == stored) return
        stored = next
        _settings.value = next
        runCatching {
            FlixioSpecialsSettingsStorage.savePayload(json.encodeToString(next))
        }
    }

    fun setDisableWallpaper(disabled: Boolean) = update { copy(disableWallpaper = disabled) }
    fun setDisableHeroCarousel(disabled: Boolean) = update { copy(disableHeroCarousel = disabled) }
    fun setOttRowEnabled(enabled: Boolean) = update { copy(ottRowEnabled = enabled) }

    fun setLiveTvEnabled(enabled: Boolean) = update { copy(liveTvEnabled = enabled) }
    fun setStreamSourcePinningEnabled(enabled: Boolean) = update { copy(streamSourcePinningEnabled = enabled) }
    fun setBackgroundStreamPrefetchEnabled(enabled: Boolean) = update { copy(backgroundStreamPrefetchEnabled = enabled) }
    fun setPlayerStatusOverlayEnabled(enabled: Boolean) = update { copy(playerStatusOverlayEnabled = enabled) }
    fun setStatusBarVisible(visible: Boolean) = update { copy(statusBarVisible = visible) }
    fun setMemorySafeExoPlayerBufferEnabled(enabled: Boolean) = update { copy(memorySafeExoPlayerBufferEnabled = enabled) }
    fun setHideUnreleasedContent(enabled: Boolean) = update { copy(hideUnreleasedContent = enabled) }
    fun setPlayerControlGlassEnabled(enabled: Boolean) = update { copy(playerControlGlassEnabled = enabled) }
    fun setHideSkipButtons(enabled: Boolean) = update { copy(hideSkipButtons = enabled) }
    fun setAnimeLineSharpenerEnabled(enabled: Boolean) = update { copy(animeLineSharpenerEnabled = enabled) }
    fun setOnboardingCompleted(completed: Boolean) = update { copy(onboardingCompleted = completed) }

    fun setInfoRichHeroEnabled(enabled: Boolean) = update { copy(infoRichHeroEnabled = enabled) }
    fun setStreamingShowcaseVideoPreviewEnabled(enabled: Boolean) = update { copy(streamingShowcaseVideoPreviewEnabled = enabled) }
    fun setStreamingShowcaseVideoPreviewSoundEnabled(enabled: Boolean) = update { copy(streamingShowcaseVideoPreviewSoundEnabled = enabled) }
    fun setCompactHeroMetadata(compact: Boolean) = update { copy(compactHeroMetadata = compact) }
    fun setShowHeroRatings(show: Boolean) = update { copy(showHeroRatings = show) }
    fun setShowHeroOverview(show: Boolean) = update { copy(showHeroOverview = show) }
    fun setHeroRefreshHapticsEnabled(enabled: Boolean) = update { copy(heroRefreshHapticsEnabled = enabled) }
    fun setAutoScrollHeroCarousel(enabled: Boolean) = update { copy(autoScrollHeroCarousel = enabled) }
    fun setHeroMotionPreview(enabled: Boolean) = update { copy(heroMotionPreview = enabled) }
    fun setSelectedAppIconId(iconId: String) = update { copy(selectedAppIconId = iconId) }
    fun setNewYear2027ThemeEnabled(enabled: Boolean) = update { copy(newYear2027ThemeEnabled = enabled) }
    fun setNewYear2027WelcomeSeen(seen: Boolean) = update { copy(newYear2027WelcomeSeen = seen) }
    fun setPlaybackSpeedMin(min: Float) = update {
        val clampedMin = min.coerceIn(0.25f, 3.0f)
        copy(
            playbackSpeedMin = clampedMin,
            playbackSpeedMax = playbackSpeedMax.coerceAtLeast(clampedMin),
        )
    }
    fun setPlaybackSpeedMax(max: Float) = update {
        val clampedMax = max.coerceIn(0.5f, 4.0f)
        copy(
            playbackSpeedMax = clampedMax,
            playbackSpeedMin = playbackSpeedMin.coerceAtMost(clampedMax),
        )
    }

    fun pinSource(sourceId: String) {
        val current = snapshot()
        if (sourceId in current.pinnedStreamSources) return
        update { copy(pinnedStreamSources = pinnedStreamSources + sourceId) }
    }

    fun unpinSource(sourceId: String) {
        update { copy(pinnedStreamSources = pinnedStreamSources.filterNot { it == sourceId }) }
    }

    fun togglePinSource(sourceId: String) {
        val current = snapshot()
        if (sourceId in current.pinnedStreamSources) {
            unpinSource(sourceId)
        } else {
            pinSource(sourceId)
        }
    }

    fun exportBackupJson(): String {
        ensureLoaded()
        return json.encodeToString(stored)
    }

    fun importBackupJson(raw: String): Boolean {
        return runCatching {
            val parsed = json.decodeFromString<FlixioSpecialsSettings>(raw.trim())
            stored = parsed
            _settings.value = parsed
            FlixioSpecialsSettingsStorage.savePayload(json.encodeToString(parsed))
            true
        }.getOrDefault(false)
    }
}
