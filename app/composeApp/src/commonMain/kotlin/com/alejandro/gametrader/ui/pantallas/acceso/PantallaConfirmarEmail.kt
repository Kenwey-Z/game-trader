package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_confirmar
import com.alejandro.gametrader.recursos.boton_reenviar_codigo
import com.alejandro.gametrader.recursos.campo_codigo
import com.alejandro.gametrader.recursos.confirmar_explicacion
import com.alejandro.gametrader.recursos.confirmar_titulo
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla del código de confirmación que llega por correo, tras registrarse o al intentar entrar con una cuenta
// sin confirmar. Al confirmar, la sesión empieza y la app pasa sola a Inicio
@Composable
fun PantallaConfirmarEmail(email: String) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "confirmar-$email") { ConfirmarEmailViewModel(email, contenedor.sesion) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    MarcoAcceso(alIrAAjustes = null) {
        Text(stringResource(Res.string.confirmar_titulo), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(Res.string.confirmar_explicacion, email), style = MaterialTheme.typography.bodyLarge)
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
        BotonTextoRelieve(onClick = viewModel::reenviar, enabled = !estado.reenviando) {
            Text(stringResource(Res.string.boton_reenviar_codigo))
        }
    }
}
