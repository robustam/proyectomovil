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
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.data.model.Roles

/**
 * CU13: modificar ficha y galería multimedia.
 * Los recursos se registran con un título y una dirección https:// (imagen, audioguía o video).
 */
@Composable
fun EditarFichaScreen(navController: NavHostController, authVM: AuthViewModel, nodoVM: NodoViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val nodo = nodos.firstOrNull { it.idNodo == usuario?.idNodoAsignado }

    var nombre by rememberSaveable(nodo?.idNodo) { mutableStateOf(nodo?.nombreOficial ?: "") }
    var direccion by rememberSaveable(nodo?.idNodo) { mutableStateOf(nodo?.direccion ?: "") }
    var resena by rememberSaveable(nodo?.idNodo) { mutableStateOf(nodo?.resenaHistorica ?: "") }
    var estilo by rememberSaveable(nodo?.idNodo) { mutableStateOf(nodo?.estiloArquitectonico ?: "") }
    var anio by rememberSaveable(nodo?.idNodo) { mutableStateOf(nodo?.anioConstruccion?.toString() ?: "") }
    var tipoRecurso by rememberSaveable { mutableStateOf("IMAGEN") }
    var tituloRecurso by rememberSaveable { mutableStateOf("") }
    var urlRecurso by rememberSaveable { mutableStateOf("") }

    Pantalla(titulo = stringResource(R.string.editar_titulo), subtitulo = nodo?.nombreOficial, onVolver = { navController.popBackStack() }, viewModels = listOf(nodoVM)) {
        if (nodo == null) {
            MensajeVacio(stringResource(R.string.comun_sin_templo))
        } else {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TituloSeccion(stringResource(R.string.editar_datos))
                CampoFormulario(nombre, { nombre = it }, stringResource(R.string.editar_nombre), icono = Icons.Default.Church)
                CampoFormulario(direccion, { direccion = it }, stringResource(R.string.editar_direccion), icono = Icons.Default.LocationOn)
                CampoFormulario(estilo, { estilo = it }, stringResource(R.string.editar_estilo))
                CampoFormulario(anio, { anio = it.filter(Char::isDigit).take(4) }, stringResource(R.string.editar_anio), teclado = KeyboardType.Number)
                CampoFormulario(resena, { resena = it }, stringResource(R.string.editar_resena), lineas = 5)
                BotonPrincipal(stringResource(R.string.editar_guardar), icono = Icons.Default.Save, onClick = {
                    if (nombre.isBlank() || direccion.isBlank()) {
                        nodoVM.actualizarFicha(nodo, nodo.nombreOficial, nodo.direccion, resena, estilo, anio.toIntOrNull()) {}
                    } else {
                        nodoVM.actualizarFicha(nodo, nombre.trim(), direccion.trim(), resena.trim(), estilo.trim(), anio.toIntOrNull()) {}
                    }
                })

                TituloSeccion(stringResource(R.string.editar_galeria, nodo.recursos.size), Modifier.padding(top = 8.dp))
                nodo.recursos.forEach { r ->
                    Tarjeta {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RecursoSimulado("", r.tipoRecurso, Modifier.size(56.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.titulo, fontWeight = FontWeight.Bold)
                                Text(nombreTipoRecurso(r.tipoRecurso) + if (r.esPrincipal) " · ${stringResource(R.string.editar_principal)}" else "", fontSize = 12.sp, color = Paleta.TextoSuave)
                            }
                            IconButton(onClick = { nodoVM.eliminarRecurso(nodo.idNodo, r.idRecurso) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.comun_eliminar), tint = Paleta.TextoSuave)
                            }
                        }
                    }
                }
                Tarjeta {
                    Text(stringResource(R.string.editar_agregar_recurso), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SelectorOpciones(listOf("IMAGEN", "AUDIO", "VIDEO"), tipoRecurso, { nombreTipoRecurso(it) }, { tipoRecurso = it })
                    Spacer(Modifier.height(6.dp))
                    CampoFormulario(tituloRecurso, { tituloRecurso = it }, stringResource(R.string.editar_titulo_recurso))
                    CampoFormulario(urlRecurso, { urlRecurso = it }, stringResource(R.string.editar_url), ayuda = stringResource(R.string.editar_url_ayuda))
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            if (tituloRecurso.isNotBlank()) {
                                nodoVM.agregarRecurso(nodo.idNodo, tipoRecurso, tituloRecurso.trim(), urlRecurso.trim())
                                tituloRecurso = ""
                                urlRecurso = ""
                            }
                        },
                        enabled = tituloRecurso.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.editar_agregar_galeria))
                    }
                }
            }
        }
    }
}
