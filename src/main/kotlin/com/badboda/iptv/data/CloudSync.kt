package com.badboda.iptv.data

import com.badboda.iptv.BuildInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Base64

/**
 * Sync with the Android app through the same Firebase project (Auth + Firestore REST API):
 * favorites, "continue watching" positions and watched marks of the main profile.
 *
 * Two ways in: "Sign in with Google" (browser), or link the PC to a signed-in phone with a
 * 6-letter code, exactly like the Android TV link (the phone can send its subscriptions along,
 * encrypted with a key made from the code).
 *
 * Same documents as the Android app: users/{account}/fav|resume|watched/{hash}, newest change wins.
 * Firestore REST has no live listener, so changes are polled every 30 s (only changed documents).
 */
object CloudSync {

    data class State(
        val signedIn: Boolean = false,
        val who: String = "",
        val linkedDevice: Boolean = false,
        val busy: Boolean = false,
        val pairingCode: String? = null,
        val error: String? = null,
        val lastSync: Long = 0L,
    )

    @Serializable
    private data class Saved(
        val uid: String = "",
        val refreshToken: String = "",
        val account: String = "",
        val linked: Boolean = false,
        val who: String = "",
        /** Newest change time seen per collection. */
        val seen: Map<String, Long> = emptyMap(),
        /** Collections fully merged once (local items not in the cloud get uploaded then). */
        val merged: Set<String> = emptySet(),
    )

    private const val MAIN = "main"
    private val COLLECTIONS = listOf("fav", "resume", "watched")

    val enabled: Boolean get() = BuildInfo.FIREBASE_API_KEY.isNotBlank() && BuildInfo.FIREBASE_PROJECT_ID.isNotBlank()
    val googleEnabled: Boolean get() = enabled && GoogleSignIn.enabled

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file get() = File(Core.dir, "sync.json")
    private var saved = Saved()
    private var idToken: String? = null
    private var idTokenUntil = 0L
    private val tokenLock = Mutex()
    private var pollJob: Job? = null
    private var pairingJob: Job? = null

    private val JSON = "application/json".toMediaType()
    private val apiKey get() = BuildInfo.FIREBASE_API_KEY
    private val docsRoot get() = "projects/${BuildInfo.FIREBASE_PROJECT_ID}/databases/(default)/documents"

    fun init() {
        if (!enabled) return
        saved = runCatching { Core.json.decodeFromString<Saved>(file.readText()) }.getOrNull() ?: Saved()
        if (saved.account.isNotBlank() && saved.refreshToken.isNotBlank()) {
            publishSignedIn()
            startPolling()
        }
    }

    private fun persist() {
        runCatching { file.writeTextSafely(Core.json.encodeToString(Saved.serializer(), saved)) }
    }

    private fun publishSignedIn() {
        _state.value = State(
            signedIn = saved.account.isNotBlank(),
            who = if (saved.linked) "" else saved.who,
            linkedDevice = saved.linked,
            lastSync = _state.value.lastSync,
        )
    }

    // ------------------------------------------------------------ Firebase Auth (REST)

