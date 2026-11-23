package com.monosubs.app.data.repository

import androidx.room.withTransaction
import com.monosubs.app.data.dao.SubscriptionDao
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.domain.SubStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionRepository @Inject constructor(
    private val db: AppDatabase,
    private val dao: SubscriptionDao,
    private val charges: ChargeRepository,
) {
    fun observeAll(): Flow<List<SubscriptionEntity>> = dao.observeAll()

    fun observeById(id: Long): Flow<SubscriptionEntity?> = dao.observeById(id)

    suspend fun getById(id: Long): SubscriptionEntity? = dao.getById(id)

    /** Guarda y registra los cobros que ya hayan ocurrido (una suscripción vieja arranca con su historial). */
    suspend fun save(sub: SubscriptionEntity, today: LocalDate = LocalDate.now()): Long = db.withTransaction {
        val id = if (sub.id == 0L) dao.insert(sub) else { dao.update(sub); sub.id }
        charges.materializeFor(sub.copy(id = id), today)
        id
    }

    /** Borra la suscripción y todo su historial de cobros. Para conservar el historial, usar [cancel]. */
    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun pause(id: Long, today: LocalDate = LocalDate.now()) = settleAndSetStatus(id, SubStatus.PAUSED, today)

    /** Cancela conservando el historial de lo pagado. */
    suspend fun cancel(id: Long, today: LocalDate = LocalDate.now()) = settleAndSetStatus(id, SubStatus.CANCELLED, today)

    /**
     * Reactiva una pausada o cancelada. [nextCharge] pasa a ser el nuevo ancla del ciclo, así los meses
     * en pausa no generan cobros retroactivos. Una prueba gratis vieja ya no aplica.
     */
    suspend fun resume(id: Long, nextCharge: LocalDate, today: LocalDate = LocalDate.now()) = db.withTransaction {
        val sub = dao.getById(id) ?: return@withTransaction
        val resumed = sub.copy(
            status = SubStatus.ACTIVE,
            anchorDate = nextCharge.toEpochDay(),
            trialEndDate = null,
            statusChangedAt = System.currentTimeMillis(),
        )
        dao.update(resumed)
        charges.materializeFor(resumed, today)
    }

    /** Antes de congelar se registran los cobros pendientes: pausar el 20 no puede borrar el cobro del 15. */
    private suspend fun settleAndSetStatus(id: Long, status: SubStatus, today: LocalDate) = db.withTransaction {
        val sub = dao.getById(id) ?: return@withTransaction
        charges.materializeFor(sub, today)
        dao.update(sub.copy(status = status, statusChangedAt = System.currentTimeMillis()))
    }
}
