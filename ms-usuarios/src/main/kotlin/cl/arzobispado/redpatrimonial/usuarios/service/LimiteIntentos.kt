package cl.arzobispado.redpatrimonial.usuarios.service

import cl.arzobispado.redpatrimonial.comun.error.DemasiadosIntentosException
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Protección contra ataques de fuerza bruta en el login:
 * después de [MAX_FALLOS] intentos fallidos para un mismo correo, se bloquea por [BLOQUEO].
 * (En memoria: suficiente para una sola instancia de ms-usuarios.)
 */
@Component
class LimiteIntentos {

    companion object {
        const val MAX_FALLOS = 5
        val BLOQUEO: Duration = Duration.ofMinutes(15)
    }

    private data class Registro(val fallos: Int, val desde: Instant)

    private val intentos = ConcurrentHashMap<String, Registro>()

    fun verificar(email: String) {
        val r = intentos[email.lowercase()] ?: return
        if (Instant.now().isAfter(r.desde.plus(BLOQUEO))) {
            intentos.remove(email.lowercase())
            return
        }
        if (r.fallos >= MAX_FALLOS) {
            throw DemasiadosIntentosException("auth.demasiados.intentos", BLOQUEO.toMinutes())
        }
    }

    fun registrarFallo(email: String) {
        intentos.compute(email.lowercase()) { _, r ->
            if (r == null || Instant.now().isAfter(r.desde.plus(BLOQUEO))) Registro(1, Instant.now())
            else r.copy(fallos = r.fallos + 1)
        }
    }

    fun limpiar(email: String) {
        intentos.remove(email.lowercase())
    }
}
