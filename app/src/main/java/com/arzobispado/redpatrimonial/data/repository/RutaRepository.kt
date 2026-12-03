package com.arzobispado.redpatrimonial.data.repository

import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.remote.RutaApi

/** Repositorio de rutas, guías y salidas pedagógicas (ms-rutas). */
class RutaRepository(private val api: RutaApi) {

    // ---------------- Rutas ----------------

    suspend fun rutas(idCreador: Long?): List<Ruta> = llamar { api.rutas(idCreador) }

    suspend fun ruta(id: Long): Ruta = llamar { api.ruta(id) }

    /** CU06/CU09: crear ruta personalizada (la distancia y el tiempo los calcula el servidor). */
    suspend fun crearRuta(req: RutaRequest): Ruta = llamar { api.crearRuta(req) }

    suspend fun eliminarRuta(id: Long) = llamar { api.eliminarRuta(id) }

    // ---------------- Guías ----------------

    suspend fun guiaPorUsuario(usuario: Usuario): Guia = llamar { api.guiaPorUsuario(usuario.idUsuario, usuario.nombreCompleto) }

    suspend fun guiasDisponibles(fecha: String, hora: String): List<Guia> = llamar { api.guiasDisponibles(fecha, hora) }

    suspend fun cambiarActivo(idGuia: Long, activo: Boolean): Guia = llamar { api.cambiarActivo(idGuia, activo) }

    suspend fun disponibilidad(idGuia: Long): List<Disponibilidad> = llamar { api.disponibilidad(idGuia) }

    /** CU16: registrar disponibilidad horaria. */
    suspend fun agregarDisponibilidad(idGuia: Long, req: DisponibilidadRequest): Disponibilidad =
        llamar { api.agregarDisponibilidad(idGuia, req) }

    suspend fun eliminarDisponibilidad(id: Long) = llamar { api.eliminarDisponibilidad(id) }

    // ---------------- Salidas pedagógicas ----------------

    suspend fun objetivos(): List<ObjetivoPedagogico> = llamar { api.objetivos() }

    /** El backend filtra según el rol del token (profesor, guía, encargado o admin). */
    suspend fun salidas(idProfesor: Long? = null, idGuia: Long? = null, idNodo: Long? = null): List<SalidaPedagogica> =
        llamar { api.salidas(idProfesor, idGuia, idNodo) }

    /** CU07 + CU08: planificar salida y solicitar guía. */
    suspend fun crearSalida(req: SalidaRequest): SalidaPedagogica = llamar { api.crearSalida(req) }

    /** CU10/CU15: el encargado confirma o rechaza la visita grupal. */
    suspend fun cambiarEstadoSalida(id: Long, estado: String): SalidaPedagogica =
        llamar { api.cambiarEstadoSalida(id, CambioEstadoRequest(estado)) }

    /** CU17: el guía acepta o pide reagendar. */
    suspend fun responderGuia(id: Long, estado: String, comentario: String): SalidaPedagogica =
        llamar { api.responderGuia(id, CambioEstadoRequest(estado, comentario)) }

    /** CU18: registrar finalización del recorrido. */
    suspend fun finalizar(id: Long, comentario: String): SalidaPedagogica =
        llamar { api.finalizar(id, CambioEstadoRequest(EstadosSalida.FINALIZADA, comentario)) }

    suspend fun evaluar(id: Long, nota: Int, comentario: String): SalidaPedagogica =
        llamar { api.evaluar(id, EvaluacionRequest(nota, comentario)) }
}
