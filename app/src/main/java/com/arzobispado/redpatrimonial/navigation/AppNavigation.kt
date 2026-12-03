package com.arzobispado.redpatrimonial.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.annotation.StringRes
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.ui.platform.LocalContext
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.data.repository.AppContainer
import com.arzobispado.redpatrimonial.ui.components.Paleta
import com.arzobispado.redpatrimonial.ui.screens.*
import com.arzobispado.redpatrimonial.viewmodel.*

/** Ítem de la barra de navegación inferior. */
data class ItemMenu(val ruta: String, @StringRes val etiqueta: Int, val icono: ImageVector)

/**
 * Menú inferior según el rol. Así cada actor del anexo (turista, colegio,
 * encargado de templo) y el guía ven primero lo que necesitan.
 */
fun menuPara(rol: String): List<ItemMenu> {
    val mapa = ItemMenu(AppScreens.Map.route, R.string.menu_mapa, Icons.Default.Map)
    val avisos = ItemMenu(AppScreens.CommunityAlerts.route, R.string.menu_avisos, Icons.Default.Notifications)
    val perfil = ItemMenu(AppScreens.Perfil.route, R.string.menu_perfil, Icons.Default.Person)
    val rutas = ItemMenu(AppScreens.RoutePlanner.route, R.string.menu_rutas, Icons.Default.Explore)
    // Acceso a la pantalla de control de entrada con la cámara (solo guía y encargado)
    val entrada = ItemMenu(AppScreens.EscanearEntrada.route, R.string.menu_entrada, Icons.Default.QrCodeScanner)
    return when (rol) {
        Roles.PROFESOR -> listOf(mapa, ItemMenu(AppScreens.Salidas.route, R.string.menu_salidas, Icons.Default.School), rutas, avisos, perfil)
        Roles.GUIA -> listOf(ItemMenu(AppScreens.PanelGuia.route, R.string.menu_mi_panel, Icons.Default.Badge), mapa, entrada, avisos, perfil)
        Roles.ENCARGADO -> listOf(ItemMenu(AppScreens.PanelEncargado.route, R.string.encargado_titulo, Icons.Default.Church), mapa, entrada, avisos, perfil)
        Roles.ADMIN -> listOf(ItemMenu(AppScreens.PanelAdmin.route, R.string.menu_panel, Icons.Default.Dashboard), mapa, avisos, perfil)
        else -> listOf(mapa, ItemMenu(AppScreens.Explorar.route, R.string.menu_buscar, Icons.Default.Search), rutas, avisos, perfil)
    }
}

/** Primera pantalla después de iniciar sesión, según el rol. */
fun inicioPara(rol: String): String = menuPara(rol).first().ruta

