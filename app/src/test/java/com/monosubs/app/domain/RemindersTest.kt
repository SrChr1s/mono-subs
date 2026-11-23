package com.monosubs.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class RemindersTest {
    private val today = LocalDate.of(2026, 11, 23)
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val monthly = Cycle(CycleUnit.MONTH)

    private fun input(
        id: Long = 1, name: String = "Netflix", anchor: LocalDate, status: SubStatus = SubStatus.ACTIVE,
        trialEnd: LocalDate? = null, remind: Int? = null,
    ) = ReminderInput(id, name, Amount(1599, "USD"), BillingInfo(status, anchor, trialEnd, monthly), remind)

    private fun due(vararg inputs: ReminderInput, default: Int = 1, sent: Set<String> = emptySet()) =
        dueReminders(inputs.toList(), today, default, sent)

    @Test fun `avisa cuando falta exactamente la anticipacion`() {
        val r = due(input(anchor = d(2026, 11, 24))).single()
        assertTrue(r is ChargeReminder)
        assertEquals(1, r.daysUntil)
        assertEquals(d(2026, 11, 24), r.date)
    }

    @Test fun `avisa el mismo dia del cobro`() {
        assertEquals(0, due(input(anchor = d(2026, 11, 23))).single().daysUntil)
    }

    @Test fun `no avisa si falta mas que la anticipacion`() {
        assertTrue(due(input(anchor = d(2026, 11, 28))).isEmpty())
    }

    @Test fun `avisa aunque hayan pasado dias desde que entro en la ventana`() {
        // Con ventana de 3 días y cobro en 2: ya entró en la ventana antes (el teléfono estaba apagado).
        assertEquals(1, due(input(anchor = d(2026, 11, 25), remind = 3)).size)
    }

    @Test fun `la anticipacion propia pisa la general`() {
        val sub = input(anchor = d(2026, 11, 26), remind = 3)
        assertEquals(1, due(sub, default = 1).size)
        assertTrue(due(input(anchor = d(2026, 11, 26), remind = 0), default = 7).isEmpty())
    }

    @Test fun `no repite un aviso ya enviado pero si avisa del cobro siguiente`() {
        val sub = input(anchor = d(2026, 10, 24)) // cobra el 24/11 y después el 24/12
        val first = due(sub).single()
        assertTrue(due(sub, sent = setOf(first.key)).isEmpty())
        // un mes después, la clave del cobro anterior no bloquea el nuevo
        val next = dueReminders(listOf(sub), d(2026, 12, 23), 1, setOf(first.key)).single()
        assertEquals(d(2026, 12, 24), next.date)
    }

    @Test fun `pausadas y canceladas no avisan`() {
        for (status in listOf(SubStatus.PAUSED, SubStatus.CANCELLED)) {
            assertTrue(due(input(anchor = d(2026, 11, 23), status = status)).isEmpty())
        }
    }

    @Test fun `durante la prueba solo avisa el fin de la prueba`() {
        val sub = input(anchor = d(2026, 11, 24), trialEnd = d(2026, 11, 24))
        val r = due(sub).single()
        assertTrue(r is TrialReminder)
        assertEquals(d(2026, 11, 24), r.date)
    }

    @Test fun `terminada la prueba vuelve a avisar los cobros normales`() {
        val sub = input(anchor = d(2026, 10, 24), trialEnd = d(2026, 10, 24))
        assertTrue(due(sub.copy(info = sub.info.copy(anchor = d(2026, 10, 24)))).single() is ChargeReminder)
    }

    @Test fun `ordena por fecha`() {
        val a = input(id = 1, name = "A", anchor = d(2026, 11, 25), remind = 5)
        val b = input(id = 2, name = "B", anchor = d(2026, 11, 24), remind = 5)
        assertEquals(listOf("B", "A"), due(a, b).map { it.name })
    }

    @Test fun `la hora de aviso es hoy si todavia no llego y manana si ya paso`() {
        assertEquals(Duration.ofHours(2), delayUntilNextRun(9, LocalDateTime.of(2026, 11, 23, 7, 0)))
        assertEquals(Duration.ofHours(23), delayUntilNextRun(9, LocalDateTime.of(2026, 11, 23, 10, 0)))
        assertEquals(Duration.ofHours(24), delayUntilNextRun(9, LocalDateTime.of(2026, 11, 23, 9, 0)))
    }
}
