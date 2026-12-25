package com.badboda.iptv

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.badboda.iptv.data.Core
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.ThemeMode
import com.badboda.iptv.player.VlcEngine
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.BadbodaApp
import com.badboda.iptv.ui.Lang
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.theme.BadbodaTheme
import okio.Path.Companion.toOkioPath
import java.io.File

fun main(args: Array<String>) {
    // "--play <file or url>": opens the player on it at start (used by the CI check on Windows).
    val playOnStart = args.indexOf("--play").takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
    Lang.apply(Store.value.settings.language)
    VlcEngine.warmUp()
    com.badboda.iptv.data.CloudSync.init()
    com.badboda.iptv.data.Downloads.start()
    application {
        val windowState = rememberWindowState(
            size = DpSize(1360.dp, 860.dp),
            position = WindowPosition.Aligned(androidx.compose.ui.Alignment.Center),
        )
        val scope = rememberCoroutineScope()
        val model = remember { AppModel(scope) }

        if (playOnStart != null) {
            LaunchedEffect(Unit) {
                model.playUrl(File(playOnStart).name, playOnStart, null, 0L)
                // Leave a note of what the player saw, for the CI log.
                kotlinx.coroutines.delay(10_000)
                runCatching {
                    File(Core.dir, "selftest.txt").writeText(
                        "player=${com.badboda.iptv.player.VideoPlayer.current} vlcFailure=${VlcEngine.failure}\n",
                    )
                }
            }
        }

        LaunchedEffect(model.fullscreen) {
            windowState.placement = if (model.fullscreen) WindowPlacement.Fullscreen else WindowPlacement.Floating
        }

        Window(
            onCloseRequest = {
                model.player = null
                Store.flush()
                exitApplication()
            },
            state = windowState,
            title = S.appName,
            icon = painterResource("icon.png"),
            onPreviewKeyEvent = { e ->
                val player = model.playerKeys
                when {
                    player != null -> player(e)
                    e.type == KeyEventType.KeyDown && e.key == Key.Escape -> model.back()
                    e.type == KeyEventType.KeyDown && e.key == Key.F11 -> {
                        model.fullscreen = !model.fullscreen; true
                    }
                    else -> false
                }
            },
        ) {
            window.minimumSize = java.awt.Dimension(960, 600)
            Root(model)
        }
    }
}

@Composable
fun Root(model: AppModel) {
    setSingletonImageLoaderFactory { context -> imageLoader(context) }
    val state by Store.state.collectAsState()
    val settings = state.settings
    LaunchedEffect(settings.language) { Lang.apply(settings.language) }
    val dark = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val arabic = Lang.arabic
    BadbodaTheme(dark = dark, amoled = settings.theme == ThemeMode.AMOLED, arabic = arabic, lightEffects = settings.lightEffects) {
        CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            BadbodaApp(model)
        }
    }
}

fun imageLoader(context: PlatformContext): ImageLoader =
    ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { Core.http })) }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.2).build() }
        .diskCache {
            DiskCache.Builder()
                .directory(File(Core.cacheDir, "images").toOkioPath())
                .maxSizeBytes(300L * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()
