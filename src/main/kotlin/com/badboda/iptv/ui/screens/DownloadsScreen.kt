package com.badboda.iptv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.Download
import com.badboda.iptv.data.DownloadStatus
import com.badboda.iptv.data.Downloads
import com.badboda.iptv.data.Store
import com.badboda.iptv.ui.AppModel
import com.badboda.iptv.ui.EmptyState
import com.badboda.iptv.ui.ProgressLine
import com.badboda.iptv.ui.RemoteImage
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SoftButton
import com.badboda.iptv.ui.TitleFallback
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.ResumeAmber
import com.badboda.iptv.ui.theme.WatchedGreen
import com.badboda.iptv.ui.theme.softCard

fun statusText(d: Download): String = when (d.status) {
    DownloadStatus.QUEUED -> S.downloadQueued
    DownloadStatus.RUNNING -> if (d.total > 0) S.downloading((d.progress * 100).toInt()) else S.downloadingNoSize
    DownloadStatus.PAUSED -> S.downloadPaused + if (d.total > 0) " · ${(d.progress * 100).toInt()}%" else ""
    DownloadStatus.DONE -> S.downloaded
    DownloadStatus.FAILED -> S.downloadFailed + (d.error?.let { " · $it" } ?: "")
}

fun openFolder(f: java.io.File) {
    runCatching { f.mkdirs(); java.awt.Desktop.getDesktop().open(f) }
}

/** Download button for a movie / episode that shows where its download is. */
@Composable
fun DownloadButton(url: String, onDownload: () -> Unit, compact: Boolean = false) {
    val items by Downloads.items.collectAsState()
    val d = items.firstOrNull { it.url == url }
    var confirmDelete by remember { mutableStateOf(false) }
    val (icon, label, tint) = when (d?.status) {
        null -> Triple(Icons.Rounded.Download, S.download, Color.Unspecified)
        DownloadStatus.DONE -> Triple(Icons.Rounded.DownloadDone, S.downloaded, WatchedGreen)
        DownloadStatus.FAILED -> Triple(Icons.Rounded.ErrorOutline, S.retryDownload, MaterialTheme.colorScheme.error)
        DownloadStatus.PAUSED -> Triple(Icons.Rounded.Pause, statusText(d!!), ResumeAmber)
        else -> Triple(Icons.Rounded.Download, statusText(d!!), Accent)
    }
    val onClick: () -> Unit = {
        when (d?.status) {
            null -> onDownload()
            DownloadStatus.DONE -> confirmDelete = true
            DownloadStatus.FAILED, DownloadStatus.PAUSED -> Downloads.resume(d!!.id)
            else -> Downloads.pause(d!!.id)
        }
    }
    Box {
        if (d?.status == DownloadStatus.RUNNING && compact) {
            Box(contentAlignment = Alignment.Center) {
                SoftButton(null, onClick, icon = Icons.Rounded.Pause, tint = Accent)
                CircularProgressIndicator(
                    progress = { d!!.progress },
                    modifier = Modifier.size(42.dp),
                    color = Accent,
                    strokeWidth = 2.dp,
                )
            }
        } else {
            SoftButton(if (compact) null else label, onClick, icon = icon, tint = tint)
        }
    }
    if (confirmDelete && d != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(S.deleteDownloadQ) },
            text = { Text(d.subtitle ?: d.title) },
            confirmButton = { TextButton({ Downloads.remove(d.id); confirmDelete = false }) { Text(S.delete, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(S.cancel) } },
        )
    }
}

@Composable
fun DownloadsScreen(model: AppModel) {
    val items by Downloads.items.collectAsState()
    val state by Store.state.collectAsState()
    var deleting by remember { mutableStateOf<Download?>(null) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(S.downloads, style = MaterialTheme.typography.headlineMedium)
                val size = items.filter { it.status == DownloadStatus.DONE }.sumOf { it.total.coerceAtLeast(it.bytes) }
                Text(
                    S.downloadsSummary(items.size, Downloads.formatSize(size)) + " · " + Downloads.root().absolutePath,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SoftButton(S.openFolder, { openFolder(Downloads.root()) }, icon = Icons.Rounded.FolderOpen)
        }
        if (items.isEmpty()) {
            EmptyState(S.downloadsEmpty, S.downloadsEmptyHint, icon = Icons.Rounded.Download)
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items.sortedByDescending { it.added }, key = { it.id }) { d ->
                val shape = RoundedCornerShape(16.dp)
                Row(
                    Modifier.fillMaxWidth().softCard(shape, 16.dp).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(150.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.05f))) {
                        RemoteImage(d.image, Modifier.matchParentSize()) { TitleFallback(d.title) }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        d.subtitle?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Spacer(Modifier.height(6.dp))
                        val color = when (d.status) {
                            DownloadStatus.DONE -> WatchedGreen
                            DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                            DownloadStatus.PAUSED -> ResumeAmber
                            else -> Accent
                        }
                        val sizes = if (d.total > 0) " · ${Downloads.formatSize(d.bytes)} / ${Downloads.formatSize(d.total)}" else if (d.bytes > 0) " · ${Downloads.formatSize(d.bytes)}" else ""
                        Text(statusText(d) + if (d.status != DownloadStatus.DONE) sizes else " · ${Downloads.formatSize(d.total)}", color = color, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                        if (d.status != DownloadStatus.DONE) {
                            Spacer(Modifier.height(6.dp))
                            ProgressLine(d.progress, Modifier.width(360.dp).clip(RoundedCornerShape(2.dp)), color = color)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (d.status) {
                            DownloadStatus.DONE -> {
                                SoftButton(S.play, {
                                    model.playUrl(d.title, d.url, d.image, state.resume[d.url]?.position ?: 0L, subtitle = d.subtitle)
                                }, icon = Icons.Rounded.PlayArrow)
                                SoftButton(null, { openFolder(Downloads.fileOf(d).parentFile) }, icon = Icons.Rounded.FolderOpen)
                            }
                            DownloadStatus.RUNNING, DownloadStatus.QUEUED -> SoftButton(S.pause, { Downloads.pause(d.id) }, icon = Icons.Rounded.Pause)
                            DownloadStatus.PAUSED -> SoftButton(S.resumeDownload, { Downloads.resume(d.id) }, icon = Icons.Rounded.PlayArrow)
                            DownloadStatus.FAILED -> SoftButton(S.retryDownload, { Downloads.resume(d.id) }, icon = Icons.Rounded.Refresh)
                        }
                        SoftButton(null, { deleting = d }, icon = Icons.Rounded.Delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(S.deleteDownloadQ) },
            text = { Text(d.subtitle ?: d.title) },
            confirmButton = { TextButton({ Downloads.remove(d.id); deleting = null }) { Text(S.delete, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ deleting = null }) { Text(S.cancel) } },
        )
    }
}
