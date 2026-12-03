package cl.arzobispado.redpatrimonial.usuarios

import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken

/** Simula el token JWT de un usuario para probar los permisos sin levantar el servidor. */
object SesionPrueba {
    fun como(id: Long, rol: String, idNodo: Long? = null) {
        val builder = Jwt.withTokenValue("token-prueba")
            .header("alg", "HS256")
            .subject(id.toString())
            .claim("rol", rol)
            .claim("nombre", "Usuario Prueba")
        if (idNodo != null) builder.claim("idNodo", idNodo)
        SecurityContextHolder.getContext().authentication =
            JwtAuthenticationToken(builder.build(), listOf(SimpleGrantedAuthority("ROLE_$rol")))
    }

    fun limpiar() = SecurityContextHolder.clearContext()
}
