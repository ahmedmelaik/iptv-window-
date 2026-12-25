package com.badboda.iptv.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import java.io.File
import java.util.concurrent.Executors

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

@Serializable
enum class Language { AUTO, AR, EN }

/** How the app is laid out: floating glass panel, or full-screen "cinematic" (Apple TV style). */
@Serializable
enum class LayoutStyle { GLASS, CINEMATIC }

/** A movie / episode the user stopped in the middle of. */
@Serializable
data class ResumeEntry(
    val url: String,
    val title: String,
    val image: String? = null,
    val position: Long,
    val duration: Long,
    val time: Long,
) {
    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
}

@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.DARK,
    val layout: LayoutStyle = LayoutStyle.GLASS,
    val language: Language = Language.AUTO,
    val tmdbToken: String = "",
    val volume: Int = 100,
    val openLastChannel: Boolean = false,
    val lightEffects: Boolean = false,
    /** Where downloads go (a folder per title inside); empty = Videos\Bod TV. */
    val downloadDir: String = "",
    /** Subtitle size in percent (VLC's text scale). */
    val subtitleScale: Int = 100,
    val openSubtitlesKey: String = "",
    val openSubtitlesUser: String = "",
    val openSubtitlesPass: String = "",
    /** Languages to search subtitles in. */
    val subtitleLanguages: List<String> = listOf("ar", "en"),
)

/** Everything the app remembers, kept in one small JSON file. */
@Serializable
data class AppState(
    val sources: List<Source> = emptyList(),
    val activeId: String? = null,
    /** "sourceId|itemId", oldest first. */
    val favorites: List<String> = emptyList(),
    val resume: Map<String, ResumeEntry> = emptyMap(),
    /** Stream urls watched to the end. */
    val watched: Set<String> = emptySet(),
    /** "sourceId|itemId" of live channels, newest first. */
    val recent: List<String> = emptyList(),
    val settings: Settings = Settings(),
    /** TMDB title picked by hand: "movie:Title" / "tv:Title" → id (-1 = none). */
    val tmdbOverrides: Map<String, Int> = emptyMap(),
    /** When each favorite / watched mark / removed position last changed here ("f:key", "w:url", "r:url"), for sync. */
    val times: Map<String, Long> = emptyMap(),
    /** Online subtitles saved per video url (newest first). */
    val savedSubtitles: Map<String, List<SavedSubtitle>> = emptyMap(),
) {
    val active: Source? get() = sources.firstOrNull { it.id == activeId } ?: sources.firstOrNull()
}

@Serializable
data class SavedSubtitle(val path: String, val language: String, val label: String)

