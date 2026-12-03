package cl.arzobispado.redpatrimonial.avisos.config

import cl.arzobispado.redpatrimonial.comun.seguridad.ReglasAcceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod

/** Leer avisos es público; publicar/retirar: ENCARGADO del templo o ADMIN; reportar: cualquier usuario con sesión. */
@Configuration
class Seguridad {
    @Bean
    fun reglasAcceso() = ReglasAcceso { auth ->
        auth.requestMatchers(HttpMethod.GET, "/api/avisos/*/reportes").hasRole(Roles.ADMIN)
            .requestMatchers(HttpMethod.GET, "/api/avisos", "/api/avisos/*", "/api/categorias-aviso").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/avisos").hasAnyRole(Roles.ENCARGADO, Roles.ADMIN)
            .requestMatchers(HttpMethod.PUT, "/api/avisos/*/retirar").hasAnyRole(Roles.ENCARGADO, Roles.ADMIN)
    }
}
