package com.badboda.iptv.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.Tab
import com.badboda.iptv.ui.WideCard
import com.badboda.iptv.ui.formatTime
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import kotlinx.coroutines.delay

/**
 * Home in the "cinematic" layout: a big picture of a new title fills the top of the window
 * (the menu floats over it), then rows of cards.
 */
@Composable
fun CinematicHome(model: AppModel) {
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
    val featured = remember(lib) {
        (newMovies.take(6) + newSeries.take(2)).filter { !it.logo.isNullOrBlank() }.ifEmpty { newMovies.take(6) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (maxHeight * 0.68f).coerceIn(440.dp, 760.dp)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            if (featured.isNotEmpty()) item { BigPicture(model, featured, heroHeight) }
            if (resume.isNotEmpty()) item {
                CineRow(S.continueWatching) {
                    items(resume, key = { it.url }) { r ->
                        val left = ((r.duration - r.position) / 60_000).coerceAtLeast(1)
                        WideCard(
                            title = r.title.substringBefore(" · "),
                            image = r.image,
                            subtitle = r.title.substringAfter(" · ", "").substringBeforeLast(" · ").ifBlank { S.minutesLeft(left) },
                            progress = r.progress,
                            modifier = Modifier.width(270.dp),
                            onClick = { model.playUrl(r.title, r.url, r.image, r.position, subtitle = r.title.substringAfter(" · ", "").ifBlank { null }) },
                        )
                    }
                }
            }
            if (recent.isNotEmpty()) item {
                CineRow(S.recentChannels) {
                    items(recent, key = { it.id }) { ch ->
                        WideCard(ch.name, ch.logo, fit = true, modifier = Modifier.width(220.dp), onClick = { model.playLive(recent, recent.indexOf(ch)) })
                    }
                }
            }
            if (newMovies.isNotEmpty()) item {
                CineRow(S.newMovies, onAll = { model.selectTab(Tab.MOVIES) }) {
                    items(newMovies, key = { it.id }) { ItemCard(model, it, newMovies) }
                }
            }
            if (favorites.isNotEmpty()) item {
                CineRow(S.favorites, onAll = { model.selectTab(Tab.FAVORITES) }) {
                    items(favorites, key = { it.id }) { ItemCard(model, it, favorites) }
                }
            }
            if (newSeries.isNotEmpty()) item {
                CineRow(S.newSeries, onAll = { model.selectTab(Tab.SERIES) }) {
                    items(newSeries, key = { it.id }) { ItemCard(model, it, newSeries) }
                }
            }
        }
    }
}

@Composable
private fun CineRow(
    title: String,
    onAll: (() -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Column {
        Row(Modifier.padding(horizontal = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (onAll != null) {
                Text(
                    S.viewAll, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).interactive(RoundedCornerShape(50), onAll, scaleOnHover = false)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 64.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
    }
}

/** Full-width picture with the title, story and buttons on the left; turns every 9 seconds. */
@Composable
private fun BigPicture(model: AppModel, featured: List<Item>, height: androidx.compose.ui.unit.Dp) {
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    val base = LocalAppStyle.current.base
    var index by remember(featured) { mutableIntStateOf(0) }
    var nudge by remember { mutableIntStateOf(0) }
    LaunchedEffect(featured, index, nudge) {
        delay(9_000)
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
    val key = favKey(source.id, item)
    val fav = key in state.favorites

    Box(Modifier.fillMaxWidth().height(height)) {
        Crossfade(item, label = "picture") { shown ->
            val dd = heroDetails[shown.id]
            RemoteImage(dd?.backdrop ?: dd?.poster ?: shown.logo, Modifier.fillMaxSize()) {
                Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0xFF2A1450), Color(0xFFB0466E), Color(0xFFF29A5C)))))
            }
        }
        // Dark on the left for the text, fading into the page at the bottom.
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to base.copy(alpha = 0.95f), 0.32f to base.copy(alpha = 0.75f), 0.62f to Color.Transparent)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.18f to Color.Transparent, 0.6f to Color.Transparent, 1f to base)))

        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 64.dp, bottom = 64.dp).widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val tags = listOfNotNull(
                if (item.kind == ContentKind.SERIES) S.badgeSeries else S.badgeMovie,
                item.group.takeIf { it.isNotBlank() },
                d?.year,
            ).joinToString(" · ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    S.newOnes.uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    modifier = Modifier.background(Accent, RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(tags, color = Color(0xFFE9E2FF), fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                (d?.title ?: item.name).uppercase(),
                color = Color.White, fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            d?.plot?.let {
                Text(it, color = Color.White.copy(alpha = 0.85f), fontSize = 17.sp, lineHeight = 26.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            val meta = listOfNotNull(d?.rating?.let { "★ $it" }, d?.duration, d?.genre).joinToString("   ")
            if (meta.isNotBlank()) Text(meta, color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                val r = state.resume[item.url]
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.height(54.dp).clip(shape).background(Color.White).interactive(shape, {
                        if (item.kind == ContentKind.SERIES) model.open(Route.SeriesDetails(item)) else model.playMovie(item, r?.position ?: 0L)
                    }).padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF140E28))
                    Spacer(Modifier.width(8.dp))
                    Text(if (r != null) S.resumeFrom(formatTime(r.position)) else S.play, color = Color(0xFF140E28), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                GlassButton(if (fav) Icons.Rounded.Check else Icons.Rounded.Add, S.myList) { Store.toggleFavorite(key) }
                GlassButton(null, S.details) {
                    model.open(if (item.kind == ContentKind.SERIES) Route.SeriesDetails(item) else Route.MovieDetails(item))
                }
                if (item.kind == ContentKind.MOVIE) DownloadButton(item.url, { model.downloadMovie(item) }, compact = true)
            }
        }
        // Page dots + arrows.
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 64.dp, bottom = 70.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(end = 6.dp)) {
                featured.indices.forEach { i ->
                    Box(Modifier.size(width = if (i == index) 24.dp else 6.dp, height = 6.dp).background(Color.White.copy(alpha = if (i == index) 1f else 0.4f), RoundedCornerShape(3.dp)))
                }
            }
            ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft) { index = (index - 1 + featured.size) % featured.size; nudge++ }
            ArrowButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight) { index = (index + 1) % featured.size; nudge++ }
        }
    }
}

@Composable
private fun GlassButton(icon: androidx.compose.ui.graphics.vector.ImageVector?, text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.height(54.dp).clip(shape).background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .interactive(shape, onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp)
    }
}
