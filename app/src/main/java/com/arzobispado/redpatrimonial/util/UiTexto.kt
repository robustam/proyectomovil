package com.arzobispado.redpatrimonial.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Texto que se muestra al usuario sin depender del idioma dentro del ViewModel:
 * - [Res]: un texto de strings.xml (se traduce según el idioma de la app).
 * - [Plano]: un texto que ya viene traducido (por ejemplo, el mensaje de error del backend,
 *   que responde en el idioma pedido en la cabecera Accept-Language).
 */
sealed class UiTexto {
    data class Plano(val texto: String) : UiTexto()

    class Res(@StringRes val id: Int, vararg val argumentos: Any) : UiTexto()

    fun resolver(contexto: Context): String = when (this) {
        is Plano -> texto
        is Res -> contexto.getString(id, *argumentos)
    }
}

/** Crea un texto de strings.xml (atajo para los ViewModels). */
fun texto(@StringRes id: Int, vararg argumentos: Any): UiTexto = UiTexto.Res(id, *argumentos)

/** Resuelve el texto en una pantalla Compose. */
@Composable
fun UiTexto.comoTexto(): String = resolver(LocalContext.current)
