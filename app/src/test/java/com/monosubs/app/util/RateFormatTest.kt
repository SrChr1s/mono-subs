package com.monosubs.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RateFormatTest {
    @Test fun `entero sin decimales`() = assertEquals("1250", RateFormat.formatMicros(1_250_000_000L))

    @Test fun `formatea sin ceros de mas`() {
        assertEquals("1250,5", RateFormat.formatMicros(1_250_500_000L))
        assertEquals("1,5698", RateFormat.formatMicros(1_569_800L))
    }

    @Test fun `cotizaciones menores a uno`() = assertEquals("0,000608", RateFormat.formatMicros(608L))
}
