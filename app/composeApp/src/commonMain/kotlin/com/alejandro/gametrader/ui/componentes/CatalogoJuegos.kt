package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.ui.tema.relieve
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.DpSize
import com.alejandro.gametrader.recursos.catalogo_no_esta
import com.alejandro.gametrader.recursos.catalogo_buscando
import com.alejandro.gametrader.recursos.ayuda_juego_catalogo
import com.alejandro.gametrader.recursos.buscar_en_catalogo
import com.alejandro.gametrader.recursos.catalogo_con_caratula
import com.alejandro.gametrader.recursos.campo_juego_catalogo
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.caratula_de
import com.alejandro.gametrader.recursos.catalogo_elegido
import com.alejandro.gametrader.recursos.catalogo_quitar
import com.alejandro.gametrader.recursos.catalogo_resultados
import com.alejandro.gametrader.recursos.region_ntsc_j
import com.alejandro.gametrader.recursos.region_ntsc_u
import com.alejandro.gametrader.recursos.region_otra
import com.alejandro.gametrader.recursos.region_pal
import com.alejandro.gametrader.recursos.region_pal_esp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alejandro.gametrader.recursos.catalogo_sin_caratula
import com.alejandro.gametrader.recursos.portada_enviada
import com.alejandro.gametrader.recursos.portada_enviando
import com.alejandro.gametrader.recursos.portada_hacer_foto
import com.alejandro.gametrader.recursos.portada_subir
import com.alejandro.gametrader.ui.plataforma.rememberLanzadorCamara
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import com.alejandro.gametrader.recursos.campo_region
import com.alejandro.gametrader.recursos.region_del_juego
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Texto de cada región en la app
fun RegionJuego.texto(): StringResource = when (this) {
    RegionJuego.PAL_ESP -> Res.string.region_pal_esp
    RegionJuego.PAL -> Res.string.region_pal
    RegionJuego.NTSC_U -> Res.string.region_ntsc_u
    RegionJuego.NTSC_J -> Res.string.region_ntsc_j
    RegionJuego.OTRA -> Res.string.region_otra
}

// Tamaños de las carátulas, en proporción de caja (3:4): la normal (reseñas, deseos, juego elegido) y la de los
// resultados del buscador, algo menor para que quepan varios
val TAMANO_CARATULA = DpSize(96.dp, 128.dp)
val TAMANO_CARATULA_RESULTADO = DpSize(72.dp, 96.dp)

// Carátula de un juego del catálogo, en relieve. Si [ampliable], al tocarla se abre a pantalla completa. Sin carátula,
// el marcador neutro
@Composable
fun CaratulaJuego(url: String?, titulo: String, modifier: Modifier = Modifier, ampliable: Boolean = true) {
    var ampliada by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(8.dp)
    FotoRemota(
        url = url,
        descripcion = stringResource(Res.string.caratula_de, titulo),
        modifier = modifier
            .relieve(forma, distancia = 3.dp)
            .clip(forma)
            .then(if (ampliable && url != null) Modifier.clickable { ampliada = true } else Modifier),
    )
    if (ampliada && url != null) VisorFoto(url, alCerrar = { ampliada = false })
}

// Plataforma, región y código de serie de un juego, en una línea: "PlayStation · PAL España · SCES-00900"
@Composable
fun datosJuego(juego: JuegoCatalogo): String =
    listOfNotNull(juego.plataforma, stringResource(juego.region.texto()), juego.codigoSerie).joinToString(" · ")

