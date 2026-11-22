package com.alejandro.gametrader.ui.pantallas.ajustes

import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.datos.nombreVersionInstalada
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.acerca_creditos
import com.alejandro.gametrader.recursos.acerca_descripcion
import com.alejandro.gametrader.recursos.acerca_libretro
import com.alejandro.gametrader.recursos.acerca_nointro
import com.alejandro.gametrader.recursos.acerca_nota_caratulas
import com.alejandro.gametrader.recursos.acerca_proyecto
import com.alejandro.gametrader.recursos.acerca_redump
import com.alejandro.gametrader.recursos.acerca_titulo
import com.alejandro.gametrader.recursos.ajustes_version
import com.alejandro.gametrader.recursos.app_nombre
import com.alejandro.gametrader.recursos.icono_app
import com.alejandro.gametrader.recursos.version_desarrollo
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// "Acerca de": qué es Game Trader, su versión y los créditos del catálogo de juegos (libretro, No-Intro y Redump),
// con la nota de que las carátulas se usan con fines académicos
@Composable
fun PantallaAcercaDe(alVolver: () -> Unit) {
    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.acerca_titulo), alVolver) }) { margenes ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painterResource(Res.drawable.icono_app),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).align(Alignment.CenterHorizontally),
            )
            Text(
                stringResource(Res.string.app_nombre),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text(
                stringResource(Res.string.ajustes_version, nombreVersionInstalada() ?: stringResource(Res.string.version_desarrollo)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text(stringResource(Res.string.acerca_descripcion), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(Res.string.acerca_proyecto), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SeparadorRelieve(Modifier.padding(vertical = 8.dp))
            Text(stringResource(Res.string.acerca_creditos), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(Res.string.acerca_libretro), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.acerca_nointro), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.acerca_redump), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(Res.string.acerca_nota_caratulas),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
