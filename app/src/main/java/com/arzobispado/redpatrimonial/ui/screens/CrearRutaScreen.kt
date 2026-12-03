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
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.viewmodel.RutaViewModel

/**
 * CU06 / CU09: trazar una ruta personalizada (o ruta de aprendizaje para profesores)
 * con cálculo dinámico de distancia y tiempo estimado.
 */
@Composable
fun CrearRutaScreen(navController: NavHostController, authVM: AuthViewModel, rutaVM: RutaViewModel, nodoVM: NodoViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val borrador by rutaVM.borrador.collectAsState()
    val calculo by rutaVM.calculo.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val esProfesor = usuario?.rol == Roles.PROFESOR
    var nombre by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var enfoque by rememberSaveable { mutableStateOf(if (esProfesor) Enfoques.APRENDIZAJE else Enfoques.PERSONALIZADA) }
    val enfoques = Enfoques.PARA_CREAR

    Pantalla(
        titulo = if (esProfesor) stringResource(R.string.crear_ruta_titulo_profesor) else stringResource(R.string.rutas_crear_mi_ruta),
        onVolver = { navController.popBackStack() },
        viewModels = listOf(rutaVM)
    ) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                CampoFormulario(nombre, { nombre = it }, stringResource(R.string.crear_ruta_nombre), icono = Icons.Default.Flag)
            }
            item {
                CampoFormulario(descripcion, { descripcion = it }, stringResource(R.string.crear_ruta_descripcion), lineas = 2)
            }
            item {
                SelectorOpciones(enfoques, enfoque, { nombreEnfoque(it) }, { enfoque = it })
            }

            // Resumen calculado en vivo
            item {
                Tarjeta {
                    Text(stringResource(R.string.crear_ruta_resumen), fontWeight = FontWeight.Bold, color = Paleta.Texto)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.crear_ruta_resumen_datos, borrador.size, calculo.distanciaKm, textoDuracion(calculo.minutosTotal)),
                        fontSize = 14.sp, color = Paleta.TextoMedio)
                    Text(stringResource(R.string.crear_ruta_traslados, textoDuracion(calculo.minutosTraslado), nombreDificultad(calculo.dificultad)),
                        fontSize = 12.sp, color = Paleta.TextoSuave)
                }
            }

            if (borrador.isNotEmpty()) item { TituloSeccion(stringResource(R.string.crear_ruta_orden)) }
            items(borrador.size) { i ->
                val p = borrador[i]
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", fontWeight = FontWeight.Bold, color = Paleta.Azul)
                        Spacer(Modifier.width(8.dp))
                        Text(p.nombreNodo, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        IconButton(onClick = { rutaVM.moverArriba(i) }, enabled = i > 0) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.comun_subir))
                        }
                        IconButton(onClick = { nodoVM.nodoPorId(p.idNodo)?.let { rutaVM.alternarParada(it) } }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.comun_quitar))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.crear_ruta_tiempo_visita), fontSize = 12.sp, color = Paleta.TextoSuave)
                        IconButton(onClick = { rutaVM.cambiarTiempo(p.idNodo, p.tiempoSugeridoMin - 5) }) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = stringResource(R.string.crear_ruta_menos_tiempo))
                        }
                        Text(textoDuracion(p.tiempoSugeridoMin), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { rutaVM.cambiarTiempo(p.idNodo, p.tiempoSugeridoMin + 5) }) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = stringResource(R.string.crear_ruta_mas_tiempo))
                        }
                    }
                }
            }

            item {
                BotonPrincipal(
                    texto = stringResource(R.string.crear_ruta_guardar),
                    icono = Icons.Default.Save,
                    onClick = {
                        rutaVM.guardarRuta(nombre, descripcion, enfoque, usuario) { ruta ->
                            navController.navigate(AppScreens.RutaDetalle.createRoute(ruta.idRuta)) {
                                popUpTo(AppScreens.CrearRuta.route) { inclusive = true }
                            }
                        }
                    }
                )
                if (usuario == null) Text(stringResource(R.string.crear_ruta_invitado),
                    fontSize = 11.sp, color = Paleta.TextoSuave)
            }

            item { TituloSeccion(stringResource(R.string.crear_ruta_agregar), Modifier.padding(top = 8.dp)) }
            items(nodos, key = { it.idNodo }) { nodo ->
                val elegido = borrador.any { it.idNodo == nodo.idNodo }
                TarjetaNodo(
                    nodo = nodo,
                    onClick = { rutaVM.alternarParada(nodo) },
                    extremoDerecho = { Checkbox(checked = elegido, onCheckedChange = { rutaVM.alternarParada(nodo) }) }
                )
            }
        }
    }
}
