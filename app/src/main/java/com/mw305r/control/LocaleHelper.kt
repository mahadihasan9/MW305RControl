package com.mw305r.control

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

object LocaleHelper {
    const val PREFS = "mw305r"

    fun lang(context: Context): String =
        context.getSharedPreferences(PREFS, 0).getString("lang", "en") ?: "en"

    fun setLang(context: Context, lang: String) {
        context.getSharedPreferences(PREFS, 0).edit().putString("lang", lang).apply()
    }

    fun wrap(context: Context): Context {
        val locale = Locale(lang(context))
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}

val LocalLang = staticCompositionLocalOf { "en" }

/** Tiny inline translator: English is the default, Bangla when selected. */
@Composable
fun tr(en: String, bn: String): String = if (LocalLang.current == "bn") bn else en
