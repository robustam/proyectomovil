package com.arzobispado.redpatrimonial.ui.screens

import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.RutaViewModel
import com.arzobispado.redpatrimonial.viewmodel.SalidaViewModel
import com.arzobispado.redpatrimonial.data.model.Roles

/**
 * CU07 + CU08: asistente de 3 pasos para planificar una salida pedagógica.
 * Paso 1: curso y fecha · Paso 2: ruta y objetivos · Paso 3: guía y envío.
 */
@Composable
fun NuevaSalidaScreen(navController: NavHostController, authVM: AuthViewModel, salidaVM: SalidaViewModel, rutaVM: RutaViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val paso by salidaVM.paso.collectAsState()
    val f by salidaVM.formulario.collectAsState()
    val objetivos by salidaVM.objetivos.collectAsState()
    val guias by salidaVM.guias.collectAsState()
    val rutas by rutaVM.rutas.collectAsState()
    var iniciado by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!iniciado) {
            salidaVM.iniciarFormulario()
            rutaVM.cargar(usuario?.idUsuario)
            iniciado = true
        }
    }

    val titulos = listOf(
        stringResource(R.string.nueva_salida_paso1), stringResource(R.string.nueva_salida_paso2), stringResource(R.string.nueva_salida_paso3)
    )

    Pantalla(
        titulo = stringResource(R.string.nueva_salida_titulo),
        subtitulo = stringResource(R.string.nueva_salida_paso_de, paso, 3, titulos[paso - 1]),
        onVolver = { if (paso > 1) salidaVM.pasoAnterior() else navController.popBackStack() },
        viewModels = listOf(salidaVM)
    ) {
        LinearProgressIndicator(progress = { paso / 3f }, modifier = Modifier.fillMaxWidth(), color = Paleta.Azul)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (paso) {
                1 -> {
                    TituloSeccion(stringResource(R.string.nueva_salida_institucion))
                    CampoFormulario(f.colegio, { salidaVM.actualizar(f.copy(colegio = it)) }, stringResource(R.string.nueva_salida_colegio), icono = Icons.Default.School)
                    CampoFormulario(f.curso, { salidaVM.actualizar(f.copy(curso = it)) }, stringResource(R.string.nueva_salida_curso), icono = Icons.Default.Groups)
                    CampoFormulario(f.cantidadAlumnos, { salidaVM.actualizar(f.copy(cantidadAlumnos = it.filter(Char::isDigit))) },
                        stringResource(R.string.nueva_salida_cantidad), icono = Icons.Default.Person, teclado = KeyboardType.Number)
                    TituloSeccion(stringResource(R.string.nueva_salida_fecha_hora))
                    CampoFormulario(f.fecha, { salidaVM.actualizar(f.copy(fecha = it)) }, stringResource(R.string.campo_fecha), icono = Icons.Default.CalendarMonth,
                        ayuda = stringResource(R.string.campo_formato_fecha_ayuda, if (Formatos.esFechaValida(f.fecha)) Formatos.fechaLarga(f.fecha) else stringResource(R.string.campo_fecha_no_valida)))
                    CampoFormulario(f.hora, { salidaVM.actualizar(f.copy(hora = it)) }, stringResource(R.string.campo_hora_inicio), icono = Icons.Default.Schedule, ayuda = stringResource(R.string.campo_formato_hora))
                }
                2 -> {
                    TituloSeccion(stringResource(R.string.nueva_salida_ruta))
                    rutas.forEach { r ->
                        val elegida = f.idRuta == r.idRuta
                        OutlinedCard(
                            onClick = { salidaVM.actualizar(f.copy(idRuta = r.idRuta)) },
                            border = BorderStroke(if (elegida) 2.dp else 1.dp, if (elegida) Paleta.Azul else Paleta.Borde),
                            colors = CardDefaults.outlinedCardColors(containerColor = if (elegida) Paleta.AzulMuySuave else Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = elegida, onClick = { salidaVM.actualizar(f.copy(idRuta = r.idRuta)) })
                                Column(Modifier.weight(1f)) {
                                    Text(r.nombreRuta, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(stringResource(R.string.nueva_salida_ruta_info, r.paradas.size, textoDuracion(r.tiempoEstimadoMin), nombreEnfoque(r.enfoque)), fontSize = 12.sp, color = Paleta.TextoSuave)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { navController.navigate(AppScreens.CrearRuta.route) }) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.nueva_salida_crear_ruta))
                    }
                    TituloSeccion(stringResource(R.string.nueva_salida_objetivos))
                    objetivos.forEach { o ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = o.idObjetivo in f.objetivos, onCheckedChange = { salidaVM.alternarObjetivo(o.idObjetivo) })
                            Column {
                                Text("${o.codigoCurricular} - ${o.descripcion}", fontSize = 14.sp)
                                Text(o.asignatura, fontSize = 11.sp, color = Paleta.TextoSuave)
                            }
                        }
                    }
                    Text(stringResource(R.string.nueva_salida_codigos), fontSize = 11.sp, color = Paleta.TextoSuave)
                }
                else -> {
                    val ruta = rutas.firstOrNull { it.idRuta == f.idRuta }
                    Tarjeta {
                        Text(stringResource(R.string.nueva_salida_resumen), fontWeight = FontWeight.Bold)
                        FilaDato(Icons.Default.CalendarMonth, stringResource(R.string.salidas_fecha_hora, Formatos.fechaLarga(f.fecha), f.hora))
                        FilaDato(Icons.Default.Groups, stringResource(R.string.nueva_salida_grupo, f.colegio, f.curso, f.cantidadAlumnos.toIntOrNull() ?: 0))
                        FilaDato(Icons.Default.Explore, "${ruta?.nombreRuta ?: "-"} · ${textoDuracion(ruta?.tiempoEstimadoMin ?: 0)}")
                    }
                    TituloSeccion(stringResource(R.string.nueva_salida_guia))
                    guias.forEach { g ->
                        val elegido = f.idGuia == g.idGuia
                        OutlinedCard(
                            onClick = { salidaVM.actualizar(f.copy(idGuia = g.idGuia)) },
                            border = BorderStroke(if (elegido) 2.dp else 1.dp, if (elegido) Paleta.Azul else Paleta.Borde),
                            colors = CardDefaults.outlinedCardColors(containerColor = if (elegido) Paleta.AzulMuySuave else Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = elegido, onClick = { salidaVM.actualizar(f.copy(idGuia = g.idGuia)) })
                                Column(Modifier.weight(1f)) {
                                    Text(g.nombre, fontWeight = FontWeight.Bold)
                                    Text("${g.especialidad} · ${g.calificacion} ★ · ${g.idiomas}", fontSize = 12.sp, color = Paleta.TextoSuave)
                                }
                                if (g.disponibleEnFecha) Etiqueta(stringResource(R.string.nueva_salida_disponible), Paleta.VerdeSuave, Paleta.Verde)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = f.idGuia == null, onClick = { salidaVM.actualizar(f.copy(idGuia = null)) })
                        Text(stringResource(R.string.nueva_salida_sin_guia))
                    }
                    CampoFormulario(f.notasGuia, { salidaVM.actualizar(f.copy(notasGuia = it)) },
                        stringResource(R.string.nueva_salida_notas), ayuda = stringResource(R.string.nueva_salida_notas_ayuda), lineas = 3)
                }
            }
        }

        // Botones de navegación del asistente
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (paso > 1) {
                OutlinedButton(onClick = { salidaVM.pasoAnterior() }, modifier = Modifier.weight(1f).height(50.dp)) { Text(stringResource(R.string.comun_atras)) }
            }
            if (paso < 3) {
                BotonPrincipal(
                    texto = if (paso == 1) stringResource(R.string.nueva_salida_sig_ruta) else stringResource(R.string.nueva_salida_sig_guia),
                    onClick = { salidaVM.siguientePaso() },
                    modifier = Modifier.weight(1f)
                )
            } else {
                BotonPrincipal(
                    texto = stringResource(R.string.nueva_salida_enviar),
                    icono = Icons.AutoMirrored.Filled.Send,
                    onClick = { usuario?.let { u -> salidaVM.enviar(u) { navController.popBackStack() } } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
