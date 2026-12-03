package cl.arzobispado.redpatrimonial.eventos.repository

import cl.arzobispado.redpatrimonial.eventos.model.CategoriaEvento
import cl.arzobispado.redpatrimonial.eventos.model.EventoCultural
import cl.arzobispado.redpatrimonial.eventos.model.InscripcionEvento
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CategoriaEventoRepository : JpaRepository<CategoriaEvento, Long> {
    fun findByNombreCategoriaIgnoreCase(nombre: String): CategoriaEvento?
}

interface EventoRepository : JpaRepository<EventoCultural, Long> {
    fun findAllByOrderByFechaInicioAsc(): List<EventoCultural>

    /**
     * Bloquea la fila del evento mientras se reserva un cupo (SELECT ... FOR UPDATE).
     * Evita la sobreventa cuando dos personas reservan los últimos cupos al mismo tiempo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EventoCultural e where e.idEvento = :id")
    fun bloquear(@Param("id") id: Long): EventoCultural?
}

interface InscripcionRepository : JpaRepository<InscripcionEvento, Long> {
    fun findByIdUsuarioOrderByFechaInscripcionDesc(idUsuario: Long): List<InscripcionEvento>
    fun findByCodigoQr(codigoQr: String): InscripcionEvento?
    fun existsByCodigoQr(codigoQr: String): Boolean
    fun findByEventoIdEventoAndIdUsuarioAndEstadoAsistencia(idEvento: Long, idUsuario: Long, estado: String): List<InscripcionEvento>

    @Query("select coalesce(sum(i.cantidadPersonas), 0) from InscripcionEvento i where i.evento.idEvento = :idEvento and i.estadoAsistencia <> 'CANCELADA'")
    fun personasInscritas(@Param("idEvento") idEvento: Long): Long
}
