package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.data.model.EstadosApertura
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import java.time.LocalDate
import com.arzobispado.redpatrimonial.data.model.Roles

/** CU11: bloques horarios especiales (un templo cerrado que abre, un cierre por celebración…). */
@Composable
fun HorarioExcepcionalScreen(navController: NavHostController, authVM: AuthViewModel, nodoVM: NodoViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val nodo = nodos.firstOrNull { it.idNodo == usuario?.idNodoAsignado }
    var fecha by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var inicio by rememberSaveable { mutableStateOf("10:00") }
    var fin by rememberSaveable { mutableStateOf("13:00") }
    var estado by rememberSaveable { mutableStateOf(EstadosApertura.ABIERTO) }
    var motivo by rememberSaveable { mutableStateOf("") }

    Pantalla(titulo = stringResource(R.string.ficha_horarios_excepcionales), subtitulo = nodo?.nombreOficial, onVolver = { navController.popBackStack() }, viewModels = listOf(nodoVM)) {
        if (nodo == null) {
            MensajeVacio(stringResource(R.string.comun_sin_templo))
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Tarjeta {
                        TituloSeccion(stringResource(R.string.horario_nuevo))
                        Spacer(Modifier.height(8.dp))
                        CampoFormulario(fecha, { fecha = it }, stringResource(R.string.campo_fecha), icono = Icons.Default.CalendarMonth,
                            ayuda = if (Formatos.esFechaValida(fecha)) Formatos.fechaLarga(fecha) else stringResource(R.string.campo_formato_fecha))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CampoFormulario(inicio, { inicio = it }, stringResource(R.string.disp_desde), Modifier.weight(1f))
                            CampoFormulario(fin, { fin = it }, stringResource(R.string.disp_hasta), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.horario_estado), fontSize = 12.sp, color = Paleta.TextoSuave)
                        SelectorOpciones(EstadosApertura.TODOS, estado, { nombreEstadoApertura(it) }, { estado = it })
                        Spacer(Modifier.height(6.dp))
                        CampoFormulario(motivo, { motivo = it }, stringResource(R.string.horario_motivo))
                        Spacer(Modifier.height(10.dp))
                        BotonPrincipal(stringResource(R.string.horario_publicar), icono = Icons.Default.Save, onClick = {
                            nodoVM.agregarHorario(nodo.idNodo, fecha, inicio, fin, estado, motivo) { motivo = "" }
                        })
                    }
                }
                item { TituloSeccion(stringResource(R.string.horario_proximos)) }
                items(nodo.horariosExcepcionales, key = { it.idHorarioExc }) { h ->
                    Tarjeta {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(Formatos.fechaLarga(h.fecha), fontWeight = FontWeight.Bold)
                                Text("${Formatos.hora(h.horaInicio)} - ${Formatos.hora(h.horaFin)} · ${nombreEstadoApertura(h.estadoApertura)}", fontSize = 13.sp, color = Paleta.TextoMedio)
                                if (h.motivo.isNotBlank()) Text(h.motivo, fontSize = 12.sp, color = Paleta.TextoSuave)
                            }
                            IconButton(onClick = { nodoVM.eliminarHorario(nodo.idNodo, h.idHorarioExc) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.comun_eliminar), tint = Paleta.TextoSuave)
                            }
                        }
                    }
                }
                if (nodo.horariosExcepcionales.isEmpty()) item { MensajeVacio(stringResource(R.string.horario_vacio)) }
            }
        }
    }
}
