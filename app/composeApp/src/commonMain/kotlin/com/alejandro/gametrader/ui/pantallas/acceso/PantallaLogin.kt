package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.remoto.MotivoCierreSesion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ajustes_titulo
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.aviso_sesion_caducada
import com.alejandro.gametrader.recursos.boton_crear_cuenta
import com.alejandro.gametrader.recursos.boton_entrar
import com.alejandro.gametrader.recursos.campo_contrasena
import com.alejandro.gametrader.recursos.campo_email
import com.alejandro.gametrader.recursos.error_cuenta_bloqueada
import com.alejandro.gametrader.recursos.login_subtitulo
import com.alejandro.gametrader.recursos.login_titulo
import com.alejandro.gametrader.recursos.sin_cuenta
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla de inicio de sesión. Es lo primero que se ve si no hay sesión guardada
@Composable
fun PantallaLogin(
    motivoCierre: MotivoCierreSesion?,
    alIrARegistro: () -> Unit,
    alIrAAjustes: () -> Unit,
    alConfirmarEmail: (email: String) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { LoginViewModel(contenedor.sesion, contenedor.preferencias) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Cuenta sin confirmar: se abre la pantalla del código
    LaunchedEffect(estado.emailPorConfirmar) {
        estado.emailPorConfirmar?.let { email ->
            viewModel.confirmacionAbierta()
            alConfirmarEmail(email)
        }
    }

    MarcoAcceso(alIrAAjustes = alIrAAjustes) {
        Text(stringResource(Res.string.login_titulo), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(Res.string.login_subtitulo),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))

        // Aviso si la API ha cerrado la sesión: token caducado o cuenta bloqueada
        if (motivoCierre != null) {
            Aviso(
                stringResource(
                    if (motivoCierre == MotivoCierreSesion.BLOQUEADA) Res.string.error_cuenta_bloqueada
                    else Res.string.aviso_sesion_caducada,
                ),
            )
        }

        CampoTexto(
            valor = estado.email,
            alCambiar = viewModel::cambiarEmail,
            etiqueta = stringResource(Res.string.campo_email),
            error = estado.errorEmail,
            tipoTeclado = KeyboardType.Email,
        )
        CampoContrasena(
            valor = estado.contrasena,
            alCambiar = viewModel::cambiarContrasena,
            etiqueta = stringResource(Res.string.campo_contrasena),
            error = estado.errorContrasena,
            accionTeclado = ImeAction.Done,
            alConfirmar = viewModel::entrar,
        )
        estado.error?.let { Aviso(it.texto(), esError = true) }
        estado.bloqueo?.let { TarjetaCuentaBloqueada(it, alPedirDesbloqueo = viewModel::abrirDesbloqueo) }
        if (estado.pidiendoDesbloqueo) {
            DialogoDesbloqueo(
                mensaje = estado.mensajeDesbloqueo,
                error = estado.errorMensajeDesbloqueo,
                errorEnvio = estado.errorDesbloqueo,
                enviando = estado.enviandoDesbloqueo,
                alCambiar = viewModel::cambiarMensajeDesbloqueo,
                alEnviar = viewModel::pedirDesbloqueo,
                alCancelar = viewModel::cerrarDesbloqueo,
            )
        }

        BotonPrincipal(
            texto = stringResource(Res.string.boton_entrar),
            alPulsar = viewModel::entrar,
            cargando = estado.enviando,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(Res.string.sin_cuenta), color = MaterialTheme.colorScheme.onSurfaceVariant)
            BotonTextoRelieve(onClick = alIrARegistro) { Text(stringResource(Res.string.boton_crear_cuenta)) }
        }
    }
}

// Estructura común del login y del registro: el nombre de la app arriba, el acceso a Ajustes
// (para poder cambiar el servidor antes de entrar) y el formulario centrado y con scroll
@Composable
fun MarcoAcceso(
    alIrAAjustes: (() -> Unit)?,
    contenido: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        if (alIrAAjustes != null) {
            BotonRedondoRelieve(onClick = alIrAAjustes, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(Res.string.ajustes_titulo))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 56.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            contenido()
        }
    }
}
