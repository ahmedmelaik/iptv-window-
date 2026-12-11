package com.badboda.iptv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.badboda.iptv.BuildInfo
import com.badboda.iptv.data.Core
import com.badboda.iptv.data.Language
import com.badboda.iptv.data.Source
import com.badboda.iptv.data.SourceType
import com.badboda.iptv.data.Store
import com.badboda.iptv.data.ThemeMode
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.AppTextField
import com.badboda.iptv.ui.Pill
import com.badboda.iptv.ui.PrimaryButton
import com.badboda.iptv.ui.Route
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.ago
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.WatchedGreen
import com.badboda.iptv.ui.theme.softCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(model: AppModel) {
    val state by Store.state.collectAsState()
    val settings = state.settings
    var deleting by remember { mutableStateOf<Source?>(null) }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 860.dp).fillMaxWidth().padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(S.settings, style = MaterialTheme.typography.headlineMedium)

            Card(S.playlists) {
                state.sources.forEach { s ->
                    val active = s.id == state.active?.id
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (active) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Rounded.CheckCircle, null, tint = WatchedGreen, modifier = Modifier.padding(top = 1.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(S.active, color = WatchedGreen, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            val detail = if (s.type == SourceType.XTREAM) "${S.xtream} · ${s.username}" else S.m3u
                            val updated = model.library?.takeIf { active && it.sourceId == s.id }?.let { " · " + S.updatedAgo(ago(it.updatedAt)) }.orEmpty()
                            Text(detail + updated, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!active) SoftButton(S.use, { Store.setActive(s.id); model.load(s); model.selectTab(com.badboda.iptv.ui.Tab.HOME) })
                        else SoftButton(null, { model.load(s, force = true) }, icon = Icons.Rounded.Refresh)
                        Spacer(Modifier.width(8.dp))
                        SoftButton(null, { model.open(Route.EditSource(s)) }, icon = Icons.Rounded.Edit)
                        Spacer(Modifier.width(8.dp))
                        SoftButton(null, { deleting = s }, icon = Icons.Rounded.Delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(4.dp))
                PrimaryButton(S.addPlaylist, { model.open(Route.EditSource(null)) }, icon = Icons.Rounded.Add)
            }

            SyncCard()

            Card(S.appearance) {
                Text(S.layoutStyle, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        com.badboda.iptv.data.LayoutStyle.GLASS to S.layoutGlass,
                        com.badboda.iptv.data.LayoutStyle.CINEMATIC to S.layoutCinematic,
                    ).forEach { (style, label) ->
                        Pill(label, settings.layout == style, { Store.settings { it.copy(layout = style) } })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(S.theme, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to S.themeSystem,
                        ThemeMode.DARK to S.themeDark,
                        ThemeMode.LIGHT to S.themeLight,
                        ThemeMode.AMOLED to S.themeAmoled,
                    ).forEach { (mode, label) ->
                        Pill(label, settings.theme == mode, { Store.settings { it.copy(theme = mode) } })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(S.language, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Language.AUTO to S.langAuto, Language.AR to "العربية", Language.EN to "English").forEach { (lang, label) ->
                        Pill(label, settings.language == lang, { Store.settings { it.copy(language = lang) } })
                    }
                }
                Spacer(Modifier.height(6.dp))
                SwitchRow(S.lightEffects, settings.lightEffects) { on -> Store.settings { it.copy(lightEffects = on) } }
            }

            Card(S.playback) {
                SwitchRow(S.openLastChannel, settings.openLastChannel) { on -> Store.settings { it.copy(openLastChannel = on) } }
            }

            Card(S.downloads) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(S.downloadFolder, style = MaterialTheme.typography.labelLarge)
                        Text(com.badboda.iptv.data.Downloads.root().absolutePath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SoftButton(S.change, {
                        pickFolder(com.badboda.iptv.data.Downloads.root())?.let { dir -> Store.settings { it.copy(downloadDir = dir) } }
                    }, icon = Icons.Rounded.Edit)
                    Spacer(Modifier.width(8.dp))
                    SoftButton(null, { openFolder(com.badboda.iptv.data.Downloads.root()) }, icon = Icons.Rounded.FolderOpen)
                }
            }

            Card(S.onlineSubtitles) {
                var key by remember { mutableStateOf(settings.openSubtitlesKey) }
                var user by remember { mutableStateOf(settings.openSubtitlesUser) }
                var pass by remember { mutableStateOf(settings.openSubtitlesPass) }
                var saved by remember { mutableStateOf(false) }
                val on = com.badboda.iptv.data.Subtitles.enabled
                Text(S.osHint, style = MaterialTheme.typography.bodySmall, color = if (on) WatchedGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                AppTextField(key, { key = it; saved = false }, S.osKey, Modifier.fillMaxWidth(), password = true)
                Row {
                    AppTextField(user, { user = it; saved = false }, S.osUser, Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    AppTextField(pass, { pass = it; saved = false }, S.osPass, Modifier.weight(1f), password = true)
                }
                PrimaryButton(if (saved) S.saved else S.save, {
                    Store.settings { it.copy(openSubtitlesKey = key.trim(), openSubtitlesUser = user.trim(), openSubtitlesPass = pass) }
                    com.badboda.iptv.data.Subtitles.resetLogin()
                    saved = true
                })
                Text(S.searchLanguages, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.badboda.iptv.data.Subtitles.languages.forEach { code ->
                        val sel = code in settings.subtitleLanguages
                        Pill(com.badboda.iptv.data.Subtitles.languageLabel(code), sel, {
                            Store.settings {
                                val list = if (sel) it.subtitleLanguages - code else it.subtitleLanguages + code
                                it.copy(subtitleLanguages = list.ifEmpty { listOf(code) })
                            }
                        })
                    }
                }
                Text(S.subtitleSize, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(75 to S.sizeSmall, 100 to S.sizeNormal, 140 to S.sizeLarge, 180 to S.sizeXLarge).forEach { (v, label) ->
                        Pill(label, settings.subtitleScale == v, { Store.settings { it.copy(subtitleScale = v) } })
                    }
                }
            }

            Card(S.tmdbTitle) {
                var token by remember { mutableStateOf(settings.tmdbToken) }
                var saved by remember { mutableStateOf(false) }
                val on = model.repo.tmdb.enabled
                Text(if (on) S.tmdbOn else S.tmdbOff, color = if (on) WatchedGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppTextField(token, { token = it; saved = false }, S.tmdbToken, Modifier.weight(1f), password = true)
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(if (saved) S.saved else S.save, {
                        Store.settings { it.copy(tmdbToken = token.trim()) }
                        saved = true
                    })
                }
                Text(S.tmdbCredit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Card(S.about) {
                Text("Badboda IPTV · ${S.version(BuildInfo.VERSION)}", fontWeight = FontWeight.Bold)
                Text(S.keysHelp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(S.dataFolder, style = MaterialTheme.typography.labelLarge)
                        Text(Core.dir.absolutePath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SoftButton(S.openFolder, {
                        runCatching { java.awt.Desktop.getDesktop().open(Core.dir) }
                    }, icon = Icons.Rounded.FolderOpen)
                }
                Text(S.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(S.deleteConfirm(s.name)) },
            confirmButton = {
                TextButton({
                    Store.deleteSource(s.id)
                    model.repo.invalidate(s.id)
                    deleting = null
                }) { Text(S.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text(S.cancel) } },
        )
    }
}

@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().softCard(shape, 20.dp).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().interactive(shape, { onChange(!checked) }, scaleOnHover = false).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun SyncCard() {
    val sync by com.badboda.iptv.data.CloudSync.state.collectAsState()
    Card(S.sync) {
        if (!com.badboda.iptv.data.CloudSync.enabled) {
            Text(S.syncOff, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Card
        }
        Text(S.syncHint, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (sync.signedIn) {
            Text(
                if (sync.linkedDevice) S.linkedToPhone else S.signedInAs(sync.who),
                color = WatchedGreen, fontWeight = FontWeight.Bold,
            )
            if (sync.lastSync > 0) Text(S.lastSync(ago(sync.lastSync)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton(S.syncNow, { com.badboda.iptv.data.CloudSync.syncNow() }, icon = Icons.Rounded.Refresh)
                SoftButton(S.signOut, { com.badboda.iptv.data.CloudSync.signOut() }, icon = Icons.AutoMirrored.Rounded.Logout)
            }
        } else {
            val code = sync.pairingCode
            if (code != null) {
                Text(S.linkCode(""), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    code.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.displaySmall,
                    color = Accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp,
                )
                SoftButton(S.cancel, { com.badboda.iptv.data.CloudSync.stopPairing() })
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (com.badboda.iptv.data.CloudSync.googleEnabled) {
                        PrimaryButton(S.signInGoogle, { com.badboda.iptv.data.CloudSync.signInWithGoogle() }, icon = Icons.Rounded.AccountCircle, enabled = !sync.busy)
                    }
                    SoftButton(S.linkPhone, { com.badboda.iptv.data.CloudSync.startPairing() }, icon = Icons.Rounded.PhoneAndroid)
                    if (sync.busy) CircularProgressIndicator(Modifier.size(22.dp), color = Accent, strokeWidth = 2.dp)
                }
                if (sync.busy && com.badboda.iptv.data.CloudSync.googleEnabled) {
                    Text(S.signInBrowser, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!com.badboda.iptv.data.CloudSync.googleEnabled) {
                    Text(S.googleNotSetUp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        sync.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

/** Windows' folder picker. */
private fun pickFolder(start: java.io.File): String? {
    val chooser = javax.swing.JFileChooser(start.takeIf { it.exists() } ?: start.parentFile)
    chooser.fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
    chooser.dialogTitle = S.downloadFolder
    return if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) chooser.selectedFile?.absolutePath else null
}