object Store {
    private val file get() = File(Core.dir, "state.json")
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "store-writer").apply { isDaemon = true } }

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppState> = _state.asStateFlow()
    val value: AppState get() = _state.value

    private fun load(): AppState =
        runCatching { Core.json.decodeFromString<AppState>(file.readText()) }.getOrNull() ?: AppState()

    fun edit(change: (AppState) -> AppState) {
        _state.update(change)
        val snapshot = _state.value
        writer.execute {
            runCatching { file.writeTextSafely(Core.json.encodeToString(AppState.serializer(), snapshot)) }
        }
    }

    /** Waits (briefly) for the last change to reach the disk; called when the app closes. */
    fun flush() {
        runCatching { writer.submit {}.get(3, java.util.concurrent.TimeUnit.SECONDS) }
    }

    /** Saves (or updates) a playlist and makes it active; returns it with its stable id. */
    fun saveSource(source: Source): Source {
        val saved = source.copy(id = if (source.id == "demo") "demo" else stableSourceId(source))
        edit { s ->
            val i = s.sources.indexOfFirst { it.id == source.id || it.id == saved.id }
            val list = s.sources.filterNot { it.id == source.id || it.id == saved.id }.toMutableList()
            if (i in 0..list.size) list.add(i, saved) else list.add(saved)
            val favs = if (source.id != saved.id && source.id.isNotEmpty()) {
                s.favorites.map { if (it.startsWith("${source.id}|")) saved.id + it.removePrefix(source.id) else it }
            } else s.favorites
            s.copy(sources = list, activeId = saved.id, favorites = favs)
        }
        return saved
    }

    fun deleteSource(id: String) = edit { s ->
        val list = s.sources.filterNot { it.id == id }
        s.copy(
            sources = list,
            activeId = if (s.activeId == id) list.firstOrNull()?.id else s.activeId,
            favorites = s.favorites.filterNot { it.startsWith("$id|") },
            recent = s.recent.filterNot { it.startsWith("$id|") },
        )
    }

    fun setActive(id: String) = edit { it.copy(activeId = id) }

    fun toggleFavorite(key: String) {
        val on = key !in value.favorites
        val t = System.currentTimeMillis()
        edit { s ->
            s.copy(
                favorites = if (on) s.favorites + key else s.favorites - key,
                times = s.times + ("f:$key" to t),
            )
        }
        CloudSync.favoriteChanged(key, on, t)
    }

    /** From another device: no sync push. */
    internal fun applyFavorite(key: String, on: Boolean, t: Long) = edit { s ->
        val has = key in s.favorites
        s.copy(
            favorites = when {
                on && !has -> s.favorites + key
                !on && has -> s.favorites - key
                else -> s.favorites
            },
            times = s.times + ("f:$key" to t),
        )
    }

    fun addRecent(key: String) = edit { s -> s.copy(recent = (listOf(key) + (s.recent - key)).take(20)) }

    fun settings(change: (Settings) -> Settings) = edit { it.copy(settings = change(it.settings)) }

    /** [final]: the viewer left the video, so the cloud gets it now (else at most once a minute). */
    fun savePosition(entry: ResumeEntry, final: Boolean = false) {
        val done = entry.duration > 0 && entry.position > entry.duration * 0.92
        val t = entry.time
        when {
            done -> {
                val had = entry.url in value.resume
                edit { s ->
                    s.copy(
                        resume = s.resume - entry.url,
                        watched = s.watched + entry.url,
                        times = s.times + ("w:${entry.url}" to t) + ("r:${entry.url}" to t),
                    )
                }
                if (had) CloudSync.resumeRemoved(entry.url, t)
                CloudSync.watchedChanged(entry.url, true, t)
            }
            entry.position < 15_000 -> {
                if (entry.url in value.resume) removeResume(entry.url)
            }
            else -> {
                edit { s ->
                    s.copy(resume = (s.resume + (entry.url to entry)).entries
                        .sortedByDescending { it.value.time }.take(200).associate { it.key to it.value })
                }
                CloudSync.resumeSaved(entry, force = final)
            }
        }
    }

    fun removeResume(url: String) {
        val t = System.currentTimeMillis()
        edit { it.copy(resume = it.resume - url, times = it.times + ("r:$url" to t)) }
        CloudSync.resumeRemoved(url, t)
    }

    fun setWatched(url: String, on: Boolean) {
        val t = System.currentTimeMillis()
        val had = url in value.resume
        edit { s ->
            s.copy(
                watched = if (on) s.watched + url else s.watched - url,
                resume = if (on) s.resume - url else s.resume,
                times = s.times + ("w:$url" to t),
            )
        }
        CloudSync.watchedChanged(url, on, t)
        if (on && had) CloudSync.resumeRemoved(url, t)
    }

    internal fun applyWatched(url: String, on: Boolean, t: Long) = edit { s ->
        s.copy(watched = if (on) s.watched + url else s.watched - url, times = s.times + ("w:$url" to t))
    }

    internal fun applyResume(entry: ResumeEntry) = edit { s ->
        s.copy(resume = (s.resume + (entry.url to entry)).entries
            .sortedByDescending { it.value.time }.take(200).associate { it.key to it.value })
    }

    internal fun applyResumeRemoved(url: String, t: Long) = edit { s ->
        s.copy(resume = s.resume - url, times = s.times + ("r:$url" to t))
    }

    /** When this url's position / removal last changed here. */
    fun resumeTime(url: String): Long = maxOf(value.resume[url]?.time ?: 0L, value.times["r:$url"] ?: 0L)

    fun saveSubtitle(url: String, sub: SavedSubtitle) = edit { s ->
        val list = listOf(sub) + (s.savedSubtitles[url].orEmpty().filter { it.path != sub.path })
        list.drop(4).forEach { runCatching { File(it.path).delete() } }
        s.copy(savedSubtitles = s.savedSubtitles + (url to list.take(4)))
    }
}
