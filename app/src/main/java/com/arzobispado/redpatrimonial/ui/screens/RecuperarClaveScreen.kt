package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel

/** Recuperar contraseña (el envío de correos requiere configurar SMTP en el servidor). */
@Composable
fun RecuperarClaveScreen(navController: NavHostController, authVM: AuthViewModel) {
    var correo by rememberSaveable { mutableStateOf("") }
    var enviado by rememberSaveable { mutableStateOf(false) }

    Pantalla(titulo = stringResource(R.string.recuperar_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(authVM)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.LockReset, contentDescription = null, tint = Paleta.Azul, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                if (enviado) stringResource(R.string.recuperar_enviado)
                else stringResource(R.string.recuperar_instrucciones),
                textAlign = TextAlign.Center, color = Paleta.TextoMedio, fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))
            CampoFormulario(correo, { correo = it }, stringResource(R.string.campo_correo), icono = Icons.Default.Email, teclado = KeyboardType.Email)
            Spacer(Modifier.height(16.dp))
            BotonPrincipal(
                texto = if (enviado) stringResource(R.string.recuperar_volver) else stringResource(R.string.recuperar_enviar),
                icono = if (enviado) null else Icons.AutoMirrored.Filled.Send,
                onClick = {
                    if (enviado) navController.popBackStack()
                    else authVM.recuperarClave(correo) { enviado = true }
                }
            )
        }
    }
}
