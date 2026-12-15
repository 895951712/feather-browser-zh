package com.example.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

/**
 * In-app language selection for Feather.
 *
 * The UI text lives in Android string resources: the default `values/`
 * folder is English and `values-zh-rCN/` is Simplified Chinese. When the
 * user picks "follow system" the platform locale decides, so a phone set to
 * Chinese shows Chinese automatically. Picking a language explicitly wraps
 * every activity/service base context with that locale (see [wrap]).
 */
enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    SIMPLIFIED_CHINESE("zh-CN"),
    ENGLISH("en");

    companion object {
        fun fromName(name: String?): AppLanguage =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

object AppLocale {

    // Same preferences file BrowserPreferences uses, so the setting survives
    // alongside the other app preferences.
    private const val PREFS_NAME = "feather_browser_preferences"
    private const val KEY_APP_LANGUAGE = "pref_app_language"

    fun get(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromName(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.name))
    }

    fun set(context: Context, language: AppLanguage) {
        // commit() rather than apply(): the caller recreates the activity
        // immediately and attachBaseContext must already see the new value.
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LANGUAGE, language.name)
            .commit()
    }

    /**
     * Returns [base] reconfigured for the selected language, or [base]
     * unchanged when following the system language. Safe to call from
     * attachBaseContext of activities and services.
     */
    fun wrap(base: Context): Context {
        val tag = get(base).languageTag ?: return base
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            config.setLocale(locale)
        }
        return base.createConfigurationContext(config)
    }

    /** The locale the UI is currently rendered in. */
    fun currentLocale(context: Context): Locale =
        wrap(context).resources.configuration.locales[0]

    /** "zh-CN" when the UI language is Chinese, otherwise "en" (for web APIs). */
    fun languageTag(context: Context): String =
        if (currentLocale(context).language == "zh") "zh-CN" else "en"
}

/**
 * Reads a string resource in the currently selected app language.
 *
 * Use this instead of [Context.getString] from non-UI code (ViewModel,
 * services, repositories) whose context is the application context and
 * therefore does not carry the activity's locale override.
 */
fun Context.localizedString(@StringRes resId: Int, vararg formatArgs: Any?): String =
    AppLocale.wrap(this).getString(resId, *formatArgs)
