package cl.arzobispado.redpatrimonial.avisos

import cl.arzobispado.redpatrimonial.comun.config.ZonaHoraria
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.arzobispado.redpatrimonial"])
class MsAvisosApplication

fun main(args: Array<String>) {
    ZonaHoraria.configurar()
    runApplication<MsAvisosApplication>(*args)
}
