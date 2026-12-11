package com.badboda.iptv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.Source
import com.badboda.iptv.data.SourceType
import com.badboda.iptv.data.Store
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.AppTextField
import com.badboda.iptv.ui.Pill
import com.badboda.iptv.ui.PrimaryButton
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.describeError
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.softCard
import kotlinx.coroutines.launch
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** Add or edit a playlist. On first start it's the welcome page too. */
@Composable
fun AddSourceScreen(model: AppModel, editing: Source?, welcome: Boolean) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(editing?.type ?: SourceType.XTREAM) }
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var server by remember { mutableStateOf(if (editing?.type == SourceType.XTREAM) editing.url else "") }
    var user by remember { mutableStateOf(editing?.username.orEmpty()) }
    var pass by remember { mutableStateOf(editing?.password.orEmpty()) }
    var m3u by remember { mutableStateOf(if (editing?.type == SourceType.M3U) editing.url else "") }
    var userAgent by remember { mutableStateOf(editing?.userAgent.orEmpty()) }
    var liveFormat by remember { mutableStateOf(editing?.liveFormat ?: "ts") }
    var showAdvanced by remember { mutableStateOf(editing?.userAgent?.isNotBlank() == true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        error = null
        val source = when (type) {
            SourceType.XTREAM -> {
                if (server.isBlank() || user.isBlank() || pass.isBlank()) { error = S.fillFields; return }
                Source(
                    id = editing?.id.orEmpty(),
                    name = name.trim().ifBlank { hostOf(server) },
                    type = SourceType.XTREAM,
                    url = server.trim(),
                    username = user.trim(),
                    password = pass.trim(),
                    userAgent = userAgent.trim(),
                    liveFormat = liveFormat,
                )
            }
            SourceType.M3U -> {
                if (m3u.isBlank()) { error = S.fillFields; return }
                Source(
                    id = editing?.id.orEmpty(),
                    name = name.trim().ifBlank { if (m3u.contains("://")) hostOf(m3u) else File(m3u).nameWithoutExtension },
                    type = SourceType.M3U,
                    url = m3u.trim(),
                    userAgent = userAgent.trim(),
                )
            }
        }
        busy = true
        scope.launch {
            try {
                model.repo.verify(source)
                editing?.let { model.repo.invalidate(it.id) }
                val saved = Store.saveSource(source)
                model.repo.invalidate(saved.id)
                model.load(saved, force = true)
                if (!welcome) model.back()
            } catch (e: Throwable) {
                error = describeError(e)
            } finally {
                busy = false
            }
        }
    }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (welcome) {
                androidx.compose.foundation.Image(
                    painterResource("icon.png"), null,
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(26.dp)),
                )
                Spacer(Modifier.height(18.dp))
                Text(S.welcomeTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(S.welcomeBody, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(28.dp))
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SoftButton(S.back, { model.back() }, icon = Icons.AutoMirrored.Rounded.ArrowBack)
                    Spacer(Modifier.width(16.dp))
                    Text(if (editing != null) S.editPlaylist else S.addPlaylist, style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.height(24.dp))
            }

            val shape = RoundedCornerShape(24.dp)
            Column(
                Modifier.fillMaxWidth().softCard(shape, 24.dp).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(S.xtream, type == SourceType.XTREAM, { type = SourceType.XTREAM })
                    Pill(S.m3u, type == SourceType.M3U, { type = SourceType.M3U })
                }
                AppTextField(name, { name = it }, S.fieldName, Modifier.fillMaxWidth())
                if (type == SourceType.XTREAM) {
                    AppTextField(server, { server = it }, S.fieldServer, Modifier.fillMaxWidth())
                    AppTextField(user, { user = it }, S.fieldUser, Modifier.fillMaxWidth())
                    AppTextField(pass, { pass = it }, S.fieldPass, Modifier.fillMaxWidth(), password = true, onDone = { save() })
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppTextField(m3u, { m3u = it }, S.fieldM3u, Modifier.weight(1f), onDone = { save() })
                        Spacer(Modifier.width(10.dp))
                        SoftButton(S.pickFile, { pickPlaylistFile()?.let { m3u = it } }, icon = Icons.Rounded.FolderOpen)
                    }
                }
                SoftButton(S.advanced, { showAdvanced = !showAdvanced }, icon = Icons.Rounded.Tune, selected = showAdvanced)
                if (showAdvanced) {
                    AppTextField(userAgent, { userAgent = it }, S.fieldUserAgent, Modifier.fillMaxWidth())
                    if (type == SourceType.XTREAM) {
                        Text(S.liveFormat, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Pill("TS", liveFormat == "ts", { liveFormat = "ts" })
                            Pill("HLS (m3u8)", liveFormat == "m3u8", { liveFormat = "m3u8" })
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrimaryButton(if (busy) S.checking else S.save, { if (!busy) save() }, enabled = !busy)
                    if (busy) {
                        Spacer(Modifier.width(14.dp))
                        CircularProgressIndicator(Modifier.size(24.dp), color = Accent, strokeWidth = 3.dp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                S.disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun hostOf(url: String): String =
    runCatching { java.net.URI(if (url.contains("://")) url.trim() else "http://${url.trim()}").host }.getOrNull()
        ?.removePrefix("www.") ?: url.trim()

/** Windows' own "open file" dialog, for .m3u / .m3u8 files. */
private fun pickPlaylistFile(): String? {
    val dialog = FileDialog(null as Frame?, S.pickFile, FileDialog.LOAD)
    dialog.setFilenameFilter { _, n -> n.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".txt") } }
    dialog.file = "*.m3u;*.m3u8"
    dialog.isVisible = true
    val file = dialog.file ?: return null
    return File(dialog.directory, file).absolutePath
}
