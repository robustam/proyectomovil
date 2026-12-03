package cl.arzobispado.redpatrimonial.usuarios.service

import cl.arzobispado.redpatrimonial.comun.error.NoAutenticadoException
import cl.arzobispado.redpatrimonial.comun.error.NoEncontradoException
import cl.arzobispado.redpatrimonial.comun.error.ReglaNegocioException
import cl.arzobispado.redpatrimonial.comun.seguridad.Acceso
import cl.arzobispado.redpatrimonial.comun.seguridad.EmisorToken
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import cl.arzobispado.redpatrimonial.usuarios.dto.*
import cl.arzobispado.redpatrimonial.usuarios.model.PermisoNodo
import cl.arzobispado.redpatrimonial.usuarios.model.Usuario
import cl.arzobispado.redpatrimonial.usuarios.repository.PermisoNodoRepository
import cl.arzobispado.redpatrimonial.usuarios.repository.RolRepository
import cl.arzobispado.redpatrimonial.usuarios.repository.UsuarioRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class UsuarioService(
    private val usuarioRepository: UsuarioRepository,
    private val rolRepository: RolRepository,
    private val permisoRepository: PermisoNodoRepository,
    private val integracion: IntegracionRutasClient,
    private val encoder: PasswordEncoder,
    private val emisor: EmisorToken,
    private val limite: LimiteIntentos
) {
    companion object {
        /** Roles que una persona puede elegir al registrarse desde la app. */
        val ROLES_AUTOREGISTRO = setOf(Roles.TURISTA, Roles.PROFESOR, Roles.GUIA)
        const val ACTIVO = "ACTIVO"
        const val INACTIVO = "INACTIVO"
    }

    @Transactional
    fun registrar(req: RegistroRequest): SesionResponse {
        val rolNombre = req.rol.trim().uppercase()
        if (rolNombre !in ROLES_AUTOREGISTRO) throw ReglaNegocioException("usuario.rol.no.permitido", rolNombre)
        val email = req.email.trim().lowercase()
        if (usuarioRepository.existsByEmailIgnoreCase(email)) throw ReglaNegocioException("usuario.email.repetido", email)
        val rol = rolRepository.findByNombreRol(rolNombre) ?: throw NoEncontradoException("rol.no.existe", rolNombre)

        val usuario = usuarioRepository.save(
            Usuario(
                rol = rol,
                nombreCompleto = req.nombreCompleto.trim(),
                email = email,
                passwordHash = encoder.encode(req.password)
            )
        )
        // Comunicación entre microservicios: si es guía, se crea su perfil en ms-rutas
        if (rolNombre == Roles.GUIA) integracion.crearPerfilGuia(usuario.idUsuario!!, usuario.nombreCompleto)
        return sesion(usuario)
    }

    @Transactional(readOnly = true)
    fun login(req: LoginRequest): SesionResponse {
        val email = req.email.trim().lowercase()
        limite.verificar(email)
        val usuario = usuarioRepository.findByEmailIgnoreCase(email)
        // Mismo mensaje si el correo no existe o la clave es incorrecta (no revela qué cuentas existen)
        if (usuario == null || !encoder.matches(req.password, usuario.passwordHash)) {
            limite.registrarFallo(email)
            throw NoAutenticadoException("auth.credenciales.invalidas")
        }
        if (usuario.estado != ACTIVO) throw ReglaNegocioException("auth.cuenta.desactivada")
        limite.limpiar(email)
        return sesion(usuario)
    }

    /**
     * Restaura la sesión: datos frescos del dueño del token y un token NUEVO
     * (así un encargado recibe el templo recién asignado sin volver a iniciar sesión).
     */
    @Transactional(readOnly = true)
    fun yo(): SesionResponse {
        val usuario = obtener(Acceso.actual().id)
        if (usuario.estado != ACTIVO) throw NoAutenticadoException("auth.cuenta.desactivada")
        return sesion(usuario)
    }

    @Transactional(readOnly = true)
    fun listar(): List<UsuarioResponse> {
        Acceso.exigirRol(Roles.ADMIN)
        return usuarioRepository.findAllByOrderByNombreCompletoAsc().map { aRespuesta(it) }
    }

    @Transactional(readOnly = true)
    fun buscar(id: Long): UsuarioResponse {
        Acceso.exigirMismoUsuarioOAdmin(id)
        return aRespuesta(obtener(id))
    }

    @Transactional
    fun cambiarEstado(id: Long, estado: String): UsuarioResponse {
        val admin = Acceso.exigirRol(Roles.ADMIN)
        val nuevo = estado.trim().uppercase()
        if (nuevo !in setOf(ACTIVO, INACTIVO)) throw ReglaNegocioException("usuario.estado.invalido", estado)
        if (admin.id == id && nuevo == INACTIVO) throw ReglaNegocioException("usuario.no.desactivar.propio")
        val usuario = obtener(id)
        usuario.estado = nuevo
        return aRespuesta(usuarioRepository.save(usuario))
    }

    @Transactional(readOnly = true)
    fun roles(): List<RolResponse> =
        rolRepository.findAll().map { RolResponse(it.idRol!!, it.nombreRol, it.descripcion) }

    /**
     * CU20: un administrador asigna un templo/nodo a un encargado.
     * Cada encargado administra UN templo: si ya tenía uno, se reemplaza (antes se duplicaba).
     * El encargado debe volver a iniciar sesión para que su token incluya el nuevo templo.
     */
    @Transactional
    fun asignarPermiso(req: PermisoRequest): PermisoResponse {
        Acceso.exigirRol(Roles.ADMIN)
        val usuario = obtener(req.idUsuario)
        if (usuario.rol.nombreRol != Roles.ENCARGADO) throw ReglaNegocioException("permiso.solo.encargado")
        val existente = permisoRepository.findByUsuarioIdUsuario(req.idUsuario)
        existente.drop(1).forEach { permisoRepository.delete(it) }
        val permiso = existente.firstOrNull()?.apply {
            idNodo = req.idNodo
            fechaAsignacion = LocalDateTime.now()
        } ?: PermisoNodo(usuario = usuario, idNodo = req.idNodo)
        return aPermiso(permisoRepository.save(permiso))
    }

    @Transactional(readOnly = true)
    fun permisosDe(idUsuario: Long): List<PermisoResponse> {
        Acceso.exigirMismoUsuarioOAdmin(idUsuario)
        return permisoRepository.findByUsuarioIdUsuario(idUsuario).map { aPermiso(it) }
    }

    private fun sesion(u: Usuario): SesionResponse {
        val datos = aRespuesta(u)
        val token = emisor.emitir(datos.idUsuario, datos.rol, datos.nombreCompleto, datos.idNodoAsignado)
        return SesionResponse(token = token.token, expiraEn = token.expiraEn.toString(), usuario = datos)
    }

    private fun obtener(id: Long): Usuario =
        usuarioRepository.findById(id).orElseThrow { NoEncontradoException("usuario.no.existe", id) }

    private fun aRespuesta(u: Usuario) = UsuarioResponse(
        idUsuario = u.idUsuario!!,
        nombreCompleto = u.nombreCompleto,
        email = u.email,
        rol = u.rol.nombreRol,
        estado = u.estado,
        fechaRegistro = u.fechaRegistro.toString(),
        idNodoAsignado = permisoRepository.findByUsuarioIdUsuario(u.idUsuario!!).firstOrNull()?.idNodo
    )

    private fun aPermiso(p: PermisoNodo) = PermisoResponse(
        idPermiso = p.idPermiso!!,
        idUsuario = p.usuario.idUsuario!!,
        nombreUsuario = p.usuario.nombreCompleto,
        idNodo = p.idNodo,
        fechaAsignacion = p.fechaAsignacion.toString()
    )
}
