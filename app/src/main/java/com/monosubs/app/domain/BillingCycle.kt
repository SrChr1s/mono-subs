package com.monosubs.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CycleUnit { DAY, WEEK, MONTH, YEAR }

enum class SubStatus { ACTIVE, PAUSED, CANCELLED }

/** "Cada [every] [unit]": cada 1 mes, cada 3 meses, cada 2 semanas... */
data class Cycle(val unit: CycleUnit, val every: Int = 1) {
    init {
        require(every >= 1) { "every debe ser al menos 1" }
    }
}

/**
 * Fecha del cobro número [n] (0 = el del ancla). Se calcula siempre desde el ancla y no encadenando
 * cobros: así un ancla al 31/01 da 28/02 y vuelve a 31/03 en vez de arrastrarse al 28.
 */
fun nthChargeDate(anchor: LocalDate, cycle: Cycle, n: Long): LocalDate {
    val steps = n * cycle.every
    return when (cycle.unit) {
        CycleUnit.DAY -> anchor.plusDays(steps)
        CycleUnit.WEEK -> anchor.plusWeeks(steps)
        CycleUnit.MONTH -> anchor.plusMonths(steps)
        CycleUnit.YEAR -> anchor.plusYears(steps)
    }
}

/** Número del primer cobro que cae en [date] o después (0 si [date] es anterior al ancla). */
fun chargeIndexOnOrAfter(anchor: LocalDate, cycle: Cycle, date: LocalDate): Long {
    if (date <= anchor) return 0
    val chrono = when (cycle.unit) {
        CycleUnit.DAY -> ChronoUnit.DAYS
        CycleUnit.WEEK -> ChronoUnit.WEEKS
        CycleUnit.MONTH -> ChronoUnit.MONTHS
        CycleUnit.YEAR -> ChronoUnit.YEARS
    }
    // Estimación por unidades enteras; el recorte de fin de mes puede correrla en uno, así que se ajusta.
    var n = chrono.between(anchor, date) / cycle.every
    while (n > 0 && nthChargeDate(anchor, cycle, n - 1) >= date) n--
    while (nthChargeDate(anchor, cycle, n) < date) n++
    return n
}

fun nextChargeOnOrAfter(anchor: LocalDate, cycle: Cycle, date: LocalDate): LocalDate =
    nthChargeDate(anchor, cycle, chargeIndexOnOrAfter(anchor, cycle, date))

/** Fechas de cobro dentro de [from]..[to], ambos incluidos. */
fun chargesBetween(anchor: LocalDate, cycle: Cycle, from: LocalDate, to: LocalDate): List<LocalDate> {
    if (to < from) return emptyList()
    val dates = ArrayList<LocalDate>()
    var n = chargeIndexOnOrAfter(anchor, cycle, from)
    while (true) {
        val date = nthChargeDate(anchor, cycle, n++)
        if (date > to) break
        dates += date
    }
    return dates
}

/**
 * Lo que cuesta por mes, en centavos, para comparar suscripciones de ciclos distintos y sumar totales.
 * Un año son 12 meses, una semana 52/12 de mes y un día 365/12. Redondea la mitad hacia arriba.
 */
fun monthlyEquivalent(amountCents: Long, cycle: Cycle): Long {
    val k = cycle.every.toLong()
    val (numerator, denominator) = when (cycle.unit) {
        CycleUnit.MONTH -> amountCents to k
        CycleUnit.YEAR -> amountCents to 12 * k
        CycleUnit.WEEK -> amountCents * 52 to 12 * k
        CycleUnit.DAY -> amountCents * 365 to 12 * k
    }
    return (2 * numerator + denominator) / (2 * denominator)
}
