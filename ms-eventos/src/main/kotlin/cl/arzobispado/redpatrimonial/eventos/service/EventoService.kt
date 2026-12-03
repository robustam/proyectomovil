package cl.arzobispado.redpatrimonial.eventos.service

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.NoEncontradoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.comun.seguridad.Acceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import cl.arzobispado.redpatrimonial.eventos.dto.*
import cl.arzobispado.redpatrimonial.eventos.model.EventoCultural
import cl.arzobispado.redpatrimonial.eventos.model.InscripcionEvento
import cl.arzobispado.redpatrimonial.eventos.repository.CategoriaEventoRepository
import cl.arzobispado.redpatrimonial.eventos.repository.EventoRepository
import cl.arzobispado.redpatrimonial.eventos.repository.InscripcionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

@Service
class EventoService(
    private val eventoRepository: EventoRepository,
    private val categoriaRepository: CategoriaEventoRepository,
    private val inscripcionRepository: InscripcionRepository,
    private val nodosClient: NodosClient
) {
    companion object {
        const val PROGRAMADO = "PROGRAMADO"
        const val CANCELADO = "CANCELADO"
        const val CONFIRMADA = "CONFIRMADA"
        const val CANCELADA = "CANCELADA"
        const val ASISTIO = "ASISTIO"
        private const val LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }

    /** Generador criptográfico: los códigos QR no se pueden adivinar (antes eran 5 dígitos aleatorios simples). */
    private val aleatorio = SecureRandom()

    /** CU05 - Oferta programática. Por defecto muestra solo eventos desde hoy. */
    @Transactional(readOnly = true)
    fun listar(idNodo: Long?, categoria: String?, incluirPasados: Boolean): List<EventoResponse> {
        val hoy = LocalDate.now().atStartOfDay()
        return eventoRepository.findAllByOrderByFechaInicioAsc()
            .filter { idNodo == null || it.idNodo == idNodo }
            .filter { categoria.isNullOrBlank() || it.categoria?.nombreCategoria.equals(categoria, true) }
            .filter { incluirPasados || !it.fechaFin.isBefore(hoy) }
            .map { aRespuesta(it) }
    }

    @Transactional(readOnly = true)
    fun buscar(id: Long): EventoResponse = aRespuesta(obtener(id))

    /** CU12 - El encargado publica un evento en SU templo. */
    @Transactional
    fun crear(req: EventoRequest): EventoResponse {
        val usuario = Acceso.exigirEncargadoDeNodoOAdmin(req.idNodo)
        val evento = EventoCultural(idPublicador = usuario.id)
        aplicar(evento, req)
        return aRespuesta(eventoRepository.save(evento))
    }

    @Transactional
    fun actualizar(id: Long, req: EventoRequest): EventoResponse {
        val evento = obtener(id)
        Acceso.exigirEncargadoDeNodoOAdmin(evento.idNodo)
        Acceso.exigirEncargadoDeNodoOAdmin(req.idNodo)
        if (evento.estado == CANCELADO) throw ReglaNegocioException("evento.cancelado")
        val inscritos = inscripcionRepository.personasInscritas(id).toInt()
        if (req.cupoMaximo in 1 until inscritos) throw ReglaNegocioException("evento.cupo.menor.inscritos", inscritos)
        aplicar(evento, req)
        return aRespuesta(eventoRepository.save(evento))
    }

    @Transactional
    fun cancelar(id: Long): EventoResponse {
        val evento = obtener(id)
        Acceso.exigirEncargadoDeNodoOAdmin(evento.idNodo)
        evento.estado = CANCELADO
        return aRespuesta(eventoRepository.save(evento))
    }

    @Transactional(readOnly = true)
    fun categorias(): List<CategoriaDto> =
        categoriaRepository.findAll().map { CategoriaDto(it.idCategoriaEv!!, it.nombreCategoria, it.descripcion) }

    /** Reserva de cupo con código QR, siempre a nombre del usuario del token. */
    @Transactional
    fun inscribir(idEvento: Long, req: InscripcionRequest): InscripcionResponse {
        val usuario = Acceso.actual()
        // Bloqueo de la fila: dos reservas simultáneas no pueden superar el cupo
        val evento = eventoRepository.bloquear(idEvento) ?: throw NoEncontradoException("evento.no.existe", idEvento)
        if (evento.estado != PROGRAMADO) throw ReglaNegocioException("evento.no.disponible", evento.estado)
        if (evento.fechaFin.isBefore(LocalDateTime.now())) throw ReglaNegocioException("evento.terminado")
        val activas = inscripcionRepository.findByEventoIdEventoAndIdUsuarioAndEstadoAsistencia(idEvento, usuario.id, CONFIRMADA)
        if (activas.isNotEmpty()) throw ReglaNegocioException("inscripcion.repetida")
        if (evento.cupoMaximo > 0) {
            val disponibles = evento.cupoMaximo - inscripcionRepository.personasInscritas(idEvento).toInt()
            if (req.cantidadPersonas > disponibles) throw ReglaNegocioException("inscripcion.sin.cupos", disponibles.coerceAtLeast(0))
        }
        val inscripcion = InscripcionEvento(
            evento = evento,
            idUsuario = usuario.id,
            cantidadPersonas = req.cantidadPersonas,
            codigoQr = generarCodigo()
        )
        return aTicket(inscripcionRepository.save(inscripcion))
    }

    @Transactional(readOnly = true)
    fun inscripcionesDe(idUsuario: Long): List<InscripcionResponse> {
        Acceso.exigirMismoUsuarioOAdmin(idUsuario)
        return inscripcionRepository.findByIdUsuarioOrderByFechaInscripcionDesc(idUsuario).map { aTicket(it) }
    }

    @Transactional
    fun cancelarInscripcion(id: Long): InscripcionResponse {
        val inscripcion = inscripcionRepository.findById(id)
            .orElseThrow { NoEncontradoException("inscripcion.no.existe", id) }
        Acceso.exigirMismoUsuarioOAdmin(inscripcion.idUsuario)
        if (inscripcion.estadoAsistencia == ASISTIO) throw ReglaNegocioException("inscripcion.ya.asistio")
        inscripcion.estadoAsistencia = CANCELADA
        return aTicket(inscripcionRepository.save(inscripcion))
    }

    /**
     * Validación del QR en la entrada del recinto: marca la asistencia.
     * Corrige: antes un mismo código se podía usar varias veces y cualquier encargado validaba eventos de otros templos.
     */
    @Transactional
    fun validarCodigo(codigo: String): InscripcionResponse {
        val usuario = Acceso.exigirRol(Roles.GUIA, Roles.ENCARGADO, Roles.ADMIN)
        val inscripcion = inscripcionRepository.findByCodigoQr(codigo.trim().uppercase())
            ?: throw NoEncontradoException("inscripcion.codigo.invalido", codigo)
        if (usuario.rol == Roles.ENCARGADO && usuario.idNodo != inscripcion.evento.idNodo) {
            throw AccesoDenegadoException("inscripcion.otro.templo")
        }
        when (inscripcion.estadoAsistencia) {
            CANCELADA -> throw ReglaNegocioException("inscripcion.cancelada")
            ASISTIO -> throw ReglaNegocioException("inscripcion.codigo.usado")
        }
        if (inscripcion.evento.estado == CANCELADO) throw ReglaNegocioException("evento.cancelado")
        inscripcion.estadoAsistencia = ASISTIO
        return aTicket(inscripcionRepository.save(inscripcion))
    }

    /** Código único tipo PAS-2026-7KQ9XM2A (8 caracteres aleatorios seguros). */
    fun generarCodigo(): String {
        var codigo: String
        do {
            val sufijo = (1..8).map { LETRAS[aleatorio.nextInt(LETRAS.length)] }.joinToString("")
            codigo = "PAS-${LocalDate.now().year}-$sufijo"
        } while (inscripcionRepository.existsByCodigoQr(codigo))
        return codigo
    }

    private fun obtener(id: Long) =
        eventoRepository.findById(id).orElseThrow { NoEncontradoException("evento.no.existe", id) }

    private fun aplicar(evento: EventoCultural, req: EventoRequest) {
        val inicio = parseFechaHora(req.fechaInicio)
        val fin = parseFechaHora(req.fechaFin)
        if (!fin.isAfter(inicio)) throw ReglaNegocioException("evento.fin.antes.inicio")
        val categoria = categoriaRepository.findByNombreCategoriaIgnoreCase(req.categoria.trim())
            ?: throw ReglaNegocioException("evento.categoria.no.existe", req.categoria)

        // El nombre y la ubicación se toman de ms-nodos (fuente oficial); los del cliente solo si ms-nodos no responde
        val nodo = nodosClient.buscar(req.idNodo)

        evento.idNodo = req.idNodo
        evento.nombreNodo = nodo?.nombreOficial?.takeIf { it.isNotBlank() } ?: req.nombreNodo.ifBlank { "Nodo ${req.idNodo}" }
        evento.latitud = nodo?.latitud ?: req.latitud
        evento.longitud = nodo?.longitud ?: req.longitud
        evento.categoria = categoria
        evento.titulo = req.titulo.trim()
        evento.descripcion = req.descripcion.trim()
        evento.fechaInicio = inicio
        evento.fechaFin = fin
        evento.cupoMaximo = req.cupoMaximo
        evento.requiereInscripcion = req.requiereInscripcion
    }

    private fun parseFechaHora(valor: String): LocalDateTime =
        try { LocalDateTime.parse(valor.trim()) }
        catch (e: DateTimeParseException) { throw ReglaNegocioException("evento.fecha.invalida", valor) }

    private fun aRespuesta(e: EventoCultural): EventoResponse {
        val inscritos = if (e.cupoMaximo > 0) inscripcionRepository.personasInscritas(e.idEvento!!).toInt() else 0
        return EventoResponse(
            idEvento = e.idEvento!!,
            idNodo = e.idNodo,
            nombreNodo = e.nombreNodo,
            latitud = e.latitud,
            longitud = e.longitud,
            categoria = e.categoria?.nombreCategoria ?: "",
            titulo = e.titulo,
            descripcion = e.descripcion,
            fechaInicio = e.fechaInicio.toString(),
            fechaFin = e.fechaFin.toString(),
            cupoMaximo = e.cupoMaximo,
            cuposDisponibles = if (e.cupoMaximo > 0) (e.cupoMaximo - inscritos).coerceAtLeast(0) else 0,
            requiereInscripcion = e.requiereInscripcion,
            estado = e.estado
        )
    }

    private fun aTicket(i: InscripcionEvento) = InscripcionResponse(
        idInscripcion = i.idInscripcion!!,
        idEvento = i.evento.idEvento!!,
        idUsuario = i.idUsuario,
        tituloEvento = i.evento.titulo,
        nombreNodo = i.evento.nombreNodo,
        fechaEvento = i.evento.fechaInicio.toString(),
        cantidadPersonas = i.cantidadPersonas,
        fechaInscripcion = i.fechaInscripcion.toString(),
        estadoAsistencia = i.estadoAsistencia,
        codigoQr = i.codigoQr
    )
}
