package cl.arzobispado.redpatrimonial.avisos

import cl.arzobispado.redpatrimonial.avisos.dto.AvisoRequest
import cl.arzobispado.redpatrimonial.avisos.dto.ReporteRequest
import cl.arzobispado.redpatrimonial.avisos.model.AvisoComunitario
import cl.arzobispado.redpatrimonial.avisos.repository.AvisoRepository
import cl.arzobispado.redpatrimonial.avisos.repository.CategoriaAvisoRepository
import cl.arzobispado.redpatrimonial.avisos.repository.ReporteAvisoRepository
import cl.arzobispado.redpatrimonial.avisos.service.AvisoService
import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.LocalDateTime
import java.util.Optional

/** Pruebas de vigencia, publicación y reportes de avisos. */
class AvisoServiceTest {

    private val avisoRepo = mock(AvisoRepository::class.java)
    private val service = AvisoService(
        avisoRepo,
        mock(CategoriaAvisoRepository::class.java),
        mock(ReporteAvisoRepository::class.java)
    )

    @AfterEach
    fun limpiar() = SesionPrueba.limpiar()

    @Test
    fun `un aviso expirado no es vigente`() {
        val ahora = LocalDateTime.now()
        val aviso = AvisoComunitario(fechaExpiracion = ahora.minusMinutes(1))
        assertFalse(service.esVigente(aviso, ahora))
    }

    @Test
    fun `un aviso retirado no es vigente aunque no haya expirado`() {
        val ahora = LocalDateTime.now()
        val aviso = AvisoComunitario(fechaExpiracion = ahora.plusHours(5), estado = "RETIRADO")
        assertFalse(service.esVigente(aviso, ahora))
    }

    @Test
    fun `un aviso activo y dentro de plazo es vigente`() {
        val ahora = LocalDateTime.now()
        assertTrue(service.esVigente(AvisoComunitario(fechaExpiracion = ahora.plusHours(1)), ahora))
    }

    @Test
    fun `no se puede publicar con una categoria inexistente`() {
        SesionPrueba.como(4, "ENCARGADO", idNodo = 1)
        val req = AvisoRequest(1, "Catedral", 4, "INVENTADA", "Título", "Mensaje", 24)
        assertThrows<ReglaNegocioException> { service.publicar(req) }
    }

    @Test
    fun `un encargado no publica avisos en otro templo`() {
        SesionPrueba.como(4, "ENCARGADO", idNodo = 2)
        val req = AvisoRequest(1, "Catedral", 4, "HORARIOS", "Título", "Mensaje", 24)
        assertThrows<AccesoDenegadoException> { service.publicar(req) }
    }

    @Test
    fun `no se puede reportar el propio aviso`() {
        SesionPrueba.como(4, "ENCARGADO", idNodo = 1)
        `when`(avisoRepo.findById(9L)).thenReturn(Optional.of(AvisoComunitario(idAviso = 9, idUsuario = 4)))
        assertThrows<ReglaNegocioException> { service.reportar(9, ReporteRequest(motivo = "Spam")) }
    }
}
