package com.alejandro.gametrader.ui.tema

import androidx.compose.runtime.Composable

// Pone los iconos de la barra de estado (hora, batería...) en oscuro o en claro según el tema de la app,
// para que se lean bien aunque el tema de la app no sea el del sistema
@Composable
expect fun AjustarBarrasSistema(modoOscuro: Boolean)
