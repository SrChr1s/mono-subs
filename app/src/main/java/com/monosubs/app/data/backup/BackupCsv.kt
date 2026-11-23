package com.monosubs.app.data.backup

import java.time.LocalDate

/** Un cobro del historial con los nombres ya resueltos, listo para una fila del CSV. */
data class CsvCharge(
    val date: LocalDate,
    val subscription: String,
    val category: String?,
    /** Total pagado, impuestos incluidos. */
    val amountCents: Long,
    /** De [amountCents], cuánto fueron impuestos. */
    val taxCents: Long,
    val currency: String,
)

object BackupCsv {
    fun toCsv(rows: List<CsvCharge>): String = buildString {
        append("fecha,suscripcion,categoria,monto,impuestos,moneda\n")
        rows.forEach { r ->
            append(
                listOf(
                    r.date.toString(),
                    textField(r.subscription),
                    textField(r.category.orEmpty()),
                    centsToDecimal(r.amountCents),
                    centsToDecimal(r.taxCents),
                    r.currency,
                ).joinToString(","),
            )
            append('\n')
        }
    }

    /** Siempre con punto y dos decimales, sin separador de miles: lo lee cualquier planilla. */
    fun centsToDecimal(cents: Long): String {
        val abs = kotlin.math.abs(cents)
        return "${if (cents < 0) "-" else ""}${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
    }

    /**
     * Campo de texto libre. Si empieza con = + - @ las planillas lo interpretan como fórmula (un nombre de
     * suscripción así podría ejecutar algo al abrir el archivo), así que se antepone una comilla simple.
     */
    fun textField(value: String): String {
        val safe = if (value.firstOrNull() in FORMULA_STARTS) "'$value" else value
        return csvField(safe)
    }

    /** RFC 4180: comillas si hay coma, comilla o salto de línea. */
    fun csvField(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')
}
