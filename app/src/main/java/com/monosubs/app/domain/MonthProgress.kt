package com.monosubs.app.domain

/**
 * Cómo viene el mes en la moneda principal: lo que ya se pagó (días pasados), lo que falta pagar (de hoy
 * al fin de mes) y cuántos cobros son. Lo que no se puede convertir por falta de cotización queda fuera
 * de las sumas; la pantalla ya avisa esas monedas con el resumen general.
 */
data class MonthProgress(val paidCents: Long, val remainingCents: Long, val remainingCount: Int)

fun monthProgress(paid: List<Amount>, remaining: List<Amount>, rates: Rates): MonthProgress =
    MonthProgress(rates.sum(paid).cents, rates.sum(remaining).cents, remaining.size)
