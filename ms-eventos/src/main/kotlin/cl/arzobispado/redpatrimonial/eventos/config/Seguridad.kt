package cl.arzobispado.redpatrimonial.eventos.config

import cl.arzobispado.redpatrimonial.comun.seguridad.ReglasAcceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod

/**
 * La cartelera es pública. Inscribirse requiere sesión.
 * Publicar/cancelar eventos: ENCARGADO del templo o ADMIN. Validar QR: GUIA, ENCARGADO o ADMIN.
 */
@Configuration
class Seguridad {
    @Bean
    fun reglasAcceso() = ReglasAcceso { auth ->
        auth.requestMatchers(HttpMethod.GET, "/api/eventos", "/api/eventos/*", "/api/categorias-evento").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/eventos").hasAnyRole(Roles.ENCARGADO, Roles.ADMIN)
            .requestMatchers(HttpMethod.PUT, "/api/eventos/*", "/api/eventos/*/cancelar").hasAnyRole(Roles.ENCARGADO, Roles.ADMIN)
            .requestMatchers(HttpMethod.PUT, "/api/inscripciones/codigo/*/validar")
            .hasAnyRole(Roles.GUIA, Roles.ENCARGADO, Roles.ADMIN)
    }
}
