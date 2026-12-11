package com.visionvx.app.ui

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Returns a string in a chosen language, regardless of the current app language.
 * Used for spoken cues, so voice announcements follow the Voice setting.
 */
fun localized(context: Context, languageTag: String, resId: Int): String {
    val config = Configuration(context.resources.configuration)
    config.setLocale(Locale.forLanguageTag(languageTag))
    return context.createConfigurationContext(config).getString(resId)
}
