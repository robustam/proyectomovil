package com.arzobispado.redpatrimonial.data.remote

import com.arzobispado.redpatrimonial.BuildConfig

/**
 * Direcciones de los microservicios. Se definen en app/build.gradle.kts (BuildConfig):
 * - debug: http://10.0.2.2 (la "localhost" del computador visto desde el emulador).
 *   Para un teléfono real agrega en gradle.properties:  api.host=192.168.x.x
 * - release: https obligatorio (api.urlBaseRelease).
 */
object ApiConfig {
    const val URL_USUARIOS = BuildConfig.URL_USUARIOS
    const val URL_NODOS = BuildConfig.URL_NODOS
    const val URL_EVENTOS = BuildConfig.URL_EVENTOS
    const val URL_RUTAS = BuildConfig.URL_RUTAS
    const val URL_AVISOS = BuildConfig.URL_AVISOS

    const val TIMEOUT_SEGUNDOS = 10L
}
