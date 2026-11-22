package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.plataforma_otra
import com.alejandro.gametrader.recursos.sin_resultados
import org.jetbrains.compose.resources.stringResource

// Una opción de un desplegable: el valor que se guarda, el texto que se ve y, opcionalmente, un dato
// pequeño a la derecha (por ejemplo, el fabricante de una plataforma)
data class OpcionDesplegable<T>(val valor: T, val texto: String, val detalle: String? = null)

// Campo que al tocarlo abre una lista de opciones para elegir una. Se usa en los filtros y en los
// formularios cuando hay muchas opciones, como las plataformas, y no caben como chips. Con la lista abierta
// se puede escribir para filtrarla (por ejemplo, "play" deja solo las PlayStation)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Desplegable(
    etiqueta: String,
    opciones: List<OpcionDesplegable<T>>,
    seleccionado: T,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
    error: ErrorCampo? = null,
    textoSinElegir: String = "",
) {
    var abierto by remember { mutableStateOf(false) }
    var filtro by remember { mutableStateOf("") }
    val textoElegido = opciones.firstOrNull { it.valor == seleccionado }?.texto ?: textoSinElegir
    val cerrar = {
        abierto = false
        filtro = ""
    }

    Column(modifier) {
        ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { if (it) abierto = true else cerrar() }) {
            TextField(
                // Cerrado se ve lo elegido; abierto, lo que se escribe para filtrar (con lo elegido de pista)
                value = if (abierto) filtro else textoElegido,
                onValueChange = {
                    filtro = it
                    abierto = true
                },
                placeholder = { Text(textoElegido) },
                singleLine = true,
                label = { Text(etiqueta) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
                isError = error != null,
                shape = FORMA_CAMPO,
                colors = coloresCampo(),
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable).campoHundido(),
            )
            ExposedDropdownMenu(
                expanded = abierto,
                onDismissRequest = cerrar,
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                val visibles = filtrarOpciones(opciones, filtro)
                if (visibles.isEmpty()) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.sin_resultados)) }, onClick = {}, enabled = false)
                }
                visibles.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion.texto) },
                        trailingIcon = opcion.detalle?.let {
                            { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        },
                        onClick = {
                            alElegir(opcion.valor)
                            cerrar()
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
        error?.let { TextoBajoCampo(stringResource(it.texto()), esError = true, Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)) }
    }
}

// Las opciones cuyo texto o detalle contienen lo escrito, sin distinguir mayúsculas. Sin filtro, todas
fun <T> filtrarOpciones(opciones: List<OpcionDesplegable<T>>, filtro: String): List<OpcionDesplegable<T>> {
    val buscado = filtro.trim()
    if (buscado.isEmpty()) return opciones
    return opciones.filter { it.texto.contains(buscado, ignoreCase = true) || it.detalle?.contains(buscado, ignoreCase = true) == true }
}

// Nombre de la plataforma para lo que no está en la lista. Viene así de la API (database/plataformas.sql)
private const val PLATAFORMA_OTRA = "Otra"

// Las plataformas como opciones de un desplegable, con el fabricante a la derecha. "Otra" se traduce
@Composable
fun opcionesPlataformas(plataformas: List<Plataforma>): List<OpcionDesplegable<Long?>> {
    val otra = stringResource(Res.string.plataforma_otra)
    return plataformas.map { plataforma ->
        if (plataforma.nombre == PLATAFORMA_OTRA) {
            OpcionDesplegable(plataforma.id, otra)
        } else {
            OpcionDesplegable(plataforma.id, plataforma.nombre, plataforma.fabricante.takeIf { it != plataforma.nombre })
        }
    }
}

// Nombre de una plataforma tal y como se ve en la app: "Otra" se traduce, el resto son nombres propios
@Composable
fun nombrePlataforma(nombre: String): String =
    if (nombre == PLATAFORMA_OTRA) stringResource(Res.string.plataforma_otra) else nombre
