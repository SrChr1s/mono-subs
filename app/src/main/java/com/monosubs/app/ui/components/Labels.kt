package com.monosubs.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.monosubs.app.R
import com.monosubs.app.domain.Cycle
import com.monosubs.app.domain.CycleUnit
import com.monosubs.app.domain.SubStatus

/** "día/días", "mes/meses"... según [count]. */
@Composable
fun cycleUnitLabel(unit: CycleUnit, count: Int): String = pluralStringResource(
    when (unit) {
        CycleUnit.DAY -> R.plurals.unit_day
        CycleUnit.WEEK -> R.plurals.unit_week
        CycleUnit.MONTH -> R.plurals.unit_month
        CycleUnit.YEAR -> R.plurals.unit_year
    },
    count,
)

/** "cada mes", "cada 3 meses", "cada 2 semanas"... */
@Composable
fun cycleLabel(cycle: Cycle): String = pluralStringResource(
    when (cycle.unit) {
        CycleUnit.DAY -> R.plurals.cycle_every_day
        CycleUnit.WEEK -> R.plurals.cycle_every_week
        CycleUnit.MONTH -> R.plurals.cycle_every_month
        CycleUnit.YEAR -> R.plurals.cycle_every_year
    },
    cycle.every,
    cycle.every,
)

@Composable
fun statusLabel(status: SubStatus): String = stringResource(
    when (status) {
        SubStatus.ACTIVE -> R.string.status_active
        SubStatus.PAUSED -> R.string.status_paused
        SubStatus.CANCELLED -> R.string.status_cancelled
    },
)

/** Anticipación del aviso: null = lo que diga Ajustes (solo en la edición de una suscripción). */
val RemindOptions: List<Int?> = listOf(null, 0, 1, 2, 3, 7)

@Composable
fun remindLabel(days: Int?): String = when (days) {
    null -> stringResource(R.string.remind_default)
    0 -> stringResource(R.string.remind_same_day)
    else -> pluralStringResource(R.plurals.remind_days_before, days, days)
}
