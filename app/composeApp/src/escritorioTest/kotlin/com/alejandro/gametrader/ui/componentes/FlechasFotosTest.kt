package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

// En el ordenador, las fotos se pasan con flechas: la de la izquierda no sale en la primera foto, la de la derecha
// no sale en la última, y pulsarlas cambia de foto. Compose las dibuja sin ventana y se pulsan como un usuario
@OptIn(ExperimentalTestApi::class)
class FlechasFotosTest {

    @Test
    fun con_las_flechas_se_pasa_de_una_foto_a_otra() = runComposeUiTest {
        lateinit var paginas: PagerState
        setContent {
            paginas = rememberPagerState { 3 }
            Box(Modifier.size(400.dp, 300.dp)) {
                HorizontalPager(state = paginas) { pagina -> Text("Foto ${pagina + 1}") }
                FlechasFotos(paginas)
            }
        }

        // En la primera foto solo está la flecha de la derecha
        onAllNodesWithContentDescription("Foto anterior").assertCountEquals(0)
        onNodeWithContentDescription("Foto siguiente").performClick()
        waitForIdle()
        assertEquals(1, paginas.currentPage)

        // En la del medio, las dos
        onNodeWithContentDescription("Foto anterior").performClick()
        waitForIdle()
        assertEquals(0, paginas.currentPage)
    }

    @Test
    fun en_la_ultima_foto_no_sale_la_flecha_de_la_derecha() = runComposeUiTest {
        setContent {
            val paginas = rememberPagerState(initialPage = 2) { 3 }
            Box(Modifier.size(400.dp, 300.dp)) {
                HorizontalPager(state = paginas) { pagina -> Text("Foto ${pagina + 1}") }
                FlechasFotos(paginas)
            }
        }

        onAllNodesWithContentDescription("Foto siguiente").assertCountEquals(0)
        onAllNodesWithContentDescription("Foto anterior").assertCountEquals(1)
    }

    @Test
    fun con_una_sola_foto_no_hay_flechas() = runComposeUiTest {
        setContent {
            val paginas = rememberPagerState { 1 }
            Box(Modifier.size(400.dp, 300.dp)) {
                HorizontalPager(state = paginas) { Text("Foto") }
                FlechasFotos(paginas)
            }
        }

        onAllNodesWithContentDescription("Foto anterior").assertCountEquals(0)
        onAllNodesWithContentDescription("Foto siguiente").assertCountEquals(0)
    }
}
