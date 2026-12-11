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
    val language: Language = Language.AUTO,
    val tmdbToken: String = "",
    val volume: Int = 100,
    val openLastChannel: Boolean = false,
    val lightEffects: Boolean = false,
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
) {
    val active: Source? get() = sources.firstOrNull { it.id == activeId } ?: sources.firstOrNull()
}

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

    fun toggleFavorite(key: String) = edit { s ->
        s.copy(favorites = if (key in s.favorites) s.favorites - key else s.favorites + key)
    }

    fun addRecent(key: String) = edit { s -> s.copy(recent = (listOf(key) + (s.recent - key)).take(20)) }

    fun settings(change: (Settings) -> Settings) = edit { it.copy(settings = change(it.settings)) }

    fun savePosition(entry: ResumeEntry) = edit { s ->
        val done = entry.duration > 0 && entry.position > entry.duration * 0.92
        if (done) {
            s.copy(resume = s.resume - entry.url, watched = s.watched + entry.url)
        } else if (entry.position < 15_000) {
            s.copy(resume = s.resume - entry.url)
        } else {
            s.copy(resume = (s.resume + (entry.url to entry)).entries
                .sortedByDescending { it.value.time }.take(200).associate { it.key to it.value })
        }
    }

    fun removeResume(url: String) = edit { it.copy(resume = it.resume - url) }

    fun setWatched(url: String, on: Boolean) = edit { s ->
        s.copy(watched = if (on) s.watched + url else s.watched - url, resume = if (on) s.resume - url else s.resume)
    }
}
