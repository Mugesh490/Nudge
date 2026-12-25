package com.calmtodo.app.core.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.calmtodo.app.domain.model.AppLanguage
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "calm_todo_locale_prefs"
    private const val KEY_LANG_TAG = "app_lang_tag"

    fun getSavedLanguageTag(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG_TAG, "")
            .orEmpty()

    fun applyAndPersistLanguage(context: Context, language: AppLanguage, activity: Activity?) {
        val previous = getSavedLanguageTag(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG_TAG, language.tag)
            .commit()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val list = if (language.tag.isBlank()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(language.tag)
            }
            localeManager?.applicationLocales = list
        }

        if (previous != language.tag && activity != null) {
            activity.recreate()
        }
    }

    fun wrapContext(base: Context): Context {
        val tag = getSavedLanguageTag(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }
}
