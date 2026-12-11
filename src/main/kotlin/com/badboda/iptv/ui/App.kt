package com.badboda.iptv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.Store
import com.badboda.iptv.player.PlayerScreen
import com.badboda.iptv.ui.screens.AddSourceScreen
import com.badboda.iptv.ui.screens.BrowseScreen
import com.badboda.iptv.ui.screens.FavoritesScreen
import com.badboda.iptv.ui.screens.HomeScreen
import com.badboda.iptv.ui.screens.LiveScreen
import com.badboda.iptv.ui.screens.MovieScreen
import com.badboda.iptv.ui.screens.SearchScreen
import com.badboda.iptv.ui.screens.SeriesScreen
import com.badboda.iptv.ui.screens.SettingsScreen
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import com.badboda.iptv.ui.theme.appBackground

@Composable
fun BadbodaApp(model: AppModel) {
    val state by Store.state.collectAsState()
    val active = state.active

    LaunchedEffect(active?.id, active?.url, active?.username, active?.password) {
        if (active != null) model.load(active) else model.clearLibrary()
    }

    Box(Modifier.fillMaxSize().appBackground()) {
        if (active == null) {
            // First start: welcome + add a playlist.
            AddSourceScreen(model, editing = null, welcome = true)
        } else {
            Row(Modifier.fillMaxSize()) {
                SideRail(model)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val top = model.stack.lastOrNull()
                    AnimatedContent(
                        targetState = top ?: model.tab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "page",
                    ) { page ->
                        when (page) {
                            is Route.MovieDetails -> MovieScreen(model, page.item)
                            is Route.SeriesDetails -> SeriesScreen(model, page.item)
                            is Route.EditSource -> AddSourceScreen(model, editing = page.source, welcome = false)
                            Tab.HOME -> TabContent(model) { HomeScreen(model) }
                            Tab.LIVE -> TabContent(model) { LiveScreen(model) }
                            Tab.MOVIES -> TabContent(model) { BrowseScreen(model, ContentKind.MOVIE) }
                            Tab.SERIES -> TabContent(model) { BrowseScreen(model, ContentKind.SERIES) }
                            Tab.FAVORITES -> TabContent(model) { FavoritesScreen(model) }
                            Tab.SEARCH -> TabContent(model) { SearchScreen(model) }
                            Tab.DOWNLOADS -> com.badboda.iptv.ui.screens.DownloadsScreen(model)
                            Tab.SETTINGS -> SettingsScreen(model)
                            else -> Unit
                        }
                    }
                }
            }
        }

        model.player?.let { request -> PlayerScreen(model, request) }
    }
}

/** Shows the loading / error state until the playlist is ready. */
@Composable
private fun TabContent(model: AppModel, content: @Composable () -> Unit) {
    val error = model.error
    when {
        model.library != null -> content()
        error != null -> ErrorState(describeError(error), onRetry = { Store.value.active?.let { model.load(it, force = true) } })
        else -> LoadingState()
    }
}

@Composable
private fun SideRail(model: AppModel) {
    val style = LocalAppStyle.current
    val state by Store.state.collectAsState()
    Column(
        Modifier.width(232.dp).fillMaxHeight()
            .background(style.bar)
            .padding(horizontal = 14.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
            Image(
                painterResource("icon.png"), null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Badboda", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("IPTV", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 3.sp)
            }
        }
        Spacer(Modifier.height(26.dp))
        val items = listOf(
            Triple(Tab.HOME, Icons.Rounded.Home, S.home),
            Triple(Tab.LIVE, Icons.Rounded.LiveTv, S.live),
            Triple(Tab.MOVIES, Icons.Rounded.Movie, S.movies),
            Triple(Tab.SERIES, Icons.Rounded.VideoLibrary, S.series),
            Triple(Tab.FAVORITES, Icons.Rounded.Favorite, S.favorites),
            Triple(Tab.SEARCH, Icons.Rounded.Search, S.search),
            Triple(Tab.DOWNLOADS, Icons.Rounded.Download, S.downloads),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { (tab, icon, label) ->
                RailItem(icon, label, selected = model.tab == tab && model.stack.none { it is Route.EditSource }) {
                    model.selectTab(tab)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        RailItem(Icons.Rounded.Settings, S.settings, selected = model.tab == Tab.SETTINGS) { model.selectTab(Tab.SETTINGS) }
        Spacer(Modifier.height(14.dp))
        val active = state.active
        if (active != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(style.card).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(S.playlists, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(active.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                }
                if (model.refreshing || model.loading) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
                }
            }
        }
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth()
            .interactive(shape, onClick, scaleOnHover = false)
            .background(
                if (selected) Brush.linearGradient(listOf(Color(0xFFA48BFF), Accent)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                shape,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
