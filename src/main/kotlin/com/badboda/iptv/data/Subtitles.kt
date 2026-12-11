package com.badboda.iptv.data

import com.badboda.iptv.BuildInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

/** What the player knows about a video, used to find subtitles for it online. */
data class SubtitleQuery(val title: String, val season: Int? = null, val episode: Int? = null)

/**
 * Online subtitles from OpenSubtitles.com, saved per video so they come back the next time
 * (without using the daily download limit again). Same service and key as the Android app.
 */
object Subtitles {

    class SubtitleException(val reason: Reason, message: String? = null) : Exception(message ?: reason.name)

    enum class Reason { NO_KEY, BAD_KEY, LOGIN_FAILED, LIMIT, NETWORK }

    data class Result(
        val fileId: Long,
        val language: String,
        val release: String,
        val downloads: Int,
        val hearingImpaired: Boolean,
    )

    private const val BASE = "https://api.opensubtitles.com/api/v1"
    private val userAgent get() = "Badboda IPTV v${BuildInfo.VERSION}"
    private val JSON = "application/json".toMediaType()
    private var jwt: String? = null
    private var jwtAt = 0L

    val apiKey: String get() = Store.value.settings.openSubtitlesKey.trim().ifBlank { BuildInfo.OPENSUBTITLES_KEY }
    val enabled: Boolean get() = apiKey.isNotBlank()

    private fun request(path: String): Request.Builder {
        val key = apiKey
        if (key.isBlank()) throw SubtitleException(Reason.NO_KEY)
        return Request.Builder()
            .url(BASE + path)
            .header("Api-Key", key)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
    }

    private fun call(req: Request): JsonObject {
        val response = try {
            Core.http.newCall(req).execute()
        } catch (e: java.io.IOException) {
            throw SubtitleException(Reason.NETWORK, e.message)
        }
        response.use { r ->
            val body = r.body?.string().orEmpty()
            when (r.code) {
                in 200..299 -> return runCatching { Core.json.parseToJsonElement(body).jsonObject }.getOrElse { JsonObject(emptyMap()) }
                401, 403 -> throw SubtitleException(Reason.BAD_KEY, body.take(200))
                406, 429 -> throw SubtitleException(Reason.LIMIT, messageOf(body))
                else -> throw SubtitleException(Reason.NETWORK, "HTTP ${r.code}")
            }
        }
    }

    private fun JsonObject.s(key: String): String? = (this[key] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }
    private fun JsonObject.o(key: String): JsonObject? = this[key] as? JsonObject

    private fun messageOf(body: String): String? =
        runCatching { Core.json.parseToJsonElement(body).jsonObject.s("message") }.getOrNull()

    /** Logs in when a username and password are saved (more downloads a day); null otherwise. */
    private fun token(): String? {
        jwt?.let { if (System.currentTimeMillis() - jwtAt < 12 * 60 * 60 * 1000L) return it }
        val s = Store.value.settings
        if (s.openSubtitlesUser.isBlank() || s.openSubtitlesPass.isEmpty()) return null
        val body = buildJsonObject {
            put("username", s.openSubtitlesUser.trim())
            put("password", s.openSubtitlesPass)
        }.toString().toRequestBody(JSON)
        val res = try {
            call(request("/login").post(body).build())
        } catch (e: SubtitleException) {
            if (e.reason == Reason.BAD_KEY) throw SubtitleException(Reason.LOGIN_FAILED)
            throw e
        }
        return res.s("token")?.also { jwt = it; jwtAt = System.currentTimeMillis() }
    }

    /** Saved credentials changed: log in again next time. */
    fun resetLogin() { jwt = null }

