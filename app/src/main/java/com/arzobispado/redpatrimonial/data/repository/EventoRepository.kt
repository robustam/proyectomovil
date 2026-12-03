package com.arzobispado.redpatrimonial.data.repository

import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.remote.EventoApi

/** Repositorio de oferta cultural e inscripciones (ms-eventos). */
class EventoRepository(private val api: EventoApi) {

    suspend fun listar(idNodo: Long? = null): List<Evento> = llamar { api.listar(idNodo) }

    suspend fun categorias(): List<CategoriaEvento> = llamar { api.categorias() }

    /** CU12: publicar evento. */
    suspend fun crear(req: EventoRequest): Evento = llamar { api.crear(req) }

    suspend fun cancelar(idEvento: Long): Evento = llamar { api.cancelar(idEvento) }

    /** Control de entrada: el backend valida el código y marca la asistencia. */
    suspend fun validarEntrada(codigo: String): Inscripcion = llamar { api.validarCodigo(codigo.trim()) }

    /** Reserva de cupo con QR (el backend toma el usuario desde el token). */
    suspend fun inscribir(evento: Evento, idUsuario: Long, cantidad: Int): Inscripcion =
        llamar { api.inscribir(evento.idEvento, InscripcionRequest(idUsuario, cantidad)) }

    suspend fun inscripciones(idUsuario: Long): List<Inscripcion> = llamar { api.inscripciones(idUsuario) }

    suspend fun cancelarInscripcion(id: Long): Inscripcion = llamar { api.cancelarInscripcion(id) }
}
