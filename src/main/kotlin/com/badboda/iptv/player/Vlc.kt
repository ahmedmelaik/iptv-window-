package com.badboda.iptv.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.jetbrains.skia.Image
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.EmbeddedMediaPlayer
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat
import java.io.File
import java.nio.ByteBuffer

/** Finds VLC (bundled with the app, or installed on the PC) and makes the one player factory. */
object VlcEngine {
    @Volatile
    var failure: Throwable? = null
        private set

    val factory: MediaPlayerFactory? by lazy {
        runCatching {
            useBundledVlc()
            MediaPlayerFactory(
                "--no-video-title-show",
                "--no-snapshot-preview",
                "--no-osd",
                "--quiet",
                "--avcodec-hw=any",
                "--network-caching=1500",
                "--live-caching=1500",
                *(System.getProperty("badboda.vlcArgs")?.split(' ')?.filter { it.isNotBlank() }?.toTypedArray() ?: emptyArray()),
            )
        }.onFailure { failure = it }.getOrNull()
    }

    /** The installer puts libvlc.dll and its plugins in the app's resources folder. */
    private fun useBundledVlc() {
        val candidates = listOfNotNull(
            System.getProperty("compose.application.resources.dir")?.let { File(it) },
            File(System.getProperty("user.dir"), "vlc/windows"),
            File(System.getProperty("user.dir"), "vlc"),
        )
        val dir = candidates.firstOrNull { d ->
            File(d, "libvlc.dll").exists() || File(d, "libvlc.so").exists() || File(d, "libvlc.dylib").exists()
        } ?: return
        val old = System.getProperty("jna.library.path")
        System.setProperty("jna.library.path", if (old.isNullOrBlank()) dir.absolutePath else dir.absolutePath + File.pathSeparator + old)
    }

    /** Starts VLC in the background, so the first video opens quickly. */
    fun warmUp() {
        Thread({ factory }, "vlc-warmup").apply { isDaemon = true }.start()
    }
}

data class Track(val id: Int, val name: String)

/**
 * One VLC player that paints its frames into a Skia bitmap, so Compose can draw the controls
 * on top of the video (a native video window would always cover them).
 */
class VideoPlayer(factory: MediaPlayerFactory) {
    val player: EmbeddedMediaPlayer = factory.mediaPlayers().newEmbeddedMediaPlayer()

    // State read by the UI (written from VLC's threads).
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(true)
    var ended by mutableStateOf(false)
    var error by mutableStateOf(false)
    var time by mutableLongStateOf(0L)
    var length by mutableLongStateOf(0L)
    var bufferPercent by mutableFloatStateOf(0f)
    var videoWidth by mutableIntStateOf(0)
    var videoHeight by mutableIntStateOf(0)
    /** Frames received from VLC (counted on its thread, read by the video view). */
    private val frames = java.util.concurrent.atomic.AtomicLong()
    fun framesRendered(): Long = frames.get()
    var tracksVersion by mutableIntStateOf(0)

    private val lock = Any()
    private var pixels: ByteArray = ByteArray(0)
    private var fresh = false
    private var image: Image? = null
    private var needSize = true

    /** The picture's real size (VLC's buffer can have a few extra rows at the bottom). */
    var visibleWidth by mutableIntStateOf(0)
    var visibleHeight by mutableIntStateOf(0)
    private var width = 0
    private var height = 0

    private val formatCallback = object : BufferFormatCallback {
        override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
            synchronized(lock) {
                width = sourceWidth
                height = sourceHeight
                pixels = ByteArray(sourceWidth * sourceHeight * 4)
                fresh = false
                needSize = true
            }
            videoWidth = sourceWidth
            videoHeight = sourceHeight
            return RV32BufferFormat(sourceWidth, sourceHeight)
        }

