package com.nuvio.app.features.player.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import co.touchlab.kermit.Logger
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.features.player.AudioTrack
import com.nuvio.app.features.player.PlayerEngineController
import com.nuvio.app.features.player.PlayerPlaybackSnapshot
import com.nuvio.app.features.player.PlayerResizeMode
import com.nuvio.app.features.player.SubtitleStyleState
import com.nuvio.app.features.player.SubtitleTrack
import com.nuvio.app.features.player.sanitizePlaybackHeaders
import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.Structure
import com.sun.jna.ptr.DoubleByReference
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.LongByReference
import com.sun.jna.ptr.PointerByReference
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import kotlin.math.roundToInt

private const val MPV_FORMAT_FLAG = 3
private const val MPV_FORMAT_INT64 = 4
private const val MPV_FORMAT_DOUBLE = 5
private const val MPV_RENDER_PARAM_INVALID = 0
private const val MPV_RENDER_PARAM_API_TYPE = 1
private const val MPV_RENDER_PARAM_SW_SIZE = 17
private const val MPV_RENDER_PARAM_SW_FORMAT = 18
private const val MPV_RENDER_PARAM_SW_STRIDE = 19
private const val MPV_RENDER_PARAM_SW_POINTER = 20

private const val MPV_EVENT_SHUTDOWN = 1
private const val MPV_EVENT_START_FILE = 6
private const val MPV_EVENT_END_FILE = 7
private const val MPV_EVENT_FILE_LOADED = 8

@Structure.FieldOrder("type", "data")
internal class MpvRenderParam : Structure() {
    @JvmField var type: Int = 0
    @JvmField var data: Pointer? = null
}

@Structure.FieldOrder("event_id", "error", "reply_userdata", "data")
internal class MpvEvent : Structure() {
    @JvmField var event_id: Int = 0
    @JvmField var error: Int = 0
    @JvmField var reply_userdata: Long = 0
    @JvmField var data: Pointer? = null
}

internal interface MpvRenderUpdateCallback : Callback {
    fun invoke(cbCtx: Pointer?)
}

internal interface LibMpv : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_terminate_destroy(ctx: Pointer)
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property(ctx: Pointer, name: String, format: Int, data: Pointer): Int
    fun mpv_get_property(ctx: Pointer, name: String, format: Int, data: Pointer): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_command(ctx: Pointer, args: StringArray): Int
    fun mpv_wait_event(ctx: Pointer, timeout: Double): MpvEvent?
    fun mpv_free(data: Pointer)
    fun mpv_error_string(error: Int): String

    fun mpv_render_context_create(
        res: PointerByReference,
        mpv: Pointer,
        params: Pointer,
    ): Int

    fun mpv_render_context_set_update_callback(
        ctx: Pointer,
        callback: MpvRenderUpdateCallback?,
        callbackCtx: Pointer?,
    )

    fun mpv_render_context_update(ctx: Pointer): Long
    fun mpv_render_context_render(ctx: Pointer, params: Pointer): Int
    fun mpv_render_context_free(ctx: Pointer)
}

internal object LibMpvLoader {
    private val log = Logger.withTag("LibMpvLoader")
    val instance: LibMpv? by lazy { load() }

    private fun load(): LibMpv? = runCatching {
        val devFile = listOf(
            File("composeApp/src/desktopMain/native/windows/runtime/libmpv-2.dll"),
            File("src/desktopMain/native/windows/runtime/libmpv-2.dll"),
        ).firstOrNull { it.isFile }

        val dllPath = if (devFile != null) {
            devFile.absolutePath
        } else {
            val bytes = LibMpvLoader::class.java.getResourceAsStream("/native/windows/libmpv-2.dll")?.use {
                it.readBytes()
            } ?: error("Missing /native/windows/libmpv-2.dll resource")
            val dir = DesktopCache.installVersionedFiles(
                "native-player-bridge/windows",
                mapOf("libmpv-2.dll" to bytes),
            ).toFile()
            dir.resolve("libmpv-2.dll").absolutePath
        }
        Native.load(dllPath, LibMpv::class.java)
    }.onFailure { error ->
        log.e(error) { "Failed to load libmpv-2.dll via JNA" }
    }.getOrNull()
}

