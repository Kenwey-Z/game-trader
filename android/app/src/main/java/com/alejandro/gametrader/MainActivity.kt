package com.alejandro.gametrader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.theme.GameTraderTheme
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inbox
import com.alejandro.gametrader.data.anunciosPrueba
import com.alejandro.gametrader.ui.components.TarjetaAnuncio

enum class Seccion(@StringRes val titulo: Int, val icono: ImageVector) {
    INICIO(R.string.nav_inicio, Icons.Filled.Home),
    FAVORITOS(R.string.nav_favoritos, Icons.Filled.Favorite),
    VENDER(R.string.nav_vender, Icons.Filled.AddCircle),
    BUZON(R.string.nav_buzon, Icons.Filled.Inbox),
    PERFIL(R.string.nav_perfil, Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val sistemaOscuro = isSystemInDarkTheme()
            var modoOscuro by rememberSaveable { mutableStateOf(sistemaOscuro) }

            GameTraderTheme(darkTheme = modoOscuro) {
                GameTraderApp(
                    modoOscuro = modoOscuro,
                    onCambiarModo = { modoOscuro = it }
                )
            }
        }
    }
}

@Composable
fun GameTraderApp(modoOscuro: Boolean, onCambiarModo: (Boolean) -> Unit) {
    var seccionActual by rememberSaveable { mutableStateOf(Seccion.INICIO) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                Seccion.entries.forEach { seccion ->
                    NavigationBarItem(
                        selected = seccion == seccionActual,
                        onClick = { seccionActual = seccion },
                        icon = { Icon(seccion.icono, contentDescription = null) },
                        label = { Text(stringResource(seccion.titulo)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when (seccionActual) {
                Seccion.INICIO -> PantallaInicio()
                Seccion.PERFIL -> PantallaPerfil(modoOscuro, onCambiarModo)
                else -> PantallaVacia(stringResource(seccionActual.titulo))
            }
        }
    }
}

@Composable
fun PantallaVacia(titulo: String) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.proximamente),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PantallaInicio() {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(anunciosPrueba) { anuncio ->
            TarjetaAnuncio(anuncio)
        }
    }
}

@Composable
fun PantallaPerfil(modoOscuro: Boolean, onCambiarModo: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            text = stringResource(R.string.nav_perfil),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.modo_oscuro),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = modoOscuro, onCheckedChange = onCambiarModo)
        }
    }
}