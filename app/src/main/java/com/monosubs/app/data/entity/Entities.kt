package com.monosubs.app.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.monosubs.app.domain.Amount
import com.monosubs.app.domain.BillingInfo
import com.monosubs.app.domain.Cycle
import com.monosubs.app.domain.CycleUnit
import com.monosubs.app.domain.SubStatus
import com.monosubs.app.domain.TaxedAmount
import com.monosubs.app.domain.applyTaxes
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** Colores en ARGB (Long). Los montos son centavos; las fechas, LocalDate.toEpochDay(). */
@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorArgb: Long,
    val archived: Boolean = false,
)

@Serializable
@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("categoryId"), Index("status")],
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountCents: Long,
    /** Código ISO 4217 de la moneda en que se cobra. */
    val currency: String,
    val cycleUnit: CycleUnit = CycleUnit.MONTH,
    val cycleEvery: Int = 1,
    /** Primer cobro / ancla del ciclo: todas las fechas siguientes se calculan desde acá. */
    val anchorDate: Long,
    val categoryId: Long? = null,
    val status: SubStatus = SubStatus.ACTIVE,
    /** Fin de la prueba gratis: si es posterior al ancla, el primer cobro es ese día. */
    val trialEndDate: Long? = null,
    /** Días de anticipación del aviso propio; null usa el valor general de Ajustes. */
    val remindDaysBefore: Int? = null,
    /** Suma los impuestos cargados en Ajustes (solo tiene efecto en USD; ver `taxesApply`). */
    @ColumnInfo(defaultValue = "0") val includeTaxes: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val statusChangedAt: Long = System.currentTimeMillis(),
) {
    val cycle: Cycle get() = Cycle(cycleUnit, cycleEvery)

    /** Lo que realmente se paga por ciclo: el precio más los impuestos si corresponde. */
    fun taxed(totalBp: Int, main: String): TaxedAmount = applyTaxes(Amount(amountCents, currency), includeTaxes, totalBp, main)

    fun billingInfo() = BillingInfo(
        status = status,
        anchor = LocalDate.ofEpochDay(anchorDate),
        trialEnd = trialEndDate?.let(LocalDate::ofEpochDay),
        cycle = cycle,
    )
}

/**
 * Un cobro ya ocurrido. Guarda el monto y la moneda de ese momento para que cambiar el precio
 * de la suscripción más adelante no reescriba el historial.
 */
@Serializable
@Entity(
    tableName = "charges",
    foreignKeys = [
        ForeignKey(SubscriptionEntity::class, parentColumns = ["id"], childColumns = ["subscriptionId"], onDelete = ForeignKey.CASCADE),
    ],
    // Único por (suscripción, día): materializar dos veces el mismo cobro es imposible aunque corran en paralelo.
    indices = [Index("subscriptionId", "date", unique = true), Index("date")],
)
data class ChargeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val date: Long,
    /** Lo pagado en ese cobro, impuestos incluidos. */
    val amountCents: Long,
    val currency: String,
    /** Cuánto de [amountCents] fueron impuestos (0 si no llevaba). */
    @ColumnInfo(defaultValue = "0") val taxCents: Long = 0,
)

/** Tipo de cambio manual: cuántas millonésimas de moneda principal vale una unidad de [currency]. */
@Serializable
@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
    @PrimaryKey val currency: String,
    val microsPerUnit: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Un impuesto que se suma al precio de las suscripciones en USD; [basisPoints] son puntos básicos (2100 = 21 %). */
@Serializable
@Entity(tableName = "taxes")
data class TaxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val basisPoints: Int,
)
