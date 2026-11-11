package com.alejandro.gametrader.ui.pantallas.ajustes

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.Idioma
import com.alejandro.gametrader.datos.Tema
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ajustes_aceptar_ofertas
import com.alejandro.gametrader.recursos.ajustes_aceptar_ofertas_explicacion
import com.alejandro.gametrader.recursos.ajustes_apariencia
import com.alejandro.gametrader.recursos.ajustes_biblioteca
import com.alejandro.gametrader.recursos.ajustes_conexion
import com.alejandro.gametrader.recursos.ajustes_conexion_explicacion
import com.alejandro.gametrader.recursos.ajustes_guardados
import com.alejandro.gametrader.recursos.ajustes_idioma
import com.alejandro.gametrader.recursos.ajustes_tema
import com.alejandro.gametrader.recursos.ajustes_titulo
import com.alejandro.gametrader.recursos.boton_probar_conexion
import com.alejandro.gametrader.recursos.boton_restablecer
import com.alejandro.gametrader.recursos.campo_contrasena_conexion
import com.alejandro.gametrader.recursos.campo_url_servidor
import com.alejandro.gametrader.recursos.campo_usuario_conexion
import com.alejandro.gametrader.recursos.conexion_correcta
import com.alejandro.gametrader.recursos.conexion_probando
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.idioma_castellano
import com.alejandro.gametrader.recursos.idioma_gallego
import com.alejandro.gametrader.recursos.idioma_sistema
import com.alejandro.gametrader.recursos.tema_claro
import com.alejandro.gametrader.recursos.tema_oscuro
import com.alejandro.gametrader.recursos.tema_sistema
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.FilaInterruptor
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Pantalla de ajustes: apariencia y conexión con el servidor. Se puede abrir también sin sesión,
// desde el login, para configurar la dirección del servidor antes de entrar
@Composable
fun PantallaAjustes(alVolver: () -> Unit) {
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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .widthIn(max = 640.dp),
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

            // El interruptor de la biblioteca solo se ve con la sesión iniciada
            estado.aceptaOfertasBiblioteca?.let { acepta ->
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                TituloSeccion(Res.string.ajustes_biblioteca)
                FilaInterruptor(stringResource(Res.string.ajustes_aceptar_ofertas), acepta, viewModel::cambiarAceptaOfertas)
                Text(
                    stringResource(Res.string.ajustes_aceptar_ofertas_explicacion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                estado.errorBiblioteca?.let { Aviso(it.texto(), esError = true) }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            TituloSeccion(Res.string.ajustes_conexion)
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

            ResultadoPrueba(estado.prueba)
            if (estado.guardado) Aviso(stringResource(Res.string.ajustes_guardados))

            OutlinedButton(onClick = viewModel::probarConexion, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.boton_probar_conexion))
            }
            BotonPrincipal(texto = stringResource(Res.string.guardar), alPulsar = viewModel::guardarConexion)
            TextButton(onClick = viewModel::restablecerConexion, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(Res.string.boton_restablecer))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ResultadoPrueba(prueba: PruebaConexion?) {
    when (prueba) {
        null -> Unit
        PruebaConexion.Probando -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(12.dp))
            Text(stringResource(Res.string.conexion_probando))
        }
        is PruebaConexion.Correcta -> Aviso(stringResource(Res.string.conexion_correcta, prueba.nombre, prueba.version))
        is PruebaConexion.Fallida -> Aviso(prueba.mensaje.texto(), esError = true)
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

// Opción de una lista de radio: toda la fila se puede pulsar, no solo el círculo
@Composable
fun OpcionRadio(texto: StringResource, seleccionada: Boolean, alElegir: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = alElegir, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = seleccionada, onClick = null, modifier = Modifier.padding(12.dp))
        Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge)
    }
}
