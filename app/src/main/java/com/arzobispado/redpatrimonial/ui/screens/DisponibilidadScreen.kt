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
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.GuiaViewModel
import java.time.LocalDate
import com.arzobispado.redpatrimonial.data.model.Roles

/** CU16: el guía registra los bloques en que puede acompañar grupos. */
@Composable
fun DisponibilidadScreen(navController: NavHostController, guiaVM: GuiaViewModel) {
    val bloques by guiaVM.disponibilidad.collectAsState()
    var fecha by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var inicio by rememberSaveable { mutableStateOf("09:00") }
    var fin by rememberSaveable { mutableStateOf("13:00") }

    Pantalla(titulo = stringResource(R.string.disp_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(guiaVM)) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Tarjeta {
                    TituloSeccion(stringResource(R.string.disp_nuevo))
                    Spacer(Modifier.height(8.dp))
                    CampoFormulario(fecha, { fecha = it }, stringResource(R.string.campo_fecha), icono = Icons.Default.CalendarMonth,
                        ayuda = if (Formatos.esFechaValida(fecha)) Formatos.fechaLarga(fecha) else stringResource(R.string.campo_formato_fecha))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoFormulario(inicio, { inicio = it }, stringResource(R.string.disp_desde), Modifier.weight(1f))
                        CampoFormulario(fin, { fin = it }, stringResource(R.string.disp_hasta), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    BotonPrincipal(stringResource(R.string.disp_agregar), onClick = { guiaVM.agregarDisponibilidad(fecha, inicio, fin) {} }, icono = Icons.Default.Add)
                }
            }
            item { TituloSeccion(stringResource(R.string.disp_registrados, bloques.size)) }
            items(bloques, key = { it.idDisponibilidad }) { b ->
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EventAvailable, contentDescription = null, tint = Paleta.Verde)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(Formatos.fechaLarga(b.fecha), fontWeight = FontWeight.Bold)
                            Text("${Formatos.hora(b.horaInicio)} - ${Formatos.hora(b.horaFin)} · ${nombreEstadoBloque(b.estadoBloque)}", color = Paleta.TextoSuave)
                        }
                        IconButton(onClick = { guiaVM.eliminarDisponibilidad(b) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.comun_eliminar), tint = Paleta.TextoSuave)
                        }
                    }
                }
            }
            if (bloques.isEmpty()) item { MensajeVacio(stringResource(R.string.disp_vacio)) }
        }
    }
}
