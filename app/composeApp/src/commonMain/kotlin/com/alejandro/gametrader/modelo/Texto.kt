package com.alejandro.gametrader.modelo

// Ayudas para textos con emoticonos. Un emoticono ocupa dos "caracteres" de Kotlin (un par sustituto) y a veces lleva
// detrás modificadores (tono de piel, variante de color) o se une a otros con un "unión de ancho cero" (👨‍👩‍👧).
// Cortar un texto por la mitad de uno de ellos deja un símbolo roto

private const val UNION_ANCHO_CERO = '‍'

// Recorta el texto a [maximo] caracteres sin partir un emoticono: si el corte cae en medio de uno, lo deja fuera entero
fun String.recortar(maximo: Int): String {
    if (length <= maximo) return this
    var fin = maximo
    // No dejar la mitad de un par sustituto
    if (fin > 0 && this[fin - 1].isHighSurrogate()) fin--
    // Si lo que sigue al corte pertenece al mismo emoticono (modificador o unión), se quita el emoticono entero
    while (fin > 0 && fin < length && continuaEmoticono(fin)) {
        fin = inicioDelSimbolo(fin - 1)
    }
    return substring(0, fin)
}

// El primer símbolo del texto (una letra o un emoticono entero), para la inicial del avatar
fun String.primerSimbolo(): String {
    val texto = trim()
    if (texto.isEmpty()) return ""
    var fin = if (texto[0].isHighSurrogate() && texto.length > 1) 2 else 1
    while (fin < texto.length && texto.continuaEmoticono(fin)) {
        fin += if (texto[fin].isHighSurrogate() && fin + 1 < texto.length) 2 else 1
        // Lo que va después de una unión de ancho cero también forma parte del emoticono
        if (texto[fin - 1] == UNION_ANCHO_CERO && fin < texto.length) {
            fin += if (texto[fin].isHighSurrogate() && fin + 1 < texto.length) 2 else 1
        }
    }
    return texto.substring(0, fin)
}

// Si el carácter en [posicion] continúa el emoticono anterior: un selector de variante (️), un tono de piel, una unión
// de ancho cero, o lo que va justo después de una unión
private fun String.continuaEmoticono(posicion: Int): Boolean {
    val actual = this[posicion]
    if (actual == '️' || actual == '︎' || actual == UNION_ANCHO_CERO) return true
    if (posicion > 0 && this[posicion - 1] == UNION_ANCHO_CERO) return true
    // Tonos de piel: U+1F3FB a U+1F3FF, que en Kotlin son \uD83C seguido de \uDFFB..\uDFFF
    return actual == '\uD83C' && posicion + 1 < length && this[posicion + 1] in '\uDFFB'..'\uDFFF'
}

// Dónde empieza el símbolo que contiene la posición [posicion] (retrocede si es la segunda mitad de un par)
private fun String.inicioDelSimbolo(posicion: Int): Int =
    if (posicion > 0 && this[posicion].isLowSurrogate() && this[posicion - 1].isHighSurrogate()) posicion - 1 else posicion
