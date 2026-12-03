package com.arzobispado.redpatrimonial.ui.screens

import com.arzobispado.redpatrimonial.ui.components.nombreEstadoInscripcion
import com.arzobispado.redpatrimonial.ui.components.nombreRol
import com.arzobispado.redpatrimonial.ui.components.SelectorIdioma
import android.net.Uri
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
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
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.data.remote.ApiConfig
import com.arzobispado.redpatrimonial.data.repository.EstadoConexion
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel
import com.arzobispado.redpatrimonial.viewmodel.EventoViewModel
import com.arzobispado.redpatrimonial.viewmodel.NodoViewModel
import com.arzobispado.redpatrimonial.viewmodel.RutaViewModel

/** Perfil: entradas QR, rutas guardadas, favoritos y cierre de sesión. */
@Composable
fun PerfilScreen(
    navController: NavHostController,
    authVM: AuthViewModel,
    eventoVM: EventoViewModel,
    rutaVM: RutaViewModel,
    nodoVM: NodoViewModel
) {
    val usuario by authVM.usuario.collectAsState()
    val entradas by eventoVM.misInscripciones.collectAsState()
    val rutas by rutaVM.rutas.collectAsState()
    val favoritos by nodoVM.favoritos.collectAsState()
    val nodos by nodoVM.nodos.collectAsState()
    val enLinea by EstadoConexion.enLinea.collectAsState()

    LaunchedEffect(usuario?.idUsuario) {
        usuario?.let {
            eventoVM.cargarInscripciones(it.idUsuario)
            rutaVM.cargar(it.idUsuario)
        }
    }

    Pantalla(titulo = stringResource(R.string.perfil_titulo), viewModels = listOf(eventoVM, authVM)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val u = usuario
            if (u == null) {
                Tarjeta {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Paleta.TextoSuave, modifier = Modifier.size(56.dp))
                    Text(stringResource(R.string.perfil_invitado), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(stringResource(R.string.perfil_invitado_detalle), fontSize = 13.sp, color = Paleta.TextoSuave)
                    Spacer(Modifier.height(12.dp))
                    BotonPrincipal(stringResource(R.string.comun_iniciar_sesion), onClick = { navController.navigate(AppScreens.Login.route) })
                    TextButton(onClick = { navController.navigate(AppScreens.Register.route) }) { Text(stringResource(R.string.perfil_crear_cuenta)) }
                }
            } else {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .background(Paleta.AzulSuave, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(u.nombreCompleto.take(1).uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Paleta.Azul)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(u.nombreCompleto, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Paleta.Texto)
                            Text(u.email, fontSize = 13.sp, color = Paleta.TextoSuave)
                            Spacer(Modifier.height(4.dp))
                            Etiqueta(nombreRol(u.rol))
                        }
                    }
                }

                // Accesos según el rol
                when (u.rol) {
                    Roles.PROFESOR -> OpcionPerfil(Icons.Default.School, stringResource(R.string.perfil_mis_salidas)) { navController.navigate(AppScreens.Salidas.route) }
                    Roles.GUIA -> OpcionPerfil(Icons.Default.Badge, stringResource(R.string.perfil_panel_guia)) { navController.navigate(AppScreens.PanelGuia.route) }
                    Roles.ENCARGADO -> OpcionPerfil(Icons.Default.Church, stringResource(R.string.perfil_gestionar_templo)) { navController.navigate(AppScreens.PanelEncargado.route) }
                    Roles.ADMIN -> OpcionPerfil(Icons.Default.Dashboard, stringResource(R.string.perfil_panel_admin)) { navController.navigate(AppScreens.PanelAdmin.route) }
                }

                OpcionPerfil(Icons.Default.Explore, stringResource(R.string.perfil_mis_rutas, rutas.count { it.personalizada })) {
                    navController.navigate(AppScreens.RoutePlanner.route)
                }

                TituloSeccion(stringResource(R.string.perfil_mis_entradas, entradas.count { it.estadoAsistencia == "CONFIRMADA" }))
                if (entradas.isEmpty()) Text(stringResource(R.string.perfil_sin_entradas), fontSize = 13.sp, color = Paleta.TextoSuave)
                entradas.forEach { e ->
                    Tarjeta(Modifier.clickable {
                        eventoVM.verTicket(e)
                        navController.navigate(AppScreens.Ticket.route)
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCode, contentDescription = null, tint = Paleta.Azul)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.tituloEvento, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${Formatos.fechaHora(e.fechaEvento)} · ${e.codigoQr}", fontSize = 12.sp, color = Paleta.TextoSuave)
                            }
                            Etiqueta(nombreEstadoInscripcion(e.estadoAsistencia),
                                if (e.estadoAsistencia == "CONFIRMADA") Paleta.VerdeSuave else Paleta.Borde,
                                if (e.estadoAsistencia == "CONFIRMADA") Paleta.Verde else Paleta.TextoMedio)
                        }
                    }
                }

                TituloSeccion(stringResource(R.string.perfil_mis_favoritos, favoritos.size))
                if (favoritos.isEmpty()) Text(stringResource(R.string.perfil_sin_favoritos), fontSize = 13.sp, color = Paleta.TextoSuave)
                nodos.filter { it.idNodo in favoritos }.forEach { n ->
                    TarjetaNodo(n, onClick = { navController.navigate(AppScreens.Detail.createRoute(n.idNodo)) })
                }
            }

            TituloSeccion(stringResource(R.string.perfil_configuracion))
            Tarjeta {
                FilaDato(Icons.Default.Dns, stringResource(R.string.perfil_servidor, Uri.parse(ApiConfig.URL_USUARIOS).host.orEmpty()))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = Paleta.Azul, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.perfil_idioma), fontSize = 13.sp, color = Paleta.TextoMedio, modifier = Modifier.weight(1f))
                    SelectorIdioma(color = Paleta.Azul)
                }
                FilaDato(
                    if (enLinea) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    if (enLinea) stringResource(R.string.perfil_conectado) else stringResource(R.string.perfil_sin_conexion),
                    tinte = if (enLinea) Paleta.Verde else Paleta.Ambar
                )
            }
            if (u != null) {
                OutlinedButton(
                    onClick = {
                        authVM.logout()
                        navController.navigate(AppScreens.Login.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Paleta.Rojo)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.perfil_cerrar_sesion), color = Paleta.Rojo)
                }
            }
        }
    }
}

@Composable
private fun OpcionPerfil(icono: ImageVector, texto: String, onClick: () -> Unit) {
    Surface(color = Color.White, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = Paleta.Azul)
            Spacer(Modifier.width(12.dp))
            Text(texto, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Paleta.TextoSuave)
        }
    }
}
