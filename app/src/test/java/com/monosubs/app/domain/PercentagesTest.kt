package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PercentagesTest {
    @Test fun `siempre suman 100`() {
        val p = percentages(listOf(33_000, 15_000, 8_000, 4_500))
        assertEquals(100, p.sum())
        assertEquals(listOf(55, 25, 13, 7), p)
    }

    @Test fun `tres partes iguales reparten el resto al primero`() {
        assertEquals(listOf(34, 33, 33), percentages(listOf(1, 1, 1)))
    }

    @Test fun `una sola categoria es 100`() {
        assertEquals(listOf(100), percentages(listOf(12_345)))
    }

    @Test fun `sin gastos todo es cero`() {
        assertEquals(listOf(0, 0), percentages(listOf(0, 0)))
        assertEquals(emptyList<Int>(), percentages(emptyList()))
    }

    @Test fun `una porcion diminuta no desaparece del total`() {
        val p = percentages(listOf(99_999, 1))
        assertEquals(100, p.sum())
    }
}
