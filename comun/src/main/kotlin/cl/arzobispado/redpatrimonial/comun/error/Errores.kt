package cl.arzobispado.redpatrimonial.comun.error

import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.ErrorResponse
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException
import java.time.LocalDateTime

/**
 * Error controlado de la aplicación. No lleva el texto final sino una CLAVE
 * (por ejemplo "nodo.no.existe") que se traduce según el idioma que pide la app
 * en la cabecera Accept-Language (archivos i18n/mensajes*.properties).
 */
open class ErrorAplicacion(
    val estado: HttpStatus,
    val clave: String,
    vararg val argumentos: Any?
) : RuntimeException(clave)

/** El registro buscado no existe (HTTP 404). */
class NoEncontradoException(clave: String, vararg argumentos: Any?) :
    ErrorAplicacion(HttpStatus.NOT_FOUND, clave, *argumentos)

/** Se viola una regla de negocio (HTTP 400). */
class ReglaNegocioException(clave: String, vararg argumentos: Any?) :
    ErrorAplicacion(HttpStatus.BAD_REQUEST, clave, *argumentos)

/** Falta iniciar sesión o las credenciales no son válidas (HTTP 401). */
class NoAutenticadoException(clave: String = "error.no.autenticado", vararg argumentos: Any?) :
    ErrorAplicacion(HttpStatus.UNAUTHORIZED, clave, *argumentos)

/** El usuario no tiene permiso sobre ese recurso (HTTP 403). */
class AccesoDenegadoException(clave: String = "error.acceso.denegado", vararg argumentos: Any?) :
    ErrorAplicacion(HttpStatus.FORBIDDEN, clave, *argumentos)

/** Demasiados intentos (HTTP 429). */
class DemasiadosIntentosException(clave: String, vararg argumentos: Any?) :
    ErrorAplicacion(HttpStatus.TOO_MANY_REQUESTS, clave, *argumentos)

/** Formato estándar de error que recibe la app móvil (lee el campo "mensaje"). */
data class ErrorRespuesta(
    val estado: Int,
    val error: String,
    val mensaje: String,
    val codigo: String,
    val fecha: String = LocalDateTime.now().toString()
)

/** Convierte las excepciones en respuestas JSON claras y traducidas. */
@RestControllerAdvice
class ManejadorErrores(private val mensajes: MessageSource) {

    private val log = LoggerFactory.getLogger(javaClass)

    private fun traducir(clave: String, vararg argumentos: Any?): String =
        mensajes.getMessage(clave, argumentos, clave, LocaleContextHolder.getLocale()) ?: clave

    private fun respuesta(estado: HttpStatus, clave: String, mensaje: String = traducir(clave)) =
        ResponseEntity.status(estado).body(ErrorRespuesta(estado.value(), estado.reasonPhrase, mensaje, clave))

    @ExceptionHandler(ErrorAplicacion::class)
    fun aplicacion(e: ErrorAplicacion) = respuesta(e.estado, e.clave, traducir(e.clave, *e.argumentos))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun validacion(e: MethodArgumentNotValidException): ResponseEntity<ErrorRespuesta> {
        val detalle = e.bindingResult.fieldErrors.joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        return respuesta(HttpStatus.BAD_REQUEST, "error.datos.invalidos", traducir("error.datos.invalidos", detalle))
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun validacionParametros(e: HandlerMethodValidationException): ResponseEntity<ErrorRespuesta> {
        val detalle = e.allValidationResults.flatMap { it.resolvableErrors }.joinToString("; ") { it.defaultMessage ?: "" }
        return respuesta(HttpStatus.BAD_REQUEST, "error.datos.invalidos", traducir("error.datos.invalidos", detalle))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun jsonInvalido(e: HttpMessageNotReadableException) = respuesta(HttpStatus.BAD_REQUEST, "error.json.invalido")

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun tipoInvalido(e: MethodArgumentTypeMismatchException) =
        respuesta(HttpStatus.BAD_REQUEST, "error.parametro.invalido", traducir("error.parametro.invalido", e.name))

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun parametroFaltante(e: MissingServletRequestParameterException) =
        respuesta(HttpStatus.BAD_REQUEST, "error.parametro.faltante", traducir("error.parametro.faltante", e.parameterName))

    @ExceptionHandler(AccessDeniedException::class)
    fun accesoDenegado(e: AccessDeniedException) = respuesta(HttpStatus.FORBIDDEN, "error.acceso.denegado")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun integridad(e: DataIntegrityViolationException): ResponseEntity<ErrorRespuesta> {
        log.warn("Violación de integridad: {}", e.mostSpecificCause.message)
        return respuesta(HttpStatus.CONFLICT, "error.conflicto.datos")
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun rutaNoExiste(e: NoResourceFoundException) = respuesta(HttpStatus.NOT_FOUND, "error.ruta.no.existe")

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun metodoNoPermitido(e: HttpRequestMethodNotSupportedException) =
        respuesta(HttpStatus.METHOD_NOT_ALLOWED, "error.metodo.no.permitido")

    /** Cualquier otro error: se registra en el log y NO se expone el detalle interno al cliente. */
    @ExceptionHandler(Exception::class)
    fun inesperado(e: Exception, req: HttpServletRequest): ResponseEntity<ErrorRespuesta> {
        // Errores estándar de Spring MVC (415, 406, 413...): se respeta su código HTTP
        if (e is ErrorResponse) {
            val estado = HttpStatus.resolve(e.statusCode.value()) ?: HttpStatus.BAD_REQUEST
            if (estado.is4xxClientError) return respuesta(estado, "error.datos.invalidos", traducir("error.datos.invalidos", estado.reasonPhrase))
        }
        log.error("Error inesperado en {} {}", req.method, req.requestURI, e)
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "error.interno")
    }
}
