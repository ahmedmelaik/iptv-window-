package com.badboda.iptv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.KeyEvent
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Episode
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Library
import com.badboda.iptv.data.Repository
import com.badboda.iptv.data.Source
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class Tab { HOME, LIVE, MOVIES, SERIES, FAVORITES, SEARCH, DOWNLOADS, SETTINGS }

/** Pages opened on top of a tab. */
sealed interface Route {
    data class MovieDetails(val item: Item) : Route
    data class SeriesDetails(val item: Item) : Route
    data class EditSource(val source: Source?) : Route
}

/** One thing the player can play. */
data class PlayItem(
    val title: String,
    val url: String,
    val image: String?,
    val live: Boolean,
    val subtitle: String? = null,
    /** "sourceId|itemId" for live channels (recent channels, favorites). */
    val key: String? = null,
    val number: Int? = null,
    val group: String = "",
    val userAgent: String = "",
    /** Episodes: for finding subtitles online. */
    val season: Int? = null,
    val episode: Int? = null,
)

data class PlayRequest(val queue: List<PlayItem>, val index: Int, val startAt: Long = 0L)

/** The app's screen state: which tab / page is open, the loaded playlist and the player. */
class AppModel(val scope: CoroutineScope) {
    val repo = Repository()

    var library by mutableStateOf<Library?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var error by mutableStateOf<Throwable?>(null)
        private set

    var tab by mutableStateOf(Tab.HOME)
        private set
    val stack = mutableStateListOf<Route>()
    var player by mutableStateOf<PlayRequest?>(null)
    var fullscreen by mutableStateOf(false)

    /** The search box at the top of the panel. */
    var searchQuery by mutableStateOf("")

    /** Set while the player is open: it gets every key first. */
    var playerKeys: ((KeyEvent) -> Boolean)? = null

    /** Live screen: the category chosen last time, kept while switching tabs. */
    var liveGroup by mutableStateOf<String?>(null)
    var movieGroup by mutableStateOf<String?>(null)
    var seriesGroup by mutableStateOf<String?>(null)

    private var loadJob: Job? = null
    private var autoOpenedLast = false

    fun selectTab(t: Tab) {
        stack.clear()
        if (t == Tab.LIVE && tab != Tab.LIVE) maybeOpenLastChannel()
        tab = t
    }

    fun open(route: Route) { stack.add(route) }

    /** Esc / back: closes the top page. Returns false when there was nothing to close. */
    fun back(): Boolean {
        if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); return true }
        if (tab != Tab.HOME) { tab = Tab.HOME; return true }
        return false
    }

    fun load(source: Source, force: Boolean = false) {
        loadJob?.cancel()
        loadJob = scope.launch {
            error = null
            if (library?.sourceId != source.id) library = null
            try {
                if (!force) {
                    val cached = repo.cachedLibrary(source)
                    if (cached != null) {
                        library = cached
                        if (!repo.isStale(cached)) return@launch
                        refreshing = true
                        runCatching { repo.library(source, force = true) }.onSuccess { library = it }
                        return@launch
                    }
                    loading = true
                    library = repo.library(source, force = false)
                } else {
                    if (library == null) loading = true else refreshing = true
                    library = repo.library(source, force = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (library == null) error = e
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    fun clearLibrary() {
        loadJob?.cancel()
        library = null
        error = null
    }

    // ---- Playing ----

    private fun source(): Source? = Store.value.active

    fun liveItem(item: Item): PlayItem {
        val s = source()
        return PlayItem(
            title = item.name,
            url = item.url,
            image = item.logo,
            live = true,
            key = s?.let { favKey(it.id, item) },
            number = item.number,
            group = item.group,
            userAgent = s?.userAgent.orEmpty(),
        )
    }

    /** Plays a channel; the list it was picked from becomes the channel up / down order. */
    fun playLive(channels: List<Item>, index: Int) {
        if (channels.isEmpty()) return
        val queue = channels.map { liveItem(it) }
        player = PlayRequest(queue, index.coerceIn(0, queue.lastIndex))
    }

    fun playMovie(item: Item, startAt: Long = 0L) {
        val s = source()
        player = PlayRequest(
            listOf(PlayItem(item.name, item.url, item.logo, live = false, userAgent = s?.userAgent.orEmpty(), key = s?.let { favKey(it.id, item) })),
            0,
            startAt,
        )
    }

    fun playEpisodes(series: Item, episodes: List<Episode>, index: Int, startAt: Long = 0L) {
        val s = source()
        val queue = episodes.map { e ->
            PlayItem(
                title = series.name,
                subtitle = "S${e.season} · E${e.number} · ${e.title}",
                url = e.url,
                image = e.image ?: series.logo,
                live = false,
                userAgent = s?.userAgent.orEmpty(),
                season = e.season,
                episode = e.number,
            )
        }
        player = PlayRequest(queue, index, startAt)
    }

    fun downloadMovie(item: Item) {
        com.badboda.iptv.data.Downloads.add(
            url = item.url, title = item.name, folder = item.name, fileBase = item.name,
            image = item.logo, userAgent = source()?.userAgent.orEmpty(),
        )
    }

    fun downloadEpisode(series: Item, e: Episode) {
        val code = "S%02dE%02d".format(e.season, e.number)
        com.badboda.iptv.data.Downloads.add(
            url = e.url, title = series.name, folder = series.name, fileBase = "$code - ${e.title}",
            subtitle = "S${e.season} · E${e.number} · ${e.title}", image = e.image ?: series.logo,
            userAgent = source()?.userAgent.orEmpty(),
        )
    }

    fun playUrl(title: String, url: String, image: String?, startAt: Long, subtitle: String? = null) {
        val s = source()
        val (season, episode) = subtitle?.let { Regex("""S(\d+) · E(\d+)""").find(it) }
            ?.destructured?.let { (a, b) -> a.toIntOrNull() to b.toIntOrNull() } ?: (null to null)
        player = PlayRequest(
            listOf(PlayItem(title, url, image, live = false, subtitle = subtitle, userAgent = s?.userAgent.orEmpty(), season = season, episode = episode)),
            0,
            startAt,
        )
    }

    /** "Open Live on the last channel": once per start, when entering the Live tab. */
    private fun maybeOpenLastChannel() {
        if (autoOpenedLast || !Store.value.settings.openLastChannel) return
        val lib = library ?: return
        val key = Store.value.recent.firstOrNull() ?: return
        val s = source() ?: return
        val i = lib.live.indexOfFirst { favKey(s.id, it) == key }
        if (i < 0) return
        autoOpenedLast = true
        playLive(lib.live, i)
    }

    fun itemsFor(kind: ContentKind): List<Item> {
        val lib = library ?: return emptyList()
        return when (kind) {
            ContentKind.LIVE -> lib.live
            ContentKind.MOVIE -> lib.movies
            ContentKind.SERIES -> lib.series
        }
    }
}
