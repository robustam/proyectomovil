package com.arzobispado.redpatrimonial.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import com.arzobispado.redpatrimonial.util.comoTexto
import com.arzobispado.redpatrimonial.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.arzobispado.redpatrimonial.data.model.Roles
import com.arzobispado.redpatrimonial.navigation.irAlInicio
import com.arzobispado.redpatrimonial.ui.components.Paleta
import com.arzobispado.redpatrimonial.viewmodel.AuthViewModel

private data class OpcionPerfil(val rol: String, val titulo: String, val detalle: String, val icono: ImageVector)

/** Registro con selección de perfil (Visitante, Profesor o Guía), como en la maqueta. */
@Composable
fun RegisterScreen(navController: NavHostController, authVM: AuthViewModel) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var claveVisible by remember { mutableStateOf(false) }
    var rol by rememberSaveable { mutableStateOf(Roles.TURISTA) }
    var aceptaTerminos by rememberSaveable { mutableStateOf(false) }
    val cargando by authVM.cargando.collectAsState()
    val mensaje by authVM.mensaje.collectAsState()

    val perfiles = listOf(
        OpcionPerfil(Roles.TURISTA, stringResource(R.string.registro_perfil_turista), stringResource(R.string.registro_perfil_turista_det), Icons.Default.Map),
        OpcionPerfil(Roles.PROFESOR, stringResource(R.string.rol_profesor), stringResource(R.string.registro_perfil_profesor_det), Icons.Default.School),
        OpcionPerfil(Roles.GUIA, stringResource(R.string.rol_guia), stringResource(R.string.registro_perfil_guia_det), Icons.Default.Badge)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Paleta.Marino, Paleta.AzulOscuro)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth()) {
                IconButton(onClick = {
                    authVM.limpiarMensaje()
                    navController.popBackStack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.comun_volver), tint = Color.White)
                }
            }
            Text(stringResource(R.string.registro_titulo), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(stringResource(R.string.registro_subtitulo), fontSize = 14.sp, color = Paleta.Celeste)
            Spacer(Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.registro_datos), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Paleta.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(nombre, { nombre = it }, label = { Text(stringResource(R.string.campo_nombre)) },
                        leadingIcon = { Icon(Icons.Default.Person, null) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(correo, { correo = it }, label = { Text(stringResource(R.string.campo_correo)) },
                        leadingIcon = { Icon(Icons.Default.Email, null) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(clave, { clave = it }, label = { Text(stringResource(R.string.campo_clave_minimo, AuthViewModel.LARGO_MINIMO_CLAVE)) },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        trailingIcon = {
                            IconButton(onClick = { claveVisible = !claveVisible }) {
                                Icon(if (claveVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, stringResource(R.string.campo_clave_mostrar))
                            }
                        },
                        visualTransformation = if (claveVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(confirmar, { confirmar = it }, label = { Text(stringResource(R.string.campo_confirmar_clave)) },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                    Spacer(Modifier.height(18.dp))
                    Text(stringResource(R.string.registro_perfil), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Paleta.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    perfiles.forEach { p ->
                        val elegido = rol == p.rol
                        OutlinedCard(
                            onClick = { rol = p.rol },
                            border = BorderStroke(if (elegido) 2.dp else 1.dp, if (elegido) Paleta.Azul else Paleta.Borde),
                            colors = CardDefaults.outlinedCardColors(containerColor = if (elegido) Paleta.AzulMuySuave else Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(p.icono, contentDescription = null, tint = Paleta.Azul)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p.titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Paleta.Texto)
                                    Text(p.detalle, fontSize = 12.sp, color = Paleta.TextoSuave)
                                }
                                RadioButton(selected = elegido, onClick = { rol = p.rol })
                            }
                        }
                    }
                    Text(stringResource(R.string.registro_nota_encargados),
                        fontSize = 11.sp, color = Paleta.TextoSuave, modifier = Modifier.padding(top = 4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = aceptaTerminos, onCheckedChange = { aceptaTerminos = it })
                        Text(stringResource(R.string.registro_terminos), fontSize = 12.sp, color = Paleta.TextoMedio)
                    }

                    if (mensaje != null) {
                        Text(mensaje?.comoTexto().orEmpty(), color = Paleta.Rojo, fontSize = 13.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            authVM.registrar(nombre, correo, clave, confirmar, rol) { u -> navController.irAlInicio(u.rol) }
                        },
                        enabled = aceptaTerminos && !cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul)
                    ) {
                        Text(stringResource(R.string.registro_completar), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    TextButton(onClick = { navController.popBackStack() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.registro_ya_tienes), color = Paleta.Azul, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
