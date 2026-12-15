package com.example.data

import android.util.Base64
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Minimal WebDAV client for configuration backup sync.
 *
 * The backup JSON is stored as a single fixed-name file inside the
 * user-supplied WebDAV directory, so every device uploads/downloads the
 * same object. Credentials live in a separate preferences file that is
 * never included in the backup itself.
 */
object WebDavBackup {

    const val PREFS_NAME = "feather_webdav"
    const val KEY_URL = "webdav_url"
    const val KEY_USER = "webdav_user"
    const val KEY_PASSWORD = "webdav_password"
    private const val FILE_NAME = "feather-backup.json"

    private fun targetUrl(base: String): String {
        val trimmed = base.trim()
        require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            "WebDAV address must start with http:// or https://"
        }
        return if (trimmed.endsWith("/")) trimmed + FILE_NAME else "$trimmed/$FILE_NAME"
    }

    private fun open(url: String, user: String, password: String, method: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        if (user.isNotBlank()) {
            val token = Base64.encodeToString(
                "$user:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP
            )
            conn.setRequestProperty("Authorization", "Basic $token")
        }
        return conn
    }

    suspend fun upload(base: String, user: String, password: String, content: String) =
        withContext(Dispatchers.IO) {
            val url = targetUrl(base)
            var code = put(url, user, password, content)
            if (code == 404 || code == 409) {
                // Parent directory may not exist yet; try to create it, then retry once.
                runCatching {
                    val dir = url.removeSuffix(FILE_NAME)
                    val mk = open(dir, user, password, "MKCOL")
                    mk.responseCode
                    mk.disconnect()
                }
                code = put(url, user, password, content)
            }
            if (code !in 200..299) throw IOException("WebDAV upload failed (HTTP $code)")
        }

    private fun put(url: String, user: String, password: String, content: String): Int {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val conn = open(url, user, password, "PUT")
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.setFixedLengthStreamingMode(bytes.size)
        conn.outputStream.use { it.write(bytes) }
        val code = conn.responseCode
        conn.disconnect()
        return code
    }

    suspend fun download(base: String, user: String, password: String): String =
        withContext(Dispatchers.IO) {
            val conn = open(targetUrl(base), user, password, "GET")
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                throw IOException(
                    if (code == 404) "No backup found on WebDAV server"
                    else "WebDAV download failed (HTTP $code)"
                )
            }
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            text
        }
}