// Resultados del buscador del catálogo debajo del campo de título: carátula, título y sus datos. Al pulsar uno se
// elige. Si no hay resultados no se pinta nada
@Composable
fun ResultadosCatalogo(
    juegos: List<JuegoCatalogo>,
    urlCaratula: (JuegoCatalogo) -> String?,
    alElegir: (JuegoCatalogo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (juegos.isEmpty()) return
    TarjetaRelieve(modifier = modifier.fillMaxWidth()) {
        Text(
            stringResource(Res.string.catalogo_resultados),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        juegos.forEach { juego ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { alElegir(juego) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                CaratulaJuego(urlCaratula(juego), juego.titulo, Modifier.size(TAMANO_CARATULA_RESULTADO), ampliable = false)
                Column(Modifier.weight(1f)) {
                    Text(juego.titulo, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        datosJuego(juego),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// El juego del catálogo elegido en un formulario, con su carátula. La X lo quita y el título se queda para escribirlo a
// mano. Si el juego no tiene carátula, se ofrece subir una (de la galería o, en el móvil, con la cámara): queda
// pendiente hasta que un administrador la revisa, y si no se sube, el juego se queda sin ella
@Composable
fun JuegoCatalogoElegido(juego: JuegoCatalogo, buscador: BuscadorCatalogo, alQuitar: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CaratulaJuego(buscador.urlCaratula(juego), juego.titulo, Modifier.size(TAMANO_CARATULA))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.catalogo_elegido, juego.titulo),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(datosJuego(juego), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BotonRedondoRelieve(onClick = alQuitar) {
                Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.catalogo_quitar))
            }
        }
        if (juego.caratulaUrl == null) SubirPortada(juego, buscador)
    }
}

/**
 * Campo propio para elegir el juego del catálogo en un formulario (reseña y biblioteca), separado del título. Sin juego,
 * es un buscador: lo escrito ([busqueda]) se busca en el catálogo de la plataforma elegida y debajo salen los juegos con
 * su carátula; mientras busca lo dice y, si no encuentra nada, avisa de que hay que escribir el título a mano. Con juego,
 * es una tarjeta con su carátula (que se pondrá sola) o, si no tiene, la opción de subir una.
 */
@Composable
fun CampoJuegoCatalogo(
    juego: JuegoCatalogo?,
    busqueda: String,
    alBuscar: (String) -> Unit,
    buscador: BuscadorCatalogo,
    alElegir: (JuegoCatalogo) -> Unit,
    alQuitar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.campo_juego_catalogo), style = MaterialTheme.typography.titleSmall)
        if (juego != null) {
            TarjetaRelieve(modifier = Modifier.fillMaxWidth()) {
                JuegoCatalogoElegido(juego, buscador, alQuitar, Modifier.padding(12.dp))
                if (juego.caratulaUrl != null) {
                    Text(
                        stringResource(Res.string.catalogo_con_caratula),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    )
                }
            }
            return@Column
        }
        CampoTexto(
            valor = busqueda,
            alCambiar = alBuscar,
            etiqueta = stringResource(Res.string.buscar_en_catalogo),
            error = null,
            icono = Icons.Outlined.Search,
            ayuda = stringResource(Res.string.ayuda_juego_catalogo),
        )
        val resultados by buscador.resultados.collectAsStateWithLifecycle()
        val estado by buscador.estado.collectAsStateWithLifecycle()
        when {
            estado == EstadoBusquedaCatalogo.BUSCANDO -> Text(
                stringResource(Res.string.catalogo_buscando),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            estado == EstadoBusquedaCatalogo.HECHA && resultados.isEmpty() -> Aviso(stringResource(Res.string.catalogo_no_esta))
            else -> ResultadosCatalogo(resultados, buscador::urlCaratula, alElegir)
        }
    }
}

// Aviso de que el juego no tiene carátula, con los botones para subir una y cómo va el envío
@Composable
private fun SubirPortada(juego: JuegoCatalogo, buscador: BuscadorCatalogo) {
    val envio = buscador.envioPortada.collectAsStateWithLifecycle().value?.takeIf { it.juegoId == juego.id }
    val ambito = rememberCoroutineScope()
    val alElegir: (PlatformFile?) -> Unit = { archivo ->
        if (archivo != null) ambito.launch { buscador.proponerCaratula(juego, prepararFoto(archivo)) }
    }
    val galeria = rememberFilePickerLauncher(type = FileKitType.Image, onResult = alElegir)
    val camara = rememberLanzadorCamara(alElegir)

    when (envio?.estado) {
        EstadoEnvioPortada.ENVIADA -> Aviso(stringResource(Res.string.portada_enviada))
        EstadoEnvioPortada.ENVIANDO -> Text(stringResource(Res.string.portada_enviando), style = MaterialTheme.typography.bodySmall)
        else -> {
            Text(
                stringResource(Res.string.catalogo_sin_caratula),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonRelieve(onClick = { galeria.launch() }) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.portada_subir), modifier = Modifier.padding(start = 6.dp))
                }
                // En el ordenador no hay cámara: solo la galería
                camara?.let { hacerFoto ->
                    BotonRelieve(onClick = hacerFoto) { Text(stringResource(Res.string.portada_hacer_foto)) }
                }
            }
            envio?.error?.let { Aviso(it.texto(), esError = true) }
        }
    }
}

// Región de la copia en los formularios. Si se eligió un juego del catálogo, es la suya y no se puede cambiar; si no,
// se elige (es opcional: pulsar otra vez la elegida la quita)
@Composable
fun CampoRegion(region: RegionJuego?, juego: JuegoCatalogo?, alCambiar: (RegionJuego?) -> Unit) {
    if (juego != null) {
        GrupoChips(stringResource(Res.string.campo_region)) {
            Chip(stringResource(juego.region.texto()), seleccionado = true) {}
        }
        Text(stringResource(Res.string.region_del_juego), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    GrupoChips(stringResource(Res.string.campo_region)) {
        RegionJuego.entries.forEach { opcion ->
            Chip(stringResource(opcion.texto()), seleccionado = region == opcion) { alCambiar(opcion.takeIf { it != region }) }
        }
    }
}
