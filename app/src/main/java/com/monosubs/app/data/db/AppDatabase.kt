package com.monosubs.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.monosubs.app.data.dao.CategoryDao
import com.monosubs.app.data.dao.ChargeDao
import com.monosubs.app.data.dao.ExchangeRateDao
import com.monosubs.app.data.dao.SubscriptionDao
import com.monosubs.app.data.dao.TaxDao
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.ExchangeRateEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.entity.TaxEntity

@Database(
    entities = [CategoryEntity::class, SubscriptionEntity::class, ChargeEntity::class, ExchangeRateEntity::class, TaxEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun chargeDao(): ChargeDao
    abstract fun exchangeRateDao(): ExchangeRateDao
    abstract fun taxDao(): TaxDao

    companion object {
        const val NAME = "mono_subs.db"
    }
}
