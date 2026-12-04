package com.monosubs.app.data.repository

import androidx.room.withTransaction
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.entity.ExchangeRateEntity
import com.monosubs.app.data.remote.ExchangeRateApi
import com.monosubs.app.domain.crossRates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val STALE_AFTER_MS = 6L * 60 * 60 * 1000

/** Baja las cotizaciones de la API y las guarda (respecto de la moneda principal) para usarlas también sin conexión. */
@Singleton
class ExchangeRateSyncer @Inject constructor(
    private val api: ExchangeRateApi,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val mutex = Mutex()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** true si se actualizó; false si no hubo conexión o la API no devolvió lo necesario. */
    suspend fun refresh(): Boolean = mutex.withLock {
        val before = settings.settings.first()
        val arsPerUnit = try {
            api.fetchArsPerUnit(before.usdRateType)
        } catch (e: IOException) {
            return false
        }
        val micros = crossRates(arsPerUnit, before.mainCurrency)
        // Si mientras se bajaba cambió la moneda principal o el tipo de dólar, esto ya no vale.
        val after = settings.settings.first()
        if (micros.isEmpty() || after.mainCurrency != before.mainCurrency || after.usdRateType != before.usdRateType) return false
        db.withTransaction {
            db.exchangeRateDao().deleteAll()
            db.exchangeRateDao().insertAll(micros.map { (code, value) -> ExchangeRateEntity(code, value) })
        }
        settings.setRatesSyncedAt(System.currentTimeMillis())
        true
    }

    /** Al abrir la app: solo baja si no hay cotizaciones o tienen más de unas horas. */
    suspend fun refreshIfStale() {
        val current = settings.settings.first()
        val age = System.currentTimeMillis() - current.ratesSyncedAt
        if (current.ratesSyncedAt == 0L || age !in 0 until STALE_AFTER_MS) refresh()
    }

    /** Para cambios de ajustes: sigue aunque la pantalla se cierre. */
    fun refreshInBackground() {
        appScope.launch { refresh() }
    }
}
