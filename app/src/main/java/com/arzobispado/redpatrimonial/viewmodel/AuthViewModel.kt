package com.arzobispado.redpatrimonial.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.arzobispado.redpatrimonial.R
import com.arzobispado.redpatrimonial.data.local.SesionStore
import com.arzobispado.redpatrimonial.data.model.RegistroRequest
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.data.model.Usuario
import com.arzobispado.redpatrimonial.data.repository.AppContainer
import com.arzobispado.redpatrimonial.data.repository.AuthRepository
import com.arzobispado.redpatrimonial.data.repository.ErrorApi
import kotlinx.coroutines.CancellationException
import com.arzobispado.redpatrimonial.util.texto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Sesión del usuario. Se comparte entre todas las pantallas:
 * usuario == null significa "modo invitado".
 * La sesión (token JWT) queda guardada en el teléfono hasta que vence o se cierra.
 */
class AuthViewModel(
    private val repo: AuthRepository = AppContainer.authRepository
) : BaseViewModel() {

    private val _usuario = MutableStateFlow(repo.sesionGuardada())
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    /** Rol actual (los invitados navegan como turistas). */
    val rolActual: String get() = _usuario.value?.rol ?: Roles.TURISTA
    val esInvitado: Boolean get() = _usuario.value == null

    // ----- Administración (CU20) -----
    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())
    val usuarios: StateFlow<List<Usuario>> = _usuarios.asStateFlow()

    init {
        // 1) Primero se escucha: el servidor rechazó el token (venció o la cuenta fue desactivada) -> modo invitado
        viewModelScope.launch {
            SesionStore.expirada.collect {
                _usuario.value = null
                avisar(R.string.error_sesion_vencida)
            }
        }
        // 2) Si había una sesión guardada, se refrescan los datos (rol o templo asignado pueden haber cambiado)
        if (_usuario.value != null) viewModelScope.launch {
            try {
                _usuario.value = repo.refrescar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ErrorApi) {
                if (e.codigoHttp == 401 || e.codigoHttp == 404) {
                    repo.cerrarSesion()
                    _usuario.value = null
                }
            } catch (e: Exception) {
                // Sin conexión: se mantiene la sesión guardada y la app avisa con el banner
            }
        }
    }

    fun login(correo: String, clave: String, alIngresar: (Usuario) -> Unit) {
        val error = validarLogin(correo, clave)
        if (error != null) {
            avisar(error)
            return
        }
        ejecutar {
            val u = repo.login(correo, clave)
            _usuario.value = u
            alIngresar(u)
        }
    }

    fun registrar(nombre: String, correo: String, clave: String, confirmar: String, rol: String, alRegistrar: (Usuario) -> Unit) {
        val error = validarRegistro(nombre, correo, clave, confirmar)
        if (error != null) {
            avisar(error)
            return
        }
        ejecutar(exito = texto(R.string.msg_cuenta_creada)) {
            val u = repo.registrar(RegistroRequest(nombre.trim(), correo.trim(), clave, rol))
            _usuario.value = u
            alRegistrar(u)
        }
    }

    fun entrarComoInvitado() {
        repo.cerrarSesion()
        _usuario.value = null
    }

    fun logout() {
        repo.cerrarSesion()
        _usuario.value = null
        _usuarios.value = emptyList()
        _mensaje.value = null
    }

    /**
     * Recuperación de contraseña. El backend aún no envía correos (requiere un servidor SMTP),
     * por eso solo se valida el formato y se informa al usuario.
     */
    fun recuperarClave(correo: String, alEnviar: () -> Unit) {
        if (!esCorreoValido(correo)) {
            avisar(R.string.val_correo_valido)
            return
        }
        avisar(R.string.msg_recuperar_simulado)
        alEnviar()
    }

    fun cargarUsuarios() = ejecutar { _usuarios.value = repo.listarUsuarios() }

    fun cambiarEstadoUsuario(u: Usuario) = ejecutar(exito = texto(R.string.msg_estado_actualizado)) {
        repo.cambiarEstado(u.idUsuario, if (u.estado == "ACTIVO") "INACTIVO" else "ACTIVO")
        _usuarios.value = repo.listarUsuarios()
    }

    fun asignarNodo(idUsuario: Long, idNodo: Long) = ejecutar(exito = texto(R.string.msg_templo_asignado)) {
        repo.asignarNodo(idUsuario, idNodo)
        _usuarios.value = repo.listarUsuarios()
    }

    companion object {
        /** Mismo largo mínimo que exige ms-usuarios. */
        const val LARGO_MINIMO_CLAVE = 8

        fun esCorreoValido(correo: String) = Regex("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$").matches(correo.trim())

        @StringRes
        fun validarLogin(correo: String, clave: String): Int? = when {
            correo.isBlank() || clave.isBlank() -> R.string.val_completa_correo_clave
            !esCorreoValido(correo) -> R.string.val_correo_invalido
            else -> null
        }

        @StringRes
        fun validarRegistro(nombre: String, correo: String, clave: String, confirmar: String): Int? = when {
            nombre.trim().length < 3 -> R.string.val_nombre_completo
            !esCorreoValido(correo) -> R.string.val_correo_invalido
            clave.length < LARGO_MINIMO_CLAVE -> R.string.val_clave_largo
            clave != confirmar -> R.string.val_claves_distintas
            else -> null
        }
    }
}
