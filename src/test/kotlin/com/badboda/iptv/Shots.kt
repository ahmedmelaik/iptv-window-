@file:OptIn(ExperimentalComposeUiApi::class)

package com.badboda.iptv

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Language
import com.badboda.iptv.data.ResumeEntry
import com.badboda.iptv.data.Source
import com.badboda.iptv.data.SourceType
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.ThemeMode
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.Lang
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.Tab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * Renders the app's main screens off screen (no window, no VLC) with the made-up demo playlist,
 * so every change can be looked at before it ships. Usage: shots <output dir>.
 */
fun main(args: Array<String>) {
    try {
        runShots(args)
    } catch (e: Throwable) {
        e.printStackTrace()
        System.exit(1)
    }
    System.exit(0)
}

private fun runShots(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "shots").apply { mkdirs() }
    val demoDir = File(out.parentFile ?: File("."), "build/demo").apply { mkdirs() }
    // Copy the demo playlist and pictures out of the classpath.
    val names = listOf("demo.m3u") + (0..15).flatMap { listOf("l$it.png", "m$it.png") } + (0..7).map { "s$it.png" }
    for (n in names) {
        val res = Thread.currentThread().contextClassLoader.getResourceAsStream("demo/$n") ?: continue
        File(demoDir, n).outputStream().use { res.copyTo(it) }
    }

    val model = AppModel(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    val scene = ImageComposeScene(width = 1440, height = 900, density = Density(1f)) { Root(model) }
    var clock = 0L

    fun settle(ms: Long = 1500) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            Snapshot.sendApplyNotifications()
            clock += 100_000_000L
            scene.render(clock)
            Thread.sleep(40)
        }
    }

    fun shot(name: String, ms: Long = 1800) {
        settle(ms)
        Snapshot.sendApplyNotifications()
        clock += 16_000_000L
        val image = scene.render(clock)
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("encode failed")
        File(out, "$name.png").writeBytes(data.bytes)
        println("shot: $name")
    }

    Store.settings { it.copy(theme = ThemeMode.DARK, language = Language.EN) }
    Lang.apply(Language.EN)
    shot("01-welcome")

    val demo = Store.saveSource(
        Source(id = "demo", name = "Badboda Demo", type = SourceType.M3U, url = "demo://" + File(demoDir, "demo.m3u").absolutePath),
    )
    var waited = 0
    settle(500)
    println("after save: active=${Store.value.active?.id} loading=${model.loading} lib=${model.library?.live?.size} err=${model.error}")
    if (model.library == null && !model.loading) model.load(demo)
    while (model.library == null && waited < 40) {
        settle(500); waited++
        println("waiting: loading=${model.loading} lib=${model.library?.live?.size} err=${model.error}")
    }
    val lib = model.library ?: error("demo playlist didn't load: ${model.error}")
    // Some history so Home has its rows.
    lib.live.take(5).forEach { Store.addRecent(favKey(demo.id, it)) }
    listOf(lib.live[0], lib.live[3], lib.movies[2], lib.movies[5], lib.series[1]).forEach { Store.toggleFavorite(favKey(demo.id, it)) }
    lib.movies.take(3).forEachIndexed { i, m ->
        Store.savePosition(ResumeEntry(m.url, m.name, m.logo, (20 + i * 15) * 60_000L, 110 * 60_000L, System.currentTimeMillis() - i * 1000))
    }
    shot("02-home")

    model.selectTab(Tab.LIVE); shot("03-live")
    model.selectTab(Tab.MOVIES); shot("04-movies")
    model.open(Route.MovieDetails(lib.movies[0])); shot("05-movie")
    model.selectTab(Tab.SERIES)
    val series = lib.series.first { it.kind == ContentKind.SERIES }
    // Mark a couple of episodes so the watched / resume marks show.
    Store.setWatched("${series.url}?s=1&e=1", true)
    Store.setWatched("${series.url}?s=1&e=2", true)
    Store.savePosition(ResumeEntry("${series.url}?s=1&e=3", series.name, series.logo, 18 * 60_000L, 44 * 60_000L, System.currentTimeMillis()))
    model.open(Route.SeriesDetails(series))
    shot("06-series")
    model.selectTab(Tab.FAVORITES); shot("07-favorites")
    com.badboda.iptv.data.Downloads.add(lib.movies[3].url, lib.movies[3].name, lib.movies[3].name, lib.movies[3].name, image = lib.movies[3].logo)
    com.badboda.iptv.data.Downloads.add("${series.url}?s=1&e=3", series.name, series.name, "S01E03 - Chapter 3", subtitle = "S1 · E3 · Chapter 3", image = series.logo)
    model.selectTab(Tab.DOWNLOADS); shot("07b-downloads", 3000)
    model.selectTab(Tab.SETTINGS); shot("08-settings")

    Store.settings { it.copy(language = Language.AR) }
    Lang.apply(Language.AR)
    model.selectTab(Tab.HOME); shot("09-home-arabic")
    model.selectTab(Tab.LIVE); shot("10-live-arabic")

    Store.settings { it.copy(theme = ThemeMode.LIGHT, language = Language.EN) }
    Lang.apply(Language.EN)
    model.selectTab(Tab.HOME); shot("11-home-light")
    model.selectTab(Tab.MOVIES); shot("12-movies-light")

    // Cinematic layout.
    Store.settings { it.copy(theme = ThemeMode.DARK, layout = com.badboda.iptv.data.LayoutStyle.CINEMATIC) }
    model.selectTab(Tab.HOME); shot("15-cinematic-home", 2500)
    model.selectTab(Tab.MOVIES); shot("16-cinematic-movies")
    model.open(Route.MovieDetails(lib.movies[1])); shot("17-cinematic-movie")
    Store.settings { it.copy(language = Language.AR) }
    Lang.apply(Language.AR)
    model.selectTab(Tab.HOME); shot("18-cinematic-home-arabic", 2500)
    Store.settings { it.copy(language = Language.EN, layout = com.badboda.iptv.data.LayoutStyle.GLASS) }
    Lang.apply(Language.EN)

    Store.settings { it.copy(theme = ThemeMode.DARK) }
    model.selectTab(Tab.HOME)
    val video = args.getOrNull(1)?.let { File(it) }?.takeIf { it.exists() }
    if (video != null) {
        // A real file through VLC: checks that frames reach the screen.
        model.playUrl("Test video", video.absolutePath, null, 0)
        shot("13-player-vod", 6000)
        val vp = com.badboda.iptv.player.VideoPlayer.current
        println("player: $vp failure=${com.badboda.iptv.player.VlcEngine.failure} mean=${vp?.pixelMean()}")
        vp?.togglePause()
        shot("13b-player-paused", 2000)
        model.player = null
        settle(500)
        model.playLive(lib.live.take(5).map { it.copy(url = video.absolutePath) }, 1)
        shot("14-player-live", 5000)
        println("player: ${com.badboda.iptv.player.VideoPlayer.current}")
        model.player = null
    } else {
        model.playLive(lib.live, 2); shot("13-player-no-vlc", 2500)
        model.player = null
    }

    scene.close()
    println("done: ${out.absolutePath}")
    System.exit(0)
}
