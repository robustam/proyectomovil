package com.arzobispado.redpatrimonial.ui.screens

import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.data.model.Aviso
import com.arzobispado.redpatrimonial.data.model.CategoriasAviso
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.AvisoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel

/** CU14: avisos de la red en vivo (cierres, aperturas especiales, celebraciones…). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityAlertsScreen(
    navController: NavHostController,
    authVM: AuthViewModel,
    avisoVM: AvisoViewModel,
    nodoVM: NodoViewModel
) {
    val usuario by authVM.usuario.collectAsState()
    val avisos by avisoVM.avisosFiltrados.collectAsState()
    val categoria by avisoVM.categoria.collectAsState()
    var avisoAReportar by remember { mutableStateOf<Aviso?>(null) }
    val esEncargado = usuario?.rol == Roles.ENCARGADO
    LaunchedEffect(Unit) { avisoVM.cargar() }

    Pantalla(
        titulo = stringResource(R.string.avisos_titulo),
        subtitulo = stringResource(R.string.avisos_en_vivo),
        onVolver = if (navController.previousBackStackEntry != null) ({ navController.popBackStack() }) else null,
        viewModels = listOf(avisoVM),
        acciones = {
            IconButton(onClick = { avisoVM.cargar() }) { Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.comun_actualizar), tint = Color.White) }
        },
        fab = {
            if (esEncargado) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(AppScreens.PublicarAviso.route) },
                    containerColor = Paleta.Rojo,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Campaign, contentDescription = null) },
                    text = { Text(stringResource(R.string.avisos_publicar), fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterChip(selected = categoria == null, onClick = { avisoVM.filtrar(null) }, label = { Text(stringResource(R.string.comun_todos)) }) }
            items(CategoriasAviso.TODAS) { c ->
                FilterChip(
                    selected = categoria == c,
                    onClick = { avisoVM.filtrar(c) },
                    label = { Text("${CategoriasAviso.icono(c)} ${nombreCategoriaAviso(c)}") }
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(avisos, key = { it.idAviso }) { aviso ->
                val esMio = esEncargado && aviso.idNodo == usuario?.idNodoAsignado
                TarjetaAviso(
                    aviso = aviso,
                    onTemplo = { navController.navigate(AppScreens.Detail.createRoute(aviso.idNodo)) },
                    accion = {
                        when {
                            esMio -> TextButton(onClick = { avisoVM.retirar(aviso) }) { Text(stringResource(R.string.avisos_retirar), color = Paleta.Rojo) }
                            usuario != null -> TextButton(onClick = { avisoAReportar = aviso }) {
                                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(14.dp), tint = Paleta.TextoSuave)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.avisos_reportar), color = Paleta.TextoSuave, fontSize = 12.sp)
                            }
                        }
                    }
                )
            }
            if (avisos.isEmpty()) item { MensajeVacio(stringResource(R.string.avisos_vacio), Icons.Default.NotificationsNone) }
        }
    }

    avisoAReportar?.let { aviso ->
        val motivos = listOf(stringResource(R.string.avisos_motivo_incorrecta), stringResource(R.string.avisos_motivo_vencido), stringResource(R.string.avisos_motivo_inapropiado))
        var motivo by remember { mutableStateOf(motivos.first()) }
        AlertDialog(
            onDismissRequest = { avisoAReportar = null },
            title = { Text(stringResource(R.string.avisos_reportar_titulo)) },
            text = {
                Column {
                    Text(aviso.titulo, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    motivos.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = motivo == m, onClick = { motivo = m })
                            Text(m)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    usuario?.let { avisoVM.reportar(aviso, it, motivo) }
                    avisoAReportar = null
                }) { Text(stringResource(R.string.avisos_enviar_reporte)) }
            },
            dismissButton = { TextButton(onClick = { avisoAReportar = null }) { Text(stringResource(R.string.comun_cancelar)) } }
        )
    }
}

@Composable
fun TarjetaAviso(aviso: Aviso, onTemplo: () -> Unit, accion: @Composable () -> Unit = {}) {
    val (fondo, color) = when (aviso.categoria) {
        CategoriasAviso.CIERRE_TEMPORAL -> Paleta.RojoSuave to Paleta.RojoOscuro
        CategoriasAviso.APERTURA_ESPECIAL -> Paleta.VerdeSuave to Paleta.Verde
        CategoriasAviso.CELEBRACION -> Paleta.MoradoSuave to Paleta.Morado
        CategoriasAviso.CONSERVACION -> Paleta.AmbarSuave to Paleta.Ambar
        else -> Paleta.AzulSuave to Paleta.AzulTexto
    }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Etiqueta("${CategoriasAviso.icono(aviso.categoria)} ${nombreCategoriaAviso(aviso.categoria)}", fondo, color)
            Spacer(Modifier.weight(1f))
            Text(textoHace(aviso.haceMinutos), fontSize = 11.sp, color = Paleta.TextoSuave)
        }
        Spacer(Modifier.height(6.dp))
        Text(aviso.titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.Texto)
        TextButton(onClick = onTemplo, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.Default.Church, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(aviso.nombreNodo, fontSize = 12.sp)
        }
        Text(aviso.mensaje, fontSize = 13.sp, color = Paleta.TextoMedio)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.avisos_vigente_hasta, Formatos.fechaHora(aviso.fechaExpiracion)), fontSize = 11.sp, color = Paleta.TextoSuave, modifier = Modifier.weight(1f))
            accion()
        }
    }
}
