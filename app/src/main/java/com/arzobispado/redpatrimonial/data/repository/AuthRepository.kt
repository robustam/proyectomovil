package com.arzobispado.redpatrimonial.data.repository

import com.arzobispado.redpatrimonial.data.local.SesionStore
import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.remote.UsuarioApi

/** Repositorio de usuarios: la única puerta de entrada a los datos de ms-usuarios. */
class AuthRepository(private val api: UsuarioApi) {

    /** Inicia sesión y guarda el token en el teléfono. */
    suspend fun login(email: String, clave: String): Usuario {
        val sesion = llamar { api.login(LoginRequest(email.trim(), clave)) }
        SesionStore.guardar(sesion)
        return sesion.usuario
    }

    /** Crea la cuenta y deja la sesión iniciada. */
    suspend fun registrar(req: RegistroRequest): Usuario {
        val sesion = llamar { api.registrar(req) }
        SesionStore.guardar(sesion)
        return sesion.usuario
    }

    /** Usuario de la sesión guardada (sin llamar al servidor). */
    fun sesionGuardada(): Usuario? = SesionStore.sesion()?.usuario

    /** Refresca la sesión con el servidor: rol o templo asignado pueden haber cambiado, y el token se renueva. */
    suspend fun refrescar(): Usuario {
        val sesion = llamar { api.yo() }
        SesionStore.guardar(sesion)
        return sesion.usuario
    }

    fun cerrarSesion() = SesionStore.cerrar()

    suspend fun listarUsuarios(): List<Usuario> = llamar { api.listar() }

    suspend fun cambiarEstado(id: Long, estado: String): Usuario = llamar { api.cambiarEstado(id, estado) }

    suspend fun asignarNodo(idUsuario: Long, idNodo: Long) = llamar { api.asignarPermiso(PermisoRequest(idUsuario, idNodo)) }
}
