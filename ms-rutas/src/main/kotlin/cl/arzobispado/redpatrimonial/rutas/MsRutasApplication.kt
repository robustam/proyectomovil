package cl.arzobispado.redpatrimonial.rutas

import cl.arzobispado.redpatrimonial.comun.config.ZonaHoraria
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.arzobispado.redpatrimonial"])
class MsRutasApplication

fun main(args: Array<String>) {
    ZonaHoraria.configurar()
    runApplication<MsRutasApplication>(*args)
}
