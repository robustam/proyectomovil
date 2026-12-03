package com.arzobispado.redpatrimonial.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Idioma de la app (español por defecto, inglés). Usa las "preferencias de idioma por app"
 * de AndroidX: el cambio se guarda solo y en Android 13+ también aparece en Ajustes del sistema.
 */
object Idioma {
    const val ESPANOL = "es"
    const val INGLES = "en"
    val DISPONIBLES = listOf(ESPANOL, INGLES)

    /** Idioma elegido en la app o, si no eligió ninguno, el del teléfono. */
    fun actual(): Locale {
        val elegidos = AppCompatDelegate.getApplicationLocales()
        return if (elegidos.isEmpty) Locale.getDefault() else elegidos[0] ?: Locale.getDefault()
    }

    /** "es" o "en" (los demás idiomas usan español). */
    fun codigoActual(): String = actual().language.takeIf { it in DISPONIBLES } ?: ESPANOL

    /** Cambia el idioma: la pantalla se recrea automáticamente con los textos traducidos. */
    fun cambiar(codigo: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(codigo))
    }
}
