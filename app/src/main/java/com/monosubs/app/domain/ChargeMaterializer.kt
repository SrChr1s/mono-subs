package com.monosubs.app.domain

import java.time.LocalDate

/** Lo que importa de una suscripción para calcular sus cobros (sin depender de Room). */
data class BillingInfo(
    val status: SubStatus,
    val anchor: LocalDate,
    val trialEnd: LocalDate?,
    val cycle: Cycle,
)

/**
 * Ancla real del ciclo: con una prueba gratis que termina después del ancla, el primer cobro es el fin
 * de la prueba y el ciclo arranca ahí.
 */
fun BillingInfo.billingAnchor(): LocalDate = trialEnd?.takeIf { it > anchor } ?: anchor

/**
 * Fechas de cobro hasta [today] (inclusive) que todavía no están en el historial ([existing]).
 * Solo las suscripciones activas generan cobros; pausar o cancelar los congela. Es idempotente:
 * llamarla dos veces seguidas con el historial actualizado devuelve vacío.
 */
fun missingChargeDates(info: BillingInfo, today: LocalDate, existing: Set<LocalDate>): List<LocalDate> {
    if (info.status != SubStatus.ACTIVE) return emptyList()
    val start = info.billingAnchor()
    return chargesBetween(start, info.cycle, start, today).filter { it !in existing }
}

/** Próximo cobro desde [today] (hoy cuenta); null si la suscripción no está activa. */
fun nextChargeDate(info: BillingInfo, today: LocalDate): LocalDate? {
    if (info.status != SubStatus.ACTIVE) return null
    return nextChargeOnOrAfter(info.billingAnchor(), info.cycle, today)
}

/** Los próximos [count] cobros desde [today] (hoy cuenta); vacío si la suscripción no está activa. */
fun upcomingCharges(info: BillingInfo, today: LocalDate, count: Int): List<LocalDate> {
    if (info.status != SubStatus.ACTIVE) return emptyList()
    val anchor = info.billingAnchor()
    val first = chargeIndexOnOrAfter(anchor, info.cycle, today)
    return (0 until count).map { nthChargeDate(anchor, info.cycle, first + it) }
}
