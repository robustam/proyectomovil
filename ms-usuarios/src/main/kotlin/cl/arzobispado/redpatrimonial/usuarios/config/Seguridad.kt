package cl.arzobispado.redpatrimonial.usuarios.config

import cl.arzobispado.redpatrimonial.comun.seguridad.ReglasAcceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod

/**
 * Reglas por URL de ms-usuarios. Las reglas "el propio usuario o un admin"
 * se validan en UsuarioService con Acceso.
 */
@Configuration
class Seguridad {
    @Bean
    fun reglasAcceso() = ReglasAcceso { auth ->
        auth.requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/roles").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/usuarios").hasRole(Roles.ADMIN)
            .requestMatchers(HttpMethod.PUT, "/api/usuarios/*/estado").hasRole(Roles.ADMIN)
            .requestMatchers(HttpMethod.POST, "/api/permisos").hasRole(Roles.ADMIN)
    }
}
