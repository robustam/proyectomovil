package cl.arzobispado.redpatrimonial.usuarios.controller

import cl.arzobispado.redpatrimonial.usuarios.dto.*
import cl.arzobispado.redpatrimonial.usuarios.service.UsuarioService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
@Tag(name = "Usuarios", description = "Registro, inicio de sesión (JWT), roles y permisos por nodo")
class UsuarioController(private val service: UsuarioService) {

    @Operation(summary = "Registro desde la app (TURISTA, PROFESOR o GUIA). Devuelve el token de sesión.")
    @PostMapping("/auth/registro")
    @ResponseStatus(HttpStatus.CREATED)
    fun registrar(@Valid @RequestBody req: RegistroRequest): SesionResponse = service.registrar(req)

    @Operation(summary = "Inicio de sesión: devuelve el token JWT y el usuario con su rol.")
    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody req: LoginRequest): SesionResponse = service.login(req)

    @Operation(summary = "Restaura la sesión al abrir la app: datos actuales del usuario y un token renovado.")
    @GetMapping("/auth/yo")
    fun yo(): SesionResponse = service.yo()

    @Operation(summary = "Lista de usuarios (solo ADMIN).")
    @GetMapping("/usuarios")
    fun listar(): List<UsuarioResponse> = service.listar()

    @Operation(summary = "Un usuario (el propio usuario o ADMIN).")
    @GetMapping("/usuarios/{id}")
    fun buscar(@PathVariable id: Long): UsuarioResponse = service.buscar(id)

    @Operation(summary = "Activar o desactivar una cuenta (solo ADMIN). estado = ACTIVO | INACTIVO")
    @PutMapping("/usuarios/{id}/estado")
    fun cambiarEstado(@PathVariable id: Long, @RequestParam estado: String): UsuarioResponse =
        service.cambiarEstado(id, estado)

    @GetMapping("/roles")
    fun roles(): List<RolResponse> = service.roles()

    @Operation(summary = "CU20 - Asignar el templo que administra un ENCARGADO (solo ADMIN).")
    @PostMapping("/permisos")
    @ResponseStatus(HttpStatus.CREATED)
    fun asignarPermiso(@Valid @RequestBody req: PermisoRequest): PermisoResponse = service.asignarPermiso(req)

    @GetMapping("/permisos/usuario/{idUsuario}")
    fun permisos(@PathVariable idUsuario: Long): List<PermisoResponse> = service.permisosDe(idUsuario)
}
