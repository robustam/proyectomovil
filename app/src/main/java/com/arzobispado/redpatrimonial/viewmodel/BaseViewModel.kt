package com.arzobispado.redpatrimonial.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arzobispado.redpatrimonial.R
import com.arzobispado.redpatrimonial.data.repository.ErrorApi
import com.arzobispado.redpatrimonial.data.repository.SinConexionException
import com.arzobispado.redpatrimonial.util.UiTexto
import com.arzobispado.redpatrimonial.util.texto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

/**
 * Base de todos los ViewModels: maneja el indicador de carga y los mensajes
 * (éxito o error) que las pantallas muestran en un Snackbar, en el idioma de la app.
 */
abstract class BaseViewModel : ViewModel() {

    protected val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    protected val _mensaje = MutableStateFlow<UiTexto?>(null)
    val mensaje: StateFlow<UiTexto?> = _mensaje.asStateFlow()

    /** Tareas en curso: el indicador de carga se apaga solo cuando terminan TODAS (antes se apagaba con la primera). */
    private val enCurso = AtomicInteger(0)

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    /** Muestra un texto de strings.xml en el Snackbar. */
    protected fun avisar(@StringRes id: Int, vararg argumentos: Any) {
        _mensaje.value = texto(id, *argumentos)
    }

    /** Ejecuta una tarea en segundo plano mostrando "cargando" y capturando errores. */
    protected fun ejecutar(exito: UiTexto? = null, alTerminar: () -> Unit = {}, tarea: suspend () -> Unit) {
        viewModelScope.launch {
            _cargando.value = enCurso.incrementAndGet() > 0
            try {
                tarea()
                if (exito != null) _mensaje.value = exito
                alTerminar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensaje.value = textoDeError(e)
            } finally {
                _cargando.value = enCurso.decrementAndGet() > 0
            }
        }
    }

    companion object {
        /** Convierte una excepción en un mensaje para el usuario. */
        fun textoDeError(e: Throwable): UiTexto = when (e) {
            is ErrorApi -> UiTexto.Plano(e.message ?: "")
            is SinConexionException -> texto(R.string.error_sin_conexion)
            else -> texto(R.string.error_inesperado)
        }
    }
}
