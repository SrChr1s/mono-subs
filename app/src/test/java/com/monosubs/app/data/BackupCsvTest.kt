package com.monosubs.app.data

import com.monosubs.app.data.backup.BackupCsv
import com.monosubs.app.data.backup.CsvCharge
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BackupCsvTest {
    private val date = LocalDate.of(2026, 11, 5)

    @Test fun `centavos a decimal con punto y dos cifras`() {
        assertEquals("15.99", BackupCsv.centsToDecimal(1599))
        assertEquals("0.05", BackupCsv.centsToDecimal(5))
        assertEquals("25000.00", BackupCsv.centsToDecimal(2_500_000))
        assertEquals("-1.50", BackupCsv.centsToDecimal(-150))
    }

    @Test fun `el csv tiene encabezado y una fila por cobro`() {
        val csv = BackupCsv.toCsv(listOf(CsvCharge(date, "Netflix", "Streaming", 2415, 816, "USD")))
        assertEquals("fecha,suscripcion,categoria,monto,impuestos,moneda\n2026-11-05,Netflix,Streaming,24.15,8.16,USD\n", csv)
    }

    @Test fun `sin cobros solo queda el encabezado`() {
        assertEquals("fecha,suscripcion,categoria,monto,impuestos,moneda\n", BackupCsv.toCsv(emptyList()))
    }

    @Test fun `una suscripcion sin categoria deja el campo vacio`() {
        val csv = BackupCsv.toCsv(listOf(CsvCharge(date, "Otra", null, 100, 0, "ARS")))
        assertEquals("2026-11-05,Otra,,1.00,0.00,ARS", csv.lines()[1])
    }

    @Test fun `escapa comas, comillas y saltos de linea`() {
        assertEquals("\"Uno, dos\"", BackupCsv.csvField("Uno, dos"))
        assertEquals("\"Dice \"\"hola\"\"\"", BackupCsv.csvField("Dice \"hola\""))
        assertEquals("\"a\nb\"", BackupCsv.csvField("a\nb"))
        assertEquals("simple", BackupCsv.csvField("simple"))
    }

    @Test fun `neutraliza los nombres que una planilla leeria como formula`() {
        assertEquals("'=HYPERLINK(\"x\")".let { BackupCsv.csvField(it) }, BackupCsv.textField("=HYPERLINK(\"x\")"))
        assertEquals("'+1", BackupCsv.textField("+1"))
        assertEquals("'-1", BackupCsv.textField("-1"))
        assertEquals("'@cmd", BackupCsv.textField("@cmd"))
        assertEquals("Netflix", BackupCsv.textField("Netflix"))
        assertEquals("", BackupCsv.textField(""))
    }
}
