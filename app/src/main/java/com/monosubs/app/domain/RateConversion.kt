package com.monosubs.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Tipos de dólar que ofrece DolarApi (su `casa`), en el orden en que se muestran. */
val UsdRateTypes = listOf("oficial", "mayorista", "bolsa", "contadoconliqui", "blue", "cripto", "tarjeta")
const val DEFAULT_USD_RATE_TYPE = "oficial"

/**
 * Las APIs cotizan todo en pesos (cuántos ARS vale una unidad). Los tipos de cambio de la app se guardan
 * respecto de la moneda principal ([Rates]), así que acá se pasa de "ARS por unidad" a "[main] por unidad":
 * el cruce de dos monedas es el cociente de sus valores en pesos. Si falta el valor de la moneda
 * principal no hay forma de cruzar y el resultado es vacío.
 */
fun crossRates(arsPerUnit: Map<String, BigDecimal>, main: String): Map<String, Long> {
    val all = arsPerUnit + ("ARS" to BigDecimal.ONE)
    val mainInArs = all[main]?.takeIf { it.signum() > 0 } ?: return emptyMap()
    val micros = BigDecimal(Rates.MICROS)
    return all.mapNotNull { (code, ars) ->
        if (code == main || ars.signum() <= 0) return@mapNotNull null
        val perUnit = ars.divide(mainInArs, 12, RoundingMode.HALF_UP) * micros
        // Un valor que redondea a 0 no sirve como cotización.
        perUnit.setScale(0, RoundingMode.HALF_UP).toLong().takeIf { it > 0 }?.let { code to it }
    }.toMap()
}
