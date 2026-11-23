package com.monosubs.app.data.repository

import com.monosubs.app.data.dao.CategoryDao
import com.monosubs.app.data.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Resultado de quitar una categoría: se borró, o se archivó porque todavía tiene suscripciones. */
enum class RemoveResult { Deleted, Archived }

@Singleton
class CategoryRepository @Inject constructor(private val dao: CategoryDao) {
    fun observeActive(): Flow<List<CategoryEntity>> = dao.observeActive()

    fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    suspend fun getById(id: Long): CategoryEntity? = dao.getById(id)

    suspend fun save(category: CategoryEntity): Long =
        if (category.id == 0L) dao.insert(category) else { dao.update(category); category.id }

    /** Con suscripciones se archiva para no dejarlas huérfanas; sin ellas se borra. */
    suspend fun remove(id: Long): RemoveResult {
        val category = dao.getById(id) ?: return RemoveResult.Deleted
        return if (dao.countSubscriptions(id) > 0) {
            dao.update(category.copy(archived = true)); RemoveResult.Archived
        } else {
            dao.delete(id); RemoveResult.Deleted
        }
    }
}
