@file:OptIn(ExperimentalComposeUiApi::class)

package com.badboda.iptv.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.DEFAULT_USER_AGENT
import com.badboda.iptv.data.Epg
import com.badboda.iptv.data.ResumeEntry
import com.badboda.iptv.data.Downloads
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.Subtitles
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.PlayItem
import com.badboda.iptv.ui.PlayRequest
import com.badboda.iptv.ui.PrimaryButton
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.formatTime
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.screens.ChannelRow
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.AccentLight
import kotlinx.coroutines.delay
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage

private enum class Aspect { FIT, ZOOM, FILL }

/** A downloaded copy plays from the disk; otherwise the stream. */
private fun source(item: PlayItem): String =
    if (item.live) item.url else Downloads.localFile(item.url)?.absolutePath ?: item.url

private val hiddenCursor: PointerIcon by lazy {
    runCatching {
        PointerIcon(
            Toolkit.getDefaultToolkit().createCustomCursor(BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), Point(0, 0), "none"),
        )
    }.getOrDefault(PointerIcon.Default)
}

@Composable
fun PlayerScreen(model: AppModel, request: PlayRequest) {
    val factory = remember { VlcEngine.factory }
    if (factory == null) {
        VlcMissing(model)
        return
    }
    val vp = remember(request) { VideoPlayer(factory) }
    var index by remember(request) { mutableIntStateOf(request.index) }
    val item = request.queue[index]
    val currentItem by rememberUpdatedState(item)

    var controls by remember { mutableStateOf(true) }
    var poke by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var menuOpen by remember { mutableStateOf(false) }
    var channelList by remember { mutableStateOf(false) }
    var aspect by remember { mutableStateOf(Aspect.FIT) }
    var toast by remember { mutableStateOf<String?>(null) }
    var volume by remember { mutableIntStateOf(Store.value.settings.volume) }
    var muted by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var numberTyped by remember { mutableStateOf("") }
    var countdown by remember { mutableIntStateOf(-1) }
    var retries by remember(index) { mutableIntStateOf(0) }
    var subtitleSearch by remember { mutableStateOf(false) }
    // New video frames are counted on VLC's thread; this picks them up once per screen frame.
    var frameTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(vp) {
        var last = -1L
        while (true) {
            androidx.compose.runtime.withFrameNanos { }
            val f = vp.framesRendered()
            if (f != last) {
                last = f
                frameTick = f
            }
        }
    }

    fun show() {
        controls = true
        poke = System.currentTimeMillis()
    }

    /** [final]: leaving this video (also sent to the cloud right away, not only every minute). */
    fun savePosition(of: PlayItem = currentItem, final: Boolean = false) {
        if (of.live) return
        val len = vp.length
        if (len <= 0) return
        Store.savePosition(
            ResumeEntry(
                url = of.url,
                title = of.subtitle?.let { "${of.title} · $it" } ?: of.title,
                image = of.image,
                position = vp.time,
                duration = len,
                time = System.currentTimeMillis(),
            ),
            final = final,
        )
    }

    fun go(to: Int) {
        if (to !in request.queue.indices || to == index) return
        savePosition(final = true)
        countdown = -1
        index = to
        show()
    }

    fun close() {
        savePosition(final = true)
        model.fullscreen = false
        model.player = null
    }

    // Start (or switch to) the current item.
    LaunchedEffect(request, index) {
        val start = when {
            index == request.index -> request.startAt
            item.live -> 0L
            else -> Store.value.resume[item.url]?.position ?: 0L
        }
        vp.play(
            source(item),
            item.userAgent.ifBlank { DEFAULT_USER_AGENT },
            start,
            subtitleScale = Store.value.settings.subtitleScale,
            subtitleFile = if (item.live) null else Subtitles.saved(item.url).firstOrNull()?.path,
        )
        if (item.live) item.key?.let { Store.addRecent(it) }
    }
    // Keep the position saved while watching.
    LaunchedEffect(request, index) {
        while (true) {
            delay(10_000)
            if (vp.playing) savePosition()
        }
    }
    LaunchedEffect(vp.playing) {
        if (vp.playing) {
            vp.volume = volume
            vp.muted = muted
            if (speed != 1f) vp.setRate(speed)
        }
    }
    LaunchedEffect(volume, muted) {
        vp.volume = volume
        vp.muted = muted
        Store.settings { it.copy(volume = volume) }
    }
    // Hide the controls a few seconds after the last mouse move / key, while playing.
    LaunchedEffect(poke, vp.playing, menuOpen, channelList) {
        if (!vp.playing || menuOpen) return@LaunchedEffect
        delay(3500)
        controls = false
    }
    // Paused or stopped: keep the controls on screen.
    LaunchedEffect(vp.playing) { if (!vp.playing) show() }
    LaunchedEffect(toast) {
        if (toast != null) { delay(1600); toast = null }
    }
    // Live: a dropped stream is tried again a couple of times before showing the error.
    LaunchedEffect(vp.error, vp.ended) {
        if (item.live && (vp.error || vp.ended) && retries < 2) {
            delay(2500)
            retries++
            vp.play(source(item), item.userAgent.ifBlank { DEFAULT_USER_AGENT }, 0)
        }
    }
    // Episode ended: count down to the next one.
    LaunchedEffect(vp.ended) {
        if (vp.ended && !item.live) {
            Store.savePosition(
                ResumeEntry(item.url, item.title, item.image, vp.length, vp.length, System.currentTimeMillis()),
            )
            if (index < request.queue.lastIndex) {
                countdown = 10
                while (countdown > 0) {
                    delay(1000)
                    if (countdown > 0) countdown--
                }
                if (countdown == 0) go(index + 1)
            } else {
                show()
            }
        }
    }
    // Number keys jump to a channel number.
    LaunchedEffect(numberTyped) {
        if (numberTyped.isEmpty()) return@LaunchedEffect
        delay(1500)
        val n = numberTyped.toIntOrNull()
        numberTyped = ""
        val target = request.queue.indexOfFirst { it.number == n }.takeIf { it >= 0 }
            ?: n?.let { it - 1 }?.takeIf { it in request.queue.indices }
        if (target != null) go(target)
    }
    if (item.live) {
        LaunchedEffect(item.url) { if (Epg.supports(item.url)) Epg.load(item.url) }
    }

    val keyHandler: (KeyEvent) -> Boolean = handler@{ e ->
        if (e.type != KeyEventType.KeyDown) return@handler false
        // Typing in the subtitle search box.
        if (subtitleSearch && e.key != Key.Escape) return@handler false
        val live = currentItem.live
        when (e.key) {
            Key.Escape -> when {
                subtitleSearch -> subtitleSearch = false
                channelList -> channelList = false
                model.fullscreen -> model.fullscreen = false
                else -> close()
            }
            Key.Spacebar, Key.K -> { vp.togglePause(); show() }
            Key.DirectionLeft, Key.J -> if (!live) { vp.seekBy(if (e.isShiftPressed) -60_000 else -10_000); show() } else go(index - 1)
            Key.DirectionRight, Key.L -> if (!live) { vp.seekBy(if (e.isShiftPressed) 60_000 else 10_000); show() } else go(index + 1)
            Key.DirectionUp -> { volume = (volume + 5).coerceAtMost(200); muted = false; toast = "${S.audio} $volume%" }
            Key.DirectionDown -> { volume = (volume - 5).coerceAtLeast(0); toast = "${S.audio} $volume%" }
            Key.PageUp, Key.P -> go(index - 1)
            Key.PageDown, Key.N -> go(index + 1)
            Key.F, Key.F11 -> model.fullscreen = !model.fullscreen
            Key.M -> { muted = !muted; toast = if (muted) S.mute else "${S.audio} $volume%" }
            Key.C -> if (live) channelList = !channelList
            Key.Enter, Key.NumPadEnter -> if (countdown > 0) go(index + 1) else show()
            else -> {
                val ch = e.utf16CodePoint.toChar()
                if (live && ch.isDigit()) {
                    numberTyped = (numberTyped + ch).takeLast(5)
                } else {
                    return@handler false
                }
            }
        }
        true
    }
    DisposableEffect(request) {
        model.playerKeys = keyHandler
        onDispose {
            model.playerKeys = null
            // Also when the window is closed with a video open.
            runCatching { savePosition(final = true) }
            vp.release()
        }
    }
    // Keep the newest handler (it reads current state through rememberUpdatedState / remembered vars).
    model.playerKeys = keyHandler

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .onPointerEvent(PointerEventType.Move) { show() }
            .onPointerEvent(PointerEventType.Scroll) { ev ->
                val dy = ev.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                if (dy != 0f) {
                    volume = (volume - (dy * 5).toInt()).coerceIn(0, 200)
                    muted = false
                    toast = "${S.audio} $volume%"
                }
            }
            .pointerHoverIcon(if (controls) PointerIcon.Default else hiddenCursor),
    ) {
        // The video.
        Canvas(
            Modifier.fillMaxSize().clipToBounds().pointerInput(request) {
                detectTapGestures(
                    onTap = { if (controls) { if (!currentItem.live) vp.togglePause(); show() } else show() },
                    onDoubleTap = { model.fullscreen = !model.fullscreen },
                )
            },
        ) {
            @Suppress("UNUSED_VARIABLE") val tick = frameTick
            val img = vp.frame() ?: return@Canvas
            val sw = (vp.visibleWidth.takeIf { it > 0 } ?: img.width).toFloat()
            val sh = (vp.visibleHeight.takeIf { it > 0 } ?: img.height).toFloat()
            if (sw <= 0f || sh <= 0f) return@Canvas
            val (dw, dh) = when (aspect) {
                Aspect.FILL -> size.width to size.height
                Aspect.FIT -> minOf(size.width / sw, size.height / sh).let { sw * it to sh * it }
                Aspect.ZOOM -> maxOf(size.width / sw, size.height / sh).let { sw * it to sh * it }
            }
            val x = (size.width - dw) / 2
            val y = (size.height - dh) / 2
            drawIntoCanvas { c ->
                c.nativeCanvas.drawImageRect(
                    img,
                    org.jetbrains.skia.Rect.makeWH(sw, sh),
                    org.jetbrains.skia.Rect.makeXYWH(x, y, dw, dh),
                    org.jetbrains.skia.SamplingMode.LINEAR,
                    null,
                    true,
                )
            }
        }

        if (vp.buffering && !vp.error) {
            CircularProgressIndicator(Modifier.align(Alignment.Center).size(56.dp), color = Accent, strokeWidth = 4.dp)
        }

        if (vp.error && (!item.live || retries >= 2)) {
            Column(
                Modifier.align(Alignment.Center).width(520.dp)
                    .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(20.dp)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(S.streamFailed, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton(S.retry, {
                        retries = 0
                        vp.play(source(item), item.userAgent.ifBlank { DEFAULT_USER_AGENT }, if (item.live) 0 else vp.time, Store.value.settings.subtitleScale)
                    }, icon = Icons.Rounded.Replay)
                    if (index < request.queue.lastIndex) SoftButton(S.next, { go(index + 1) }, icon = Icons.Rounded.SkipNext)
                    SoftButton(S.close, { close() }, icon = Icons.Rounded.Close)
                }
            }
        }

        // Controls.
        AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                TopBar(model, item, onBack = { close() }, modifier = Modifier.align(Alignment.TopCenter))
                BottomBar(
                    vp = vp,
                    item = item,
                    hasPrev = index > 0,
                    hasNext = index < request.queue.lastIndex,
                    volume = volume,
                    muted = muted,
                    speed = speed,
                    aspect = aspect,
                    fullscreen = model.fullscreen,
                    onPrev = { go(index - 1) },
                    onNext = { go(index + 1) },
                    onVolume = { volume = it; muted = false },
                    onMute = { muted = !muted },
                    onSpeed = { speed = it; vp.setRate(it); toast = "${S.speed} ${it}x" },
                    onAspect = {
                        aspect = Aspect.entries[(aspect.ordinal + 1) % Aspect.entries.size]
                        toast = when (aspect) { Aspect.FIT -> S.sizeFit; Aspect.ZOOM -> S.sizeZoom; Aspect.FILL -> S.sizeFill }
                    },
                    onChannels = { channelList = !channelList },
                    onFullscreen = { model.fullscreen = !model.fullscreen },
                    onMenu = { menuOpen = it; show() },
                    onSearchSubtitles = { subtitleSearch = true; menuOpen = true },
                    onSeek = { vp.seekTo(it); show() },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        // Live channel list on the side.
        AnimatedVisibility(
            channelList && item.live,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            ChannelPanel(request, index, onPick = { go(it); channelList = false }, onClose = { channelList = false })
        }

        if (subtitleSearch) {
            SubtitleSearchPanel(
                item = item,
                onPicked = { path ->
                    vp.loadSubtitle(path)
                    toast = S.subtitleLoaded
                    subtitleSearch = false
                    menuOpen = false
                },
                onClose = { subtitleSearch = false; menuOpen = false },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }

        if (numberTyped.isNotEmpty()) {
            Text(
                numberTyped,
                color = Color.White,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(40.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(16.dp)).padding(horizontal = 22.dp, vertical = 8.dp),
            )
        }

        toast?.let {
            Text(
                it,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center).padding(top = 140.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }

        if (countdown > 0 && index < request.queue.lastIndex) {
            val next = request.queue[index + 1]
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 36.dp, bottom = 150.dp).width(360.dp)
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(18.dp)).padding(18.dp),
            ) {
                Text(S.nextEpisodeIn(countdown), color = AccentLight, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(next.subtitle ?: next.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(S.playNow, { go(index + 1) }, icon = Icons.Rounded.PlayArrow)
                    SoftButton(S.cancel, { countdown = -1 })
                }
            }
        }
    }
}

