package com.arzobispado.redpatrimonial.data.local

import android.content.Context
import android.content.SharedPreferences
import com.arzobispado.redpatrimonial.data.model.Sesion
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.Instant

/**
 * Guarda la sesión (token JWT + usuario) en el almacenamiento PRIVADO de la app,
 * para no pedir login cada vez que se abre. El token vence solo (por defecto 8 horas).
 * El respaldo en la nube está desactivado en el Manifest, así el token no sale del teléfono.
 */
object SesionStore {
    private const val ARCHIVO = "sesion_red_patrimonial"
    private const val CLAVE_SESION = "sesion"

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    @Volatile
    private var actual: Sesion? = null

    /** Se emite cuando el servidor rechaza el token (vencido o cuenta desactivada). */
    private val _expirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expirada: SharedFlow<Unit> = _expirada.asSharedFlow()

    fun iniciar(contexto: Context) {
        if (prefs != null) return
        prefs = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        actual = prefs?.getString(CLAVE_SESION, null)
            ?.let { runCatching { gson.fromJson(it, Sesion::class.java) }.getOrNull() }
            ?.takeIf { vigente(it) }
        if (actual == null) prefs?.edit()?.remove(CLAVE_SESION)?.apply()
    }

    fun sesion(): Sesion? = actual?.takeIf { vigente(it) }

    fun token(): String? = sesion()?.token

    fun guardar(sesion: Sesion) {
        actual = sesion
        prefs?.edit()?.putString(CLAVE_SESION, gson.toJson(sesion))?.apply()
    }

    fun cerrar() {
        actual = null
        prefs?.edit()?.remove(CLAVE_SESION)?.apply()
    }

    /** Lo llama el cliente HTTP al recibir un 401 con un token enviado. */
    fun marcarExpirada() {
        if (actual == null) return
        cerrar()
        _expirada.tryEmit(Unit)
    }

    private fun vigente(s: Sesion): Boolean =
        runCatching { Instant.parse(s.expiraEn).isAfter(Instant.now()) }.getOrDefault(false)
}
