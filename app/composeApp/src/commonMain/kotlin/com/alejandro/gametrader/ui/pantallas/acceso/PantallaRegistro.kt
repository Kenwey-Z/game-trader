package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_registrarse
import com.alejandro.gametrader.recursos.campo_ciudad
import com.alejandro.gametrader.recursos.campo_contrasena
import com.alejandro.gametrader.recursos.campo_email
import com.alejandro.gametrader.recursos.campo_nombre
import com.alejandro.gametrader.recursos.campo_nombre_usuario
import com.alejandro.gametrader.recursos.nombre_usuario_disponible
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.campo_repetir_contrasena
import com.alejandro.gametrader.recursos.registro_titulo
import com.alejandro.gametrader.recursos.ya_tienes_cuenta
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoContrasena
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Pantalla de registro: nombre, email, contraseña (dos veces) y ciudad, que es opcional. Al crear la cuenta
// se pasa a la pantalla del código que llega por correo
@Composable
fun PantallaRegistro(alIrALogin: () -> Unit, alIrAAjustes: () -> Unit, alConfirmarEmail: (email: String) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { RegistroViewModel(contenedor.sesion, contenedor.usuarios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Cuenta creada: se abre la pantalla del código que acaba de llegar por correo
    LaunchedEffect(estado.emailPorConfirmar) {
        estado.emailPorConfirmar?.let { email ->
            viewModel.confirmacionAbierta()
            alConfirmarEmail(email)
        }
    }

    MarcoAcceso(alIrAAjustes = alIrAAjustes) {
        Text(stringResource(Res.string.registro_titulo), style = MaterialTheme.typography.headlineMedium)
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
            accionTeclado = ImeAction.Next,
        )
        CampoContrasena(
            valor = estado.repetirContrasena,
            alCambiar = viewModel::cambiarRepetirContrasena,
            etiqueta = stringResource(Res.string.campo_repetir_contrasena),
            error = estado.errorRepetir,
            accionTeclado = ImeAction.Next,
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
        BotonPrincipal(
            texto = stringResource(Res.string.boton_registrarse),
            alPulsar = viewModel::registrarse,
            cargando = estado.enviando,
        )
        BotonTextoRelieve(onClick = alIrALogin) { Text(stringResource(Res.string.ya_tienes_cuenta)) }
    }
}
