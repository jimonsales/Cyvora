package com.cyvora.app.core.localization

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.app.LocaleManager
import java.util.Locale

object AppLocale {
    const val SYSTEM_DEFAULT = "system"
    const val ENGLISH = "en"
    const val FILIPINO = "fil-PH"
    const val CEBUANO = "ceb-PH"

    private const val PREFERENCES_NAME = "app_locale"
    private const val LANGUAGE_TAG_KEY = "language_tag"

    fun selectedLanguage(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            return if (locales.isEmpty) SYSTEM_DEFAULT else locales[0].toLanguageTag()
        }
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(LANGUAGE_TAG_KEY, SYSTEM_DEFAULT)
            ?: SYSTEM_DEFAULT
    }

    fun setLanguage(context: Context, languageTag: String) {
        require(languageTag in setOf(SYSTEM_DEFAULT, ENGLISH, FILIPINO, CEBUANO)) {
            "Unsupported application language: $languageTag"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager.applicationLocales = if (languageTag == SYSTEM_DEFAULT) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(languageTag)
            }
        } else {
            context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit()
                .apply {
                    if (languageTag == SYSTEM_DEFAULT) remove(LANGUAGE_TAG_KEY)
                    else putString(LANGUAGE_TAG_KEY, languageTag)
                }
                .apply()
        }
    }

    fun wrap(context: Context): Context {
        val languageTag = selectedLanguage(context)
        if (languageTag == SYSTEM_DEFAULT) return context

        val locale = Locale.forLanguageTag(languageTag)
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(configuration)
    }
}
