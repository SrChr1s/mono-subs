package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryTest {
    // 1 USD = 1.000 ARS
    private val rates = Rates("ARS", mapOf("USD" to 1_000_000_000L))
    private val monthly = Cycle(CycleUnit.MONTH)
    private val yearly = Cycle(CycleUnit.YEAR)

    private fun item(cents: Long, currency: String, cycle: Cycle = monthly, category: Long? = null) =
        SummaryItem(Amount(cents, currency), cycle, category)

    @Test fun `suma en la moneda principal convirtiendo las demas`() {
        val s = summarize(listOf(item(10_000, "ARS"), item(1_000, "USD")), rates)   // $ 100 + US$ 10 = $ 10.100
        assertEquals(10_000L + 1_000_000L, s.monthlyCents)
        assertTrue(s.missingCurrencies.isEmpty())
    }

    @Test fun `una anual aporta un doceavo por mes`() {
        val s = summarize(listOf(item(12_000, "ARS", yearly)), rates)
        assertEquals(1_000L, s.monthlyCents)
        assertEquals(12_000L, s.yearlyCents)
    }

    @Test fun `la moneda sin cotizacion queda fuera del total y se informa`() {
        val s = summarize(listOf(item(10_000, "ARS"), item(500, "EUR"), item(700, "EUR")), rates)
        assertEquals(10_000L, s.monthlyCents)
        assertEquals(setOf("EUR"), s.missingCurrencies)
    }

    @Test fun `agrupa por categoria y ordena de mayor a menor`() {
        val s = summarize(
            listOf(item(1_000, "ARS", category = 1), item(5_000, "ARS", category = 2), item(2_000, "ARS", category = 1), item(100, "ARS")),
            rates,
        )
        assertEquals(listOf(CategoryTotal(2, 5_000), CategoryTotal(1, 3_000), CategoryTotal(null, 100)), s.byCategory)
    }

    @Test fun `sin suscripciones todo es cero`() {
        val s = summarize(emptyList(), rates)
        assertEquals(0L, s.monthlyCents)
        assertTrue(s.byCategory.isEmpty())
    }
}
