package com.badboda.iptv.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.SubtitleQuery
import com.badboda.iptv.data.Subtitles
import com.badboda.iptv.ui.AppTextField
import com.badboda.iptv.ui.Pill
import com.badboda.iptv.ui.PlayItem
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import kotlinx.coroutines.launch

fun subtitleError(e: Throwable): String = when ((e as? Subtitles.SubtitleException)?.reason) {
    Subtitles.Reason.NO_KEY -> S.osNoKey
    Subtitles.Reason.BAD_KEY -> S.osBadKey
    Subtitles.Reason.LOGIN_FAILED -> S.osLoginFailed
    Subtitles.Reason.LIMIT -> S.osLimit + (e.message?.takeIf { it != "LIMIT" }?.let { "\n$it" } ?: "")
    Subtitles.Reason.NETWORK -> S.osNetwork
    null -> e.message ?: e.javaClass.simpleName
}

/** Side panel in the player: find subtitles on OpenSubtitles and turn one on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleSearchPanel(item: PlayItem, onPicked: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var query by remember(item.url) { mutableStateOf(item.title) }
    var langs by remember { mutableStateOf(Store.value.settings.subtitleLanguages.toSet()) }
    var results by remember(item.url) { mutableStateOf<List<Subtitles.Result>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf<Long?>(null) }

    fun search() {
        busy = true; error = null
        scope.launch {
            try {
                results = Subtitles.search(SubtitleQuery(query, item.season, item.episode), langs.toList())
            } catch (e: Exception) {
                error = subtitleError(e)
            } finally {
                busy = false
            }
        }
    }
    LaunchedEffect(item.url) { if (Subtitles.enabled) search() else error = S.osNoKey }

    Column(
        modifier.width(460.dp).fillMaxHeight()
            .background(Color(0xF20D0A19))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(S.onlineSubtitles, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            SoftButton(null, onClose, icon = Icons.Rounded.Close)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(query, { query = it }, S.search, Modifier.weight(1f), onDone = { search() })
            Spacer(Modifier.width(8.dp))
            SoftButton(null, { search() }, icon = Icons.Rounded.Search)
        }
        if (item.season != null && item.episode != null) {
            Text("S${item.season} · E${item.episode}", color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Subtitles.languages.forEach { code ->
                Pill(Subtitles.languageLabel(code), code in langs, {
                    langs = if (code in langs) (langs - code).ifEmpty { setOf(code) } else langs + code
                    Store.settings { it.copy(subtitleLanguages = langs.toList()) }
                })
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            busy -> Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
            error != null -> Text(error.orEmpty(), color = Color(0xFFFF8A9A))
            results?.isEmpty() == true -> Text(S.noResults, color = Color.White.copy(alpha = 0.7f))
        }
        LazyColumn(
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(results.orEmpty(), key = { it.fileId }) { r ->
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.07f), shape)
                        .interactive(shape, {
                            if (downloading != null) return@interactive
                            downloading = r.fileId; error = null
                            scope.launch {
                                try {
                                    val saved = Subtitles.download(item.url, r)
                                    onPicked(saved.path)
                                } catch (e: Exception) {
                                    error = subtitleError(e)
                                } finally {
                                    downloading = null
                                }
                            }
                        }, scaleOnHover = false)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(r.release, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            Subtitles.languageLabel(r.language) + " · ⬇ ${r.downloads}" + if (r.hearingImpaired) " · HI" else "",
                            color = Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (downloading == r.fileId) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Accent, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Download, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

