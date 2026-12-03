package cl.arzobispado.redpatrimonial.eventos

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.eventos.dto.InscripcionRequest
import cl.arzobispado.redpatrimonial.eventos.model.EventoCultural
import cl.arzobispado.redpatrimonial.eventos.model.InscripcionEvento
import cl.arzobispado.redpatrimonial.eventos.repository.CategoriaEventoRepository
import cl.arzobispado.redpatrimonial.eventos.repository.EventoRepository
import cl.arzobispado.redpatrimonial.eventos.repository.InscripcionRepository
import cl.arzobispado.redpatrimonial.eventos.service.EventoService
import cl.arzobispado.redpatrimonial.eventos.service.NodosClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.LocalDateTime

/** Pruebas de las reglas de inscripción y del control de entrada con QR. */
class EventoServiceTest {

    private val eventoRepo = mock(EventoRepository::class.java)
    private val inscripcionRepo = mock(InscripcionRepository::class.java)
    private val service = EventoService(eventoRepo, mock(CategoriaEventoRepository::class.java), inscripcionRepo, mock(NodosClient::class.java))

    private fun evento(cupo: Int, estado: String = "PROGRAMADO", idNodo: Long = 1) = EventoCultural(
        idEvento = 1, idNodo = idNodo, titulo = "Concierto", cupoMaximo = cupo, estado = estado,
        fechaInicio = LocalDateTime.now().plusDays(1), fechaFin = LocalDateTime.now().plusDays(1).plusHours(2)
    )

    @AfterEach
    fun limpiar() = SesionPrueba.limpiar()

    @Test
    fun `no permite inscribirse si no quedan cupos`() {
        SesionPrueba.como(1, "TURISTA")
        `when`(eventoRepo.bloquear(1L)).thenReturn(evento(cupo = 10))
        `when`(inscripcionRepo.personasInscritas(1L)).thenReturn(9L)
        assertThrows<ReglaNegocioException> { service.inscribir(1, InscripcionRequest(cantidadPersonas = 2)) }
    }

    @Test
    fun `no permite inscribirse en eventos cancelados`() {
        SesionPrueba.como(1, "TURISTA")
        `when`(eventoRepo.bloquear(1L)).thenReturn(evento(cupo = 10, estado = "CANCELADO"))
        assertThrows<ReglaNegocioException> { service.inscribir(1, InscripcionRequest(cantidadPersonas = 1)) }
    }

    @Test
    fun `un codigo QR ya usado no permite entrar dos veces`() {
        SesionPrueba.como(3, "GUIA")
        val usada = InscripcionEvento(idInscripcion = 7, evento = evento(cupo = 10), idUsuario = 1, estadoAsistencia = "ASISTIO", codigoQr = "PAS-2026-ABCDEFGH")
        `when`(inscripcionRepo.findByCodigoQr("PAS-2026-ABCDEFGH")).thenReturn(usada)
        assertThrows<ReglaNegocioException> { service.validarCodigo("PAS-2026-ABCDEFGH") }
    }

    @Test
    fun `un encargado no valida entradas de otro templo`() {
        SesionPrueba.como(4, "ENCARGADO", idNodo = 2)
        val inscripcion = InscripcionEvento(idInscripcion = 7, evento = evento(cupo = 10, idNodo = 1), idUsuario = 1, codigoQr = "PAS-2026-ABCDEFGH")
        `when`(inscripcionRepo.findByCodigoQr("PAS-2026-ABCDEFGH")).thenReturn(inscripcion)
        assertThrows<AccesoDenegadoException> { service.validarCodigo("PAS-2026-ABCDEFGH") }
    }

    @Test
    fun `el codigo QR tiene el formato esperado`() {
        val codigo = service.generarCodigo()
        assertTrue(Regex("PAS-\\d{4}-[A-Z2-9]{8}").matches(codigo), "Código generado: $codigo")
    }
}
