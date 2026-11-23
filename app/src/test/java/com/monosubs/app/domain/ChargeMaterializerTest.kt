package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChargeMaterializerTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val monthly = Cycle(CycleUnit.MONTH)

    private fun info(
        anchor: LocalDate,
        status: SubStatus = SubStatus.ACTIVE,
        trialEnd: LocalDate? = null,
        cycle: Cycle = monthly,
    ) = BillingInfo(status, anchor, trialEnd, cycle)

    @Test fun `una suscripcion activa genera los cobros desde el ancla hasta hoy inclusive`() {
        val missing = missingChargeDates(info(d(2026, 9, 23)), today = d(2026, 11, 23), existing = emptySet())
        assertEquals(listOf(d(2026, 9, 23), d(2026, 10, 23), d(2026, 11, 23)), missing)
    }

    @Test fun `es idempotente porque no repite lo que ya esta en el historial`() {
        val sub = info(d(2026, 9, 23))
        val first = missingChargeDates(sub, d(2026, 11, 23), emptySet())
        assertTrue(missingChargeDates(sub, d(2026, 11, 23), first.toSet()).isEmpty())
    }

    @Test fun `solo completa los huecos y los cobros nuevos`() {
        val existing = setOf(d(2026, 9, 23), d(2026, 10, 23))
        val missing = missingChargeDates(info(d(2026, 9, 23)), d(2026, 12, 24), existing)
        assertEquals(listOf(d(2026, 11, 23), d(2026, 12, 23)), missing)
    }

    @Test fun `pausada o cancelada no genera cobros`() {
        for (status in listOf(SubStatus.PAUSED, SubStatus.CANCELLED)) {
            assertTrue(missingChargeDates(info(d(2026, 1, 1), status), d(2026, 11, 23), emptySet()).isEmpty())
        }
    }

    @Test fun `un ancla futura no genera nada todavia`() {
        assertTrue(missingChargeDates(info(d(2026, 12, 1)), d(2026, 11, 23), emptySet()).isEmpty())
    }

    @Test fun `la prueba gratis corre el primer cobro al fin de la prueba`() {
        val sub = info(d(2026, 11, 1), trialEnd = d(2026, 12, 15))
        assertTrue(missingChargeDates(sub, d(2026, 12, 10), emptySet()).isEmpty())
        assertEquals(listOf(d(2026, 12, 15)), missingChargeDates(sub, d(2026, 12, 20), emptySet()))
        // y el ciclo sigue desde el fin de la prueba, no desde el ancla original
        assertEquals(d(2027, 1, 15), nextChargeDate(sub, d(2026, 12, 16)))
    }

    @Test fun `una prueba que termina antes del ancla no cambia nada`() {
        val sub = info(d(2026, 11, 20), trialEnd = d(2026, 11, 1))
        assertEquals(d(2026, 11, 20), sub.billingAnchor())
    }

    @Test fun `al reanudar el nuevo ancla no regenera los cobros del periodo pausado`() {
        val old = setOf(d(2026, 6, 5), d(2026, 7, 5)) // cobrado antes de pausar
        val resumed = info(d(2026, 12, 20))           // se reanuda con cobro el 20/12
        assertTrue(missingChargeDates(resumed, d(2026, 12, 19), old).isEmpty())
        assertEquals(listOf(d(2026, 12, 20)), missingChargeDates(resumed, d(2026, 12, 20), old))
    }

    @Test fun `el proximo cobro cuenta hoy y es null si no esta activa`() {
        val sub = info(d(2026, 1, 23))
        assertEquals(d(2026, 11, 23), nextChargeDate(sub, d(2026, 11, 23)))
        assertEquals(d(2026, 12, 23), nextChargeDate(sub, d(2026, 11, 24)))
        assertNull(nextChargeDate(info(d(2026, 1, 23), SubStatus.PAUSED), d(2026, 11, 23)))
        assertNull(nextChargeDate(info(d(2026, 1, 23), SubStatus.CANCELLED), d(2026, 11, 23)))
    }

    @Test fun `los proximos cobros arrancan hoy si hoy es dia de cobro`() {
        val sub = info(d(2026, 1, 31))
        assertEquals(
            listOf(d(2026, 11, 30), d(2026, 12, 31), d(2027, 1, 31)),
            upcomingCharges(sub, d(2026, 11, 23), 3),
        )
        assertEquals(d(2026, 11, 30), upcomingCharges(sub, d(2026, 11, 30), 1).single())
    }

    @Test fun `una pausada no tiene proximos cobros`() {
        assertTrue(upcomingCharges(info(d(2026, 1, 31), SubStatus.PAUSED), d(2026, 11, 23), 3).isEmpty())
    }
}
