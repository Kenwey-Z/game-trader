package com.alejandro.gametrader.ui.componentes

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.accion_borrar
import com.alejandro.gametrader.recursos.accion_editar
import com.alejandro.gametrader.recursos.borrar_anuncio_explicacion
import com.alejandro.gametrader.recursos.borrar_anuncio_pregunta
import com.alejandro.gametrader.recursos.marcar_como
import com.alejandro.gametrader.recursos.mas_opciones
import org.jetbrains.compose.resources.stringResource

// Menú "⋮" con las acciones del dueño de un anuncio: editar (si no está vendido), cambiarle el estado
// y borrarlo, con confirmación. Se usa en Mis anuncios y en el detalle
@Composable
fun MenuAccionesAnuncio(
    anuncio: Anuncio,
    alEditar: () -> Unit,
    alCambiarEstado: (EstadoAnuncio) -> Unit,
    alBorrar: () -> Unit,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }

    Box {
        BotonRedondoRelieve(onClick = { abierto = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(Res.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, shape = MaterialTheme.shapes.large, containerColor = MaterialTheme.colorScheme.background) {
            if (anuncio.estado != EstadoAnuncio.VENDIDO) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.accion_editar)) },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        abierto = false
                        alEditar()
                    },
                )
            }
            // Una opción por cada estado distinto del actual
            EstadoAnuncio.entries.filter { it != anuncio.estado }.forEach { estado ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.marcar_como, stringResource(estado.texto()).lowercase())) },
                    onClick = {
                        abierto = false
                        alCambiarEstado(estado)
                    },
                )
            }
            SeparadorRelieve()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_borrar)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    abierto = false
                    confirmarBorrado = true
                },
            )
        }
    }

    if (confirmarBorrado) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.borrar_anuncio_pregunta),
            texto = stringResource(Res.string.borrar_anuncio_explicacion),
            textoConfirmar = stringResource(Res.string.accion_borrar),
            alConfirmar = {
                confirmarBorrado = false
                alBorrar()
            },
            alCancelar = { confirmarBorrado = false },
        )
    }
}

// Menú "⋮" con la opción de reportar (un anuncio o un usuario de otros). Va en un menú, y no como botón suelto en
// la barra, para que no se pulse sin querer al lado del corazón de favoritos
@Composable
fun MenuReportar(texto: String, alReportar: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        BotonRedondoRelieve(onClick = { abierto = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(Res.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, shape = MaterialTheme.shapes.large, containerColor = MaterialTheme.colorScheme.background) {
            DropdownMenuItem(
                text = { Text(texto) },
                leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                onClick = {
                    abierto = false
                    alReportar()
                },
            )
        }
    }
}
