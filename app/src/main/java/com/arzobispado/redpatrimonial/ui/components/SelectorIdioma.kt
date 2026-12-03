package com.arzobispado.redpatrimonial.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzobispado.redpatrimonial.R
import com.arzobispado.redpatrimonial.util.Idioma

/** Botón "ES / EN" para cambiar el idioma de la app. La pantalla se recrea con los textos traducidos. */
@Composable
fun SelectorIdioma(color: Color = Color.White) {
    var abierto by remember { mutableStateOf(false) }
    val actual = Idioma.codigoActual()
    TextButton(onClick = { abierto = true }) {
        Icon(Icons.Default.Language, contentDescription = stringResource(R.string.idioma_cambiar), tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(actual.uppercase(), color = color, fontSize = 12.sp)
    }
    DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
        Idioma.DISPONIBLES.forEach { codigo ->
            DropdownMenuItem(
                text = { Text(if (codigo == Idioma.INGLES) stringResource(R.string.idioma_ingles) else stringResource(R.string.idioma_espanol)) },
                leadingIcon = if (codigo == actual) { { Icon(Icons.Default.Check, contentDescription = null) } } else null,
                onClick = {
                    abierto = false
                    if (codigo != actual) Idioma.cambiar(codigo)
                }
            )
        }
    }
}
