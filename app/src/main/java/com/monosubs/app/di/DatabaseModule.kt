package com.monosubs.app.di

import android.content.Context
import androidx.room.Room
import com.monosubs.app.data.dao.CategoryDao
import com.monosubs.app.data.dao.ChargeDao
import com.monosubs.app.data.dao.ExchangeRateDao
import com.monosubs.app.data.dao.SubscriptionDao
import com.monosubs.app.data.dao.TaxDao
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.db.DefaultData
import com.monosubs.app.data.db.MIGRATION_1_2
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    // Sin fallbackToDestructiveMigration: acá hay historial de cobros que el usuario no debe perder.
    // Cuando el esquema cambie hay que escribir la Migration a mano.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(MIGRATION_1_2)
            .addCallback(DefaultData.seedCallback)
            .build()

    @Provides fun categoryDao(db: AppDatabase): CategoryDao = db.categoryDao()
    @Provides fun subscriptionDao(db: AppDatabase): SubscriptionDao = db.subscriptionDao()
    @Provides fun chargeDao(db: AppDatabase): ChargeDao = db.chargeDao()
    @Provides fun exchangeRateDao(db: AppDatabase): ExchangeRateDao = db.exchangeRateDao()
    @Provides fun taxDao(db: AppDatabase): TaxDao = db.taxDao()
}
