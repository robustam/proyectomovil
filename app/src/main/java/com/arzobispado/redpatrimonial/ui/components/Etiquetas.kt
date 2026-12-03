package com.arzobispado.redpatrimonial.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.arzobispado.redpatrimonial.R
import com.arzobispado.redpatrimonial.data.model.CategoriasAviso
import com.arzobispado.redpatrimonial.data.model.EstadosApertura
import com.arzobispado.redpatrimonial.data.model.EstadosSalida
import com.arzobispado.redpatrimonial.data.model.Roles

/*
 * Nombres visibles de los códigos que envía el backend (TURISTA, ABIERTO, MISA, ...),
 * traducidos según el idioma de la app (res/values/strings.xml y res/values-en/strings.xml).
 * Si llega un código desconocido se muestra tal cual.
 */

@Composable
fun nombreRol(rol: String): String = when (rol) {
    Roles.TURISTA -> stringResource(R.string.rol_turista)
    Roles.PROFESOR -> stringResource(R.string.rol_profesor)
    Roles.GUIA -> stringResource(R.string.rol_guia)
    Roles.ENCARGADO -> stringResource(R.string.rol_encargado)
    Roles.ADMIN -> stringResource(R.string.rol_admin)
    else -> rol
}

@Composable
fun nombreEstadoApertura(estado: String): String = when (estado) {
    EstadosApertura.ABIERTO -> stringResource(R.string.estado_abierto)
    EstadosApertura.CERRADO -> stringResource(R.string.estado_cerrado)
    EstadosApertura.EN_CELEBRACION -> stringResource(R.string.estado_en_celebracion)
    else -> estado
}

@Composable
fun nombreEstadoSalida(estado: String): String = when (estado) {
    EstadosSalida.PENDIENTE -> stringResource(R.string.salida_pendiente)
    EstadosSalida.CONFIRMADA -> stringResource(R.string.salida_confirmada)
    EstadosSalida.RECHAZADA -> stringResource(R.string.salida_rechazada)
    EstadosSalida.FINALIZADA -> stringResource(R.string.salida_finalizada)
    EstadosSalida.SIN_GUIA -> stringResource(R.string.salida_sin_guia)
    EstadosSalida.ACEPTADA -> stringResource(R.string.salida_aceptada)
    EstadosSalida.REAGENDAR -> stringResource(R.string.salida_reagendar)
    else -> estado
}

@Composable
fun nombreCategoriaAviso(c: String): String = when (c) {
    CategoriasAviso.CIERRE_TEMPORAL -> stringResource(R.string.aviso_cierre_temporal)
    CategoriasAviso.APERTURA_ESPECIAL -> stringResource(R.string.aviso_apertura_especial)
    CategoriasAviso.CELEBRACION -> stringResource(R.string.aviso_celebracion)
    CategoriasAviso.HORARIOS -> stringResource(R.string.aviso_horarios)
    CategoriasAviso.CONSERVACION -> stringResource(R.string.aviso_conservacion)
    else -> c
}

@Composable
fun nombreTipoNodo(tipo: String): String = when (tipo) {
    "TEMPLO" -> stringResource(R.string.tipo_templo)
    "MUSEO" -> stringResource(R.string.tipo_museo)
    "COLEGIO" -> stringResource(R.string.tipo_colegio)
    "ARCHIVO" -> stringResource(R.string.tipo_archivo)
    else -> tipo
}

@Composable
fun nombreCategoriaEvento(c: String): String = when (c) {
    "MISA" -> stringResource(R.string.evento_misa)
    "CONCIERTO" -> stringResource(R.string.evento_concierto)
    "EXPOSICION" -> stringResource(R.string.evento_exposicion)
    "VISITA_GUIADA" -> stringResource(R.string.evento_visita_guiada)
    "TALLER" -> stringResource(R.string.evento_taller)
    else -> c
}

