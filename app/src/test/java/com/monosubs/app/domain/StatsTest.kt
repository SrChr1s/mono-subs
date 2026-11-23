package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StatsTest {
    private val today = LocalDate.of(2026, 11, 23)
    private val rates = Rates("ARS", mapOf("USD" to 1_000_000_000L)) // 1 USD = 1.000 ARS

    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun ars(date: LocalDate, cents: Long, category: Long? = null) = DatedAmount(date, Amount(cents, "ARS"), category)
    private fun stats(paid: List<DatedAmount> = emptyList(), projected: List<DatedAmount> = emptyList(), past: Int = 2, future: Int = 2) =
        computeStats(paid, projected, rates, today, past, future)

    @Test fun `la ventana va de los meses pasados al actual y los futuros`() {
        val months = stats().months.map { it.month }
        assertEquals(
            listOf(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12), YearMonth.of(2027, 1)),
            months,
        )
    }

    @Test fun `marca el mes actual y los futuros`() {
        val s = stats()
        assertEquals(listOf(false, false, false, true, true), s.months.map { it.isFuture })
        assertEquals(listOf(false, false, true, false, false), s.months.map { it.isCurrent })
    }

    @Test fun `el mes actual suma lo pagado y lo que falta cobrar`() {
        val s = stats(paid = listOf(ars(d(2026, 11, 10), 1_000)), projected = listOf(ars(d(2026, 11, 28), 500)))
        assertEquals(1_500L, s.months.first { it.isCurrent }.cents)
        assertEquals(1_000L, s.paidCents) // lo proyectado no cuenta como pagado
    }

    @Test fun `convierte las otras monedas y deja fuera las que no tienen cotizacion`() {
        val s = stats(
            paid = listOf(
                DatedAmount(d(2026, 10, 5), Amount(1_000, "USD"), null),
                DatedAmount(d(2026, 10, 6), Amount(500, "EUR"), null),
            ),
        )
        assertEquals(1_000_000L, s.months.first { it.month == YearMonth.of(2026, 10) }.cents)
        assertEquals(setOf("EUR"), s.missingCurrencies)
    }

    @Test fun `ignora los cobros fuera de la ventana`() {
        val s = stats(paid = listOf(ars(d(2026, 1, 1), 9_999)), projected = listOf(ars(d(2028, 1, 1), 9_999)))
        assertEquals(0L, s.paidCents)
        assertTrue(s.months.all { it.cents == 0L })
    }

    @Test fun `agrupa lo pagado por categoria de mayor a menor`() {
        val s = stats(
            paid = listOf(
                ars(d(2026, 9, 1), 100, category = 1), ars(d(2026, 10, 1), 100, category = 1),
                ars(d(2026, 10, 2), 500, category = 2), ars(d(2026, 11, 2), 50),
            ),
        )
        assertEquals(listOf(CategoryPaid(2, 500), CategoryPaid(1, 200), CategoryPaid(null, 50)), s.paidByCategory)
        assertEquals(750L, s.paidCents)
    }

    @Test fun `sin datos todo es cero y sin faltantes`() {
        val s = stats()
        assertEquals(0L, s.paidCents)
        assertTrue(s.paidByCategory.isEmpty())
        assertFalse(s.missingCurrencies.isNotEmpty())
    }
}
