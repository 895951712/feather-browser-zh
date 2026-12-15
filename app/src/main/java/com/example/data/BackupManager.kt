package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.data.model.BrowserProfile
import com.example.data.model.Bookmark
import com.example.data.model.CustomShortcut
import com.example.data.model.DismissedShortcut
import com.example.data.model.SiteException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Full configuration backup/restore for moving between phones.
 *
 * Covers every browsing profile (the multi-account containers) with all of
 * their per-profile settings, plus bookmarks, custom shortcuts, dismissed
 * shortcuts, site ad-block exceptions and the app preferences. Cookies,
 * website logins, history, tabs and downloads are intentionally not backed
 * up: logins stay on the device that created them.
 *
 * The file is plain JSON so it can be inspected or kept anywhere. It may
 * contain per-profile proxy URLs, so treat it like a password file.
 */
object BackupManager {

    private const val FORMAT = "feather-browser-backup"
    private const val FORMAT_VERSION = 1
    private const val PREFS_NAME = "feather_browser_preferences"

    data class Summary(
        val profiles: Int,
        val bookmarks: Int,
        val shortcuts: Int,
        val exceptions: Int
    )

    suspend fun export(context: Context, database: AppDatabase): String =
        withContext(Dispatchers.IO) {
            val profiles = database.profileDao().getAllProfilesOnce()
            val bookmarks = database.bookmarkDao().getAllBookmarksOnce()
            val shortcuts = database.shortcutDao().getAllShortcutsOnce()
            val dismissed = database.dismissedShortcutDao().getAllDismissedOnce()
            val exceptions = database.privacyDao().getAllExceptionsOnce()

            val root = JSONObject()
            root.put("format", FORMAT)
            root.put("version", FORMAT_VERSION)
            root.put("exportedAt", System.currentTimeMillis())
            root.put("profiles", JSONArray().apply {
                profiles.forEach { put(it.toJson()) }
            })
            root.put("bookmarks", JSONArray().apply {
                bookmarks.forEach { put(it.toJson()) }
            })
            root.put("shortcuts", JSONArray().apply {
                shortcuts.forEach { put(it.toJson()) }
            })
            root.put("dismissedShortcuts", JSONArray().apply {
                dismissed.forEach { put(it.toJson()) }
            })
            root.put("siteExceptions", JSONArray().apply {
                exceptions.forEach { put(it.toJson()) }
            })
            root.put("preferences", exportPreferences(context))
            root.toString(2)
        }

    suspend fun import(context: Context, database: AppDatabase, raw: String): Summary =
        withContext(Dispatchers.IO) {
            val root = try {
                JSONObject(raw)
            } catch (e: Exception) {
                throw IllegalArgumentException("Not a Feather Browser backup file")
            }
            if (root.optString("format") != FORMAT) {
                throw IllegalArgumentException("Not a Feather Browser backup file")
            }
            if (root.optInt("version", 0) > FORMAT_VERSION) {
                throw IllegalArgumentException("Backup was made by a newer version")
            }

            val profiles = root.optJSONArray("profiles").objects()
                .map { it.toProfile() }
                .filter { !it.isPrivate }
            if (profiles.isEmpty()) {
                throw IllegalArgumentException("Backup contains no profiles")
            }
            val profileIds = profiles.map { it.id }.toSet()
            val bookmarks = root.optJSONArray("bookmarks").objects()
                .map { it.toBookmark() }
                .filter { it.profileId in profileIds }
            val shortcuts = root.optJSONArray("shortcuts").objects()
                .map { it.toShortcut() }
                .filter { it.profileId in profileIds }
            val dismissed = root.optJSONArray("dismissedShortcuts").objects()
                .map { it.toDismissed() }
                .filter { it.profileId in profileIds }
            val exceptions = root.optJSONArray("siteExceptions").objects()
                .map { it.toException() }

            database.withTransaction {
                database.bookmarkDao().deleteAllBookmarks()
                database.shortcutDao().deleteAllShortcuts()
                database.dismissedShortcutDao().deleteAllDismissed()
                database.privacyDao().clearAllExceptions()
                database.profileDao().deleteAllProfiles()
                profiles.forEach { database.profileDao().insertProfile(it) }
                if (bookmarks.isNotEmpty()) {
                    database.bookmarkDao().insertBookmarks(bookmarks)
                }
                shortcuts.forEach { database.shortcutDao().insertShortcut(it) }
                dismissed.forEach {
                    database.dismissedShortcutDao().insertDismissedShortcut(it)
                }
                exceptions.forEach { database.privacyDao().setException(it) }
            }

            root.optJSONObject("preferences")?.let { importPreferences(context, it) }

            Summary(
                profiles = profiles.size,
                bookmarks = bookmarks.size,
                shortcuts = shortcuts.size,
                exceptions = exceptions.size
            )
        }

    // ---- preferences (generic typed dump) ----

