package com.monosubs.app.data.remote

import com.monosubs.app.domain.DEFAULT_USD_RATE_TYPE
import com.monosubs.app.util.SupportedCurrencies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.IOException
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/** Una línea de DolarApi: cuánto vale [moneda] en pesos para la [casa] (oficial, blue, tarjeta...). */
data class DolarQuote(val moneda: String, val casa: String, val venta: BigDecimal)

/** Lectura de las respuestas JSON, sin red, para poder probarla. Los números se leen como BigDecimal: sin error de Double. */
object ExchangeRateParsers {
    private val json = Json { ignoreUnknownKeys = true }

    /** `[{"moneda":"USD","casa":"oficial","venta":1645,...}]`; ignora lo que venga sin precio de venta válido. */
    fun parseDolarApi(body: String): List<DolarQuote> =
        json.parseToJsonElement(body).jsonArray.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val venta = item.decimal("venta")?.takeIf { it.signum() > 0 } ?: return@mapNotNull null
            val moneda = (item["moneda"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            val casa = (item["casa"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            DolarQuote(moneda, casa, venta)
        }

    /** BCRA: `{"results":{"detalle":[{"codigoMoneda":"USD","tipoCotizacion":1618.0},...]}}` -> código a pesos por unidad. */
    fun parseBcra(body: String): Map<String, BigDecimal> {
        val detail = json.parseToJsonElement(body).jsonObject["results"]?.jsonObject?.get("detalle")?.jsonArray ?: return emptyMap()
        return detail.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val code = (item["codigoMoneda"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            val value = item.decimal("tipoCotizacion")?.takeIf { it.signum() > 0 } ?: return@mapNotNull null
            code to value
        }.toMap()
    }

    /**
     * Junta las fuentes en "pesos por unidad" de cada moneda soportada. El BCRA cubre casi todas y es el
     * respaldo; DolarApi (cotización oficial de venta) lo pisa; y el dólar sale del tipo que eligió el usuario.
     */
    fun merge(
        bcra: Map<String, BigDecimal>,
        official: List<DolarQuote>,
        dollars: List<DolarQuote>,
        usdType: String,
    ): Map<String, BigDecimal> {
        val result = HashMap(bcra)
        official.filter { it.casa == "oficial" }.forEach { result[it.moneda] = it.venta }
        (dollars.firstOrNull { it.moneda == "USD" && it.casa == usdType })?.let { result["USD"] = it.venta }
        result.remove("ARS")
        return result.filterKeys { it in SupportedCurrencies }
    }

    private fun JsonObject.decimal(key: String): BigDecimal? = (this[key] as? JsonPrimitive)?.content?.toBigDecimalOrNull()
}

/** Cliente de las cotizaciones: DolarApi y la API de estadísticas cambiarias del BCRA. */
@Singleton
class ExchangeRateApi @Inject constructor() {
    /**
     * Pesos por unidad de cada moneda soportada. Las tres consultas van en paralelo y cada una puede fallar
     * sin tirar abajo a las otras; solo se falla (IOException) si no se consiguió ninguna cotización.
     */
    suspend fun fetchArsPerUnit(usdType: String = DEFAULT_USD_RATE_TYPE): Map<String, BigDecimal> = coroutineScope {
        val bcra = async { attempt { ExchangeRateParsers.parseBcra(get(BCRA_URL)) } }
        val official = async { attempt { ExchangeRateParsers.parseDolarApi(get("$DOLAR_API/cotizaciones")) } }
        val dollars = async { attempt { ExchangeRateParsers.parseDolarApi(get("$DOLAR_API/dolares")) } }
        val merged = ExchangeRateParsers.merge(bcra.await().orEmpty(), official.await().orEmpty(), dollars.await().orEmpty(), usdType)
        if (merged.isEmpty()) throw IOException("No se pudo obtener ninguna cotización")
        merged
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // red caída, HTTP de error o JSON inesperado: esa fuente queda afuera
        }

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode} en $url")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val DOLAR_API = "https://dolarapi.com/v1"
        const val BCRA_URL = "https://api.bcra.gob.ar/estadisticascambiarias/v1.0/Cotizaciones"
        const val TIMEOUT_MS = 8_000
    }
}
