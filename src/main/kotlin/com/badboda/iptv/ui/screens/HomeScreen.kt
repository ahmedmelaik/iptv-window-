package com.badboda.iptv.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Details
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.PlayCircle
import com.badboda.iptv.ui.PosterCard
import com.badboda.iptv.ui.ProgressLine
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.Tab
import com.badboda.iptv.ui.TitleFallback
import com.badboda.iptv.ui.WideCard
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import com.badboda.iptv.ui.theme.glass
import kotlinx.coroutines.delay

/** Pictures / stories for the big card, fetched once per title. */
internal val heroDetails = mutableStateMapOf<String, Details>()

@Composable
fun HomeScreen(model: AppModel) {
    if (Store.state.collectAsState().value.settings.layout == com.badboda.iptv.data.LayoutStyle.CINEMATIC) {
        CinematicHome(model)
        return
    }
    val lib = model.library ?: return
    val state by Store.state.collectAsState()
    val source = state.active ?: return

    val resume = remember(state.resume) { state.resume.values.sortedByDescending { it.time }.take(8) }
    val liveByKey = remember(lib) { lib.live.associateBy { favKey(source.id, it) } }
    val recent = remember(state.recent, lib) { state.recent.mapNotNull { liveByKey[it] }.take(8) }
    val allByKey = remember(lib) { (lib.live + lib.movies + lib.series).associateBy { favKey(source.id, it) } }
    val favorites = remember(state.favorites, lib) { state.favorites.asReversed().mapNotNull { allByKey[it] }.take(30) }
    val newMovies = remember(lib) { newest(lib.movies) }
    val newSeries = remember(lib) { newest(lib.series) }
    val featured = remember(lib) { (newMovies.take(6) + newSeries.take(2)).filter { !it.logo.isNullOrBlank() }.ifEmpty { newMovies.take(6) } }

    Row(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 14.dp)) {
        // Side column: new series, continue watching, recent channels.
        Column(
            Modifier.width(300.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (newSeries.isNotEmpty()) {
                SideSection(S.newEpisodes, S.newOnes) {
                    newSeries.take(2).forEach { s ->
                        val shape = RoundedCornerShape(16.dp)
                        Box(Modifier.fillMaxWidth().height(130.dp).clip(shape).interactive(shape, { model.open(Route.SeriesDetails(s)) })) {
                            RemoteImage(s.logo, Modifier.matchParentSize()) { TitleFallback(s.name, s.kind) }
                            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
                            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                PlayCircle(34.dp)
                            }
                        }
                    }
                }
            }
            if (resume.isNotEmpty()) {
                SideSection(S.continueWatching) {
                    resume.forEach { r ->
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            Modifier.fillMaxWidth().interactive(shape, { model.playUrl(r.title, r.url, r.image, r.position, subtitle = r.title.substringAfter(" · ", "").ifBlank { null }) }, scaleOnHover = false).padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(width = 64.dp, height = 44.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.06f))) {
                                RemoteImage(r.image, Modifier.matchParentSize()) { TitleFallback(r.title) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.title.substringBefore(" · "), fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val left = ((r.duration - r.position) / 60_000).coerceAtLeast(1)
                                Text(
                                    r.title.substringAfter(" · ", "").substringBeforeLast(" · ").ifBlank { S.minutesLeft(left) },
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(5.dp))
                                ProgressLine(r.progress, Modifier.clip(RoundedCornerShape(2.dp)))
                            }
                            Spacer(Modifier.width(10.dp))
                            PlayCircle(30.dp, onImage = false)
                        }
                    }
                }
            }
            if (recent.isNotEmpty()) {
                SideSection(S.recentChannels) {
                    recent.forEach { ch ->
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            Modifier.fillMaxWidth().interactive(shape, { model.playLive(recent, recent.indexOf(ch)) }, scaleOnHover = false).padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(width = 64.dp, height = 44.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.08f))) {
                                RemoteImage(ch.logo, Modifier.matchParentSize().padding(6.dp), contentScale = ContentScale.Fit) { TitleFallback(ch.name, ch.kind) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(ch.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("●", color = Color(0xFFE5484D), fontSize = 10.sp)
                        }
                    }
                }
            }
            if (newSeries.isEmpty() && resume.isEmpty() && recent.isEmpty()) {
                SideSection(source.name) {
                    Text(
                        "${S.live} ${"%,d".format(lib.live.size)}\n${S.movies} ${"%,d".format(lib.movies.size)}\n${S.series} ${"%,d".format(lib.series.size)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SoftButton(S.refresh, { model.load(source, force = true) }, icon = Icons.Rounded.Refresh)
                }
            }
        }
        Spacer(Modifier.width(20.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            if (featured.isNotEmpty()) item { Hero(model, featured) }
            if (newMovies.isNotEmpty()) item { Shelf(S.youMightLike, onAll = { model.selectTab(Tab.MOVIES) }) { posters(model, newMovies.drop(1)) } }
            if (favorites.isNotEmpty()) item {
                Shelf(S.favorites, onAll = { model.selectTab(Tab.FAVORITES) }) {
                    items(favorites, key = { it.id }) { item -> ItemCard(model, item, favorites) }
                }
            }
            if (newSeries.size > 2) item { Shelf(S.newSeries, onAll = { model.selectTab(Tab.SERIES) }) { posters(model, newSeries) } }
        }
    }
}

