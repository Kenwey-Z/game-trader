package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.volver
import org.jetbrains.compose.resources.stringResource

// Diálogo modal para confirmar una acción que no se puede deshacer (borrar, cerrar sesión...)
@Composable
fun DialogoConfirmacion(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = alConfirmar) {
                Text(textoConfirmar, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar) { Text(stringResource(Res.string.cancelar)) }
        },
    )
}

// Barra superior de las pantallas secundarias, con el botón de volver atrás
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSecundaria(
    titulo: String,
    alVolver: () -> Unit,
    // Para poner algo más que el texto en el título (por ejemplo, la foto y el nombre en el chat)
    cabecera: (@Composable () -> Unit)? = null,
    // Botones de la derecha. Va el último para poder pasarlo como bloque al final: BarraSecundaria(...) { ... }
    acciones: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { if (cabecera != null) cabecera() else Text(titulo) },
        navigationIcon = {
            BotonIconoRelieve(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.volver), alVolver, Modifier.padding(start = 8.dp))
        },
        actions = acciones,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        windowInsets = TopAppBarDefaults.windowInsets,
    )
}

