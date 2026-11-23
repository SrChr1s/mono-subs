package com.monosubs.app.data.repository

import com.monosubs.app.data.dao.TaxDao
import com.monosubs.app.data.entity.TaxEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaxRepository @Inject constructor(private val dao: TaxDao) {
    fun observeAll(): Flow<List<TaxEntity>> = dao.observeAll()

    /** Suma de los porcentajes cargados, en puntos básicos. Se vuelve a calcular cada vez que cambia la lista. */
    fun observeTotalBp(): Flow<Int> = dao.observeTotalBp()

    suspend fun totalBp(): Int = dao.totalBp()

    suspend fun save(tax: TaxEntity): Long =
        if (tax.id == 0L) dao.insert(tax) else { dao.update(tax); tax.id }

    suspend fun remove(id: Long) = dao.delete(id)
}
