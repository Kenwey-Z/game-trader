package com.alejandro.gametrader.ui.pantallas.ajustes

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.cambiar_contrasena
import com.alejandro.gametrader.recursos.cambiar_contrasena_explicacion
import com.alejandro.gametrader.recursos.campo_contrasena_actual
import com.alejandro.gametrader.recursos.campo_contrasena_nueva
import com.alejandro.gametrader.recursos.campo_repetir_contrasena
import com.alejandro.gametrader.recursos.contrasena_cambiada
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla para cambiar la contraseña, que se abre desde Ajustes con la sesión iniciada
@Composable
fun PantallaCambiarContrasena(alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { CambiarContrasenaViewModel(contenedor.sesion) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.cambiar_contrasena), alVolver) }) { margenes ->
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
            Text(
                stringResource(Res.string.cambiar_contrasena_explicacion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CampoContrasena(
                valor = estado.actual,
                alCambiar = viewModel::cambiarActual,
                etiqueta = stringResource(Res.string.campo_contrasena_actual),
                error = estado.errorActual,
                accionTeclado = ImeAction.Next,
            )
            CampoContrasena(
                valor = estado.nueva,
                alCambiar = viewModel::cambiarNueva,
                etiqueta = stringResource(Res.string.campo_contrasena_nueva),
                error = estado.errorNueva,
                accionTeclado = ImeAction.Next,
            )
            CampoContrasena(
                valor = estado.repetir,
                alCambiar = viewModel::cambiarRepetir,
                etiqueta = stringResource(Res.string.campo_repetir_contrasena),
                error = estado.errorRepetir,
                alConfirmar = viewModel::guardar,
            )
            estado.error?.let { Aviso(it.texto(), esError = true) }
            if (estado.cambiada) Aviso(stringResource(Res.string.contrasena_cambiada))
            BotonPrincipal(texto = stringResource(Res.string.guardar), alPulsar = viewModel::guardar, cargando = estado.enviando)
        }
    }
}
