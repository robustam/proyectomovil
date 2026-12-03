package com.arzobispado.redpatrimonial.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/** Error devuelto por el backend, ya traducido al idioma de la app (por ejemplo "No hay cupos suficientes"). */
class ErrorApi(mensaje: String, val codigoHttp: Int = 0) : Exception(mensaje)

/** El servidor no respondió (apagado, sin red o dirección incorrecta). */
class SinConexionException(causa: Throwable? = null) : Exception(causa)


/**
 * Indica si la app logra comunicarse con los microservicios.
 * Las pantallas lo usan para mostrar el aviso "Sin conexión con el servidor".
 */
object EstadoConexion {
    private val _enLinea = MutableStateFlow(true)
    val enLinea: StateFlow<Boolean> = _enLinea.asStateFlow()

    fun marcar(enLinea: Boolean) {
        _enLinea.value = enLinea
    }
}

/**
 * Ejecuta una llamada al backend y convierte los errores en excepciones claras.
 * Ya NO hay datos de prueba: si el servidor no responde, se informa al usuario.
 */
suspend fun <T> llamar(remoto: suspend () -> T): T =
    try {
        remoto().also { EstadoConexion.marcar(true) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        EstadoConexion.marcar(true)
        // Incluye 401 (credenciales incorrectas o sesión vencida) y 429 (demasiados intentos):
        // el backend ya envía el mensaje traducido.
        throw ErrorApi(mensajeDe(e), e.code())
    } catch (e: IOException) {
        EstadoConexion.marcar(false)
        throw SinConexionException(e)
    }

/** Lee el campo "mensaje" del JSON de error que envían los microservicios. */
private fun mensajeDe(e: HttpException): String = try {
    val cuerpo = e.response()?.errorBody()?.string().orEmpty()
    JSONObject(cuerpo).optString("mensaje").ifBlank { "HTTP ${e.code()}" }
} catch (ex: Exception) {
    "HTTP ${e.code()}"
}
