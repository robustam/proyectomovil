package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.arzobispado.redpatrimonial.ui.components.*
import com.arzobispado.redpatrimonial.viewmodel.EventoViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/**
 * Pantalla stringResource(R.string.escanear_titulo) (guía o encargado).
 *
 * Flujo completo (3 pasos):
 *  1) El usuario toca stringResource(R.string.escanear_abrir_camara) -> se pide el permiso CAMERA (uso de recurso del teléfono).
 *  2) Si acepta, se abre el lector de QR (librería zxing-android-embedded) que devuelve el texto leído.
 *  3) Se llama a eventoVM.validarEntrada(codigo), que llama al backend y marca la asistencia.
 */
@Composable
fun EscanearEntradaScreen(navController: NavHostController, eventoVM: EventoViewModel) {
    // Estado de la pantalla: último código leído y si el permiso fue rechazado.
    var ultimoCodigo by rememberSaveable { mutableStateOf<String?>(null) }
    var sinPermiso by rememberSaveable { mutableStateOf(false) }
    var codigoManual by rememberSaveable { mutableStateOf("") }
    val textoGuia = stringResource(R.string.escanear_prompt)

    // Paso 3 (se ejecuta al volver del lector): recibe el resultado del escaneo.
    // resultado.contents es null si el usuario canceló, por eso se usa "let".
    val lector = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        resultado.contents?.let { codigo ->
            ultimoCodigo = codigo
            eventoVM.validarEntrada(codigo)
        }
    }

    // Paso 1-2: pide el permiso de cámara. Si se concede, abre el lector.
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        sinPermiso = !concedido
        if (concedido) lector.launch(opcionesLector(textoGuia))
    }

    // Pantalla() es el marco común de la app (título, volver, mensajes de error o éxito).
    Pantalla(titulo = stringResource(R.string.escanear_titulo), onVolver = { navController.popBackStack() }, viewModels = listOf(eventoVM)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.escanear_instruccion), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.escanear_detalle),
                textAlign = TextAlign.Center, fontSize = 13.sp
            )
            Spacer(Modifier.height(20.dp))
            BotonPrincipal(stringResource(R.string.escanear_abrir_camara), onClick = { pedirPermiso.launch(Manifest.permission.CAMERA) },
                icono = Icons.Default.CameraAlt)
            // Mensaje si el permiso fue rechazado
            if (sinPermiso) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.escanear_sin_permiso), color = Paleta.Rojo, fontSize = 13.sp)
            }
            // Muestra el último código leído
            ultimoCodigo?.let {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.escanear_ultimo, it), fontSize = 13.sp, color = Paleta.TextoSuave)
            }
            // Alternativa sin cámara (por ejemplo en el emulador): escribir el código del ticket
            Spacer(Modifier.height(24.dp))
            CampoFormulario(codigoManual, { codigoManual = it.uppercase() }, stringResource(R.string.escanear_codigo_manual), icono = Icons.Default.Keyboard)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    ultimoCodigo = codigoManual.trim()
                    eventoVM.validarEntrada(codigoManual.trim())
                    codigoManual = ""
                },
                enabled = codigoManual.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.escanear_validar)) }
        }
    }
}

/** Opciones del lector: solo códigos QR, con sonido al leer y sin bloquear la orientación. */
private fun opcionesLector(texto: String): ScanOptions = ScanOptions()
    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
    .setPrompt(texto)
    .setBeepEnabled(true)
    .setOrientationLocked(false)
