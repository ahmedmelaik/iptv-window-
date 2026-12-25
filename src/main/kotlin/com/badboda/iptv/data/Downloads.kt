package com.badboda.iptv.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest

@Serializable
enum class DownloadStatus { QUEUED, RUNNING, PAUSED, DONE, FAILED }

@Serializable
data class Download(
    val id: String,
    /** The stream url (also the key for positions and watched marks). */
    val url: String,
    val title: String,
    /** "S1 · E2 · Title" for episodes. */
    val subtitle: String? = null,
    val image: String? = null,
    /** Folder name: the movie or series title. */
    val folder: String,
    val fileName: String,
    val userAgent: String = "",
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val bytes: Long = 0L,
    val total: Long = 0L,
    val error: String? = null,
    val added: Long = System.currentTimeMillis(),
) {
    val progress: Float get() = if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/**
 * Movies and episodes saved on the PC to watch without internet, a folder per title
 * (Videos\Bod TV\<title>\…). Two at a time, pause / resume (continues where it stopped).
 */
object Downloads {
    private const val PARALLEL = 2

    private val file get() = File(Core.dir, "downloads.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, Job>()

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<Download>> = _items.asStateFlow()

    private fun load(): List<Download> =
        runCatching { Core.json.decodeFromString<List<Download>>(file.readText()) }.getOrNull().orEmpty()
            // Running when the app closed: continue.
            .map { if (it.status == DownloadStatus.RUNNING) it.copy(status = DownloadStatus.QUEUED) else it }

    private fun save() {
        val snapshot = _items.value
        runCatching { file.writeTextSafely(Core.json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Download.serializer()), snapshot)) }
    }

    fun root(): File {
        val custom = Store.value.settings.downloadDir.trim()
        if (custom.isNotEmpty()) return File(custom)
        val home = System.getProperty("user.home")
        val videos = File(home, "Videos").takeIf { it.isDirectory } ?: File(home)
        // Downloads made under the old name stay where they are.
        val old = File(videos, "Badboda IPTV")
        return if (old.isDirectory) old else File(videos, "Bod TV")
    }

    fun fileOf(d: Download): File = File(File(root(), d.folder), d.fileName)
    private fun partOf(d: Download): File = File(File(root(), d.folder), d.fileName + ".part")

    fun idOf(url: String): String =
        MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    fun find(url: String): Download? = _items.value.firstOrNull { it.url == url }

    /** The saved file for [url] when it's fully downloaded, else null. */
    fun localFile(url: String): File? = find(url)?.takeIf { it.status == DownloadStatus.DONE }?.let(::fileOf)?.takeIf { it.exists() }

    fun start() {
        pump()
    }

    fun add(url: String, title: String, folder: String, fileBase: String, subtitle: String? = null, image: String? = null, userAgent: String = "") {
        if (find(url) != null) return
        val ext = url.substringBefore('?').substringAfterLast('.', "mp4").lowercase().takeIf { it.length in 2..4 && it.all(Char::isLetterOrDigit) } ?: "mp4"
        val d = Download(
            id = idOf(url),
            url = url,
            title = title,
            subtitle = subtitle,
            image = image,
            folder = safeName(folder),
            fileName = safeName(fileBase) + "." + ext,
            userAgent = userAgent,
        )
        _items.update { it + d }
        save()
        pump()
    }

    fun pause(id: String) {
        jobs.remove(id)?.cancel()
        set(id) { it.copy(status = DownloadStatus.PAUSED) }
        pump()
    }

    fun resume(id: String) {
        set(id) { it.copy(status = DownloadStatus.QUEUED, error = null) }
        pump()
    }

    fun remove(id: String) {
        jobs.remove(id)?.cancel()
        val d = _items.value.firstOrNull { it.id == id } ?: return
        runCatching { fileOf(d).delete(); partOf(d).delete() }
        runCatching { fileOf(d).parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete() }
        _items.update { list -> list.filterNot { it.id == id } }
        save()
        pump()
    }

    private fun set(id: String, change: (Download) -> Download) {
        _items.update { list -> list.map { if (it.id == id) change(it) else it } }
        save()
    }

    @Synchronized
    private fun pump() {
        jobs.entries.removeAll { !it.value.isActive }
        val running = jobs.size
        val next = _items.value.filter { it.status == DownloadStatus.QUEUED && !jobs.containsKey(it.id) }.take(PARALLEL - running)
        for (d in next) {
            jobs[d.id] = scope.launch { run(d.id) }
        }
    }

    private suspend fun run(id: String) {
        val start = _items.value.firstOrNull { it.id == id } ?: return
        set(id) { it.copy(status = DownloadStatus.RUNNING, error = null) }
        val part = partOf(start)
        try {
            part.parentFile.mkdirs()
            var have = if (part.exists()) part.length() else 0L
            val req = Request.Builder().url(start.url)
                .header("User-Agent", start.userAgent.ifBlank { DEFAULT_USER_AGENT })
                .apply { if (have > 0) header("Range", "bytes=$have-") }
                .build()
            val call = Core.http.newCall(req)
            // Pausing / removing cancels this coroutine: stop the network read right away too.
            kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion { if (it != null) call.cancel() }
            call.execute().use { r ->
                if (!r.isSuccessful) throw HttpStatusException(r.code)
                // The server ignored "continue from": start over.
                if (have > 0 && r.code != 206) have = 0L
                val body = r.body ?: throw IOException("Empty response")
                val length = body.contentLength()
                val total = if (length > 0) have + length else 0L
                set(id) { it.copy(total = total, bytes = have) }
                RandomAccessFile(part, "rw").use { out ->
                    out.setLength(have)
                    out.seek(have)
                    val buf = ByteArray(256 * 1024)
                    val input = body.byteStream()
                    var done = have
                    var lastReport = 0L
                    while (true) {
                        if (!kotlinx.coroutines.currentCoroutineContext().isActive) return
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - lastReport > 500) {
                            lastReport = now
                            val b = done
                            _items.update { list -> list.map { if (it.id == id) it.copy(bytes = b) else it } }
                        }
                    }
                    if (total > 0 && done < total) throw IOException("Connection closed early")
                    set(id) { it.copy(bytes = done, total = if (total > 0) total else done) }
                }
            }
            val target = fileOf(start)
            target.delete()
            if (!part.renameTo(target)) throw IOException("Couldn't save ${target.name}")
            set(id) { it.copy(status = DownloadStatus.DONE, error = null) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Paused or removed.
        } catch (e: Exception) {
            // A cancelled read (pause / remove) is not a failure.
            if (kotlinx.coroutines.currentCoroutineContext().isActive) {
                set(id) { it.copy(status = DownloadStatus.FAILED, error = e.message ?: e.javaClass.simpleName) }
            }
        } finally {
            jobs.remove(id)
            pump()
        }
    }

    private fun safeName(s: String): String =
        s.replace(Regex("""[\\/:*?"<>|\x00-\x1F]"""), " ").replace(Regex("\\s+"), " ").trim().trimEnd('.').take(120).ifBlank { "Video" }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.2f GB".format(bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> "%.0f MB".format(bytes / (1L shl 20).toDouble())
        else -> "%.0f KB".format(bytes / 1024.0)
    }
}