@Composable
private fun TopBar(model: AppModel, item: PlayItem, onBack: () -> Unit, modifier: Modifier) {
    val epgVersion by Epg.version
    val nowNext = remember(item.url, epgVersion) { if (item.live) Epg.cached(item.url) else null }
    Row(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)))
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 48.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, S.back, onBack)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.live) {
                    Text(
                        S.badgeLive.uppercase(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(Color(0xFFE5484D), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    item.number?.let {
                        Text("$it", color = AccentLight, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                    }
                }
                Text(item.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val sub = item.subtitle ?: item.group.takeIf { item.live && it.isNotBlank() }
            if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            nowNext?.now?.let { now ->
                Spacer(Modifier.height(6.dp))
                Text(
                    "${S.nowOn} · ${Epg.timeRange(now)} · ${now.title}",
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.padding(top = 4.dp).width(320.dp).height(3.dp).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(now.progress(System.currentTimeMillis())).height(3.dp).background(Accent))
                }
            }
            nowNext?.next?.let { next ->
                Text(
                    "${S.nextOn} · ${Epg.timeRange(next)} · ${next.title}",
                    color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun BottomBar(
    vp: VideoPlayer,
    item: PlayItem,
    hasPrev: Boolean,
    hasNext: Boolean,
    volume: Int,
    muted: Boolean,
    speed: Float,
    aspect: Aspect,
    fullscreen: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onVolume: (Int) -> Unit,
    onMute: () -> Unit,
    onSpeed: (Float) -> Unit,
    onAspect: () -> Unit,
    onChannels: () -> Unit,
    onFullscreen: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onSearchSubtitles: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    // Media controls read left to right in every language.
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
                .padding(start = 28.dp, end = 28.dp, top = 56.dp, bottom = 22.dp),
        ) {
            if (!item.live && vp.length > 0) {
                var dragging by remember { mutableStateOf<Float?>(null) }
                val fraction = dragging ?: (vp.time.toFloat() / vp.length).coerceIn(0f, 1f)
                Slider(
                    value = fraction,
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { onSeek((it * vp.length).toLong()) }
                        dragging = null
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
                Row {
                    Text(formatTime((fraction * vp.length).toLong()), color = Color.White)
                    Spacer(Modifier.weight(1f))
                    Text("-" + formatTime(vp.length - (fraction * vp.length).toLong()), color = Color.White.copy(alpha = 0.7f))
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasPrev || hasNext) CircleButton(Icons.Rounded.SkipPrevious, S.previous, onPrev, enabled = hasPrev)
                if (!item.live) CircleButton(Icons.Rounded.Replay10, "-10s", { vp.seekBy(-10_000) })
                CircleButton(
                    if (vp.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    S.play,
                    { vp.togglePause() },
                    big = true,
                )
                if (!item.live) CircleButton(Icons.Rounded.Forward10, "+10s", { vp.seekBy(10_000) })
                if (hasPrev || hasNext) CircleButton(Icons.Rounded.SkipNext, S.next, onNext, enabled = hasNext)
                Spacer(Modifier.weight(1f))

                CircleButton(if (muted || volume == 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, S.mute, onMute)
                Slider(
                    value = if (muted) 0f else volume / 200f,
                    onValueChange = { onVolume((it * 200).toInt()) },
                    modifier = Modifier.width(130.dp),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Accent, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
                )
                TracksMenu(vp, item, onMenu, onSearchSubtitles)
                if (!item.live) SpeedMenu(speed, onSpeed, onMenu)
                CircleButton(Icons.Rounded.AspectRatio, S.pictureSize, onAspect)
                if (item.live) CircleButton(Icons.Rounded.ViewList, S.channelList, onChannels)
                CircleButton(
                    if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    if (fullscreen) S.exitFullscreen else S.fullscreen,
                    onFullscreen,
                )
            }
        }
    }
}

@Composable
private fun TracksMenu(vp: VideoPlayer, item: PlayItem, onMenu: (Boolean) -> Unit, onSearch: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        CircleButton(Icons.Rounded.Subtitles, "${S.audio} / ${S.subtitles}", { open = true; onMenu(true) })
        DropdownMenu(open, onDismissRequest = { open = false; onMenu(false) }) {
            @Suppress("UNUSED_VARIABLE") val v = vp.tracksVersion
            val audio = vp.audioTracks()
            val currentAudio = vp.audioTrack()
            MenuHeader(S.audio)
            if (audio.isEmpty()) DropdownMenuItem(text = { Text("—") }, onClick = {}, enabled = false)
            audio.forEach { t ->
                DropdownMenuItem(
                    text = { Text((if (t.id == currentAudio) "● " else "   ") + t.name) },
                    onClick = { vp.setAudioTrack(t.id); open = false; onMenu(false) },
                )
            }
            HorizontalDivider()
            val subs = vp.subtitleTracks()
            val currentSub = vp.subtitleTrack()
            MenuHeader(S.subtitles)
            DropdownMenuItem(
                text = { Text((if (currentSub < 0) "● " else "   ") + S.off) },
                onClick = { vp.setSubtitleTrack(-1); open = false; onMenu(false) },
            )
            subs.forEach { t ->
                DropdownMenuItem(
                    text = { Text((if (t.id == currentSub) "● " else "   ") + t.name) },
                    onClick = { vp.setSubtitleTrack(t.id); open = false; onMenu(false) },
                )
            }
            if (!item.live) {
                val saved = Subtitles.saved(item.url)
                if (saved.isNotEmpty()) {
                    HorizontalDivider()
                    MenuHeader(S.savedSubtitlesTitle)
                    saved.forEach { sub ->
                        DropdownMenuItem(
                            text = { Text("   ${sub.label} · ${java.io.File(sub.path).name.take(28)}") },
                            onClick = { vp.loadSubtitle(sub.path); open = false; onMenu(false) },
                        )
                    }
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(S.searchSubtitles, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                    onClick = { open = false; onSearch() },
                )
            }
        }
    }
}

@Composable
private fun SpeedMenu(speed: Float, onSpeed: (Float) -> Unit, onMenu: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        CircleButton(Icons.Rounded.Speed, S.speed, { open = true; onMenu(true) })
        DropdownMenu(open, onDismissRequest = { open = false; onMenu(false) }) {
            MenuHeader(S.speed)
            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                DropdownMenuItem(
                    text = { Text((if (s == speed) "● " else "   ") + "${s}x") },
                    onClick = { onSpeed(s); open = false; onMenu(false) },
                )
            }
        }
    }
}

@Composable
private fun MenuHeader(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun CircleButton(icon: ImageVector, label: String, onClick: () -> Unit, big: Boolean = false, enabled: Boolean = true) {
    val size = if (big) 64.dp else 46.dp
    Box(
        Modifier.size(size)
            .then(if (enabled) Modifier.interactive(CircleShape, onClick) else Modifier)
            .background(if (big) Accent else Color.White.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(if (big) 34.dp else 24.dp),
        )
    }
}

@Composable
private fun ChannelPanel(request: PlayRequest, current: Int, onPick: (Int) -> Unit, onClose: () -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
    val favorites = Store.value.favorites.toSet()
    Column(
        Modifier.width(420.dp).fillMaxHeight()
            .background(Color(0xF00D0A19))
            .padding(top = 18.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(S.channelList, color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            CircleButton(Icons.Rounded.Close, S.close, onClose)
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(request.queue, key = { i, it -> "$i|${it.url}" }) { i, ch ->
                ChannelRow(
                    com.badboda.iptv.data.Item(
                        id = ch.key ?: ch.url,
                        name = ch.title,
                        logo = ch.image,
                        group = ch.group,
                        url = ch.url,
                        kind = com.badboda.iptv.data.ContentKind.LIVE,
                        number = ch.number,
                    ),
                    favorite = ch.key != null && ch.key in favorites,
                    onFavorite = { ch.key?.let { Store.toggleFavorite(it) } },
                    onClick = { onPick(i) },
                    highlighted = i == current,
                )
            }
        }
    }
}

@Composable
private fun VlcMissing(model: AppModel) {
    DisposableEffect(Unit) {
        model.playerKeys = { e ->
            if (e.type == KeyEventType.KeyDown && e.key == Key.Escape) { model.player = null; true } else false
        }
        onDispose { model.playerKeys = null }
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(560.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF1B1630)).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(S.vlcMissing, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            VlcEngine.failure?.message?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(S.close, { model.player = null })
        }
    }
}
