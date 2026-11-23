package com.monosubs.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    private fun norm(s: String) = s.replace(' ', ' ').replace(' ', ' ')

    @Test fun `parsea enteros`() {
        assertEquals(150_000L, Money.parseCents("1500"))
        assertEquals(0L, Money.parseCents("0"))
    }

    @Test fun `la coma siempre es decimal`() {
        assertEquals(123_456L, Money.parseCents("1.234,56"))
        assertEquals(123_450L, Money.parseCents("1234,5"))
        assertEquals(50L, Money.parseCents(",5"))
    }

    @Test fun `el punto es decimal con 1 o 2 digitos y miles con 3`() {
        assertEquals(1_250L, Money.parseCents("12.5"))
        assertEquals(1_205L, Money.parseCents("12.05"))
        assertEquals(123_400L, Money.parseCents("1.234"))
        assertEquals(123_456_700L, Money.parseCents("1.234.567"))
    }

    @Test fun `ignora simbolo y espacios`() {
        assertEquals(150_000L, Money.parseCents("$ 1 500"))
        assertEquals(150_050L, Money.parseCents("  1.500,50 "))
    }

    @Test fun `entradas invalidas devuelven null`() {
        assertNull(Money.parseCents(""))
        assertNull(Money.parseCents("abc"))
        assertNull(Money.parseCents("1,234"))        // más de 2 decimales
        assertNull(Money.parseCents("-"))
        assertNull(Money.parseCents("99999999999999999999"))
    }

    @Test fun `negativos`() {
        assertEquals(-5_000L, Money.parseCents("-50"))
    }

    @Test fun `toInputString ida y vuelta`() {
        listOf(0L, 5L, 100L, 123_456L, 123_400L, 1_000_000_000L).forEach {
            assertEquals(it, Money.parseCents(Money.toInputString(it)))
        }
        assertEquals("1234,56", Money.toInputString(123_456))
        assertEquals("1234", Money.toInputString(123_400))
        assertEquals("0,05", Money.toInputString(5))
    }

    @Test fun `formatea en pesos argentinos`() {
        assertEquals("$ 1.234,56", norm(Money.format(123_456, "ARS")))
        assertEquals("$ 0,05", norm(Money.format(5, "ARS")))
        assertEquals("-$ 10,00", norm(Money.format(-1_000, "ARS")))
    }
}
