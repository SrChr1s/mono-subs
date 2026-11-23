package com.monosubs.app.domain

/**
 * Porcentaje entero de cada total sobre la suma, repartido por "mayor resto" para que siempre sumen 100
 * (truncar daba 98 % o 99 %). Si la suma es 0, todos valen 0.
 */
fun percentages(totals: List<Long>): List<Int> {
    val sum = totals.sum()
    if (sum <= 0) return totals.map { 0 }
    val result = totals.map { (it * 100 / sum).toInt() }.toMutableList()
    var left = 100 - result.sum()
    // sortedByDescending es estable: ante un empate gana el primero de la lista.
    for (i in totals.indices.sortedByDescending { (totals[it] * 100) % sum }) {
        if (left <= 0) break
        result[i]++
        left--
    }
    return result
}
