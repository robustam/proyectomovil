package cl.arzobispado.redpatrimonial.comun.seguridad

import cl.arzobispado.redpatrimonial.comun.error.AccesoDenegadoException
import cl.arzobispado.redpatrimonial.comun.error.NoAutenticadoException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Roles de la red. SERVICIO lo usan los microservicios para llamarse entre sí. */
object Roles {
    const val TURISTA = "TURISTA"
    const val PROFESOR = "PROFESOR"
    const val GUIA = "GUIA"
    const val ENCARGADO = "ENCARGADO"
    const val ADMIN = "ADMIN"
    const val SERVICIO = "SERVICIO"
}

/** Nombres de los datos que viajan dentro del token. */
object ClaimsToken {
    const val ROL = "rol"
    const val NOMBRE = "nombre"
    const val ID_NODO = "idNodo"
}

/** Usuario que hizo la petición, leído del token JWT (nunca de lo que envía el cliente en el cuerpo). */
data class UsuarioToken(
    val id: Long,
    val rol: String,
    val nombre: String,
    /** Solo encargados: el templo que administran. */
    val idNodo: Long?
) {
    val esAdmin: Boolean get() = rol == Roles.ADMIN
    val esServicio: Boolean get() = rol == Roles.SERVICIO
}

/** Utilidades para validar permisos finos dentro de los servicios. */
object Acceso {

    /** Usuario autenticado o null si la petición es anónima (rutas públicas). */
    fun actualOpcional(): UsuarioToken? {
        val auth = SecurityContextHolder.getContext().authentication as? JwtAuthenticationToken ?: return null
        val jwt = auth.token
        return UsuarioToken(
            id = jwt.subject?.toLongOrNull() ?: 0L,
            rol = jwt.getClaimAsString(ClaimsToken.ROL).orEmpty(),
            nombre = jwt.getClaimAsString(ClaimsToken.NOMBRE).orEmpty(),
            idNodo = (jwt.claims[ClaimsToken.ID_NODO] as? Number)?.toLong()
        )
    }

    fun actual(): UsuarioToken = actualOpcional() ?: throw NoAutenticadoException()

    fun exigirRol(vararg roles: String): UsuarioToken {
        val u = actual()
        if (u.rol !in roles) throw AccesoDenegadoException()
        return u
    }

    /** El propio usuario, o un administrador. */
    fun exigirMismoUsuarioOAdmin(idUsuario: Long): UsuarioToken {
        val u = actual()
        if (!u.esAdmin && u.id != idUsuario) throw AccesoDenegadoException()
        return u
    }

    /** El encargado del templo indicado, o un administrador. */
    fun exigirEncargadoDeNodoOAdmin(idNodo: Long): UsuarioToken {
        val u = actual()
        if (u.esAdmin) return u
        if (u.rol != Roles.ENCARGADO || u.idNodo != idNodo) throw AccesoDenegadoException("error.nodo.sin.permiso", idNodo)
        return u
    }
}

/** Token emitido: el texto JWT y cuándo vence. */
data class TokenEmitido(val token: String, val expiraEn: Instant)

/** Firma tokens JWT (HS256). Lo usa ms-usuarios al iniciar sesión y los servicios para llamarse entre sí. */
@Component
class EmisorToken(private val encoder: JwtEncoder, private val props: PropiedadesJwt) {

    fun emitir(idUsuario: Long, rol: String, nombre: String, idNodo: Long?, minutos: Long = props.minutosExpiracion): TokenEmitido {
        val ahora = Instant.now()
        val expira = ahora.plus(minutos, ChronoUnit.MINUTES)
        val claims = JwtClaimsSet.builder()
            .issuer(props.emisor)
            .subject(idUsuario.toString())
            .issuedAt(ahora)
            .expiresAt(expira)
            .claim(ClaimsToken.ROL, rol)
            .claim(ClaimsToken.NOMBRE, nombre)
        if (idNodo != null) claims.claim(ClaimsToken.ID_NODO, idNodo)
        val cabecera = JwsHeader.with(MacAlgorithm.HS256).build()
        val token = encoder.encode(JwtEncoderParameters.from(cabecera, claims.build())).tokenValue
        return TokenEmitido(token, expira)
    }

    /** Token de corta duración para llamadas entre microservicios. */
    fun tokenServicio(): String = emitir(0, Roles.SERVICIO, "servicio-interno", null, 5).token
}