internal class JnaMpvController(
    private val lib: LibMpv,
    private val mpv: Pointer,
    private val renderCtx: Pointer,
) : PlayerEngineController {
    private val lock = Any()
    @Volatile private var disposed = false
    @Volatile private var currentUrl: String = ""
    @Volatile private var currentHeaders: Map<String, String> = emptyMap()
    @Volatile private var hasEndedFlag = false
    @Volatile private var cachedSpeed = 1f

    fun load(
        url: String,
        headers: Map<String, String>,
        playWhenReady: Boolean,
        initialPositionMs: Long,
    ) {
        currentUrl = url
        currentHeaders = headers
        hasEndedFlag = false
        synchronized(lock) {
            if (disposed) return
            val sanitized = sanitizePlaybackHeaders(headers)
            if (sanitized.isNotEmpty()) {
                val fieldString = sanitized.entries.joinToString(",") { (k, v) -> "$k: $v" }
                lib.mpv_set_property_string(mpv, "http-header-fields", fieldString)
            }
            if (initialPositionMs > 0L) {
                lib.mpv_set_property_string(mpv, "start", (initialPositionMs / 1000.0).toString())
            }
            lib.mpv_set_property_string(mpv, "pause", if (playWhenReady) "no" else "yes")
            val args = StringArray(arrayOf("loadfile", url, "replace", null))
            lib.mpv_command(mpv, args)
        }
    }

    override fun play() {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "pause", "no")
        }
    }

    override fun pause() {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "pause", "yes")
        }
    }

    override fun seekTo(positionMs: Long) {
        synchronized(lock) {
            if (disposed) return
            hasEndedFlag = false
            val sec = (positionMs.coerceAtLeast(0L) / 1000.0).toString()
            lib.mpv_command(mpv, StringArray(arrayOf("seek", sec, "absolute", null)))
        }
    }

    override fun seekBy(offsetMs: Long) {
        synchronized(lock) {
            if (disposed) return
            hasEndedFlag = false
            val sec = (offsetMs / 1000.0).toString()
            lib.mpv_command(mpv, StringArray(arrayOf("seek", sec, "relative", null)))
        }
    }

    override fun retry() {
        if (currentUrl.isNotBlank()) {
            load(currentUrl, currentHeaders, playWhenReady = true, initialPositionMs = 0L)
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        cachedSpeed = clamped
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "speed", clamped.toString())
        }
    }

    override fun setMuted(muted: Boolean) {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "mute", if (muted) "yes" else "no")
        }
    }

    fun setVolumeLevel(level: Float) {
        val pct = (level.coerceIn(0f, 2f) * 100f).roundToInt()
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "volume", pct.toString())
        }
    }

    override fun getAudioTracks(): List<AudioTrack> = readTracks("audio").map { (id, label, lang, selected) ->
        AudioTrack(index = id, id = id.toString(), label = label, language = lang, isSelected = selected)
    }

    override fun getSubtitleTracks(): List<SubtitleTrack> = readTracks("sub").map { (id, label, lang, selected) ->
        SubtitleTrack(index = id, id = id.toString(), label = label, language = lang, isSelected = selected)
    }

    override fun applyAudioLanguagePreferences(languages: List<String>) {
        if (languages.isEmpty()) return
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "alang", languages.joinToString(","))
        }
    }

    override fun selectAudioTrack(index: Int) {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "aid", index.toString())
        }
    }

    override fun selectSubtitleTrack(index: Int) {
        synchronized(lock) {
            if (!disposed) {
                lib.mpv_set_property_string(mpv, "sid", if (index < 0) "no" else index.toString())
            }
        }
    }

    override fun setSubtitleUri(url: String) {
        synchronized(lock) {
            if (!disposed) {
                lib.mpv_command(mpv, StringArray(arrayOf("sub-add", url, "select", null)))
            }
        }
    }

    override fun clearExternalSubtitle() {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "sid", "no")
        }
    }

    override fun clearExternalSubtitleAndSelect(trackIndex: Int) {
        selectSubtitleTrack(trackIndex)
    }

    override fun setSubtitleDelayMs(delayMs: Int) {
        synchronized(lock) {
            if (!disposed) lib.mpv_set_property_string(mpv, "sub-delay", (delayMs / 1000.0).toString())
        }
    }

    override fun applySubtitleStyle(style: SubtitleStyleState) {
        synchronized(lock) {
            if (!disposed) {
                lib.mpv_set_property_string(mpv, "sub-font-size", style.fontSizeSp.toInt().toString())
                lib.mpv_set_property_string(mpv, "sub-bold", if (style.bold) "yes" else "no")
            }
        }
    }

    fun snapshot(): PlayerPlaybackSnapshot {
        synchronized(lock) {
            if (disposed) return PlayerPlaybackSnapshot()
            val posSec = getDouble("time-pos") ?: 0.0
            val durSec = getDouble("duration") ?: 0.0
            val bufSec = getDouble("demuxer-cache-duration") ?: 0.0
            val paused = (getInt("pause") ?: 1) != 0
            val buffering = (getInt("paused-for-cache") ?: 0) != 0
            val eof = (getInt("eof-reached") ?: 0) != 0 || hasEndedFlag
            val posMs = (posSec * 1000.0).toLong().coerceAtLeast(0L)
            val durMs = (durSec * 1000.0).toLong().coerceAtLeast(0L)
            val bufferedMs = (posMs + (bufSec * 1000.0).toLong()).coerceAtLeast(posMs)
            return PlayerPlaybackSnapshot(
                isLoading = buffering,
                isPlaying = !paused && !eof,
                isEnded = eof,
                durationMs = durMs,
                positionMs = posMs,
                bufferedPositionMs = bufferedMs,
                playbackSpeed = cachedSpeed,
            )
        }
    }

    fun markEnded() {
        hasEndedFlag = true
    }

    private fun getDouble(name: String): Double? {
        val ref = DoubleByReference()
        return if (lib.mpv_get_property(mpv, name, MPV_FORMAT_DOUBLE, ref.pointer) == 0) ref.value else null
    }

    private fun getInt(name: String): Int? {
        val ref = LongByReference()
        return if (lib.mpv_get_property(mpv, name, MPV_FORMAT_FLAG, ref.pointer) == 0) ref.value.toInt() else null
    }

    private fun getString(name: String): String? {
        val ptr = lib.mpv_get_property_string(mpv, name) ?: return null
        return try {
            ptr.getString(0)
        } finally {
            lib.mpv_free(ptr)
        }
    }

    private data class TrackTuple(val id: Int, val label: String, val lang: String?, val selected: Boolean)

    private fun readTracks(kind: String): List<TrackTuple> {
        val count = getDouble("track-list/count")?.toInt() ?: 0
        val out = mutableListOf<TrackTuple>()
        for (i in 0 until count) {
            val type = getString("track-list/$i/type") ?: continue
            if (type != kind) continue
            val id = getDouble("track-list/$i/id")?.toInt() ?: continue
            val lang = getString("track-list/$i/lang")
            val title = getString("track-list/$i/title")
            val selected = getString("track-list/$i/selected") == "yes"
            val label = listOfNotNull(title?.takeIf { it.isNotBlank() }, lang?.takeIf { it.isNotBlank() })
                .joinToString(" · ")
                .ifBlank { "${kind.replaceFirstChar { it.uppercase() }} $id" }
            out += TrackTuple(id, label, lang, selected)
        }
        return out
    }

    fun dispose() {
        synchronized(lock) {
            if (disposed) return
            disposed = true
            runCatching { lib.mpv_render_context_set_update_callback(renderCtx, null, null) }
            runCatching { lib.mpv_render_context_free(renderCtx) }
            runCatching { lib.mpv_terminate_destroy(mpv) }
        }
    }
}

