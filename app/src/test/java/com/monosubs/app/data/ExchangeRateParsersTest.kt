package com.monosubs.app.data

import com.monosubs.app.data.remote.ExchangeRateParsers
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExchangeRateParsersTest {
    private val dolares = """
        [
          {"moneda":"USD","casa":"oficial","nombre":"Oficial","compra":1595,"venta":1645,"fechaActualizacion":"2026-12-03T18:55:00.000Z"},
          {"moneda":"USD","casa":"blue","nombre":"Blue","compra":1645,"venta":1665,"fechaActualizacion":"2026-12-04T12:00:00.000Z"},
          {"moneda":"USD","casa":"tarjeta","nombre":"Tarjeta","compra":2073.5,"venta":2138.5,"fechaActualizacion":"x"},
          {"moneda":"USD","casa":"cripto","nombre":"Cripto","compra":1,"venta":null}
        ]
    """.trimIndent()

    private val cotizaciones = """
        [
          {"moneda":"USD","casa":"oficial","venta":1645},
          {"moneda":"EUR","casa":"oficial","venta":1752.1322},
          {"moneda":"BRL","casa":"oficial","venta":285.6533}
        ]
    """.trimIndent()

    private val bcra = """
        {"status":200,"results":{"fecha":"2026-12-03","detalle":[
          {"codigoMoneda":"ARS","descripcion":"PESO","tipoPase":0.000618,"tipoCotizacion":0.0},
          {"codigoMoneda":"USD","descripcion":"DOLAR","tipoPase":1.0,"tipoCotizacion":1618.0},
          {"codigoMoneda":"PEN","descripcion":"SOL","tipoPase":0.28,"tipoCotizacion":465.799171},
          {"codigoMoneda":"AUD","descripcion":"DOLAR AUSTRALIA","tipoPase":0.66,"tipoCotizacion":1071.6014}
        ]}}
    """.trimIndent()

    @Test
    fun `lee DolarApi y descarta lo que no tiene precio de venta`() {
        val quotes = ExchangeRateParsers.parseDolarApi(dolares)
        assertEquals(listOf("oficial", "blue", "tarjeta"), quotes.map { it.casa })
        assertEquals(BigDecimal("2138.5"), quotes.last().venta)
    }

    @Test
    fun `lee el BCRA y descarta valores en cero`() {
        val rates = ExchangeRateParsers.parseBcra(bcra)
        assertNull(rates["ARS"])
        assertEquals(BigDecimal("1618.0"), rates["USD"])
        assertEquals(BigDecimal("465.799171"), rates["PEN"])
    }

    @Test
    fun `una respuesta del BCRA sin detalle queda vacia`() {
        assertTrue(ExchangeRateParsers.parseBcra("""{"status":200,"results":{}}""").isEmpty())
    }

    @Test
    fun `el dolar elegido pisa al oficial y a lo del BCRA`() {
        val merged = ExchangeRateParsers.merge(
            bcra = ExchangeRateParsers.parseBcra(bcra),
            official = ExchangeRateParsers.parseDolarApi(cotizaciones),
            dollars = ExchangeRateParsers.parseDolarApi(dolares),
            usdType = "blue",
        )
        assertEquals(BigDecimal("1665"), merged["USD"])
        assertEquals(BigDecimal("1752.1322"), merged["EUR"])
        // PEN solo lo tiene el BCRA; AUD no es una moneda soportada.
        assertEquals(BigDecimal("465.799171"), merged["PEN"])
        assertNull(merged["AUD"])
    }

    @Test
    fun `si DolarApi no responde queda el BCRA como respaldo`() {
        val merged = ExchangeRateParsers.merge(ExchangeRateParsers.parseBcra(bcra), emptyList(), emptyList(), "oficial")
        assertEquals(BigDecimal("1618.0"), merged["USD"])
    }

    @Test
    fun `un tipo de dolar desconocido deja el oficial`() {
        val merged = ExchangeRateParsers.merge(emptyMap(), ExchangeRateParsers.parseDolarApi(cotizaciones), ExchangeRateParsers.parseDolarApi(dolares), "inexistente")
        assertEquals(BigDecimal("1645"), merged["USD"])
    }
}
