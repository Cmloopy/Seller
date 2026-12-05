package com.pro.naylaibaonhieu.common

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat

object LocaleHelper {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_LANGUAGE = "language_code"

    const val LANG_VI = "vi"
    const val LANG_EN = "en"

    fun applySavedLocale(context: Context) {
        val lang = getSavedLanguage(context)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
    }

    fun setLanguage(context: Context, langCode: String) {
        val normalized = if (langCode == LANG_EN) LANG_EN else LANG_VI
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_LANGUAGE, normalized)
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized))
    }

    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, null)
        return if (saved == LANG_EN || saved == LANG_VI) saved else LANG_VI
    }

    fun getCurrentLanguage(context: Context): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (!locales.isEmpty) {
            val tag = locales.toLanguageTags()
            return if (tag.startsWith(LANG_EN, ignoreCase = true)) LANG_EN else LANG_VI
        }
        return getSavedLanguage(context)
    }
}
