package com.nuvio.app.features.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.player.desktop.DesktopHostOs
import com.nuvio.app.features.player.desktop.DesktopPlayerPictureInPicture
import com.nuvio.app.features.player.desktop.JnaMpvPlayerSurface
import com.nuvio.app.features.player.desktop.NativePlayerBridge
import com.nuvio.app.features.player.desktop.NativePlayerController
import com.nuvio.app.features.player.desktop.NativePlayerHost
import com.nuvio.app.features.player.desktop.desktopFullscreenChanges
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop

@Composable
actual fun PlatformPlayerSurface(
    sourceUrl: String,
    sourceAudioUrl: String?,
    sourceHeaders: Map<String, String>,
    sourceResponseHeaders: Map<String, String>,
    externalSubtitles: List<com.nuvio.app.features.streams.StreamSubtitle>,
    streamType: String?,
    useYoutubeChunkedPlayback: Boolean,
    modifier: Modifier,
    playWhenReady: Boolean,
    initialPositionMs: Long?,
    initialPositionRequestKey: String?,
    resizeMode: PlayerResizeMode,
    useNativeController: Boolean,
    preferredAutoEngine: AndroidPlaybackEngine?,
    onInitialPositionHandled: (key: String, handled: Boolean) -> Unit,
    onControllerReady: (PlayerEngineController) -> Unit,
    onSnapshot: (PlayerPlaybackSnapshot) -> Unit,
    onError: (String?) -> Unit,
) {
    if ((DesktopHostOs.current == DesktopHostOs.MACOS ||
        DesktopHostOs.current == DesktopHostOs.WINDOWS ||
        DesktopHostOs.current == DesktopHostOs.LINUX) &&
        NativePlayerBridge.isAvailable
    ) {
        NativePlayerSurface(
            sourceUrl = sourceUrl,
            sourceAvailable = true,
            sourceHeaders = sourceHeaders,
            modifier = modifier,
            playWhenReady = playWhenReady,
            resizeMode = resizeMode,
            initialPositionMs = initialPositionMs ?: 0L,
            initialPositionRequestKey = initialPositionRequestKey,
            playerControlsState = PlayerControlsState(),
            onPlayerControlsAction = { false },
            onPlayerControlsEvent = { _, _ -> false },
            onPlayerControlsScrubChange = { false },
            onPlayerControlsScrubFinished = { false },
            onInitialPositionHandled = onInitialPositionHandled,
            onControllerReady = onControllerReady,
            onSnapshot = onSnapshot,
            onError = onError,
        )
        return
    }

    if (DesktopHostOs.current == DesktopHostOs.WINDOWS) {
        JnaMpvPlayerSurface(
            sourceUrl = sourceUrl,
            sourceHeaders = sourceHeaders,
            modifier = modifier,
            playWhenReady = playWhenReady,
            initialPositionMs = initialPositionMs ?: 0L,
            initialPositionRequestKey = initialPositionRequestKey,
            resizeMode = resizeMode,
            onInitialPositionHandled = onInitialPositionHandled,
            onControllerReady = onControllerReady,
            onSnapshot = onSnapshot,
            onError = onError,
        )
        return
    }

    DesktopStubPlayerSurface(
        modifier = modifier,
        initialPositionRequestKey = initialPositionRequestKey,
        onInitialPositionHandled = onInitialPositionHandled,
        onControllerReady = onControllerReady,
        onSnapshot = onSnapshot,
    )
}

