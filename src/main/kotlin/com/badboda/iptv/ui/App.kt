package com.badboda.iptv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.data.CloudSync
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.data.LayoutStyle
import com.badboda.iptv.data.Store
import com.badboda.iptv.player.PlayerScreen
import com.badboda.iptv.ui.screens.AddSourceScreen
import com.badboda.iptv.ui.screens.BrowseScreen
import com.badboda.iptv.ui.screens.DownloadsScreen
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
import com.badboda.iptv.ui.theme.glass

/**
 * The "floating glass" layout: soft colour blobs behind, a pill of icons on the side,
 * and one big rounded glass panel with the search box and section tabs on top.
 */
@Composable
fun BadbodaApp(model: AppModel) {
    val state by Store.state.collectAsState()
    val active = state.active

    LaunchedEffect(active?.id, active?.url, active?.username, active?.password) {
        if (active != null) model.load(active) else model.clearLibrary()
    }

    Box(Modifier.fillMaxSize().appBackground()) {
        if (active == null) {
            AddSourceScreen(model, editing = null, welcome = true)
        } else {
            if (state.settings.layout == LayoutStyle.CINEMATIC) {
                CinematicShell(model)
            } else {
                Row(Modifier.fillMaxSize().padding(start = 20.dp, end = 28.dp, top = 24.dp, bottom = 24.dp)) {
                    SideRail(model, Modifier.align(Alignment.CenterVertically))
                    Spacer(Modifier.width(22.dp))
                    val panelShape = RoundedCornerShape(34.dp)
                    Column(Modifier.weight(1f).fillMaxHeight().glass(panelShape, level = 0)) {
                        TopBar(model)
                        Box(Modifier.weight(1f).fillMaxWidth()) { Pages(model) }
                    }
                }
            }
        }

        model.player?.let { request -> PlayerScreen(model, request) }
    }
}

/** The page for the open tab, or the page opened on top of it. */
@Composable
private fun Pages(model: AppModel) {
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
            Tab.DOWNLOADS -> DownloadsScreen(model)
            Tab.SETTINGS -> SettingsScreen(model)
            else -> Unit
        }
    }
}

/**
 * "Cinematic" layout (Apple TV style): pages fill the window, Home's big picture runs under
 * a floating row of glass pills at the top.
 */
