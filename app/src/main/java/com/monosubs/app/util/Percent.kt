package com.monosubs.app.util

/** Porcentajes en puntos básicos (2100 = 21 %): se escriben y leen con la misma lógica de dos decimales que los montos. */
object Percent {
    /** 2100 -> "21 %", 750 -> "7,5 %", 725 -> "7,25 %". */
    fun format(bp: Int): String {
        val whole = bp / 100
        val frac = bp % 100
        val text = when {
            frac == 0 -> "$whole"
            frac % 10 == 0 -> "$whole,${frac / 10}"
            else -> "$whole,${frac.toString().padStart(2, '0')}"
        }
        return "$text %"
    }

    /** Texto editable ("21", "7,5"): como un monto, sin el símbolo. */
    fun toInput(bp: Int): String = Money.toInputString(bp.toLong()).let { if (it.contains(',') && it.endsWith("0")) it.dropLast(1) else it }

    /** "21", "7,5", "7.25" -> puntos básicos; null si no es un número válido o es negativo. */
    fun parseBp(input: String): Int? {
        val cleaned = input.replace("%", "")
        val bp = Money.parseCents(cleaned) ?: return null
        return if (bp < 0 || bp > Int.MAX_VALUE) null else bp.toInt()
    }
}
