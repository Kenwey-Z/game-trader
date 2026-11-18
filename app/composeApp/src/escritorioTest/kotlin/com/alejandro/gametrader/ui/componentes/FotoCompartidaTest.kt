package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.ui.tema.GameTraderTema
import kotlin.test.Test
import kotlin.test.assertEquals

// La foto que "vuela" de la tarjeta al detalle: al abrir el anuncio se hace la transición sin errores, se llega al
// detalle, y la tarjeta ha dejado apuntada su foto para que el detalle la enseñe mientras carga. Se usa el mismo
// mecanismo que la navegación entre pantallas (AnimatedContent dentro de SharedTransitionLayout)
@OptIn(ExperimentalTestApi::class, ExperimentalSharedTransitionApi::class)
class FotoCompartidaTest {

    @Test
    fun al_abrir_un_anuncio_su_foto_pasa_al_detalle() = runComposeUiTest {
        setContent {
            GameTraderTema(modoOscuro = false) {
                var abierto by remember { mutableStateOf(false) }
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalTransicionCompartida provides this) {
                        AnimatedContent(abierto) { enDetalle ->
                            CompositionLocalProvider(LocalAmbitoAnimado provides this) {
                                if (!enDetalle) {
                                    TarjetaAnuncio(
                                        titulo = "Tetris",
                                        plataforma = "Game Boy",
                                        precio = 20.0,
                                        conservacion = EstadoConservacion.BUENO,
                                        incluyeCaja = true,
                                        incluyeManual = false,
                                        urlFoto = "http://servidor/api/fotos/7",
                                        alPulsar = { abierto = true },
                                        anuncioId = 7,
                                        modifier = Modifier.width(220.dp),
                                    )
                                } else {
                                    Column {
                                        Box(Modifier.size(300.dp).fotoCompartida(7))
                                        Text("Detalle del anuncio")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        assertEquals("http://servidor/api/fotos/7", FotosVistas.de(7))
        onNodeWithText("Tetris").performClick()
        waitForIdle()
        onNodeWithText("Detalle del anuncio").assertIsDisplayed()
    }
}
