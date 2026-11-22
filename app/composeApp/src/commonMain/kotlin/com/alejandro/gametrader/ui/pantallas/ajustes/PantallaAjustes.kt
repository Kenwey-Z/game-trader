package com.alejandro.gametrader.ui.pantallas.ajustes

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import com.alejandro.gametrader.ui.tema.relieveDeMenu
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.Idioma
import com.alejandro.gametrader.datos.Tema
import com.alejandro.gametrader.datos.URL_SERVIDOR_POR_DEFECTO
import com.alejandro.gametrader.datos.nombreVersionInstalada
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ajustes_aceptar_ofertas
import com.alejandro.gametrader.recursos.ajustes_aceptar_ofertas_explicacion
import com.alejandro.gametrader.recursos.ajustes_apariencia
import com.alejandro.gametrader.recursos.ajustes_avanzado
import com.alejandro.gametrader.recursos.ajustes_actualizaciones
import com.alejandro.gametrader.recursos.buscar_actualizaciones
import com.alejandro.gametrader.recursos.ajustes_biblioteca
import com.alejandro.gametrader.recursos.ajustes_conexion
import com.alejandro.gametrader.recursos.ajustes_conexion_explicacion
import com.alejandro.gametrader.recursos.ajustes_cuenta
import com.alejandro.gametrader.recursos.cambiar_contrasena
import com.alejandro.gametrader.recursos.cambiar_email
import com.alejandro.gametrader.recursos.ajustes_guardados
import com.alejandro.gametrader.recursos.ajustes_idioma
import com.alejandro.gametrader.recursos.ajustes_tema
import com.alejandro.gametrader.recursos.ajustes_titulo
import com.alejandro.gametrader.recursos.acerca_titulo
import com.alejandro.gametrader.recursos.ajustes_version
import com.alejandro.gametrader.recursos.boton_restablecer
import com.alejandro.gametrader.recursos.campo_contrasena_conexion
import com.alejandro.gametrader.recursos.campo_url_servidor
import com.alejandro.gametrader.recursos.campo_usuario_conexion
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.idioma_castellano
import com.alejandro.gametrader.recursos.idioma_gallego
import com.alejandro.gametrader.recursos.idioma_sistema
import com.alejandro.gametrader.recursos.tema_claro
import com.alejandro.gametrader.recursos.tema_oscuro
import com.alejandro.gametrader.recursos.tema_sistema
import com.alejandro.gametrader.recursos.version_desarrollo
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.FilaInterruptor
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Toques en el número de versión que enseñan la sección "Avanzado"
private const val TOQUES_PARA_AVANZADO = 7

