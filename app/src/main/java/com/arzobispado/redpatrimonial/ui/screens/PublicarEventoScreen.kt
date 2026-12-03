package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.EventoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import java.time.LocalDate
import com.arzobispado.redpatrimonial.data.model.Roles

/** CU12: el encargado publica un evento cultural o litúrgico en su templo. */
@Composable
fun PublicarEventoScreen(navController: NavHostController, authVM: AuthViewModel, nodoVM: NodoViewModel, eventoVM: EventoViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val eventosNodo by eventoVM.eventosNodo.collectAsState()
    val nodo = nodos.firstOrNull { it.idNodo == usuario?.idNodoAsignado }
    LaunchedEffect(nodo?.idNodo) { nodo?.let { eventoVM.cargarDeNodo(it.idNodo) } }

    // Las categorías vienen de ms-eventos (GET /api/categorias-evento)
    val categorias by eventoVM.categorias.collectAsState()
    LaunchedEffect(Unit) { eventoVM.cargarCategorias() }
    var categoria by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(categorias) { if (categoria.isBlank()) categoria = categorias.firstOrNull().orEmpty() }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(3).toString()) }
    var inicio by rememberSaveable { mutableStateOf("19:00") }
    var fin by rememberSaveable { mutableStateOf("20:30") }
    var requiereInscripcion by rememberSaveable { mutableStateOf(true) }
    var cupo by rememberSaveable { mutableStateOf("50") }

    Pantalla(titulo = stringResource(R.string.publicar_evento_titulo), subtitulo = nodo?.nombreOficial, onVolver = { navController.popBackStack() }, viewModels = listOf(eventoVM)) {
        if (nodo == null || usuario == null) {
            MensajeVacio(stringResource(R.string.comun_sin_templo))
        } else {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.publicar_evento_categoria), fontSize = 12.sp, color = Paleta.TextoSuave)
                SelectorOpciones(categorias, categoria, { nombreCategoriaEvento(it) }, { categoria = it })
                CampoFormulario(titulo, { titulo = it }, stringResource(R.string.publicar_evento_campo_titulo), icono = Icons.Default.Event)
                CampoFormulario(descripcion, { descripcion = it }, stringResource(R.string.publicar_evento_descripcion), lineas = 3)
                CampoFormulario(fecha, { fecha = it }, stringResource(R.string.campo_fecha), icono = Icons.Default.CalendarMonth,
                    ayuda = if (Formatos.esFechaValida(fecha)) Formatos.fechaLarga(fecha) else stringResource(R.string.campo_formato_fecha))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoFormulario(inicio, { inicio = it }, stringResource(R.string.publicar_evento_inicio), Modifier.weight(1f))
                    CampoFormulario(fin, { fin = it }, stringResource(R.string.publicar_evento_fin), Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.publicar_evento_requiere), modifier = Modifier.weight(1f))
                    Switch(checked = requiereInscripcion, onCheckedChange = { requiereInscripcion = it })
                }
                if (requiereInscripcion) {
                    CampoFormulario(cupo, { cupo = it.filter(Char::isDigit) }, stringResource(R.string.publicar_evento_cupo), teclado = KeyboardType.Number)
                }
                BotonPrincipal(stringResource(R.string.publicar_evento_titulo), icono = Icons.Default.Campaign, onClick = {
                    eventoVM.publicar(nodo, usuario!!, categoria, titulo, descripcion, fecha, inicio, fin,
                        if (requiereInscripcion) cupo else "0", requiereInscripcion) {
                        titulo = ""
                        descripcion = ""
                    }
                })

                TituloSeccion(stringResource(R.string.publicar_evento_proximos, eventosNodo.size), Modifier.padding(top = 8.dp))
                eventosNodo.forEach { e ->
                    Tarjeta {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.titulo, fontWeight = FontWeight.Bold)
                                Text("${nombreCategoriaEvento(e.categoria)} · ${Formatos.fechaHora(e.fechaInicio)}", fontSize = 12.sp, color = Paleta.TextoSuave)
                                if (e.estado == "CANCELADO") Text(stringResource(R.string.eventos_cancelado), color = Paleta.Rojo, fontSize = 12.sp)
                            }
                            if (e.estado != "CANCELADO") {
                                TextButton(onClick = { eventoVM.cancelarEvento(e) }) { Text(stringResource(R.string.comun_cancelar), color = Paleta.Rojo) }
                            }
                        }
                    }
                }
            }
        }
    }
}
