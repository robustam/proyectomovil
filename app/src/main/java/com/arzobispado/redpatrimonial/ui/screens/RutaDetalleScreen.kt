package com.arzobispado.redpatrimonial.ui.screens

import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import com.arzobispado.redpatrimonial.data.model.NodoPatrimonial
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.viewmodel.RutaViewModel

/** Detalle de una ruta: paradas, tiempos y recorrido paso a paso (sin GPS). */
@Composable
fun RutaDetalleScreen(
    navController: NavHostController,
    rutaId: Long,
    authVM: AuthViewModel,
    rutaVM: RutaViewModel,
    nodoVM: NodoViewModel
) {
    LaunchedEffect(rutaId) { rutaVM.cargarDetalle(rutaId) }
    val ruta by rutaVM.seleccionada.collectAsState()
    val actual by rutaVM.paradaActual.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val usuario by authVM.usuario.collectAsState()

    Pantalla(titulo = ruta?.nombreRuta ?: stringResource(R.string.ruta_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(rutaVM)) {
        val r = ruta
        if (r == null || r.idRuta != rutaId) {
            MensajeVacio(stringResource(R.string.ruta_cargando))
        } else {
            // Nodos de la ruta para el mapa (si no están cargados se arman desde la parada)
            val nodosRuta = r.paradas.map { p ->
                nodos.firstOrNull { it.idNodo == p.idNodo }
                    ?: NodoPatrimonial(p.idNodo, p.nombreNodo, "", "", "TEMPLO", latitud = p.latitud, longitud = p.longitud)
            }
            val paradaEnCurso = r.paradas.getOrNull(actual)
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MapaEsquematico(
                    nodos = nodosRuta,
                    seleccionado = nodosRuta.getOrNull(actual.coerceAtLeast(0)),
                    onSeleccionar = { navController.navigate(AppScreens.Detail.createRoute(it.idNodo)) },
                    ruta = r.paradas.map { it.latitud to it.longitud },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
                Tarjeta {
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        Dato(stringResource(R.string.ruta_distancia), stringResource(R.string.ruta_km, r.distanciaKm))
                        Dato(stringResource(R.string.ruta_tiempo_total), textoDuracion(r.tiempoEstimadoMin))
                        Dato(stringResource(R.string.ruta_dificultad), nombreDificultad(r.nivelDificultad))
                    }
                    if (r.descripcion.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(r.descripcion, fontSize = 13.sp, color = Paleta.TextoMedio)
                    }
                }

                if (paradaEnCurso != null) {
                    Surface(color = Paleta.AzulSuave, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.ruta_en_curso, actual + 1, r.paradas.size), fontSize = 12.sp, color = Paleta.AzulTexto)
                            Text(paradaEnCurso.nombreNodo, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                            Text(stringResource(R.string.ruta_tiempo_sugerido, paradaEnCurso.tiempoSugeridoMin, paradaEnCurso.notasRecorrido), fontSize = 13.sp, color = Paleta.TextoMedio)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { rutaVM.siguienteParada() }, colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul)) {
                                    Text(if (actual == r.paradas.lastIndex) stringResource(R.string.ruta_finalizar) else stringResource(R.string.ruta_siguiente))
                                }
                                OutlinedButton(onClick = { rutaVM.terminarRecorrido() }) { Text(stringResource(R.string.ruta_salir)) }
                            }
                        }
                    }
                }

                TituloSeccion(stringResource(R.string.ruta_paradas))
                r.paradas.forEachIndexed { i, p ->
                    val estado = when {
                        actual < 0 -> 0
                        i < actual -> 1   // visitada
                        i == actual -> 2  // actual
                        else -> 0
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .background(
                                    when (estado) { 1 -> Paleta.Verde; 2 -> Paleta.Azul; else -> Paleta.TextoSuave },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (estado == 1) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.ruta_visitada), tint = Color.White, modifier = Modifier.size(16.dp))
                            else Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.nombreNodo, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                            Text(stringResource(R.string.ruta_min_visita, p.tiempoSugeridoMin) + if (p.notasRecorrido.isNotBlank()) " · ${p.notasRecorrido}" else "",
                                fontSize = 12.sp, color = Paleta.TextoSuave)
                        }
                        TextButton(onClick = { navController.navigate(AppScreens.Detail.createRoute(p.idNodo)) }) { Text(stringResource(R.string.ruta_ficha), fontSize = 12.sp) }
                    }
                }

                if (actual < 0) {
                    BotonPrincipal(stringResource(R.string.ruta_iniciar), onClick = { rutaVM.iniciarRecorrido() }, icono = Icons.Default.PlayArrow)
                    Text(stringResource(R.string.ruta_nota_gps),
                        fontSize = 11.sp, color = Paleta.TextoSuave)
                }
                if (usuario?.rol == Roles.PROFESOR) {
                    OutlinedButton(onClick = { navController.navigate(AppScreens.NuevaSalida.route) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.School, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ruta_planificar_salida))
                    }
                }
            }
        }
    }
}

@Composable
private fun Dato(titulo: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paleta.Texto)
        Text(titulo, fontSize = 11.sp, color = Paleta.TextoSuave)
    }
}
