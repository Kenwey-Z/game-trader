package com.alejandro.gametrader.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.nunito_extranegrita
import com.alejandro.gametrader.recursos.nunito_media
import com.alejandro.gametrader.recursos.nunito_negrita
import com.alejandro.gametrader.recursos.nunito_normal
import com.alejandro.gametrader.recursos.nunito_seminegrita
import org.jetbrains.compose.resources.Font

// Letra de toda la app: Nunito, una letra redondeada y cercana, con licencia libre (app/licencias).
// Va dentro de la app en cinco pesos, así que se ve igual en todos los móviles
@Composable
private fun familiaNunito() = FontFamily(
    Font(Res.font.nunito_normal, FontWeight.Normal),
    Font(Res.font.nunito_media, FontWeight.Medium),
    Font(Res.font.nunito_seminegrita, FontWeight.SemiBold),
    Font(Res.font.nunito_negrita, FontWeight.Bold),
    Font(Res.font.nunito_extranegrita, FontWeight.ExtraBold),
)

// Escala de textos de Material 3 con Nunito: titulares en negrita y textos en normal
@Composable
fun tipografiaApp(): Typography {
    val nunito = familiaNunito()
    fun estilo(peso: FontWeight, tamano: Int, alto: Int, espaciado: Double = 0.0) = TextStyle(
        fontFamily = nunito,
        fontWeight = peso,
        fontSize = tamano.sp,
        lineHeight = alto.sp,
        letterSpacing = espaciado.sp,
    )
    return Typography(
        displayLarge = estilo(FontWeight.ExtraBold, 57, 64),
        displayMedium = estilo(FontWeight.ExtraBold, 45, 52),
        displaySmall = estilo(FontWeight.ExtraBold, 36, 44),
        headlineLarge = estilo(FontWeight.ExtraBold, 32, 40),
        headlineMedium = estilo(FontWeight.ExtraBold, 28, 36),
        headlineSmall = estilo(FontWeight.Bold, 24, 32),
        titleLarge = estilo(FontWeight.Bold, 22, 28),
        titleMedium = estilo(FontWeight.Bold, 17, 24),
        titleSmall = estilo(FontWeight.Bold, 15, 20),
        bodyLarge = estilo(FontWeight.Normal, 16, 24, 0.2),
        bodyMedium = estilo(FontWeight.Normal, 14, 20, 0.2),
        bodySmall = estilo(FontWeight.Normal, 12, 16, 0.3),
        labelLarge = estilo(FontWeight.Bold, 15, 20, 0.1),
        labelMedium = estilo(FontWeight.SemiBold, 13, 16, 0.3),
        labelSmall = estilo(FontWeight.SemiBold, 11, 16, 0.4),
    )
}
