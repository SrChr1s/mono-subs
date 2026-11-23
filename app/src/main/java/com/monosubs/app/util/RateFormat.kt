package com.monosubs.app.util

import com.monosubs.app.domain.Rates

/** Lectura y escritura de tipos de cambio como texto ("1.250,5") <-> millonésimas (`Rates.MICROS`). */
object RateFormat {
    private const val DECIMALS = 6

    /**
     * Interpreta lo que escribe el usuario. La coma siempre es decimal. El punto es decimal salvo que
     * separe miles ("1.250"): eso pasa si le siguen exactamente 3 dígitos y la parte entera no es 0.
     * Devuelve null si no es un número positivo válido.
     */
    fun parseMicros(input: String): Long? {
        val s = input.trim().replace(" ", "")
        if (s.isEmpty() || !s.all { it.isDigit() || it == '.' || it == ',' }) return null
        if (s.count { it == ',' } > 1) return null
        val decimalSep: Char? = when {
            ',' in s -> ','
            s.count { it == '.' } == 1 && (s.substringAfter('.').length != 3 || s.substringBefore('.') == "0") -> '.'
            else -> null
        }
        val whole: String
        val frac: String
        if (decimalSep != null) {
            val i = s.lastIndexOf(decimalSep)
            whole = s.substring(0, i).filter(Char::isDigit)
            frac = s.substring(i + 1)
            if (frac.any { !it.isDigit() } || frac.length > DECIMALS) return null
        } else {
            whole = s.filter(Char::isDigit)
            frac = ""
        }
        if (whole.isEmpty() && frac.isEmpty()) return null
        val w = if (whole.isEmpty()) 0L else whole.toLongOrNull() ?: return null
        if (w > Long.MAX_VALUE / Rates.MICROS - 1) return null
        return (w * Rates.MICROS + frac.padEnd(DECIMALS, '0').toLong()).takeIf { it > 0 }
    }

    /** 1_250_000_000 -> "1250"; 1_250_500_000 -> "1250,5". Sin separador de miles (es lo que se edita). */
    fun formatMicros(micros: Long): String {
        val whole = micros / Rates.MICROS
        val frac = (micros % Rates.MICROS).toString().padStart(DECIMALS, '0').trimEnd('0')
        return if (frac.isEmpty()) "$whole" else "$whole,$frac"
    }
}
