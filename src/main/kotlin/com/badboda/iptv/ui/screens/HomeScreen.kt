package com.badboda.iptv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.PosterCard
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SectionTitle
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.Tab
import com.badboda.iptv.ui.WideCard
import com.badboda.iptv.ui.ago

@Composable
fun HomeScreen(model: AppModel) {
    val lib = model.library ?: return
    val state by Store.state.collectAsState()
    val source = state.active ?: return

    val resume = remember(state.resume) { state.resume.values.sortedByDescending { it.time }.take(20) }
    val liveByKey = remember(lib) { lib.live.associateBy { favKey(source.id, it) } }
    val recent = remember(state.recent, lib) { state.recent.mapNotNull { liveByKey[it] } }
    val allByKey = remember(lib) { (lib.live + lib.movies + lib.series).associateBy { favKey(source.id, it) } }
    val favorites = remember(state.favorites, lib) { state.favorites.asReversed().mapNotNull { allByKey[it] }.take(30) }
    val newMovies = remember(lib) { newest(lib.movies) }
    val newSeries = remember(lib) { newest(lib.series) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(source.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${S.live} ${"%,d".format(lib.live.size)} · ${S.movies} ${"%,d".format(lib.movies.size)} · ${S.series} ${"%,d".format(lib.series.size)} · ${S.updatedAgo(ago(lib.updatedAt))}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SoftButton(S.refresh, onClick = { model.load(source, force = true) }, icon = Icons.Rounded.Refresh)
            }
        }
        if (resume.isNotEmpty()) item {
            Shelf(S.continueWatching) {
                items(resume, key = { it.url }) { r ->
                    WideCard(
                        title = r.title,
                        image = r.image,
                        subtitle = com.badboda.iptv.ui.formatTime(r.position) + " / " + com.badboda.iptv.ui.formatTime(r.duration),
                        progress = r.progress,
                        modifier = Modifier.width(280.dp),
                        onClick = { model.playUrl(r.title, r.url, r.image, r.position) },
                    )
                }
            }
        }
        if (recent.isNotEmpty()) item {
            Shelf(S.recentChannels) {
                items(recent, key = { it.id }) { ch ->
                    WideCard(
                        title = ch.name,
                        image = ch.logo,
                        fit = true,
                        modifier = Modifier.width(220.dp),
                        onClick = { model.playLive(recent, recent.indexOf(ch)) },
                    )
                }
            }
        }
        if (favorites.isNotEmpty()) item {
            Shelf(S.favorites, onAll = { model.selectTab(Tab.FAVORITES) }) {
                items(favorites, key = { it.id }) { item -> ItemCard(model, item, favorites) }
            }
        }
        if (newMovies.isNotEmpty()) item {
            Shelf(S.newMovies, onAll = { model.selectTab(Tab.MOVIES) }) {
                items(newMovies, key = { it.id }) { item -> ItemCard(model, item, newMovies) }
            }
        }
        if (newSeries.isNotEmpty()) item {
            Shelf(S.newSeries, onAll = { model.selectTab(Tab.SERIES) }) {
                items(newSeries, key = { it.id }) { item -> ItemCard(model, item, newSeries) }
            }
        }
    }
}

private fun newest(list: List<Item>): List<Item> =
    if (list.any { it.added > 0 }) list.sortedByDescending { it.added }.take(24) else list.takeLast(24).reversed()

@Composable
private fun Shelf(
    title: String,
    onAll: (() -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column {
        SectionTitle(title, Modifier.padding(horizontal = 28.dp)) {
            if (onAll != null) SoftButton(S.viewAll, onClick = onAll)
        }
        Spacer(Modifier.height(14.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
    }
}

/** A card that opens / plays the right way for its kind. */
@Composable
fun ItemCard(model: AppModel, item: Item, siblings: List<Item>, modifier: Modifier = Modifier.width(160.dp)) {
    val state by Store.state.collectAsState()
    when (item.kind) {
        ContentKind.LIVE -> WideCard(
            title = item.name,
            image = item.logo,
            fit = true,
            modifier = Modifier.width(220.dp),
            onClick = {
                val channels = siblings.filter { it.kind == ContentKind.LIVE }
                model.playLive(channels, channels.indexOf(item))
            },
        )
        ContentKind.MOVIE -> PosterCard(
            title = item.name,
            image = item.logo,
            kind = item.kind,
            progress = state.resume[item.url]?.progress ?: if (item.url in state.watched) 1f else null,
            modifier = modifier,
            onClick = { model.open(Route.MovieDetails(item)) },
        )
        ContentKind.SERIES -> PosterCard(
            title = item.name,
            image = item.logo,
            kind = item.kind,
            modifier = modifier,
            onClick = { model.open(Route.SeriesDetails(item)) },
        )
    }
}
