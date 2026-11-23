package com.monosubs.app.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Monedas ofrecidas en la app. Los montos siempre se guardan en centavos (Long). */
val SupportedCurrencies = listOf("ARS", "USD", "EUR", "UYU", "CLP", "BRL", "MXN", "COP", "PEN")

object Money {
    private val locale: Locale = Locale.forLanguageTag("es-AR")
    private val formats = ConcurrentHashMap<String, NumberFormat>()

    private fun format(code: String): NumberFormat = formats.getOrPut(code) {
        NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance(code)
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    /** "$ 1.234,56". Los negativos salen como "-$ 1.234,56". */
    fun format(cents: Long, currencyCode: String = "ARS"): String =
        // NumberFormat no es thread-safe: se sincroniza sobre la instancia cacheada.
        format(currencyCode).let { nf -> synchronized(nf) { nf.format(BigDecimal.valueOf(cents, 2)) } }

    /** Símbolo de la moneda ("$", "US$", "€"...). */
    fun symbol(currencyCode: String): String = Currency.getInstance(currencyCode).getSymbol(locale)

    /** Texto editable: 123456 -> "1234,56"; 123400 -> "1234". Sin separador de miles. */
    fun toInputString(cents: Long): String {
        val abs = kotlin.math.abs(cents)
        val whole = abs / 100
        val frac = (abs % 100).toInt()
        val sign = if (cents < 0) "-" else ""
        return if (frac == 0) "$sign$whole" else "$sign$whole,${frac.toString().padStart(2, '0')}"
    }

    /**
     * Interpreta lo que escribe el usuario ("1.234,56", "1234.5", "$ 1 500", "1.234").
     * Devuelve centavos o null si no es un monto válido.
     * - La coma siempre es decimal.
     * - El punto es decimal solo si lo siguen 1 o 2 dígitos y no hay coma ("12.5"); si no, es de miles.
     */
    fun parseCents(input: String): Long? {
        val cleaned = input.trim().replace(Regex("[\\s$€]|US|[A-Za-z]"), "")
        if (cleaned.isEmpty()) return null
        val negative = cleaned.startsWith("-")
        val body = cleaned.removePrefix("-")
        if (body.isEmpty() || !body.all { it.isDigit() || it == '.' || it == ',' }) return null

        val decimalSep: Char? = when {
            ',' in body -> ','
            '.' in body && body.count { it == '.' } == 1 && body.substringAfter('.').length in 1..2 -> '.'
            else -> null
        }
        val whole: String
        val frac: String
        if (decimalSep != null) {
            val idx = body.lastIndexOf(decimalSep)
            whole = body.substring(0, idx).filter { it.isDigit() }
            frac = body.substring(idx + 1)
            if (!frac.all { it.isDigit() } || frac.length > 2) return null
        } else {
            whole = body.filter { it.isDigit() }
            frac = ""
        }
        if (whole.isEmpty() && frac.isEmpty()) return null
        val wholeValue = if (whole.isEmpty()) 0L else whole.toLongOrNull() ?: return null
        if (wholeValue > Long.MAX_VALUE / 100 - 1) return null
        val cents = wholeValue * 100 + frac.padEnd(2, '0').toLong()
        return if (negative) -cents else cents
    }
}
