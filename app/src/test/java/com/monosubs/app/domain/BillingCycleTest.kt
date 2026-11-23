package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BillingCycleTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val monthly = Cycle(CycleUnit.MONTH)

    @Test fun `mensual desde el 31 recorta a fin de mes y vuelve al 31`() {
        val anchor = d(2026, 1, 31)
        assertEquals(
            listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31), d(2026, 4, 30)),
            (0L..3L).map { nthChargeDate(anchor, monthly, it) },
        )
    }

    @Test fun `cada 3 meses salta de a trimestres`() {
        val anchor = d(2026, 11, 15)
        val quarterly = Cycle(CycleUnit.MONTH, every = 3)
        assertEquals(
            listOf(d(2026, 11, 15), d(2027, 2, 15), d(2027, 5, 15)),
            (0L..2L).map { nthChargeDate(anchor, quarterly, it) },
        )
    }

    @Test fun `anual desde el 29 de febrero cae el 28 y recupera el 29 en bisiesto`() {
        val anchor = d(2024, 2, 29)
        val yearly = Cycle(CycleUnit.YEAR)
        assertEquals(d(2025, 2, 28), nthChargeDate(anchor, yearly, 1))
        assertEquals(d(2028, 2, 29), nthChargeDate(anchor, yearly, 4))
    }

    @Test fun `cada 2 semanas suma 14 dias`() {
        val biweekly = Cycle(CycleUnit.WEEK, every = 2)
        assertEquals(d(2026, 11, 23).plusDays(28), nthChargeDate(d(2026, 11, 23), biweekly, 2))
    }

    @Test fun `el proximo cobro de una fecha que es de cobro es ese mismo dia`() {
        assertEquals(d(2026, 2, 28), nextChargeOnOrAfter(d(2026, 1, 31), monthly, d(2026, 2, 28)))
    }

    @Test fun `un dia despues de un cobro el proximo es el siguiente`() {
        assertEquals(d(2026, 3, 31), nextChargeOnOrAfter(d(2026, 1, 31), monthly, d(2026, 3, 1)))
    }

    @Test fun `antes del ancla el proximo cobro es el ancla`() {
        assertEquals(d(2026, 6, 10), nextChargeOnOrAfter(d(2026, 6, 10), monthly, d(2026, 1, 1)))
    }

    @Test fun `el proximo cobro es correcto aunque pasen muchos anios`() {
        val anchor = d(2020, 1, 31)
        val next = nextChargeOnOrAfter(anchor, monthly, d(2026, 11, 23))
        assertEquals(d(2026, 11, 30), next)
    }

    @Test fun `chargesBetween incluye ambos extremos`() {
        val dates = chargesBetween(d(2026, 1, 15), monthly, d(2026, 2, 15), d(2026, 4, 15))
        assertEquals(listOf(d(2026, 2, 15), d(2026, 3, 15), d(2026, 4, 15)), dates)
    }

    @Test fun `chargesBetween con rango invertido o sin cobros devuelve vacio`() {
        assertTrue(chargesBetween(d(2026, 1, 15), monthly, d(2026, 5, 1), d(2026, 4, 1)).isEmpty())
        assertTrue(chargesBetween(d(2026, 1, 15), monthly, d(2026, 2, 16), d(2026, 3, 14)).isEmpty())
    }

    @Test fun `el equivalente mensual de un mensual es el mismo monto`() {
        assertEquals(1000, monthlyEquivalent(1000, monthly))
    }

    @Test fun `trimestral y anual se reparten en meses`() {
        assertEquals(1000, monthlyEquivalent(3000, Cycle(CycleUnit.MONTH, 3)))
        assertEquals(1000, monthlyEquivalent(12000, Cycle(CycleUnit.YEAR)))
    }

    @Test fun `semanal y diario usan 52 y 365 sobre 12`() {
        assertEquals(4333, monthlyEquivalent(1000, Cycle(CycleUnit.WEEK)))   // 4333,33
        assertEquals(3042, monthlyEquivalent(100, Cycle(CycleUnit.DAY)))     // 3041,67
    }

    @Test fun `el equivalente mensual redondea la mitad hacia arriba`() {
        assertEquals(2, monthlyEquivalent(18, Cycle(CycleUnit.YEAR)))        // 1,5
        assertEquals(833, monthlyEquivalent(10000, Cycle(CycleUnit.YEAR)))   // 833,33
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un ciclo no puede repetirse cada cero`() {
        Cycle(CycleUnit.MONTH, every = 0)
    }
}
