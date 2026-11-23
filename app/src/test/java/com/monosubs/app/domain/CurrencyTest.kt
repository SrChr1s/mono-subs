package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyTest {
    // 1 USD = 1.250 ARS
    private val rates = Rates(main = "ARS", microsPerUnit = mapOf("USD" to 1_250_000_000L))

    @Test fun `la moneda principal no se convierte`() {
        assertEquals(4500_00L, rates.convert(Amount(4500_00, "ARS")))
    }

    @Test fun `convierte con el tipo de cambio cargado`() {
        // US$ 9,99 x 1.250 = $ 12.487,50
        assertEquals(1_248_750L, rates.convert(Amount(999, "USD")))
    }

    @Test fun `sin cotizacion devuelve null en vez de inventar un valor`() {
        assertNull(rates.convert(Amount(1000, "EUR")))
    }

    @Test fun `redondea la mitad hacia arriba`() {
        val r = Rates("ARS", mapOf("USD" to 1_500_000L, "EUR" to 1_400_000L))
        assertEquals(2L, r.convert(Amount(1, "USD")))   // 1,5
        assertEquals(1L, r.convert(Amount(1, "EUR")))   // 1,4
    }

    @Test fun `no desborda con montos grandes y cotizaciones altas`() {
        // 1e13 centavos x 1.250: el producto intermedio supera Long.MAX_VALUE.
        assertEquals(12_500_000_000_000_000L, rates.convert(Amount(10_000_000_000_000L, "USD")))
    }

    @Test fun `la suma convierte lo que puede y reporta las monedas faltantes`() {
        val sum = rates.sum(listOf(Amount(1000, "ARS"), Amount(1000, "USD"), Amount(500, "EUR"), Amount(700, "EUR")))
        assertEquals(1000L + 1_250_000L, sum.cents)
        assertEquals(setOf("EUR"), sum.missingCurrencies)
    }

    @Test fun `la suma de nada es cero sin faltantes`() {
        val sum = rates.sum(emptyList())
        assertEquals(0L, sum.cents)
        assertEquals(emptySet<String>(), sum.missingCurrencies)
    }
}