    suspend fun search(q: SubtitleQuery, languages: List<String>): List<Result> = withContext(Dispatchers.IO) {
        val langs = languages.ifEmpty { listOf("ar") }.sorted().joinToString(",")
        val params = linkedMapOf("languages" to langs)
        val (name, year) = TitleCleaner.clean(q.title)
        params["query"] = name.lowercase()
        if (q.season != null && q.episode != null) {
            params["season_number"] = q.season.toString()
            params["episode_number"] = q.episode.toString()
            params["type"] = "episode"
        } else {
            if (year != null) params["year"] = year.toString()
            params["type"] = "movie"
        }
        // The API wants parameters sorted by name.
        val query = params.toSortedMap().entries.joinToString("&") { (k, v) ->
            k + "=" + java.net.URLEncoder.encode(v, "UTF-8").replace("+", "%20")
        }
        val res = call(request("/subtitles?$query").get().build())
        (res["data"] as? JsonArray).orEmpty().mapNotNull { el ->
            val a = (el as? JsonObject)?.o("attributes") ?: return@mapNotNull null
            val file = ((a["files"] as? JsonArray)?.firstOrNull() as? JsonObject) ?: return@mapNotNull null
            Result(
                fileId = file.s("file_id")?.toLongOrNull() ?: 0L,
                language = a.s("language").orEmpty(),
                release = a.s("release") ?: file.s("file_name").orEmpty(),
                downloads = a.s("download_count")?.toIntOrNull() ?: 0,
                hearingImpaired = a.s("hearing_impaired") == "true",
            )
        }.filter { it.fileId > 0 }.sortedByDescending { it.downloads }
    }

    /** Downloads [result] for the video [videoUrl] and keeps it. */
    suspend fun download(videoUrl: String, result: Result): SavedSubtitle = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("file_id", result.fileId)
            put("sub_format", "srt")
        }.toString().toRequestBody(JSON)
        val req = request("/download").post(body)
        token()?.let { req.header("Authorization", "Bearer $it") }
        val res = call(req.build())
        val link = res.s("link") ?: throw SubtitleException(Reason.LIMIT, res.s("message"))
        val bytes = try {
            Core.http.newCall(Request.Builder().url(link).header("User-Agent", userAgent).build()).execute().use { r ->
                if (!r.isSuccessful) throw SubtitleException(Reason.NETWORK, "HTTP ${r.code}")
                r.body?.bytes() ?: ByteArray(0)
            }
        } catch (e: java.io.IOException) {
            throw SubtitleException(Reason.NETWORK, e.message)
        }
        val dir = File(Core.dir, "subtitles").apply { mkdirs() }
        val file = File(dir, "${hash(videoUrl)}_${result.fileId}.srt")
        file.writeText(decode(bytes, result.language), Charsets.UTF_8)
        val saved = SavedSubtitle(file.absolutePath, result.language, languageLabel(result.language))
        Store.saveSubtitle(videoUrl, saved)
        saved
    }

    fun saved(videoUrl: String): List<SavedSubtitle> =
        Store.value.savedSubtitles[videoUrl].orEmpty().filter { File(it.path).exists() }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    val languages = listOf("ar", "en", "fr", "tr", "es", "de", "it", "pt", "fa", "ru")

    fun languageLabel(code: String): String = when (code.lowercase()) {
        "ar" -> "العربية"
        "en" -> "English"
        "fr" -> "Français"
        "tr" -> "Türkçe"
        "es" -> "Español"
        "de" -> "Deutsch"
        "it" -> "Italiano"
        "pt", "pt-br", "pt-pt" -> "Português"
        "fa" -> "فارسی"
        "ru" -> "Русский"
        else -> java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.ENGLISH).ifBlank { code }
    }

    /** Most files are UTF-8; older Arabic ones are often Windows-1256. */
    private fun decode(bytes: ByteArray, language: String): String {
        val data = if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            bytes.copyOfRange(3, bytes.size)
        } else bytes
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(data)).toString()
        } catch (_: CharacterCodingException) {
            val fallback = when (language.lowercase()) {
                "ar", "fa" -> "windows-1256"
                "tr" -> "windows-1254"
                "ru" -> "windows-1251"
                else -> "windows-1252"
            }
            String(data, runCatching { Charset.forName(fallback) }.getOrDefault(Charsets.ISO_8859_1))
        }
    }
}