internal fun androidx.compose.foundation.lazy.LazyListScope.posters(model: AppModel, list: List<Item>) {
    items(list, key = { it.id }) { item -> ItemCard(model, item, list) }
}

internal fun newest(list: List<Item>): List<Item> =
    if (list.any { it.added > 0 }) list.sortedByDescending { it.added }.take(24) else list.takeLast(24).reversed()

@Composable
private fun SideSection(title: String, trailing: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (trailing != null) Text(trailing, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

/** The big "Trending" card: turns every 8 seconds, arrows to move by hand. */
@Composable
private fun Hero(model: AppModel, featured: List<Item>) {
    val source = Store.value.active ?: return
    var index by remember(featured) { mutableIntStateOf(0) }
    var paused by remember { mutableIntStateOf(0) }
    LaunchedEffect(featured, index, paused) {
        delay(8_000)
        index = (index + 1) % featured.size
    }
    val item = featured[index.coerceIn(0, featured.lastIndex)]
    LaunchedEffect(item.id) {
        if (heroDetails[item.id] == null) {
            val d = runCatching {
                if (item.kind == ContentKind.SERIES) model.repo.seriesQuick(source, item).details else model.repo.movieQuick(source, item)
            }.getOrNull()
            if (d != null) heroDetails[item.id] = d
        }
    }
    val d = heroDetails[item.id]
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().height(340.dp).clip(shape).border(1.dp, LocalAppStyle.current.glassEdge, shape)) {
        Crossfade(item, label = "hero") { it ->
            Box(Modifier.fillMaxSize()) {
                val dd = heroDetails[it.id]
                RemoteImage(dd?.backdrop ?: dd?.poster ?: it.logo, Modifier.matchParentSize()) {
                    Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0xFF2A1450), Color(0xFFB0466E), Color(0xFFF29A5C)))))
                }
            }
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(0f to Color(0xE60E091A), 0.5f to Color(0x800E091A), 0.8f to Color.Transparent),
            ),
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0x990E091A))))
        Column(
            Modifier.fillMaxHeight().width(520.dp).padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                S.trending, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
            )
            val chips = listOfNotNull(
                item.group.takeIf { it.isNotBlank() },
                d?.genre?.split(" · ", ", ")?.firstOrNull()?.takeIf { it.isNotBlank() && it != item.group },
                d?.year,
                d?.rating?.let { "★ $it" },
            )
            if (chips.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEach {
                        Text(
                            it, color = Color.White, fontSize = 12.sp, maxLines = 1,
                            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                d?.title ?: item.name, color = Color.White, fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            d?.plot?.let {
                Text(it, color = Color.White.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 22.sp)
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val pill = RoundedCornerShape(50)
                Row(
                    Modifier.height(46.dp).clip(pill).background(Color.White).interactive(pill, {
                        if (item.kind == ContentKind.SERIES) model.open(Route.SeriesDetails(item))
                        else model.playMovie(item, Store.value.resume[item.url]?.position ?: 0L)
                    }).padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF140E28))
                    Spacer(Modifier.width(6.dp))
                    Text(S.watch, color = Color(0xFF140E28), fontWeight = FontWeight.Bold)
                }
                if (item.kind == ContentKind.MOVIE) DownloadButton(item.url, { model.downloadMovie(item) })
                SoftButton(null, {
                    model.open(if (item.kind == ContentKind.SERIES) Route.SeriesDetails(item) else Route.MovieDetails(item))
                }, icon = Icons.Rounded.Info)
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(end = 8.dp)) {
                featured.indices.forEach { i ->
                    Box(Modifier.size(width = if (i == index) 22.dp else 6.dp, height = 6.dp).background(Color.White.copy(alpha = if (i == index) 1f else 0.4f), RoundedCornerShape(3.dp)))
                }
            }
            ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft) { index = (index - 1 + featured.size) % featured.size; paused++ }
            ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight) { index = (index + 1) % featured.size; paused++ }
        }
    }
}

@Composable
internal fun ArrowButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape).interactive(CircleShape, onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White) }
}

@Composable
internal fun Shelf(
    title: String,
    onAll: (() -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (onAll != null) {
                val pill = RoundedCornerShape(50)
                Text(
                    com.badboda.iptv.ui.S.viewAll, fontSize = 13.sp,
                    modifier = Modifier.glass(pill).interactive(pill, onAll, scaleOnHover = false).padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

/** A card that opens / plays the right way for its kind. */
@Composable
fun ItemCard(model: AppModel, item: Item, siblings: List<Item>, modifier: Modifier = Modifier.width(176.dp)) {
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
            caption = item.group.takeIf { it.isNotBlank() },
            progress = state.resume[item.url]?.progress ?: if (item.url in state.watched) 1f else null,
            modifier = modifier,
            onClick = { model.open(Route.MovieDetails(item)) },
        )
        ContentKind.SERIES -> PosterCard(
            title = item.name,
            image = item.logo,
            kind = item.kind,
            caption = item.group.takeIf { it.isNotBlank() },
            modifier = modifier,
            onClick = { model.open(Route.SeriesDetails(item)) },
        )
    }
}