    private fun exportPreferences(context: Context): JSONObject {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val out = JSONObject()
        for ((key, value) in prefs.all) {
            val entry = JSONObject()
            when (value) {
                is String -> entry.put("t", "s").put("v", value)
                is Boolean -> entry.put("t", "b").put("v", value)
                is Int -> entry.put("t", "i").put("v", value)
                is Long -> entry.put("t", "l").put("v", value)
                is Float -> entry.put("t", "f").put("v", value.toDouble())
                is Set<*> -> entry.put("t", "ss").put(
                    "v", JSONArray().apply { value.forEach { put(it.toString()) } }
                )
                else -> continue
            }
            out.put(key, entry)
        }
        return out
    }

    private fun importPreferences(context: Context, data: JSONObject) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().clear()
        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val entry = data.optJSONObject(key) ?: continue
            when (entry.optString("t")) {
                "s" -> editor.putString(key, entry.optString("v"))
                "b" -> editor.putBoolean(key, entry.optBoolean("v"))
                "i" -> editor.putInt(key, entry.optInt("v"))
                "l" -> editor.putLong(key, entry.optLong("v"))
                "f" -> editor.putFloat(key, entry.optDouble("v").toFloat())
                "ss" -> {
                    val arr = entry.optJSONArray("v")
                    val set = mutableSetOf<String>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) set += arr.optString(i)
                    }
                    editor.putStringSet(key, set)
                }
            }
        }
        editor.commit()
    }

    // ---- entity <-> JSON ----

    private fun JSONArray?.objects(): List<JSONObject> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }
    }

    private fun BrowserProfile.toJson() = JSONObject().apply {
        put("id", id)
        put("displayName", displayName)
        put("iconName", iconName)
        put("colorHex", colorHex)
        put("createdAt", createdAt)
        put("fingerprintPreset", fingerprintPreset)
        put("customUserAgent", customUserAgent)
        put("adBlockEnabled", adBlockEnabled)
        put("blockThirdPartyCookies", blockThirdPartyCookies)
        put("backgroundPlayEnabled", backgroundPlayEnabled)
        put("fingerprintSeed", fingerprintSeed)
        put("webRtcProtectionEnabled", webRtcProtectionEnabled)
        put("proxyUrl", proxyUrl)
        put("requireDeviceAuth", requireDeviceAuth)
    }

    private fun JSONObject.toProfile() = BrowserProfile(
        id = optString("id"),
        displayName = optString("displayName", "Personal"),
        iconName = optString("iconName", "person"),
        colorHex = optString("colorHex", "#3B82F6"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        isPrivate = false,
        fingerprintPreset = optString("fingerprintPreset", "DEFAULT"),
        customUserAgent = optString("customUserAgent", ""),
        adBlockEnabled = optBoolean("adBlockEnabled", true),
        blockThirdPartyCookies = optBoolean("blockThirdPartyCookies", true),
        backgroundPlayEnabled = optBoolean("backgroundPlayEnabled", true),
        fingerprintSeed = optLong("fingerprintSeed", 0L),
        webRtcProtectionEnabled = optBoolean("webRtcProtectionEnabled", true),
        proxyUrl = optString("proxyUrl", ""),
        requireDeviceAuth = optBoolean("requireDeviceAuth", false)
    )

    private fun Bookmark.toJson() = JSONObject().apply {
        put("profileId", profileId)
        put("folderName", folderName)
        put("title", title)
        put("url", url)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toBookmark() = Bookmark(
        id = 0,
        profileId = optString("profileId"),
        folderName = optString("folderName", "Mobile Bookmarks"),
        title = optString("title"),
        url = optString("url"),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun CustomShortcut.toJson() = JSONObject().apply {
        put("id", id)
        put("profileId", profileId)
        put("title", title)
        put("url", url)
        put("position", position)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toShortcut() = CustomShortcut(
        id = optString("id"),
        profileId = optString("profileId"),
        title = optString("title"),
        url = optString("url"),
        position = optInt("position", 0),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun DismissedShortcut.toJson() = JSONObject().apply {
        put("id", id)
        put("profileId", profileId)
        put("url", url)
        put("dismissedAt", dismissedAt)
    }

    private fun JSONObject.toDismissed() = DismissedShortcut(
        id = optString("id"),
        profileId = optString("profileId"),
        url = optString("url"),
        dismissedAt = optLong("dismissedAt", System.currentTimeMillis())
    )

    private fun SiteException.toJson() = JSONObject().apply {
        put("domain", domain)
        put("isAdBlockDisabled", isAdBlockDisabled)
        put("addedAt", addedAt)
    }

    private fun JSONObject.toException() = SiteException(
        domain = optString("domain"),
        isAdBlockDisabled = optBoolean("isAdBlockDisabled", true),
        addedAt = optLong("addedAt", System.currentTimeMillis())
    )
}
