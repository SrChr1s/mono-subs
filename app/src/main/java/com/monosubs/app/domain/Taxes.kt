package com.monosubs.app.domain

import java.math.BigInteger

/** Moneda cuyos cobros llevan impuestos locales (IVA, percepciones...). */
const val TAXED_CURRENCY = "USD"

/** Tope razonable para un porcentaje cargado a mano: 1000 % (los porcentajes se guardan en puntos básicos). */
const val MAX_TAX_BP = 100_000

private const val BP = 10_000L

/** Un monto base más los impuestos que se le suman. */
data class TaxedAmount(val base: Long, val tax: Long) {
    val total: Long get() = base + tax
}

/**
 * Los impuestos aplican a las suscripciones en USD, y solo si la moneda principal no es USD: quien cobra
 * y muestra todo en USD no tiene un recargo local que sumar.
 */
fun taxesApply(currency: String, main: String): Boolean = currency == TAXED_CURRENCY && main != TAXED_CURRENCY

/**
 * Suma [totalBp] puntos básicos (2100 = 21 %) al monto, con redondeo half-up. Los impuestos cargados se
 * suman entre sí y se aplican todos sobre el precio base: 21 % + 30 % son 51 %, no un 57,3 % compuesto.
 */
fun withTaxes(cents: Long, totalBp: Int): TaxedAmount {
    if (totalBp <= 0) return TaxedAmount(cents, 0)
    // BigInteger.TWO existe recién desde Android 13 (API 33); la app soporta desde la 26.
    val two = BigInteger.valueOf(2)
    val tax = (BigInteger.valueOf(cents) * BigInteger.valueOf(totalBp.toLong()) * two + BigInteger.valueOf(BP))
        .divide(BigInteger.valueOf(BP) * two)
    return TaxedAmount(cents, tax.toLong())
}

/** Monto efectivo de un cobro: con impuestos si corresponde ([includeTaxes] y moneda USD frente a otra principal). */
fun applyTaxes(amount: Amount, includeTaxes: Boolean, totalBp: Int, main: String): TaxedAmount =
    if (includeTaxes && taxesApply(amount.currency, main)) withTaxes(amount.cents, totalBp) else TaxedAmount(amount.cents, 0)
