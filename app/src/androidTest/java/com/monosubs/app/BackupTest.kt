package com.monosubs.app

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.monosubs.app.data.backup.BackupManager
import com.monosubs.app.data.backup.InvalidBackupException
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.db.DefaultData
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.ExchangeRateEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.entity.TaxEntity
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.domain.CycleUnit
import com.monosubs.app.domain.SubStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDate

class BackupTest {
    private lateinit var context: Context
    private lateinit var source: AppDatabase
    private lateinit var target: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var originalMain: String
    private lateinit var file: File

    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()
    private fun memoryDb() = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).addCallback(DefaultData.seedCallback).build()

    @Before fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        source = memoryDb()
        target = memoryDb()
        settings = SettingsRepository(context)
        originalMain = runBlocking { settings.settings.first().mainCurrency } // el test toca los ajustes reales: se restauran al final
        file = File(context.cacheDir, "backup-test.json").also { it.delete() }
    }

    @After fun tearDown() {
        source.close(); target.close(); file.delete()
        runBlocking { settings.setMainCurrency(originalMain) }
    }

    private suspend fun seedSource(): Triple<CategoryEntity, SubscriptionEntity, ChargeEntity> {
        source.taxDao().insertAll(listOf(TaxEntity(id = 3, name = "IVA", basisPoints = 2_100)))
        val category = CategoryEntity(id = 100, name = "Mi categoría, con \"comillas\"", iconKey = "tv", colorArgb = 0xFF112233)
        source.categoryDao().insert(category)
        val sub = SubscriptionEntity(
            id = 7, name = "Netflix", amountCents = 1599, currency = "USD", cycleUnit = CycleUnit.MONTH, cycleEvery = 1,
            anchorDate = day(2026, 9, 23), categoryId = 100, status = SubStatus.CANCELLED, trialEndDate = day(2026, 9, 23),
            remindDaysBefore = 3, includeTaxes = true, note = "nota", createdAt = 1L, statusChangedAt = 2L,
        )
        source.subscriptionDao().insert(sub)
        val charge = ChargeEntity(id = 9, subscriptionId = 7, date = day(2026, 10, 23), amountCents = 1935, currency = "USD", taxCents = 336)
        source.chargeDao().insertAll(listOf(charge))
        source.exchangeRateDao().upsert(ExchangeRateEntity("USD", 1_250_500_000, updatedAt = 5L))
        return Triple(category, sub, charge)
    }

    @Test fun exportarEImportarReproduceTodosLosDatos() = runBlocking {
        val (category, sub, charge) = seedSource()
        settings.setMainCurrency("EUR")
        val uri = Uri.fromFile(file)
        BackupManager(context, source, settings).exportJson(uri)
        assertTrue(file.length() > 0)

        settings.setMainCurrency("ARS")
        BackupManager(context, target, settings).importJson(uri)

        assertTrue(category in target.categoryDao().getAll())
        assertEquals(listOf(sub), target.subscriptionDao().getAll())
        assertEquals(listOf(charge), target.chargeDao().getAll())
        assertEquals(listOf(ExchangeRateEntity("USD", 1_250_500_000, updatedAt = 5L)), target.exchangeRateDao().getAll())
        assertEquals(listOf(TaxEntity(3, "IVA", 2_100)), target.taxDao().getAll())
        assertEquals("EUR", settings.settings.first().mainCurrency)
    }

    @Test fun importarReemplazaLoQueHabia() = runBlocking {
        seedSource()
        BackupManager(context, source, settings).exportJson(Uri.fromFile(file))
        target.categoryDao().insert(CategoryEntity(id = 200, name = "Vieja", iconKey = "tv", colorArgb = 1))
        BackupManager(context, target, settings).importJson(Uri.fromFile(file))
        assertTrue(target.categoryDao().getAll().none { it.name == "Vieja" })
    }

    @Test fun unArchivoQueNoEsUnBackupNoTocaNada() = runBlocking {
        file.writeText("esto no es json")
        val before = target.categoryDao().getAll()
        try {
            BackupManager(context, target, settings).importJson(Uri.fromFile(file))
            fail("debía rechazar el archivo")
        } catch (e: InvalidBackupException) {
            assertEquals(before, target.categoryDao().getAll())
        }
    }

    @Test fun unBackupInconsistenteRevierteLaTransaccion() = runBlocking {
        seedSource()
        BackupManager(context, source, settings).exportJson(Uri.fromFile(file))
        // Un cobro que apunta a una suscripción inexistente rompe la clave foránea.
        file.writeText(file.readText().replace("\"subscriptionId\": 7", "\"subscriptionId\": 999"))
        val before = target.categoryDao().getAll()
        try {
            BackupManager(context, target, settings).importJson(Uri.fromFile(file))
            fail("debía rechazar el backup")
        } catch (e: InvalidBackupException) {
            assertEquals(before, target.categoryDao().getAll()) // se revirtió: siguen las categorías sembradas
            assertTrue(target.subscriptionDao().getAll().isEmpty())
        }
    }

    @Test fun elCsvTrae_unaFilaPorCobro_conNombres() = runBlocking {
        seedSource()
        val csv = File(context.cacheDir, "cobros-test.csv").also { it.delete() }
        BackupManager(context, source, settings).exportCsv(Uri.fromFile(csv))
        val lines = csv.readLines()
        csv.delete()
        assertEquals("fecha,suscripcion,categoria,monto,impuestos,moneda", lines[0])
        assertEquals("2026-10-23,Netflix,\"Mi categoría, con \"\"comillas\"\"\",19.35,3.36,USD", lines[1])
    }

    @Test fun unBackupDeLaVersion1SinImpuestosSeSigueRestaurando() = runBlocking {
        file.writeText("""{"version":1,"exportedAt":1,"categories":[{"id":1,"name":"A","iconKey":"tv","colorArgb":1}],"subscriptions":[{"id":1,"name":"Viejo","amountCents":999,"currency":"USD","anchorDate":20000}],"charges":[{"subscriptionId":1,"date":20000,"amountCents":999,"currency":"USD"}],"exchangeRates":[]}""")
        BackupManager(context, target, settings).importJson(Uri.fromFile(file))
        val sub = target.subscriptionDao().getAll().single()
        assertEquals("Viejo", sub.name)
        assertEquals(false, sub.includeTaxes)
        assertEquals(0L, target.chargeDao().getAll().single().taxCents)
        assertTrue(target.taxDao().getAll().isEmpty())
    }
}
