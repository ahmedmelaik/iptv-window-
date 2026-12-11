package com.badboda.iptv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.Epg
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.EmptyState
import com.badboda.iptv.ui.ProgressLine
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SearchField
import com.badboda.iptv.ui.TitleFallback
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.softCard

@Composable
fun LiveScreen(model: AppModel) {
    val lib = model.library ?: return
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    val favorites = remember(state.favorites) { state.favorites.toSet() }
    val keyOf = { it: Item -> favKey(source.id, it) }

    val categories = remember(lib, favorites.isEmpty()) {
        buildList {
            add(Category(GROUP_ALL, S.all, lib.live.size))
            val favCount = lib.live.count { keyOf(it) in favorites }
            if (favCount > 0) add(Category(GROUP_FAVORITES, S.favorites, favCount))
            addAll(categoriesOf(lib.live))
        }
    }
    var query by remember { mutableStateOf("") }
    val group = model.liveGroup
    val channels = remember(lib, group, query, favorites) {
        filterByCategory(lib.live, group, favorites, keyOf).filter { matches(it.name, query) }
    }

    Row(Modifier.fillMaxSize()) {
        CategoryColumn(categories, group, { model.liveGroup = it })
        Column(Modifier.weight(1f).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(categories.firstOrNull { it.id == (group ?: GROUP_ALL) }?.name ?: S.live, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(S.itemsCount(channels.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SearchField(query, { query = it }, S.searchIn(S.live), Modifier.width(340.dp))
            }
            Spacer(Modifier.height(10.dp))
            if (channels.isEmpty()) {
                EmptyState(S.empty, icon = Icons.Rounded.LiveTv)
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(group, query) { listState.scrollToItem(0) }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(channels, key = { _, it -> it.id }) { i, ch ->
                        ChannelRow(
                            ch,
                            favorite = keyOf(ch) in favorites,
                            onFavorite = { Store.toggleFavorite(keyOf(ch)) },
                            onClick = { model.playLive(channels, i) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelRow(ch: Item, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit, highlighted: Boolean = false) {
    val shape = RoundedCornerShape(14.dp)
    val epgVersion by Epg.version
    LaunchedEffect(ch.url) { if (Epg.supports(ch.url)) Epg.load(ch.url) }
    val nowNext = remember(ch.url, epgVersion) { Epg.cached(ch.url) }
    Row(
        Modifier.fillMaxWidth()
            .softCard(shape, 14.dp, fill = if (highlighted) Accent.copy(alpha = 0.25f) else null)
            .interactive(shape, onClick, scaleOnHover = false)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(width = 84.dp, height = 52.dp).clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f)),
        ) {
            RemoteImage(ch.logo, Modifier.matchParentSize().padding(6.dp), contentScale = ContentScale.Fit) {
                TitleFallback(ch.name, ch.kind)
            }
        }
        Spacer(Modifier.width(14.dp))
        if (ch.number != null) {
            Text(
                ch.number.toString(),
                color = Accent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(ch.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val now = nowNext?.now
            if (now != null) {
                Text(
                    "${S.nowOn}: ${now.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                ProgressLine(now.progress(System.currentTimeMillis()), Modifier.width(220.dp).clip(RoundedCornerShape(2.dp)))
            } else if (ch.group.isNotBlank()) {
                Text(ch.group, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        val heartShape = RoundedCornerShape(50)
        Box(Modifier.interactive(heartShape, onFavorite, scaleOnHover = false).padding(8.dp)) {
            Icon(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (favorite) S.removeFavorite else S.addFavorite,
                tint = if (favorite) Color(0xFFFF6B8A) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
