package cl.arzobispado.redpatrimonial.rutas.config

import cl.arzobispado.redpatrimonial.comun.seguridad.ReglasAcceso
import cl.arzobispado.redpatrimonial.comun.seguridad.Roles
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod

/**
 * Rutas oficiales y objetivos: públicos. Salidas pedagógicas: solo sus participantes
 * (profesor, guía asignado, encargado del templo) o ADMIN; se valida en SalidaService.
 */
@Configuration
class Seguridad {
    @Bean
    fun reglasAcceso() = ReglasAcceso { auth ->
        auth.requestMatchers(HttpMethod.GET, "/api/rutas", "/api/rutas/*", "/api/objetivos").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/rutas/calcular").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/guias").hasAnyRole(Roles.ADMIN, Roles.SERVICIO)
            .requestMatchers(HttpMethod.GET, "/api/guias/disponibles").hasAnyRole(Roles.PROFESOR, Roles.ENCARGADO, Roles.ADMIN)
            .requestMatchers(HttpMethod.POST, "/api/salidas").hasRole(Roles.PROFESOR)
            .requestMatchers(HttpMethod.POST, "/api/salidas/*/evaluacion").hasRole(Roles.PROFESOR)
    }
}
