package com.monosubs.app.util

import com.monosubs.app.domain.Rates

/** Muestra un tipo de cambio guardado en millonésimas (`Rates.MICROS`) como texto ("1250,5"). */
object RateFormat {
    private const val DECIMALS = 6

    /** 1_250_000_000 -> "1250"; 1_250_500_000 -> "1250,5"; 1_569_800 -> "1,5698". Sin ceros de más. */
    fun formatMicros(micros: Long): String {
        val whole = micros / Rates.MICROS
        val frac = (micros % Rates.MICROS).toString().padStart(DECIMALS, '0').trimEnd('0')
        return if (frac.isEmpty()) "$whole" else "$whole,$frac"
    }
}
