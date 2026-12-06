package br.edu.uea.passanorte

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

internal object AppLanguage {
    private const val PREFERENCES = "app_settings"
    private const val LANGUAGE = "language"

    @Volatile
    private var localizedContext: Context? = null

    fun current(context: Context): String =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(LANGUAGE, "pt-BR") ?: "pt-BR"

    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(current(context))
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList(locale))
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    fun initialize(context: Context) {
        localizedContext = wrap(context.applicationContext)
    }

    fun change(context: Context, language: String): Boolean {
        require(language == "pt-BR" || language == "en")
        if (current(context) == language) return false
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putString(LANGUAGE, language).apply()
        initialize(context)
        return true
    }

    fun locale(): Locale = checkNotNull(localizedContext).resources.configuration.locales[0]

    fun text(@StringRes id: Int, vararg args: Any): String {
        val context = checkNotNull(localizedContext)
        return if (args.isEmpty()) context.getString(id) else context.getString(id, *args)
    }
}
