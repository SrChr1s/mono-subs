package com.monosubs.app

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.db.DefaultData
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.entity.TaxEntity
import com.monosubs.app.data.repository.CategoryRepository
import com.monosubs.app.data.repository.ChargeRepository
import com.monosubs.app.data.repository.ExchangeRateRepository
import com.monosubs.app.data.repository.RemoveResult
import com.monosubs.app.data.repository.SettingsRepository
import com.monosubs.app.data.repository.SubscriptionRepository
import com.monosubs.app.data.repository.TaxRepository
import com.monosubs.app.domain.SubStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class DatabaseTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var charges: ChargeRepository
    private lateinit var subs: SubscriptionRepository
    private lateinit var categories: CategoryRepository
    private lateinit var taxRepo: TaxRepository
    private lateinit var settings: SettingsRepository
    private lateinit var originalMain: String

    private val today = LocalDate.of(2026, 11, 23)
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    @Before fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(DefaultData.seedCallback)
            .build()
        taxRepo = TaxRepository(db.taxDao())
        settings = SettingsRepository(context)
        // Estos tests tocan la moneda principal real: se fija en ARS y se restaura al final.
        originalMain = runBlocking { settings.settings.first().mainCurrency }
        runBlocking { settings.setMainCurrency("ARS") }
        charges = ChargeRepository(db, db.chargeDao(), db.subscriptionDao(), taxRepo, settings)
        subs = SubscriptionRepository(db, db.subscriptionDao(), charges)
        categories = CategoryRepository(db.categoryDao())
    }

    @After fun tearDown() {
        db.close()
        runBlocking { settings.setMainCurrency(originalMain) }
    }

    private fun sub(name: String = "Netflix", anchor: Long = day(2026, 9, 23), amount: Long = 999, categoryId: Long? = null) =
        SubscriptionEntity(name = name, amountCents = amount, currency = "USD", anchorDate = anchor, categoryId = categoryId)

    private suspend fun allCharges() = charges.observeAll().first()

    @Test fun laBaseNuevaTraeLasCategoriasSembradas() = runBlocking {
        val names = categories.observeActive().first().map { it.name }
        assertEquals(DefaultData.categories.size, names.size)
        assertTrue("Streaming" in names)
    }

    @Test fun guardarUnaSuscripcionVieja_registraSuHistorialHastaHoy() = runBlocking {
        val id = subs.save(sub(anchor = day(2026, 9, 23)), today)
        val dates = charges.observeBySubscription(id).first().map { it.date }
        assertEquals(listOf(day(2026, 11, 23), day(2026, 10, 23), day(2026, 9, 23)), dates)
    }

    @Test fun materializarDosVecesNoDuplicaCobros() = runBlocking {
        subs.save(sub(), today)
        charges.materializeAll(today)
        charges.materializeAll(today)
        assertEquals(3, allCharges().size)
    }

    @Test fun elIndiceUnicoIgnoraUnCobroRepetido() = runBlocking {
        val id = subs.save(sub(anchor = day(2026, 11, 23)), today)
        val dup = ChargeEntity(subscriptionId = id, date = day(2026, 11, 23), amountCents = 1, currency = "USD")
        db.chargeDao().insertAll(listOf(dup, dup))
        assertEquals(1, allCharges().size)
    }

    @Test fun cambiarElPrecioNoReescribeElHistorial() = runBlocking {
        val id = subs.save(sub(amount = 999), today)
        val saved = subs.getById(id)!!
        subs.save(saved.copy(amountCents = 1499), today.plusMonths(1))   // sube de precio y pasa un mes

        val byDate = allCharges().associate { it.date to it.amountCents }
        assertEquals(999L, byDate[day(2026, 10, 23)])
        assertEquals(1499L, byDate[day(2026, 12, 23)])
    }

    @Test fun pausarRegistraLoPendienteYDespuesNoGeneraMas() = runBlocking {
        val id = subs.save(sub(anchor = day(2026, 9, 23)), today)
        subs.pause(id, today)
        charges.materializeAll(today.plusMonths(3))

        assertEquals(SubStatus.PAUSED, subs.getById(id)!!.status)
        assertEquals(3, allCharges().size)
    }

    @Test fun pausarConUnCobroPendienteSinMaterializarLoConserva() = runBlocking {
        // Se guarda en el pasado con la app "cerrada": nada materializado todavía.
        val id = db.subscriptionDao().insert(sub(anchor = day(2026, 9, 23)))
        assertEquals(0, allCharges().size)
        subs.pause(id, today)
        assertEquals(3, allCharges().size)
    }

    @Test fun reanudarNoGeneraCobrosRetroactivosDelPeriodoPausado() = runBlocking {
        val id = subs.save(sub(anchor = day(2026, 9, 23)), today)
        subs.pause(id, today)
        val resumeAt = LocalDate.of(2027, 3, 10)
        subs.resume(id, nextCharge = resumeAt, today = LocalDate.of(2027, 3, 1))
        assertEquals(3, allCharges().size)   // nada entre diciembre y marzo

        charges.materializeAll(LocalDate.of(2027, 3, 10))
        assertEquals(4, allCharges().size)
        assertEquals(day(2027, 3, 10), allCharges().first().date)
        assertEquals(SubStatus.ACTIVE, subs.getById(id)!!.status)
    }

    @Test fun cancelarConservaElHistorial() = runBlocking {
        val id = subs.save(sub(), today)
        subs.cancel(id, today)
        assertEquals(SubStatus.CANCELLED, subs.getById(id)!!.status)
        assertEquals(3, allCharges().size)
    }

    @Test fun eliminarBorraLaSuscripcionYSuHistorial() = runBlocking {
        val id = subs.save(sub(), today)
        subs.delete(id)
        assertNull(subs.getById(id))
        assertTrue(allCharges().isEmpty())
    }

    @Test fun unaCategoriaConSuscripcionesSeArchivaYUnaVaciaSeBorra() = runBlocking {
        val used = categories.save(CategoryEntity(name = "Con subs", iconKey = "category", colorArgb = 0xFF90A4AE))
        val empty = categories.save(CategoryEntity(name = "Vacía", iconKey = "category", colorArgb = 0xFF90A4AE))
        subs.save(sub(categoryId = used), today)

        assertEquals(RemoveResult.Archived, categories.remove(used))
        assertEquals(RemoveResult.Deleted, categories.remove(empty))
        assertTrue(categories.observeActive().first().none { it.id == used || it.id == empty })
        assertTrue(categories.getById(used)!!.archived)
        assertNull(categories.getById(empty))
    }

    @Test fun borrarUnaCategoriaDejaLaSuscripcionSinCategoria() = runBlocking {
        val cat = categories.save(CategoryEntity(name = "Temporal", iconKey = "category", colorArgb = 0xFF90A4AE))
        val id = subs.save(sub(categoryId = cat), today)
        db.categoryDao().delete(cat)
        assertNull(subs.getById(id)!!.categoryId)
    }

    @Test fun lasCotizacionesSeGuardanYSePisan() = runBlocking {
        val rates = ExchangeRateRepository(db.exchangeRateDao())
        rates.set("USD", 1_250_000_000L)
        rates.set("USD", 1_300_000_000L)
        rates.set("EUR", 1_400_000_000L)
        assertEquals(mapOf("USD" to 1_300_000_000L, "EUR" to 1_400_000_000L), rates.observeMicros().first())
        rates.remove("EUR")
        assertEquals(setOf("USD"), rates.observeMicros().first().keys)
    }

    // ---- Impuestos ----

    private suspend fun addTaxes() {
        taxRepo.save(TaxEntity(name = "IVA", basisPoints = 2_100))
        taxRepo.save(TaxEntity(name = "Percepción", basisPoints = 3_000))
    }

    @Test fun losImpuestosSeSumanEntreSi() = runBlocking {
        addTaxes()
        assertEquals(5_100, taxRepo.totalBp())
        assertEquals(5_100, taxRepo.observeTotalBp().first())
    }

    @Test fun conImpuestos_elCobroGuardaElTotalYElDesglose() = runBlocking {
        addTaxes()
        subs.save(sub(anchor = day(2026, 11, 23), amount = 1_000).copy(includeTaxes = true), today)
        val charge = allCharges().single()
        assertEquals(1_510L, charge.amountCents)
        assertEquals(510L, charge.taxCents)
    }

    @Test fun sinElInterruptorNoSumaImpuestos() = runBlocking {
        addTaxes()
        subs.save(sub(anchor = day(2026, 11, 23), amount = 1_000), today)
        val charge = allCharges().single()
        assertEquals(1_000L, charge.amountCents)
        assertEquals(0L, charge.taxCents)
    }

    @Test fun siLaMonedaPrincipalEsUsdNoSumaImpuestos() = runBlocking {
        addTaxes()
        settings.setMainCurrency("USD")
        subs.save(sub(anchor = day(2026, 11, 23), amount = 1_000).copy(includeTaxes = true), today)
        assertEquals(1_000L, allCharges().single().amountCents)
    }

    @Test fun unaSuscripcionEnOtraMonedaNoSumaImpuestos() = runBlocking {
        addTaxes()
        subs.save(sub(anchor = day(2026, 11, 23), amount = 1_000).copy(currency = "ARS", includeTaxes = true), today)
        assertEquals(1_000L, allCharges().single().amountCents)
    }

    @Test fun cambiarLosImpuestosNoReescribeElHistorial() = runBlocking {
        addTaxes()
        subs.save(sub(anchor = day(2026, 11, 23), amount = 1_000).copy(includeTaxes = true), today)
        val iva = db.taxDao().getAll().first { it.name == "IVA" }
        taxRepo.save(iva.copy(basisPoints = 0))                   // el IVA se elimina de la cuenta
        charges.materializeAll(today.plusMonths(1))

        val byDate = allCharges().associate { it.date to it.amountCents }
        assertEquals(1_510L, byDate[day(2026, 11, 23)])           // el cobro viejo conserva lo que se pagó
        assertEquals(1_300L, byDate[day(2026, 12, 23)])           // el nuevo usa solo la percepción (30 %)
    }
}
