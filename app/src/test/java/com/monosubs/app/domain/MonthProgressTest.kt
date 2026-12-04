package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MonthProgressTest {
    // 1 USD = 1.000 ARS
    private val rates = Rates("ARS", mapOf("USD" to 1_000_000_000L))

    @Test
    fun `convierte lo pagado y lo pendiente a la moneda principal`() {
        val progress = monthProgress(
            paid = listOf(Amount(500_00, "ARS")),
            remaining = listOf(Amount(20_00, "USD"), Amount(300_00, "ARS")),
            rates = rates,
        )
        assertEquals(500_00L, progress.paidCents)
        assertEquals(20_000_00L + 300_00L, progress.remainingCents)
        assertEquals(2, progress.remainingCount)
    }

    @Test
    fun `sin cobros pendientes no falta nada`() {
        val progress = monthProgress(paid = listOf(Amount(100_00, "ARS")), remaining = emptyList(), rates = rates)
        assertEquals(0L, progress.remainingCents)
        assertEquals(0, progress.remainingCount)
    }

    @Test
    fun `una moneda sin cotizacion no entra en la suma`() {
        val progress = monthProgress(paid = emptyList(), remaining = listOf(Amount(10_00, "EUR"), Amount(5_00, "ARS")), rates = rates)
        assertEquals(5_00L, progress.remainingCents)
    }
}
