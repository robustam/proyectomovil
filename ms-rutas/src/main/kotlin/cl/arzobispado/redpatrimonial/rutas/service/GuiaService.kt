package cl.arzobispado.redpatrimonial.rutas.service

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.NoEncontradoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.comun.seguridad.Acceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import cl.arzobispado.redpatrimonial.rutas.dto.*
import cl.arzobispado.redpatrimonial.rutas.model.DisponibilidadGuia
import cl.arzobispado.redpatrimonial.rutas.model.GuiaVoluntario
import cl.arzobispado.redpatrimonial.rutas.repository.DisponibilidadRepository
import cl.arzobispado.redpatrimonial.rutas.repository.GuiaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

@Service
class GuiaService(
    private val guiaRepository: GuiaRepository,
    private val disponibilidadRepository: DisponibilidadRepository
) {
    companion object {
        const val DISPONIBLE = "DISPONIBLE"
        const val OCUPADO = "OCUPADO"

        fun parseFecha(valor: String): LocalDate =
            try { LocalDate.parse(valor.trim()) } catch (e: DateTimeParseException) { throw ReglaNegocioException("error.fecha.invalida", valor) }

        fun parseHora(valor: String): LocalTime =
            try { LocalTime.parse(valor.trim()) } catch (e: DateTimeParseException) { throw ReglaNegocioException("error.hora.invalida", valor) }
    }

    /** Lo llama ms-usuarios (rol SERVICIO) cuando alguien se registra como guía. */
    @Transactional
    fun crear(req: GuiaRequest): GuiaResponse {
        val u = Acceso.actual()
        if (!u.esAdmin && !u.esServicio) throw AccesoDenegadoException()
        guiaRepository.findByIdUsuario(req.idUsuario)?.let { return aRespuesta(it) }
        val guia = GuiaVoluntario(idUsuario = req.idUsuario, nombre = req.nombre.trim())
        req.especialidad?.let { guia.especialidad = it }
        req.idiomas?.let { guia.idiomas = it }
        return aRespuesta(guiaRepository.save(guia))
    }

    @Transactional(readOnly = true)
    fun listar(soloActivos: Boolean): List<GuiaResponse> =
        guiaRepository.findAll().filter { !soloActivos || it.estadoActivo }
            .sortedByDescending { it.calificacion }.map { aRespuesta(it) }

    /**
     * Perfil del guía según su usuario. Si el propio guía entra por primera vez y aún no existe, se crea
     * (con el nombre del token, no el que envía el cliente).
     */
    @Transactional
    fun porUsuario(idUsuario: Long, nombre: String?): GuiaResponse {
        val u = Acceso.exigirMismoUsuarioOAdmin(idUsuario)
        val existente = guiaRepository.findByIdUsuario(idUsuario)
        if (existente != null) return aRespuesta(existente)
        if (u.rol != Roles.GUIA || u.id != idUsuario) throw NoEncontradoException("guia.no.existe.usuario", idUsuario)
        val nuevo = GuiaVoluntario(idUsuario = idUsuario, nombre = u.nombre.ifBlank { nombre ?: "Guía $idUsuario" })
        return aRespuesta(guiaRepository.save(nuevo))
    }

    @Transactional
    fun cambiarActivo(idGuia: Long, activo: Boolean): GuiaResponse {
        val guia = obtener(idGuia)
        exigirGuiaPropioOAdmin(guia)
        guia.estadoActivo = activo
        return aRespuesta(guiaRepository.save(guia))
    }

    @Transactional(readOnly = true)
    fun disponibilidad(idGuia: Long): List<DisponibilidadResponse> =
        disponibilidadRepository.findByGuiaIdGuiaOrderByFechaAscHoraInicioAsc(idGuia)
            .filter { !it.fecha.isBefore(LocalDate.now()) }
            .map { aDto(it) }

    /** CU16 - Registrar disponibilidad horaria del guía (solo el propio guía). */
    @Transactional
    fun agregarDisponibilidad(idGuia: Long, req: DisponibilidadRequest): DisponibilidadResponse {
        val guia = obtener(idGuia)
        exigirGuiaPropioOAdmin(guia)
        val dia = parseFecha(req.fecha)
        val inicio = parseHora(req.horaInicio)
        val fin = parseHora(req.horaFin)
        if (dia.isBefore(LocalDate.now())) throw ReglaNegocioException("error.fecha.pasada")
        if (!fin.isAfter(inicio)) throw ReglaNegocioException("horario.fin.antes.inicio")
        val choca = disponibilidadRepository.findByGuiaIdGuiaOrderByFechaAscHoraInicioAsc(idGuia)
            .any { it.fecha == dia && inicio.isBefore(it.horaFin) && it.horaInicio.isBefore(fin) }
        if (choca) throw ReglaNegocioException("horario.cruce")
        return aDto(disponibilidadRepository.save(DisponibilidadGuia(guia = guia, fecha = dia, horaInicio = inicio, horaFin = fin)))
    }

    @Transactional
    fun eliminarDisponibilidad(id: Long) {
        val bloque = disponibilidadRepository.findById(id).orElseThrow { NoEncontradoException("disponibilidad.no.existe", id) }
        bloque.guia?.let { exigirGuiaPropioOAdmin(it) } ?: Acceso.exigirRol(Roles.ADMIN)
        if (bloque.estadoBloque == OCUPADO) throw ReglaNegocioException("disponibilidad.ocupada")
        disponibilidadRepository.delete(bloque)
    }

    /** Guías activos marcando cuáles tienen un bloque libre en la fecha y hora pedidas. */
    @Transactional(readOnly = true)
    fun disponiblesPara(fecha: String, hora: String): List<GuiaResponse> {
        val dia = parseFecha(fecha)
        val h = parseHora(hora)
        val libres = disponibilidadRepository.findByFecha(dia)
            .filter { it.estadoBloque == DISPONIBLE && !h.isBefore(it.horaInicio) && h.isBefore(it.horaFin) }
            .mapNotNull { it.guia?.idGuia }.toSet()
        return guiaRepository.findAll().filter { it.estadoActivo }
            .map { aRespuesta(it, it.idGuia in libres) }
            .sortedWith(compareByDescending<GuiaResponse> { it.disponibleEnFecha }.thenByDescending { it.calificacion })
    }

    /** Marca como OCUPADO (o libera) el bloque de disponibilidad que cubre esa fecha y hora. */
    @Transactional
    fun marcarBloque(guia: GuiaVoluntario, dia: LocalDate, h: LocalTime, ocupado: Boolean) {
        disponibilidadRepository.findByGuiaIdGuiaOrderByFechaAscHoraInicioAsc(guia.idGuia!!)
            .firstOrNull { it.fecha == dia && !h.isBefore(it.horaInicio) && h.isBefore(it.horaFin) }
            ?.let {
                it.estadoBloque = if (ocupado) OCUPADO else DISPONIBLE
                disponibilidadRepository.save(it)
            }
    }

    /** Solo el guía dueño del perfil (o un ADMIN) puede modificarlo. */
    fun exigirGuiaPropioOAdmin(guia: GuiaVoluntario) {
        val u = Acceso.actual()
        if (!u.esAdmin && guia.idUsuario != u.id) throw AccesoDenegadoException()
    }

    fun obtener(idGuia: Long): GuiaVoluntario =
        guiaRepository.findById(idGuia).orElseThrow { NoEncontradoException("guia.no.existe", idGuia) }

    fun aRespuesta(g: GuiaVoluntario, disponible: Boolean = false) = GuiaResponse(
        idGuia = g.idGuia!!, idUsuario = g.idUsuario, nombre = g.nombre, especialidad = g.especialidad,
        idiomas = g.idiomas, certificacion = g.certificacion, estadoActivo = g.estadoActivo,
        calificacion = g.calificacion, guiadosRealizados = g.guiadosRealizados, disponibleEnFecha = disponible
    )

    private fun aDto(d: DisponibilidadGuia) = DisponibilidadResponse(
        idDisponibilidad = d.idDisponibilidad!!, idGuia = d.guia?.idGuia ?: 0, fecha = d.fecha.toString(),
        horaInicio = d.horaInicio.toString(), horaFin = d.horaFin.toString(), estadoBloque = d.estadoBloque
    )
}