// Pantalla de ajustes: apariencia y conexión con el servidor. Se puede abrir también sin sesión,
// desde el login, para configurar la dirección del servidor antes de entrar
@Composable
fun PantallaAjustes(
    alVolver: () -> Unit,
    alBuscarActualizaciones: (() -> Unit)? = null,
    alCambiarContrasena: (() -> Unit)? = null,
    alCambiarEmail: (() -> Unit)? = null,
    alAcercaDe: (() -> Unit)? = null,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { AjustesViewModel(contenedor.preferencias, contenedor.sesion, contenedor.usuarios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.ajustes_titulo), alVolver) }) { margenes ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(margenes)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TituloSeccion(Res.string.ajustes_apariencia)
            Text(stringResource(Res.string.ajustes_tema), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                OpcionRadio(Res.string.tema_sistema, estado.tema == Tema.SISTEMA) { viewModel.cambiarTema(Tema.SISTEMA) }
                OpcionRadio(Res.string.tema_claro, estado.tema == Tema.CLARO) { viewModel.cambiarTema(Tema.CLARO) }
                OpcionRadio(Res.string.tema_oscuro, estado.tema == Tema.OSCURO) { viewModel.cambiarTema(Tema.OSCURO) }
            }
            Text(stringResource(Res.string.ajustes_idioma), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                OpcionRadio(Res.string.idioma_sistema, estado.idioma == Idioma.SISTEMA) { viewModel.cambiarIdioma(Idioma.SISTEMA) }
                OpcionRadio(Res.string.idioma_castellano, estado.idioma == Idioma.CASTELLANO) { viewModel.cambiarIdioma(Idioma.CASTELLANO) }
                OpcionRadio(Res.string.idioma_gallego, estado.idioma == Idioma.GALLEGO) { viewModel.cambiarIdioma(Idioma.GALLEGO) }
            }

            // La cuenta solo se ve con la sesión iniciada
            alCambiarContrasena?.let { abrir ->
                SeparadorRelieve(Modifier.padding(vertical = 8.dp))
                TituloSeccion(Res.string.ajustes_cuenta)
                BotonRelieve(onClick = abrir) { Text(stringResource(Res.string.cambiar_contrasena)) }
                alCambiarEmail?.let { BotonRelieve(onClick = it) { Text(stringResource(Res.string.cambiar_email)) } }
            }

            // El interruptor de la biblioteca solo se ve con la sesión iniciada
            estado.aceptaOfertasBiblioteca?.let { acepta ->
                SeparadorRelieve(Modifier.padding(vertical = 8.dp))
                TituloSeccion(Res.string.ajustes_biblioteca)
                FilaInterruptor(stringResource(Res.string.ajustes_aceptar_ofertas), acepta, viewModel::cambiarAceptaOfertas)
                Text(
                    stringResource(Res.string.ajustes_aceptar_ofertas_explicacion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                estado.errorBiblioteca?.let { Aviso(it.texto(), esError = true) }
            }

            // Solo con la sesión iniciada, en Android y en el ordenador: en iOS la app se actualiza desde la App Store
            alBuscarActualizaciones?.let { buscar ->
                SeparadorRelieve(Modifier.padding(vertical = 8.dp))
                TituloSeccion(Res.string.ajustes_actualizaciones)
                BotonRelieve(onClick = buscar) { Text(stringResource(Res.string.buscar_actualizaciones)) }
            }

            // La conexión con el servidor está escondida: los usuarios no la necesitan, porque la app ya trae la
            // dirección del servidor. Aparece al tocar 7 veces la versión (como las opciones de desarrollador de
            // Android) o si ya se había puesto otra dirección, para poder volver a la de siempre
            var toquesVersion by rememberSaveable { mutableIntStateOf(0) }
            val avanzadoVisible = toquesVersion >= TOQUES_PARA_AVANZADO || estado.urlServidor != URL_SERVIDOR_POR_DEFECTO
            if (avanzadoVisible) {
            SeparadorRelieve(Modifier.padding(vertical = 8.dp))
            var avanzadoAbierto by rememberSaveable { mutableStateOf(false) }
            FilaDesplegable(Res.string.ajustes_avanzado, avanzadoAbierto) { avanzadoAbierto = !avanzadoAbierto }
            AnimatedVisibility(avanzadoAbierto) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.ajustes_conexion), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(Res.string.ajustes_conexion_explicacion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CampoTexto(
                valor = estado.urlServidor,
                alCambiar = viewModel::cambiarUrl,
                etiqueta = stringResource(Res.string.campo_url_servidor),
                error = estado.errorUrl,
                tipoTeclado = KeyboardType.Uri,
            )
            CampoTexto(
                valor = estado.usuario,
                alCambiar = viewModel::cambiarUsuario,
                etiqueta = stringResource(Res.string.campo_usuario_conexion),
                error = null,
                tipoTeclado = KeyboardType.Email,
            )
            CampoContrasena(
                valor = estado.contrasena,
                alCambiar = viewModel::cambiarContrasena,
                etiqueta = stringResource(Res.string.campo_contrasena_conexion),
                error = null,
                accionTeclado = ImeAction.Done,
            )

            if (estado.guardado) Aviso(stringResource(Res.string.ajustes_guardados))
            BotonPrincipal(texto = stringResource(Res.string.guardar), alPulsar = viewModel::guardarConexion)
            BotonTextoRelieve(onClick = viewModel::restablecerConexion, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(Res.string.boton_restablecer))
            }
                }
            }
            }
            alAcercaDe?.let { BotonTextoRelieve(onClick = it, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(Res.string.acerca_titulo)) } }
            Spacer(Modifier.height(8.dp))
            // Número de versión, abajo y discreto. Cada toque cuenta para enseñar "Avanzado"
            Text(
                stringResource(Res.string.ajustes_version, nombreVersionInstalada() ?: stringResource(Res.string.version_desarrollo)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { toquesVersion++ }
                    .padding(8.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// Cabecera de una sección que se abre y se cierra al tocarla, con una flecha que indica si está abierta
@Composable
private fun FilaDesplegable(texto: StringResource, abierta: Boolean, alPulsar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = stringResource(texto), onClick = alPulsar)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(texto), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        Icon(if (abierta) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
    }
}

@Composable
fun TituloSeccion(texto: StringResource) {
    Text(
        stringResource(texto),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp),
    )
}

// Opción de una lista de radio: toda la fila se puede pulsar, no solo el círculo. Va en relieve, como las secciones del
// menú: a ras del fondo, levantada al pasar el ratón y hundida la elegida
@Composable
fun OpcionRadio(texto: StringResource, seleccionada: Boolean, alElegir: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .relieveDeMenu(MaterialTheme.shapes.medium, interaccion, seleccionada)
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = seleccionada, interactionSource = interaccion, indication = null, onClick = alElegir, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = seleccionada, onClick = null, modifier = Modifier.padding(12.dp))
        Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge)
    }
}
