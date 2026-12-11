package com.badboda.iptv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.EmptyState
import com.badboda.iptv.ui.PosterCard
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SearchField
import com.badboda.iptv.ui.SectionTitle
import com.badboda.iptv.ui.TitleFallback
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.softCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun FavoritesScreen(model: AppModel) {
    val lib = model.library ?: return
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    val byKey = remember(lib) { (lib.live + lib.movies + lib.series).associateBy { favKey(source.id, it) } }
    val favs = remember(state.favorites, lib) { state.favorites.mapNotNull { byKey[it] } }
    if (favs.isEmpty()) {
        EmptyState(S.favorites, S.favoritesHint, icon = Icons.Rounded.FavoriteBorder)
        return
    }
    ItemsGrid(
        model,
        title = S.favorites,
        sections = listOf(
            S.live to favs.filter { it.kind == ContentKind.LIVE },
            S.movies to favs.filter { it.kind == ContentKind.MOVIE },
            S.series to favs.filter { it.kind == ContentKind.SERIES },
        ),
    )
}

@Composable
fun SearchScreen(model: AppModel) {
    val lib = model.library ?: return
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Pair<String, List<Item>>>>(emptyList()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(query, lib) {
        delay(220)
        val q = query.trim()
        results = if (q.length < 2) emptyList() else withContext(Dispatchers.Default) {
            listOf(
                S.live to lib.live.filter { matches(it.name, q) }.take(60),
                S.movies to lib.movies.filter { matches(it.name, q) }.take(120),
                S.series to lib.series.filter { matches(it.name, q) }.take(120),
            )
        }
    }
    Column(Modifier.fillMaxSize()) {
        SearchField(
            query, { query = it }, S.searchHint,
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 24.dp).focusRequester(focus),
        )
        when {
            query.trim().length < 2 -> EmptyState(S.search, S.typeToSearch)
            results.all { it.second.isEmpty() } -> EmptyState(S.noResults, icon = Icons.Rounded.SearchOff)
            else -> ItemsGrid(model, title = null, sections = results)
        }
    }
}

/** Sections of channels / posters in one scrolling grid. */
@Composable
private fun ItemsGrid(model: AppModel, title: String?, sections: List<Pair<String, List<Item>>>) {
    val state by Store.state.collectAsState()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(158.dp),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (title != null) header { Text(title, style = MaterialTheme.typography.headlineMedium) }
        for ((name, list) in sections) {
            if (list.isEmpty()) continue
            header { SectionTitle("$name  ·  ${list.size}", Modifier.padding(top = 8.dp)) }
            items(list, key = { name + it.id }) { item ->
                when (item.kind) {
                    ContentKind.LIVE -> ChannelTile(item) {
                        val channels = list.filter { it.kind == ContentKind.LIVE }
                        model.playLive(channels, channels.indexOf(item))
                    }
                    ContentKind.MOVIE -> PosterCard(
                        item.name, item.logo, kind = item.kind,
                        progress = state.resume[item.url]?.progress ?: if (item.url in state.watched) 1f else null,
                        onClick = { model.open(Route.MovieDetails(item)) },
                    )
                    ContentKind.SERIES -> PosterCard(item.name, item.logo, kind = item.kind, onClick = { model.open(Route.SeriesDetails(item)) })
                }
            }
        }
    }
}

private fun LazyGridScope.header(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun ChannelTile(item: Item, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).softCard(shape, 14.dp).interactive(shape, onClick)
                .background(Color.White.copy(alpha = 0.03f)),
        ) {
            RemoteImage(item.logo, Modifier.matchParentSize().padding(18.dp), contentScale = ContentScale.Fit) {
                TitleFallback(item.name, item.kind)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(158.dp))
    }
}
