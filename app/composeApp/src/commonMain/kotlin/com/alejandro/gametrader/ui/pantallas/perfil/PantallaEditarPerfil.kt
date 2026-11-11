package com.alejandro.gametrader.ui.pantallas.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.campo_ciudad
import com.alejandro.gametrader.recursos.campo_nombre
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.perfil_editar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla para editar el nombre y la ciudad. Al guardar, vuelve al perfil
@Composable
fun PantallaEditarPerfil(alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { EditarPerfilViewModel(contenedor.sesion, contenedor.usuarios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardado) { if (estado.guardado) alVolver() }

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.perfil_editar), alVolver) }) { margenes ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(margenes)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoTexto(
                valor = estado.nombre,
                alCambiar = viewModel::cambiarNombre,
                etiqueta = stringResource(Res.string.campo_nombre),
                error = estado.errorNombre,
            )
            CampoTexto(
                valor = estado.ciudad,
                alCambiar = viewModel::cambiarCiudad,
                etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_ciudad)),
                error = estado.errorCiudad,
                accionTeclado = ImeAction.Done,
            )
            estado.error?.let { Aviso(it.texto(), esError = true) }
            BotonPrincipal(stringResource(Res.string.guardar), viewModel::guardar, cargando = estado.enviando)
        }
    }
}
