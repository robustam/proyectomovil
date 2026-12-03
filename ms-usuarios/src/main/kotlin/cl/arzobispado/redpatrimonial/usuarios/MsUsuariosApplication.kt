package cl.arzobispado.redpatrimonial.usuarios

import cl.arzobispado.redpatrimonial.comun.config.ZonaHoraria
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// scanBasePackages incluye la librería "comun" (seguridad, errores y Swagger)
@SpringBootApplication(scanBasePackages = ["cl.arzobispado.redpatrimonial"])
class MsUsuariosApplication

fun main(args: Array<String>) {
    ZonaHoraria.configurar()
    runApplication<MsUsuariosApplication>(*args)
}
