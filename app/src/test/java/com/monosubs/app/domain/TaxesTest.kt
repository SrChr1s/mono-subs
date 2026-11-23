package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxesTest {
    @Test fun `los impuestos aplican a USD cuando la principal es otra`() {
        assertTrue(taxesApply("USD", "ARS"))
        assertTrue(taxesApply("USD", "EUR"))
    }

    @Test fun `no aplican si la suscripcion no es en USD`() {
        assertFalse(taxesApply("ARS", "ARS"))
        assertFalse(taxesApply("EUR", "ARS"))
    }

    @Test fun `no aplican si la principal tambien es USD`() {
        assertFalse(taxesApply("USD", "USD"))
    }

    @Test fun `suma el porcentaje sobre el precio base`() {
        val t = withTaxes(1_599, 2_100) // US$ 15,99 + 21 %
        assertEquals(336L, t.tax)       // 335,79 -> 336 (half-up)
        assertEquals(1_935L, t.total)
        assertEquals(1_599L, t.base)
    }

    @Test fun `21 mas 30 son 51 por ciento y no un compuesto`() {
        // base 10.000 (US$ 100): 5.100 de impuestos; compuesto serían 5.730
        assertEquals(5_100L, withTaxes(10_000, 2_100 + 3_000).tax)
    }

    @Test fun `el redondeo es half-up`() {
        assertEquals(1L, withTaxes(5, 1_000).tax)  // 0,5 -> 1
        assertEquals(0L, withTaxes(4, 1_000).tax)  // 0,4 -> 0
        assertEquals(1L, withTaxes(14, 1_000).tax) // 1,4 -> 1
        assertEquals(2L, withTaxes(15, 1_000).tax) // 1,5 -> 2
    }

    @Test fun `sin impuestos cargados el monto no cambia`() {
        assertEquals(TaxedAmount(1_599, 0), withTaxes(1_599, 0))
        assertEquals(TaxedAmount(1_599, 0), withTaxes(1_599, -5))
    }

    @Test fun `aguanta montos enormes sin desbordar`() {
        val t = withTaxes(Long.MAX_VALUE / 100_000, MAX_TAX_BP)
        assertTrue(t.tax > 0 && t.total > t.base)
    }

    @Test fun `el monto efectivo suma impuestos solo si el interruptor esta activo y corresponde`() {
        val usd = Amount(1_000, "USD")
        assertEquals(TaxedAmount(1_000, 510), applyTaxes(usd, includeTaxes = true, totalBp = 5_100, main = "ARS"))
        assertEquals(TaxedAmount(1_000, 0), applyTaxes(usd, includeTaxes = false, totalBp = 5_100, main = "ARS"))
        assertEquals(TaxedAmount(1_000, 0), applyTaxes(usd, includeTaxes = true, totalBp = 5_100, main = "USD"))
        assertEquals(TaxedAmount(1_000, 0), applyTaxes(Amount(1_000, "ARS"), includeTaxes = true, totalBp = 5_100, main = "ARS"))
    }
}
