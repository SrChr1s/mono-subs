package com.monosubs.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.monosubs.app.data.db.AppDatabase
import com.monosubs.app.data.entity.CategoryEntity
import com.monosubs.app.data.entity.ChargeEntity
import com.monosubs.app.data.entity.ExchangeRateEntity
import com.monosubs.app.data.entity.SubscriptionEntity
import com.monosubs.app.data.entity.TaxEntity
import com.monosubs.app.data.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupFile(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    /** Las cotizaciones están expresadas en esta moneda, así que viaja con ellas. */
    val mainCurrency: String? = null,
    val categories: List<CategoryEntity>,
    val subscriptions: List<SubscriptionEntity>,
    val charges: List<ChargeEntity>,
    val exchangeRates: List<ExchangeRateEntity>,
    /** Desde la versión 2; un backup anterior no los trae. */
    val taxes: List<TaxEntity> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 2
    }
}

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportJson(uri: Uri) = withContext(Dispatchers.IO) {
        val main = settings.settings.first().mainCurrency
        val backup = db.withTransaction {
            BackupFile(
                exportedAt = System.currentTimeMillis(),
                mainCurrency = main,
                categories = db.categoryDao().getAll(),
                subscriptions = db.subscriptionDao().getAll(),
                charges = db.chargeDao().getAll(),
                exchangeRates = db.exchangeRateDao().getAll(),
                taxes = db.taxDao().getAll(),
            )
        }
        write(uri, json.encodeToString(BackupFile.serializer(), backup))
    }

    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val rows = db.withTransaction {
            val subs = db.subscriptionDao().getAll().associateBy { it.id }
            val categories = db.categoryDao().getAll().associateBy { it.id }
            db.chargeDao().getAll().map { c ->
                val sub = subs[c.subscriptionId]
                CsvCharge(LocalDate.ofEpochDay(c.date), sub?.name.orEmpty(), sub?.categoryId?.let { categories[it]?.name }, c.amountCents, c.taxCents, c.currency)
            }
        }
        write(uri, BackupCsv.toCsv(rows))
    }

    /** Reemplaza todos los datos. Si algo falla, la transacción se revierte y no se pierde nada. */
    suspend fun importJson(uri: Uri) = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            ?: throw InvalidBackupException("No se pudo leer el archivo")
        val backup = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw InvalidBackupException("El archivo no es un backup válido de Mono Subs", e)
        }
        // La versión 1 (sin impuestos) se sigue pudiendo restaurar: los campos nuevos toman su valor por defecto.
        if (backup.version !in 1..BackupFile.CURRENT_VERSION) {
            throw InvalidBackupException("Versión de backup no soportada: ${backup.version}")
        }
        try {
            db.withTransaction {
                // Orden seguro respecto de las claves foráneas: primero los hijos al borrar, los padres al insertar.
                db.chargeDao().deleteAll()
                db.subscriptionDao().deleteAll()
                db.categoryDao().deleteAll()
                db.exchangeRateDao().deleteAll()
                db.taxDao().deleteAll()
                db.categoryDao().insertAll(backup.categories)
                db.subscriptionDao().insertAll(backup.subscriptions)
                db.chargeDao().insertAll(backup.charges)
                db.exchangeRateDao().insertAll(backup.exchangeRates)
                db.taxDao().insertAll(backup.taxes)
            }
        } catch (e: Exception) {
            throw InvalidBackupException("El backup tiene datos inconsistentes", e)
        }
        backup.mainCurrency?.let { settings.setMainCurrency(it) }
    }

    private fun write(uri: Uri, content: String) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw InvalidBackupException("No se pudo escribir el archivo")
        out.use { it.write(content.encodeToByteArray()) }
    }
}