@Composable
fun nombreTipoRecurso(tipo: String): String = when (tipo) {
    "IMAGEN" -> stringResource(R.string.recurso_imagen)
    "AUDIO" -> stringResource(R.string.recurso_audio)
    "VIDEO" -> stringResource(R.string.recurso_video)
    else -> tipo
}

/** El backend calcula la dificultad en español ("Baja", "Media", "Alta (requiere transporte)"). */
@Composable
fun nombreDificultad(d: String): String = when {
    d.startsWith("Baja") -> stringResource(R.string.dificultad_baja)
    d.startsWith("Media") -> stringResource(R.string.dificultad_media)
    d.startsWith("Alta") -> stringResource(R.string.dificultad_alta)
    else -> d
}

/** 1 = lunes ... 7 = domingo */
@Composable
fun nombreDia(diaSemana: Int): String = when (diaSemana) {
    1 -> stringResource(R.string.dia_lunes)
    2 -> stringResource(R.string.dia_martes)
    3 -> stringResource(R.string.dia_miercoles)
    4 -> stringResource(R.string.dia_jueves)
    5 -> stringResource(R.string.dia_viernes)
    6 -> stringResource(R.string.dia_sabado)
    7 -> stringResource(R.string.dia_domingo)
    else -> "?"
}

/** "Hace 12 min", "Hace 3 h", "Recién". */
@Composable
fun textoHace(minutos: Long): String = when {
    minutos < 1 -> stringResource(R.string.hace_recien)
    minutos < 60 -> stringResource(R.string.hace_min, minutos)
    minutos < 60 * 24 -> stringResource(R.string.hace_horas, minutos / 60)
    else -> stringResource(R.string.hace_dias, minutos / (60 * 24))
}

/** "45 min" o "1 h 45 min". */
@Composable
fun textoDuracion(minutos: Int): String =
    if (minutos < 60) stringResource(R.string.duracion_min, minutos)
    else stringResource(R.string.duracion_h_min, minutos / 60, minutos % 60)

/** "1 persona" / "3 personas". */
@Composable
fun textoPersonas(cantidad: Int): String = pluralStringResource(R.plurals.personas, cantidad, cantidad)

/** Enfoques de ruta (se guardan en español en el backend; aquí se traducen para mostrar). */
object Enfoques {
    const val PERSONALIZADA = "Personalizada"
    const val APRENDIZAJE = "Ruta de aprendizaje"
    const val HISTORICO = "Histórico"
    const val COMUNITARIO = "Comunitario"
    const val PEDAGOGICO = "Pedagógico / Escolar"
    val PARA_CREAR = listOf(PERSONALIZADA, APRENDIZAJE, HISTORICO, COMUNITARIO)
}

@Composable
fun nombreEnfoque(e: String): String = when (e) {
    Enfoques.PERSONALIZADA -> stringResource(R.string.enfoque_personalizada)
    Enfoques.APRENDIZAJE -> stringResource(R.string.enfoque_aprendizaje)
    Enfoques.HISTORICO -> stringResource(R.string.enfoque_historico)
    Enfoques.COMUNITARIO -> stringResource(R.string.enfoque_comunitario)
    Enfoques.PEDAGOGICO -> stringResource(R.string.enfoque_pedagogico)
    else -> e
}

/** Estado de una inscripción a evento. */
@Composable
fun nombreEstadoInscripcion(e: String): String = when (e) {
    "CONFIRMADA" -> stringResource(R.string.inscripcion_confirmada)
    "CANCELADA" -> stringResource(R.string.inscripcion_cancelada)
    "ASISTIO" -> stringResource(R.string.inscripcion_asistio)
    else -> e
}

/** Estado de un bloque de disponibilidad del guía. */
@Composable
fun nombreEstadoBloque(e: String): String = when (e) {
    "DISPONIBLE" -> stringResource(R.string.bloque_disponible)
    "OCUPADO" -> stringResource(R.string.bloque_ocupado)
    else -> e
}
