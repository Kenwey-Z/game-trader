package com.alejandro.gametrader.ui.pantallas.perfil

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.ui.plataforma.rememberLanzadorCamara
import io.github.vinceglb.filekit.PlatformFile
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_camara
import com.alejandro.gametrader.recursos.boton_galeria
import com.alejandro.gametrader.recursos.campo_ciudad
import com.alejandro.gametrader.recursos.campo_nombre
import com.alejandro.gametrader.recursos.campo_nombre_usuario
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.foto_perfil
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.nombre_usuario_disponible
import com.alejandro.gametrader.recursos.perfil_editar
import com.alejandro.gametrader.recursos.quitar_foto
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.DialogoFotoNueva
import com.alejandro.gametrader.ui.componentes.prepararFoto
import com.alejandro.gametrader.ui.componentes.texto
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Pantalla para editar la foto de perfil, el nombre y la ciudad. La foto se guarda en cuanto se elige (tras
// la vista previa para girarla);
// el nombre y la ciudad, al pulsar "Guardar", que vuelve al perfil
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaEditarPerfil(alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { EditarPerfilViewModel(contenedor.sesion, contenedor.usuarios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ambito = rememberCoroutineScope()
    // La foto elegida se enseña antes de subirla, para poder girarla. Si no se puede leer, se avisa
    var fotoElegida by remember { mutableStateOf<ByteArray?>(null) }
    val alElegir: (PlatformFile?) -> Unit = { archivo ->
        if (archivo != null) {
            ambito.launch {
                val bytes = prepararFoto(archivo)
                if (bytes == null) viewModel.elegirFoto(null) else fotoElegida = bytes
            }
        }
    }
    val galeria = rememberFilePickerLauncher(type = FileKitType.Image, onResult = alElegir)
    val camara = rememberLanzadorCamara(alElegir)
    fotoElegida?.let { bytes ->
        DialogoFotoNueva(
            bytes = bytes,
            alUsar = { girada ->
                fotoElegida = null
                viewModel.elegirFoto(girada)
            },
            alCancelar = { fotoElegida = null },
        )
    }

    LaunchedEffect(estado.guardado) { if (estado.guardado) alVolver() }

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.perfil_editar), alVolver) }) { margenes ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(margenes)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.foto_perfil), style = MaterialTheme.typography.titleSmall)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Avatar(estado.nombre, estado.fotoUrl, Modifier.size(112.dp))
                if (estado.cambiandoFoto) CircularProgressIndicator()
            }
            // Los botones bajan de línea si no caben, por ejemplo con la letra del sistema muy grande
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                BotonRelieve(onClick = { galeria.launch() }, enabled = !estado.cambiandoFoto) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Text(stringResource(Res.string.boton_galeria), modifier = Modifier.padding(start = 8.dp))
                }
                if (camara != null) BotonRelieve(onClick = camara, enabled = !estado.cambiandoFoto) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                    Text(stringResource(Res.string.boton_camara), modifier = Modifier.padding(start = 8.dp))
                }
                if (estado.fotoUrl != null) {
                    BotonTextoRelieve(onClick = viewModel::quitarFoto, enabled = !estado.cambiandoFoto) {
                        Text(stringResource(Res.string.quitar_foto))
                    }
                }
            }
            estado.errorFoto?.let { Aviso(it.texto(), esError = true) }

            CampoTexto(
                valor = estado.nombre,
                alCambiar = viewModel::cambiarNombre,
                etiqueta = stringResource(Res.string.campo_nombre),
                maximo = Limites.NOMBRE,
                error = estado.errorNombre,
            )
            CampoTexto(
                valor = estado.nombreUsuario,
                alCambiar = viewModel::cambiarNombreUsuario,
                etiqueta = stringResource(Res.string.campo_nombre_usuario),
                error = estado.errorNombreUsuario,
                prefijo = "@",
                ayuda = if (estado.nombreUsuarioLibre == true) stringResource(Res.string.nombre_usuario_disponible) else null,
                maximo = Limites.NOMBRE_USUARIO,
            )
            CampoTexto(
                valor = estado.ciudad,
                alCambiar = viewModel::cambiarCiudad,
                etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_ciudad)),
                maximo = Limites.CIUDAD,
                error = estado.errorCiudad,
                accionTeclado = ImeAction.Done,
            )
            estado.error?.let { Aviso(it.texto(), esError = true) }
            BotonPrincipal(stringResource(Res.string.guardar), viewModel::guardar, cargando = estado.enviando)
        }
    }
}