@Composable
private fun NativePlayerSurface(
    sourceUrl: String,
    sourceAvailable: Boolean,
    sourceHeaders: Map<String, String>,
    modifier: Modifier,
    playWhenReady: Boolean,
    resizeMode: PlayerResizeMode,
    initialPositionMs: Long,
    initialPositionRequestKey: String?,
    playerControlsState: PlayerControlsState,
    onPlayerControlsAction: (PlayerControlsAction) -> Boolean,
    onPlayerControlsEvent: (String, Double) -> Boolean,
    onPlayerControlsScrubChange: (Long) -> Boolean,
    onPlayerControlsScrubFinished: (Long) -> Boolean,
    onInitialPositionHandled: (key: String, handled: Boolean) -> Unit,
    onControllerReady: (PlayerEngineController) -> Unit,
    onSnapshot: (PlayerPlaybackSnapshot) -> Unit,
    onError: (String?) -> Unit,
) {
    val platformDensity = LocalDensity.current
    val host = remember { NativePlayerHost() }
    val controller = remember(host) { NativePlayerController(host) }
    val hostFirstPaintComplete = remember { mutableStateOf(false) }
    val hostFirstFullSizePaintComplete = remember { mutableStateOf(false) }
    val playbackHeaders = remember(sourceHeaders) { sanitizePlaybackHeaders(sourceHeaders) }
    val latestOnPlayerControlsAction = rememberUpdatedState(onPlayerControlsAction)
    val latestOnPlayerControlsEvent = rememberUpdatedState(onPlayerControlsEvent)
    val latestOnPlayerControlsScrubChange = rememberUpdatedState(onPlayerControlsScrubChange)
    val latestOnPlayerControlsScrubFinished = rememberUpdatedState(onPlayerControlsScrubFinished)
    val latestOnInitialPositionHandled = rememberUpdatedState(onInitialPositionHandled)
    val latestOnError = rememberUpdatedState(onError)
    val latestPlayerControlsState = rememberUpdatedState(playerControlsState)
    val playerSettings by PlayerSettingsRepository.uiState.collectAsState()
    val decoderPriority = playerSettings.decoderPriority
    val nvidiaRtxSuperResolutionEnabled = false

    SideEffect {
        onControllerReady(controller)
    }

    DisposableEffect(host) {
        DesktopPlayerPictureInPicture.setHost(host)
        DesktopPlayerPictureInPicture.setController(controller)
        host.onDisplayableChanged = { displayable ->
            if (!displayable) {
                hostFirstPaintComplete.value = false
                hostFirstFullSizePaintComplete.value = false
            }
        }
        host.onFirstPaint = {
            hostFirstPaintComplete.value = true
        }
        host.onFirstFullSizePaint = {
            hostFirstFullSizePaintComplete.value = true
        }
        onDispose {
            DesktopPlayerPictureInPicture.release()
            host.onDisplayableChanged = null
            host.onFirstPaint = null
            host.onFirstFullSizePaint = null
        }
    }

    LaunchedEffect(controller) {
        controller.setControlCallbacks(
            onAction = { action -> latestOnPlayerControlsAction.value(action) },
            onEvent = { type, value -> latestOnPlayerControlsEvent.value(type, value) },
            onScrubChange = { positionMs -> latestOnPlayerControlsScrubChange.value(positionMs) },
            onScrubFinished = { positionMs -> latestOnPlayerControlsScrubFinished.value(positionMs) },
        )
    }

    DisposableEffect(controller, sourceAvailable, sourceUrl, playbackHeaders) {
        onDispose { controller.dispose() }
    }

    DisposableEffect(controller, hostFirstFullSizePaintComplete.value) {
        val uninstall = if (hostFirstFullSizePaintComplete.value) {
            controller.installWindowFocusForwarding()
        } else {
            null
        }
        onDispose { uninstall?.invoke() }
    }

    LaunchedEffect(
        controller,
        sourceAvailable,
        sourceUrl,
        playbackHeaders,
        decoderPriority,
        nvidiaRtxSuperResolutionEnabled,
        hostFirstFullSizePaintComplete.value,
        initialPositionMs,
        initialPositionRequestKey,
    ) {
        if (!sourceAvailable || !hostFirstFullSizePaintComplete.value) {
            return@LaunchedEffect
        }
        delay(16L)
        controller.attach(
            sourceUrl = sourceUrl,
            sourceHeaders = playbackHeaders,
            playWhenReady = playWhenReady,
            initialPositionMs = initialPositionMs,
            decoderPriority = decoderPriority,
            nvidiaRtxSuperResolutionEnabled = nvidiaRtxSuperResolutionEnabled,
            onError = { message -> latestOnError.value(message) },
        )
        initialPositionRequestKey?.let { key ->
            latestOnInitialPositionHandled.value(key, initialPositionMs > 0L)
        }
        onControllerReady(controller)
    }

    LaunchedEffect(controller, sourceAvailable, playWhenReady) {
        if (!sourceAvailable) return@LaunchedEffect
        if (playWhenReady) {
            controller.play()
        } else {
            controller.pause()
        }
    }

    LaunchedEffect(controller, resizeMode) {
        controller.setResizeMode(resizeMode)
    }

    LaunchedEffect(controller, playerControlsState) {
        controller.updateControls(playerControlsState)
        DesktopPlayerPictureInPicture.setWindowTitle(playerControlsState.pipWindowTitle)
    }

    LaunchedEffect(controller) {
        DesktopPlayerPictureInPicture.changes.drop(1).collect {
            controller.updateControls(latestPlayerControlsState.value)
        }
    }

    LaunchedEffect(controller) {
        desktopFullscreenChanges.drop(1).collect {
            controller.onDesktopFullscreenChanged()
        }
    }

    LaunchedEffect(controller) {
        while (true) {
            onSnapshot(controller.snapshot())
            delay(500L)
        }
    }

    val pipChanges by DesktopPlayerPictureInPicture.changes.collectAsState()
    val isInPip = pipChanges >= 0 && DesktopPlayerPictureInPicture.isEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalDensity provides platformDensity) {
            SwingPanel(
                factory = { host },
                modifier = if (isInPip) {
                    Modifier
                        .align(Alignment.BottomEnd)
                        .requiredSize(1.dp)
                } else if (hostFirstPaintComplete.value) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .align(Alignment.BottomEnd)
                        .requiredSize(1.dp)
                },
                background = Color.Black,
            )
        }

        if (isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = playerControlsState.pipPlaceholderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { DesktopPlayerPictureInPicture.clear() },
                    ) {
                        Text(playerControlsState.pipRestoreLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopStubPlayerSurface(
    modifier: Modifier,
    initialPositionRequestKey: String?,
    onInitialPositionHandled: (key: String, handled: Boolean) -> Unit,
    onControllerReady: (PlayerEngineController) -> Unit,
    onSnapshot: (PlayerPlaybackSnapshot) -> Unit,
) {
    val controller = remember { DesktopStubPlayerController() }

    LaunchedEffect(controller) {
        onControllerReady(controller)
        onSnapshot(PlayerPlaybackSnapshot(isLoading = false))
    }

    LaunchedEffect(initialPositionRequestKey) {
        initialPositionRequestKey?.let { key -> onInitialPositionHandled(key, false) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Desktop in-app playback is not available yet.",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private class DesktopStubPlayerController : PlayerEngineController {
    override fun play() = Unit
    override fun pause() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun seekBy(offsetMs: Long) = Unit
    override fun retry() = Unit
    override fun setPlaybackSpeed(speed: Float) = Unit
    override fun getAudioTracks(): List<AudioTrack> = emptyList()
    override fun getSubtitleTracks(): List<SubtitleTrack> = emptyList()
    override fun applyAudioLanguagePreferences(languages: List<String>) = Unit
    override fun selectAudioTrack(index: Int) = Unit
    override fun selectSubtitleTrack(index: Int) = Unit
    override fun setSubtitleUri(url: String) = Unit
    override fun clearExternalSubtitle() = Unit
    override fun clearExternalSubtitleAndSelect(trackIndex: Int) = Unit
}


enum class PlayerControlsAction {
    ToggleChrome,
    RevealLockedOverlay,
    Back,
    TogglePlayback,
    KeyboardTogglePlayback,
    SeekBack,
    KeyboardSeekBack,
    SeekForward,
    KeyboardSeekForward,
    KeyboardVolumeDown,
    KeyboardVolumeUp,
    PictureInPicture,
    ResizeMode,
    Speed,
    Subtitles,
    Audio,
    Sources,
    Episodes,
    OpenExternalPlayer,
    SubmitIntro,
    LockToggle,
    VideoSettings,
    DoubleTapSeekBack,
    DoubleTapSeekForward,
}

data class PlayerControlsState(
    val title: String = "",
    val episodeText: String = "",
    val streamTitle: String = "",
    val providerName: String = "",
    val pauseOverlayEnabled: Boolean = true,
    val pauseOverlayWatchingLabel: String = "You're watching",
    val pauseOverlayLogo: String? = null,
    val pauseOverlayEpisodeInfo: String = "",
    val pauseOverlayEpisodeTitle: String = "",
    val pauseOverlayDescription: String = "",
    val resizeModeLabel: String = "Fit",
    val playbackSpeedLabel: String = "1x",
    val volumeLevel: Float? = null,
    val subtitlesLabel: String = "Subs",
    val audioLabel: String = "Audio",
    val sourcesLabel: String = "Sources",
    val episodesLabel: String = "Episodes",
    val externalPlayerLabel: String = "External",
    val playLabel: String = "Play",
    val pauseLabel: String = "Pause",
    val closeLabel: String = "Close player",
    val mutedLabel: String = "",
    val volumeLevelLabelFormat: String = "",
    val lockLabel: String = "Lock player controls",
    val unlockLabel: String = "Unlock player controls",
    val submitIntroLabel: String = "Submit Intro",
    val videoSettingsLabel: String = "Video settings",
    val tapToUnlockLabel: String = "Tap to unlock",
    val pipLabel: String = "",
    val pipPlaceholderTitle: String = "",
    val pipRestoreLabel: String = "",
    val pipWindowTitle: String = "",
    val playbackErrorTitle: String = "Playback error",
    val playbackErrorMessage: String = "",
    val playbackErrorActionLabel: String = "Go back",
    val sourcesPanelTitle: String = "Sources",
    val episodesPanelTitle: String = "Episodes",
    val streamsPanelTitle: String = "Streams",
    val allFilterLabel: String = "All",
    val reloadLabel: String = "Reload",
    val backLabel: String = "Back",
    val panelCloseLabel: String = "Close",
    val cancelLabel: String = "Cancel",
    val playingLabel: String = "Playing",
    val noStreamsLabel: String = "No streams found",
    val noEpisodesLabel: String = "No episodes available",
    val submitIntroPanelTitle: String = "Submit Timestamps",
    val submitIntroSegmentTypeLabel: String = "SEGMENT TYPE",
    val submitIntroSegmentIntroLabel: String = "Intro",
    val submitIntroSegmentRecapLabel: String = "Recap",
    val submitIntroSegmentOutroLabel: String = "Outro",
    val submitIntroStartTimeLabel: String = "START TIME (MM:SS)",
    val submitIntroEndTimeLabel: String = "END TIME (MM:SS)",
    val submitIntroCaptureLabel: String = "Capture",
    val submitIntroSubmitLabel: String = "Submit",
    val p2pConsentTitle: String = "P2P Streaming",
    val p2pConsentBody: String = "",
    val p2pConsentEnableLabel: String = "Enable P2P",
    val p2pConsentCancelLabel: String = "Cancel",
    val speedPanelTitle: String = "Playback Speed",
    val audioTracksPanelTitle: String = "Audio Tracks",
    val noAudioTracksLabel: String = "No audio tracks available",
    val subtitlesPanelTitle: String = "Subtitles",
    val subtitleLanguagesLabel: String = "Languages",
    val subtitleBuiltInTabLabel: String = "Built-in",
    val subtitleAddonsTabLabel: String = "Addons",
    val subtitleStyleTabLabel: String = "Style",
    val customSubtitleStyleLabel: String = "Use custom styling",
    val forcedLabel: String = "Forced",
    val noneLabel: String = "None",
    val fetchSubtitlesLabel: String = "Tap to fetch subtitles",
    val subtitleDelayLabel: String = "Subtitle Delay",
    val resetLabel: String = "Reset",
    val autoSyncLabel: String = "Auto Sync",
    val reloadSmallLabel: String = "Reload",
    val captureLineLabel: String = "Capture",
    val selectAddonSubtitleFirstLabel: String = "Select an addon subtitle first",
    val loadingSubtitleLinesLabel: String = "Loading subtitle lines...",
    val fontSizeLabel: String = "Font Size",
    val outlineLabel: String = "Outline",
    val boldLabel: String = "Bold",
    val bottomOffsetLabel: String = "Bottom Offset",
    val colorLabel: String = "Color",
    val textOpacityLabel: String = "Text Opacity",
    val outlineColorLabel: String = "Outline Color",
    val noSubtitleLinesFoundLabel: String = "No subtitle lines found",
    val resetDefaultsLabel: String = "Reset Defaults",
    val onLabel: String = "On",
    val offLabel: String = "Off",
    val themeAccentColor: String = "#2f6fed",
    val themeAccentGradientColors: List<String> = emptyList(),
    val themeAccentStrongColor: String = "#3c7bff",
    val themeOnAccentColor: String = "#ffffff",
    val themeFocusColor: String = "#9ecaff",
    val themeSelectedSurfaceColor: String = "#26384f",
    val themeSelectedSurfaceHoverColor: String = "#2d4565",
    val themeSelectedRingColor: String = "rgba(47, 111, 237, .35)",
    val themeTimelineFillColor: String = "#ffffff",
    val themeTimelineTrackColor: String = "rgba(255, 255, 255, .28)",
    val themeBufferingColor: String = "#ffffff",
    val themeBufferingTrackColor: String = "rgba(255, 255, 255, .28)",
    val themeControlForegroundColor: String = "#ffffff",
    val themeSurfaceElevatedColor: String = "#16171d",
    val themeSurfaceCardColor: String = "rgba(255, 255, 255, .08)",
    val themeSurfacePopoverColor: String = "rgba(255, 255, 255, .08)",
    val themeTextPrimaryColor: String = "#ffffff",
    val themeTextSecondaryColor: String = "rgba(255, 255, 255, .72)",
    val themeTextMutedColor: String = "rgba(255, 255, 255, .60)",
    val themeBorderDefaultColor: String = "rgba(255, 255, 255, .12)",
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val isLocked: Boolean = false,
    val lockedOverlayVisible: Boolean = false,
    val controlsVisible: Boolean = true,
    val parentalWarnings: List<ParentalWarning> = emptyList(),
    val showParentalGuide: Boolean = false,
    val showOpeningOverlay: Boolean = false,
    val openingArtwork: String? = null,
    val openingLogo: String? = null,
    val openingTitle: String = "",
    val openingMessage: String? = null,
    val openingProgress: Float? = null,
    val skipPromptVisible: Boolean = false,
    val skipPromptLabel: String = "Skip",
    val skipPromptStartMs: Long = 0L,
    val skipPromptEndMs: Long = 0L,
    val skipPromptDismissed: Boolean = false,
    val nextEpisodeVisible: Boolean = false,
    val nextEpisodeHeaderLabel: String = "Next episode",
    val nextEpisodeTitle: String = "",
    val nextEpisodeThumbnail: String = "",
    val nextEpisodeThumbnailBlurred: Boolean = false,
    val nextEpisodeStatus: String = "",
    val nextEpisodeActionLabel: String = "Play",
    val nextEpisodePlayable: Boolean = false,
    val showSubmitIntro: Boolean = false,
    val showVideoSettings: Boolean = false,
    val showSources: Boolean = false,
    val showEpisodes: Boolean = false,
    val showExternalPlayer: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val sourceIsLoading: Boolean = false,
    val sourceFilters: List<PlayerControlFilterItem> = emptyList(),
    val sourceItems: List<PlayerControlSourceItem> = emptyList(),
    val episodeItems: List<PlayerControlEpisodeItem> = emptyList(),
    val episodeSeasons: List<PlayerControlSeasonItem> = emptyList(),
    val episodeStreamsVisible: Boolean = false,
    val episodeStreamsIsLoading: Boolean = false,
    val selectedEpisodeLabel: String = "",
    val episodeStreamFilters: List<PlayerControlFilterItem> = emptyList(),
    val episodeStreamItems: List<PlayerControlSourceItem> = emptyList(),
    val blurUnwatchedEpisodes: Boolean = false,
    val submitIntroSegmentType: String = "intro",
    val submitIntroStartTime: String = "00:00",
    val submitIntroEndTime: String = "00:00",
    val isSubmitIntroSubmitting: Boolean = false,
    val submitIntroStatusMessage: String = "",
    val showP2pConsent: Boolean = false,
    val subtitleActiveTab: String = "BuiltIn",
    val subtitleLanguageItems: List<PlayerControlSubtitleLanguageItem> = emptyList(),
    val subtitleOptionItems: List<PlayerControlSubtitleOptionItem> = emptyList(),
    val selectedSubtitleLanguageKey: String = "__off__",
    val selectedSubtitleOptionId: String = "",
    val addonSubtitleItems: List<PlayerControlAddonSubtitleItem> = emptyList(),
    val isLoadingAddonSubtitles: Boolean = false,
    val selectedAddonSubtitleId: String = "",
    val useCustomSubtitles: Boolean = false,
    val customSubtitleStylingEnabled: Boolean = true,
    val subtitleStyle: SubtitleStyleState = SubtitleStyleState.DEFAULT,
    val subtitleDelayMs: Int = 0,
    val hasSelectedAddonSubtitle: Boolean = false,
    val subtitleAutoSyncCapturedPositionMs: Long = -1L,
    val subtitleAutoSyncCues: List<PlayerControlSubtitleCueItem> = emptyList(),
    val subtitleAutoSyncIsLoading: Boolean = false,
    val subtitleAutoSyncErrorMessage: String = "",
    val closeModalsToken: Long = 0L,
    val submitIntroContentKey: String = "",
    val submitIntroSuccessToken: Long = 0L,
    val notificationMessage: String = "",
    val notificationToken: Long = 0L,
)

data class PlayerControlFilterItem(
    val id: String = "",
    val label: String = "",
    val isSelected: Boolean = false,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

data class PlayerControlSeasonItem(
    val season: Int = 0,
    val label: String = "",
    val isSelected: Boolean = false,
)

data class PlayerControlSourceBadgeItem(
    val name: String = "",
    val imageURL: String = "",
    val tagColor: String = "",
    val tagStyle: String = "",
    val borderColor: String = "",
)

data class PlayerControlSourceItem(
    val index: Int = 0,
    val filterId: String = "",
    val label: String = "",
    val subtitle: String = "",
    val addonName: String = "",
    val addonLogo: String = "",
    val showAddonLogo: Boolean = false,
    val isCurrent: Boolean = false,
    val isEnabled: Boolean = true,
    val badges: List<PlayerControlSourceBadgeItem> = emptyList(),
    val formattedSize: String = "",
    val badgePlacement: String = "BOTTOM",
)

data class PlayerControlEpisodeItem(
    val index: Int = 0,
    val id: String = "",
    val title: String = "",
    val code: String = "",
    val overview: String = "",
    val thumbnail: String = "",
    val released: String = "",
    val season: Int = 0,
    val episode: Int = 0,
    val isCurrent: Boolean = false,
    val isWatched: Boolean = false,
)

data class PlayerControlAddonSubtitleItem(
    val index: Int = 0,
    val id: String = "",
    val display: String = "",
    val language: String = "",
    val languageLabel: String = "",
    val addonName: String = "",
    val isSelected: Boolean = false,
)

data class PlayerControlSubtitleLanguageItem(
    val key: String = "",
    val label: String = "",
    val count: Int = 0,
    val isSelected: Boolean = false,
)

data class PlayerControlSubtitleOptionItem(
    val id: String = "",
    val languageKey: String = "",
    val kind: String = "",
    val index: Int = 0,
    val sourceLabel: String = "",
    val title: String = "",
    val metadata: String = "",
    val isSelected: Boolean = false,
)

data class PlayerControlSubtitleCueItem(
    val index: Int = 0,
    val timeMs: Long = 0L,
    val timeLabel: String = "",
    val text: String = "",
)

