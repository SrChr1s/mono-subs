package com.monosubs.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.ExchangeRateEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.entity.TaxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE archived = 0 ORDER BY name COLLATE NOCASE")
    fun observeActive(): Flow<List<CategoryEntity>>

    /** Incluye las archivadas: una suscripción puede seguir apuntando a una. */
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT COUNT(*) FROM subscriptions WHERE categoryId = :id")
    suspend fun countSubscriptions(id: Long): Int

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    fun observeById(id: Long): Flow<SubscriptionEntity?>

    @Query("SELECT * FROM subscriptions ORDER BY id")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Insert
    suspend fun insert(subscription: SubscriptionEntity): Long

    @Update
    suspend fun update(subscription: SubscriptionEntity)

    /** Borra también el historial de cobros (ON DELETE CASCADE). */
    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(subscriptions: List<SubscriptionEntity>)
}

@Dao
interface ChargeDao {
    @Query("SELECT * FROM charges ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<ChargeEntity>>

    @Query("SELECT * FROM charges WHERE subscriptionId = :subscriptionId ORDER BY date DESC, id DESC")
    fun observeBySubscription(subscriptionId: Long): Flow<List<ChargeEntity>>

    @Query("SELECT date FROM charges WHERE subscriptionId = :subscriptionId")
    suspend fun datesOf(subscriptionId: Long): List<Long>

    /** IGNORE: si el cobro ya existe (índice único) se saltea en vez de fallar. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(charges: List<ChargeEntity>)

    @Query("SELECT * FROM charges ORDER BY date, id")
    suspend fun getAll(): List<ChargeEntity>

    @Query("DELETE FROM charges")
    suspend fun deleteAll()
}

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM exchange_rates ORDER BY currency")
    fun observeAll(): Flow<List<ExchangeRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rate: ExchangeRateEntity)

    @Query("DELETE FROM exchange_rates WHERE currency = :currency")
    suspend fun delete(currency: String)

    @Query("SELECT * FROM exchange_rates ORDER BY currency")
    suspend fun getAll(): List<ExchangeRateEntity>

    @Query("DELETE FROM exchange_rates")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(rates: List<ExchangeRateEntity>)
}

@Dao
interface TaxDao {
    @Query("SELECT * FROM taxes ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<TaxEntity>>

    /** Los impuestos se suman entre sí: el total es la suma de sus porcentajes. */
    @Query("SELECT COALESCE(SUM(basisPoints), 0) FROM taxes")
    fun observeTotalBp(): Flow<Int>

    @Query("SELECT COALESCE(SUM(basisPoints), 0) FROM taxes")
    suspend fun totalBp(): Int

    @Query("SELECT * FROM taxes ORDER BY id")
    suspend fun getAll(): List<TaxEntity>

    @Insert
    suspend fun insert(tax: TaxEntity): Long

    @Update
    suspend fun update(tax: TaxEntity)

    @Query("DELETE FROM taxes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM taxes")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(taxes: List<TaxEntity>)
}
