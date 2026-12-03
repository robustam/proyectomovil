package cl.arzobispado.redpatrimonial.eventos

import cl.arzobispado.redpatrimonial.comun.config.ZonaHoraria
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["cl.arzobispado.redpatrimonial"])
class MsEventosApplication

fun main(args: Array<String>) {
    ZonaHoraria.configurar()
    runApplication<MsEventosApplication>(*args)
}
