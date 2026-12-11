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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.EmptyState
import com.badboda.iptv.ui.Pill
import com.badboda.iptv.ui.PosterCard
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SearchField

private enum class Sort { DEFAULT, NEWEST, AZ }

/** Movies or series: categories on the side, posters in a grid. */
@Composable
fun BrowseScreen(model: AppModel, kind: ContentKind) {
    val lib = model.library ?: return
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    val all = if (kind == ContentKind.MOVIE) lib.movies else lib.series
    val favorites = remember(state.favorites) { state.favorites.toSet() }
    val keyOf = { it: com.badboda.iptv.data.Item -> favKey(source.id, it) }

    val categories = remember(lib, kind, favorites.isEmpty()) {
        buildList {
            add(Category(GROUP_ALL, S.all, all.size))
            val favCount = all.count { keyOf(it) in favorites }
            if (favCount > 0) add(Category(GROUP_FAVORITES, S.favorites, favCount))
            addAll(categoriesOf(all))
        }
    }
    val group = if (kind == ContentKind.MOVIE) model.movieGroup else model.seriesGroup
    var query by remember(kind) { mutableStateOf("") }
    var sort by remember(kind) { mutableStateOf(Sort.DEFAULT) }
    val shown = remember(all, group, query, sort, favorites) {
        val list = filterByCategory(all, group, favorites, keyOf).filter { matches(it.name, query) }
        when (sort) {
            Sort.DEFAULT -> list
            Sort.NEWEST -> list.sortedByDescending { it.added }
            Sort.AZ -> list.sortedBy { it.name.lowercase() }
        }
    }

    Row(Modifier.fillMaxSize()) {
        CategoryColumn(categories, group, {
            if (kind == ContentKind.MOVIE) model.movieGroup = it else model.seriesGroup = it
        })
        Column(Modifier.weight(1f).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        categories.firstOrNull { it.id == (group ?: GROUP_ALL) }?.name
                            ?: if (kind == ContentKind.MOVIE) S.movies else S.series,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(S.itemsCount(shown.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SearchField(query, { query = it }, S.searchIn(if (kind == ContentKind.MOVIE) S.movies else S.series), Modifier.width(320.dp))
            }
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Pill(S.sortDefault, sort == Sort.DEFAULT, { sort = Sort.DEFAULT })
                Pill(S.sortNewest, sort == Sort.NEWEST, { sort = Sort.NEWEST })
                Pill(S.sortAz, sort == Sort.AZ, { sort = Sort.AZ })
            }
            if (shown.isEmpty()) {
                EmptyState(S.empty, icon = Icons.Rounded.Movie)
            } else {
                val gridState = rememberLazyGridState()
                LaunchedEffect(group, query, sort) { gridState.scrollToItem(0) }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(158.dp),
                    state = gridState,
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    items(shown, key = { it.id }) { item ->
                        PosterCard(
                            title = item.name,
                            image = item.logo,
                            kind = kind,
                            caption = item.group.takeIf { it.isNotBlank() && group != it },
                            favorite = keyOf(item) in favorites,
                            progress = if (kind == ContentKind.MOVIE) {
                                state.resume[item.url]?.progress ?: if (item.url in state.watched) 1f else null
                            } else null,
                            onClick = {
                                model.open(if (kind == ContentKind.MOVIE) Route.MovieDetails(item) else Route.SeriesDetails(item))
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(0.dp))
        }
    }
}
