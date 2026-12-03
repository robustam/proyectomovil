package com.arzobispado.redpatrimonial.data.repository

import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.remote.NodoApi

/** Repositorio de fichas patrimoniales, horarios y galería (ms-nodos). */
class NodoRepository(private val api: NodoApi) {

    suspend fun listar(): List<NodoPatrimonial> = llamar { api.listar() }

    suspend fun buscar(id: Long): NodoPatrimonial = llamar { api.buscar(id) }

    /** CU04/CU11: el encargado cambia el estado de su templo. */
    suspend fun cambiarEstado(id: Long, estado: String): NodoPatrimonial = llamar { api.cambiarEstado(id, EstadoRequest(estado)) }

    /** CU13: modificar ficha. */
    suspend fun actualizar(id: Long, req: NodoRequest): NodoPatrimonial = llamar { api.actualizar(id, req) }

    /** CU11: horario excepcional. */
    suspend fun agregarHorario(idNodo: Long, req: HorarioExcepcionalRequest): HorarioExcepcional =
        llamar { api.agregarHorario(idNodo, req) }

    suspend fun eliminarHorario(idHorario: Long) = llamar { api.eliminarHorario(idHorario) }

    /** CU13: galería multimedia. */
    suspend fun agregarRecurso(idNodo: Long, req: RecursoRequest): RecursoMultimedia = llamar { api.agregarRecurso(idNodo, req) }

    suspend fun eliminarRecurso(idRecurso: Long) = llamar { api.eliminarRecurso(idRecurso) }
}