/** Navega al inicio del rol y borra el historial (después de login, registro o logout). */
fun NavHostController.irAlInicio(rol: String) {
    navigate(inicioPara(rol)) {
        popUpTo(graph.id) { inclusive = true }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    // La base Room y la sesión guardada se preparan en RedPatrimonialApp.onCreate()

    // ViewModels compartidos por todas las pantallas (viven mientras la app está abierta)
    val authVM: AuthViewModel = viewModel()
    val nodoVM: NodoViewModel = viewModel()
    val eventoVM: EventoViewModel = viewModel()
    val rutaVM: RutaViewModel = viewModel()
    val salidaVM: SalidaViewModel = viewModel()
    val guiaVM: GuiaViewModel = viewModel()
    val avisoVM: AvisoViewModel = viewModel()

    val usuario by authVM.usuario.collectAsState()

    // Si hay una sesión guardada (token vigente) se entra directo al inicio del rol, sin pedir login
    val inicio = remember { authVM.usuario.value?.let { inicioPara(it.rol) } ?: AppScreens.Login.route }

    val menu = menuPara(usuario?.rol ?: Roles.TURISTA)
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val mostrarMenu = menu.any { it.ruta == rutaActual }

    // Si la sesión se pierde (token vencido o cuenta desactivada) se vuelve al login
    var habiaSesion by remember { mutableStateOf(usuario != null) }
    LaunchedEffect(usuario) {
        if (habiaSesion && usuario == null && rutaActual != null && rutaActual != AppScreens.Login.route) {
            navController.navigate(AppScreens.Login.route) { popUpTo(navController.graph.id) { inclusive = true } }
        }
        habiaSesion = usuario != null
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (mostrarMenu) {
                NavigationBar(containerColor = Color.White) {
                    menu.forEach { item ->
                        NavigationBarItem(
                            selected = rutaActual == item.ruta,
                            onClick = {
                                navController.navigate(item.ruta) {
                                    popUpTo(menu.first().ruta) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icono, contentDescription = stringResource(item.etiqueta)) },
                            label = { Text(stringResource(item.etiqueta)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Paleta.Azul,
                                selectedTextColor = Paleta.Azul,
                                indicatorColor = Paleta.AzulSuave
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = inicio,
            modifier = if (mostrarMenu) Modifier.padding(padding) else Modifier.navigationBarsPadding()
        ) {
            // ---------- Acceso ----------
            composable(AppScreens.Login.route) { LoginScreen(navController, authVM) }
            composable(AppScreens.Register.route) { RegisterScreen(navController, authVM) }
            composable(AppScreens.RecuperarClave.route) { RecuperarClaveScreen(navController, authVM) }

            // ---------- Turista / común ----------
            composable(AppScreens.Map.route) { MapScreen(navController, authVM, nodoVM, eventoVM, avisoVM) }
            composable(AppScreens.Explorar.route) { ExplorarScreen(navController, nodoVM) }
            composable(
                route = AppScreens.Detail.route,
                arguments = listOf(navArgument("nodoId") { type = NavType.LongType })
            ) { entrada ->
                val nodoId = entrada.arguments?.getLong("nodoId") ?: 0L
                DetailScreen(navController, nodoId, authVM, nodoVM, eventoVM, rutaVM)
            }
            composable(AppScreens.EventList.route) { EventListScreen(navController, authVM, eventoVM) }
            composable(AppScreens.Ticket.route) { TicketScreen(navController, eventoVM) }
            composable(AppScreens.EscanearEntrada.route) { EscanearEntradaScreen(navController, eventoVM) }
            composable(AppScreens.RoutePlanner.route) { RoutePlannerScreen(navController, authVM, rutaVM) }
            composable(
                route = AppScreens.RutaDetalle.route,
                arguments = listOf(navArgument("rutaId") { type = NavType.LongType })
            ) { entrada ->
                val rutaId = entrada.arguments?.getLong("rutaId") ?: 0L
                RutaDetalleScreen(navController, rutaId, authVM, rutaVM, nodoVM)
            }
            composable(AppScreens.CrearRuta.route) { CrearRutaScreen(navController, authVM, rutaVM, nodoVM) }
            composable(AppScreens.CommunityAlerts.route) { CommunityAlertsScreen(navController, authVM, avisoVM, nodoVM) }
            composable(AppScreens.Perfil.route) { PerfilScreen(navController, authVM, eventoVM, rutaVM, nodoVM) }

            // ---------- Profesor ----------
            composable(AppScreens.Salidas.route) { SalidasScreen(navController, authVM, salidaVM) }
            composable(AppScreens.NuevaSalida.route) { NuevaSalidaScreen(navController, authVM, salidaVM, rutaVM) }

            // ---------- Guía ----------
            composable(AppScreens.PanelGuia.route) { PanelGuiaScreen(navController, authVM, guiaVM) }
            composable(AppScreens.Disponibilidad.route) { DisponibilidadScreen(navController, guiaVM) }

            // ---------- Encargado de templo ----------
            composable(AppScreens.PanelEncargado.route) { PanelEncargadoScreen(navController, authVM, nodoVM, salidaVM, avisoVM) }
            composable(AppScreens.HorarioExcepcional.route) { HorarioExcepcionalScreen(navController, authVM, nodoVM) }
            composable(AppScreens.PublicarEvento.route) { PublicarEventoScreen(navController, authVM, nodoVM, eventoVM) }
            composable(AppScreens.PublicarAviso.route) { PublicarAvisoScreen(navController, authVM, nodoVM, avisoVM) }
            composable(AppScreens.Solicitudes.route) { SolicitudesVisitaScreen(navController, authVM, salidaVM) }
            composable(AppScreens.EditarFicha.route) { EditarFichaScreen(navController, authVM, nodoVM) }

            // ---------- Administrador ----------
            composable(AppScreens.PanelAdmin.route) { PanelAdminScreen(navController, authVM, nodoVM, eventoVM, avisoVM) }
        }
    }
}
