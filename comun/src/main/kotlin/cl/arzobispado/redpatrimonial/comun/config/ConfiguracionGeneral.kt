package cl.arzobispado.redpatrimonial.comun.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.TimeZone

/** Zona horaria de la red (los horarios de los templos son de Santiago de Chile). */
object ZonaHoraria {
    fun configurar() {
        val zona = System.getenv("APP_ZONA_HORARIA")?.takeIf { it.isNotBlank() } ?: "America/Santiago"
        TimeZone.setDefault(TimeZone.getTimeZone(zona))
    }
}

/**
 * Documentación Swagger / OpenAPI con autenticación Bearer.
 * Para probar rutas protegidas: haz login en ms-usuarios (POST /api/auth/login),
 * copia el "token" y pégalo en el botón "Authorize" de Swagger.
 */
@Configuration
class ConfiguracionOpenApi(
    @Value("\${spring.application.name:red-patrimonial}") private val nombreServicio: String
) {
    @Bean
    fun openApi(): OpenAPI = OpenAPI()
        .info(
            Info()
                .title("Red Patrimonial · $nombreServicio")
                .version("2.0.0")
                .description(
                    "API del microservicio $nombreServicio. Las rutas protegidas requieren el token JWT " +
                        "que entrega ms-usuarios en POST /api/auth/login (botón Authorize). " +
                        "Envía Accept-Language: es o en para recibir los mensajes en ese idioma."
                )
        )
        .components(
            Components().addSecuritySchemes(
                "bearer",
                SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
            )
        )
        .addSecurityItem(SecurityRequirement().addList("bearer"))
}
