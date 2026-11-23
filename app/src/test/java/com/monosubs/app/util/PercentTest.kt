package com.monosubs.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PercentTest {
    @Test fun `formatea sin ceros de mas`() {
        assertEquals("21 %", Percent.format(2_100))
        assertEquals("7,5 %", Percent.format(750))
        assertEquals("7,25 %", Percent.format(725))
        assertEquals("0,05 %", Percent.format(5))
        assertEquals("0 %", Percent.format(0))
    }

    @Test fun `el texto editable no lleva simbolo ni ceros de mas`() {
        assertEquals("21", Percent.toInput(2_100))
        assertEquals("7,5", Percent.toInput(750))
        assertEquals("7,25", Percent.toInput(725))
    }

    @Test fun `interpreta lo que escribe el usuario`() {
        assertEquals(2_100, Percent.parseBp("21"))
        assertEquals(750, Percent.parseBp("7,5"))
        assertEquals(750, Percent.parseBp("7.5"))
        assertEquals(725, Percent.parseBp("7,25 %"))
        assertEquals(5_100, Percent.parseBp(" 51% "))
    }

    @Test fun `rechaza lo que no es un porcentaje valido`() {
        assertNull(Percent.parseBp(""))
        assertNull(Percent.parseBp("abc"))
        assertNull(Percent.parseBp("-5"))
        assertNull(Percent.parseBp("7,255"))
    }

    @Test fun `ida y vuelta`() {
        for (bp in listOf(100, 725, 750, 2_100, 5_100, 100_000)) assertEquals(bp, Percent.parseBp(Percent.toInput(bp)))
    }
}
