package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.arzobispado.redpatrimonial.data.model.EstadosApertura
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.EventoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.viewmodel.RutaViewModel

/** CU03: ficha patrimonial con pestañas Historia / Horarios / Galería / Eventos. */
@Composable
fun DetailScreen(
    navController: NavHostController,
    nodoId: Long,
    authVM: AuthViewModel,
    nodoVM: NodoViewModel,
    eventoVM: EventoViewModel,
    rutaVM: RutaViewModel
) {
    LaunchedEffect(nodoId) {
        nodoVM.cargarDetalle(nodoId)
        eventoVM.cargarDeNodo(nodoId)
    }
    val nodo by nodoVM.seleccionado.collectAsState()
    val eventos by eventoVM.eventosNodo.collectAsState()
    val favoritos by nodoVM.favoritos.collectAsState()
    val borrador by rutaVM.borrador.collectAsState()
    val usuario by authVM.usuario.collectAsState()
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var dialogoInvitado by remember { mutableStateOf<Int?>(null) }

    Pantalla(titulo = stringResource(R.string.ficha_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(nodoVM, eventoVM)) {
        val n = nodo
        if (n == null || n.idNodo != nodoId) {
            MensajeVacio(stringResource(R.string.ficha_cargando))
        } else {
        val esFavorito = n.idNodo in favoritos
        val enRuta = borrador.any { it.idNodo == n.idNodo }

        Column(Modifier.verticalScroll(rememberScrollState())) {
            // Encabezado con la imagen principal
            Box(Modifier.fillMaxWidth().height(180.dp)) {
                RecursoSimulado(
                    titulo = n.recursos.firstOrNull { it.esPrincipal }?.titulo ?: stringResource(R.string.ficha_galeria_fotos),
                    tipo = "IMAGEN",
                    modifier = Modifier.fillMaxSize()
                )
                Row(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    FilledIconButton(
                        onClick = {
                            if (usuario == null) dialogoInvitado = R.string.ficha_login_favoritos
                            else nodoVM.alternarFavorito(n.idNodo)
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White)
                    ) {
                        Icon(if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.comun_favorito), tint = if (esFavorito) Paleta.Rojo else Paleta.TextoSuave)
                    }
                }
            }

            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Etiqueta(nombreTipoNodo(n.tipoNodo))
                    EtiquetaEstado(n.estadoActual)
                    if (n.estiloArquitectonico.isNotBlank()) Etiqueta(n.estiloArquitectonico, Paleta.AmbarSuave, Paleta.Ambar)
                }
                Spacer(Modifier.height(8.dp))
                Text(n.nombreOficial, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                Spacer(Modifier.height(4.dp))
                FilaDato(Icons.Default.LocationOn, "${n.direccion}, ${n.comuna}")
                if (n.decanato.isNotBlank()) FilaDato(Icons.Default.Church, n.decanato)
                n.anioConstruccion?.let { FilaDato(Icons.Default.HistoryEdu, stringResource(R.string.ficha_construccion, it)) }

                // Aviso si hoy tiene un horario especial
                n.horariosExcepcionales.firstOrNull()?.let { h ->
                    Spacer(Modifier.height(8.dp))
                    Surface(color = Paleta.MoradoSuave, shape = MaterialTheme.shapes.medium) {
                        Text(
                            stringResource(
                                R.string.ficha_horario_especial, Formatos.fechaCorta(h.fecha), Formatos.hora(h.horaInicio),
                                Formatos.hora(h.horaFin), nombreEstadoApertura(h.estadoApertura), h.motivo
                            ),
                            fontSize = 12.sp, color = Paleta.Morado, modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = pestana, containerColor = Color.White) {
                listOf(
                    stringResource(R.string.ficha_tab_historia), stringResource(R.string.ficha_tab_horarios),
                    stringResource(R.string.ficha_tab_galeria), stringResource(R.string.ficha_tab_eventos, eventos.size)
                ).forEachIndexed { i, t ->
                    Tab(selected = pestana == i, onClick = { pestana = i }, text = { Text(t, fontSize = 12.sp) })
                }
            }

            Column(Modifier.padding(16.dp)) {
                when (pestana) {
                    0 -> Text(n.resenaHistorica.ifBlank { stringResource(R.string.ficha_sin_resena) }, fontSize = 14.sp, color = Paleta.TextoMedio, lineHeight = 20.sp)
                    1 -> {
                        if (n.horariosRegulares.isEmpty()) Text(stringResource(R.string.ficha_sin_horario), color = Paleta.TextoSuave)
                        n.horariosRegulares.forEach { h ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(nombreDia(h.diaSemana), Modifier.weight(1f), color = Paleta.TextoMedio)
                                Text("${Formatos.hora(h.horaApertura)} - ${Formatos.hora(h.horaCierre)}", fontWeight = FontWeight.SemiBold, color = Paleta.Texto)
                            }
                        }
                        if (n.horariosExcepcionales.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            TituloSeccion(stringResource(R.string.ficha_horarios_excepcionales))
                            n.horariosExcepcionales.forEach { h ->
                                Text(stringResource(R.string.ficha_horario_item, Formatos.fechaLarga(h.fecha), Formatos.hora(h.horaInicio), Formatos.hora(h.horaFin), nombreEstadoApertura(h.estadoApertura), h.motivo),
                                    fontSize = 13.sp, color = Paleta.TextoMedio, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                    2 -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(n.recursos) { r ->
                                Column(Modifier.width(140.dp)) {
                                    RecursoSimulado(r.titulo, r.tipoRecurso, Modifier.fillMaxWidth().height(100.dp))
                                    if (r.tipoRecurso == "AUDIO") {
                                        Text("${nombreTipoRecurso(r.tipoRecurso)} · ${textoDuracion((r.duracionSegundos ?: 0) / 60)}", fontSize = 11.sp, color = Paleta.TextoSuave)
                                    }
                                }
                            }
                        }
                        if (n.recursos.isEmpty()) Text(stringResource(R.string.ficha_sin_recursos), color = Paleta.TextoSuave)
                    }
                    else -> {
                        if (eventos.isEmpty()) Text(stringResource(R.string.ficha_sin_eventos), color = Paleta.TextoSuave)
                        eventos.forEach { e ->
                            Tarjeta(Modifier.padding(vertical = 4.dp)) {
                                Text(e.titulo, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                                Text("${nombreCategoriaEvento(e.categoria)} · ${Formatos.fechaHora(e.fechaInicio)}", fontSize = 12.sp, color = Paleta.TextoSuave)
                            }
                        }
                        if (eventos.isNotEmpty()) {
                            TextButton(onClick = { navController.navigate(AppScreens.EventList.route) }) { Text(stringResource(R.string.ficha_ir_agenda)) }
                        }
                    }
                }
            }

            // Acciones
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonPrincipal(
                    texto = if (enRuta) stringResource(R.string.ficha_quitar_ruta) else stringResource(R.string.ficha_agregar_ruta),
                    icono = Icons.Default.AddLocationAlt,
                    onClick = { rutaVM.alternarParada(n) }
                )
                if (borrador.isNotEmpty()) {
                    OutlinedButton(onClick = { navController.navigate(AppScreens.CrearRuta.route) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ficha_ver_mi_ruta, borrador.size))
                    }
                }
                if (usuario?.rol == Roles.PROFESOR) {
                    OutlinedButton(onClick = { navController.navigate(AppScreens.NuevaSalida.route) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.School, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ficha_agendar_visita))
                    }
                }
            }
        }
        }
    }

    dialogoInvitado?.let { idTexto ->
        DialogoInvitado(stringResource(idTexto), onIniciarSesion = {
            dialogoInvitado = null
            navController.navigate(AppScreens.Login.route)
        }, onCerrar = { dialogoInvitado = null })
    }
}
