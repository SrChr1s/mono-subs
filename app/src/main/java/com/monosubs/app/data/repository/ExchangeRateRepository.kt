package com.monosubs.app.data.repository

import com.monosubs.app.data.dao.ExchangeRateDao
import com.monosubs.app.data.entity.ExchangeRateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExchangeRateRepository @Inject constructor(private val dao: ExchangeRateDao) {
    /** Moneda -> millonésimas de moneda principal por unidad (ver `Rates`). */
    fun observeMicros(): Flow<Map<String, Long>> =
        dao.observeAll().map { rates -> rates.associate { it.currency to it.microsPerUnit } }

    suspend fun set(currency: String, microsPerUnit: Long) =
        dao.upsert(ExchangeRateEntity(currency, microsPerUnit))

    suspend fun remove(currency: String) = dao.delete(currency)

    /** Las cotizaciones están expresadas en la moneda principal: si esta cambia, dejan de valer. */
    suspend fun clear() = dao.deleteAll()
}
