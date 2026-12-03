package cl.arzobispado.redpatrimonial.rutas.service

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.NoEncontradoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.comun.seguridad.Acceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import cl.arzobispado.redpatrimonial.comun.seguridad.UsuarioToken
import cl.arzobispado.redpatrimonial.rutas.dto.*
import cl.arzobispado.redpatrimonial.rutas.model.AsignacionGuia
import cl.arzobispado.redpatrimonial.rutas.model.EvaluacionSalida
import cl.arzobispado.redpatrimonial.rutas.model.GuiaVoluntario
import cl.arzobispado.redpatrimonial.rutas.model.SalidaPedagogica
import cl.arzobispado.redpatrimonial.rutas.repository.*
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
class SalidaService(
    private val salidaRepository: SalidaRepository,
    private val rutaRepository: RutaRepository,
    private val objetivoRepository: ObjetivoRepository,
    private val asignacionRepository: AsignacionRepository,
    private val evaluacionRepository: EvaluacionRepository,
    private val guiaService: GuiaService,
    private val guiaRepository: GuiaRepository
) {
    companion object {
        const val PENDIENTE = "PENDIENTE"
        const val CONFIRMADA = "CONFIRMADA"
        const val RECHAZADA = "RECHAZADA"
        const val FINALIZADA = "FINALIZADA"
        const val ACEPTADA = "ACEPTADA"
        const val REAGENDAR = "REAGENDAR"
    }

    @Transactional(readOnly = true)
    fun objetivos(): List<ObjetivoDto> =
        objetivoRepository.findAll().map { ObjetivoDto(it.idObjetivo!!, it.codigoCurricular, it.descripcion, it.asignatura) }

    /** CU07 + CU08 - El profesor planifica la salida y (opcionalmente) solicita un guía. */
    @Transactional
    fun crear(req: SalidaRequest): SalidaResponse {
        val profesor = Acceso.exigirRol(Roles.PROFESOR)
        val ruta = rutaRepository.findById(req.idRuta).orElseThrow { NoEncontradoException("ruta.no.existe", req.idRuta) }
        // Una ruta personalizada de OTRO usuario no se puede usar
        if (ruta.personalizada && ruta.idCreador != profesor.id) throw AccesoDenegadoException("ruta.ajena")
        val fecha = GuiaService.parseFecha(req.fechaProgramada)
        val hora = GuiaService.parseHora(req.horaInicio)
        if (fecha.isBefore(LocalDate.now())) throw ReglaNegocioException("salida.fecha.pasada")
        val guia = req.idGuia?.let { guiaActivo(it) }

        val salida = salidaRepository.save(
            SalidaPedagogica(
                idProfesor = profesor.id,
                nombreProfesor = profesor.nombre.ifBlank { req.nombreProfesor },
                colegio = req.colegio.trim(),
                curso = req.curso.trim(), cantidadAlumnos = req.cantidadAlumnos, ruta = ruta,
                fechaProgramada = fecha, horaInicio = hora, notasGuia = req.notasGuia.trim(),
                objetivos = objetivoRepository.findAllById(req.idObjetivos).toMutableSet()
            )
        )
        guia?.let { asignacionRepository.save(AsignacionGuia(guia = it, salida = salida)) }
        return aRespuesta(salida)
    }

    /**
     * Cada rol solo ve sus salidas: el profesor las suyas, el guía las asignadas a él,
     * el encargado las que pasan por su templo y el ADMIN todas (antes cualquiera veía todas).
     */
    @Transactional(readOnly = true)
    fun listar(idProfesor: Long?, idGuia: Long?, idNodo: Long?, estado: String?): List<SalidaResponse> {
        val u = Acceso.actual()
        var filtroProfesor = idProfesor
        var filtroGuia = idGuia
        var filtroNodo = idNodo
        when (u.rol) {
            Roles.ADMIN -> Unit
            Roles.PROFESOR -> filtroProfesor = u.id
            Roles.GUIA -> filtroGuia = guiaRepository.findByIdUsuario(u.id)?.idGuia ?: return emptyList()
            Roles.ENCARGADO -> filtroNodo = u.idNodo ?: return emptyList()
            else -> throw AccesoDenegadoException()
        }
        val salidas = if (filtroGuia != null) {
            asignacionRepository.findByGuiaIdGuia(filtroGuia).mapNotNull { it.salida }
        } else {
            salidaRepository.findAll()
        }
        return salidas
            .filter { filtroProfesor == null || it.idProfesor == filtroProfesor }
            .filter { filtroNodo == null || (it.ruta?.paradas?.any { p -> p.idNodo == filtroNodo } ?: false) }
            .filter { estado.isNullOrBlank() || it.estadoSalida.equals(estado, true) }
            .sortedWith(compareBy<SalidaPedagogica> { it.fechaProgramada }.thenBy { it.horaInicio })
            .map { aRespuesta(it) }
    }

    @Transactional(readOnly = true)
    fun buscar(id: Long): SalidaResponse {
        val salida = obtener(id)
        exigirParticipante(salida, Acceso.actual())
        return aRespuesta(salida)
    }

    /** CU10 / CU15 - El encargado del templo (por el que pasa la ruta) confirma o rechaza la visita grupal. */
    @Transactional
    fun cambiarEstado(id: Long, req: CambioEstadoRequest): SalidaResponse {
        val salida = obtener(id)
        val u = Acceso.actual()
        if (!u.esAdmin && !(u.rol == Roles.ENCARGADO && pasaPorNodo(salida, u.idNodo))) throw AccesoDenegadoException()
        val nuevo = req.estado.trim().uppercase()
        if (nuevo !in setOf(CONFIRMADA, RECHAZADA)) throw ReglaNegocioException("salida.estado.invalido", nuevo)
        if (salida.estadoSalida == FINALIZADA) throw ReglaNegocioException("salida.ya.finalizada")
        salida.estadoSalida = nuevo
        return aRespuesta(salidaRepository.save(salida))
    }

    /** CU17 - El guía ASIGNADO acepta la asignación o pide reagendar. */
    @Transactional
    fun responderGuia(id: Long, req: CambioEstadoRequest): SalidaResponse {
        val salida = obtener(id)
        val asignacion = asignacionRepository.findBySalidaIdSalida(id)
            ?: throw ReglaNegocioException("salida.sin.guia")
        exigirGuiaAsignadoOAdmin(asignacion)
        val nuevo = req.estado.trim().uppercase()
        if (nuevo !in setOf(ACEPTADA, REAGENDAR)) throw ReglaNegocioException("salida.respuesta.invalida", nuevo)
        if (asignacion.estadoConfirmacion == FINALIZADA) throw ReglaNegocioException("salida.recorrido.finalizado")
        if (salida.estadoSalida == RECHAZADA) throw ReglaNegocioException("salida.rechazada")
        asignacion.estadoConfirmacion = nuevo
        asignacion.comentarioGuia = req.comentario.trim()
        asignacionRepository.save(asignacion)
        // Al aceptar, el bloque de disponibilidad de ese día y hora queda OCUPADO (y se libera si pide reagendar)
        asignacion.guia?.let { guiaService.marcarBloque(it, salida.fechaProgramada, salida.horaInicio, nuevo == ACEPTADA) }
        return aRespuesta(salida)
    }

    /** Reasignar guía (por ejemplo después de un "reagendar"): el profesor dueño o un ADMIN. */
    @Transactional
    fun asignarGuia(id: Long, idGuia: Long): SalidaResponse {
        val salida = obtener(id)
        val u = Acceso.actual()
        if (!u.esAdmin && !(u.rol == Roles.PROFESOR && salida.idProfesor == u.id)) throw AccesoDenegadoException()
        if (salida.estadoSalida == FINALIZADA) throw ReglaNegocioException("salida.ya.finalizada")
        val guia = guiaActivo(idGuia)
        val asignacion = asignacionRepository.findBySalidaIdSalida(id) ?: AsignacionGuia(salida = salida)
        // Libera el bloque del guía anterior si lo había aceptado
        asignacion.guia?.let { anterior ->
            if (asignacion.estadoConfirmacion == ACEPTADA) {
                guiaService.marcarBloque(anterior, salida.fechaProgramada, salida.horaInicio, false)
            }
        }
        asignacion.guia = guia
        asignacion.estadoConfirmacion = PENDIENTE
        asignacion.comentarioGuia = ""
        asignacionRepository.save(asignacion)
        return aRespuesta(salida)
    }

    /** CU18 - El guía asignado registra la finalización del recorrido. */
    @Transactional
    fun finalizar(id: Long, req: CambioEstadoRequest): SalidaResponse {
        val salida = obtener(id)
        val asignacion = asignacionRepository.findBySalidaIdSalida(id)
            ?: throw ReglaNegocioException("salida.sin.guia")
        exigirGuiaAsignadoOAdmin(asignacion)
        if (asignacion.estadoConfirmacion != ACEPTADA) throw ReglaNegocioException("salida.finalizar.no.aceptada")
        if (salida.estadoSalida == RECHAZADA) throw ReglaNegocioException("salida.rechazada")
        asignacion.estadoConfirmacion = FINALIZADA
        asignacionRepository.save(asignacion)
        asignacion.guia?.let {
            it.guiadosRealizados += 1
            guiaRepository.save(it)
        }
        salida.estadoSalida = FINALIZADA
        salida.comentarioFinal = req.comentario.trim()
        return aRespuesta(salidaRepository.save(salida))
    }

    /** El docente dueño evalúa la salida; se actualiza el promedio del guía. */
    @Transactional
    fun evaluar(id: Long, req: EvaluacionRequest): SalidaResponse {
        val salida = obtener(id)
        val u = Acceso.exigirRol(Roles.PROFESOR)
        if (salida.idProfesor != u.id) throw AccesoDenegadoException()
        if (salida.estadoSalida != FINALIZADA) throw ReglaNegocioException("salida.evaluar.no.finalizada")
        if (evaluacionRepository.findBySalidaIdSalida(id) != null) throw ReglaNegocioException("salida.ya.evaluada")
        evaluacionRepository.save(EvaluacionSalida(salida = salida, calificacionDocente = req.calificacion, comentarios = req.comentario.trim()))
        asignacionRepository.findBySalidaIdSalida(id)?.guia?.let { g ->
            g.calificacion = nuevoPromedio(g.calificacion, g.cantidadEvaluaciones, req.calificacion)
            g.cantidadEvaluaciones += 1
            guiaRepository.save(g)
        }
        return aRespuesta(salida)
    }

    fun nuevoPromedio(promedioActual: Double, cantidad: Int, nuevaNota: Int): Double {
        val total = promedioActual * cantidad + nuevaNota
        return Math.round(total / (cantidad + 1) * 10) / 10.0
    }

    // ---------- permisos ----------

    private fun guiaActivo(idGuia: Long): GuiaVoluntario {
        val guia = guiaService.obtener(idGuia)
        if (!guia.estadoActivo) throw ReglaNegocioException("guia.inactivo")
        return guia
    }

    private fun pasaPorNodo(s: SalidaPedagogica, idNodo: Long?): Boolean =
        idNodo != null && (s.ruta?.paradas?.any { it.idNodo == idNodo } ?: false)

    private fun exigirGuiaAsignadoOAdmin(a: AsignacionGuia) {
        val u = Acceso.actual()
        if (!u.esAdmin && a.guia?.idUsuario != u.id) throw AccesoDenegadoException()
    }

    private fun exigirParticipante(s: SalidaPedagogica, u: UsuarioToken) {
        val permitido = when (u.rol) {
            Roles.ADMIN -> true
            Roles.PROFESOR -> s.idProfesor == u.id
            Roles.GUIA -> asignacionRepository.findBySalidaIdSalida(s.idSalida!!)?.guia?.idUsuario == u.id
            Roles.ENCARGADO -> pasaPorNodo(s, u.idNodo)
            else -> false
        }
        if (!permitido) throw AccesoDenegadoException()
    }

    private fun obtener(id: Long) = salidaRepository.findById(id).orElseThrow { NoEncontradoException("salida.no.existe", id) }

    private fun aRespuesta(s: SalidaPedagogica): SalidaResponse {
        val asignacion = asignacionRepository.findBySalidaIdSalida(s.idSalida!!)
        val evaluacion = evaluacionRepository.findBySalidaIdSalida(s.idSalida!!)
        val paradas = s.ruta?.paradas ?: emptyList()
        return SalidaResponse(
            idSalida = s.idSalida!!,
            idProfesor = s.idProfesor,
            nombreProfesor = s.nombreProfesor,
            colegio = s.colegio,
            curso = s.curso,
            cantidadAlumnos = s.cantidadAlumnos,
            idRuta = s.ruta?.idRuta ?: 0,
            nombreRuta = s.ruta?.nombreRuta ?: "",
            tiempoRutaMin = s.ruta?.tiempoEstimadoMin ?: 0,
            idNodosRuta = paradas.map { it.idNodo },
            nodosRuta = paradas.map { it.nombreNodo },
            fechaProgramada = s.fechaProgramada.toString(),
            horaInicio = s.horaInicio.toString(),
            objetivos = s.objetivos.map { "${it.codigoCurricular} - ${it.descripcion}" }.sorted(),
            notasGuia = s.notasGuia,
            estadoSalida = s.estadoSalida,
            idGuia = asignacion?.guia?.idGuia,
            nombreGuia = asignacion?.guia?.nombre,
            estadoAsignacion = asignacion?.estadoConfirmacion ?: "SIN_GUIA",
            comentarioGuia = asignacion?.comentarioGuia ?: "",
            comentarioFinal = s.comentarioFinal,
            calificacion = evaluacion?.calificacionDocente
        )
    }
}
