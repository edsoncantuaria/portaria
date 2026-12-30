package app.portaria

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Contexto com o idioma escolhido no app ("en", "pt" ou "es"), independente do sistema. */
fun Context.withAppLanguage(code: String): Context {
    val locale = Locale.forLanguageTag(if (code == "pt") "pt-BR" else code)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration).apply { setLocale(locale) }
    return createConfigurationContext(config)
}
