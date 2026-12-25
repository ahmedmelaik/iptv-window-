package com.badboda.iptv.data

import com.badboda.iptv.BuildInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.Request
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * "Sign in with Google" for a desktop app: the browser opens Google's page, Google sends the
 * answer back to a one-time local address (http://127.0.0.1:port), and the code is swapped for
 * an ID token (OAuth 2.0 for installed apps, with PKCE).
 *
 * Needs a "Desktop app" OAuth client in the same Google Cloud project as Firebase
 * (GOOGLE_DESKTOP_CLIENT_ID / GOOGLE_DESKTOP_CLIENT_SECRET build secrets).
 */
object GoogleSignIn {
    data class Result(val idToken: String, val email: String?)

    val enabled: Boolean get() = BuildInfo.GOOGLE_CLIENT_ID.isNotBlank()

    private fun b64(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun signIn(): Result = withContext(Dispatchers.IO) {
        val verifier = b64(ByteArray(48).also { SecureRandom().nextBytes(it) })
        val challenge = b64(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val stateToken = b64(ByteArray(16).also { SecureRandom().nextBytes(it) })

        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 5 * 60_000
            val redirect = "http://127.0.0.1:${server.localPort}"
            val url = "https://accounts.google.com/o/oauth2/v2/auth" +
                "?client_id=${enc(BuildInfo.GOOGLE_CLIENT_ID)}" +
                "&redirect_uri=${enc(redirect)}" +
                "&response_type=code" +
                "&scope=${enc("openid email profile")}" +
                "&code_challenge=$challenge&code_challenge_method=S256" +
                "&state=$stateToken&prompt=select_account"
            openBrowser(url)

            fun answerOne(): String = server.accept().use { socket ->
                    socket.soTimeout = 15_000
                    val line = runCatching { socket.getInputStream().bufferedReader().readLine() }.getOrNull().orEmpty()
                    val target = line.split(' ').getOrNull(1).orEmpty()
                    val q = target.substringAfter('?', "")
                    val page = """
                        <!doctype html><html><head><meta charset="utf-8"><title>Bod TV</title></head>
                        <body style="background:#0D0A19;color:#F2EEFF;font-family:sans-serif;text-align:center;padding-top:80px">
                        <h2>Bod TV - IPTV Player</h2><p>تم تسجيل الدخول. يمكنك العودة إلى التطبيق.<br>Signed in. You can go back to the app.</p></body></html>
                    """.trimIndent().toByteArray(Charsets.UTF_8)
                    val out = socket.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${page.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(page)
                    out.flush()
                    q
                }
            // Browsers sometimes open an empty connection first: wait for the one with the answer.
            var query = ""
            try {
                repeat(6) {
                    if ("code=" in query || "error=" in query) return@repeat
                    query = runCatching { answerOne() }.getOrElse { e -> if (e is SocketTimeoutException) throw e else "" }
                }
            } catch (e: SocketTimeoutException) {
                throw IOException("Sign-in timed out")
            }
            val params = query.split('&').filter { '=' in it }.associate {
                URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8")
            }
            params["error"]?.let { throw IOException(it) }
            if (params["state"] != stateToken) throw IOException("Sign-in answer didn't match")
            val code = params["code"] ?: throw IOException("No sign-in code")

            val form = FormBody.Builder()
                .add("code", code)
                .add("client_id", BuildInfo.GOOGLE_CLIENT_ID)
                .add("client_secret", BuildInfo.GOOGLE_CLIENT_SECRET)
                .add("redirect_uri", redirect)
                .add("grant_type", "authorization_code")
                .add("code_verifier", verifier)
                .build()
            val req = Request.Builder().url("https://oauth2.googleapis.com/token").post(form).build()
            Core.http.newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw IOException("Google: HTTP ${r.code} ${text.take(200)}")
                val o = Core.json.parseToJsonElement(text).jsonObject
                val idToken = (o["id_token"] as? JsonPrimitive)?.content ?: throw IOException("No ID token")
                Result(idToken, emailOf(idToken))
            }
        }
    }

    private fun emailOf(idToken: String): String? = runCatching {
        val payload = String(Base64.getUrlDecoder().decode(idToken.split('.')[1]), Charsets.UTF_8)
        (Core.json.parseToJsonElement(payload).jsonObject["email"] as? JsonPrimitive)?.content
    }.getOrNull()

    fun openBrowser(url: String) {
        val ok = runCatching {
            if (java.awt.Desktop.isDesktopSupported()) { java.awt.Desktop.getDesktop().browse(URI(url)); true } else false
        }.getOrDefault(false)
        if (!ok) {
            val os = System.getProperty("os.name").lowercase()
            runCatching {
                when {
                    "win" in os -> ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
                    "mac" in os -> ProcessBuilder("open", url).start()
                    else -> ProcessBuilder("xdg-open", url).start()
                }
            }
        }
    }
}
