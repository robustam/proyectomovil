package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.data.model.CategoriasAviso
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.AvisoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.data.model.Roles

/** CU14: publicar un aviso que se ve de inmediato en toda la red (modelo tipo SoSafe). */
@Composable
fun PublicarAvisoScreen(navController: NavHostController, authVM: AuthViewModel, nodoVM: NodoViewModel, avisoVM: AvisoViewModel) {
    val usuario by authVM.usuario.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val nodo = nodos.firstOrNull { it.idNodo == usuario?.idNodoAsignado }
    var categoria by rememberSaveable { mutableStateOf(CategoriasAviso.APERTURA_ESPECIAL) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var mensaje by rememberSaveable { mutableStateOf("") }
    val tituloEjemplo = stringResource(R.string.publicar_aviso_campo_titulo)
    val detalleEjemplo = stringResource(R.string.publicar_aviso_detalle_ejemplo)
    // Vigencia en horas
    val vigencias = listOf("3", "12", "24", "72", "168")
    var vigencia by rememberSaveable { mutableStateOf("24") }

    Pantalla(titulo = stringResource(R.string.publicar_aviso_titulo), subtitulo = nodo?.nombreOficial, onVolver = { navController.popBackStack() }, viewModels = listOf(avisoVM)) {
        if (nodo == null || usuario == null) {
            MensajeVacio(stringResource(R.string.comun_sin_templo))
        } else {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.publicar_aviso_categoria), fontSize = 12.sp, color = Paleta.TextoSuave)
                SelectorOpciones(CategoriasAviso.TODAS, categoria, { "${CategoriasAviso.icono(it)} ${nombreCategoriaAviso(it)}" }, { categoria = it })
                CampoFormulario(titulo, { titulo = it.take(100) }, tituloEjemplo, icono = Icons.Default.Title, ayuda = "${titulo.length}/100")
                CampoFormulario(mensaje, { mensaje = it }, stringResource(R.string.publicar_aviso_detalle), lineas = 4)
                Text(stringResource(R.string.publicar_aviso_expiracion), fontSize = 12.sp, color = Paleta.TextoSuave)
                SelectorOpciones(vigencias, vigencia, { if (it == "168") stringResource(R.string.publicar_aviso_semana) else stringResource(R.string.publicar_aviso_horas, it.toInt()) }, { vigencia = it })

                // Vista previa
                Text(stringResource(R.string.publicar_aviso_vista_previa), fontSize = 12.sp, color = Paleta.TextoSuave, modifier = Modifier.padding(top = 6.dp))
                TarjetaAviso(
                    aviso = com.arzobispado.redpatrimonial.data.model.Aviso(
                        0, nodo.idNodo, nodo.nombreOficial, usuario!!.idUsuario, categoria, CategoriasAviso.icono(categoria),
                        titulo.ifBlank { tituloEjemplo }, mensaje.ifBlank { detalleEjemplo },
                        java.time.LocalDateTime.now().toString(),
                        java.time.LocalDateTime.now().plusHours(vigencia.toLong()).toString(), 0, estado = "ACTIVO", vigente = true
                    ),
                    onTemplo = {}
                )

                BotonPrincipal(stringResource(R.string.publicar_aviso_publicar), icono = Icons.Default.Campaign, color = Paleta.Rojo, onClick = {
                    avisoVM.publicar(nodo, usuario!!, categoria, titulo, mensaje, vigencia.toInt()) { navController.popBackStack() }
                })
            }
        }
    }
}