        override fun allocatedBuffers(buffers: Array<out ByteBuffer>) = Unit
    }

    private val renderCallback = RenderCallback { _, nativeBuffers, _ ->
        val buffer = nativeBuffers[0]
        synchronized(lock) {
            if (pixels.size == buffer.capacity() || pixels.size <= buffer.remaining()) {
                buffer.rewind()
                buffer.get(pixels, 0, minOf(pixels.size, buffer.remaining()))
                buffer.rewind()
                fresh = true
            }
        }
        frames.incrementAndGet()
    }

    override fun toString(): String =
        "VideoPlayer(playing=$playing buffering=$buffering error=$error ended=$ended time=$time length=$length " +
            "video=${videoWidth}x$videoHeight frames=${frames.get()})"

    init {
        current = this
        val surface = factory.videoSurfaces().newVideoSurface(formatCallback, renderCallback, true)
        player.videoSurface().set(surface)
        player.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun playing(mediaPlayer: MediaPlayer) {
                playing = true; buffering = false; error = false; ended = false
            }

            override fun paused(mediaPlayer: MediaPlayer) { playing = false }
            override fun stopped(mediaPlayer: MediaPlayer) { playing = false }
            override fun finished(mediaPlayer: MediaPlayer) { playing = false; ended = true }
            override fun error(mediaPlayer: MediaPlayer) { playing = false; buffering = false; error = true }
            override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
                time = newTime
                if (buffering && newTime > 0) buffering = false
            }

            override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) { length = newLength }
            override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
                bufferPercent = newCache
                buffering = newCache < 100f
            }

            override fun elementaryStreamAdded(mediaPlayer: MediaPlayer, type: uk.co.caprica.vlcj.media.TrackType, id: Int) {
                tracksVersion++
            }

            override fun elementaryStreamSelected(mediaPlayer: MediaPlayer, type: uk.co.caprica.vlcj.media.TrackType, id: Int) {
                tracksVersion++
            }
        })
    }

    /** Average byte value of the last frame (diagnostics). */
    fun pixelMean(): Double = synchronized(lock) {
        if (pixels.isEmpty()) return -1.0
        var sum = 0L
        var i = 0
        while (i < pixels.size) { sum += (pixels[i].toInt() and 0xFF); i += 97 }
        sum.toDouble() / (pixels.size / 97)
    }

    /** The last frame as PNG bytes (diagnostics). */
    fun framePng(): ByteArray? = frame()?.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)?.bytes

    companion object {
        /** The last player made (for diagnostics in the screenshot run). */
        @Volatile
        var current: VideoPlayer? = null
    }

    /**
     * The newest frame as a Skia image (made on the UI thread from the last copied pixels),
     * or null before the first one.
     */
    fun frame(): Image? {
        synchronized(lock) {
            if (width <= 0 || height <= 0) return null
            if (needSize) {
                val d = runCatching { player.video().videoDimension() }.getOrNull()
                if (d != null && d.width > 0 && d.height > 0) {
                    visibleWidth = minOf(d.width, width)
                    visibleHeight = minOf(d.height, height)
                    needSize = false
                } else {
                    visibleWidth = width
                    visibleHeight = height
                }
            }
            if (fresh) {
                val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE)
                val made = runCatching { Image.makeRaster(info, pixels, width * 4) }.getOrNull()
                if (made != null) {
                    image?.close()
                    image = made
                }
                fresh = false
            }
            return image
        }
    }

    fun play(url: String, userAgent: String, startAt: Long, subtitleScale: Int = 100, subtitleFile: String? = null) {
        ended = false; error = false; buffering = true; time = startAt; length = 0
        val options = buildList {
            if (userAgent.isNotBlank()) add(":http-user-agent=$userAgent")
            add(":http-reconnect")
            if (startAt > 0) add(":start-time=${startAt / 1000.0}")
            if (subtitleScale != 100) add(":sub-text-scale=$subtitleScale")
            if (subtitleFile != null) add(":sub-file=$subtitleFile")
        }
        player.media().play(url, *options.toTypedArray())
    }

    fun togglePause() {
        if (ended) {
            player.controls().setTime(0); player.controls().play(); ended = false
        } else {
            player.controls().pause()
        }
    }

    fun seekBy(ms: Long) {
        val len = length
        val target = (time + ms).coerceAtLeast(0).let { if (len > 0) it.coerceAtMost(len - 1000) else it }
        seekTo(target)
    }

    fun seekTo(ms: Long) {
        time = ms
        player.controls().setTime(ms)
    }

    var volume: Int
        get() = player.audio().volume()
        set(v) { player.audio().setVolume(v.coerceIn(0, 200)) }

    var muted: Boolean
        get() = player.audio().isMute
        set(v) { player.audio().setMute(v) }

    fun setRate(rate: Float) { player.controls().setRate(rate) }

    fun audioTracks(): List<Track> =
        runCatching { player.audio().trackDescriptions().filter { it.id() >= 0 }.map { Track(it.id(), it.description()) } }
            .getOrDefault(emptyList())

    fun audioTrack(): Int = runCatching { player.audio().track() }.getOrDefault(-1)
    fun setAudioTrack(id: Int) { player.audio().setTrack(id) }

    fun subtitleTracks(): List<Track> =
        runCatching { player.subpictures().trackDescriptions().filter { it.id() >= 0 }.map { Track(it.id(), it.description()) } }
            .getOrDefault(emptyList())

    fun subtitleTrack(): Int = runCatching { player.subpictures().track() }.getOrDefault(-1)
    fun setSubtitleTrack(id: Int) { player.subpictures().setTrack(id) }

    /** Adds a subtitle file (e.g. downloaded from OpenSubtitles) and shows it. */
    fun loadSubtitle(path: String): Boolean =
        runCatching { player.subpictures().setSubTitleFile(path) }.getOrDefault(false).also { tracksVersion++ }

    fun stop() { runCatching { player.controls().stop() } }

    /** Frees VLC off the UI thread (it can take a moment while a stream is still opening). */
    fun release() {
        Thread({
            runCatching { player.controls().stop() }
            runCatching { player.release() }
            synchronized(lock) { image?.close(); image = null }
        }, "vlc-release").apply { isDaemon = true }.start()
    }
}
