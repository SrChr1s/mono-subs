package com.monosubs.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateFormatTest {
    @Test fun `entero simple`() = assertEquals(1_250_000_000L, RateFormat.parseMicros("1250"))

    @Test fun `punto de miles y coma decimal`() = assertEquals(1_250_500_000L, RateFormat.parseMicros("1.250,5"))

    @Test fun `punto con tres digitos es separador de miles`() = assertEquals(1_250_000_000L, RateFormat.parseMicros("1.250"))

    @Test fun `punto decimal cuando no son tres digitos`() {
        assertEquals(1_250_500_000L, RateFormat.parseMicros("1250.5"))
        assertEquals(12_500_000L, RateFormat.parseMicros("12.5"))
        assertEquals(1_250_000L, RateFormat.parseMicros("1.25"))
    }

    @Test fun `cotizaciones menores a uno`() {
        assertEquals(1_200L, RateFormat.parseMicros("0.0012"))
        assertEquals(830L, RateFormat.parseMicros("0,00083"))
        assertEquals(1_000L, RateFormat.parseMicros("0.001"))   // cero antes del punto: decimal, no miles
    }

    @Test fun `rechaza lo que no es un numero positivo`() {
        assertNull(RateFormat.parseMicros(""))
        assertNull(RateFormat.parseMicros("abc"))
        assertNull(RateFormat.parseMicros("0"))
        assertNull(RateFormat.parseMicros("1,2,3"))
        assertNull(RateFormat.parseMicros("1,1234567"))   // más de 6 decimales
    }

    @Test fun `formatea sin ceros de mas`() {
        assertEquals("1250", RateFormat.formatMicros(1_250_000_000L))
        assertEquals("1250,5", RateFormat.formatMicros(1_250_500_000L))
        assertEquals("0,00083", RateFormat.formatMicros(830L))
    }

    @Test fun `formatear y volver a leer da lo mismo`() {
        for (micros in listOf(1_250_000_000L, 1_250_500_000L, 830L, 1L, 999_999_999_999L)) {
            assertEquals(micros, RateFormat.parseMicros(RateFormat.formatMicros(micros)))
        }
    }
}
