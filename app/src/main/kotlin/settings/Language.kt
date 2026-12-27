package com.wakit.app.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.wakit.app.BuildConfig
import java.util.Locale

/** Every language of the app, from the list in app/build.gradle.kts. */
val languages: List<String> = BuildConfig.LANGUAGES.split(",")

/** The language in its own words: English, עברית. */
fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
}

/** The chosen language, or empty for the one of the phone. */
fun chosenLanguage(
    context: Context,
    settings: Settings,
): String {
    val tag = if (Build.VERSION.SDK_INT >= 33) systemChoice(context) else settings.language
    val chosen = Locale.forLanguageTag(tag).language
    return languages.find { Locale.forLanguageTag(it).language == chosen }.orEmpty()
}

private fun systemChoice(context: Context): String =
    if (Build.VERSION.SDK_INT >= 33) {
        context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
    } else {
        ""
    }

fun chooseLanguage(
    activity: Activity,
    store: SettingsStore,
    code: String,
) {
    if (Build.VERSION.SDK_INT >= 33) {
        activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(code)
    } else {
        store.setLanguage(code).invokeOnCompletion { activity.runOnUiThread(activity::recreate) }
    }
}

/** Before Android 13 the app puts its own language in. */
fun Context.inLanguage(code: String): Context {
    if (Build.VERSION.SDK_INT >= 33 || code.isEmpty()) return this
    val locale = Locale.forLanguageTag(code)
    Locale.setDefault(locale)
    val changed = Configuration(resources.configuration)
    changed.setLocales(LocaleList(locale))
    return createConfigurationContext(changed)
}
