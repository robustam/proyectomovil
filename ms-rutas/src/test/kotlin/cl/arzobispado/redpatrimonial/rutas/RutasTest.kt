package cl.arzobispado.redpatrimonial.rutas

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.rutas.dto.CambioEstadoRequest
import cl.arzobispado.redpatrimonial.rutas.model.AsignacionGuia
import cl.arzobispado.redpatrimonial.rutas.model.GuiaVoluntario
import cl.arzobispado.redpatrimonial.rutas.model.SalidaPedagogica
import cl.arzobispado.redpatrimonial.rutas.repository.*
import cl.arzobispado.redpatrimonial.rutas.service.CalculadoraRuta
import cl.arzobispado.redpatrimonial.rutas.service.GuiaService
import cl.arzobispado.redpatrimonial.rutas.service.PuntoRuta
import cl.arzobispado.redpatrimonial.rutas.service.SalidaService
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional

/** Pruebas del cálculo de rutas y de las reglas (y permisos) de salidas pedagógicas. */
class RutasTest {

    @AfterEach
    fun limpiar() = SesionPrueba.limpiar()

    @Test
    fun `distancia entre el mismo punto es cero`() {
        assertEquals(0.0, CalculadoraRuta.distanciaKm(-33.4378, -70.6505, -33.4378, -70.6505), 0.0001)
    }

    @Test
    fun `ruta del centro es corta y de dificultad baja`() {
        val r = CalculadoraRuta.calcular(listOf(
            PuntoRuta(-33.4378, -70.6505, 30),
            PuntoRuta(-33.4366, -70.6483, 25),
            PuntoRuta(-33.4446, -70.6466, 30)
        ))
        assertTrue(r.distanciaKm in 0.5..3.0, "distancia ${r.distanciaKm}")
        assertEquals("Baja", r.dificultad)
        assertEquals(85 + r.minutosTraslado, r.minutosTotal)
    }

    @Test
    fun `ruta centro a Maipu requiere transporte`() {
        val r = CalculadoraRuta.calcular(listOf(PuntoRuta(-33.4378, -70.6505, 30), PuntoRuta(-33.5097, -70.7660, 40)))
        assertTrue(r.distanciaKm > 6.0)
    }

    private val salidaRepo = mock(SalidaRepository::class.java)
    private val asignacionRepo = mock(AsignacionRepository::class.java)
    private val service = SalidaService(
        salidaRepo, mock(RutaRepository::class.java), mock(ObjetivoRepository::class.java), asignacionRepo,
        mock(EvaluacionRepository::class.java), mock(GuiaService::class.java), mock(GuiaRepository::class.java)
    )

    private fun salidaConGuia(estado: String, idUsuarioGuia: Long = 3): SalidaPedagogica {
        val salida = SalidaPedagogica(idSalida = 1)
        `when`(salidaRepo.findById(1L)).thenReturn(Optional.of(salida))
        `when`(asignacionRepo.findBySalidaIdSalida(1L)).thenReturn(
            AsignacionGuia(guia = GuiaVoluntario(idGuia = 1, idUsuario = idUsuarioGuia), salida = salida, estadoConfirmacion = estado)
        )
        return salida
    }

    @Test
    fun `no se puede finalizar un recorrido que el guia no acepto`() {
        SesionPrueba.como(3, "GUIA")
        salidaConGuia("PENDIENTE")
        assertThrows<ReglaNegocioException> { service.finalizar(1, CambioEstadoRequest("FINALIZADA")) }
    }

    @Test
    fun `un guia no asignado no puede finalizar el recorrido`() {
        SesionPrueba.como(99, "GUIA")
        salidaConGuia("ACEPTADA", idUsuarioGuia = 3)
        assertThrows<AccesoDenegadoException> { service.finalizar(1, CambioEstadoRequest("FINALIZADA")) }
    }

    @Test
    fun `un turista no puede listar salidas pedagogicas`() {
        SesionPrueba.como(1, "TURISTA")
        assertThrows<AccesoDenegadoException> { service.listar(null, null, null, null) }
    }

    @Test
    fun `promedio del guia se actualiza correctamente`() {
        assertEquals(4.5, service.nuevoPromedio(5.0, 1, 4))
        assertEquals(5.0, service.nuevoPromedio(5.0, 0, 5))
    }
}
