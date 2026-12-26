package com.temoogin.nadi

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

/**
 * نص التطبيق: the app's own language, for the places that are not activities.
 *
 * He picks Arabic or English inside the app, and AppCompat applies that to screens.
 * A notification is built by a service or a receiver, whose context carries the
 * phone's language instead, so a phone set to English produced English notification
 * titles over Arabic content. Everything a notification says is read through here,
 * so it follows the app's language and not the phone's.
 */
object AppText {

    fun language(base: Context): String {
        val tags = runCatching { AppCompatDelegate.getApplicationLocales() }.getOrNull()
        val tag = if (tags == null || tags.isEmpty) {
            Prefs(base).language()
        } else {
            tags.toLanguageTags()
        }
        return if (tag.startsWith("en")) "en" else "ar"
    }

    fun context(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(if (language(base) == "en") Locale.ENGLISH else Locale("ar"))
        return base.createConfigurationContext(config)
    }

    fun s(base: Context, res: Int, vararg args: Any): String =
        if (args.isEmpty()) context(base).getString(res) else context(base).getString(res, *args)
}
