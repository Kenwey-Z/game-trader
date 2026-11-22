package com.alejandro.gametrader.ui.pantallas.ajustes

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_confirmar
import com.alejandro.gametrader.recursos.boton_enviar_codigo
import com.alejandro.gametrader.recursos.boton_reenviar_codigo
import com.alejandro.gametrader.recursos.cambiar_email
import com.alejandro.gametrader.recursos.cambiar_email_cambiado
import com.alejandro.gametrader.recursos.cambiar_email_codigo
import com.alejandro.gametrader.recursos.cambiar_email_explicacion
import com.alejandro.gametrader.recursos.cambiar_email_otro
import com.alejandro.gametrader.recursos.campo_codigo
import com.alejandro.gametrader.recursos.campo_contrasena_actual
import com.alejandro.gametrader.recursos.campo_email_nuevo
import com.alejandro.gametrader.recursos.volver
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla para cambiar el email, que se abre desde Ajustes > Cuenta. Tiene dos pasos (el email nuevo con la
// contraseña, y el código que llega a ese email) y un mensaje final cuando ya está cambiado
@Composable
fun PantallaCambiarEmail(alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { CambiarEmailViewModel(contenedor.sesion) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val sesion by contenedor.sesion.estado.collectAsStateWithLifecycle()
    val emailActual = (sesion as? EstadoSesion.Iniciada)?.usuario?.email.orEmpty()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.cambiar_email), alVolver) }) { margenes ->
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
            when (estado.paso) {
                PasoCambioEmail.PEDIR -> {
                    Explicacion(stringResource(Res.string.cambiar_email_explicacion, emailActual))
                    CampoTexto(
                        valor = estado.emailNuevo,
                        alCambiar = viewModel::cambiarEmail,
                        etiqueta = stringResource(Res.string.campo_email_nuevo),
                        error = estado.errorEmail,
                        tipoTeclado = KeyboardType.Email,
                    )
                    CampoContrasena(
                        valor = estado.contrasena,
                        alCambiar = viewModel::cambiarContrasena,
                        etiqueta = stringResource(Res.string.campo_contrasena_actual),
                        error = estado.errorContrasena,
                        alConfirmar = viewModel::pedir,
                    )
                    estado.error?.let { Aviso(it.texto(), esError = true) }
                    BotonPrincipal(texto = stringResource(Res.string.boton_enviar_codigo), alPulsar = viewModel::pedir, cargando = estado.enviando)
                }
                PasoCambioEmail.CODIGO -> {
                    Explicacion(stringResource(Res.string.cambiar_email_codigo, estado.emailNuevo.trim()))
                    CampoTexto(
                        valor = estado.codigo,
                        alCambiar = viewModel::cambiarCodigo,
                        etiqueta = stringResource(Res.string.campo_codigo),
                        error = estado.errorCodigo,
                        tipoTeclado = KeyboardType.NumberPassword,
                        accionTeclado = ImeAction.Done,
                    )
                    estado.error?.let { Aviso(it.texto(), esError = true) }
                    estado.aviso?.let { Aviso(it.texto()) }
                    BotonPrincipal(texto = stringResource(Res.string.boton_confirmar), alPulsar = viewModel::confirmar, cargando = estado.enviando)
                    BotonTextoRelieve(onClick = viewModel::reenviar, enabled = !estado.enviando) {
                        Text(stringResource(Res.string.boton_reenviar_codigo))
                    }
                    BotonTextoRelieve(onClick = viewModel::volverAPedir, enabled = !estado.enviando) {
                        Text(stringResource(Res.string.cambiar_email_otro))
                    }
                }
                PasoCambioEmail.HECHO -> {
                    Aviso(stringResource(Res.string.cambiar_email_cambiado, estado.emailNuevo))
                    BotonPrincipal(texto = stringResource(Res.string.volver), alPulsar = alVolver)
                }
            }
        }
    }
}

@Composable
private fun Explicacion(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
