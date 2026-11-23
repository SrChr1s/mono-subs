package com.monosubs.app.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Lo que hace falta de una suscripción para decidir si hay que avisar. */
data class ReminderInput(
    val id: Long,
    val name: String,
    val amount: Amount,
    val info: BillingInfo,
    /** Anticipación propia; null usa la general de Ajustes. */
    val remindDaysBefore: Int?,
)

sealed interface Reminder {
    val subId: Long
    val name: String
    val amount: Amount
    /** Día del cobro, o del fin de la prueba. */
    val date: LocalDate
    val daysUntil: Int
    /** Identifica este aviso puntual: sirve para no repetirlo. */
    val key: String
}

data class ChargeReminder(
    override val subId: Long, override val name: String, override val amount: Amount,
    override val date: LocalDate, override val daysUntil: Int,
) : Reminder {
    override val key get() = "charge:$subId:${date.toEpochDay()}"
}

data class TrialReminder(
    override val subId: Long, override val name: String, override val amount: Amount,
    override val date: LocalDate, override val daysUntil: Int,
) : Reminder {
    override val key get() = "trial:$subId:${date.toEpochDay()}"
}

/**
 * Avisos que corresponde mandar hoy. Se avisa cuando faltan [defaultDaysBefore] días o menos (no solo
 * exactamente ese día), así un día en que el teléfono estuvo apagado no pierde el aviso; [alreadySent]
 * evita repetirlo en las corridas siguientes. Mientras dura una prueba gratis solo se avisa su fin
 * (el primer cobro cae ese mismo día y sería un aviso doble).
 */
fun dueReminders(inputs: List<ReminderInput>, today: LocalDate, defaultDaysBefore: Int, alreadySent: Set<String>): List<Reminder> {
    val due = mutableListOf<Reminder>()
    for (input in inputs) {
        if (input.info.status != SubStatus.ACTIVE) continue
        val window = input.remindDaysBefore ?: defaultDaysBefore

        val trialEnd = input.info.trialEnd?.takeIf { it >= today }
        val reminder: Reminder? = if (trialEnd != null) {
            TrialReminder(input.id, input.name, input.amount, trialEnd, daysBetween(today, trialEnd))
        } else {
            nextChargeDate(input.info, today)?.let { ChargeReminder(input.id, input.name, input.amount, it, daysBetween(today, it)) }
        }
        if (reminder != null && reminder.daysUntil <= window && reminder.key !in alreadySent) due += reminder
    }
    return due.sortedBy { it.date }
}

private fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()

/** Cuánto falta para la próxima vez que el reloj marque [hour]:00 (si ya pasó hoy, mañana). */
fun delayUntilNextRun(hour: Int, now: LocalDateTime): Duration {
    var target = now.toLocalDate().atTime(hour, 0)
    if (!target.isAfter(now)) target = target.plusDays(1)
    return Duration.between(now, target)
}
