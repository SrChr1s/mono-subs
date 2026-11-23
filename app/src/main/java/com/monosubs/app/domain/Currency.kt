package com.monosubs.app.domain

import java.math.BigInteger

/** Un monto en centavos de una moneda concreta. */
data class Amount(val cents: Long, val currency: String)

/**
 * Tipos de cambio manuales hacia la moneda principal. [microsPerUnit] guarda, por moneda, cuántas
 * millonésimas de moneda principal vale una unidad: 1 USD = 1.250 ARS se guarda como 1_250_000_000.
 * Enteros y no Double para que sumar y redondear no acumule error.
 */
data class Rates(val main: String, val microsPerUnit: Map<String, Long>) {
    companion object {
        const val MICROS = 1_000_000L
    }
}

/** Convierte a la moneda principal; null si falta la cotización de [Amount.currency]. */
fun Rates.convert(amount: Amount): Long? {
    if (amount.currency == main) return amount.cents
    val rate = microsPerUnit[amount.currency] ?: return null
    // El producto puede pasar de Long (centavos grandes x cotización alta): se calcula en BigInteger.
    val numerator = BigInteger.valueOf(amount.cents) * BigInteger.valueOf(rate)
    val denominator = BigInteger.valueOf(Rates.MICROS)
    // BigInteger.TWO existe recién desde Android 13 (API 33); la app soporta desde la 26.
    val two = BigInteger.valueOf(2)
    return (numerator * two + denominator).divide(denominator * two).toLong()
}

/** Total convertido y las monedas que no se pudieron convertir (esas quedan fuera de la suma). */
data class ConvertedSum(val cents: Long, val missingCurrencies: Set<String>)

fun Rates.sum(amounts: Iterable<Amount>): ConvertedSum {
    var total = 0L
    val missing = linkedSetOf<String>()
    for (amount in amounts) {
        val converted = convert(amount)
        if (converted == null) missing += amount.currency else total += converted
    }
    return ConvertedSum(total, missing)
}
