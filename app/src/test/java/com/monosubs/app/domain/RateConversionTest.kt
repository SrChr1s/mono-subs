package com.monosubs.app.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RateConversionTest {
    private val ars = mapOf(
        "USD" to BigDecimal("1645"),
        "EUR" to BigDecimal("1752.1322"),
        "CLP" to BigDecimal("1.5698"),
    )

    @Test
    fun `con pesos como moneda principal la cotizacion es la de la API`() {
        val micros = crossRates(ars, "ARS")
        assertEquals(1_645_000_000L, micros["USD"])
        assertEquals(1_752_132_200L, micros["EUR"])
        assertEquals(1_569_800L, micros["CLP"])
        assertNull(micros["ARS"])
    }

    @Test
    fun `con otra moneda principal se cruza por los pesos`() {
        val micros = crossRates(ars, "USD")
        assertNull(micros["USD"])
        // 1 EUR = 1752,1322 / 1645 USD
        assertEquals(1_065_126L, micros["EUR"])
        // 1 ARS = 1 / 1645 USD
        assertEquals(608L, micros["ARS"])
    }

    @Test
    fun `si falta la moneda principal no se puede cruzar`() {
        assertTrue(crossRates(ars, "MXN").isEmpty())
    }

    @Test
    fun `ignora valores no positivos`() {
        val micros = crossRates(mapOf("USD" to BigDecimal.ZERO, "EUR" to BigDecimal("1000")), "ARS")
        assertNull(micros["USD"])
        assertEquals(1_000_000_000L, micros["EUR"])
    }
}
