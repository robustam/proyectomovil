package cl.arzobispado.redpatrimonial.nodos

import cl.arzobispado.redpatrimonial.comun.config.ZonaHoraria
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.arzobispado.redpatrimonial"])
class MsNodosApplication

fun main(args: Array<String>) {
    ZonaHoraria.configurar()
    runApplication<MsNodosApplication>(*args)
}
