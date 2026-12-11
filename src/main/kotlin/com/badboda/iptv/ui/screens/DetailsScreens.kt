package com.badboda.iptv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Details
import com.badboda.iptv.data.Episode
import com.badboda.iptv.data.Item
import com.badboda.iptv.data.SeriesInfo
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.favKey
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.FavoriteButton
import com.badboda.iptv.ui.Mark
import com.badboda.iptv.ui.Pill
import com.badboda.iptv.ui.PrimaryButton
import com.badboda.iptv.ui.ProgressLine
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SectionTitle
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.TitleFallback
import com.badboda.iptv.ui.formatTime
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import com.badboda.iptv.ui.theme.ResumeAmber
import com.badboda.iptv.ui.theme.WatchedGreen
import com.badboda.iptv.ui.theme.softCard

@Composable
fun MovieScreen(model: AppModel, item: Item) {
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    var details by remember(item.id) { mutableStateOf<Details?>(null) }
    LaunchedEffect(item.id) {
        details = model.repo.movieQuick(source, item)
        runCatching { model.repo.movieDetails(source, item) }.onSuccess { details = it }
    }
    val d = details ?: Details()
    val resume = state.resume[item.url]
    val watched = item.url in state.watched
    val key = favKey(source.id, item)

    DetailPage(model, item, d) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (resume != null) {
                PrimaryButton(S.resumeFrom(formatTime(resume.position)), { model.playMovie(item, resume.position) }, icon = Icons.Rounded.PlayArrow)
                SoftButton(S.play, { model.playMovie(item, 0) }, icon = Icons.Rounded.Replay)
            } else {
                PrimaryButton(S.play, { model.playMovie(item, 0) }, icon = Icons.Rounded.PlayArrow)
            }
            FavoriteButton(key in state.favorites, { Store.toggleFavorite(key) })
            DownloadButton(item.url, { model.downloadMovie(item) })
            SoftButton(
                null,
                { Store.setWatched(item.url, !watched) },
                icon = if (watched) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                tint = if (watched) WatchedGreen else Color.Unspecified,
            )
        }
        if (resume != null) {
            Spacer(Modifier.height(12.dp))
            ProgressLine(resume.progress, Modifier.width(360.dp).clip(RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
fun SeriesScreen(model: AppModel, item: Item) {
    val state by Store.state.collectAsState()
    val source = state.active ?: return
    var info by remember(item.id) { mutableStateOf<SeriesInfo?>(null) }
    var done by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        info = runCatching { model.repo.seriesQuick(source, item) }.getOrNull()
        runCatching { model.repo.seriesInfo(source, item) }.onSuccess { info = it }
        done = true
    }
    val episodes = info?.episodes.orEmpty()
    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }

    // Where to pick up: the last episode in progress, else the first one not watched yet.
    val resumeIndex = remember(episodes, state.resume, state.watched) {
        val inProgress = episodes.withIndex()
            .filter { state.resume[it.value.url] != null }
            .maxByOrNull { state.resume[it.value.url]!!.time }?.index
        inProgress ?: run {
            val lastWatched = episodes.indexOfLast { it.url in state.watched }
            if (lastWatched in 0 until episodes.lastIndex) lastWatched + 1 else 0
        }
    }
    var season by remember(item.id, seasons) {
        mutableStateOf(episodes.getOrNull(resumeIndex)?.season ?: seasons.firstOrNull() ?: 1)
    }
    val key = favKey(source.id, item)

    DetailPage(
        model, item, info?.details ?: Details(),
        extra = {
            item {
                Column(Modifier.padding(horizontal = 40.dp)) {
                    SectionTitle(S.episodes + if (episodes.isNotEmpty()) "  ·  " + S.episodesCount(episodes.size) else "")
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (seasons.size > 1) {
                            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons) { s -> Pill(S.season(s), s == season, { season = s }) }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        if (episodes.isNotEmpty()) {
                            SoftButton(S.downloadSeason, {
                                episodes.filter { it.season == season }.forEach { model.downloadEpisode(item, it) }
                            }, icon = Icons.Rounded.Download)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    if (episodes.isEmpty()) {
                        if (!done) {
                            CircularProgressIndicator(color = Accent, modifier = Modifier.padding(20.dp))
                        } else {
                            Text(S.empty, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            val shown = episodes.withIndex().filter { it.value.season == season }
            items(shown, key = { it.value.id + "_" + it.index }) { (index, e) ->
                EpisodeRow(
                    e,
                    resumeProgress = state.resume[e.url]?.progress,
                    watched = e.url in state.watched,
                    onPlay = { model.playEpisodes(item, episodes, index, state.resume[e.url]?.position ?: 0L) },
                    onToggleWatched = { Store.setWatched(e.url, e.url !in state.watched) },
                    onDownload = { model.downloadEpisode(item, e) },
                    modifier = Modifier.padding(horizontal = 40.dp),
                )
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val next = episodes.getOrNull(resumeIndex)
            if (next != null) {
                val r = state.resume[next.url]
                PrimaryButton(
                    if (r != null) S.resumeFrom(formatTime(r.position)) + "  ·  S${next.season}E${next.number}" else S.playEpisode(next.season, next.number),
                    { model.playEpisodes(item, episodes, resumeIndex, r?.position ?: 0L) },
                    icon = Icons.Rounded.PlayArrow,
                )
            }
            FavoriteButton(key in state.favorites, { Store.toggleFavorite(key) })
        }
        if (seasons.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                S.seasonsCount(seasons.size) + "  ·  " + S.episodesCount(episodes.size),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    e: Episode,
    resumeProgress: Float?,
    watched: Boolean,
    onPlay: () -> Unit,
    onToggleWatched: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp)
            .softCard(shape, 16.dp)
            .interactive(shape, onPlay, scaleOnHover = false)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(220.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
            RemoteImage(e.image, Modifier.matchParentSize()) { TitleFallback("E${e.number}") }
            Box(
                Modifier.align(Alignment.Center).size(42.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White) }
            if (resumeProgress != null) ProgressLine(resumeProgress, Modifier.align(Alignment.BottomCenter))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "E${e.number} · ${e.title}",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = when {
                    watched -> MaterialTheme.colorScheme.onSurfaceVariant
                    resumeProgress != null -> Accent
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (watched) Mark(S.watched, WatchedGreen)
                else if (resumeProgress != null) Mark(S.resumePercent((resumeProgress * 100).toInt()), ResumeAmber)
                listOfNotNull(e.duration, e.rating?.let { "★ $it" }).forEach {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!e.plot.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(e.plot, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        DownloadButton(e.url, onDownload, compact = true)
        Spacer(Modifier.width(8.dp))
        SoftButton(
            null,
            onToggleWatched,
            icon = if (watched) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
            tint = if (watched) WatchedGreen else Color.Unspecified,
        )
    }
}

/** Shared movie / series page: big picture behind, poster, title, info, actions, story and cast. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailPage(
    model: AppModel,
    item: Item,
    d: Details,
    extra: LazyListScope.() -> Unit = {},
    actions: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    Box(Modifier.fillMaxSize()) {
        val backdrop = d.backdrop ?: d.poster ?: item.logo
        Box(Modifier.fillMaxWidth().height(520.dp)) {
            // The picture fades out into the page (no hard edge at the bottom).
            RemoteImage(
                backdrop,
                Modifier.matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = 0.45f }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 0.6f), Color.Transparent)),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Row(Modifier.padding(start = 28.dp, top = 22.dp)) {
                    SoftButton(S.back, { model.back() }, icon = Icons.AutoMirrored.Rounded.ArrowBack)
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 24.dp)) {
                    Box(
                        Modifier.width(250.dp).aspectRatio(2f / 3f)
                            .softCard(RoundedCornerShape(18.dp), 18.dp),
                    ) {
                        RemoteImage(d.poster ?: item.logo, Modifier.matchParentSize()) { TitleFallback(item.name, item.kind) }
                    }
                    Spacer(Modifier.width(36.dp))
                    Column(Modifier.weight(1f).widthIn(max = 900.dp)) {
                        Text(
                            if (item.kind == ContentKind.SERIES) S.badgeSeries else S.badgeMovie,
                            color = Accent, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        )
                        Text(d.title ?: item.name, style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            d.year?.let { MetaText(it) }
                            d.duration?.let { MetaText(it) }
                            d.rating?.let { r ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = ResumeAmber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MetaText(r)
                                }
                            }
                            d.genre?.let { MetaText(it) }
                            if (item.group.isNotBlank()) MetaText(item.group)
                        }
                        Spacer(Modifier.height(22.dp))
                        actions()
                        if (!d.plot.isNullOrBlank()) {
                            Spacer(Modifier.height(24.dp))
                            Text(S.story, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(d.plot, style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
                        }
                        if (!d.director.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Text("${S.director}: ${d.director}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (d.people.isEmpty() && !d.cast.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("${S.cast}: ${d.cast}", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (d.people.isNotEmpty()) {
                item {
                    Column {
                        SectionTitle(S.cast, Modifier.padding(horizontal = 40.dp))
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 40.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(d.people, key = { it.id }) { p ->
                                Column(Modifier.width(110.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(96.dp).clip(CircleShape).background(style.card)) {
                                        RemoteImage(p.photo, Modifier.matchParentSize()) { TitleFallback(p.name) }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(p.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    p.role?.let {
                                        Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
            extra()
        }
    }
}

@Composable
private fun MetaText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
}
