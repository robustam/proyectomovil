package com.arzobispado.redpatrimonial.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Fechas en el idioma de la app ("sáb 24 oct" / "Sat 24 Oct") y validaciones de formato.
 * Los textos con palabras (Hace 12 min, nombres de tipos, días...) están en ui/components/Etiquetas.kt.
 */
object Formatos {
    private fun formato(patron: String): DateTimeFormatter = DateTimeFormatter.ofPattern(patron, Idioma.actual())

    private fun patronLargo(): String = if (Idioma.codigoActual() == Idioma.INGLES) "EEEE, MMMM d" else "EEEE d 'de' MMMM"

    /** "2026-10-24T19:00" -> "sáb 24 oct · 19:00" */
    fun fechaHora(iso: String): String = try {
        val f = LocalDateTime.parse(iso)
        "${f.format(formato("EEE d MMM"))} · ${f.format(formato("HH:mm"))}"
    } catch (e: Exception) { iso }

    /** "2026-10-24" -> "sábado 24 de octubre" / "Saturday, October 24" */
    fun fechaLarga(iso: String): String = try {
        LocalDate.parse(iso.take(10)).format(formato(patronLargo()))
    } catch (e: Exception) { iso }

    /** "2026-10-24" -> "sáb 24 oct" */
    fun fechaCorta(iso: String): String = try {
        LocalDate.parse(iso.take(10)).format(formato("EEE d MMM"))
    } catch (e: Exception) { iso }

    fun soloHora(iso: String): String = try { LocalDateTime.parse(iso).format(formato("HH:mm")) } catch (e: Exception) { iso }

    /** Hora del backend "10:00:00" o "10:00" -> "10:00". */
    fun hora(texto: String): String = texto.take(5)

    /** Valida fecha AAAA-MM-DD. */
    fun esFechaValida(texto: String): Boolean = try { LocalDate.parse(texto); true } catch (e: Exception) { false }

    /** Valida hora HH:MM. */
    fun esHoraValida(texto: String): Boolean = Regex("([01]\\d|2[0-3]):[0-5]\\d").matches(texto)
}
