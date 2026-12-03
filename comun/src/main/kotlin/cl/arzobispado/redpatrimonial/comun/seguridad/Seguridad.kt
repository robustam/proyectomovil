package cl.arzobispado.redpatrimonial.comun.seguridad

import cl.arzobispado.redpatrimonial.comun.error.ErrorRespuesta
import com.fasterxml.jackson.databind.ObjectMapper
import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.nimbusds.jose.proc.SecurityContext
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.MessageSource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * Configuración del token JWT. El MISMO secreto debe estar en los 5 microservicios
 * (variable de entorno JWT_SECRETO): ms-usuarios firma el token y los demás lo validan.
 */
@ConfigurationProperties(prefix = "seguridad.jwt")
data class PropiedadesJwt(
    /** Secreto HMAC-SHA256: mínimo 32 caracteres. */
    val secreto: String = "",
    /** Duración de la sesión en la app. */
    val minutosExpiracion: Long = 480,
    val emisor: String = "red-patrimonial"
)

/**
 * Reglas de acceso por URL que define cada microservicio
 * (qué rutas son públicas y qué roles pueden usar cada una).
 * Las reglas finas (por ejemplo "solo el encargado de ESE templo") se validan en los servicios con [Acceso].
 */
fun interface ReglasAcceso {
    fun configurar(auth: AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry)
}

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(PropiedadesJwt::class)
class ConfiguracionSeguridad(
    private val props: PropiedadesJwt,
    private val objectMapper: ObjectMapper,
    private val mensajes: MessageSource
) {

    private fun claveSecreta(): SecretKey {
        val bytes = props.secreto.toByteArray(StandardCharsets.UTF_8)
        require(bytes.size >= 32) {
            "La propiedad seguridad.jwt.secreto (variable JWT_SECRETO) debe tener al menos 32 caracteres"
        }
        return SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun jwtDecoder(): JwtDecoder {
        val decoder = NimbusJwtDecoder.withSecretKey(claveSecreta()).macAlgorithm(MacAlgorithm.HS256).build()
        // Valida firma, expiración y que el emisor sea la Red Patrimonial
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(props.emisor))
        return decoder
    }

    @Bean
    fun jwtEncoder(): JwtEncoder = NimbusJwtEncoder(ImmutableSecret<SecurityContext>(claveSecreta()))

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    /** El rol del token (claim "rol") se convierte en la autoridad ROLE_<rol> de Spring Security. */
    private fun convertidorRoles(): JwtAuthenticationConverter {
        val convertidor = JwtAuthenticationConverter()
        convertidor.setJwtGrantedAuthoritiesConverter { jwt: Jwt ->
            val rol = jwt.getClaimAsString(ClaimsToken.ROL).orEmpty()
            listOf<GrantedAuthority>(SimpleGrantedAuthority("ROLE_$rol"))
        }
        return convertidor
    }

    @Bean
    fun cadenaSeguridad(http: HttpSecurity, reglas: ReglasAcceso): SecurityFilterChain {
        http
            // API REST sin cookies de sesión: CSRF no aplica
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth.requestMatchers(
                    "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                    "/actuator/health", "/actuator/health/**", "/error"
                ).permitAll()
                reglas.configurar(auth)
                auth.anyRequest().authenticated()
            }
            .oauth2ResourceServer { rs ->
                rs.jwt { it.jwtAuthenticationConverter(convertidorRoles()) }
                rs.authenticationEntryPoint { req, res, _ -> escribirError(req, res, HttpStatus.UNAUTHORIZED, "error.no.autenticado") }
                rs.accessDeniedHandler { req, res, _ -> escribirError(req, res, HttpStatus.FORBIDDEN, "error.acceso.denegado") }
            }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint { req, res, _ -> escribirError(req, res, HttpStatus.UNAUTHORIZED, "error.no.autenticado") }
                ex.accessDeniedHandler { req, res, _ -> escribirError(req, res, HttpStatus.FORBIDDEN, "error.acceso.denegado") }
            }
        return http.build()
    }

    /** Respuesta JSON (traducida) para los errores 401/403 que ocurren antes de llegar al controlador. */
    private fun escribirError(req: HttpServletRequest, res: HttpServletResponse, estado: HttpStatus, clave: String) {
        val idioma: Locale = req.locale ?: Locale.forLanguageTag("es")
        val texto = mensajes.getMessage(clave, null, clave, idioma) ?: clave
        res.status = estado.value()
        res.contentType = MediaType.APPLICATION_JSON_VALUE
        res.characterEncoding = StandardCharsets.UTF_8.name()
        objectMapper.writeValue(res.outputStream, ErrorRespuesta(estado.value(), estado.reasonPhrase, texto, clave))
    }
}
