package com.badboda.iptv.data

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/** Shared things: where the app keeps its files, the HTTP client and the JSON settings. */
object Core {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    /** %APPDATA%\Badboda IPTV on Windows, ~/.badboda-iptv elsewhere. Can be moved with -Dbadboda.home. */
    val dir: File by lazy {
        val custom = System.getProperty("badboda.home")
        val base = when {
            custom != null -> File(custom)
            System.getenv("APPDATA") != null -> File(System.getenv("APPDATA"), "Badboda IPTV")
            else -> File(System.getProperty("user.home"), ".badboda-iptv")
        }
        base.apply { mkdirs() }
    }

    val cacheDir: File by lazy { File(dir, "cache").apply { mkdirs() } }
}

/** Writes through a temp file, so a crash mid-write never leaves a half file behind. */
fun File.writeTextSafely(text: String) {
    parentFile?.mkdirs()
    val tmp = File(parentFile, "$name.tmp")
    tmp.writeText(text, Charsets.UTF_8)
    if (!tmp.renameTo(this)) {
        delete()
        tmp.renameTo(this)
    }
}