@Composable
private fun CinematicShell(model: AppModel) {
    val onHero = model.tab == Tab.HOME && model.stack.isEmpty() && model.library != null
    // Plain dark page, so the big picture fades into it without an edge.
    Box(Modifier.fillMaxSize().background(LocalAppStyle.current.base)) {
        Box(Modifier.fillMaxSize().padding(top = if (onHero) 0.dp else 86.dp)) { Pages(model) }
        CinematicNav(model, onHero, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun CinematicNav(model: AppModel, onHero: Boolean, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val sync by CloudSync.state.collectAsState()
    val pill = RoundedCornerShape(50)
    // Over the picture the pills are always dark glass with white text.
    val fill = if (onHero || style.dark) Color(0x8C140E28) else style.panel
    val edge = if (onHero || style.dark) Color(0x24FFFFFF) else style.glassEdge
    val text = if (onHero || style.dark) Color.White else MaterialTheme.colorScheme.onSurface
    val dim = if (onHero || style.dark) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    fun Modifier.navGlass() = this.clip(pill).background(fill).border(1.dp, edge, pill)

    Row(
        modifier.fillMaxWidth().padding(start = 36.dp, end = 36.dp, top = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.navGlass().padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource("icon.png"), null, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(10.dp))
            Text(S.shortName, color = text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Row(Modifier.navGlass().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                Tab.HOME to S.home, Tab.LIVE to S.live, Tab.MOVIES to S.movies, Tab.SERIES to S.series,
                Tab.FAVORITES to S.favorites, Tab.DOWNLOADS to S.downloads,
            ).forEach { (tab, label) ->
                val on = model.tab == tab && model.stack.none { it is Route.EditSource }
                Box(
                    Modifier.clip(pill)
                        .then(if (on) Modifier.background(Color.White) else Modifier)
                        .interactive(pill, { model.selectTab(tab) }, scaleOnHover = false)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    Text(
                        label,
                        color = if (on) Color(0xFF140E28) else text,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        // Search: a small pill that turns into a box when used.
        Row(
            Modifier.width(if (model.searchQuery.isNotEmpty() || model.tab == Tab.SEARCH) 280.dp else 200.dp).height(46.dp)
                .navGlass().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = dim, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (model.searchQuery.isEmpty()) Text(S.search, color = dim, maxLines = 1)
                BasicTextField(
                    value = model.searchQuery,
                    onValueChange = {
                        model.searchQuery = it
                        if (it.isNotBlank() && model.tab != Tab.SEARCH) model.selectTab(Tab.SEARCH)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = text),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (model.searchQuery.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close, S.close, tint = dim,
                    modifier = Modifier.size(20.dp).clip(CircleShape).interactive(CircleShape, { model.searchQuery = "" }, scaleOnHover = false),
                )
            }
        }
        Box(
            Modifier.size(46.dp).navGlass()
                .then(if (model.tab == Tab.SETTINGS) Modifier.background(Accent) else Modifier)
                .interactive(CircleShape, { model.selectTab(Tab.SETTINGS) }),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Settings, S.settings, tint = if (model.tab == Tab.SETTINGS) Color.White else text, modifier = Modifier.size(22.dp)) }
        if (model.refreshing || model.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Accent)
        val name = if (sync.signedIn && sync.who.isNotBlank()) sync.who.substringBefore('@') else Store.value.active?.name.orEmpty()
        if (name.isNotBlank()) {
            Row(
                Modifier.widthIn(max = 220.dp).navGlass().interactive(pill, { model.selectTab(Tab.SETTINGS) }, scaleOnHover = false)
                    .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(34.dp).background(Color(0xFFE2A9FF), CircleShape), contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase(), color = Color(0xFF2A0F3A), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(name, color = text, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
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

/** Search box, section tabs and the account / playlist chip. */
@Composable
private fun TopBar(model: AppModel) {
    val state by Store.state.collectAsState()
    val sync by CloudSync.state.collectAsState()
    val style = LocalAppStyle.current
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Search pill: typing opens the Search page.
        val pill = RoundedCornerShape(50)
        Row(
            Modifier.width(320.dp).height(46.dp).glass(pill).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (model.searchQuery.isEmpty()) {
                    Text(S.searchHint, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = model.searchQuery,
                    onValueChange = {
                        model.searchQuery = it
                        if (it.isNotBlank() && model.tab != Tab.SEARCH) model.selectTab(Tab.SEARCH)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (model.searchQuery.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close, S.close,
                    modifier = Modifier.size(20.dp).clip(CircleShape).interactive(CircleShape, { model.searchQuery = "" }, scaleOnHover = false),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        listOf(Tab.HOME to S.home, Tab.LIVE to S.live, Tab.MOVIES to S.movies, Tab.SERIES to S.series).forEach { (tab, label) ->
            val on = model.tab == tab && model.stack.none { it is Route.EditSource }
            Box(
                Modifier.clip(pill)
                    .then(if (on) Modifier.background(style.card).border(1.dp, style.glassEdge, pill) else Modifier)
                    .interactive(pill, { model.selectTab(tab) }, scaleOnHover = false)
                    .padding(horizontal = 20.dp, vertical = 11.dp),
            ) {
                Text(label, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.weight(1f))
        if (model.refreshing || model.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Accent)
        // Account / playlist chip → Settings.
        val name = when {
            sync.signedIn && sync.who.isNotBlank() -> sync.who.substringBefore('@')
            else -> S.appName
        }
        Row(
            Modifier.widthIn(max = 260.dp).glass(pill).interactive(pill, { model.selectTab(Tab.SETTINGS) }, scaleOnHover = false)
                .padding(start = 5.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).background(Color(0xFFE2A9FF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1).uppercase(), color = Color(0xFF2A0F3A), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.active?.name.orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The floating pill of icons on the side. */
@Composable
private fun SideRail(model: AppModel, modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Image(
            painterResource("icon.png"), S.appName,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)),
        )
        Column(
            Modifier.width(66.dp).glass(RoundedCornerShape(50)).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple(Tab.HOME, Icons.Rounded.Home, S.home),
                Triple(Tab.LIVE, Icons.Rounded.LiveTv, S.live),
                Triple(Tab.MOVIES, Icons.Rounded.Movie, S.movies),
                Triple(Tab.SERIES, Icons.Rounded.VideoLibrary, S.series),
                Triple(Tab.FAVORITES, Icons.Rounded.Favorite, S.favorites),
                Triple(Tab.DOWNLOADS, Icons.Rounded.Download, S.downloads),
                Triple(Tab.SETTINGS, Icons.Rounded.Settings, S.settings),
            ).forEach { (tab, icon, label) ->
                RailButton(icon, label, selected = model.tab == tab && model.stack.none { it is Route.EditSource }) { model.selectTab(tab) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RailButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    TooltipArea(
        tooltip = {
            Text(
                label,
                color = Color.White,
                modifier = Modifier.background(Color(0xEE1B1630), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        },
        tooltipPlacement = TooltipPlacement.ComponentRect(anchor = Alignment.CenterEnd, alignment = Alignment.CenterEnd, offset = DpOffset(10.dp, 0.dp)),
        delayMillis = 300,
    ) {
        Box(
            Modifier.size(46.dp)
                .clip(CircleShape)
                .then(if (selected) Modifier.background(Accent) else Modifier)
                .interactive(CircleShape, onClick, scaleOnHover = !selected),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