    private suspend fun post(url: String, body: String, form: Boolean = false): JsonObject = withContext(Dispatchers.IO) {
        val type = if (form) "application/x-www-form-urlencoded".toMediaType() else JSON
        val req = Request.Builder().url(url).post(body.toRequestBody(type)).build()
        Core.http.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException(errorMessage(text) ?: "HTTP ${r.code}")
            Core.json.parseToJsonElement(text).jsonObject
        }
    }

    private fun errorMessage(text: String): String? = runCatching {
        Core.json.parseToJsonElement(text).jsonObject["error"]?.let { e ->
            (e as? JsonObject)?.get("message")?.jsonPrimitive?.content ?: (e as? JsonPrimitive)?.content
        }
    }.getOrNull()

    private fun JsonObject.s(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun takeSession(o: JsonObject, idKey: String = "idToken", refreshKey: String = "refreshToken", uidKey: String = "localId", expiresKey: String = "expiresIn") {
        idToken = o.s(idKey)
        idTokenUntil = System.currentTimeMillis() + ((o.s(expiresKey)?.toLongOrNull() ?: 3600L) - 120L) * 1000L
        saved = saved.copy(uid = o.s(uidKey) ?: saved.uid, refreshToken = o.s(refreshKey) ?: saved.refreshToken)
    }

    private suspend fun signUpAnonymous() {
        val o = post("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey", """{"returnSecureToken":true}""")
        takeSession(o)
    }

    /** A valid ID token, refreshed when needed. */
    private suspend fun token(): String = tokenLock.withLock {
        val now = System.currentTimeMillis()
        idToken?.let { if (now < idTokenUntil) return it }
        if (saved.refreshToken.isBlank()) throw IOException("Not signed in")
        val o = post(
            "https://securetoken.googleapis.com/v1/token?key=$apiKey",
            "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(saved.refreshToken, "UTF-8"),
            form = true,
        )
        takeSession(o, idKey = "id_token", refreshKey = "refresh_token", uidKey = "user_id", expiresKey = "expires_in")
        persist()
        idToken ?: throw IOException("No token")
    }

    // ------------------------------------------------------------ sign in / out

    fun signInWithGoogle() {
        if (!googleEnabled || _state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                val google = GoogleSignIn.signIn()
                val body = buildJsonObject {
                    put("postBody", "id_token=${google.idToken}&providerId=google.com")
                    put("requestUri", "http://localhost")
                    put("returnSecureToken", true)
                    put("returnIdpCredential", true)
                }
                val o = post("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$apiKey", body.toString())
                stopPairing()
                saved = Saved()
                takeSession(o)
                saved = saved.copy(account = saved.uid, linked = false, who = o.s("email") ?: google.email ?: o.s("displayName").orEmpty())
                persist()
                publishSignedIn()
                startPolling()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun signOut() {
        pollJob?.cancel()
        stopPairing()
        saved = Saved()
        idToken = null
        file.delete()
        _state.value = State()
    }

    // ------------------------------------------------------------ link with a phone (like a TV)

    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun startPairing() {
        if (!enabled || _state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        pairingJob?.cancel()
        pairingJob = scope.launch {
            try {
                if (saved.refreshToken.isBlank()) signUpAnonymous()
                val uid = saved.uid
                val code = (1..6).map { CODE_CHARS.random() }.joinToString("")
                val doc = "pairing/$code"
                write(doc, mapOf("tv" to uid, "t" to Timestamp(System.currentTimeMillis())))
                _state.update { it.copy(busy = false, pairingCode = code) }
                val until = System.currentTimeMillis() + 15 * 60_000L
                while (isActive && System.currentTimeMillis() < until) {
                    delay(3000)
                    val fields = read(doc) ?: continue
                    val account = fields.str("account") ?: continue
                    saved = saved.copy(account = account, linked = true, who = "", seen = emptyMap(), merged = emptySet())
                    persist()
                    fields.str("src")?.let { enc ->
                        runCatching {
                            val text = decrypt(enc, linkKey(code, uid))
                            val list = Core.json.decodeFromString<List<Source>>(text)
                            // Saved last = active: the phone's active subscription.
                            list.reversed().forEach { Store.saveSource(it) }
                        }
                    }
                    runCatching { delete(doc) }
                    _state.update { it.copy(pairingCode = null) }
                    publishSignedIn()
                    startPolling()
                    return@launch
                }
                _state.update { it.copy(pairingCode = null) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, pairingCode = null, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    fun stopPairing() {
        pairingJob?.cancel()
        pairingJob = null
        if (_state.value.pairingCode != null || _state.value.busy) _state.update { it.copy(pairingCode = null, busy = false) }
    }

    private fun linkKey(code: String, tv: String) = javax.crypto.spec.SecretKeySpec(
        MessageDigest.getInstance("SHA-256").digest("badboda-link|$code|$tv".toByteArray()), "AES",
    )

    private fun decrypt(data: String, key: javax.crypto.SecretKey): String {
        val raw = Base64.getDecoder().decode(data)
        val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        c.init(javax.crypto.Cipher.DECRYPT_MODE, key, javax.crypto.spec.GCMParameterSpec(128, raw.copyOfRange(0, 12)))
        return String(c.doFinal(raw.copyOfRange(12, raw.size)), Charsets.UTF_8)
    }

    // ------------------------------------------------------------ Firestore (REST)

    private class Timestamp(val ms: Long)

    private fun value(v: Any?): JsonObject = buildJsonObject {
        when (v) {
            null -> put("nullValue", null as String?)
            is String -> put("stringValue", v)
            is Boolean -> put("booleanValue", v)
            is Int, is Long -> put("integerValue", v.toString())
            is Timestamp -> put("timestampValue", java.time.Instant.ofEpochMilli(v.ms).toString())
            else -> put("stringValue", v.toString())
        }
    }

    private fun Map<String, JsonElement>.str(key: String): String? =
        (this[key] as? JsonObject)?.get("stringValue")?.jsonPrimitive?.content

    private fun Map<String, JsonElement>.long(key: String): Long? {
        val o = this[key] as? JsonObject ?: return null
        return (o["integerValue"] ?: o["doubleValue"])?.jsonPrimitive?.content?.toDoubleOrNull()?.toLong()
    }

    private fun Map<String, JsonElement>.bool(key: String): Boolean? =
        (this[key] as? JsonObject)?.get("booleanValue")?.jsonPrimitive?.content?.toBooleanStrictOrNull()

    private suspend fun request(method: String, path: String, body: String? = null): String? = withContext(Dispatchers.IO) {
        val t = token()
        val req = Request.Builder()
            .url("https://firestore.googleapis.com/v1/$path")
            .header("Authorization", "Bearer $t")
            .method(method, body?.toRequestBody(JSON))
            .build()
        Core.http.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (r.code == 404) return@withContext null
            if (!r.isSuccessful) throw IOException(errorMessage(text) ?: "HTTP ${r.code}")
            text
        }
    }

    private suspend fun write(doc: String, fields: Map<String, Any?>) {
        val body = buildJsonObject { putJsonObject("fields") { fields.forEach { (k, v) -> put(k, value(v)) } } }
        request("PATCH", "$docsRoot/$doc", body.toString())
    }

    private suspend fun read(doc: String): Map<String, JsonElement>? {
        val text = request("GET", "$docsRoot/$doc") ?: return null
        return Core.json.parseToJsonElement(text).jsonObject["fields"]?.jsonObject
    }

    private suspend fun delete(doc: String) { request("DELETE", "$docsRoot/$doc") }

    /** Every document of a collection. */
    private suspend fun listAll(collection: String): List<Map<String, JsonElement>> {
        val out = mutableListOf<Map<String, JsonElement>>()
        var page: String? = null
        do {
            val q = "pageSize=300" + (page?.let { "&pageToken=" + URLEncoder.encode(it, "UTF-8") } ?: "")
            val text = request("GET", "$docsRoot/users/${saved.account}/$collection?$q") ?: break
            val o = Core.json.parseToJsonElement(text).jsonObject
            o["documents"]?.jsonArray?.forEach { d -> d.jsonObject["fields"]?.jsonObject?.let { out += it } }
            page = o.s("nextPageToken")
        } while (page != null)
        return out
    }

    /** Documents changed after [after] (ms). */
    private suspend fun changedSince(collection: String, after: Long): List<Map<String, JsonElement>> {
        val body = buildJsonObject {
            putJsonObject("structuredQuery") {
                putJsonArray("from") { add(buildJsonObject { put("collectionId", collection) }) }
                putJsonObject("where") {
                    putJsonObject("fieldFilter") {
                        putJsonObject("field") { put("fieldPath", "t") }
                        put("op", "GREATER_THAN")
                        put("value", buildJsonObject { put("integerValue", after.toString()) })
                    }
                }
            }
        }
        val text = request("POST", "$docsRoot/users/${saved.account}:runQuery", body.toString()) ?: return emptyList()
        return (Core.json.parseToJsonElement(text) as? JsonArray).orEmpty().mapNotNull {
            it.jsonObject["document"]?.jsonObject?.get("fields")?.jsonObject
        }
    }

    // ------------------------------------------------------------ polling

    fun syncNow() { if (saved.account.isNotBlank()) startPolling() }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                try {
                    for (c in COLLECTIONS) syncCollection(c)
                    _state.update { it.copy(lastSync = System.currentTimeMillis(), error = null, busy = false) }
                } catch (e: Exception) {
                    _state.update { it.copy(error = e.message ?: e.javaClass.simpleName, busy = false) }
                }
                delay(30_000)
            }
        }
    }

    private suspend fun syncCollection(c: String) {
        val first = c !in saved.merged
        val docs = if (first) listAll(c) else changedSince(c, (saved.seen[c] ?: 0L) - 5 * 60_000L)
        var newest = saved.seen[c] ?: 0L
        val remoteKeys = mutableSetOf<String>()
        for (d in docs) {
            if ((d.str("pf") ?: MAIN) != MAIN) continue
            val t = d.long("t") ?: 0L
            newest = maxOf(newest, t)
            when (c) {
                "fav" -> {
                    val key = d.str("k") ?: continue
                    remoteKeys += key
                    if (t > (Store.value.times["f:$key"] ?: 0L)) Store.applyFavorite(key, d.bool("on") == true, t)
                }
                "watched" -> {
                    val url = d.str("u") ?: continue
                    remoteKeys += url
                    if (t > (Store.value.times["w:$url"] ?: 0L)) Store.applyWatched(url, d.bool("on") == true, t)
                }
                "resume" -> {
                    val url = d.str("u") ?: continue
                    remoteKeys += url
                    if (t <= Store.resumeTime(url)) continue
                    if (d.bool("del") == true) {
                        Store.applyResumeRemoved(url, t)
                    } else {
                        Store.applyResume(
                            ResumeEntry(
                                url = url,
                                title = d.str("n").orEmpty(),
                                image = d.str("i"),
                                position = d.long("p") ?: 0L,
                                duration = d.long("d") ?: 0L,
                                time = t,
                            ),
                        )
                    }
                }
            }
        }
        if (first) {
            // Things only this PC has go up once.
            val s = Store.value
            when (c) {
                "fav" -> s.favorites.filter { it !in remoteKeys }.forEach {
                    pushFavorite(it, true, (s.times["f:$it"] ?: 1L).coerceAtLeast(1L))
                }
                "watched" -> s.watched.filter { it !in remoteKeys }.forEach {
                    pushWatched(it, true, (s.times["w:$it"] ?: 1L).coerceAtLeast(1L))
                }
                "resume" -> s.resume.values.filter { it.url !in remoteKeys }.forEach { pushResume(it) }
            }
            saved = saved.copy(merged = saved.merged + c)
        }
        saved = saved.copy(seen = saved.seen + (c to newest))
        persist()
    }

    // ------------------------------------------------------------ local changes → cloud

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(24)

    private suspend fun pushFavorite(key: String, on: Boolean, t: Long) =
        write("users/${saved.account}/fav/${hash(key)}", mapOf("k" to key, "pf" to MAIN, "on" to on, "t" to t))

    private suspend fun pushWatched(url: String, on: Boolean, t: Long) =
        write("users/${saved.account}/watched/${hash(url)}", mapOf("u" to url, "pf" to MAIN, "on" to on, "t" to t))

    private suspend fun pushResume(e: ResumeEntry) = write(
        "users/${saved.account}/resume/${hash(e.url)}",
        mapOf("u" to e.url, "pf" to MAIN, "p" to e.position, "d" to e.duration, "n" to e.title, "i" to e.image, "del" to false, "t" to e.time),
    )

    private fun local(block: suspend () -> Unit) {
        if (!enabled || saved.account.isBlank()) return
        scope.launch { runCatching { block() } }
    }

    fun favoriteChanged(key: String, on: Boolean, t: Long) = local { pushFavorite(key, on, t) }
    fun watchedChanged(url: String, on: Boolean, t: Long) = local { pushWatched(url, on, t) }
    private val lastResumePush = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** Positions are saved every 10 s while watching; the cloud gets one a minute, plus the last one. */
    fun resumeSaved(e: ResumeEntry, force: Boolean = false) {
        val now = System.currentTimeMillis()
        val last = lastResumePush[e.url] ?: 0L
        if (!force && now - last < 60_000) return
        lastResumePush[e.url] = now
        local { pushResume(e) }
    }
    fun resumeRemoved(url: String, t: Long) = local {
        write("users/${saved.account}/resume/${hash(url)}", mapOf("u" to url, "pf" to MAIN, "del" to true, "t" to t))
    }
}
