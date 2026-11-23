package com.monosubs.app

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.db.MIGRATION_1_2
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MigrationTest {
    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test fun deLaVersion1ALa2ConservaLosDatosYAgregaLosImpuestosEnCero() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO categories (id, name, iconKey, colorArgb, archived) VALUES (1, 'Streaming', 'tv', 4278190080, 0)")
            execSQL(
                "INSERT INTO subscriptions (id, name, amountCents, currency, cycleUnit, cycleEvery, anchorDate, categoryId, status, trialEndDate, remindDaysBefore, note, createdAt, statusChangedAt) " +
                    "VALUES (1, 'Netflix', 1599, 'USD', 'MONTH', 1, 20000, 1, 'ACTIVE', NULL, NULL, '', 1, 1)",
            )
            execSQL("INSERT INTO charges (id, subscriptionId, date, amountCents, currency) VALUES (1, 1, 20000, 1599, 'USD')")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)

        db.query("SELECT name, amountCents, includeTaxes FROM subscriptions").use {
            it.moveToFirst()
            assertEquals("Netflix", it.getString(0))
            assertEquals(1599L, it.getLong(1))
            assertEquals(0, it.getInt(2)) // las existentes no cambian de monto
        }
        db.query("SELECT amountCents, taxCents FROM charges").use {
            it.moveToFirst()
            assertEquals(1599L, it.getLong(0))
            assertEquals(0L, it.getLong(1))
        }
        db.query("SELECT COUNT(*) FROM taxes").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
    }
}
