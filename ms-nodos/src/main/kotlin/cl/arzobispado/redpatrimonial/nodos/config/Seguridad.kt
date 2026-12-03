package cl.arzobispado.redpatrimonial.nodos.config

import cl.arzobispado.redpatrimonial.comun.seguridad.ReglasAcceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod

/**
 * Consultar la red es público (turistas e invitados).
 * Modificar un templo: su ENCARGADO o un ADMIN (se valida en NodoService con Acceso).
 */
@Configuration
class Seguridad {
    @Bean
    fun reglasAcceso() = ReglasAcceso { auth ->
        auth.requestMatchers(HttpMethod.GET, "/api/nodos/indicadores").hasRole(Roles.ADMIN)
            .requestMatchers(HttpMethod.GET, "/api/nodos", "/api/nodos/**", "/api/catalogos/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/nodos").hasRole(Roles.ADMIN)
            .requestMatchers(HttpMethod.DELETE, "/api/nodos/*").hasRole(Roles.ADMIN)
            .requestMatchers("/api/nodos/**", "/api/horarios-excepcionales/**", "/api/recursos/**")
            .hasAnyRole(Roles.ENCARGADO, Roles.ADMIN)
    }
}
