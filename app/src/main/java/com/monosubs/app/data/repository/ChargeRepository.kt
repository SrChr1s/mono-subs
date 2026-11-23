package com.monosubs.app.data.repository

import androidx.room.withTransaction
import com.monosubs.app.data.dao.ChargeDao
import com.monosubs.app.data.dao.SubscriptionDao
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.domain.missingChargeDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChargeRepository @Inject constructor(
    private val db: AppDatabase,
    private val dao: ChargeDao,
    private val subscriptionDao: SubscriptionDao,
    private val taxes: TaxRepository,
    private val settings: SettingsRepository,
) {
    fun observeAll(): Flow<List<ChargeEntity>> = dao.observeAll()

    fun observeBySubscription(subscriptionId: Long): Flow<List<ChargeEntity>> = dao.observeBySubscription(subscriptionId)

    /**
     * Registra en el historial los cobros de todas las suscripciones activas que ya ocurrieron y todavía no
     * están. Es seguro llamarla cuantas veces haga falta: al abrir la app y desde el worker diario.
     */
    suspend fun materializeAll(today: LocalDate = LocalDate.now()) = db.withTransaction {
        val totalBp = taxes.totalBp()
        val main = settings.settings.first().mainCurrency
        subscriptionDao.getAll().forEach { materializeFor(it, today, totalBp, main) }
    }

    /** Igual que [materializeAll] pero para una sola suscripción (que ya debe estar guardada). */
    suspend fun materializeFor(sub: SubscriptionEntity, today: LocalDate = LocalDate.now()) =
        materializeFor(sub, today, taxes.totalBp(), settings.settings.first().mainCurrency)

    private suspend fun materializeFor(sub: SubscriptionEntity, today: LocalDate, totalBp: Int, main: String) {
        val existing = dao.datesOf(sub.id).mapTo(HashSet(), LocalDate::ofEpochDay)
        val missing = missingChargeDates(sub.billingInfo(), today, existing)
        if (missing.isEmpty()) return
        // Foto del monto (con los impuestos de hoy) y la moneda: el historial no cambia si después se edita
        // el precio o se modifican los impuestos.
        val taxed = sub.taxed(totalBp, main)
        dao.insertAll(
            missing.map {
                ChargeEntity(subscriptionId = sub.id, date = it.toEpochDay(), amountCents = taxed.total, currency = sub.currency, taxCents = taxed.tax)
            },
        )
    }
}
