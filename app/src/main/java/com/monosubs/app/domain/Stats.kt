package com.monosubs.app.domain

import java.time.LocalDate
import java.time.YearMonth

/** Un cobro (ya pagado o proyectado) con lo necesario para agruparlo. */
data class DatedAmount(val date: LocalDate, val amount: Amount, val categoryId: Long?)

/** Total de un mes en la moneda principal. [isFuture] = proyección de cobros que todavía no ocurrieron. */
data class MonthTotal(val month: YearMonth, val cents: Long, val isFuture: Boolean, val isCurrent: Boolean)

data class CategoryPaid(val categoryId: Long?, val cents: Long)

data class StatsSummary(
    /** Del más viejo al más nuevo: [pastMonths] anteriores, el actual y [futureMonths] proyectados. */
    val months: List<MonthTotal>,
    /** Lo efectivamente pagado desde el primer mes de la ventana hasta hoy. */
    val paidCents: Long,
    val paidByCategory: List<CategoryPaid>,
    /** Monedas sin cotización: esos cobros quedan fuera de todos los totales. */
    val missingCurrencies: Set<String>,
)

/**
 * Estadísticas en la moneda principal. [paid] es el historial de cobros ya registrados y [projected] los
 * cobros futuros calculados desde las suscripciones activas. El mes actual suma ambos: lo que ya se pagó
 * más lo que falta cobrar. Todo se convierte con las cotizaciones de hoy (no se guarda la histórica).
 */
fun computeStats(
    paid: List<DatedAmount>,
    projected: List<DatedAmount>,
    rates: Rates,
    today: LocalDate,
    pastMonths: Int,
    futureMonths: Int,
): StatsSummary {
    val current = YearMonth.from(today)
    val first = current.minusMonths(pastMonths.toLong())
    val last = current.plusMonths(futureMonths.toLong())
    val totals = LinkedHashMap<YearMonth, Long>().apply {
        var m = first
        while (m <= last) { put(m, 0L); m = m.plusMonths(1) }
    }
    val missing = linkedSetOf<String>()
    var paidCents = 0L
    val byCategory = LinkedHashMap<Long?, Long>()

    fun add(item: DatedAmount, isPaid: Boolean) {
        val month = YearMonth.from(item.date)
        if (month !in totals) return
        val converted = rates.convert(item.amount)
        if (converted == null) { missing += item.amount.currency; return }
        totals.merge(month, converted, Long::plus)
        if (isPaid) {
            paidCents += converted
            byCategory.merge(item.categoryId, converted, Long::plus)
        }
    }
    paid.forEach { add(it, isPaid = true) }
    projected.forEach { add(it, isPaid = false) }

    return StatsSummary(
        months = totals.map { (month, cents) -> MonthTotal(month, cents, isFuture = month > current, isCurrent = month == current) },
        paidCents = paidCents,
        paidByCategory = byCategory.map { (id, cents) -> CategoryPaid(id, cents) }.sortedByDescending { it.cents },
        missingCurrencies = missing,
    )
}
