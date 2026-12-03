package com.arzobispado.redpatrimonial.ui.screens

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.navigation.AppScreens
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.util.Formatos
import com.arzobispado.redpatrimonial.viewmodel.EventoViewModel
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.data.model.Inscripcion
import java.time.LocalDate
import java.time.LocalDateTime

/** Confirmación de reserva con código QR (ticket de ingreso). */
@Composable
fun TicketScreen(navController: NavHostController, eventoVM: EventoViewModel) {
    val ticket by eventoVM.ticket.collectAsState()

    Pantalla(titulo = stringResource(R.string.ticket_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(eventoVM)) {
        val t = ticket
        if (t == null) {
            MensajeVacio(stringResource(R.string.ticket_vacio))
        } else {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Paleta.Verde, modifier = Modifier.size(48.dp))
                Text(
                    if (t.estadoAsistencia == "CANCELADA") stringResource(R.string.ticket_cancelada) else stringResource(R.string.ticket_confirmada),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto
                )
                Spacer(Modifier.height(12.dp))
                Tarjeta {
                    Text(t.tituloEvento, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                    Text(t.nombreNodo, color = Paleta.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    FilaDato(Icons.Default.CalendarMonth, Formatos.fechaLarga(t.fechaEvento))
                    FilaDato(Icons.Default.Schedule, stringResource(R.string.ticket_hora, Formatos.soloHora(t.fechaEvento)))
                    FilaDato(Icons.Default.Groups, textoPersonas(t.cantidadPersonas))
                    Spacer(Modifier.height(16.dp))
                    // QR real generado con ZXing a partir del código del ticket (antes era un dibujo simulado)
                    QrImagen(t.codigoQr, Modifier.size(200.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.ticket_id, t.codigoQr), fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text(stringResource(R.string.ticket_mostrar), fontSize = 12.sp, color = Paleta.TextoSuave,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(16.dp))
                BotonPrincipal(stringResource(R.string.ticket_mis_entradas), onClick = {
                    navController.navigate(AppScreens.Perfil.route) { launchSingleTop = true }
                }, icono = Icons.Default.ConfirmationNumber)
                Spacer(Modifier.height(8.dp))
                if (t.estadoAsistencia == "CONFIRMADA") {
                    OutlinedButton(onClick = { eventoVM.cancelarInscripcion(t); navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ticket_cancelar), color = Paleta.Rojo)
                    }
                }
            }
        }
    }
}
