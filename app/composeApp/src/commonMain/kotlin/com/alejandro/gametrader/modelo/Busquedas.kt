package com.alejandro.gametrader.modelo

// Cuántas búsquedas recientes se guardan en el móvil
const val MAXIMO_BUSQUEDAS_RECIENTES = 10

// Pone una búsqueda la primera de las recientes. Si ya estaba (aunque cambien las mayúsculas), se sube en vez de
// repetirse, y si pasan de 10 se quita la más antigua. Las búsquedas en blanco no se guardan
fun anadirBusqueda(recientes: List<String>, busqueda: String): List<String> {
    val texto = busqueda.trim()
    if (texto.isEmpty()) return recientes
    return (listOf(texto) + recientes.filterNot { it.equals(texto, ignoreCase = true) }).take(MAXIMO_BUSQUEDAS_RECIENTES)
}
