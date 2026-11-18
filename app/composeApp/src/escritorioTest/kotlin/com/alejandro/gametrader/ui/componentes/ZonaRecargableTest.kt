package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

// En el ordenador no hay "deslizar para recargar": es un gesto del dedo, y con el touchpad o arrastrando con el ratón
// el círculo de carga se quedaba a medias arriba, como si la app intentara actualizarse. Las pantallas se ponen al día
// solas al volver a ellas
@OptIn(ExperimentalTestApi::class)
class ZonaRecargableTest {

    @Test
    fun arrastrar_hacia_abajo_no_recarga_ni_ensena_el_circulo() = runComposeUiTest {
        var recargas = 0
        setContent {
            ZonaRecargable(alRecargar = { recargas++ }) {
                LazyColumn(Modifier.fillMaxSize().testTag("lista")) {
                    items(30) { Text("Fila $it", Modifier.height(40.dp)) }
                }
            }
        }
        onNodeWithTag("lista").performTouchInput { swipeDown(startY = top, endY = bottom) }
        waitForIdle()
        assertEquals(0, recargas)
        // Ningún indicador de progreso (el círculo de carga) en pantalla
        assertEquals(0, onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNodes().size)
    }
}
