package com.monosubs.app.util

import java.time.LocalDate
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val esAR: Locale = Locale.forLanguageTag("es-AR")

/** "noviembre 2026" */
fun YearMonth.label(): String =
    month.getDisplayName(TextStyle.FULL, esAR).replaceFirstChar { it.titlecase(esAR) } + " $year"

/** "Nov" */
fun YearMonth.shortLabel(): String =
    month.getDisplayName(TextStyle.SHORT, esAR).trimEnd('.').replaceFirstChar { it.titlecase(esAR) }

/** "mié 18 nov"; con el año ("mié 18 nov 2027") cuando no es el actual. */
fun LocalDate.shortDate(today: LocalDate = LocalDate.now()): String {
    val dow = dayOfWeek.getDisplayName(TextStyle.SHORT, esAR).trimEnd('.')
    val mon = month.getDisplayName(TextStyle.SHORT, esAR).trimEnd('.')
    val year = if (year != today.year) " $year" else ""
    return "$dow $dayOfMonth $mon$year"
}

/**
 * Qué tan lejos queda una fecha: "Hoy", "Mañana", "Ayer", "en 5 días", "hace 3 días";
 * pasado el mes, la fecha corta.
 */
fun LocalDate.relativeLabel(today: LocalDate = LocalDate.now()): String {
    val days = ChronoUnit.DAYS.between(today, this)
    return when {
        days == 0L -> "Hoy"
        days == 1L -> "Mañana"
        days == -1L -> "Ayer"
        days in 2..30 -> "en $days días"
        days in -30..-2 -> "hace ${-days} días"
        else -> shortDate(today)
    }
}

/** Fecha local de un instante guardado en milisegundos (createdAt, statusChangedAt). */
fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
