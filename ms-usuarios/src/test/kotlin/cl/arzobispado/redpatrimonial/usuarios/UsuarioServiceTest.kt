package cl.arzobispado.redpatrimonial.usuarios

import cl.arzobispado.redpatrimonial.comun.error.DemasiadosIntentosException
import cl.arzobispado.redpatrimonial.comun.error.NoAutenticadoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.comun.seguridad.EmisorToken
import cl.arzobispado.redpatrimonial.comun.seguridad.PropiedadesJwt
import cl.arzobispado.redpatrimonial.usuarios.dto.LoginRequest
import cl.arzobispado.redpatrimonial.usuarios.dto.RegistroRequest
import cl.arzobispado.redpatrimonial.usuarios.model.Rol
import cl.arzobispado.redpatrimonial.usuarios.model.Usuario
import cl.arzobispado.redpatrimonial.usuarios.repository.PermisoNodoRepository
import cl.arzobispado.redpatrimonial.usuarios.repository.RolRepository
import cl.arzobispado.redpatrimonial.usuarios.repository.UsuarioRepository
import cl.arzobispado.redpatrimonial.usuarios.service.IntegracionRutasClient
import cl.arzobispado.redpatrimonial.usuarios.service.LimiteIntentos
import cl.arzobispado.redpatrimonial.usuarios.service.UsuarioService
import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.nimbusds.jose.proc.SecurityContext
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import javax.crypto.spec.SecretKeySpec

/** Pruebas unitarias de registro, inicio de sesión (JWT) y administración. */
class UsuarioServiceTest {

    private val secreto = "secreto-de-pruebas-con-mas-de-32-caracteres"
    private val usuarioRepo = mock(UsuarioRepository::class.java)
    private val rolRepo = mock(RolRepository::class.java)
    private val permisoRepo = mock(PermisoNodoRepository::class.java)
    private val integracion = mock(IntegracionRutasClient::class.java)
    private val encoder = BCryptPasswordEncoder()
    private val emisor = EmisorToken(
        NimbusJwtEncoder(ImmutableSecret<SecurityContext>(SecretKeySpec(secreto.toByteArray(), "HmacSHA256"))),
        PropiedadesJwt(secreto = secreto)
    )
    private lateinit var service: UsuarioService

    @BeforeEach
    fun preparar() {
        service = UsuarioService(usuarioRepo, rolRepo, permisoRepo, integracion, encoder, emisor, LimiteIntentos())
        `when`(permisoRepo.findByUsuarioIdUsuario(1L)).thenReturn(emptyList())
    }

    @AfterEach
    fun limpiar() = SesionPrueba.limpiar()

    @Test
    fun `no permite registrarse como ENCARGADO`() {
        val req = RegistroRequest("Ana", "ana@demo.cl", "12345678", "ENCARGADO")
        assertThrows<ReglaNegocioException> { service.registrar(req) }
    }

    @Test
    fun `no permite correos repetidos`() {
        `when`(usuarioRepo.existsByEmailIgnoreCase("ana@demo.cl")).thenReturn(true)
        val req = RegistroRequest("Ana", "  Ana@Demo.cl ", "12345678", "TURISTA")
        assertThrows<ReglaNegocioException> { service.registrar(req) }
    }

    @Test
    fun `registro guarda la clave cifrada y entrega un token`() {
        val rol = Rol(1, "TURISTA", "")
        `when`(usuarioRepo.existsByEmailIgnoreCase("ana@demo.cl")).thenReturn(false)
        `when`(rolRepo.findByNombreRol("TURISTA")).thenReturn(rol)
        var guardado: Usuario? = null
        `when`(usuarioRepo.save(any(Usuario::class.java))).thenAnswer { inv ->
            (inv.arguments[0] as Usuario).also { it.idUsuario = 1; guardado = it }
        }

        val sesion = service.registrar(RegistroRequest("Ana", "ana@demo.cl", "12345678", "turista"))

        assertEquals("TURISTA", sesion.usuario.rol)
        assertEquals("ana@demo.cl", sesion.usuario.email)
        assertTrue(sesion.token.count { it == '.' } == 2, "debe ser un JWT")
        assertNotEquals("12345678", guardado!!.passwordHash)
    }

    @Test
    fun `login rechaza clave incorrecta con 401`() {
        val usuario = Usuario(1, Rol(1, "TURISTA", ""), "Ana", "ana@demo.cl", encoder.encode("correcta"))
        `when`(usuarioRepo.findByEmailIgnoreCase("ana@demo.cl")).thenReturn(usuario)
        assertThrows<NoAutenticadoException> { service.login(LoginRequest("ana@demo.cl", "otra")) }
    }

    @Test
    fun `login se bloquea despues de 5 intentos fallidos`() {
        val usuario = Usuario(1, Rol(1, "TURISTA", ""), "Ana", "ana@demo.cl", encoder.encode("correcta"))
        `when`(usuarioRepo.findByEmailIgnoreCase("ana@demo.cl")).thenReturn(usuario)
        repeat(LimiteIntentos.MAX_FALLOS) {
            assertThrows<NoAutenticadoException> { service.login(LoginRequest("ana@demo.cl", "otra")) }
        }
        // Incluso con la clave correcta queda bloqueado
        assertThrows<DemasiadosIntentosException> { service.login(LoginRequest("ana@demo.cl", "correcta")) }
    }

    @Test
    fun `login correcto devuelve el rol y el token`() {
        val usuario = Usuario(1, Rol(1, "TURISTA", ""), "Ana", "ana@demo.cl", encoder.encode("demo1234"))
        `when`(usuarioRepo.findByEmailIgnoreCase("ana@demo.cl")).thenReturn(usuario)

        val sesion = service.login(LoginRequest("ana@demo.cl", "demo1234"))
        assertEquals("TURISTA", sesion.usuario.rol)
        assertTrue(sesion.token.isNotBlank())
    }

    @Test
    fun `un administrador no puede desactivarse a si mismo`() {
        SesionPrueba.como(5, "ADMIN")
        assertThrows<ReglaNegocioException> { service.cambiarEstado(5, "INACTIVO") }
    }
}