@Composable
internal fun JnaMpvPlayerSurface(
    sourceUrl: String,
    sourceHeaders: Map<String, String>,
    modifier: Modifier,
    playWhenReady: Boolean,
    initialPositionMs: Long,
    initialPositionRequestKey: String?,
    resizeMode: PlayerResizeMode,
    onInitialPositionHandled: (key: String, handled: Boolean) -> Unit,
    onControllerReady: (PlayerEngineController) -> Unit,
    onSnapshot: (PlayerPlaybackSnapshot) -> Unit,
    onError: (String?) -> Unit,
) {
    val latestOnError by rememberUpdatedState(onError)
    val latestOnSnapshot by rememberUpdatedState(onSnapshot)
    val latestOnControllerReady by rememberUpdatedState(onControllerReady)
    val latestOnInitialPos by rememberUpdatedState(onInitialPositionHandled)

    var surfaceSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var currentFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    val frameDirty = remember { AtomicBoolean(false) }

    val session = remember {
        val lib = LibMpvLoader.instance
        if (lib == null) {
            null
        } else {
            val mpv = lib.mpv_create()
            if (mpv == null) {
                null
            } else {
                lib.mpv_set_option_string(mpv, "vo", "libmpv")
                lib.mpv_set_option_string(mpv, "hwdec", "auto-copy")
                lib.mpv_set_option_string(mpv, "keep-open", "yes")
                lib.mpv_set_option_string(mpv, "volume-max", "200")
                lib.mpv_set_option_string(mpv, "ytdl", "no")
                if (lib.mpv_initialize(mpv) < 0) {
                    lib.mpv_terminate_destroy(mpv)
                    null
                } else {
                    val swStr = Memory(4).apply { setString(0, "sw") }
                    val param = MpvRenderParam()
                    val structSize = param.size()
                    val paramsMem = Memory((structSize * 2).toLong()).apply { clear() }
                    paramsMem.setInt(0, MPV_RENDER_PARAM_API_TYPE)
                    paramsMem.setPointer(Native.POINTER_SIZE.toLong(), swStr)
                    paramsMem.setInt(structSize.toLong(), MPV_RENDER_PARAM_INVALID)

                    val ctxRef = PointerByReference()
                    val rc = lib.mpv_render_context_create(ctxRef, mpv, paramsMem)
                    if (rc < 0 || ctxRef.value == null) {
                        lib.mpv_terminate_destroy(mpv)
                        null
                    } else {
                        val callback = object : MpvRenderUpdateCallback {
                            override fun invoke(cbCtx: Pointer?) {
                                frameDirty.set(true)
                            }
                        }
                        lib.mpv_render_context_set_update_callback(ctxRef.value, callback, null)
                        Triple(lib, mpv, Pair(ctxRef.value, callback))
                    }
                }
            }
        }
    }

    if (session == null) {
        LaunchedEffect(sourceUrl) {
            latestOnError("Windows media engine (libmpv-2.dll) failed to initialize.")
        }
        androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val (lib, mpv, ctxPair) = session
    val renderCtx = ctxPair.first
    val controller = remember(session) { JnaMpvController(lib, mpv, renderCtx) }

    DisposableEffect(controller) {
        latestOnControllerReady(controller)
        onDispose {
            controller.dispose()
        }
    }

    LaunchedEffect(controller, sourceUrl, sourceHeaders, initialPositionRequestKey) {
        controller.load(
            url = sourceUrl,
            headers = sourceHeaders,
            playWhenReady = playWhenReady,
            initialPositionMs = initialPositionMs,
        )
        initialPositionRequestKey?.let { key ->
            latestOnInitialPos(key, initialPositionMs > 0L)
        }
    }

    LaunchedEffect(controller, playWhenReady) {
        if (playWhenReady) controller.play() else controller.pause()
    }

    // Event + Snapshot polling loop
    LaunchedEffect(controller) {
        while (isActive) {
            val ev = lib.mpv_wait_event(mpv, 0.0)
            if (ev != null) {
                if (ev.event_id == MPV_EVENT_END_FILE && ev.error < 0) {
                    latestOnError("Playback error: ${lib.mpv_error_string(ev.error)}")
                } else if (ev.event_id == MPV_EVENT_END_FILE) {
                    controller.markEnded()
                }
            }
            latestOnSnapshot(controller.snapshot())
            delay(200L)
        }
    }

    // Video frame render loop (off main thread, blits only when dirty)
    LaunchedEffect(controller) {
        withContext(Dispatchers.Default) {
            val formatMem = Memory(8).apply { setString(0, "bgra") }
            val sizeMem = Memory(8)
            val strideMem = Memory(8)
            var pixelMem: Memory? = null
            var pixelBytes: ByteArray? = null
            var allocW = 0
            var allocH = 0

            val dummy = MpvRenderParam()
            val stride = dummy.size()
            val paramsMem = Memory((stride * 5).toLong()).apply { clear() }

            while (isActive) {
                val w = surfaceSize.width.coerceIn(2, 3840)
                val h = surfaceSize.height.coerceIn(2, 2160)
                if (frameDirty.getAndSet(false) || allocW != w || allocH != h) {
                    if (allocW != w || allocH != h) {
                        allocW = w
                        allocH = h
                        val total = w * h * 4
                        pixelMem = Memory(total.toLong())
                        pixelBytes = ByteArray(total)
                    }
                    val buf = pixelMem ?: continue
                    val arr = pixelBytes ?: continue
                    val rowStride = w * 4L

                    sizeMem.setInt(0, w)
                    sizeMem.setInt(4, h)
                    strideMem.setLong(0, rowStride)

                    paramsMem.clear()
                    var off = 0L
                    paramsMem.setInt(off, MPV_RENDER_PARAM_SW_SIZE)
                    paramsMem.setPointer(off + Native.POINTER_SIZE, sizeMem)
                    off += stride
                    paramsMem.setInt(off, MPV_RENDER_PARAM_SW_FORMAT)
                    paramsMem.setPointer(off + Native.POINTER_SIZE, formatMem)
                    off += stride
                    paramsMem.setInt(off, MPV_RENDER_PARAM_SW_STRIDE)
                    paramsMem.setPointer(off + Native.POINTER_SIZE, strideMem)
                    off += stride
                    paramsMem.setInt(off, MPV_RENDER_PARAM_SW_POINTER)
                    paramsMem.setPointer(off + Native.POINTER_SIZE, buf)
                    off += stride
                    paramsMem.setInt(off, MPV_RENDER_PARAM_INVALID)

                    if (lib.mpv_render_context_render(renderCtx, paramsMem) == 0) {
                        buf.read(0, arr, 0, arr.size)
                        val skiaImg = Image.makeRaster(
                            ImageInfo.makeN32Premul(w, h),
                            arr,
                            w * 4,
                        )
                        val bmp = skiaImg.toComposeImageBitmap()
                        skiaImg.close()
                        currentFrame = bmp
                    }
                }
                delay(16L)
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { newSize ->
                if (newSize.width > 1 && newSize.height > 1) {
                    surfaceSize = newSize
                    frameDirty.set(true)
                }
            },
    ) {
        currentFrame?.let { bmp ->
            drawImage(
                image = bmp,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            )
        }
    }
}
