package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.ui.res.pluralStringResource
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.data.model.EstadosApertura
import com.arzobispado.redpatrimonial.data.model.EstadosSalida
import com.arzobispado.redpatrimonial.data.model.NodoPatrimonial
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.AvisoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.viewmodel.SalidaViewModel
import com.arzobispado.redpatrimonial.data.model.Roles

/**
 * Panel del encargado de templo: el "nodo autónomo" del anexo.
 * Cambia el estado en tiempo real y accede a horarios, eventos, avisos, solicitudes y ficha.
 */
@Composable
fun PanelEncargadoScreen(
    navController: NavHostController,
    authVM: AuthViewModel,
    nodoVM: NodoViewModel,
    salidaVM: SalidaViewModel,
    avisoVM: AvisoViewModel
) {
    val usuario by authVM.usuario.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val solicitudes by salidaVM.salidas.collectAsState()
    val avisos by avisoVM.avisos.collectAsState()
    val idNodo = usuario?.idNodoAsignado
    val nodo = nodos.firstOrNull { it.idNodo == idNodo }
    LaunchedEffect(idNodo) { idNodo?.let { salidaVM.cargarDeNodo(it) } }

    val pendientes = solicitudes.count { it.estadoSalida == EstadosSalida.PENDIENTE }
    val misAvisos = avisos.filter { it.idNodo == idNodo }

    Pantalla(titulo = stringResource(R.string.encargado_titulo), subtitulo = stringResource(R.string.encargado_subtitulo, usuario?.nombreCompleto.orEmpty()), viewModels = listOf(nodoVM, salidaVM, avisoVM, authVM)) {
        if (nodo == null) {
            MensajeVacio(
                if (idNodo == null) stringResource(R.string.encargado_sin_templo)
                else stringResource(R.string.encargado_cargando),
                Icons.Default.Church
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { TarjetaEstado(nodo) { nodoVM.cambiarEstado(nodo.idNodo, it) } }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Indicador("$pendientes", stringResource(R.string.encargado_solicitudes_pendientes), Modifier.weight(1f))
                        Indicador("${misAvisos.size}", stringResource(R.string.admin_avisos), Modifier.weight(1f))
                        Indicador("${nodo.horariosExcepcionales.size}", stringResource(R.string.encargado_horarios_especiales), Modifier.weight(1f))
                    }
                }
                item { TituloSeccion(stringResource(R.string.encargado_gestion)) }
                item { Accion(Icons.Default.Schedule, stringResource(R.string.ficha_horarios_excepcionales), stringResource(R.string.encargado_horarios_det)) { navController.navigate(AppScreens.HorarioExcepcional.route) } }
                item { Accion(Icons.Default.Event, stringResource(R.string.encargado_publicar_evento), stringResource(R.string.encargado_publicar_evento_det)) { navController.navigate(AppScreens.PublicarEvento.route) } }
                item { Accion(Icons.Default.Campaign, stringResource(R.string.publicar_aviso_titulo), stringResource(R.string.encargado_aviso_det)) { navController.navigate(AppScreens.PublicarAviso.route) } }
                item { Accion(Icons.Default.Groups, stringResource(R.string.encargado_solicitudes), pluralStringResource(R.plurals.pendientes_confirmar, pendientes, pendientes)) { navController.navigate(AppScreens.Solicitudes.route) } }
                item { Accion(Icons.Default.Edit, stringResource(R.string.encargado_editar_ficha), stringResource(R.string.encargado_editar_ficha_det)) { navController.navigate(AppScreens.EditarFicha.route) } }
                item { Accion(Icons.Default.Visibility, stringResource(R.string.encargado_ver_ficha), stringResource(R.string.encargado_ver_ficha_det)) { navController.navigate(AppScreens.Detail.createRoute(nodo.idNodo)) } }

                if (misAvisos.isNotEmpty()) {
                    item { TituloSeccion(stringResource(R.string.encargado_mis_avisos)) }
                    items(misAvisos, key = { it.idAviso }) { a ->
                        TarjetaAviso(a, onTemplo = {}) {
                            TextButton(onClick = { avisoVM.retirar(a) }) { Text(stringResource(R.string.avisos_retirar), color = Paleta.Rojo) }
                        }
                    }
                }
            }
        }
    }
}

/** Cambio de estado en tiempo real (CU04/CU11). */
@Composable
private fun TarjetaEstado(nodo: NodoPatrimonial, onCambiar: (String) -> Unit) {
    Tarjeta {
        Text(nodo.nombreOficial, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Paleta.Texto)
        Text("${nodo.direccion}, ${nodo.comuna}", fontSize = 12.sp, color = Paleta.TextoSuave)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.encargado_estado_ahora), fontSize = 13.sp, color = Paleta.TextoMedio)
            EtiquetaEstado(nodo.estadoActual)
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.encargado_cambiar_estado), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Paleta.TextoSuave)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EstadosApertura.TODOS.forEach { e ->
                val activo = nodo.estadoOperativo == e
                Button(
                    onClick = { onCambiar(e) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activo) colorEstado(e) else Color.White,
                        contentColor = if (activo) Color.White else colorEstado(e)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorEstado(e)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(nombreEstadoApertura(e), fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun Accion(icono: ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    Surface(color = Color.White, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = Paleta.Azul)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(detalle, fontSize = 12.sp, color = Paleta.TextoSuave)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Paleta.TextoSuave)
        }
    }
}
