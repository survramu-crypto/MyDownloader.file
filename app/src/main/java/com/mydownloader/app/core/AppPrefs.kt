package com.mydownloader.app.core

import android.content.Context
import com.mydownloader.app.ui.theme.AppThemeMode
import org.json.JSONArray

object AppPrefs {
    private const val PREF_NAME = "qyvro_prefs"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LANG = "language_code"
    private const val KEY_NAME = "profile_name"
    private const val KEY_AVATAR = "avatar_index"
    private const val KEY_WIFI_ONLY = "wifi_only"
    private const val KEY_DEFAULT_QUALITY = "default_quality"
    private const val KEY_SEARCH_HISTORY = "search_history"
    private const val KEY_URL_HISTORY = "url_history"
    private const val KEY_INTERESTS = "interest_tags"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(context: Context): AppThemeMode {
        val raw = prefs(context).getString(KEY_THEME, AppThemeMode.DARK.name) ?: AppThemeMode.DARK.name
        return runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.DARK)
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        prefs(context).edit().putString(KEY_THEME, mode.name).apply()
    }

    fun getLanguage(context: Context): String =
        prefs(context).getString(KEY_LANG, "en") ?: "en"

    fun setLanguage(context: Context, code: String) {
        prefs(context).edit().putString(KEY_LANG, code).apply()
    }

    fun getProfileName(context: Context): String =
        prefs(context).getString(KEY_NAME, "QYVRO User") ?: "QYVRO User"

    fun setProfileName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_NAME, name.trim().ifEmpty { "QYVRO User" }).apply()
    }

    fun getAvatarIndex(context: Context): Int =
        prefs(context).getInt(KEY_AVATAR, 0)

    fun setAvatarIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_AVATAR, index).apply()
    }

    fun isWifiOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WIFI_ONLY, false)

    fun setWifiOnly(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
    }

    fun getDefaultQuality(context: Context): String =
        prefs(context).getString(KEY_DEFAULT_QUALITY, "ask") ?: "ask"

    fun setDefaultQuality(context: Context, quality: String) {
        prefs(context).edit().putString(KEY_DEFAULT_QUALITY, quality).apply()
    }

    fun getSearchHistory(context: Context): List<String> = readStringList(context, KEY_SEARCH_HISTORY)

    fun addSearchHistory(context: Context, query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val updated = listOf(clean) + getSearchHistory(context).filterNot { it.equals(clean, true) }
        saveStringList(context, KEY_SEARCH_HISTORY, updated.take(25))
        recordInterest(context, clean)
    }

    fun removeSearchHistory(context: Context, query: String) {
        val updated = getSearchHistory(context).filterNot { it.equals(query, true) }
        saveStringList(context, KEY_SEARCH_HISTORY, updated)
    }

    fun clearSearchHistory(context: Context) {
        saveStringList(context, KEY_SEARCH_HISTORY, emptyList())
    }

    fun getUrlHistory(context: Context): List<String> = readStringList(context, KEY_URL_HISTORY)

    fun addUrlHistory(context: Context, url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        val updated = listOf(clean) + getUrlHistory(context).filterNot { it == clean }
        saveStringList(context, KEY_URL_HISTORY, updated.take(40))
    }

    fun removeUrlHistory(context: Context, url: String) {
        val updated = getUrlHistory(context).filterNot { it == url }
        saveStringList(context, KEY_URL_HISTORY, updated)
    }

    fun clearUrlHistory(context: Context) {
        saveStringList(context, KEY_URL_HISTORY, emptyList())
    }

    fun getInterests(context: Context): List<String> = readStringList(context, KEY_INTERESTS)

    fun recordInterest(context: Context, topic: String) {
        val clean = topic.trim()
        if (clean.length < 2) return
        val updated = listOf(clean) + getInterests(context).filterNot { it.equals(clean, true) }
        saveStringList(context, KEY_INTERESTS, updated.take(12))
    }

    private fun readStringList(context: Context, key: String): List<String> {
        val raw = prefs(context).getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun saveStringList(context: Context, key: String, items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs(context).edit().putString(key, arr.toString()).apply()
    }
}
